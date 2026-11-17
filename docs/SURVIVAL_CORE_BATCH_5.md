# Survival Core Batch 5 — Central Menu and Test-Item Scope

## Clarification of item scope
- "Staff" in the previous batch meant existing server administrators/operators using the existing \`platinum.admin\` permission. It did not mean a staff weapon.
- No melee-weapon catalogue or new weapon family is being developed.
- The only test items exposed through the new menu are:
  1. Platinum Sword
  2. Neutral Sleeve prototype (Sleeve 01)
- Sleeve prototypes remain developer-only and do not introduce canon names, lore, powers, models or textures.
- The existing Grappling Hook identity/factory is retained for legacy compatibility; this batch does not add it to the test-item menu or expand it.

## Nether Star menu restored and expanded
- Restored the familiar Nether Star as the PlatinumBridge menu access item.
- The icon is now identified with PersistentDataContainer metadata rather than display name/lore.
- Existing lore-tagged \`platinum_menu_item\` Nether Stars are upgraded in-place when the player joins.
- The icon is added only if the player does not already have one and an empty inventory slot exists.
- No fixed hotbar slot is reserved or overwritten.
- If the inventory is full, the player receives a message and can still use \`/menu\`.
- The access item cannot be dropped and is removed from death drops; it is restored after respawn.
- The menu listener and \`/menu\` command are both registered by the plugin bootstrap.

## Initial central menu
- **Server Shop** opens the existing external \`shop_menu\` provider when installed.
- **My Profile** shows the player's Platinum level, XP and Sleeve loadout.
- **Progression** shows current level and XP remaining to the next level.
- **Platinum Sword** grants the existing canonical sword test item to \`platinum.developer\` only.
- **Sleeve Prototype** grants the neutral Sleeve 01 prototype to \`platinum.developer\` only.
- Test item claims never overwrite inventory contents; a full inventory blocks the claim.
- Inventory clicks/drags are contained within the menu and do not move menu buttons into player inventory.

## Boundaries
- The menu builds on the previous Nether Star entry point and keeps the existing external shop as a menu destination.
- No new melee weapons, armour, tools, shops, currency or survival item progression are introduced here.
- No live MineKeep changes, merge or deployment have been performed.
- Compilation and runtime behaviour remain unverified until GitHub Actions obtains a runner.
