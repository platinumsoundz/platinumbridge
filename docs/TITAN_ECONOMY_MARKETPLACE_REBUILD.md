# Titan Economy Marketplace — PlatinumBridge Native Rebuild

## Status and source

This document records the supplied Titan Economy / Platinum Marketplace configuration as a product and UI reference for PlatinumBridge. It is a design reference, not a runtime dependency. PlatinumBridge must implement the marketplace natively and must not require Titan Economy, Vault, DeluxeMenus, or another shop plugin.

Target branch: `feature/standalone-core`.

## Product direction

Rebuild the marketplace as a polished, fully graphical native feature connected to PlatinumBridge's own economy, item identity, inventory, and transaction services. Preserve the original category structure and buy/sell interaction model rather than replacing it with a generic product list.

## Main marketplace

Original title: **Platinum Marketplace**

Original layout: 3 rows (27 slots).

Categories and original icon/slot choices:

| Category ID | Display name | Icon | Slot |
|---|---|---:|---:|
| blocks | Building Blocks | GRASS_BLOCK | 10 |
| food | Farming & Food | COOKED_BEEF | 11 |
| ores | Minerals & Ores | DIAMOND | 12 |
| weapons | Weapons & Armor | NETHERITE_SWORD | 13 |
| redstone | Redstone | REDSTONE | 14 |
| misc | Magic & Misc | ENDER_PEARL | 15 |
| nether | Nether & End | NETHERRACK | 16 |

The visual treatment should retain framed separators, coloured category names, concise descriptions, and clear click instructions. Improve navigation with a consistent back button, category breadcrumb, page controls where needed, and a player balance display.

## Category catalogues supplied

The source includes these catalogues and products:

- **Blocks:** grass, dirt, stone, cobblestone, oak/spruce/birch logs, oak planks, sand, glass, white wool, bricks, obsidian, gravel, clay, ice, snow blocks, sea lantern, glowstone, bookshelf, cobbled deepslate, granite, copper block, netherrack, tuff, basalt, calcite and andesite.
- **Food:** steak, cooked porkchop, cooked chicken, bread, carrot, potato, golden carrot, golden apple, enchanted golden apple, cake, cookie, melon slice, salmon and cod.
- **Ores:** coal, iron ingot, gold ingot, diamond, emerald, lapis lazuli, quartz, netherite ingot, iron block, gold block and diamond block.
- **Weapons & armour:** iron sword, iron pickaxe, iron axe, iron shovel, netherite sword, bow, arrow, shield, iron helmet, iron chestplate, iron leggings, iron boots and totem of undying.
- **Redstone:** redstone dust, redstone torch, repeater, comparator, piston, sticky piston, observer, dispenser, hopper, TNT and slime ball.
- **Magic & Misc:** XP bottle, ender pearl, saddle, name tag, chest, ender chest, auto-sell chest, zombie/skeleton/spider/creeper spawners, beacon, and white/red/blue dye.
- **Nether & End:** netherrack, soul sand, magma block, quartz block, end stone, purpur block, end rod and elytra.

The supplied prices are historical design data, not approved final server balance values. Preserve them in a migration/reference catalogue until the owner reviews balance and item availability. Do not silently rebalance or treat the old prices as proven fair.

## Interaction contract

- Left-click a catalogue product to buy.
- Right-click a catalogue product to sell from the player's inventory.
- Show the unit buy price and unit sell value clearly.
- Support sensible quantity selection (single item, stack, custom amount) through a graphical confirmation/quantity screen.
- Display the player's current Platinum balance.
- Confirm large or unusual transactions.
- Prevent double-click duplication, negative/overflow amounts, inventory loss, and selling items the player does not own.
- Sell only eligible items; never sell custom PlatinumBridge items by material match alone. Use stable item identity and explicit sell policy.
- Return clear success/failure feedback and write an auditable transaction receipt.
- Keep all economy changes and item movement transactional, with rollback/recovery handling.

## Special products need real mechanics

Some source entries describe functionality beyond purchasing a vanilla item. These must not be sold as ordinary items with misleading lore.

