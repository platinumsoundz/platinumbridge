# V1 Command Register and Interaction Standard

**Date:** 2026-11-13  
**Status:** CMD-01 source implementation complete (unverified); wider command catalogue remains separate  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`

## CMD-01 source checkpoint — 2026-11-13 (updated after CORE-10)

- `/population` is a declared root command routed to the existing population handler; the `/platinum population` path remains available.
- `/menu` remains the ordinary menu command. `/platinum:menu` is registered as the preferred short namespaced alias, with collision detection rather than overwriting another plugin's command.
- `/grave` and `/tombstones` are declared roots and share the same tombstone command handler, including owner list, public list after ten minutes, UUID retrieval and permission-gated recovery review.
- Command handlers remain shared; aliases do not duplicate gameplay logic.
- The plugin descriptor now uses `name: platinum-core`. Startup migrates the old `plugins/platinum-core-v1` data directory only when the new directory is absent or empty. If both contain data, startup fails closed and preserves both for manual comparison rather than merging or overwriting. All identified plugin-derived persistent-data keys now use the stable `platinum-core-v1` namespace helper, preserving existing item, sleeve, companion, vehicle, spawner, equipment-mastery, survival, mob, NPC, menu, encounter, dungeon, trade, spawn-village, property, forge, shop and tombstone identities.
- Added `/platinum onboarding` for optional player-led quick start (status, complete, skip and review/resume) and `/platinum profile export|import` for bounded same-UUID profile transfer. Export is player-self and server-side; import is staff-only, requires the target offline/unloaded and uses the fixed UUID export path.
- Other short roots in the larger register remain planned until each has a real handler, permission mapping, tab completion and source acceptance.
- NPC action binding remains a separate later feature; this batch does not execute arbitrary commands from NPC clicks.
- No build, tests, CI, server or deployment action was performed.

## Owner-approved command direction

The user wants feature commands available as short, direct root commands. Players and staff should not have to type `/platinum` before every action. Examples include `/admin`, `/moderate`, `/balance`, `/shop`, `/skills`, `/grave` and `/debug`.

The existing `/platinum <subcommand>` routes should remain as compatibility/administrative entry points where practical. The short commands should route into the same underlying handlers and services; do not duplicate business logic.

The user also wants eligible commands to be assignable to NPC interactions in a future configuration system. An NPC click should invoke a registered Platinum action as the clicking player, not run an unrestricted console command.

## Current registered root commands — source inspection

The current `plugin.yml` registers these six roots:

| Root command | Current purpose |
|---|---|
| `/platinum` | Existing command root, menu/admin, onboarding and profile transfer entry point |
| `/menu` | Player menu |
| `/population` | Living Population status/create/spawn route |
| `/grave` | Permanent tombstone view/recovery |
| `/tombstones` | Alias for the permanent tombstone view/recovery handler |
| `/atlas` | World Atlas and personal waypoints |

The Java bootstrap binds `platinum`, `population`, `grave` and `tombstones` to the shared `PlatinumCommand`, `atlas` to `AtlasCommand`, and `menu` to `PlatinumMenu`. The plugin descriptor name is `platinum-core`.

Important: many subcommands already route through `PlatinumCommand`, but they are **not yet independently registered root commands**. This distinction must be preserved in help and progress reports.

## Existing `/platinum` subcommand routes

The current dispatcher includes these routes (the exact argument syntax and permissions remain defined by their handlers):

- `debug`, `plugins`
- `balance`, `pay`, `money`, `economy`, `market`, `guildbank`, `shop`, `trade`
- `moderate`, `survival`, `event`
- `config`, `setup`, `health`, `platform`, `modules`, `diagnostics`, `rewards`
- `progress`, `xp`, `level`, `skills`, `abilities`, `ability`, `sleeves`
- `setting`, `confirm`, `cancel`, `menu`, `admin`
- `onboarding` — optional player-led quick start with status, step completion, skip and resume
- `profile export` — player exports their own same-UUID profile to the server-side export folder
- `profile import <player-uuid>` — staff-only import from the fixed same-UUID export file; target must be offline and unloaded

The `plugin.yml` usage string now includes the CORE-10 `onboarding` and `profile` routes; further command-root expansion remains a separate task.

## Planned short root-command families

These are approved targets for the command expansion, not claims that the commands already exist.

| Family | Planned short commands | Access intent |
|---|---|---|
| Player entry | `/menu`, `/profile`, `/stats`, `/spawn`, `/home`, `/sethome`, `/back` | Player; each feature only when implemented |
| Death/tombstones | `/respawn`, `/grave`, `/tombstones` | Player; information view is read-only, retrieval follows world-container rules |
| Progression | `/progress`, `/xp`, `/level`, `/skills`, `/abilities`, `/ability`, `/jobs`, `/quests`, `/missions`, `/equipment` | Player actions public where appropriate; grants/administration permission-gated |
| Economy/trading | `/balance`, `/pay`, `/shop`, `/sell`, `/market`, `/trade`, `/auction`, `/guildbank` | Player economy permissions and transaction validation |
| Survival/world | `/survival`, `/event`, `/atlas` | Player-safe actions; event control restricted to authorized staff |
| Community | `/friends`, `/party`, `/guild`, `/mail`, `/ignore`, `/report` | Player actions; moderation/review functions separately permission-gated |
| Staff | `/admin`, `/moderate`, `/reports` | Admin panel and granular moderator capabilities |
| Operations | `/diagnostics`, `/health`, `/modules`, `/config`, `/setup` | Admin/developer capability checks; read-only versus write actions clearly separated |
| Developer | `/debug`, `/plugins`, `/rewards`, `/setting`, `/confirm`, `/cancel` | Developer-only or specific capability checks |

Do not register a command that has no implemented feature behind it. Planned names must remain marked planned until the handler, permission checks, tab completion and tests exist.

## Command-system requirements

1. Register standalone root labels in `plugin.yml`; do not merely print them in help.
2. Keep the existing `/platinum <subcommand>` route as a compatibility path where safe.
3. Route both entry points to the same service/handler so menus, commands and NPCs cannot diverge.
4. Add `/platinum help` with paginated player, moderator, admin and developer sections. Show only commands the sender can use; do not leak hidden staff tools.
5. Keep command usage strings and help text generated from, or tested against, the authoritative register.
6. Add permission-aware tab completion. Never suggest privileged subcommands to unauthorized senders.
7. Check permissions again when a command executes; tab-completion visibility is not security.
8. Use clear errors for missing arguments, offline targets, unavailable modules and insufficient permissions.
9. Require confirmation for destructive, irreversible or high-impact actions; keep safe read-only commands confirmation-free.
10. Avoid taking over common commands already owned by Minecraft or other plugins. Before registering a short label, check for collisions on the target server and provide a documented fallback alias such as `/platinumcore <name>` or `/pc <name>` only if needed.
11. Console use must be explicit per command. Player-only actions should explain that they require an in-game player.
12. Add tests for command registration, dispatch equivalence, permissions, argument validation, tab completion and confirmation boundaries.

## Future NPC command/action binding

NPC interaction support is an approved future capability. It should use a controlled Platinum action registry rather than arbitrary command-string execution.

Each configurable NPC action should store:
- stable action ID;
- NPC identity/type and interaction trigger (for example right-click);
- registered Platinum command/action ID;
- permitted player context and required capability;
- optional safe arguments from a strict allowlist;
- enabled/disabled state and configuration schema version.

At click time:
- resolve the clicking player and NPC action;
- verify the action is enabled and the player meets the same permission/capability checks as the direct command;
- invoke the same underlying handler/service used by the command;
- reject console-only, destructive, privileged or unsupported actions unless explicitly designed and separately authorized for NPC use;
- never elevate the clicking player's permissions, impersonate an administrator, accept arbitrary command text, or allow NPC configuration to bypass confirmation;
- log administrative changes to NPC action configuration.

Examples of future NPC assignments:
- Guide NPC → open `/menu` or a specific player help page;
- Banker NPC → open balance/guild-bank information or a safe deposit flow;
- Job NPC → open job/profession selection;
- Quest NPC → open quest interaction;
- Tombstone marker/NPC → open the read-only tombstone details view, never an item redemption action.

NPC support is not part of the current tombstone implementation unless separately scheduled and approved.

## Suggested implementation order

1. Finish and verify the approved tombstone feature before starting a large command-code batch.
2. Audit every existing handler: exact syntax, permission/capability, console support, module dependency, tests and current status.
3. Complete this register from the source audit; resolve command-name collisions before registration.
4. Add shared dispatch/registration helpers and standalone aliases for already-implemented features.
5. Add permission-aware help and tab completion.
6. Add command registration/permission/dispatch tests.
7. Add the NPC action registry as a separate small V1 feature after the direct command system is stable.

## Verification status

- Source inspected: `plugin.yml`, `PlatinumCommand`, and the command-binding section of `Platinum.onEnable()`.
- Confirmed root labels: `platinum`, `menu`, `atlas`.
- Confirmed nested dispatch routes are broader than the current root usage string.
- Not yet audited: every handler's complete argument grammar, capability mapping, all other module command entry points, and target-server command collisions.
- No standalone aliases or NPC interactions have been implemented by this document.
- No build, tests, CI, server installation, deployment or live-server changes were performed.


## Command discovery and completion — 2026-11-15

The active /platinum command now supports /platinum help. The output separates player commands from staff and developer commands and only displays privileged groups when the sender has the corresponding capability.

The shared PlatinumCommand executor is also registered as the tab completer for its declared roots. Completion currently covers:
- /platinum first-level routes, filtered by capabilities for staff/developer-only groups;
- common subcommands for balance, trade, guild bank, companions, onboarding, profile, skills, moderation, config and population;
- online player names for player payment and authorised balance inspection;
- /grave and /tombstones actions, with recovery-queue IDs only for the tombstone review capability;
- /population actions, filtered by the existing population capabilities;
- /feedback review only for senders with platinum.feedback.review.

Completion is a convenience, not an authorization boundary. Every command handler retains its own service/capability checks. Unknown or incomplete routes return no suggestions rather than advertising unregistered root aliases. The eight currently declared roots are /platinum, /menu, /population, /grave, /tombstones, /atlas, /feedback and /vitals. This does not create the larger proposed standalone command catalogue; those aliases remain unimplemented until their handlers and collision policy are reviewed.


## Implemented short root aliases — 2026-11-15

The following additional roots are now declared in plugin.yml and bound to the existing PlatinumCommand handlers. They do not duplicate service logic; each prepends its root name and enters the same handler used by /platinum.

Player/gameplay and economy: /balance, /pay, /market, /guildbank, /trade, /companions, /progress, /xp, /level, /skills, /abilities, /ability, /survival, /event, /onboarding, /profile and /challenge.

Staff/operations/developer: /moderate, /admin, /diagnostics, /health, /modules, /platform, /config, /setup, /rewards, /money, /economy, /plugins, /debug, /performance, /recovery, /dungeon-recovery, /world and /tester.

Existing roots remain: /platinum, /menu, /population, /grave, /tombstones, /atlas, /feedback and /vitals. This makes 43 declared command roots in total. The short roots use Bukkit's normal command registration and do not overwrite another plugin's existing command; where a bare label is already claimed, use the namespaced form /platinum-core:<root>. All aliases route through the same existing capability and feature-gate checks. /platinum help is the central discovery page. No aliases were added for planned features without an implemented handler, and no unrestricted /help root was registered.
