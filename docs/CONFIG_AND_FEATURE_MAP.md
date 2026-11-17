# PlatinumBridge — Configuration and Existing Feature Map

**Status:** Original audit baseline with subsequent implementation updates recorded below.  
**Source baseline:** current source inherited from repository baseline commit `38f0c8e6363a05d4059cf54e0a64cc94f362e72c`.

## 1. Existing configuration ownership

The current `config.yml` contains UI display settings and gameplay mechanics settings. The inspected Java source implements only the mechanics settings listed below. The scoreboard, nametag and bossbar sections are not backed by a central renderer in the inspected source.

| Config key | Default/current value | Current code owner | Observed behaviour | Status |
|---|---|---|---|---|
| `scoreboard.enabled` | false | None found | No scoreboard renderer found in Platinum Java source. | Config-only |
| `scoreboard.update-interval` | 20 | None found | No update task found. | Config-only |
| `scoreboard.title` | PLATINUMRPG | None found | No renderer found. | Config-only |
| `scoreboard.pages.*` | stats/skills text | None found | Placeholder strings are configured but not rendered by Platinum source. | Config-only |
| `nametags.enabled` | false | None found | No nametag renderer found. | Config-only |
| `bossbar.rotation-interval` | 3000 | None found | No bossbar rotation task found. | Config-only |
| `bossbar.compass.*` | disabled + display options | None found | No compass/bossbar renderer found. | Config-only |
| `bossbar.frames[]` | configured messages | None found | No frame display code found. | Config-only |
| `mechanics.double-jump.enabled` | true | MechanicsManager → BackDashHandler | Uses PlayerToggleFlightEvent to apply an upward velocity. Despite the handler class name, this is a vertical double-jump-style action, not a directional back-dash. | Implemented, naming mismatch |
| `mechanics.double-jump.base-height` | 0.6 | BackDashHandler | Base upward velocity, with AuraSkills agility contribution. | Implemented |
| `mechanics.air-dash.enabled` | true | MechanicsManager → AirDashHandler | Sneak-toggle while block below is air applies a forward velocity and configured Y force. | Implemented; overlaps other sneak actions |
| `mechanics.air-dash.multiplier` | 1.2 | AirDashHandler | Base forward velocity multiplier. | Implemented |
| `mechanics.air-dash.downward-force` | -0.2 | AirDashHandler | Vertical velocity component. | Implemented |
| `mechanics.floor-slide.enabled` | true | MechanicsManager → FloorSlideHandler | Sprint + sneak applies a directional velocity. | Implemented; no explicit grounded check |
| `mechanics.floor-slide.multiplier` | 1.5 | FloorSlideHandler | Base horizontal velocity multiplier. | Implemented |
| `mechanics.floor-slide.upward-force` | 0.1 | FloorSlideHandler | Vertical velocity component. | Implemented |
| `mechanics.grapple.enabled` | true | MechanicsManager → GrappleHandler | Fishing rod event checks for an item named “Grappling Hook”, then pulls player toward hook. | Implemented |
| `mechanics.grapple.multiplier` | 1.5 | GrappleHandler | Pull velocity multiplier. | Implemented |
| `mechanics.combat-roll.enabled` | true | MechanicsManager → CombatRollHandler | Sneak-toggle while block below is air applies a roll-like movement effect. | Implemented; airborne condition and AirDash overlap need review |
| `mechanics.combat-roll.multiplier` | 1.2 | CombatRollHandler | Base movement multiplier. | Implemented |
| `mechanics.attack.enabled` | true | MechanicsManager → AttackHandler | A named “Platinum Sword” modifies damage and applies knockback/sound on a cooldown. | Implemented |
| `mechanics.attack.sword-multiplier` | 1.5 | AttackHandler | Base damage multiplier, with AuraSkills strength contribution. | Implemented |
| `mechanics.crossbow-gun.enabled` | Not present in config; code fallback is true | MechanicsManager → CrossbowGunHandler | On a crossbow shoot event, removes one arrow from the player's inventory if any remain. | Partial; implicit default, no gun/reload implementation despite unused reload state |
| `mechanics.step-counter.enabled` | Not present in config; code fallback is true | MechanicsManager → StepCounterHandler | Tracks horizontal/total movement distance while block below player is not air; data is in memory. | Partial; implicit default; distance is labelled “steps”, no persistence |

## 2. Commands and permission behaviour

