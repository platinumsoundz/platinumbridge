# PlatinumBridge V2-01 — Source-to-Feature Audit (Part 3: Commands, Menus and Permissions)

**Audit date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Source baseline:** `fb02d43b740dc8f588bd5e37e89976b6fa990445`  
**Status:** IN PROGRESS — static command/menu/security inventory only  
**Method:** Read-only source inspection. No build, test or runtime action.

## 1. Command surface

### Top-level Bukkit commands

`plugin.yml` declares exactly three command roots:

| Command | Executor | Intended purpose |
|---|---|---|
| `/platinum` | `PlatinumCommand` | Main player menu, admin/developer centre and broad subcommand router |
| `/menu` | `PlatinumMenu` | Main player menu |
| `/atlas` | `AtlasCommand` | World Atlas and personal waypoints |

The bootstrap binds all three executors in a guarded startup stage. It also registers `PlatinumCommand` and `PlatinumMenu` as listeners outside individual feature-module contexts.

### Subcommands found in PlatinumCommand

Static inspection found these first-argument routes:

`debug`, `plugins`, `balance`, `pay`, `market`, `guildbank`, `economy`, `money`, `shop`, `trade`, `moderate`, `survival`, `event`, `config`, `health`, `platform`, `modules`, `diagnostics`, `rewards`, `progress`, `xp`, `level`, `skills`, `abilities`, `ability`, `sleeves`, `setting`, `confirm`, `cancel`, `menu`, `admin`.

The `plugin.yml` usage line lists only a subset of these routes. Static inspection did not find an `onTabComplete` implementation in `PlatinumCommand`.

**Audit findings:**
- The command surface is substantially broader than the top-level YAML description/usage communicates.
- No tab-completion implementation was found in the root command class; verify whether any other completion provider exists before finalising the gap.
- Each subcommand still needs a detailed audit for player-vs-console support, argument validation, permission/capability check, disabled module handling, transaction safety, help output and consistent return messages.
- Commands are globally registered, not individually owned by optional modules. They must return a clear unavailable response when a target module is disabled.
- Do not remove or rename existing commands during the audit; first record compatibility and menu callers.

## 2. Permission and capability model

### Declared plugin permissions

| Permission | Default | Purpose |
|---|---|---|
| `platinum.explorer.atlas` | true | Atlas and waypoint access |
| `platinum.vip` | false | VIP cosmetic/reward eligibility only |
| `platinum.admin` | op | Administration |
| `platinum.developer` | op | Validated developer tools/settings/diagnostics |
| `platinum.moderator` | false | Parent moderator role |
| `platinum.moderator.reports` | false | Reports |
| `platinum.moderator.warn` | false | Warnings |
| `platinum.moderator.mute` | false | Mutes |
| `platinum.moderator.kick` | false | Kicks |
| `platinum.moderator.tempban` | false | Temporary bans |

### CapabilityService

`CapabilityService.standard()` registers named capabilities for:
- admin panel, health, modules, platform, rewards and config;
- moderation reports, warn, mute, kick and tempban;
- developer tools, settings, diagnostics and spawn editing.

Unknown capability IDs fail closed. This is a good foundation.

### Remaining permission audit

- Compare every command/menu action against the capability registry and YAML permission nodes.
- Find direct `hasPermission` checks that bypass named capabilities and decide whether they are intentional.
- Confirm no player-facing economy, property, NPC, item, teleport or admin mutation can be triggered through an unguarded alternate path.
- Verify moderator permissions cannot inherit administrator/developer powers.
- Verify permission checks occur in service methods as well as the UI/command entry point, so alternate access paths cannot bypass them.
- Add a permission matrix to the feature register: action, capability, node, default, console policy, target scope and audit requirement.

## 3. Menu and player-interface inventory

`PlatinumMenu.java` is approximately 244 KB and contains a large multi-page inventory router. Static inspection found page identifiers for:
- Main and category hubs: player, progression, world, community, economy, utilities and developer.
- Profile, progression, skills, skill detail, character build, respec confirmation, professions and job confirmation.
- Survival, RPG combat/mob/world/survival/advanced/HUD settings and movement.
- Atlas, adventure, companions and adventure settings.
- Quests, achievements, titles and leaderboards.
- Community players, mail, guild bank, guild challenges, reports, moderation history and moderation actions.
- Properties and furniture.
- Spawn village.
- Forge and forge confirmation.
- Shop, shop categories and marketplace/listing confirmation.
- Trade players, requests, sent requests and request decisions.
- HUD settings, handbook and diagnostics/detail pages.
- Sleeve-specific pages and handlers.

