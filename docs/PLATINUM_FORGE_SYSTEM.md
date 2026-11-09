# Platinum Forge

## Current implementation

The standalone Forge foundation is being built as a first-party Platinum module. It currently provides:

- A Platinum Forge entry in the existing Nether Star menu, preserving the current main-menu layout and adding a dedicated Forge page.
- A main-hand upgrade transaction coordinator with preflight checks for item path/tier, loaded player profile, skill level, Platinum XP, ingredients and native economy balance.
- Inventory snapshot/rollback, Platinum XP persistence/rollback and a separate idempotent refund transaction if the item mutation fails after currency debit.
- An explicit confirmation screen showing the tier transition, Platinum XP, currency, ingredients and skill requirement before a transaction can begin.
- PDC-backed Forge path and tier metadata, plus a dedicated equipment-identity service. The Platinum Sword must carry its canonical item ID; vanilla leather armour and wooden pickaxes receive stable path-specific IDs only when an upgrade is committed. Display names are never used to identify equipment.\n- Upgrade metadata changes preserve existing enchantments, durability, attributes and unrelated PDC values; Forge-managed tier/rarity lore is refreshed instead of duplicated.
- Audit records for successful upgrades and rolled-back attempts.
- Immutable upgrade definitions with stable IDs, path IDs, tier transitions, category, rarity, skill gates, currency/experience costs and material requirements.
- A registry that rejects duplicate upgrade IDs and ambiguous next steps within a path.
- Configuration loading and validation through the Forge module.
- Automated tests for definition validation, path lookup, duplicate prevention, immutable ingredient costs and the shipped starter catalogue.

The initial blueprint catalogue contains three deliberately disabled examples:

| Path | First upgrade | Gate |
|---|---|---|
| Platinum Sword | Tempered Platinum Sword | Fighting 5 |
| Leather armour | Treated Leather Armour | Defense 3 |
| Wooden pickaxe | Reinforced Wooden Pickaxe | Mining 3 |

These are upgrade-path blueprints only. They do not add new shop products, hand out new test weapons, or alter existing player items.

## Safety gate

The config setting core.forge.enabled and each individual upgrade's enabled flag default to false. The Forge page is visible, but the configured blueprints remain disabled. Do not enable player upgrades until the following hardening and verification stage completes:

1. Compile and test the Paper API integration on a working CI runner.
2. Add durable profile/economy persistence verification around upgrade completion and restart recovery.
3. Add transaction tests for insufficient materials, skill gates, duplicate clicks, provider failure, rollback and refund failure.
4. Extend transaction tests and verify the confirmation screen on the Paper test server.
5. Expand the item-path whitelist deliberately; never infer an upgrade path from a display name.
6. Preserve enchantments, attributes and durability according to explicit per-path rules.

The Forge must never consume ingredients or currency unless the upgraded item can be delivered and persisted. It must preserve vanilla enchantments and durability where the upgrade definition allows it.

## Design rules

- No external gameplay plugin dependencies.
- PDC-backed stable item IDs and upgrade tiers; names and lore are presentation only.
- Upgrade paths are data-driven and can later cover weapons, armour, tools, accessories and survival equipment.
- Rarity communicates progression identity and does not automatically mean raw damage.
- The current test scope remains the Platinum Sword and Sleeve prototype. The disabled armour/tool paths are design fixtures, not live items.
- The existing Nether Star menu and its visual layout are to be extended, not replaced.
