package uk.tojoco.selectiveplates;

import org.bukkit.plugin.java.JavaPlugin;

public class SelectivePlatesPlugin extends JavaPlugin {

    private static SelectivePlatesPlugin instance;

    @Override
    public void onEnable() {
        instance = this;

        // Create config.yml if it doesn't exist
        saveDefaultConfig();

        getLogger().info("SelectivePlates enabled");
        getServer().getPluginManager().registerEvents(new PlateBehaviorListener(this), this);
    }

    @Override
    public void onDisable() {
        getLogger().info("SelectivePlates disabled");
    }

    public static SelectivePlatesPlugin getInstance() {
        return instance;
    }

    // Convenience getters so the listener code stays readable

    public boolean stoneOnlyMobsEnabled() {
        return getConfig().getBoolean("plates.stone_only_mobs", true);
    }

    public boolean polishedOnlyPlayersEnabled() {
        return getConfig().getBoolean("plates.polished_blackstone_only_players", true);
    }

    public boolean ignoreArmorStands() {
        return getConfig().getBoolean("ignore_armor_stands", true);
    }

    public boolean debugEnabled() {
        return getConfig().getBoolean("debug.enabled", false);
    }

    public boolean debugLogPlateChecks() {
        return getConfig().getBoolean("debug.log_plate_checks", false);
    }

    public boolean debugIncludeEntities() {
        return getConfig().getBoolean("debug.include_entities", false);
    }
}