The page switch routes many actions to separate handlers, and the main menu is organised around seven category hubs.

### Important finding: 5 Sleeves UI residue

The current menu source contains:
- A dedicated `SLEEVES` page.
- A sleeve collection slot and sleeve test slot.
- Sleeve handlers and open methods.
- 82 textual Sleeve references across the file.

The `sleeves` module is configured disabled, but the menu and command source still retain the feature routes. This is inconsistent with the V2 decision that The 5 Sleeves is on hold and excluded from the universal product scope.

**Required disposition:** keep historical prototype source/data safely for now, but hide or disable all Sleeve-specific player-facing routes and commands as a separately reviewed scope-cleanup task. Do not build new Sleeve mechanics. Confirm no shared generic item/progression service is accidentally dependent on the Sleeve prototype before removal.

### Menu architecture risks

- A single very large class owns many pages, handlers and route decisions. This is a maintainability and regression risk as V2 expands.
- The menu must not be the only access path; commands/NPCs/signs should call the same service operations.
- Every menu action needs a central action registry or equivalent readiness/permission check, not only a rendered item.
- The menu must explain unavailable, disabled, locked, permission-denied and not-yet-configured states distinctly.
- The menu's registration is outside module contexts; global listener cleanup and module-aware routing need a deliberate design.
- Existing `MENU_ACTION_MATRIX.md` should be reconciled against current source and expanded to include module state, capability, service owner, action outcome and failure feedback.

## 4. UI/HUD consistency

A dedicated `HudModule` exists in current source, with configurable sidebar, nameplates, health, mob tracker, boss bars and action bars. This is newer than older UI ownership notes.

Still required:
- Trace exact owner of each HUD channel and prevent collisions with other plugins.
- Confirm UI channel arbitration and cleanup on module disable/player quit/world switch.
- Verify menu and HUD settings are player-persistent and permission-aware.
- Define Java/Bedrock fallbacks and accessibility settings.
- Reconcile the older `PLAYER_DATA_AND_UI_AUDIT.md` and `CONFIG_AND_FEATURE_MAP.md` so their historical observations are not mistaken for current source state.

## 5. Commands and menus: status

| Area | Current source status | V2 assessment |
|---|---|---|
| Three top-level commands | Executors bound in bootstrap | Source wiring confirmed; runtime unverified |
| /platinum subcommands | 31 first-argument branches found | Large source surface; full subcommand audit pending |
| Tab completion | Not found in PlatinumCommand | Likely gap; repository-wide check pending |
| Named capabilities | Fail-closed registry exists | Foundation confirmed; full route coverage pending |
| Menu page router | Large multi-page router exists | Source foundation confirmed; action/readiness matrix pending |
| HUD channels | Dedicated HudModule exists | Source foundation confirmed; ownership/collision tests pending |
| NPC menu access | Starter village has NPC-related code; no general NPC action registry confirmed | Partial |
| 5 Sleeves menu routes | Still present in menu and command source | Out of V2 scope; cleanup needed |

## 6. Next checks

1. Inspect every `PlatinumCommand` handler and build a complete argument/permission/console matrix.
2. Reconcile every menu slot and page with `MENU_ACTION_MATRIX.md` and actual service methods.
3. Inspect whether every action rechecks permissions and module readiness at the service boundary.
4. Find any external tab-completion provider, and document command aliases if present.
5. Trace HUD channel arbitration and player preference persistence.
6. Plan safe removal/hiding of Sleeve UI routes without deleting the preserved prototype.
7. Confirm no menu action can create item loss, duplicate transactions or bypass feature ownership.
8. Update the V2 Feature Register only when each individual route has source and test evidence.

**Conclusion:** PlatinumBridge has a substantial player menu, command tree and a fail-closed named capability foundation. The biggest interface risk is the very large central menu router and global command/listener ownership. The clearest scope inconsistency is that 5 Sleeves is disabled but its player-facing routes remain in the menu and command source.


## Active-branch correction — V2-01B, 2026-11-13

This document's command list is a historical snapshot from 2026-11-12. The active `feature/standalone-core` source has since removed the `sleeves` first-argument route and `handleSleeveCommand` from `PlatinumCommand`, along with the Sleeve Collection/loadout and developer test-item routes from `PlatinumMenu`. The `sleeves` module/prototype source and stored profile fields remain preserved but disabled. The current root command list and menu dispatch are recorded in [Menu Action Matrix](MENU_ACTION_MATRIX.md) and [V2-01B Feature Crosswalk](PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md). No player data was migrated or deleted.
