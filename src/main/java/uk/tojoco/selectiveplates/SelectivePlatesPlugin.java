package uk.tojoco.selectiveplates;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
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

    // === Config helpers ===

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

    // === Command handling ===

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // We only have one main command: /selectiveplates (aliases: /sp, /spl)
        if (!command.getName().equalsIgnoreCase("selectiveplates")) {
            return false;
        }

        if (args.length == 0 || !args[0].equalsIgnoreCase("reload")) {
            sender.sendMessage(ChatColor.YELLOW + "[SelectivePlates] Usage: /" + label + " reload");
            return true;
        }

        if (!sender.hasPermission("selectiveplates.reload")) {
            sender.sendMessage(ChatColor.RED + "[SelectivePlates] You do not have permission to do that.");
            return true;
        }

        // Reload the config from disk
        reloadConfig();

        sender.sendMessage(ChatColor.GREEN + "[SelectivePlates] Configuration reloaded.");
        getLogger().info("Configuration reloaded by " + sender.getName());

        return true;
    }
}
