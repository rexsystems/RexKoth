package me.rexsystems.rexKoth.koth;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Reads and writes player stats in {@code data.yml}.
 */
public final class StatsStore {

    private final File file;
    private final Logger logger;
    private final Object writeLock = new Object();

    public StatsStore(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    public void load(StatsManager manager) {
        List<PlayerStats> values = new ArrayList<>();
        if (file.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            ConfigurationSection section = yaml.getConfigurationSection("stats");
            if (section != null) {
                for (String key : section.getKeys(false)) {
                    UUID id;
                    try {
                        id = UUID.fromString(key);
                    } catch (IllegalArgumentException ex) {
                        continue;
                    }
                    ConfigurationSection entry = section.getConfigurationSection(key);
                    if (entry == null) {
                        continue;
                    }
                    PlayerStats value = new PlayerStats(id, entry.getString("name", "?"));
                    value.restore(entry.getInt("captures", 0), entry.getLong("seconds-capping", 0L),
                            entry.getInt("events", 0), entry.getLong("last-capture", 0L));
                    values.add(value);
                }
            }
        }
        manager.load(values);
    }

    public void save(StatsManager manager) {
        synchronized (writeLock) {
            YamlConfiguration yaml = new YamlConfiguration();
            for (PlayerStats value : manager.all()) {
                String base = "stats." + value.id();
                yaml.set(base + ".name", value.name());
                yaml.set(base + ".captures", value.captures());
                yaml.set(base + ".seconds-capping", value.secondsCapping());
                yaml.set(base + ".events", value.events());
                yaml.set(base + ".last-capture", value.lastCapture());
            }
            try {
                YamlFiles.write(file, yaml);
            } catch (IOException ex) {
                logger.warning("Could not save " + file.getName() + ": " + ex.getMessage());
            }
        }
    }
}
