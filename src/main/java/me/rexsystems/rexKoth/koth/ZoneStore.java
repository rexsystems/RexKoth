package me.rexsystems.rexKoth.koth;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Keeps the hills from {@code zones.yml}. Owners may edit the file by hand and run /koth reload.
 */
public final class ZoneStore {

    private final File file;
    private final Logger logger;
    private final Object writeLock = new Object();
    private final Map<String, KothZone> zones = new ConcurrentHashMap<>();

    public ZoneStore(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    public void load() {
        zones.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("zones");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) {
                continue;
            }
            String world = entry.getString("world");
            if (world == null || world.isBlank()) {
                logger.warning("Zone " + key + " in zones.yml has no world. Skipped.");
                continue;
            }
            BigDecimal money = null;
            List<String> commands = null;
            ConfigurationSection rewards = entry.getConfigurationSection("rewards");
            if (rewards != null) {
                if (rewards.isSet("money")) {
                    money = decimal(rewards.get("money"));
                }
                if (rewards.isSet("commands")) {
                    commands = rewards.getStringList("commands");
                }
            }
            KothZone zone = new KothZone(
                    key,
                    entry.getString("display-name"),
                    world,
                    entry.getInt("min.x"), entry.getInt("min.y"), entry.getInt("min.z"),
                    entry.getInt("max.x"), entry.getInt("max.y"), entry.getInt("max.z"),
                    entry.getInt("capture-seconds", 0),
                    money,
                    commands
            );
            zones.put(zone.name(), zone);
        }
    }

    public void save() {
        synchronized (writeLock) {
            YamlConfiguration yaml = new YamlConfiguration();
            List<KothZone> sorted = new ArrayList<>(zones.values());
            sorted.sort((a, b) -> a.name().compareTo(b.name()));
            for (KothZone zone : sorted) {
                String base = "zones." + zone.name();
                yaml.set(base + ".display-name", zone.displayName());
                yaml.set(base + ".world", zone.world());
                yaml.set(base + ".min.x", zone.minX());
                yaml.set(base + ".min.y", zone.minY());
                yaml.set(base + ".min.z", zone.minZ());
                yaml.set(base + ".max.x", zone.maxX());
                yaml.set(base + ".max.y", zone.maxY());
                yaml.set(base + ".max.z", zone.maxZ());
                yaml.set(base + ".capture-seconds", zone.captureSeconds());
                if (zone.money() != null) {
                    yaml.set(base + ".rewards.money", zone.money().toPlainString());
                }
                if (zone.commands() != null) {
                    yaml.set(base + ".rewards.commands", zone.commands());
                }
            }
            try {
                YamlFiles.write(file, yaml);
            } catch (IOException ex) {
                logger.warning("Could not save " + file.getName() + ": " + ex.getMessage());
            }
        }
    }

    public KothZone get(String name) {
        return name == null ? null : zones.get(name.toLowerCase(Locale.ROOT));
    }

    public void put(KothZone zone) {
        zones.put(zone.name(), zone);
    }

    public KothZone remove(String name) {
        return name == null ? null : zones.remove(name.toLowerCase(Locale.ROOT));
    }

    public Collection<KothZone> all() {
        List<KothZone> sorted = new ArrayList<>(zones.values());
        sorted.sort((a, b) -> a.name().compareTo(b.name()));
        return sorted;
    }

    public List<String> names() {
        List<String> names = new ArrayList<>();
        for (KothZone zone : all()) {
            names.add(zone.name());
        }
        return names;
    }

    private static BigDecimal decimal(Object raw) {
        if (raw == null) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(raw.toString().trim());
            return value.signum() < 0 ? BigDecimal.ZERO : value;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
