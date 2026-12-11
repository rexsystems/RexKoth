package me.rexsystems.rexKoth.koth;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.rexsystems.rexKoth.RexKoth;
import me.rexsystems.rexKoth.config.Settings;
import me.rexsystems.rexKoth.config.SoundSpec;
import me.rexsystems.rexKoth.economy.VaultHook;
import me.rexsystems.rexKoth.util.MessageService;
import me.rexsystems.rexKoth.util.SchedulerUtils;
import me.rexsystems.rexKoth.util.TextParser;
import me.rexsystems.rexKoth.util.TimeFormat;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Runs events. Everything here happens on the global region thread once a second, except the per-player checks,
 * which run on each player's own thread so Folia is happy.
 */
public final class KothManager {

    private final RexKoth plugin;
    private final ZoneStore zones;
    private final StatsManager stats;
    private final StatsStore statsStore;

    private volatile ActiveKoth active;
    private volatile Schedule.Occurrence next;
    private Announcer announcer = new Announcer(List.of());
    private ScheduledTask tickTask;

    public KothManager(RexKoth plugin, ZoneStore zones, StatsManager stats, StatsStore statsStore) {
        this.plugin = plugin;
        this.zones = zones;
        this.stats = stats;
        this.statsStore = statsStore;
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    public void begin() {
        settingsChanged();
        tickTask = SchedulerUtils.runSyncRepeating(plugin, this::tick, 20L, 20L);
    }

    /**
     * Called after a reload, so the next scheduled event is worked out again.
     */
    public void settingsChanged() {
        this.next = null;
        this.announcer = new Announcer(settings().announceBefore());
    }

    public void shutdown() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        ActiveKoth current = active;
        if (current != null) {
            active = null;
            for (UUID id : current.participants()) {
                Player player = Bukkit.getPlayer(id);
                stats.get(id, player == null ? null : player.getName()).addEvent();
            }
            for (Player player : Bukkit.getOnlinePlayers()) {
                try {
                    player.hideBossBar(current.bossBar());
                } catch (Throwable ignored) {
                }
            }
        }
        statsStore.save(stats);
    }

    public ActiveKoth active() {
        return active;
    }

    public Schedule.Occurrence next() {
        Schedule.Occurrence occurrence = next;
        if (occurrence == null && scheduleOn()) {
            occurrence = settings().schedule().next(ZonedDateTime.now(settings().timezone()));
        }
        return occurrence;
    }

    public ZoneStore zones() {
        return zones;
    }

    public StatsManager stats() {
        return stats;
    }

    private boolean scheduleOn() {
        Settings s = settings();
        return s.scheduleEnabled() && !s.schedule().isEmpty();
    }

    // ------------------------------------------------------------------ ticking

    private void tick() {
        try {
            tickSchedule();
        } catch (Throwable failure) {
            plugin.getLogger().warning("KOTH schedule check failed: " + failure.getMessage());
        }
        ActiveKoth current = active;
        if (current == null) {
            return;
        }
        try {
            tickActive(current);
        } catch (Throwable failure) {
            plugin.getLogger().warning("KOTH tick failed: " + failure.getMessage());
        }
    }

    private void tickSchedule() {
        if (!scheduleOn()) {
            next = null;
            return;
        }
        Settings s = settings();
        ZonedDateTime now = ZonedDateTime.now(s.timezone());
        Schedule.Occurrence upcoming = next;
        if (upcoming == null) {
            upcoming = s.schedule().next(now);
            next = upcoming;
            announcer.reset();
            if (upcoming == null) {
                return;
            }
        }
        if (!now.isBefore(upcoming.when())) {
            next = s.schedule().next(now);
            announcer.reset();
            trigger(upcoming);
            return;
        }
        long secondsUntil = Math.max(0, ChronoUnit.SECONDS.between(now, upcoming.when()));
        long mark = announcer.due(secondsUntil);
        if (mark > 0 && active == null) {
            String display = upcomingName(upcoming);
            broadcast("broadcast-announce", display, Map.of("time", TimeFormat.words(secondsUntil)));
            playToAll(s.sound("announce"));
        }
    }

