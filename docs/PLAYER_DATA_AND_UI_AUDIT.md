# PlatinumBridge Player Data and UI Ownership Audit

**Status:** Source-level audit complete; persistence design and live-server parity remain unverified.
**Reviewed ref:** `docs/fresh-server-gradle-foundation`
**Scope:** Read-only review of current Java source and `config.yml`. No application code changed.

## 1. Player-data ownership map

| Data | Current owner | Key | Current storage | Default / behaviour | Lifecycle concern |
|---|---|---|---|---|---|
| Elden multiplier | `DataCache` | UUID | Static in-memory `HashMap` | 1.0 | Lost on restart; no player-quit eviction |
| Combined skill points | `DataCache` | UUID | Static in-memory `HashMap` | 0 | Lost on restart; unclear authoritative source |
| Combat state | `DataCache` | UUID | Static in-memory `HashMap` | false | Lost on restart; no timeout/death/quit cleanup shown |
| Mining boost | `DataCache` | UUID | Static in-memory `HashMap` | 0.0 | Lost on restart; no expiry or source-of-truth identified |
| Player prefix | `DataCache` | UUID | Static in-memory `HashMap` | `§7` | Lost on restart; overlaps likely external rank/chat ownership |
| Step distance | `StepCounterHandler` | UUID | Handler-local in-memory `HashMap` | 0.0 | Lost on restart; no quit cleanup; accumulated movement distance is named steps |
| Mechanic cooldowns/state | Individual handlers | UUID and/or local state | Handler-local maps/fields | Hard-coded per handler | Reset on restart; lifecycle/quit cleanup differs by handler |
| Reward providers | `RewardsManager` | Provider object | In-memory `ArrayList` | Empty until adapters register | Rebuilt at enable/reload; partial adapter init can leak listeners |
| Reward context | `RewardListener` → `RewardsManager` | Event/player | Per-event in-memory `HashMap` | Skill name and new level | Not a durable transaction or replay-safe record |

### Confirmed data flow and gaps

- `DataCache` has five static UUID-keyed maps and no read/write-to-disk mechanism.
- `StepCounterHandler` counts movement distance when the block below the player's current location is non-air. It does not persist the value and does not unregister UUID entries on quit.
- The PlaceholderAPI expansion reads both `DataCache` and the step handler. The step expansion calls `player.getPlayer()` without checking for an offline/null player and does not guard a null handler.
- `RewardsManager.calculateReward()` reads the step counter, then adds a calculated value to a transient context map. It has no durable ledger, unique event ID, duplicate guard, transaction boundary or recovery process.
- The inspected code does not establish a unified player-profile service, schema version, migration path, backup policy or authoritative ownership rules for these values.
- Do not assume balances or AuraSkills progression are owned by PlatinumBridge: the current code references external APIs, but this audit did not establish their persistence authority or live configuration.

### Proposed target (design only; not implemented)

1. Use UUID as the stable player identity; never use player name as the primary key.
2. Introduce a single profile/data service with explicit typed fields and versioned schema.
3. Separate authoritative persisted values from derived/cache values. Recompute derived values where possible.
4. Define ownership for every value before migrating it: PlatinumBridge, AuraSkills, Vault economy provider, another plugin, or external database.
5. Persist reward transactions with unique event IDs and idempotency protection before claiming rewards are reliable.
6. Define join/load, quit/save, async I/O, shutdown flush, corruption handling, backup and rollback behaviour.
7. Add data-migration previews and dry-run reports; never silently import the tracked local `server/` snapshot as production data.

## 2. Current UI/HUD ownership map

