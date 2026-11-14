# Platinum Starter Kit

The Starter Kit module grants configured items once per player, including players who joined before the module was installed.

## Default items

- One empty map (`MAP`)
- One spyglass (`SPYGLASS`)
- One clean vanilla water bottle (`POTION`, explicitly typed as `WATER`), which restores the configured thirst amount when consumed while thirst is enabled

## Configuration

In `config.yml`:

```yaml
core:
  starter-kit:
    enabled: true
    items:
      map:
        enabled: true
        material: MAP
      spyglass:
        enabled: true
        material: SPYGLASS
      water-bottle:
        enabled: true
        material: POTION
```

Set `core.starter-kit.enabled` to `false` to disable all starter grants. Each item can also be enabled or disabled independently. The material can be changed to another valid Bukkit material name.

## Grant and inventory safety

- Grants happen on player join, not on death, every respawn or repeated visits to spawn.
- The grant ledger is stored in `plugins/PlatinumBridge/starter-kit-grants.yml`.
- Each player/item pair is tracked separately, so enabling a new item later grants only that item to existing players.
- Items are added only when there is inventory space. The module never drops starter items on the ground or overwrites inventory slots.
- Items carry a Platinum persistent-data marker so a ledger-save failure can be reconciled without immediately issuing a duplicate.
- Disabling an item does not remove items already received.
- The module does not alter third-party plugin settings or player data outside its own grant ledger.

The module is independent of Survival and does not require external plugins.
