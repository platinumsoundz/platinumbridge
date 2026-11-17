# PX-06 — Shop catalogue audit and safe legacy-price support

**Date:** 2026-11-17  
**Branch:** `feature/standalone-core`  
**Status:** Source audit completed; first compatibility fixes implemented; local verification pending.

## 1. Evidence reviewed

Reviewed the Library upload `EconomyShopGUI (1).zip` and the current native `src/main/resources/config.yml` on `feature/standalone-core`.

The archive contains 28 shop YAML files and 28 section YAML files. Six root shop files are category-navigation pages with 16 navigation tiles; those are not priced products. The 1,580 priced product rows are in the remaining 22 product files.

### Legacy catalogue counts

| Category | Entries |
|---|---:|
| Building | 413 |
| Everything Else | 348 |
| Magic | 187 |
| Mobs | 144 |
| Combat | 132 |
| Decoration | 125 |
| Farming | 63 |
| Miscellaneous | 62 |
| Storage | 40 |
| Resources | 36 |
| Music | 30 |
| **Total** | **1,580** |

- 1,571 products have buying enabled; 9 are sell-only.
- 1,452 products have selling enabled; 128 are buy-only.
- 1,443 products have both directions enabled.
- The 9 sell-only rows are Bee Nest, Wither Skeleton Skull, Skeleton Skull, Creeper Head, Zombie Head, Dragon Head, Enchanted Golden Apple, Poisonous Potato and Wet Sponge.
- No product with both directions enabled has a sell price above its buy price in this export.
- The export uses 1,334 distinct Bukkit material names. Thirty-one material types appear more than once, including 43 enchanted books, 39 spawners, 35 each of potion/splash-potion/lingering-potion, 34 tipped arrows and 8 goat horns.
- Variant-specific source fields include 139 potion-type declarations, 43 enchantment declarations, 39 spawner types, 8 goat-horn instruments, 130 stack-size declarations and firework metadata fields.

The legacy export's positive buy prices range from 0.01 to 999,999,999; positive sell prices range from 0.01 to 30,000. These are source values, not an approved balance target. They require economy/progression review before import.

### Current native catalogue

The current config contains 101 explicit product entries and automatically generates additional vanilla products for eligible materials not already represented. This is not equivalent to the 1,580-entry legacy catalogue. The generated count is Paper-material-version-dependent and is not treated as a fixed migration count.

## 2. Compatibility findings and fixes

### Independent buy/sell directions

The previous loader required every product to have a positive buy price and required sell price to be no greater than buy price. That could not represent the export's 9 sell-only entries, and the negative `-1` values used by EconomyShopGUI to disable one direction would cause the row to be rejected.

Added `ShopProductPricingRules` and integrated it into `ShopService.reload()`:

- A legacy `-1.00` is accepted only as the disabled-direction sentinel and normalised to `0.00` in the native model.
- Missing direction flags are inferred from whether that direction has a positive price.
- Explicitly disabled directions may retain a zero price.
- Enabled directions must have a positive price.
- Negative values other than the exact legacy sentinel are rejected.
- A sell price above the buy price is rejected only when both directions are enabled; sell-only products remain valid.
- The existing upper price bound is enforced for both directions.

This preserves sell-only heads, bee nests and other rare items without enabling their purchase, and preserves buy-only products without making them sellable.

### Exact item identity for spawners

The previous sale matcher compared a candidate against the unmodified product template. Purchased spawners receive a custom name, lore and persistent entity-type key, so the sale matcher could fail to recognise the exact spawner product.

Added `ShopProductItemIdentity` as the shared canonical item factory/matcher. Purchase delivery, sale quoting and sale inventory selection now use the same spawner-aware item identity. Distinct spawner entity types cannot be substituted for each other.

## 2A. Price review signals — preserve and flag, do not auto-correct

The source export's sell/buy ratio is centred around 25% for the 1,443 products with both directions enabled (median approximately 25.01%). That is a useful historical pattern, not a universal rule: 35 entries are below a 10% ratio and 39 are above 40%; one entry is exactly 100%.

