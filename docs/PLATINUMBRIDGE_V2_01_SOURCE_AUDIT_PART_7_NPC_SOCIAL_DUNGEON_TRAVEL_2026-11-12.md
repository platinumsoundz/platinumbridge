# PlatinumBridge V2-01 — Source-to-Feature Audit (Part 7: NPCs, Social, Dungeons and Travel)

**Audit date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Source baseline:** `11ce2116c416230c4191ea1a1e0a8e5337380fe1`  
**Status:** IN PROGRESS — focused source-to-player-journey review  
**Method:** Read-only inspection of QuestModule/QuestService/DialogueGraph, SpawnVillageService, CommunityService, DungeonRunCoordinator/DungeonChallengeService, TeleportCountdownService and FeatureOwnershipService. No build/tests/runtime actions were run.

## 1. NPCs and dialogue

### What exists

- `SpawnVillageService.spawnVillageNpcs()` can place five fixed service NPC roles inside a configured spawn-village region:
  - Village Guide (`quest_board`)
  - Market Trader (`market`)
  - Village Blacksmith (`blacksmith`)
  - Adventurers' Guild (`adventurers_guild`)
  - Stable Keeper (`stable`)
- These villagers are static service characters: AI disabled, invulnerable, persistent, silent and non-collidable. A namespaced persistent role key identifies them.
- Interacting with one routes through `PlatinumMenu.openVillageNpc()`:
  - Guide → quest board
  - Market → shop (if shop and economy modules are enabled)
  - Blacksmith → Forge (if Forge module is enabled)
  - Adventurers' Guild → community menu
  - Stable Keeper → companion roster
- `DialogueGraph` is a validated data-driven branching graph with limits of 128 nodes and 6 choices per node.
- `QuestService` contains a small Village Guide conversation with choices for quests, exploration and dungeons. It is displayed in chat using numbered replies.

### What is not yet a universal NPC system

No dedicated NPC module or reusable NPC service registry is registered. The current five roles are spawn-village-specific, and the dialogue is a fixed Guide graph in QuestService.

Not confirmed in current source:
- General NPC definitions/content packs.
- Schedules, daily routines, pathfinding, patrols or trading routes.
- Reusable shop/quest/service behaviours independent of the spawn-village code.
- Faction guards, settlement residents, population simulation or dynamic world reactions.
- Dialogue authoring/import tools, persistent choice consequences and broad NPC action types.
- A common interaction/action registry that lets any NPC, sign, command or menu call the same feature action.

### Interaction overlap to test

`SpawnVillageService.onVillageNpcInteract()` cancels interaction with a role-tagged villager and opens its menu. `QuestService.onVillagerInteract()` listens for villager interaction and starts the Village Guide dialogue. The QuestService handler does not declare `ignoreCancelled=true`, so role-tagged service NPC interaction may also reach the Guide dialogue handler depending on event ordering. This needs a disposable-server acceptance test and likely an explicit role/identity exclusion in the Guide listener. Do not change it during this read-only audit.

## 2. Social, friends, parties and guilds

### Confirmed source

`CommunityService` contains durable methods for:
- Friend requests, accepting/removing friends and friend lists.
- Party creation, invitations, acceptance, leaving, leader lookup and pending invites.
- Guild creation, invitations, membership, roles/officers, treasury/bank, progression and guild challenges.
- Mailbox and community reports.
- Moderation actions/history and consent-based teleport requests.

Party data is stored in the Community store. The configured maximum party size defaults to 5; service rules clamp the accepted setting to 2–10. Party invitations have bounded pending counts. The Dungeon Challenge uses the shared party roster and requires the party leader to start a run.

### Remaining social gaps

This is more than a basic social stub, but it is not a complete MMO social layer. Not confirmed as complete:
- Player blocking/ignore and privacy controls across friend requests, chat, teleport, mail and party invitations.
- Direct/private messaging and configurable chat channels.
- Party roles, kick/transfer leadership, ready checks, party finder, matchmaking and offline invitation expiry UX.
- Shared XP/loot policies and cross-world party travel.
- Persistent party activity/reconnect/recovery policy.
- Guild territory, wars, alliances, diplomacy, taxes/upkeep, shared build permissions and town/nation lifecycle.
- Cross-server friends, parties, guilds and messaging.

The future feature register should treat friends, parties, guilds, mail, private chat, blocking and factions as distinct feature records, even though some share the Community module.

## 3. Dungeons and cooperative challenge activities

### Confirmed connected workflow

`QuestModule` constructs and owns:
- `DungeonRunCoordinator`
- `DungeonChallengeService`

When quests are enabled, the module registers the quest service and dungeon challenge listener and starts the challenge tick task. This means the dungeon challenge is connected to the Quest module, not registered as a dedicated standalone dungeon module.

The current service supports two activity IDs:
- `crypt` — The Forgotten Crypt
- `arena` — Arena Trial

