package uk.tojoco.selectiveplates;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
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
        Material type = block.getType();

        boolean isStonePlate = (type == Material.STONE_PRESSURE_PLATE);
        boolean isBlackstonePlate = (type == Material.POLISHED_BLACKSTONE_PRESSURE_PLATE);

        // Only do anything for our target plate types, and only if their feature is enabled.
        if (!isStonePlate && !isBlackstonePlate) {
            return;
        }

        if (isStonePlate && !plugin.stoneOnlyMobsEnabled()) {
            return; // leave vanilla behavior
        }

        if (isBlackstonePlate && !plugin.polishedOnlyPlayersEnabled()) {
            return; // leave vanilla behavior
        }

        // Build a bounding box directly above the plate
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

        boolean hasPlayer = false;
        boolean hasMob = false;

        // For debug: collect entity info if enabled
        boolean debug = plugin.debugEnabled();
        boolean debugChecks = debug && plugin.debugLogPlateChecks();
        boolean debugEntities = debug && plugin.debugIncludeEntities();

        List<String> debugEntityNames = debugEntities ? new ArrayList<>() : null;

        for (Entity entity : world.getNearbyEntities(box)) {

            if (!(entity instanceof LivingEntity living)) {
                // Ignore non-living entities entirely (items, arrows, minecarts, etc.)
                continue;
            }

            if (living instanceof ArmorStand && plugin.ignoreArmorStands()) {
                // Optionally ignore armor stands via config
                if (debugEntities) {
                    debugEntityNames.add("ArmorStand(ignored)");
                }
                continue;
            }

            if (living instanceof Player) {
                hasPlayer = true;
                if (debugEntities) {
                    debugEntityNames.add("Player:" + ((Player) living).getName());
                }
            } else {
                hasMob = true;
                if (debugEntities) {
                    debugEntityNames.add(living.getType().name());
                }
            }
        }

        boolean shouldBePowered;

        if (isBlackstonePlate) {
            // Only players should power polished blackstone (if enabled)
            shouldBePowered = hasPlayer;
        } else {
            // Stone plate: only non-player living entities (mobs/NPCs)
            shouldBePowered = hasMob;
        }

        int desiredPower = shouldBePowered ? 15 : 0;

        // Apply our decision only if it differs from vanilla's
        if (event.getNewCurrent() != desiredPower) {
            if (debugChecks) {
                logger.info(
                        "[SelectivePlates] Plate at " +
                                block.getX() + "," + block.getY() + "," + block.getZ() +
                                " (" + type + ") changed from " + event.getNewCurrent() +
                                " to " + desiredPower +
                                " [hasPlayer=" + hasPlayer + ", hasMob=" + hasMob + "]"
                );

                if (debugEntities && debugEntityNames != null && !debugEntityNames.isEmpty()) {
                    logger.info("[SelectivePlates]   Entities on plate: " + String.join(", ", debugEntityNames));
                }
            }

            event.setNewCurrent(desiredPower);
        } else if (debugChecks && shouldBePowered) {
            // Optional: log when our logic agrees with vanilla but plate is powered
            if (debugEntities && debugEntityNames != null && !debugEntityNames.isEmpty()) {
                logger.info(
                        "[SelectivePlates] Plate at " +
                                block.getX() + "," + block.getY() + "," + block.getZ() +
                                " (" + type + ") remains at " + desiredPower +
                                " [entities: " + String.join(", ", debugEntityNames) + "]"
                );
            }
        }
    }
}
