package com.platinum.core.vehicle;

import java.util.UUID;

/** Pure ownership and deployment rules for profile-owned garage vehicles. */
public final class VehicleGarageRules {
    private VehicleGarageRules() { }

    public static boolean mayDeploy(boolean garageEnabled, boolean profileOwnsVehicle,
                                    boolean alreadyInVehicle, boolean onExistingRail,
                                    boolean clearSpaceAboveRail) {
        return garageEnabled && profileOwnsVehicle && !alreadyInVehicle
                && onExistingRail && clearSpaceAboveRail;
    }

    public static boolean mayUse(UUID owner, UUID actor, boolean vehicleMarkedAsOwned) {
        return vehicleMarkedAsOwned && owner != null && owner.equals(actor);
    }

    public static boolean mayRecall(boolean ownerOnline, boolean vehicleFound,
                                    boolean destinationLoaded, boolean destinationSafe) {
        return ownerOnline && vehicleFound && destinationLoaded && destinationSafe;
    }

    public static boolean mayStore(boolean garageEnabled, boolean owner, boolean vehicleFound,
                                    boolean vehicleEmpty, boolean sameWorld, boolean nearby,
                                    boolean chunkLoaded) {
        return garageEnabled && owner && vehicleFound && vehicleEmpty
                && sameWorld && nearby && chunkLoaded;
    }

    public static boolean shouldRemoveLoadedEntity(String state, UUID storedEntityId,
                                                   UUID loadedEntityId) {
        return !"deployed".equalsIgnoreCase(state) || storedEntityId == null
                || loadedEntityId == null || !storedEntityId.equals(loadedEntityId);
    }
}
