package uk.tojoco.selectiveplates;

import org.bukkit.configuration.file.FileConfiguration;

public class PlateConfig {

    private final boolean enabled;
    private final boolean players;
    private final boolean hostileMobs;
    private final boolean passiveMobs;
    private final boolean villagers;
    private final boolean armorStands;
    private final boolean items;
    private final boolean projectiles;
    private final boolean vehicles;
    private final boolean otherLiving;

    public PlateConfig(
            boolean enabled,
            boolean players,
            boolean hostileMobs,
            boolean passiveMobs,
            boolean villagers,
            boolean armorStands,
            boolean items,
            boolean projectiles,
            boolean vehicles,
            boolean otherLiving
    ) {
        this.enabled = enabled;
        this.players = players;
        this.hostileMobs = hostileMobs;
        this.passiveMobs = passiveMobs;
        this.villagers = villagers;
        this.armorStands = armorStands;
        this.items = items;
        this.projectiles = projectiles;
        this.vehicles = vehicles;
        this.otherLiving = otherLiving;
    }

    public static PlateConfig fromConfig(FileConfiguration config, PlateType type) {
        String base = "plates." + type.getConfigKey() + ".";
        return new PlateConfig(
                config.getBoolean(base + "enabled", false),
                config.getBoolean(base + "players", true),
                config.getBoolean(base + "hostile_mobs", true),
                config.getBoolean(base + "passive_mobs", true),
                config.getBoolean(base + "villagers", true),
                config.getBoolean(base + "armor_stands", true),
                config.getBoolean(base + "items", true),
                config.getBoolean(base + "projectiles", true),
                config.getBoolean(base + "vehicles", true),
                config.getBoolean(base + "other_living", true)
        );
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isPlayers() {
        return players;
    }

    public boolean isHostileMobs() {
        return hostileMobs;
    }

    public boolean isPassiveMobs() {
        return passiveMobs;
    }

    public boolean isVillagers() {
        return villagers;
    }

    public boolean isArmorStands() {
        return armorStands;
    }

    public boolean isItems() {
        return items;
    }

    public boolean isProjectiles() {
        return projectiles;
    }

    public boolean isVehicles() {
        return vehicles;
    }

    public boolean isOtherLiving() {
        return otherLiving;
    }

    @Override
    public String toString() {
        return "enabled=" + enabled +
                ", players=" + players +
                ", hostile_mobs=" + hostileMobs +
                ", passive_mobs=" + passiveMobs +
                ", villagers=" + villagers +
                ", armor_stands=" + armorStands +
                ", items=" + items +
                ", projectiles=" + projectiles +
                ", vehicles=" + vehicles +
                ", other_living=" + otherLiving;
    }
}