- **Auto Sell Chest:** requires a native block/item identity, owner binding, storage policy, sellable-item rules, payout schedule, protection, persistence, and removal/recovery handling.
- **Spawner products:** require native spawner-item identity, allowed entity types, placement validation, ownership/permissions, limits, and safe persistence. The supplied zombie, skeleton, spider and creeper types are the initial reference set.
- **Beacon dynamic stat buffs:** requires an actual radius/effect service, stacking rules, upkeep/activation behaviour, and integration with native attributes. Do not claim dynamic RPG buffs until implemented.
- **Ender Chest anywhere:** the source description suggests portable access; vanilla ender chests already exist, but any special portable-access feature must be separately specified and implemented rather than implied by a normal Ender Chest.
- **XP Bottle:** clarify whether it grants vanilla XP, PlatinumBridge progression XP, or both. Never conflate the two.
- **Totem of Undying:** retain vanilla mechanics unless a separately specified custom mechanic is approved.
- **Food:** the old config warns that food restores default Minecraft hunger. PlatinumBridge's thirst/survival mechanics must be considered; food hydration/nutrition effects should be explicitly configured and communicated.

## Native architecture

The implementation should build on the existing native modules:

- Shop catalogue and category definitions loaded from validated YAML.
- Native EconomyService / NativeEconomyProvider for all money movement.
- Item identity service for custom products and special blocks.
- Native menu framework for all graphical pages.
- Inventory transaction service for safe buying and selling.
- Audit/receipt service for durable transaction records.
- Permission and administrative controls for catalogue editing and special products.

No external gameplay plugin API, economy plugin, menu plugin, or placeholder plugin may be required.

## Validation notes from the supplied YAML

The supplied text contains at least two structural/data issues which must be corrected during migration rather than copied blindly:

1. In the food catalogue, the `salmon` entry appears indented beneath the `melon` lore block rather than aligned with the other food item keys.
2. In the blocks catalogue, `cobbled_deepslate` and `andesite` both use slot 21. The native UI must allocate unique slots and preserve both products.

Other product IDs, material names, item types, and prices must be validated against the target Paper version and the final catalogue schema.

## Acceptance criteria

- Every category opens from the main marketplace menu and returns correctly.
- Every product displays accurate configured name, material, lore, buy price and sell price.
- Left-click buy and right-click sell work as described.
- Quantity selection, inventory capacity, balance checks and transaction receipts work reliably.
- Special products are hidden/disabled until their real mechanics are implemented.
- Catalogue reload validates data and reports invalid entries without corrupting the live catalogue.
- The marketplace is accessible through the existing Platinum Nether Star navigation and remains usable without external plugins.
- The original visual identity is preserved and improved, not replaced with a plain generic menu.


## Implemented in the standalone-core branch

The first native marketplace implementation is now in the plugin itself:

- A 54-slot Platinum Marketplace category screen is opened from the existing Platinum Nether Star menu.
- Eight configurable categories are seeded: Blocks & Building, Food & Farming, Ores & Minerals, Weapons & Tools, Redstone, Miscellaneous, Nether & End, and Mob Spawners.
- Category product screens preserve the existing framed inventory style and include page navigation.
- Left-click buys the configured bundle using the native Platinum economy.
- Right-click sells one complete configured bundle using the native Platinum economy.
- Each product has a configurable `category`, `material`, `amount`, `price`, `sell-price`, and display `name`.
- Selling only accepts plain, unmodified vanilla stacks of the exact configured material. Named, enchanted, damaged, or plugin-tagged items are not accepted, protecting custom items such as the Platinum Sword and Sleeve prototypes.
- Sales are all-or-nothing per configured bundle. The inventory is restored if the economy credit fails.
- Buy prices and sell prices are starter balancing values in `config.yml`, not final economy decisions.

Dynamic beacon buffs, remote ender storage, and special Platinum XP bottles remain out of scope until their persistent, server-authoritative mechanics exist. Ordinary vanilla items retain their vanilla behaviour.

The implementation is committed to `feature/standalone-core`; it has not been merged or installed on the live MineKeep server. GitHub Actions has continued to fail before a runner starts (`runner_id: 0`, no executed steps), so compilation and in-game behaviour remain unverified.


### Follow-up hardening

