# V2-06A — Menu route and HUD ownership audit

**Date:** 2026-11-12  
**Status:** Static source audit documented; no implementation changes.

## 1. Menu route coverage

- Current `MenuPage` enum contains 61 values.
- The central `onInventoryClick` switch explicitly covers every page.
- Seven category pages are intentionally grouped into one branch: PLAYER_HUB, PROGRESSION_HUB, WORLD_HUB, COMMUNITY_HUB, ECONOMY_HUB, UTILITIES_HUB and DEVELOPER_HUB.
- The six additional category enum values beyond PLAYER_HUB explain why a distinct-case count is six lower than the enum count; they are not missing routes.
- `docs/MENU_ACTION_MATRIX.md` now reflects the 61-page count and grouped route.
- Static dispatch coverage does not establish correct slot mappings, permission feedback, action completion or inventory safety. Those still require disposable-server/client acceptance.

## 2. Existing UI owners

### HudModule

Owns:
- Per-player scoreboard instances, Platinum sidebar objective and player-nameplate teams.
- Below-name health objective.
- Player preferences for sidebar, health, player nameplates and mob tracker, stored in the player's persistent data container.
- A separate owner-keyed boss-bar collection.
- A separate per-player action-bar claim/priority lease.

Important current behaviour:
- It only attaches when the player is still using the server main scoreboard and that main scoreboard has no objectives or teams. This avoids overwriting another plugin's populated scoreboard, but it also means Platinum sidebar/nameplates can be absent when another plugin owns the scoreboard.
- It restores the main scoreboard on disable only if the player's current scoreboard is still the exact board Platinum created.
- Its action-bar and boss-bar claims are not the same registries used by UIService.
- Sidebar currently rotates between PLAYER and SURVIVAL panels; this is not yet a user-selectable interface profile.

### UIService / UIModule

Owns:
- ACTION_BAR and TITLE transient entries with priority and expiry.
- Owner-scoped BOSS_BAR requests with priority, expiry and resumption of the next valid request.
- Cleanup on player quit and module close.

### Consolidation status — source recheck 2026-11-15

The earlier duplicate transient-channel concern has been resolved in the current branch source:

- UIService owns the action-bar, title and boss-bar request registries, bounded owner leases, expiry and priority selection.
- HudModule.showOwnedActionBar and HudModule.showOwnedBossBar are compatibility adapters that delegate to UIService; HudModule no longer maintains a second action-bar or boss-bar request registry.
- Owner-specific and per-player cleanup delegates to the same UIService queues.
- UIModule owns the UIService lifecycle and clears a player's transient requests on quit.
- Reduced-motion title timing reads the player's persisted interface profile.

The persistent scoreboard/sidebar/nameplate/health objective remains a separate surface owned by HudModule. That separation is intentional because scoreboard ownership has different coexistence rules and should not be folded into transient channel arbitration.

### Remaining UI coordination work

1. Confirm every active caller uses the compatibility adapters or UIService directly; no direct Bukkit transient display call should bypass arbitration.
2. Add a documented owner/channel inventory and verify title/boss-bar/action-bar priority, expiry and cleanup under contention.
3. Define safe scoreboard coexistence with third-party scoreboard plugins; do not replace an externally owned scoreboard.
4. Extend accessibility, localization and Java/Bedrock fallbacks beyond the existing interface-profile and reduced-motion foundation.

The previous duplicate-registry finding is stale for the current branch. This source recheck does not establish runtime contention or plugin coexistence acceptance.

## 3. Existing player-facing settings

The Nether Star HUD page currently exposes four player toggles:
- Sidebar.
- Player health display.
- Player nameplates.
- Personal hostile-mob tracker boss bar.

The current page does not expose Compact, Classic, RPG, Minimal or Accessibility profiles. There is no complete shared model for reduced particles/sounds, text scale, localization, tab-list visibility or client-specific fallback preferences in the inspected HUD path.

## 4. Known acceptance gaps

- No live test of 61 menu routes or individual slots.
- No Java/Bedrock inventory interaction verification.
- No item-movement, cursor, hotbar-swap, offhand-swap or duplication regression run across all menus.
- No scoreboard-plugin coexistence test.
- No action-bar/boss-bar contention test across multiple active gameplay sources.
- No title/tab/nameplate ownership matrix test.
- No localization/accessibility profile test.

## 5. Next sub-batch

V2-06B should define the canonical channel contract and the interface preference/profile model before code is changed. It must inventory every caller of both existing UI paths, preserve public/service compatibility where practical, and specify migration order. No implementation should begin by simply deleting one of the two owners.