    private void trigger(Schedule.Occurrence occurrence) {
        Settings s = settings();
        if (active != null) {
            plugin.getLogger().info("Skipped a scheduled KOTH because " + active.zone().name() + " is still running.");
            return;
        }
        KothZone zone = resolve(occurrence.entry().zone());
        if (zone == null) {
            plugin.getLogger().warning("Scheduled KOTH zone '" + occurrence.entry().zone() + "' does not exist. Skipped.");
            return;
        }
        int online = Bukkit.getOnlinePlayers().size();
        if (online < s.minPlayers()) {
            broadcast("broadcast-not-enough", zone.displayName(), Map.of("min", String.valueOf(s.minPlayers())));
            return;
        }
        start(zone, occurrence.entry().durationMinutes());
    }

    /**
     * A zone by name, or a random one for "random". Null when there is no such zone.
     */
    public KothZone resolve(String name) {
        if (name == null || Schedule.RANDOM.equalsIgnoreCase(name)) {
            List<KothZone> all = new ArrayList<>(zones.all());
            if (all.isEmpty()) {
                return null;
            }
            return all.get(ThreadLocalRandom.current().nextInt(all.size()));
        }
        return zones.get(name);
    }

    public String upcomingName(Schedule.Occurrence occurrence) {
        String zoneName = occurrence.entry().zone();
        if (Schedule.RANDOM.equalsIgnoreCase(zoneName)) {
            return settings().message("random");
        }
        KothZone zone = zones.get(zoneName);
        return zone == null ? zoneName : zone.displayName();
    }

    private void tickActive(ActiveKoth koth) {
        Settings s = settings();
        long now = System.currentTimeMillis();

        List<UUID> inside = new ArrayList<>();
        for (UUID id : koth.inside()) {
            Player player = Bukkit.getPlayer(id);
            if (player == null || !player.isOnline()) {
                koth.inside().remove(id);
                continue;
            }
            inside.add(id);
        }
        koth.participants().addAll(inside);

        CaptureState.Update update = koth.state().tick(inside);
        String capperName = nameOf(update.capper());
        CaptureState.Type before = koth.lastType();
        koth.snapshot(update.type(), capperName);

        KothZone zone = koth.zone();
        switch (update.type()) {
            case STARTED -> {
                stats.get(update.capper(), capperName).addSecondsCapping(1);
                if (s.broadcastCaptureStarted()) {
                    broadcast("broadcast-capturing", zone.displayName(), Map.of("player", capperName));
                }
            }
            case PROGRESS -> stats.get(update.capper(), capperName).addSecondsCapping(1);
            case LOST -> {
                if (s.broadcastCaptureLost() && update.previous() != null) {
                    broadcast("broadcast-lost", zone.displayName(), Map.of("player", nameOf(update.previous())));
                }
            }
            case CONTESTED -> {
                if (s.broadcastContested() && before != CaptureState.Type.CONTESTED) {
                    broadcast("broadcast-contested", zone.displayName(), Map.of());
                }
            }
            case CAPTURED -> {
                finish(koth, update.capper(), capperName);
                return;
            }
            default -> {
            }
        }

        if (koth.endsAt() > 0 && now >= koth.endsAt()) {
            end(koth, "broadcast-ended");
            return;
        }

        updateBossBar(koth, s, now);
        for (Player player : Bukkit.getOnlinePlayers()) {
            SchedulerUtils.runForPlayer(plugin, player, () -> checkPlayer(player, koth));
        }
    }

    private void checkPlayer(Player player, ActiveKoth koth) {
        if (active != koth || !player.isOnline()) {
            koth.inside().remove(player.getUniqueId());
            return;
        }
        Settings s = settings();
        UUID id = player.getUniqueId();
        Location location = player.getLocation();
        World world = location.getWorld();
        String worldName = world == null ? null : world.getName();
        boolean in = canCapture(player, s)
                && koth.zone().contains(worldName, location.getX(), location.getY(), location.getZ());
        if (in) {
            koth.inside().add(id);
        } else {
            koth.inside().remove(id);
        }

        if (s.bossbarEnabled()) {
            boolean see = !s.bossbarWorldOnly() || koth.zone().world().equals(worldName);
            if (see) {
                player.showBossBar(koth.bossBar());
            } else {
                player.hideBossBar(koth.bossBar());
            }
        }

        if (s.actionbarEnabled() && in) {
            if (koth.contested()) {
                MessageService.actionBar(player, TextParser.applyRaw(s.actionbarContested(), raw(koth)),
                        values(koth, System.currentTimeMillis()));
            } else if (id.equals(koth.capperId())) {
                MessageService.actionBar(player, TextParser.applyRaw(s.actionbarCapper(), raw(koth)),
                        values(koth, System.currentTimeMillis()));
            }
        }
    }

