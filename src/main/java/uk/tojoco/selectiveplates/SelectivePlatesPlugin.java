package uk.tojoco.selectiveplates;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public class SelectivePlatesPlugin extends JavaPlugin implements TabCompleter {

    private static SelectivePlatesPlugin instance;

    @Override
    public void onEnable() {
        instance = this;

        // Create config.yml if it doesn't exist
        saveDefaultConfig();

        getLogger().info("SelectivePlates enabled");
        getServer().getPluginManager().registerEvents(new PlateBehaviorListener(this), this);

        // Register tab-completer for our main command
        if (getCommand("selectiveplates") != null) {
            getCommand("selectiveplates").setTabCompleter(this);
        }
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
        if (!command.getName().equalsIgnoreCase("selectiveplates")) {
            return false;
        }

        if (!sender.hasPermission("selectiveplates.reload")) {
            sender.sendMessage(ChatColor.RED + "[SelectivePlates] You do not have permission to use this command.");
            return true;
        }

        // No args -> show status
        if (args.length == 0) {
            sendStatus(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "reload":
                reloadConfig();
                sender.sendMessage(ChatColor.GREEN + "[SelectivePlates] Configuration reloaded.");
                getLogger().info("Configuration reloaded by " + sender.getName());
                return true;

            case "status":
                sendStatus(sender);
                return true;

            default:
                sender.sendMessage(ChatColor.YELLOW + "[SelectivePlates] Usage: /" + label + " <reload|status>");
                return true;
        }
    }

    private void sendStatus(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "===== SelectivePlates Status =====");
        sender.sendMessage(colorizeSetting("Stone plates only mobs: ", stoneOnlyMobsEnabled()));
        sender.sendMessage(colorizeSetting("Polished blackstone only players: ", polishedOnlyPlayersEnabled()));
        sender.sendMessage(colorizeSetting("Ignore armor stands: ", ignoreArmorStands()));
        sender.sendMessage(colorizeSetting("Debug enabled: ", debugEnabled()));
        sender.sendMessage(colorizeSetting("Debug log plate checks: ", debugLogPlateChecks()));
        sender.sendMessage(colorizeSetting("Debug include entities: ", debugIncludeEntities()));
    }

    private String colorizeSetting(String label, boolean value) {
        return ChatColor.YELLOW + label + (value ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF");
    }

    // === Tab completion ===

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equalsIgnoreCase("selectiveplates")) {
            return null;
        }

        if (!sender.hasPermission("selectiveplates.reload")) {
            return List.of();
        }

        // First argument suggestions
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            List<String> suggestions = new ArrayList<>();

            if ("reload".startsWith(prefix)) {
                suggestions.add("reload");
            }
            if ("status".startsWith(prefix)) {
                suggestions.add("status");
            }

            return suggestions;
        }

        // No further sub-args right now
        return List.of();
    }
}
