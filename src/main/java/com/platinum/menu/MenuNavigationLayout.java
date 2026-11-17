package com.platinum.menu;

/**
 * Shared inventory-menu navigation layout rules.
 *
 * The back control occupies the centre slot of the bottom row, independent
 * of whether a menu uses 27, 36, 45 or 54 inventory slots.
 */
public final class MenuNavigationLayout {
    private MenuNavigationLayout() { }

    /**
     * Returns the centre slot of the bottom row for a valid Bukkit inventory.
     *
     * @param inventorySize inventory size (a multiple of nine from 9 to 54)
     * @return the centre slot of the final row
     */
    public static int bottomCenterSlot(int inventorySize) {
        if (inventorySize < 9 || inventorySize > 54 || inventorySize % 9 != 0) {
            throw new IllegalArgumentException(
                    "Menu size must be a multiple of 9 between 9 and 54.");
        }
        return inventorySize - 5;
    }
}
