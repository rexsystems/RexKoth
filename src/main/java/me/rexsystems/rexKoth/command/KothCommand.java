package me.rexsystems.rexKoth.command;

import me.rexsystems.rexKoth.RexKoth;
import me.rexsystems.rexKoth.config.Settings;
import me.rexsystems.rexKoth.koth.ActiveKoth;
import me.rexsystems.rexKoth.koth.KothManager;
import me.rexsystems.rexKoth.koth.KothZone;
import me.rexsystems.rexKoth.koth.PlayerStats;
import me.rexsystems.rexKoth.koth.Schedule;
import me.rexsystems.rexKoth.koth.Selections;
import me.rexsystems.rexKoth.koth.ZoneStore;
import me.rexsystems.rexKoth.util.MessageService;
import me.rexsystems.rexKoth.util.SchedulerUtils;
import me.rexsystems.rexKoth.util.TextParser;
import me.rexsystems.rexKoth.util.TimeFormat;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class KothCommand implements CommandExecutor, TabCompleter {

    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]{1,32}");
    private static final List<String> PLAYER_SUBS = List.of("help", "info", "list", "next", "stats", "top");
    private static final List<String> ADMIN_SUBS = List.of("start", "stop", "wand", "pos1", "pos2", "create",
            "setarea", "delete", "setcapture", "setname", "tp", "reload");

    private final RexKoth plugin;

    public KothCommand(RexKoth plugin) {
        this.plugin = plugin;
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    private KothManager koth() {
        return plugin.koth();
    }

    private ZoneStore zones() {
        return plugin.koth().zones();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            return info(sender);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (ADMIN_SUBS.contains(sub) && !sender.hasPermission("rexkoth.admin")) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        if (PLAYER_SUBS.contains(sub) && !sender.hasPermission("rexkoth.use")) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        return switch (sub) {
            case "info", "status" -> info(sender);
            case "list" -> list(sender);
            case "next" -> next(sender);
            case "stats" -> stats(sender, args);
            case "top" -> top(sender);
            case "start" -> start(sender, args);
            case "stop" -> stop(sender);
            case "wand" -> wand(sender);
            case "pos1" -> corner(sender, 1);
            case "pos2" -> corner(sender, 2);
            case "create" -> create(sender, args);
            case "setarea" -> setArea(sender, args);
            case "delete" -> delete(sender, args);
            case "setcapture" -> setCapture(sender, args);
            case "setname" -> setName(sender, args);
            case "tp" -> teleport(sender, args);
            case "reload" -> reload(sender);
            default -> help(sender);
        };
    }

    private boolean help(CommandSender sender) {
        Settings s = settings();
        send(sender, "help-header", Map.of());
        for (String line : s.help()) {
            MessageService.send(sender, line);
        }
        if (sender.hasPermission("rexkoth.admin")) {
            for (String line : s.adminHelp()) {
                MessageService.send(sender, line);
            }
        }
        return true;
    }

    private boolean info(CommandSender sender) {
        ActiveKoth active = koth().active();
        if (active == null) {
            send(sender, "not-running", Map.of());
            return next(sender);
        }
        Map<String, String> values = koth().values(active, System.currentTimeMillis());
        String display = active.zone().displayName();
        sendZone(sender, active.capperId() == null ? "status-idle" : "status-capturing", display, values);
        MessageService.send(sender, settings().message("status-location"), values);
        return true;
    }

    private boolean list(CommandSender sender) {
        if (zones().all().isEmpty()) {
            send(sender, "no-zones", Map.of());
            return true;
        }
        Settings s = settings();
        send(sender, "list-header", Map.of());
        for (KothZone zone : zones().all()) {
            Map<String, String> values = koth().location(zone, Map.of(
                    "time", TimeFormat.words(zone.captureSeconds(s.captureSeconds()))));
            MessageService.send(sender, TextParser.applyRaw(s.message("list-line"), Map.of("koth", zone.displayName())), values);
        }
        return true;
    }

    private boolean next(CommandSender sender) {
        Schedule.Occurrence occurrence = koth().next();
        if (occurrence == null) {
            send(sender, "next-none", Map.of());
            return true;
        }
        Settings s = settings();
        ZonedDateTime now = ZonedDateTime.now(s.timezone());
        long seconds = Math.max(0, ChronoUnit.SECONDS.between(now, occurrence.when()));
        sendZone(sender, "next", koth().upcomingName(occurrence), Map.of(
                "next_time", s.dateFormat().format(occurrence.when()),
                "next_in", TimeFormat.words(seconds)));
        return true;
    }

    private boolean stats(CommandSender sender, String[] args) {
        PlayerStats stats;
        String name;
        if (args.length >= 2) {
            name = args[1];
            Player online = Bukkit.getPlayerExact(name);
            stats = online != null ? koth().stats().getIfPresent(online.getUniqueId()) : koth().stats().byName(name);
            if (online != null) {
                name = online.getName();
            }
        } else if (sender instanceof Player player) {
            name = player.getName();
            stats = koth().stats().getIfPresent(player.getUniqueId());
        } else {
            send(sender, "players-only", Map.of());
            return true;
        }
        if (stats == null) {
            send(sender, "stats-none", Map.of("player", name));
            return true;
        }
        send(sender, "stats", Map.of(
                "player", stats.name(),
                "captures", String.valueOf(stats.captures()),
                "time", TimeFormat.words(stats.secondsCapping()),
                "events", String.valueOf(stats.events()),
                "rank", String.valueOf(koth().stats().rank(stats.id()))));
        return true;
    }

    private boolean top(CommandSender sender) {
        List<PlayerStats> top = koth().stats().top();
        if (top.isEmpty()) {
            send(sender, "top-empty", Map.of());
            return true;
        }
        Settings s = settings();
        send(sender, "top-header", Map.of());
        int limit = Math.min(s.topSize(), top.size());
        for (int i = 0; i < limit; i++) {
            PlayerStats value = top.get(i);
            MessageService.send(sender, s.message("top-line"), Map.of(
                    "rank", String.valueOf(i + 1),
                    "player", value.name(),
                    "captures", String.valueOf(value.captures()),
                    "time", TimeFormat.words(value.secondsCapping())));
        }
        return true;
    }

    private boolean start(CommandSender sender, String[] args) {
        if (args.length < 2) {
            send(sender, "usage-start", Map.of());
            return true;
        }
        if (zones().all().isEmpty()) {
            send(sender, "no-zones", Map.of());
            return true;
        }
        ActiveKoth active = koth().active();
        if (active != null) {
            sendZone(sender, "already-running", active.zone().displayName(), Map.of());
            return true;
        }
        KothZone zone = koth().resolve(args[1]);
        if (zone == null) {
            send(sender, "unknown-zone", Map.of("zone", args[1]));
            return true;
        }
        int minutes = 0;
        if (args.length >= 3) {
            Integer parsed = number(args[2]);
            if (parsed == null) {
                send(sender, "invalid-number", Map.of("input", args[2]));
                return true;
            }
            minutes = parsed;
        }
        if (!koth().start(zone, minutes)) {
            ActiveKoth running = koth().active();
            sendZone(sender, "already-running", running == null ? zone.displayName() : running.zone().displayName(), Map.of());
        }
        return true;
    }

    private boolean stop(CommandSender sender) {
        ActiveKoth active = koth().active();
        if (active == null || !koth().stop()) {
            send(sender, "not-running", Map.of());
            return true;
        }
        if (sender instanceof Player) {
            sendZone(sender, "stopped", active.zone().displayName(), Map.of());
        }
        return true;
    }

    private boolean wand(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        player.getInventory().addItem(plugin.wand().create(settings())).values()
                .forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        send(sender, "wand-given", Map.of());
        return true;
    }

    private boolean corner(CommandSender sender, int index) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        Location location = player.getLocation();
        String world = location.getWorld() == null ? "world" : location.getWorld().getName();
        Selections.Corner corner = new Selections.Corner(world,
                location.getBlockX(), location.getBlockY(), location.getBlockZ());
        plugin.selections().set(player.getUniqueId(), index, corner);
        send(sender, "corner-set", Map.of(
                "corner", String.valueOf(index),
                "x", String.valueOf(corner.x()),
                "y", String.valueOf(corner.y()),
                "z", String.valueOf(corner.z()),
                "world", world));
        return true;
    }

    private boolean create(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        if (args.length < 2) {
            send(sender, "usage-create", Map.of());
            return true;
        }
        String name = args[1].toLowerCase(Locale.ROOT);
        if (!NAME.matcher(name).matches() || Schedule.RANDOM.equals(name)) {
            send(sender, "invalid-name", Map.of());
            return true;
        }
        if (zones().get(name) != null) {
            send(sender, "zone-exists", Map.of("zone", name));
            return true;
        }
        Selections.Corner a = plugin.selections().first(player.getUniqueId());
        Selections.Corner b = plugin.selections().second(player.getUniqueId());
        if (a == null || b == null) {
            send(sender, "need-corners", Map.of());
            return true;
        }
        if (!a.world().equals(b.world())) {
            send(sender, "corners-worlds", Map.of());
            return true;
        }
        KothZone zone = KothZone.of(name, a.world(), a.x(), a.y(), a.z(), b.x(), b.y(), b.z());
        zones().put(zone);
        saveZones();
        send(sender, "zone-created", Map.of("zone", name, "size", String.valueOf(zone.volume())));
        return true;
    }

    private boolean setArea(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        KothZone zone = zoneArg(sender, args, "setarea");
        if (zone == null || isRunning(sender, zone)) {
            return true;
        }
        Selections.Corner a = plugin.selections().first(player.getUniqueId());
        Selections.Corner b = plugin.selections().second(player.getUniqueId());
        if (a == null || b == null) {
            send(sender, "need-corners", Map.of());
            return true;
        }
        if (!a.world().equals(b.world())) {
            send(sender, "corners-worlds", Map.of());
            return true;
        }
        KothZone moved = zone.withArea(a.world(), a.x(), a.y(), a.z(), b.x(), b.y(), b.z());
        zones().put(moved);
        saveZones();
        send(sender, "zone-moved", Map.of("zone", moved.name(), "size", String.valueOf(moved.volume())));
        return true;
    }

    private boolean delete(CommandSender sender, String[] args) {
        KothZone zone = zoneArg(sender, args, "delete");
        if (zone == null || isRunning(sender, zone)) {
            return true;
        }
        zones().remove(zone.name());
        saveZones();
        send(sender, "zone-deleted", Map.of("zone", zone.name()));
        return true;
    }

    private boolean setCapture(CommandSender sender, String[] args) {
        if (args.length < 3) {
            send(sender, "usage-setcapture", Map.of());
            return true;
        }
        KothZone zone = zoneArg(sender, args, "setcapture");
        if (zone == null) {
            return true;
        }
        Integer seconds = number(args[2]);
        if (seconds == null) {
            send(sender, "invalid-number", Map.of("input", args[2]));
            return true;
        }
        KothZone changed = zone.withCaptureSeconds(seconds);
        zones().put(changed);
        saveZones();
        send(sender, "capture-set", Map.of("zone", changed.name(),
                "time", TimeFormat.words(changed.captureSeconds(settings().captureSeconds()))));
        return true;
    }

    private boolean setName(CommandSender sender, String[] args) {
        if (args.length < 3) {
            send(sender, "usage-setname", Map.of());
            return true;
        }
        KothZone zone = zoneArg(sender, args, "setname");
        if (zone == null) {
            return true;
        }
        String display = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        KothZone changed = zone.withDisplayName(display);
        zones().put(changed);
        saveZones();
        String text = TextParser.applyRaw(settings().prefixed("name-set"), Map.of("display", changed.displayName()));
        MessageService.send(sender, text, Map.of("zone", changed.name()));
        return true;
    }

    private boolean teleport(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        KothZone zone = zoneArg(sender, args, "tp");
        if (zone == null) {
            return true;
        }
        World world = Bukkit.getWorld(zone.world());
        if (world == null) {
            sendZone(sender, "teleport-failed", zone.displayName(), Map.of("world", zone.world()));
            return true;
        }
        Location target = new Location(world, zone.centerX(), zone.minY(), zone.centerZ(),
                player.getLocation().getYaw(), player.getLocation().getPitch());
        player.teleportAsync(target).thenAccept(success -> SchedulerUtils.runForPlayer(plugin, player, () ->
                sendZone(player, success ? "teleported" : "teleport-failed", zone.displayName(),
                        Map.of("world", zone.world()))));
        return true;
    }

    private boolean reload(CommandSender sender) {
        plugin.reloadPlugin();
        send(sender, "reload", Map.of("zones", String.valueOf(zones().all().size())));
        return true;
    }

    // ------------------------------------------------------------------ helpers

    private KothZone zoneArg(CommandSender sender, String[] args, String sub) {
        if (args.length < 2) {
            send(sender, "usage-zone", Map.of("sub", sub));
            return null;
        }
        KothZone zone = zones().get(args[1]);
        if (zone == null) {
            send(sender, "unknown-zone", Map.of("zone", args[1]));
        }
        return zone;
    }

    private boolean isRunning(CommandSender sender, KothZone zone) {
        ActiveKoth active = koth().active();
        if (active != null && active.zone().name().equals(zone.name())) {
            send(sender, "zone-running", Map.of("zone", zone.name()));
            return true;
        }
        return false;
    }

    private void saveZones() {
        SchedulerUtils.runAsync(plugin, () -> zones().save());
    }

    private static Integer number(String raw) {
        try {
            int value = Integer.parseInt(raw.trim());
            return value < 0 ? null : value;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void send(CommandSender sender, String key, Map<String, String> values) {
        MessageService.send(sender, settings().prefixed(key), values);
    }

    private void sendZone(CommandSender sender, String key, String display, Map<String, String> values) {
        String text = TextParser.applyRaw(settings().prefixed(key), Map.of("koth", display == null ? "" : display));
        MessageService.send(sender, text, values);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> options = new ArrayList<>();
        boolean admin = sender.hasPermission("rexkoth.admin");
        if (args.length == 1) {
            options.add("help");
            if (sender.hasPermission("rexkoth.use")) {
                options.addAll(PLAYER_SUBS);
            }
            if (admin) {
                options.addAll(ADMIN_SUBS);
            }
            return filter(options, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            switch (sub) {
                case "start" -> {
                    if (admin) {
                        options.addAll(zones().names());
                        options.add(Schedule.RANDOM);
                    }
                }
                case "setarea", "delete", "setcapture", "setname", "tp" -> {
                    if (admin) {
                        options.addAll(zones().names());
                    }
                }
                case "stats" -> Bukkit.getOnlinePlayers().forEach(player -> options.add(player.getName()));
                default -> {
                }
            }
            return filter(options, args[1]);
        }
        if (args.length == 3 && admin) {
            if (sub.equals("start")) {
                options.addAll(List.of("10", "15", "30", "60"));
            } else if (sub.equals("setcapture")) {
                options.addAll(List.of("0", "60", "120", "180", "300"));
            }
            return filter(options, args[2]);
        }
        return options;
    }

    private static List<String> filter(List<String> options, String typed) {
        String lower = typed.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        Map<String, Boolean> seen = new HashMap<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower) && seen.putIfAbsent(option, true) == null) {
                result.add(option);
            }
        }
        return result;
    }
}