- Marketplace purchases now deliver unmodified vanilla stacks. The product name is shown in the menu only, so a player can sell ordinary stock back without the purchase name blocking the sale.
- The sale path requires the player to be online and still removes only plain, unmodified stacks. Custom named, enchanted, damaged, and PDC-identified items remain protected.
- Selling requires the complete configured bundle; partial removals are rolled back.
- The native economy now rejects balances above the configured hard ceiling of 1,000,000,000,000.00.
- The native transactional provider persists transaction IDs and transaction details alongside balance changes, providing replay protection across normal restarts. A separate append-only economy ledger, administrative reconciliation tools, and backup/restore workflow are still outstanding.


### Catalogue expansion

The configurable starter catalogue has now been expanded beyond the initial 28 entries to cover more of the original reference list: additional building blocks, cooked foods and crops, emeralds and quartz, iron armour and tools, shields, redstone components, vanilla experience bottles, ordinary ender chests and beacons, and more Nether/End blocks.

Special product distinction: the experience bottle is currently the vanilla Minecraft item and grants vanilla XP only. Ender chests and beacons are ordinary vanilla blocks with their normal vanilla behaviour; no custom remote-storage or Platinum stat-buff claims are attached to them. Auto-sell chests and typed mob spawners have since been implemented as native Platinum features and are documented below.


### Native Auto-Sell Chest implementation

A first working Auto-Sell Chest foundation has now been added to the standalone plugin:

- Crafted with a native recipe using a chest, hoppers, and gold ingots.
- Receives a stable Platinum item identity; ordinary chests are never treated as auto-sell containers.
- Placement records the placing player's UUID on the chest tile and persists its world/block location.
- A configurable scheduled task checks registered chests every 60 seconds by default. Unloaded chunks are skipped rather than force-loaded.
- Only plain, unmodified vanilla stacks matching marketplace products with a positive sell price are eligible.
- The service removes eligible contents, credits the recorded owner through the native economy, and restores the exact contents if payment fails.
- Only the recorded owner or a Platinum administrator can break/reclaim the chest. Unauthorized break attempts are cancelled.
- Only the recorded owner or a Platinum administrator can open its inventory. Hopper-based item movement into or out of registered Auto-Sell Chests is blocked, preventing unattended extraction or insertion around the sale cycle.
- Breaking the chest reclaims the custom chest and drops its stored contents; the registry entry is removed.
- The feature can be disabled with `core.shop.auto-sell-chest.enabled`; the interval is configurable with `core.shop.auto-sell-chest.interval-seconds`.

This is committed to the development branch only. It still requires a successful Paper build and in-game testing, especially around tile-state persistence, chest placement/break behaviour, and restart recovery. The current GitHub Actions runner issue has prevented compilation verification.


### Native mob spawner marketplace

The marketplace now includes a dedicated Mob Spawners category with four typed products:

- Zombie Spawner
- Skeleton Spawner
- Spider Spawner
- Creeper Spawner

These are not ordinary unconfigured spawner items. Each purchased item carries a Platinum persistent-data type. On placement, the standalone plugin configures the real Minecraft `CreatureSpawner` with the selected mob type and configurable delay, spawn count, nearby-entity cap, player activation range, and spawn range. The placed block stores its type and owner UUID. Only the owner or a Platinum administrator can reclaim it; reclaiming returns the correctly typed item. The spawner uses Minecraft's native spawning engine and remains subject to normal world, light, and player-range rules. Existing progression safeguards identify mobs created by any vanilla spawner and exclude those kills from the normal hostile-mob XP reward, preventing this marketplace feature from becoming an unlimited progression-XP exploit.

The supported mob list is deliberately limited to zombie, skeleton, spider, and creeper for the initial economy balance. Spawner products cannot be sold back to the marketplace. Settings live under `core.shop.spawners`.


### Current catalogue coverage

The standalone config retains **101 manually configured marketplace products** across the eight categories. In addition, the native catalogue now automatically adds missing player-obtainable vanilla items from the Paper Material registry, so the shop is no longer limited to those 101 hand-written entries.

Explicit products retain their configured bundles and prices. Automatically included items receive deterministic category-specific and rarity-sensitive buy prices, with a configurable 20% default sell-back ratio. Technical/admin-only items and generic untyped spawners are excluded; the four supported typed spawners remain explicit products. The runtime catalogue cap is 3,000 products and all generated items use the existing paginated category GUI.

Generated values are starter prices for balancing and testing, not approved final prices. See `docs/PLATINUMSURVIVAL_BENCHMARK_AND_ROADMAP.md` for the comparable-server feature-gap review and the broader native feature roadmap.
