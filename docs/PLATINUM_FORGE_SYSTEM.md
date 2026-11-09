# Platinum Forge

## Current implementation

The standalone Forge foundation is being built as a first-party Platinum module. It currently provides:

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

The config setting core.forge.enabled and each individual upgrade's enabled flag default to false. The player-facing forge must remain disabled until the next implementation stage completes:

1. Server-authoritative item identity and tier metadata.
2. Ingredient and currency preflight checks.
3. Atomic ingredient/currency/item mutation with rollback on failure.
4. A native graphical Forge menu that matches the existing Platinum menu style.
5. Skill requirement checks against the native Platinum skill service.
6. Audit logging and tests for duplicate clicks, insufficient materials, failed persistence and inventory overflow.

The Forge must never consume ingredients or currency unless the upgraded item can be delivered and persisted. It must preserve vanilla enchantments and durability where the upgrade definition allows it.

## Design rules

- No external gameplay plugin dependencies.
- PDC-backed stable item IDs and upgrade tiers; names and lore are presentation only.
- Upgrade paths are data-driven and can later cover weapons, armour, tools, accessories and survival equipment.
- Rarity communicates progression identity and does not automatically mean raw damage.
- The current test scope remains the Platinum Sword and Sleeve prototype. The disabled armour/tool paths are design fixtures, not live items.
- The existing Nether Star menu and its visual layout are to be extended, not replaced.
