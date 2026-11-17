# PlatinumBridge content definition schema

**Status:** Implemented source contract and YAML loader; no custom creature, vehicle or AI content is implied by the schema alone.

Content definitions live in:

`plugins/Platinum/content/*.yml`

The built-in catalog is registered first. Each external YAML file is then parsed and registered independently. A malformed file, invalid ID, unsupported kind or duplicate ID is rejected and logged; later files continue loading. External definitions cannot silently replace built-in IDs.

## Example

```yaml
schema-version: 1
id: platinum:storm_wolf
kind: ENTITY
display-name: Storm Wolf

tags:
  - creature
  - rare
  - electric

assets:
  java: entities/storm_wolf
  bedrock: textures/entity/storm_wolf

attributes:
  health: 42
  movement:
    speed: 0.32
  combat:
    attack: 7

references:
  behaviour: platinum:storm_wolf_behaviour
  interaction: platinum:storm_wolf_interactions
  progression: platinum:creature_growth
  reward: platinum:storm_wolf_drops
```

## Fields

| Field | Requirement | Meaning |
|---|---|---|
| `schema-version` | Required, positive integer | Version of this definition's data contract |
| `id` | Required, namespaced ID | Stable identity; never use display text as an ID |
| `kind` | Required | One of the current `ContentKind` values: ITEM, BLOCK, ENTITY, VEHICLE, EFFECT, SLEEVE or OTHER |
| `display-name` | Optional | Player-facing label; blank is permitted for reserved/internal definitions |
| `tags` | Optional list | Lowercase classification tags such as creature, rarity or element |
| `assets` | Optional string map | Platform asset references, commonly java and bedrock |
| `attributes` | Optional nested numeric map | Finite base values such as health, movement speed, durability or capacity; nested paths are flattened |
| `references` | Optional string map | Named links to other canonical content IDs, e.g. behaviour, interaction, progression and reward definitions |

## Rules and boundaries

- IDs use `namespace:value` and are stable across Java and Bedrock presentation.
- Attribute values must be numeric and finite. Their units and gameplay interpretation belong to the owning engine.
- Extension references must themselves be valid namespaced content IDs. The referenced engine/profile must exist before it can be used.
- Asset references are identifiers/paths, not proof that the referenced pack assets exist.
- The loader does not execute scripts, load third-party code, or create mobs/vehicles by itself.
- Unknown or duplicate definitions are rejected per file; they do not prevent independent definitions from loading.
- Definitions are currently loaded into an in-memory registry at startup. Hot reload, live entity migration, content updates and per-definition persistence are not implemented.
- The YAML loader currently scans top-level `.yml` files only.

## Equipment Mastery metadata

Content tags may include one rarity label: `common`, `uncommon`, `rare`, `epic`, `legendary` or `mythic`. The equivalent `rarity.<label>` form is also accepted. Equipment Mastery uses the highest recognised rarity tag as a small, bounded modifier; unknown tags are ignored.

The following optional numeric attributes are consumed by Equipment Mastery when the item carries the matching canonical `content_id`:

| Attribute | Applied to |
|---|---|
| `mastery.damage_multiplier` | Melee mastery damage |
| `mastery.projectile_multiplier` | Bow/crossbow mastery damage |
| `mastery.defence_multiplier` | Armour mastery damage reduction |
| `mastery.mining_multiplier` | Pickaxe mastery XP bonus |
| `mastery.durability_multiplier` | Mastery durability-save chance |

Each attribute is clamped to 0.75–1.25. Rarity, the applicable attribute and generated mob-equipment rank modifiers are combined and clamped again, while the existing global mastery caps remain authoritative. Built-in content does not currently declare these optional modifiers; ordinary vanilla items retain neutral metadata modifiers.

## Current integration

- Built-in Platinum Sword and Grappling Hook have canonical content IDs and retain their existing legacy item IDs.
- The five reserved Sleeve definitions use the dedicated `SLEEVE` kind rather than being hidden in `OTHER`.
- New item stacks receive both IDs in persistent metadata.
- Legacy item IDs can resolve through `LegacyContentIdentityRegistry`.
- Player profiles persist generic owned content IDs under `ownership.content`, including future creature, vehicle and equipment ownership. Sleeve-specific methods remain compatible.


## Player-owned instances

The content registry describes a reusable definition (for example `platinum:storm_wolf` or `platinum:hover_buggy`). A `ContentInstance` represents one individual owned by a player. Each instance has a unique UUID, canonical definition ID, level, exact XP, optional custom name, numeric state attributes and string metadata. Two creatures with the same species ID therefore remain separate individuals with independent state. Player profiles persist these under `ownership.instances`; the registry definition and player instance are separate records. The current profile cap is 1,000 instances per player, with bounded custom data. Creature capture, vehicle spawning, behaviour, combat, garages and storage UIs are not implemented merely by adding this record.
