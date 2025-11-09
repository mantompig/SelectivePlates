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
            sendSummaryStatus(sender);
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
                if (args.length > 1 && args[1].equalsIgnoreCase("full")) {
                    sendFullStatus(sender);
                } else {
                    sendSummaryStatus(sender);
                }
                return true;

            case "full":
            case "statusfull":
                sendFullStatus(sender);
                return true;

            default:
                sender.sendMessage(ChatColor.YELLOW + "[SelectivePlates] Usage: /" + label + " <reload|status|status full|full>");
                return true;
        }
    }

    // === Status views ===

    /**
     * Concise view:
     * - Shows debug flags
     * - Shows only plate groups where enabled = true
     * - If none enabled, clearly states "all vanilla"
     */
    private void sendSummaryStatus(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "===== SelectivePlates Status =====");

        // Debug
        sender.sendMessage(colorizeSetting("Debug enabled: ", debugEnabled));
        sender.sendMessage(colorizeSetting("Debug log plate checks: ", debugLogPlateChecks));
        sender.sendMessage(colorizeSetting("Debug include entities: ", debugIncludeEntities));

        // Overridden groups
        List<String> overriddenLines = new ArrayList<>();

        for (PlateType type : PlateType.values()) {
            PlateConfig cfg = plateConfigs.get(type);
            if (cfg == null || !cfg.isEnabled()) {
                continue;
            }

            String allowed = buildAllowedCategoriesSummary(cfg);
            overriddenLines.add(ChatColor.YELLOW + "- " + type.getConfigKey() + ": "
                    + ChatColor.GREEN + "ENABLED "
                    + ChatColor.GRAY + "(" + allowed + ")");
        }

        if (overriddenLines.isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "Overridden plate groups: "
                    + ChatColor.GREEN + "None "
                    + ChatColor.GRAY + "(all plates are vanilla)");
        } else {
            sender.sendMessage(ChatColor.YELLOW + "Overridden plate groups:");
            for (String line : overriddenLines) {
                sender.sendMessage(line);
            }
        }

        sender.sendMessage(ChatColor.DARK_GRAY + "Use " + ChatColor.YELLOW + "/selectiveplates status full"
                + ChatColor.DARK_GRAY + " for detailed per-plate flags.");
    }

    /**
     * Full verbose view of all plate configs.
     */
    private void sendFullStatus(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "===== SelectivePlates Full Status =====");

        for (PlateType type : PlateType.values()) {
            PlateConfig cfg = plateConfigs.get(type);
            if (cfg == null) {
                continue;
            }

            String headerColor = cfg.isEnabled() ? ChatColor.GREEN.toString() : ChatColor.RED.toString();
            sender.sendMessage(headerColor + type.getConfigKey()
                    + ChatColor.GRAY + " (enabled=" + cfg.isEnabled() + ")");

            // List allowed categories (for readability, only those set true)
            String allowed = buildAllowedCategoriesSummary(cfg);
            sender.sendMessage(ChatColor.DARK_GRAY + "  allowed: "
                    + (allowed.isEmpty() ? ChatColor.RED + "none" : ChatColor.YELLOW + allowed));
        }

        // Debug at end
        sender.sendMessage(colorizeSetting("Debug enabled: ", debugEnabled));
        sender.sendMessage(colorizeSetting("Debug log plate checks: ", debugLogPlateChecks));
        sender.sendMessage(colorizeSetting("Debug include entities: ", debugIncludeEntities));
    }

    private String buildAllowedCategoriesSummary(PlateConfig cfg) {
        List<String> list = new ArrayList<>();

        if (cfg.isPlayers()) list.add("players");
        if (cfg.isHostileMobs()) list.add("hostile_mobs");
        if (cfg.isPassiveMobs()) list.add("passive_mobs");
        if (cfg.isVillagers()) list.add("villagers");
        if (cfg.isArmorStands()) list.add("armor_stands");
        if (cfg.isItems()) list.add("items");
        if (cfg.isProjectiles()) list.add("projectiles");
        if (cfg.isVehicles()) list.add("vehicles");
        if (cfg.isOtherLiving()) list.add("other_living");

        return String.join(", ", list);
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

        // First arg
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            List<String> suggestions = new ArrayList<>();

            if ("reload".startsWith(prefix)) suggestions.add("reload");
            if ("status".startsWith(prefix)) suggestions.add("status");
            if ("full".startsWith(prefix)) suggestions.add("full");

            return suggestions;
        }

        // Second arg for "status"
        if (args.length == 2 && args[0].equalsIgnoreCase("status")) {
            String prefix = args[1].toLowerCase();
            List<String> suggestions = new ArrayList<>();
            if ("full".startsWith(prefix)) suggestions.add("full");
            return suggestions;
        }

        return List.of();
    }
}
