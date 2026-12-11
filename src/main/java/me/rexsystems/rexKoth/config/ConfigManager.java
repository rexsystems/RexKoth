package me.rexsystems.rexKoth.config;

import me.rexsystems.rexKoth.RexKoth;
import me.rexsystems.rexKoth.koth.Schedule;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ConfigManager {

    private final RexKoth plugin;
    private volatile Settings settings;

    public ConfigManager(RexKoth plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        new ConfigAutoUpdater(plugin).update();
        plugin.reloadConfig();
        this.settings = read(plugin.getConfig());
    }

    public void reload() {
        load();
    }

    public Settings settings() {
        return settings;
    }

    private Settings read(FileConfiguration config) {
        Map<String, String> messages = new HashMap<>();
        ConfigurationSection messageSection = config.getConfigurationSection("messages");
        if (messageSection != null) {
            for (String key : messageSection.getKeys(false)) {
                if (messageSection.isString(key)) {
                    messages.put(key, messageSection.getString(key, ""));
                }
            }
        }
        messages.putIfAbsent("prefix", "<dark_gray>[<gold>KOTH</gold>]</dark_gray> ");
        messages.putIfAbsent("none", "None");
        messages.putIfAbsent("random", "Random");
        messages.putIfAbsent("no-limit", "no limit");

        Set<String> ignored = new HashSet<>();
        for (String mode : config.getStringList("settings.ignored-gamemodes")) {
            if (mode != null && !mode.isBlank()) {
                ignored.add(mode.trim().toUpperCase(Locale.ROOT));
            }
        }

        List<Long> announce = new ArrayList<>();
        for (Object raw : config.getList("schedule.announce-before", List.of())) {
            try {
                long value = Long.parseLong(String.valueOf(raw).trim());
                if (value > 0) {
                    announce.add(value);
                }
            } catch (NumberFormatException ignoredValue) {
                plugin.getLogger().warning("schedule.announce-before has a bad value: " + raw);
            }
        }

        BigDecimal money = decimal(config.get("rewards.money"), "0");
        if (money.signum() < 0) {
            money = BigDecimal.ZERO;
        }

        return new Settings(
                Math.max(1, config.getInt("settings.capture-seconds", 180)),
                Math.max(0, config.getInt("settings.max-duration-minutes", 30)),
                config.getBoolean("settings.reset-on-leave", true),
                Set.copyOf(ignored),
                !"full".equalsIgnoreCase(config.getString("settings.number-format", "short")),
                config.getString("settings.currency-format", "${amount}"),
                Math.max(1, Math.min(100, config.getInt("settings.top-size", 10))),
                dateFormat(config.getString("settings.date-format", "EEE HH:mm")),
                config.getBoolean("schedule.enabled", true),
                timezone(config.getString("schedule.timezone", "")),
                Math.max(0, config.getInt("schedule.min-players", 0)),
                List.copyOf(announce),
                readSchedule(config),
                money,
                List.copyOf(config.getStringList("rewards.commands")),
                config.getBoolean("bossbar.enabled", true),
                "world".equalsIgnoreCase(config.getString("bossbar.show-to", "all")),
                color(config.getString("bossbar.color"), BossBar.Color.YELLOW),
                color(config.getString("bossbar.contested-color"), BossBar.Color.RED),
                overlay(config.getString("bossbar.overlay")),
                config.getString("bossbar.idle", ""),
                config.getString("bossbar.capturing", ""),
                config.getString("bossbar.contested", ""),
                config.getBoolean("actionbar.enabled", true),
                config.getString("actionbar.capper", ""),
                config.getString("actionbar.contested", ""),
                config.getBoolean("broadcast.capture-started", true),
                config.getBoolean("broadcast.capture-lost", true),
                config.getBoolean("broadcast.contested", false),
                config.getString("wand.material", "BLAZE_ROD"),
                config.getString("wand.name", "<gold>KOTH Wand"),
                List.copyOf(config.getStringList("wand.lore")),
                readSounds(config),
                Map.copyOf(messages),
                List.copyOf(config.getStringList("messages.help")),
                List.copyOf(config.getStringList("messages.help-admin"))
        );
    }

    private Schedule readSchedule(FileConfiguration config) {
        List<Schedule.Entry> entries = new ArrayList<>();
        List<Map<?, ?>> raw = config.getMapList("schedule.events");
        int index = 0;
        for (Map<?, ?> map : raw) {
            index++;
            Object zone = map.get("zone");
            List<String> days = strings(map.get("days"));
            List<String> times = strings(map.get("times"));
            Set<DayOfWeek> parsedDays = Schedule.parseDays(days);
            List<LocalTime> parsedTimes = Schedule.parseTimes(times);
            if (!days.isEmpty() && parsedDays.isEmpty()) {
                plugin.getLogger().warning("schedule.events #" + index + " has no valid days: " + days);
                continue;
            }
            if (parsedTimes.isEmpty()) {
                plugin.getLogger().warning("schedule.events #" + index + " has no valid times. Use 24 hour times like \"18:00\".");
                continue;
            }
            int duration = 0;
            Object rawDuration = map.get("duration");
            if (rawDuration != null) {
                try {
                    duration = Integer.parseInt(String.valueOf(rawDuration).trim());
                } catch (NumberFormatException ex) {
                    plugin.getLogger().warning("schedule.events #" + index + " has a bad duration: " + rawDuration);
                }
            }
            entries.add(new Schedule.Entry(zone == null ? Schedule.RANDOM : String.valueOf(zone),
                    parsedDays, parsedTimes, duration));
        }
        return new Schedule(entries);
    }

    private static List<String> strings(Object raw) {
        List<String> values = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object value : list) {
                if (value != null) {
                    values.add(String.valueOf(value));
                }
            }
        } else if (raw != null) {
            for (String part : String.valueOf(raw).split(",")) {
                if (!part.isBlank()) {
                    values.add(part.trim());
                }
            }
        }
        return values;
    }

    private DateTimeFormatter dateFormat(String pattern) {
        try {
            return DateTimeFormatter.ofPattern(pattern == null || pattern.isBlank() ? "EEE HH:mm" : pattern, Locale.ENGLISH);
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("settings.date-format is not a valid pattern. Using EEE HH:mm.");
            return DateTimeFormatter.ofPattern("EEE HH:mm", Locale.ENGLISH);
        }
    }

    private ZoneId timezone(String raw) {
        if (raw == null || raw.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(raw.trim());
        } catch (Exception ex) {
            plugin.getLogger().warning("schedule.timezone " + raw + " is not a known time zone. Using the server's.");
            return ZoneId.systemDefault();
        }
    }

    private static BossBar.Color color(String raw, BossBar.Color fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return BossBar.Color.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    private static BossBar.Overlay overlay(String raw) {
        if (raw == null || raw.isBlank()) {
            return BossBar.Overlay.PROGRESS;
        }
        try {
            return BossBar.Overlay.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return BossBar.Overlay.PROGRESS;
        }
    }

    private Map<String, SoundSpec> readSounds(FileConfiguration config) {
        Map<String, SoundSpec> sounds = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("sounds");
        if (section == null) {
            return sounds;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection child = section.getConfigurationSection(key);
            if (child == null) {
                continue;
            }
            sounds.put(key.toLowerCase(Locale.ROOT), new SoundSpec(
                    child.getBoolean("enabled", false),
                    child.getString("sound", "ui.button.click"),
                    (float) child.getDouble("volume", 1.0),
                    (float) child.getDouble("pitch", 1.0)
            ));
        }
        return Map.copyOf(sounds);
    }

    private static BigDecimal decimal(Object raw, String fallback) {
        if (raw == null) {
            return new BigDecimal(fallback);
        }
        try {
            return new BigDecimal(raw.toString().trim());
        } catch (NumberFormatException ex) {
            return new BigDecimal(fallback);
        }
    }
}
