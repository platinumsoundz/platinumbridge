# V2-06E1 — Menu access-item hand-swap protection

**Date:** 2026-11-13  
**Status:** Source implemented; verification deferred to the Owner's final test pass.

## Change

- Added a PlayerSwapHandItemsEvent listener to PlatinumMenu.
- If either the main hand or offhand contains the tagged Platinum Menu access key, the F-key hand swap is cancelled.
- The player receives a clear explanation that the key remains in their inventory.
- Extracted the decision into MenuItemSafetyRules so it can be tested without a live Bukkit server.

## Regression test source

Four cases cover no key in either hand, key in main hand, key in offhand and keys in both hands.

## Existing protection retained

The existing click, drag, number-key/hotbar swap, inventory offhand swap, drop, container transfer, hopper pickup and death-drop protections are unchanged.

## Verification and boundaries

No Gradle build, test execution, CI runner, Paper runtime, Minecraft client or MineKeep test was run. The Owner will perform the consolidated test pass after implementation batches are complete. No merge, release, deployment or live-server action occurred.
