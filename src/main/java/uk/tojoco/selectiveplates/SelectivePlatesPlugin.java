package uk.tojoco.selectiveplates;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class SelectivePlatesPlugin extends JavaPlugin implements TabCompleter {

    private static SelectivePlatesPlugin instance;

    private final Map<PlateType, PlateConfig> plateConfigs = new EnumMap<>(PlateType.class);

    private boolean debugEnabled;
    private boolean debugLogPlateChecks;
    private boolean debugIncludeEntities;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        loadSettings();

        getLogger().info("SelectivePlates enabled");
        getServer().getPluginManager().registerEvents(new PlateBehaviorListener(this), this);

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

    // === Settings loading ===

    public void loadSettings() {
        reloadConfig();

        for (PlateType type : PlateType.values()) {
            plateConfigs.put(type, PlateConfig.fromConfig(getConfig(), type));
        }

        debugEnabled = getConfig().getBoolean("debug.enabled", false);
        debugLogPlateChecks = getConfig().getBoolean("debug.log_plate_checks", false);
        debugIncludeEntities = getConfig().getBoolean("debug.include_entities", false);

        getLogger().info("[SelectivePlates] Settings loaded.");
    }

    public PlateConfig getPlateConfig(PlateType type) {
        return plateConfigs.get(type);
    }

    public boolean isDebugEnabled() {
        return debugEnabled;
    }

    public boolean isDebugLogPlateChecks() {
        return debugEnabled && debugLogPlateChecks;
    }

    public boolean isDebugIncludeEntities() {
        return debugEnabled && debugIncludeEntities;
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

        if (args.length == 0) {
            sendStatus(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "reload":
                loadSettings();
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

        for (PlateType type : PlateType.values()) {
            PlateConfig cfg = plateConfigs.get(type);
            if (cfg == null) {
                continue;
            }

            sender.sendMessage(
                    ChatColor.YELLOW + type.getConfigKey() + ": " +
                            (cfg.isEnabled() ? ChatColor.GREEN + "ENABLED" : ChatColor.RED + "disabled") +
                            ChatColor.GRAY + " (" + cfg.toString() + ")"
            );
        }

        sender.sendMessage(colorizeSetting("Debug enabled: ", debugEnabled));
        sender.sendMessage(colorizeSetting("Debug log plate checks: ", debugLogPlateChecks));
        sender.sendMessage(colorizeSetting("Debug include entities: ", debugIncludeEntities));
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

        return List.of();
    }
}
