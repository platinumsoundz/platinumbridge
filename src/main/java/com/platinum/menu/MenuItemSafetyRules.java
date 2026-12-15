package com.platinum.menu;

/** Pure safety rules for the player-bound Platinum Menu access item. */
public final class MenuItemSafetyRules {
    private MenuItemSafetyRules() {}

    /**
     * The access item must not be moved from the main hand to the offhand,
     * or from the offhand back to the main hand, using the F-key swap.
     */
    public static boolean blocksHandSwap(boolean mainHandContainsMenuItem,
                                         boolean offHandContainsMenuItem) {
        return mainHandContainsMenuItem || offHandContainsMenuItem;
    }
}