    private boolean canCapture(Player player, Settings s) {
        return !player.isDead()
                && player.hasPermission("rexkoth.capture")
                && !s.ignoredGameMode(player.getGameMode().name());
    }

    private void updateBossBar(ActiveKoth koth, Settings s, long now) {
        if (!s.bossbarEnabled()) {
            return;
        }
        String template;
        if (koth.contested()) {
            template = s.bossbarContested();
        } else if (koth.capperId() != null) {
            template = s.bossbarCapturing();
        } else {
            template = s.bossbarIdle();
        }
        BossBar bar = koth.bossBar();
        bar.name(MessageService.parse(TextParser.applyRaw(template, raw(koth)), values(koth, now)));
        bar.progress(koth.capperId() == null ? 1f : koth.fraction());
        bar.color(koth.contested() ? s.bossbarContestedColor() : s.bossbarColor());
        bar.overlay(s.bossbarOverlay());
    }

    // ------------------------------------------------------------------ start / stop

    /**
     * @param durationMinutes 0 uses settings.max-duration-minutes
     * @return false when another event is running
     */
    public synchronized boolean start(KothZone zone, int durationMinutes) {
        if (active != null) {
            return false;
        }
        Settings s = settings();
        int minutes = durationMinutes > 0 ? durationMinutes : s.maxDurationMinutes();
        long now = System.currentTimeMillis();
        long endsAt = minutes > 0 ? now + minutes * 60_000L : 0L;
        CaptureState state = new CaptureState(zone.captureSeconds(s.captureSeconds()), s.resetOnLeave());
        BossBar bar = BossBar.bossBar(Component.empty(), 1f, s.bossbarColor(), s.bossbarOverlay());
        ActiveKoth koth = new ActiveKoth(zone, state, now, endsAt, bar);
        updateBossBar(koth, s, now);
        this.active = koth;

        broadcast("broadcast-start", zone.displayName(), location(zone, Map.of(
                "time", TimeFormat.words(state.captureSeconds()))));
        playToAll(s.sound("start"));
        plugin.getLogger().info("KOTH " + zone.name() + " started.");
        return true;
    }

    /**
     * Ends the running event with no winner and no rewards.
     */
    public synchronized boolean stop() {
        ActiveKoth koth = active;
        if (koth == null) {
            return false;
        }
        end(koth, "broadcast-stopped");
        return true;
    }

    private synchronized void end(ActiveKoth koth, String messageKey) {
        if (active != koth) {
            return;
        }
        broadcast(messageKey, koth.zone().displayName(), Map.of());
        cleanup(koth);
        plugin.getLogger().info("KOTH " + koth.zone().name() + " ended with no winner.");
    }

    private synchronized void finish(ActiveKoth koth, UUID winner, String winnerName) {
        if (active != koth) {
            return;
        }
        Settings s = settings();
        KothZone zone = koth.zone();
        stats.get(winner, winnerName).addCapture(System.currentTimeMillis());
        broadcast("broadcast-captured", zone.displayName(), Map.of("player", winnerName));
        playToAll(s.sound("captured"));
        cleanup(koth);
        reward(zone, winner, winnerName, s);
        plugin.getLogger().info("KOTH " + zone.name() + " captured by " + winnerName + ".");
    }

    private void cleanup(ActiveKoth koth) {
        active = null;
        for (UUID id : koth.participants()) {
            stats.get(id, nameOf(id)).addEvent();
        }
        BossBar bar = koth.bossBar();
        for (Player player : Bukkit.getOnlinePlayers()) {
            SchedulerUtils.runForPlayer(plugin, player, () -> player.hideBossBar(bar));
        }
        SchedulerUtils.runAsync(plugin, () -> statsStore.save(stats));
    }