| Command | plugin.yml permission | Code-side check / executor | Current status |
|---|---|---|---|
| `/platinum` | `platinum.admin` | No executor assigned in Platinum.onEnable; CommandHandler is a stub and is not wired. | Declared but not operational through inspected bootstrap |
| `/menu` | None | No executor assigned. | Declared but not operational through inspected bootstrap |
| `/bridgereload` | `platinum.admin` | BridgeReloadCommand also checks `platinum.admin`; calls BridgeManager.reload(). | Wired; duplicate declaration/code check is consistent |
| `/open_sellgui` | None | BridgeCommand runs `sellgui all` as the player; no explicit permission check. | Wired; intended access policy needs confirmation |

At the historical source baseline recorded above, no explicit permission registry appeared in plugin.yml and only a narrow admin check was found. The active `feature/standalone-core` branch now includes `platinum.admin` / `platinum.developer` permission nodes and a named `CapabilityService`; see the current-branch note below.

| Menu entry point | Current behaviour |
|---|---|
| Join/respawn menu item | Places a Nether Star in slot 8, potentially replacing the player's existing item. |
| Menu item right-click | Runs `shop_menu` as the player; this differs from BridgeCommand's `sellgui all` command. |

The command and menu experience needs to be consolidated in the future shared menu/session framework. Preserve the current paths until their intended behaviours and server command dependencies are verified.

## 3. Existing player-facing mechanics: gaps to test

- **Double jump / BackDashHandler:** toggles flight off and applies upward velocity; no explicit restoration of allow-flight was found in this handler. Verify the full player flight lifecycle.
- **Air dash and combat roll:** both react to sneak toggles while airborne. Without an action priority/state machine, both can execute on the same input.
- **Floor slide:** reacts to sprint + sneak but has no explicit ground/air state guard.
- **Grapple:** depends on display-name text rather than a stable item ID/PersistentDataContainer identity.
- **Attack:** depends on a display name and AuraSkills placeholder lookup; no central weapon/item registry.
- **Crossbow gun:** the event removes an additional inventory arrow when one exists; verify against vanilla crossbow ammunition consumption to avoid double-consuming arrows.
- **Step counter:** measures distance moved, not discrete footsteps; counts are lost on restart and map entries are not evicted.
- **Cooldowns:** several handlers use independent in-memory maps and hard-coded 500 ms or 2,000 ms cooldowns rather than a shared typed settings/cooldown service.

These are audit/test targets, not authorisation to rewrite or remove existing gameplay.

## 4. UI/HUD design implication

The current config suggests a scoreboard, nametag and rotating bossbar experience, but no central UI/HUD implementation exists in the inspected Java source. Future UI work should therefore be a coordinated implementation rather than enabling several unrelated writers at once.

The planned coordinator should own:
- Sidebar/scoreboard.
- Action bar.
- Bossbar.
- Titles/subtitles.
- Tab list and nametags.
- Chat notifications.
- Holograms/world displays.
- Menus and inventory UI.

Every module should submit contributions through a shared API with priority, context, expiry, audience and fallback. The coordinator arbitrates one effective output per managed channel. External plugins must be inventoried and migrated one channel at a time with rollback.

## 5. Data and persistence implications

The current code stores:
- Step totals in StepCounterHandler's UUID map.
- Elden multiplier, combined skill points, combat state, mining boost and prefixes in static DataCache maps.
- Mechanic cooldowns and attack state in handler-local maps.

No durable player profile repository or migration layer is present in these inspected classes. The first platform implementation should define UUID profile lifecycle, repositories, cache ownership, persistence, backup/restore and safe migration before relying on these values for economy or progression.

## 6. Next work

1. Verify exact installed plugins and their plugin.yml names from current MineKeep evidence; local JARs alone do not prove installation.
2. Complete the permission and command parity map.
3. Build the HUD/UI ownership matrix against actual server plugins and configuration.
4. Define the first safe vertical slice and the tests needed to preserve current player-facing mechanics.
5. Continue source implementation in dependency order; record build and runtime evidence separately before release.

## Current-branch status note (2026-11-09)

This file contains historical configuration and feature mapping. The active implementation branch is now feature/standalone-core; use [Release Readiness](RELEASE_READINESS.md) for the current source inventory, verification status and disabled/Coming soon policy. Configuration presence does not prove a feature is enabled, safe or complete. Before exposing a feature, verify its module state, GUI handler, permissions, persistence and restart behaviour.


## Current-branch platform additions — Batch 1

The historical inventory above remains a snapshot of the inherited baseline and must not be treated as a complete description of the current branch. The active source now also includes:

