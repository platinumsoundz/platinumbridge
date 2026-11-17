# Five Sleeves developer sandbox

## Purpose and release boundary

The Five Sleeves integration is a developer-testing direction inside PlatinumBridge. It is not part of the normal survival-server experience. PlatinumBridge's survival features remain the primary release target.

The sandbox is disabled by default:

```yaml
core:
  modules:
    sleeves:
      enabled: false
```

Only enable it on a separate development/test server. Do not enable it on a public survival server.

## Permissions

All current Sleeve test commands and prototype interactions require:

- `platinum.developer`

The permission defaults to operators in `plugin.yml`. Use your permissions plugin to grant it only to trusted developers on the development server.

## Current commands

- `/platinum sleeves status` — shows the developer's owned and equipped Sleeve IDs.
- `/platinum sleeves give 01` through `/platinum sleeves give 05` — places one neutral prototype item in the developer's inventory.

Right-click a prototype in the main hand to grant ownership and equip it. The item is consumed. The profile stores ownership and the equipped ID so the state survives reconnects.

## Current prototype behaviour

The five reserved technical IDs are:

- `the5sleeves:sleeve_01`
- `the5sleeves:sleeve_02`
- `the5sleeves:sleeve_03`
- `the5sleeves:sleeve_04`
- `the5sleeves:sleeve_05`

These are placeholders, not canon names or lore. They have no passive modifiers or active abilities. Their inventory appearance is intentionally neutral until canon-approved visual assets exist.

## Current limitations

- One Sleeve can be equipped at a time.
- The collection/status command is a basic developer diagnostic, not the final player GUI.
- Passive modifiers are data exposed by the loadout service; they are not yet applied to Bukkit attributes.
- Active ability IDs are gated by the loadout service, but no Sleeve-specific input binding or canon ability is registered.
- No custom Java or Bedrock Sleeve textures, models, animations or Geyser mappings are included yet.
- The sandbox is not a survival progression or loot system and does not alter survival drops, rewards or economy.

## Development acceptance checks

1. With the default configuration, module diagnostics show `sleeves` as disabled.
2. The Sleeve commands report the sandbox is disabled.
3. On a separate test server with the module enabled, a non-developer cannot issue or use a prototype.
4. A developer can issue each of the five prototypes.
5. Right-clicking a prototype records ownership and equips that ID.
6. `/platinum sleeves status` reports the saved state after reconnect.
7. Existing survival features work with the Sleeve module disabled.

Do not merge, deploy or change a live MineKeep server as part of these development checks without the owner's explicit approval.
