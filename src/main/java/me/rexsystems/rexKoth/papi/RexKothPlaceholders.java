package me.rexsystems.rexKoth.papi;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.rexsystems.rexKoth.RexKoth;
import me.rexsystems.rexKoth.config.Settings;
import me.rexsystems.rexKoth.koth.ActiveKoth;
import me.rexsystems.rexKoth.koth.KothManager;
import me.rexsystems.rexKoth.koth.PlayerStats;
import me.rexsystems.rexKoth.koth.Schedule;
import me.rexsystems.rexKoth.util.TimeFormat;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

/**
 * %rexkoth_active%, %rexkoth_capper%, %rexkoth_next_in% and the rest. See docs/reference/placeholders.md.
 */
public final class RexKothPlaceholders extends PlaceholderExpansion {

    private final RexKoth plugin;

    public RexKothPlaceholders(RexKoth plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "rexkoth";
    }

    @Override
    public @NotNull String getAuthor() {
        return "RexSystems";
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        Settings s = plugin.getConfigManager().settings();
        KothManager manager = plugin.koth();
        String key = params.toLowerCase(Locale.ROOT);

        if (key.startsWith("top_")) {
            return top(key, manager);
        }
        if (key.startsWith("next_")) {
            return next(key, s, manager);
        }

        ActiveKoth active = manager.active();
        long now = System.currentTimeMillis();
        String none = s.message("none");
        switch (key) {
            case "active" -> {
                return String.valueOf(active != null);
            }
            case "name" -> {
                return active == null ? none : active.zone().name();
            }
            case "display" -> {
                return active == null ? none : KothManager.plain(active.zone().displayName());
            }
            case "world" -> {
                return active == null ? none : active.zone().world();
            }
            case "x", "y", "z" -> {
                return active == null ? "" : manager.location(active.zone(), java.util.Map.of()).get(key);
            }
            case "capper" -> {
                return active == null || active.capperName() == null ? none : active.capperName();
            }
            case "contested" -> {
                return String.valueOf(active != null && active.contested());
            }
            case "time_left" -> {
                return active == null ? "" : TimeFormat.clock(active.secondsLeft());
            }
            case "time_left_seconds" -> {
                return active == null ? "0" : String.valueOf(active.secondsLeft());
            }
            case "progress_percent" -> {
                return active == null ? "0" : String.valueOf(Math.round(active.fraction() * 100));
            }
            case "event_left" -> {
                if (active == null) {
                    return "";
                }
                long left = active.eventSecondsLeft(now);
                return left < 0 ? s.message("no-limit") : TimeFormat.clock(left);
            }
            default -> {
            }
        }

        if (player == null) {
            return "";
        }
        PlayerStats stats = manager.stats().getIfPresent(player.getUniqueId());
        return switch (key) {
            case "capping" -> String.valueOf(active != null && player.getUniqueId().equals(active.capperId()));
            case "in_zone" -> String.valueOf(active != null && active.isInside(player.getUniqueId()));
            case "captures" -> String.valueOf(stats == null ? 0 : stats.captures());
            case "events" -> String.valueOf(stats == null ? 0 : stats.events());
            case "time_capping" -> TimeFormat.words(stats == null ? 0 : stats.secondsCapping());
            case "rank" -> {
                int rank = manager.stats().rank(player.getUniqueId());
                yield rank == 0 ? "" : String.valueOf(rank);
            }
            default -> null;
        };
    }

    private static String next(String key, Settings s, KothManager manager) {
        Schedule.Occurrence next = manager.next();
        String none = s.message("none");
        return switch (key) {
            case "next_name" -> next == null ? none : KothManager.plain(manager.upcomingName(next));
            case "next_time" -> next == null ? none : s.dateFormat().format(next.when());
            case "next_in" -> next == null ? none : TimeFormat.words(seconds(s, next));
            case "next_in_clock" -> next == null ? none : TimeFormat.clock(seconds(s, next));
            case "next_in_seconds" -> next == null ? "-1" : String.valueOf(seconds(s, next));
            default -> null;
        };
    }

    private static long seconds(Settings s, Schedule.Occurrence next) {
        return Math.max(0, ChronoUnit.SECONDS.between(ZonedDateTime.now(s.timezone()), next.when()));
    }

    /**
     * top_&lt;n&gt;_name, top_&lt;n&gt;_captures
     */
    private static String top(String key, KothManager manager) {
        String[] parts = key.split("_", 3);
        if (parts.length < 3) {
            return null;
        }
        int position;
        try {
            position = Integer.parseInt(parts[1]);
        } catch (NumberFormatException ex) {
            return null;
        }
        List<PlayerStats> sorted = manager.stats().top();
        PlayerStats value = position >= 1 && position <= sorted.size() ? sorted.get(position - 1) : null;
        return switch (parts[2]) {
            case "name" -> value == null ? "-" : value.name();
            case "captures" -> value == null ? "0" : String.valueOf(value.captures());
            default -> null;
        };
    }
}