- `ConfigSchema`: typed validation for selected safety-critical module, progression, HUD, movement and mechanic settings. Invalid values are reported and replaced in memory with safe defaults; the config file is not silently rewritten.
- `ConfigurationEngine.previewReload()`: read-only candidate parse and typed fallback preview.
- `ConfigurationEngine.reloadValidated()`: parses YAML before reloading the active configuration and rejects malformed input.
- `CapabilityService`: named admin/developer capabilities mapped to the existing Bukkit permission nodes; unknown capabilities deny access.
- `DeveloperSettingsService`: code-registered typed settings, validation, optional confirmation and audit reporting.
- `RuntimeHealthMonitor`: module-state, data-folder writability and periodic configuration checks.

This is a deliberately explicit schema allowlist, not validation of every key in the large legacy configuration file. See [Diagnostics and Recovery](DIAGNOSTICS_AND_RECOVERY.md) and [Current Bootstrap and Lifecycle](CURRENT_BOOTSTRAP_AND_LIFECYCLE.md) for current behaviour and remaining expansion.


## Batch 2 player-data update (source implementation complete)

- Profile schema is now version 6.
- Decimal statistics remain available for measurements such as distance and fractional values.
- Exact integer counters use the separate `counters.*` YAML namespace and `PlayerProfile.longStatistic` APIs. Skill XP and skill level values use this path. Generic canonical ownership is stored under `ownership.content`; Sleeve-specific accessors remain compatible.
- Schema 0–3 skill XP/level values are migrated only when they are non-negative whole numbers no larger than 2^53, where every integer is exactly representable by the legacy `double` storage. Larger or fractional values are not guessed.
- Profile persistence writes a temporary file, preserves the previous primary as `.yml.bak`, then replaces the primary. A backup failure aborts replacement.
- When the primary profile is missing or invalid YAML, the loader can read the backup; it does not overwrite the damaged primary during recovery.
- Before rotating a backup, the save path checks that the existing primary parses and belongs to the same player. An invalid primary cannot replace an existing good backup.
- This is a local file safety improvement, not a transactional database or an asynchronous storage engine. Player profile access remains main-thread-only. Isolated tests now cover profile round-trip, exact counters, generic ownership, backup recovery, backup preservation and future-schema rejection.
- `ContentDefinition` now carries versioned tags, numeric attributes, display metadata, platform asset references and optional extension references for behaviour, interaction, progression and rewards. These references are contracts only; they do not imply those future engines are implemented.
- `PlayerProfile.ownedContent` stores canonical IDs for future creatures, vehicles and equipment. Existing Sleeve ownership methods remain supported and mirror into the generic set.
- Built-in Platinum sword and grappling hook items are stamped with both legacy `item_id` and canonical `content_id`; callers can resolve old item IDs through `LegacyContentIdentityRegistry`.

- Reward transaction ledger validates canonical transaction keys and known states, preserves a backup before replacing a valid primary, and can recover from a missing or invalid primary using its backup. It remains an at-most-once gate; STARTED/FAILED transactions are not replayed automatically.
- Nether Star profile navigation now links to overall progression and the native skills list. Skill list entries open a read-only detail view; disabled skill modules are handled without calling an unavailable service.

- `ContentDefinitionLoader` scans top-level `plugins/Platinum/content/*.yml` files and validates each independently. Invalid YAML, invalid IDs/kinds, invalid metadata and duplicate IDs are logged and skipped without preventing later definitions from loading. See [Content Definition Schema](CONTENT_DEFINITION_SCHEMA.md) for the YAML contract and limitations.


## Batch 2 gameplay and persistence integration

- The canonical content module starts before the item module. The item module requires `content` and its item identity service resolves canonical IDs from new metadata or maps retained legacy item IDs through the compatibility registry.
- Skill awards are connected to gameplay events:
  - Mining: recognised ore and stone-family blocks
  - Farming: mature ageable crops
  - Foraging: logs, wood, stems, hyphae, leaves and bamboo
  - Excavation: soil, sand, gravel, clay, mud, snow block and terracotta families
  - Fishing: successful fish catches
  - Fighting: eligible hostile mob kills
  - Archery: successful arrow damage
  - Defence: received damage with a cooldown
  - Alchemy: completed brewing cycles attributed to the most recent brewing-stand user
  - Enchanting: successful enchantment-table actions
  - Agility: grounded movement milestones