    private void reward(KothZone zone, UUID winner, String winnerName, Settings s) {
        BigDecimal money = zone.money() != null ? zone.money() : s.rewardMoney();
        List<String> commands = zone.commands() != null ? zone.commands() : s.rewardCommands();

        if (money != null && money.signum() > 0) {
            OfflinePlayer offline = Bukkit.getOfflinePlayer(winner);
            if (!VaultHook.available()) {
                plugin.getLogger().warning("KOTH money reward skipped: no Vault economy found.");
            } else if (VaultHook.deposit(offline, money)) {
                Player online = Bukkit.getPlayer(winner);
                if (online != null) {
                    String text = TextParser.applyRaw(s.prefixed("reward-money"), Map.of("koth", zone.displayName()));
                    MessageService.send(online, text, Map.of("amount", s.money(money)));
                }
            } else {
                plugin.getLogger().warning("Could not pay " + winnerName + " the KOTH money reward.");
            }
        }

        for (String raw : commands) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String command = raw.trim()
                    .replace("{player}", winnerName)
                    .replace("{uuid}", winner.toString())
                    .replace("{koth}", zone.name());
            String finalCommand = command.startsWith("/") ? command.substring(1) : command;
            SchedulerUtils.runSync(plugin, () -> {
                try {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCommand);
                } catch (Throwable failure) {
                    plugin.getLogger().warning("KOTH reward command failed: " + finalCommand + " (" + failure.getMessage() + ")");
                }
            });
        }
    }

    // ------------------------------------------------------------------ text helpers

    private String nameOf(UUID id) {
        if (id == null) {
            return settings().message("none");
        }
        Player player = Bukkit.getPlayer(id);
        if (player != null) {
            return player.getName();
        }
        PlayerStats known = stats.getIfPresent(id);
        if (known != null) {
            return known.name();
        }
        String name = Bukkit.getOfflinePlayer(id).getName();
        return name == null ? "?" : name;
    }

    /**
     * Values the owner wrote, put in without escaping.
     */
    public Map<String, String> raw(ActiveKoth koth) {
        return Map.of("koth", koth.zone().displayName());
    }

    /**
     * Placeholders for boss bars, action bars and /koth status.
     */
    public Map<String, String> values(ActiveKoth koth, long now) {
        Settings s = settings();
        Map<String, String> values = new HashMap<>(location(koth.zone(), Map.of()));
        String capper = koth.capperName();
        values.put("capper", capper == null ? s.message("none") : capper);
        values.put("left", TimeFormat.clock(koth.secondsLeft()));
        values.put("left_seconds", String.valueOf(koth.secondsLeft()));
        values.put("progress", String.valueOf(koth.captureSeconds() - koth.secondsLeft()));
        values.put("percent", String.valueOf(Math.round(koth.fraction() * 100)));
        long eventLeft = koth.eventSecondsLeft(now);
        values.put("event_left", eventLeft < 0 ? s.message("no-limit") : TimeFormat.clock(eventLeft));
        return values;
    }

    public Map<String, String> location(KothZone zone, Map<String, String> extra) {
        Map<String, String> values = new HashMap<>(extra);
        values.put("zone", zone.name());
        values.put("world", zone.world());
        values.put("x", String.valueOf((int) Math.floor(zone.centerX())));
        values.put("y", String.valueOf(zone.minY()));
        values.put("z", String.valueOf((int) Math.floor(zone.centerZ())));
        return values;
    }

    public static String plain(String miniMessage) {
        return PlainTextComponentSerializer.plainText().serialize(MessageService.parse(miniMessage));
    }

    private void broadcast(String key, String display, Map<String, String> values) {
        Settings s = settings();
        String text = s.prefixed(key);
        if (text.isBlank()) {
            return;
        }
        text = TextParser.applyRaw(text, Map.of("koth", display == null ? "" : display));
        Component component = MessageService.parse(text, values);
        Bukkit.getServer().sendMessage(component);
    }

    private void playToAll(SoundSpec sound) {
        if (sound == null || !sound.enabled()) {
            return;
        }
        Collection<? extends Player> players = Bukkit.getOnlinePlayers();
        for (Player player : players) {
            SchedulerUtils.runForPlayer(plugin, player, () -> sound.play(player));
        }
    }
}