Both are three-wave encounters. The service:
- Uses the shared Community party roster.
- Requires the party leader to start.
- Includes nearby online members in the same world.
- Caps participants at five.
- Caps active dungeon runs at eight and spawned dungeon mobs at 48.
- Uses a 15-minute run timeout.
- Uses already-loaded terrain and refuses unsafe spawn areas.
- Does not generate a dungeon, edit blocks or force-load chunks.
- Uses the shared Encounter Director and quest reward path.
- Cleans up spawned entities on failure/disconnect/death/chunk-load recovery paths.

The activity is gated by `core.dungeons.enabled`, and Arena Trial also requires `core.dungeons.arena.enabled`. Both are false in current config. Quests must also be enabled.

### What remains missing for a full dungeon/instance system

- Dedicated module lifecycle and independent dungeon enablement (currently tied to QuestModule).
- True isolated worlds/instances or room/arena reservations.
- Procedural or authored room graphs, keys, entry requirements, difficulty tiers and modifiers.
- Matchmaking/queues, public groups and ready checks.
- Checkpoints, revival/respawn policy and full run reconnect handling.
- Persisted run state and deliberate resume/cancel/refund/staff-recovery policy after restart.
- Per-dungeon content packs, bosses, loot tables and progression.
- Spectator handling, party split/late join and cross-world transport.
- Complete Java/Bedrock interaction acceptance.

**Important:** current dungeons are bounded wave challenges in existing loaded terrain. They are a real connected foundation, but they are not cloned-world or isolated MMO instances.

## 4. Travel and world ownership

### Confirmed travel foundations

- `TeleportCountdownService` provides a shared five-second countdown for Platinum-owned teleport routes that use it.
- It cancels pending movement on movement, damage, inventory opening, competing teleport, disconnect and combat-tag restrictions.
- Community teleport-request rules prevent self-requests, offline requests, combat-tagged requests, duplicate requests and excessive pending requests.
- Atlas/discovery and property-home/public-property travel are separate source entry points.
- The current docs confirm spawn, property and accepted player-to-player teleports use the countdown; third-party plugin teleports are not silently intercepted.

### Missing / partial travel features

- No complete Platinum Wayfinder unlock-and-pay-return flow was confirmed.
- No single travel service covering homes, warps, TPA, RTP, biome/region destinations, party travel, event travel and dimension access was confirmed.
- No complete public/private warp catalogue, saved multiple homes, safe random teleport engine or travel queue was confirmed in this focused pass.
- No cross-world/dimension discovery progression and Nether/End destination cost policy was confirmed.
- Travel costs/refunds, region/claim policy, world-border checks, cooldowns, permission rules and audit should be centralised in one pipeline.

### World ownership policy

`FeatureOwnershipService` resolves a feature's owner by world profile and ownership rules. Absence of a rule does not enable Platinum behaviour. Current configuration has legacy fallback and no assignments/feature-ownership rules. This is safe for existing worlds but requires a guided setup flow before Platinum-owned world features can be enabled.

## 5. Updated source-status summary

| V2 capability | Current source status | Key next action |
|---|---|---|
| Spawn service NPCs | Partial, connected | Make roles/data-driven and expand action registry |
| General NPC framework | Missing as a dedicated module | Define NPC service, identity, behaviour and content-pack contracts |
| Branching dialogue engine | Partial foundation | Separate generic dialogue runtime from one fixed Guide graph |
| Friends | Source foundation confirmed | Add privacy/blocking and full player UX audit |
| Parties | Source foundation confirmed | Add roles, ready checks, matchmaking, group policies and recovery |
| Guilds | Source foundation confirmed | Add territory, alliance, wars and settlement progression |
| Dungeon wave challenges | Implemented in source, gated/unverified | Keep disabled until acceptance; separate dungeon module from quests |
| Isolated dungeon instances | Not confirmed | Design instance/world lifecycle after safe wave challenge |
| Shared teleport countdown | Implemented in source, route-limited | Centralise all Platinum-owned teleport entry points |
| Wayfinder paid return travel | Not confirmed | Build on Discovery + central economy + teleport safety |
| World feature ownership | Source foundation confirmed, unconfigured | First-run world assignment wizard and preview/rollback |

## 6. Required follow-up

1. Add an NPC action registry and separate generic NPC runtime from SpawnVillageService.
2. Prevent Guide dialogue from triggering on service NPCs; verify cancelled event handling in staging.
3. Complete friend/party/guild permissions, blocking/privacy and reconnect behaviour.
4. Split the dungeon module from QuestModule while preserving the current safe wave challenge.
5. Define a durable instance lifecycle before adding cloned worlds or procedural generation.
6. Centralise all teleport routes and define a distinct Wayfinder discovery/unlock/purchase/return state machine.
7. Add feature readiness to all NPC/menu/command routes so gated services cannot appear usable.
8. Add acceptance tests for NPC interaction, party membership, dungeon failure/restart, teleport interruption and world ownership.

**Conclusion:** the current source already provides five service NPCs, a small branching Guide, durable friends/party/guild foundations, a gated three-wave cooperative dungeon challenge and safe teleport primitives. The missing pieces are the reusable NPC platform, full social controls, dedicated instance engine, Wayfinder travel and guided world ownership.