- Each skill award is configurable through its existing `core.skills.rewards.*` XP amount. Setting an amount to zero disables that award source; the overall `skills` module can also be disabled.
- Ordinary action XP mutates the loaded profile and is persisted by profile autosave/session save. This avoids synchronous disk writes for every block/hit, but a crash can lose changes since the last save.
- Player-placed and world-formed skill-relevant blocks are excluded from XP during the current session. The provenance cache is bounded and in-memory; it resets on restart, so durable block provenance and restart-proof anti-farm checks remain future work.
- Brewing-stand attribution is in-memory and tracks the most recent player to interact with each stand; it is removed when that player quits.
- Progression rollback now removes only grants introduced by the failed transaction and does not create explicit ability locks.
- Profile `exists` checks primary and backup files. Profile `delete` removes primary, backup and temporary files to prevent deleted profiles being resurrected from recovery data. Negative schema versions are rejected.

- Schema 6 persists unique player-owned content instances under `ownership.instances.<instance-uuid>`, with canonical definition ID, level, exact XP, optional custom name, numeric attributes and string metadata. Multiple individuals of one creature species or model can be stored independently.
- Each player is capped at 1,000 owned content instances. Each instance is capped at 64 attributes, 64 metadata fields, 64 custom-name characters and 512 characters per metadata value. Instance definition IDs are immutable after creation.
- Profile persistence tests now simulate a failed backup rotation and verify that the existing primary profile remains readable and unchanged.
- Reward-ledger recovery tests verify that a valid backup survives replacement of a damaged primary and that uncertain `STARTED` transactions are not replayed.
- Content definitions now include a dedicated `SLEEVE` kind, and extension references are validated as canonical namespaced content IDs rather than arbitrary non-empty strings.


## Batch 2 final integration update (2026-11-10)

- All 11 native skill award sources are connected to the profile-backed progression service and are visible through the Nether Star skills list and individual read-only skill detail pages. The profile summary now also shows owned canonical content definitions and unique owned content-instance counts.
- Profile load/save failures are now reported to the diagnostics collector. Failed quit saves leave the profile loaded rather than unloading unsaved state; autosave interval is bounded to 30–3,600 seconds to prevent unsafe tick conversion from extreme configuration values.
- Reward providers are isolated from one another: a provider exception is recorded and the remaining providers still run. If any provider fails, the transaction is marked FAILED and is not replayed automatically, because an external side effect may already have occurred. This is at-most-once safety, not automatic compensation.
- Economy audit-write exceptions no longer change the result of an already durable balance transaction. Audit failure is not a reason to report a committed payment as failed and invite a duplicate retry.
- Focused test additions now total 35 for Batch 2. The additions include unversioned schema-0 profile migration and the rule that FAILED reward transactions remain non-replayable. Tests are committed but not executed in a verified build.
- Reward-ledger retention/compaction is intentionally not automatic: deleting old idempotency keys could allow old events to pay twice. A future retention design needs a durable event horizon or explicit reconciliation policy.


## Batch 3 survival/RPG/environment integration

The current branch now has an elapsed-time survival simulation and a typed configuration allowlist for its safety-sensitive settings.

- `core.survival.tick-seconds`: 5–300 seconds; default 10. Per-minute values are scaled to this interval. This cadence is read at module startup and requires restart to change.
- `core.survival.features.*`: independent `thirst`, `stamina`, `temperature`, `injuries`, `food-illness` and `world-events` switches. All default to true. The whole module remains separately controlled by `core.modules.survival.enabled`.
- Existing recipe and event toggles remain separate: `medical-recipes.enabled`, `events.blood-moon-enabled` and `events.acid-rain-enabled`.
- Per-minute thirst drain, temperature change, injury recovery, infection exposure, food-poisoning recovery and dehydration damage now scale with the configured simulation interval. Bleeding uses its own one-second scheduler and configurable damage interval; Acid Rain uses an explicit independent damage interval.
- Configuration validation now covers survival cadence, rates, probabilities, thresholds, durations, protection caps and independent switches. Invalid known values are corrected in memory and reported; YAML is not silently rewritten.
- Medical treatment persists the changed condition state before consuming a supply; failed persistence restores the in-memory condition snapshot and leaves the supply untouched.
- Survival player/world tick errors and event HUD failures feed diagnostics. Individual Acid Rain exposure and per-world event processing are isolated.
- The Nether Star survival page and sidebar HUD show current enabled feature values and indicate disabled mechanics. Admins can toggle all six feature switches, Blood Moon, Acid Rain and medical crafting recipes from Admin & Developer → Survival & Environment in the Nether Star menu.
- 9 focused test cases were added/extended for elapsed-time arithmetic and survival config validation. They are committed but not executed in a verified build.

See [Platinum Survival System](PLATINUM_SURVIVAL_SYSTEM.md) and [Survival Core Batch 7](SURVIVAL_CORE_BATCH_7.md). This does not imply full weather ecology, shelter scoring, disease outbreaks, treatment stations or all planned events are implemented.

