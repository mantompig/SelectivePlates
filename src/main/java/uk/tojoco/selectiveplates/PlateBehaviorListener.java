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
            return; // Not a plate we care about
        }

        PlateConfig cfg = plugin.getPlateConfig(plateType);
        if (cfg == null || !cfg.isEnabled()) {
            return; // Leave vanilla behavior
        }

        // Build bounding box over the plate surface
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

        boolean foundPlayers = false;
        boolean foundHostile = false;
        boolean foundPassive = false;
        boolean foundVillagers = false;
        boolean foundArmorStands = false;
        boolean foundItems = false;
        boolean foundProjectiles = false;
        boolean foundVehicles = false;
        boolean foundOtherLiving = false;

        boolean debug = plugin.isDebugEnabled();
        boolean debugChecks = plugin.isDebugLogPlateChecks();
        boolean debugEntities = plugin.isDebugIncludeEntities();

        List<String> debugEntityNames = debugEntities ? new ArrayList<>() : null;

        for (Entity entity : world.getNearbyEntities(box)) {
            // Items
            if (entity instanceof Item) {
                foundItems = true;
                if (debugEntities) debugEntityNames.add("Item");
                continue;
            }

            // Projectiles (arrows, snowballs, etc.)
            if (entity instanceof Projectile) {
                foundProjectiles = true;
                if (debugEntities) debugEntityNames.add("Projectile:" + entity.getType().name());
                continue;
            }

            // Vehicles (boats, minecarts, etc.)
            if (entity instanceof Vehicle) {
                foundVehicles = true;
                if (debugEntities) debugEntityNames.add("Vehicle:" + entity.getType().name());
                continue;
            }

            // Living entities & armor stands
            if (entity instanceof LivingEntity living) {

                // Armor stand special case
                if (living instanceof ArmorStand) {
                    foundArmorStands = true;
                    if (debugEntities) debugEntityNames.add("ArmorStand");
                    continue;
                }

                // Players
                if (living instanceof Player player) {
                    foundPlayers = true;
                    if (debugEntities) debugEntityNames.add("Player:" + player.getName());
                    continue;
                }

                // Villagers / traders
                if (living instanceof Villager || living instanceof WanderingTrader) {
                    foundVillagers = true;
                    if (debugEntities) debugEntityNames.add("VillagerLike:" + living.getType().name());
                    continue;
                }

                // Hostile mobs (broadly)
                if (isHostile(living)) {
                    foundHostile = true;
                    if (debugEntities) debugEntityNames.add("Hostile:" + living.getType().name());
                    continue;
                }

                // Passive mobs (animals, ambient, water, golems etc.)
                if (isPassive(living)) {
                    foundPassive = true;
                    if (debugEntities) debugEntityNames.add("Passive:" + living.getType().name());
                    continue;
                }

                // Anything else living that didn't match above categories
                foundOtherLiving = true;
                if (debugEntities) debugEntityNames.add("OtherLiving:" + living.getType().name());
            }
        }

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

        int desiredPower = shouldPower ? 15 : 0;

        if (event.getNewCurrent() != desiredPower) {
            if (debug && debugChecks) {
                logger.info("[SelectivePlates] Plate " + plateType.getConfigKey() + " at " +
                        block.getX() + "," + block.getY() + "," + block.getZ() +
                        " (" + material + ") " +
                        "changed from " + event.getNewCurrent() + " to " + desiredPower + ".");
                if (debugEntities && debugEntityNames != null && !debugEntityNames.isEmpty()) {
                    logger.info("[SelectivePlates]   Entities: " + String.join(", ", debugEntityNames));
                }
            }
            event.setNewCurrent(desiredPower);
        } else if (debug && debugChecks && shouldPower && debugEntities
                && debugEntityNames != null && !debugEntityNames.isEmpty()) {
            logger.info("[SelectivePlates] Plate " + plateType.getConfigKey() + " at " +
                    block.getX() + "," + block.getY() + "," + block.getZ() +
                    " remains at " + desiredPower +
                    " with entities: " + String.join(", ", debugEntityNames));
        }
    }

    private boolean isHostile(LivingEntity e) {
        // Covers most hostile mobs via Monster + a few extras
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
        // Broad stroke: animals, ambient, water creatures, golems, allay, etc.
        return e instanceof Animals
                || e instanceof Allay
                || e instanceof Golem
                || e instanceof WaterMob
                || e instanceof Ambient;
    }
}
