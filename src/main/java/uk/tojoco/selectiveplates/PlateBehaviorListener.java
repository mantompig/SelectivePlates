package uk.tojoco.selectiveplates;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public class PlateBehaviorListener implements Listener {

    private final SelectivePlatesPlugin plugin;
    private final Logger logger;

    public PlateBehaviorListener(SelectivePlatesPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    @EventHandler
    public void onRedstoneChange(BlockRedstoneEvent event) {
        Block block = event.getBlock();
        Material material = block.getType();

        PlateType plateType = PlateType.fromMaterial(material);
        if (plateType == null) {
            return; // Not a plate we manage
        }

        PlateConfig cfg = plugin.getPlateConfig(plateType);
        if (cfg == null || !cfg.isEnabled()) {
            return; // Leave vanilla behavior untouched
        }

        // Build bounding box over plate surface
        double x = block.getX();
        double y = block.getY();
        double z = block.getZ();

        BoundingBox box = new BoundingBox(
                x + 0.0001,
                y + 0.0001,
                z + 0.0001,
                x + 0.9999,
                y + 0.5,
                z + 0.9999
        );

        World world = block.getWorld();

        // Category presence flags (for non-weighted plates)
        boolean foundPlayers = false;
        boolean foundHostile = false;
        boolean foundPassive = false;
        boolean foundVillagers = false;
        boolean foundArmorStands = false;
        boolean foundItems = false;
        boolean foundProjectiles = false;
        boolean foundVehicles = false;
        boolean foundOtherLiving = false;

        // Category counts (for weighted plates)
        int countPlayers = 0;
        int countHostile = 0;
        int countPassive = 0;
        int countVillagers = 0;
        int countArmorStands = 0;
        int countItems = 0;
        int countProjectiles = 0;
        int countVehicles = 0;
        int countOtherLiving = 0;

        boolean debug = plugin.isDebugEnabled();
        boolean debugChecks = plugin.isDebugLogPlateChecks();
        boolean debugEntities = plugin.isDebugIncludeEntities();

        List<String> debugEntityNames = debugEntities ? new ArrayList<>() : null;

        for (Entity entity : world.getNearbyEntities(box)) {

            // Items
            if (entity instanceof Item) {
                foundItems = true;
                countItems++;
                if (debugEntities) debugEntityNames.add("Item");
                continue;
            }

            // Projectiles
            if (entity instanceof Projectile) {
                foundProjectiles = true;
                countProjectiles++;
                if (debugEntities) debugEntityNames.add("Projectile:" + entity.getType().name());
                continue;
            }

            // Vehicles
            if (entity instanceof Vehicle) {
                foundVehicles = true;
                countVehicles++;
                if (debugEntities) debugEntityNames.add("Vehicle:" + entity.getType().name());
                continue;
            }

            // Living entities (players, mobs, etc.)
            if (entity instanceof LivingEntity living) {

                // Armor stands
                if (living instanceof ArmorStand) {
                    foundArmorStands = true;
                    countArmorStands++;
                    if (debugEntities) debugEntityNames.add("ArmorStand");
                    continue;
                }

                // Players
                if (living instanceof Player player) {
                    foundPlayers = true;
                    countPlayers++;
                    if (debugEntities) debugEntityNames.add("Player:" + player.getName());
                    continue;
                }

                // Villager-like
                if (living instanceof Villager || living instanceof WanderingTrader) {
                    foundVillagers = true;
                    countVillagers++;
                    if (debugEntities) debugEntityNames.add("VillagerLike:" + living.getType().name());
                    continue;
                }

                // Hostile
                if (isHostile(living)) {
                    foundHostile = true;
                    countHostile++;
                    if (debugEntities) debugEntityNames.add("Hostile:" + living.getType().name());
                    continue;
                }

                // Passive
                if (isPassive(living)) {
                    foundPassive = true;
                    countPassive++;
                    if (debugEntities) debugEntityNames.add("Passive:" + living.getType().name());
                    continue;
                }

                // Other living entities
                foundOtherLiving = true;
                countOtherLiving++;
                if (debugEntities) debugEntityNames.add("OtherLiving:" + living.getType().name());
            }
        }

        int desiredPower;

        // Weighted plates: keep analog, filtered by allowed categories
        if (plateType == PlateType.LIGHT_WEIGHTED || plateType == PlateType.HEAVY_WEIGHTED) {
            int totalAllowed = 0;

            if (cfg.isPlayers()) totalAllowed += countPlayers;
            if (cfg.isHostileMobs()) totalAllowed += countHostile;
            if (cfg.isPassiveMobs()) totalAllowed += countPassive;
            if (cfg.isVillagers()) totalAllowed += countVillagers;
            if (cfg.isArmorStands()) totalAllowed += countArmorStands;
            if (cfg.isItems()) totalAllowed += countItems;
            if (cfg.isProjectiles()) totalAllowed += countProjectiles;
            if (cfg.isVehicles()) totalAllowed += countVehicles;
            if (cfg.isOtherLiving()) totalAllowed += countOtherLiving;

            if (plateType == PlateType.LIGHT_WEIGHTED) {
                // Vanilla-style: 1 entity = 1 strength, capped at 15
                desiredPower = Math.min(15, totalAllowed);
            } else {
                // Heavy weighted: vanilla scales more slowly.
                // Here: 10 entities per 1 strength (capped 15).
                // Adjust if you ever want to mimic exact Mojang formula differently.
                int strength = (int) Math.ceil(totalAllowed / 10.0);
                desiredPower = Math.max(0, Math.min(15, strength));
            }

        } else {
            // Non-weighted plates: simple boolean logic
            boolean shouldPower = false;

            if (cfg.isPlayers() && foundPlayers) shouldPower = true;
            if (cfg.isHostileMobs() && foundHostile) shouldPower = true;
            if (cfg.isPassiveMobs() && foundPassive) shouldPower = true;
            if (cfg.isVillagers() && foundVillagers) shouldPower = true;
            if (cfg.isArmorStands() && foundArmorStands) shouldPower = true;
            if (cfg.isItems() && foundItems) shouldPower = true;
            if (cfg.isProjectiles() && foundProjectiles) shouldPower = true;
            if (cfg.isVehicles() && foundVehicles) shouldPower = true;
            if (cfg.isOtherLiving() && foundOtherLiving) shouldPower = true;

            desiredPower = shouldPower ? 15 : 0;
        }

        if (event.getNewCurrent() != desiredPower) {
            if (debug && debugChecks) {
                logger.info("[SelectivePlates] Plate " + plateType.getConfigKey() + " at " +
                        block.getX() + "," + block.getY() + "," + block.getZ() +
                        " (" + material + ") changed from " +
                        event.getNewCurrent() + " to " + desiredPower + ".");

                if (debugEntities && debugEntityNames != null && !debugEntityNames.isEmpty()) {
                    logger.info("[SelectivePlates]   Entities: " + String.join(", ", debugEntityNames));
                }
            }

            event.setNewCurrent(desiredPower);

        } else if (debug && debugChecks && desiredPower > 0 && debugEntities
                && debugEntityNames != null && !debugEntityNames.isEmpty()) {

            logger.info("[SelectivePlates] Plate " + plateType.getConfigKey() + " at " +
                    block.getX() + "," + block.getY() + "," + block.getZ() +
                    " remains at " + desiredPower +
                    " with entities: " + String.join(", ", debugEntityNames));
        }
    }

    private boolean isHostile(LivingEntity e) {
        return e instanceof Monster
                || e instanceof Slime
                || e instanceof MagmaCube
                || e instanceof Phantom
                || e instanceof Hoglin
                || e instanceof Zoglin
                || e instanceof Ghast
                || e instanceof Ravager;
    }

    private boolean isPassive(LivingEntity e) {
        return e instanceof Animals
                || e instanceof Allay
                || e instanceof Golem
                || e instanceof WaterMob
                || e instanceof Ambient;
    }
}