## Planned spawn village and world-structure configuration

The native spawn-village feature is assigned to Batch 6 and is not implemented yet. The following are design-level configuration families, not active YAML keys:

- `core.spawn.enabled`: master switch for spawn routing/hub services.
- `core.spawn.world`: explicitly selected hub world.
- `core.spawn.location`: configured spawn anchor and orientation.
- `core.spawn.new-player-routing`: whether first-time joins route to the hub.
- `core.spawn.return-shortcut`: whether the Nether Star offers return-to-spawn.
- `core.spawn.protection`: hub safe-zone policy and optional protection adapter.
- `core.spawn.structure.enabled`: independently controls village generation.
- `core.spawn.structure.blueprint`: first-party versioned blueprint identifier.
- `core.spawn.structure.anchor`: structure placement origin, separate from player spawn.
- `core.spawn.structure.blocks-per-tick`: bounded placement budget.
- `core.spawn.structure.preview-required`: requires preview and staff confirmation.
- `core.spawn.structure.rollback-enabled`: records original states and safe restoration policy.

No config key should be added as active until its service and safe behaviour exist. The structure generator must validate a designated footprint, never silently overwrite player builds, avoid forced chunk loads, respect protection, and provide pause/cancel/repair/rollback. Spawn routing must remain usable if structure generation is disabled or unavailable.


## Batch 5 current-branch additions — 2026-11-10

- `core.combat`: profile-backed PvP tag duration, logout policy, safe-zone cuboids, boss phase switch and elemental damage multipliers. Safe-zone regions are empty by default; all elemental multipliers are neutral.
- `core.equipment.armor-set-bonuses`: optional full matching four-piece armour mitigation, disabled by default.
- `core.gathering`: sneak requirement, bounded chain size/radius, independent safe vein-mining and tree-felling toggles. Both chain actions default off and route extra blocks through the normal player break event.
- `core.professions` and `core.modules.professions`: eleven profession tracks, configurable progression curve, per-action/exploration cooldowns and reward values. Profession XP is stored in existing profile long-statistics and shown from the Skills page.
- `core.mobs.ranks.boss`: native boss-rank generation remains disabled by default; boss rank multipliers/chance are configurable. Boss bonus loot tables are empty by default under `core.combat.boss-loot`.

The Admin & Developer Systems Nether Star page exposes live toggles for safe-zone protection, boss phases, elemental affinities, armour bonuses, vein mining, tree felling, profession progression, boss-rank spawns, plugin teleports during tags and the combat logout policy. Safe-zone coordinate entries themselves remain YAML-managed and require a restart to reload.\n\nConfiguration presence does not prove a feature is verified. The disabled/neutral defaults and release gates remain authoritative.


## V2-04E — typed metadata and reload safety

`ConfigSchema.definitions()` exposes immutable metadata for every currently schema-validated primitive setting: path, value type, minimum/maximum, fallback and reload policy. Every existing rule defaults to `RESTART_REQUIRED`. Unknown paths also default to `RESTART_REQUIRED`; a setting must not be labelled `LIVE` or `SERVICE_RELOAD` until its owning module implements a safe prepare/apply/rollback contract.

`ConfigurationEngine.previewChangeImpact()` compares the on-disk candidate against the active in-memory configuration without changing either. `/platinum config preview` lists changed paths and whether a restart is required. `reloadValidated()` now refuses to replace the active Bukkit configuration when any path differs. This prevents a partial reload where module services retain constructor-time settings while the central config object changes.

**Current operational rule:** edit settings, run `/platinum config preview`, then restart the plugin/server to apply changes. A no-change reload is permitted. The general module registry does not yet have a transactional hot-reload lifecycle; do not imply that module enable/disable or `JavaPlugin.reloadConfig()` is sufficient.

The shop reload command uses the same guard and will refuse a changed file until the shop service has a dedicated safe catalogue-replacement transaction. This is deliberate safety behaviour, not a promise that shop changes can be hot-reloaded today.


### Dependency policy boundary

There are currently two related but non-identical dependency models:

- `FeatureTogglePolicy` maps legacy YAML parent/child switch paths (for example adventure parent and pet stable child).
- `FeatureRegistry` resolves stable module-owned feature IDs and their declared feature dependencies.

They are not blindly merged because one models legacy config paths while the other models module feature identities and readiness. A future migration must map each old path to a stable feature ID, preserve defaults, and test parent/child behaviour before retiring the legacy policy. Until then, both remain explicit and documented rather than creating an unsafe implicit conversion.
