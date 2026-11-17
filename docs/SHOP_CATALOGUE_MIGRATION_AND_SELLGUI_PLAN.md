# Native Shop Catalogue Migration and SellGUI Plan

**Date:** 2026-11-12  
**Target branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Status:** Source design / migration specification; implementation and runtime acceptance pending.

## 1. Source of truth

The uploaded EconomyShopGUI export was inspected. It contains:

- 28 shop configuration files.
- 28 section configuration files.
- 1,580 configured product entries.
- 1,571 entries with buying enabled.
- 1,452 entries with selling enabled.
- 128 entries with selling disabled.
- Category distribution observed in the export: Building 413; Everything Else 348; Magic 187; Mobs 144; Combat 132; Decoration 125; Farming 63; Miscellaneous 62; Storage 40; Resources 36; Music 30.

These are configuration-entry counts, not guaranteed unique Bukkit Material counts. Variant metadata and per-entry identifiers must be retained. The export should be preserved as an immutable migration input; do not overwrite it or flatten entries into one material-keyed map.

The live MineKeep configuration may have changed since export. Reconcile against a fresh backup before production migration.

## 2. Native catalogue data model

The current native shop is configured through `core.shop.products` and loaded by `ShopService`. Its product model currently supports a product ID, category, material, amount, buy price, sell price, display name and spawner type. The current sell matching path explicitly rejects items with metadata, so it cannot faithfully represent the full legacy catalogue.

Before importing the 1,580 entries, extend the product identity model to represent:

- Stable migration ID and legacy section/category.
- Bukkit material and amount/stack size.
- Optional exact item metadata / canonical item identity.
- Potion base type, effects, extended/strong flags and custom name where present.
- Enchantment book contents and levels.
- Spawner entity type.
- Goat horn instrument and other variant-specific data.
- Firework effect/payload data where configured.
- Independent buy enabled/price and sell enabled/price flags.
- Per-product permissions, limits and display metadata where present.

Do not infer identity from display names or lore. Prefer the canonical item identity registry where it supports the variant; otherwise use a validated, versioned serialized item definition with strict size/type limits.

## 3. Price and restriction preservation

- Preserve configured prices exactly as decimal strings; never convert through floating-point.
- Preserve disabled buy/sell directions as disabled, not as a zero-price product.
- Preserve per-item quantity and transaction limits.
- Preserve permissions and category navigation where they are part of the source configuration.
- Validate prices against existing economy bounds and report rejected entries in a migration report; do not silently skip them.
- Produce a deterministic diff: imported, already-equivalent, changed-price, missing, unsupported-variant and invalid entries.
- Do not overwrite the current native catalogue until the diff has been reviewed and explicitly approved.

## 4. SellGUI interaction model

The ordinary shop catalogue must remain read-only with respect to inventory movement. Only a dedicated sell-deposit page may accept item movement.

Recommended workflow:

1. Open a dedicated six-row deposit inventory with clearly reserved controls and an explicitly identified deposit region.
2. Allow drag/drop and shift-click from player inventory into deposit slots; reject Platinum menu keys, protected/currency items, bound items and unsupported variants.
3. Recalculate eligible quantities and the quoted total whenever the deposit changes.
4. Show a review/confirmation page listing exact items, quantities, unit values and total payout.
5. On cancel, close, timeout or disconnect before confirmation, return every deposited item safely. If the player inventory is full, use a durable pending-return mailbox/drop recovery; never delete overflow.
6. On confirmation, create a durable sale intent containing exact serialized item snapshots, owner, item identities, quantities, quoted unit prices, total, unique transaction ID and state.
7. Debit/remove the exact escrowed items and credit the economy idempotently. The order must be recoverable after restart without duplicate payment or item duplication.
8. Mark completion only after item removal and payment outcome reconcile. Keep unresolved receipts for staff inspection.

The existing `ShopSaleLedger` protects single catalogue sales by snapshotting player inventory slots and marking exact stacks. It is not automatically suitable for SellGUI escrow because a deposit inventory is a different source container and can be closed/disconnected mid-flow. Do not reuse it by pretending the deposit is the player's main inventory. Extend or add a ledger with explicit escrow state and recovery semantics.

Required states to design and test: OPEN (ephemeral UI only), PREPARED, ITEMS_ESCROWED, PAID, COMPLETED, CANCELLED, RETURN_PENDING, and MANUAL_REVIEW. State transitions must be validated and persisted before irreversible steps.

## 5. Acceptance tests (not run while build hold remains)

- All 1,580 source entries are accounted for in deterministic migration output.
- Buy/sell enable flags and decimal prices round-trip without drift.
- Metadata variants remain distinct and cannot be sold as a generic base material.
- Drag/drop works only in the dedicated SellGUI deposit region.
- Normal menu pages continue to cancel top-inventory drags and player-inventory movement.
- Cancel, close, timeout, disconnect and restart return every item exactly once.
- Confirmed sale pays exactly once, removes exactly the escrowed item quantities, and never accepts a changed item after quote.
- Full inventory return uses durable recovery, not deletion or forced drops.
- Menu key, custom bound items, spawners and other special items obey explicit eligibility rules.
- Java and Bedrock input paths have equivalent safe behaviour or a clear supported fallback.

## 6. Explicit non-goals until approved

- No automatic production import.
- No changes to live MineKeep EconomyShopGUI.
- No deletion of old configuration files.
- No automatic repricing or balance changes.
- No sale of arbitrary metadata-bearing items until identity matching is proven.
- No build, test, JAR, Paper runtime or deployment while the Owner's verification hold remains active.


## 7. Native metadata-aware product schema — source implementation 2026-11-12
The native `ShopService.ShopProduct` model now has an optional serialized Bukkit `ItemStack` template and independent `buy-enabled`, `sell-enabled`, and `permission` fields.

Per-product configuration shape:

```yaml
core:
  shop:
    products:
      example_variant:
        material: POTION
        amount: 1
        price: "125.00"
        sell-price: "25.00"
        name: "Example Variant"
        category: magic
        buy-enabled: true
        sell-enabled: true
        permission: ""
        # Optional Bukkit ItemStack serialization, produced by a trusted
        # migration/export process and validated against material + amount.
        item-stack:
          ==: org.bukkit.inventory.ItemStack
          type: POTION
          amount: 1
          meta:
            ==: ItemMeta
            # Preserve the Bukkit/Paper-supported metadata fields here.
```

Implementation behaviour:
- Products without `item-stack` remain ordinary vanilla stacks, preserving the current catalogue behaviour.
- A configured `item-stack` is cloned, then checked to ensure its material and amount match the declared product identity.
- Selling compares the candidate stack against the configured template using Bukkit item similarity, rather than accepting every stack of the same base material. This allows supported metadata variants to remain distinct.
- Buy and sell directions have independent enable flags. Legacy products with selling disabled remain non-sellable even if a price is present.
- An optional per-product permission is checked before either direction of trade.
- Existing constructor shape remains available for generated vanilla products and existing callers.

Important limitation: this is the receiving model, not the completed EconomyShopGUI importer. A migration must use a trusted, version-aware serializer and must report any Bukkit/Paper metadata that cannot be represented exactly. The sample YAML above is a schema illustration, not a guaranteed universal hand-authored ItemMeta encoding. No legacy catalogue rows have been imported and no prices have been changed.


### Template decoding safety
If a product declares `item-stack` but Bukkit cannot decode it, catalogue loading rejects that product and logs a warning. It must never silently fall back to a plain material stack, because that would collapse a special variant into a generic product identity. Material and stack amount must also match the explicit product fields.