Specific review flags:
- **77 spawn eggs** are configured at a buy price of 999,999,999 with selling disabled. This is a prohibitive-looking value, but it is not the export's explicit `buy: -1` disabled sentinel. Treat these as manual-review rows; do not silently import them as normal purchasable items or convert them to disabled.
- End Crystal is configured at 240,000 buy / 24.73 sell (approximately 0.0103%); coloured shulker boxes are around 520 buy / 6.44–8.07 sell (roughly 1.2–1.5%). These may be deliberate storage/utility sinks, but need confirmation against progression and inflation.
- Glass Bottle is 19.86 buy / 14.94 sell (about 75%), and Oxidized Cut Copper Slab is 0.01 / 0.01 (100%). Review these outliers for intended supply, demand and transaction behaviour.
- The 60-entry armour section already varies price by armour slot and material tier: for example, an Iron Chestplate is 46.31 versus Iron Boots at 23.16; a Diamond Chestplate is 441 versus Diamond Boots at 220.50. Preserve this distinction instead of applying one flat armour price per tier.
- The export contains 43 enchanted-book identities, 39 spawner types, potion variants and other metadata-specific products. Their price comparison must be made per exact variant, not per base material.

No values above have been changed. A balance pass needs the server's intended progression/economy assumptions before any proposed price is promoted into the native config.

## 3. Variant migration boundary

The native model already supports a serialized Bukkit `item-stack` template and a constrained `spawner-type` field. The export also contains potion effects/types, enchantment-book contents, goat-horn instruments and firework metadata. Those must be converted into validated, version-aware ItemStack templates; they must not be flattened to plain material identities. The generated vanilla fallback now checks for an existing generic product identity rather than any product with the same material, so a metadata-specific potion/enchantment/horn variant does not suppress a plain vanilla product of that material.

No legacy rows have been imported. No source prices have been changed. The uploaded export remains the immutable migration input.

## 4. Existing Sell Items journey

The current Sell Items page is a preview basket, not an item escrow container:

- Drag and shift-click add preview copies into slots 9–44.
- Original items stay in the player's inventory until confirmation.
- Closing/cancelling clears previews; it does not need to return staged originals.
- Confirmation groups the preview quantities by exact configured product and submits each product sale through the durable `ShopSaleLedger` and economy transaction path.
- Unsellable items remain in the player's inventory.

This avoids holding player items in a second container during an interrupted session. It is not an all-or-nothing multi-product sale: each product group commits independently and failures are reported individually. That behaviour must remain explicit in the UI and tests.

## 5. Still required before a migration or balance release

1. Build a deterministic importer/preview that accounts for all 1,580 product rows and reports imported, equivalent, unsupported, invalid and conflicting identities.
2. Convert every variant field to a validated item template and prove round-trip identity on the target Paper API.
3. Reconcile duplicate material variants without losing separate IDs, stack sizes, permissions or category placement.
4. Produce a price review by rarity/tier, protection/damage, crafting/gathering effort, progression and inflation. Preserve source prices in the report; do not bulk-reprice without a reviewed mapping.
5. Add menu/service integration tests for preview changes, stale previews, partial sale failures, exact metadata matching, disconnect/close behaviour and restart recovery.
6. Verify the Sell Items experience in Java and Bedrock. No production configuration or EconomyShopGUI files are changed by this source work.

## 5A. Companion marketplace readiness

The shipped configuration keeps `core.adventure.pets.marketplace.enabled: false` and all four catalogue prices at `-1` (unset). This remains intentionally disabled; no companion prices were selected and no purchase path was activated.

Added strict `CompanionMarketplacePricingRules` parsing so fractional, malformed and out-of-range YAML values cannot be silently truncated by `getLong()` into a chargeable integer price. Only an exact positive integer within the configured bound is exposed as a marketplace price. Unset or invalid values remain unavailable.

## 6. Verification boundary

Focused tests were added for independent price directions, disabled-price sentinel handling, invalid price rejection and canonical spawner identity. They have not been run locally. No Gradle build, Paper runtime, MineKeep/live-server, economy transaction, deployment, merge or release has been performed.
