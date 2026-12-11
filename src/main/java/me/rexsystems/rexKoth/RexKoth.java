package me.rexsystems.rexKoth;

import me.rexsystems.rexKoth.command.KothCommand;
import me.rexsystems.rexKoth.config.ConfigManager;
import me.rexsystems.rexKoth.koth.KothManager;
import me.rexsystems.rexKoth.koth.Selections;
import me.rexsystems.rexKoth.koth.StatsManager;
import me.rexsystems.rexKoth.koth.StatsStore;
import me.rexsystems.rexKoth.koth.Wand;
import me.rexsystems.rexKoth.koth.ZoneStore;
import me.rexsystems.rexKoth.listener.KothListener;
import me.rexsystems.rexKoth.papi.RexKothPlaceholders;
import org.bstats.bukkit.Metrics;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class RexKoth extends JavaPlugin {

    private static final int BSTATS_PLUGIN_ID = 36007;

    private ConfigManager configManager;
    private KothManager koth;
    private Selections selections;
    private Wand wand;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.load();

        ZoneStore zones = new ZoneStore(new File(getDataFolder(), "zones.yml"), getLogger());
        zones.load();
        StatsManager stats = new StatsManager();
        StatsStore statsStore = new StatsStore(new File(getDataFolder(), "data.yml"), getLogger());
        statsStore.load(stats);

        this.selections = new Selections();
        this.wand = new Wand(this);
        this.koth = new KothManager(this, zones, stats, statsStore);

        getServer().getPluginManager().registerEvents(new KothListener(this), this);

        KothCommand command = new KothCommand(this);
        PluginCommand pluginCommand = getCommand("rexkoth");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new RexKothPlaceholders(this).register();
        }

        koth.begin();
        new Metrics(this, BSTATS_PLUGIN_ID);
        getLogger().info("RexKoth enabled with " + zones.all().size() + " zone(s).");
    }

    @Override
    public void onDisable() {
        if (koth != null) {
            koth.shutdown();
        }
        getLogger().info("RexKoth disabled.");
    }

    public void reloadPlugin() {
        configManager.reload();
        koth.zones().load();
        koth.settingsChanged();
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public KothManager koth() {
        return koth;
    }

    public Selections selections() {
        return selections;
    }

    public Wand wand() {
        return wand;
    }
}
