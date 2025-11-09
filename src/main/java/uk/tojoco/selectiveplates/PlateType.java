package uk.tojoco.selectiveplates;

import org.bukkit.Material;

public enum PlateType {
    WOODEN("wooden"),
    STONE("stone"),
    POLISHED_BLACKSTONE("polished_blackstone"),
    LIGHT_WEIGHTED("light_weighted"),
    HEAVY_WEIGHTED("heavy_weighted");

    private final String configKey;

    PlateType(String configKey) {
        this.configKey = configKey;
    }

    public String getConfigKey() {
        return configKey;
    }

    public static PlateType fromMaterial(Material type) {
        if (type == Material.STONE_PRESSURE_PLATE) {
            return STONE;
        }
        if (type == Material.POLISHED_BLACKSTONE_PRESSURE_PLATE) {
            return POLISHED_BLACKSTONE;
        }
        if (type == Material.LIGHT_WEIGHTED_PRESSURE_PLATE) {
            return LIGHT_WEIGHTED;
        }
        if (type == Material.HEAVY_WEIGHTED_PRESSURE_PLATE) {
            return HEAVY_WEIGHTED;
        }

        // Treat all other pressure plates as "wooden group"
        if (type.name().endsWith("_PRESSURE_PLATE")) {
            return WOODEN;
        }

        return null; // Not a plate we handle
    }
}