| Channel | Current PlatinumBridge evidence | Current status / collision risk |
|---|---|---|
| Sidebar / scoreboard | `config.yml` has `scoreboard.enabled`, update interval, title and pages with PlaceholderAPI tokens | Config-only in inspected source; no PlatinumBridge renderer/coordinator identified |
| Boss bar | `config.yml` has rotation interval, compass settings and frames | Config-only in inspected source; no PlatinumBridge renderer/coordinator identified |
| Nametag | `config.yml` has `nametags.enabled` | Config-only in inspected source; no renderer identified |
| Action bar | No central owner/renderer identified in inspected PlatinumBridge source | Ownership and external plugin conflicts unverified |
| Titles / subtitles | No central owner/renderer identified | Ownership unverified |
| Tab list | No central owner/renderer identified | Ownership unverified |
| Chat formatting / notifications | Prefix token exists in `DataCache`; no central chat coordinator identified | Prefix authority may conflict with permissions/chat plugins |
| Holograms / world displays | `DecentHologramsBridge` source exists but is not wired into `BridgeManager` | Not active through the inspected bridge bootstrap |
| Inventory menus | `PlatinumMenu` registers a listener and places a Nether Star in slot 8 on join/respawn | Fixed-slot item can overwrite an existing item; click launches `shop_menu`; no unified menu router identified |
| Other inventory screens | External menu/shop plugins are listed as soft dependencies or present in local library inventory | Live presence, ownership and channel use not established |
| Bedrock-specific presentation | Descriptor describes a “bedrock main menu”; inspected menu uses Bukkit inventory and a Nether Star | No Bedrock-specific UI implementation established |

### Immediate collision and safety findings

- `PlatinumMenu.giveMenuIcon()` uses `setItem(8, item)`, replacing whatever item occupies hotbar slot 8. This must be redesigned before enabling it broadly.
- The menu listener identifies its item through lore text rather than a persistent data container key. A robust item identity should use namespaced persistent metadata and retain a safe legacy transition.
- `/menu` is declared in `plugin.yml`, but the inspected bootstrap does not assign it an executor. The join icon runs `shop_menu`, which is a separate external command path.
- The config describes scoreboard, bossbar and nametag features, but the inspected Java inventory does not contain a central renderer for them. Configuration presence must not be treated as working gameplay/UI.
- The tracked `libs/` directory and soft-dependency list do not prove which plugins are installed on MineKeep or which display channels they currently control.

### Proposed target (design only; not implemented)

Create one UI/HUD coordinator with a channel registry and priority/ownership rules. Modules submit display intents; only the coordinator writes to managed channels. It should support:
- per-player layouts and preferences;
- priority, expiry and replacement rules for transient messages;
- a single sidebar/bossbar/tab/nametag composition policy;
- menu routing and item identity independent of fixed inventory slots;
- optional adapters for third-party providers;
- explicit Java/Bedrock capability fallbacks;
- debug diagnostics showing the current owner and active contributors for each channel.

Do not disable existing UI plugins during migration. Inventory each live channel first, then migrate one channel at a time with a reversible fallback.

## 3. Required evidence before implementation

- Current MineKeep plugin list and versions, obtained from the owner or a safe read-only server inventory.
- Which plugin owns balances, ranks, prefixes, skill progression, combat status and mining boosts.
- Whether step tracking is intended to mean blocks walked, movement distance, or actual footsteps; define treatment of teleportation, vehicles, flying, swimming and world changes.
- Current live scoreboard, bossbar, tab, nametag, chat, hologram and menu configuration.
- Agreed storage backend and backup/restore approach.
- Compatibility target for Paper and Java.

## 4. Acceptance checks for the future implementation batch

- A player profile is keyed by UUID and survives restart.
- Derived/cache values are explicitly marked and can be rebuilt.
- Quit and shutdown cleanup is tested; offline placeholder requests are safe.
- Reward replay does not duplicate grants.
- No existing inventory item is overwritten when opening or assigning the Platinum menu.
- Every managed HUD channel has one coordinator owner and a diagnostic view.
- A migration dry-run reports source, destination, conflicts and rollback path without changing live data.

**Approval boundary:** This document is an audit and target design only. It does not authorise source refactoring, live-server changes, data migration, plugin disablement, merge or deployment.
