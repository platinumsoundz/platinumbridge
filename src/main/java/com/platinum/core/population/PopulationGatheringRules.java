package com.platinum.core.population;

import org.bukkit.Material;

import java.util.Objects;
import java.util.Set;

/** Safe resource-gathering policy for future NPC work routines. */
public final class PopulationGatheringRules {
    private static final Set<Material> CROPS = Set.of(
            Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS,
            Material.MELON, Material.PUMPKIN, Material.SUGAR_CANE, Material.BAMBOO,
            Material.COCOA, Material.CACTUS, Material.KELP, Material.SWEET_BERRY_BUSH
    );

    private PopulationGatheringRules() { }

    public static boolean mayGather(PopulationNpcIdentity.Role role,
                                    PopulationSchedule.Action scheduledAction,
                                    Material resource,
                                    boolean naturalResource,
                                    boolean protectedRegion,
                                    boolean safeZone,
                                    boolean tileEntity,
                                    boolean inventoryHasCapacity,
                                    boolean cooldownReady) {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(scheduledAction, "scheduledAction");
        Objects.requireNonNull(resource, "resource");
        if (scheduledAction != PopulationSchedule.Action.GATHER
                || !PopulationBehaviourRules.mayRunRoutine(role, scheduledAction)) return false;
        if (!naturalResource || protectedRegion || safeZone || tileEntity
                || !inventoryHasCapacity || !cooldownReady) return false;
        return isEligibleResource(resource);
    }

    public static boolean isEligibleResource(Material material) {
        Objects.requireNonNull(material, "material");
        if (!material.isBlock()) return false;
        String name = material.name();
        return name.endsWith("_LOG") || name.endsWith("_WOOD")
                || name.endsWith("_ORE") || name.endsWith("_BLOCK") && (
                name.equals("COAL_BLOCK") || name.equals("RAW_IRON_BLOCK")
                        || name.equals("RAW_COPPER_BLOCK") || name.equals("RAW_GOLD_BLOCK"))
                || CROPS.contains(material);
    }

    /** NPC gathering never grants the nearby player profession, quest or currency rewards. */
    public static boolean mayGrantPlayerReward() {
        return false;
    }
}
