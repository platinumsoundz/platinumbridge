# Survival Core Batch 6 — Expanded Player Menu and Sleeve Loadout UX

## Central menu pages
- Expand the existing Nether Star / \`/menu\` entry point rather than introducing a second menu.
- Main menu now links to Server Shop, My Profile, Progression, Sleeve Collection, and the two approved developer test items.
- Developer test-item buttons are shown only to players with \`platinum.developer\`.
- The only items granted from the test menu remain the Platinum Sword and neutral Sleeve Prototype 01.

## Profile and progression screens
- My Profile opens an inventory-based profile view with Platinum level, total XP, Sleeve ownership count and equipped Sleeve.
- The Sleeve Loadout entry navigates into the Sleeve Collection.
- Progression opens an inventory-based XP view with current level, cumulative XP, a percentage bar and XP remaining to the next level.
- Each sub-page has a Back control to the central menu.

## Sleeve Collection
- Shows the five reserved technical Sleeve positions without inventing canon names, lore, appearance or abilities.
- Displays owned/equipped state from the server-authoritative player profile.
- An owned Sleeve can be selected to equip; the active Sleeve can be unequipped.
- The UI reports when the Sleeve module is disabled. The module remains disabled by default in survival configuration.
- No unowned Sleeve can be equipped through the menu.

## Persistence and item safety
- Sleeve equip/unequip through the menu saves the player profile and restores the prior in-memory loadout if persistence fails.
- Using a Sleeve prototype now saves ownership and equipment before consuming the item.
- If profile loading or saving fails, the prototype is not consumed.
- Menu clicks/drags remain contained; player inventory is not exposed as a transfer target.

## Boundaries
- No new melee weapons, armour, tools or player-facing Five Sleeves canon content.
- No menu economy, purchases, token systems or permissions have been invented.
- The menu continues to route Server Shop to the existing \`shop_menu\` command if present.
- GitHub Actions has not assigned a runner; compile/test status remains unverified.
- No merge, deployment, MineKeep configuration change or player-data migration has been performed.
