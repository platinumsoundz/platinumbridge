package com.platinum.core.shop;

/** Pure placement rules for keeping automated chests as independent containers. */
final class AutoSellChestPlacementRules {

    private AutoSellChestPlacementRules() {
    }

    static boolean rejectsAdjacentChest(boolean placingAutoSellChest,
                                        boolean adjacentIsChest,
                                        boolean adjacentIsAutoSellChest) {
        return adjacentIsChest && (placingAutoSellChest || adjacentIsAutoSellChest);
    }
}
