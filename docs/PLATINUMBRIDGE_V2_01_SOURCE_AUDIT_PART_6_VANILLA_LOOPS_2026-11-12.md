# PlatinumBridge V2-01 — Source-to-Feature Audit (Part 6: Vanilla Minecraft Loop Reuse)

**Audit date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Source baseline:** `4f9cf8cce92c941bd4cd386739f0db567be5d367`  
**Status:** IN PROGRESS — focused source comparison against the Minecraft Loop Reuse Register  
**Method:** Read-only inspection of the current event director, encounter director, boss phase rules, quest service, spawn-village service and discovery service, compared with the V2 loop register. This is not an exhaustive grep of every source file. No build/tests or runtime actions were run.

## 1. Executive result

The repository already has useful reusable building blocks for repeatable world content:
- A bounded Event Director lifecycle with scheduling, validation, start, pause, resume, cancel, contribution and reward-claim concepts.
- A persistent generic Encounter Director that can represent bosses, mini-bosses, hordes, dungeons, arenas and waves.
- Generic boss phase thresholds and capped contribution XP calculations.
- Quest activity hooks for several vanilla actions, including block breaking, fishing, mob kills and villager interaction.
- First-discovery recording for exploration.
- A starter village editor and a limited village-guide dialogue interaction.

However, these are **framework foundations**, not proof that all the vanilla activity loops in the V2 register are playable. No dedicated Ender Dragon event adapter or complete repeatable Dragon event journey was confirmed in the focused source files inspected here.

## 2. Existing reusable source foundations

### Event Director

Source: `src/main/java/com/platinum/core/survival/EventDirectorService.java`

The domain service defines these event kinds:
- BLOOD_MOON
- ACID_RAIN
- ZOMBIE_HORDE
- SUPPLY_DROP
- BLIZZARD
- HEATWAVE
- TOXIC_FOG
- DROUGHT
- FLOOD
- METEOR_SHOWER

Lifecycle states include scheduled, warning, active, paused, resolution, completed and cancelled. The service has methods for scheduling, previewing, validating, starting, ticking, pausing, resuming, cancelling, recording contribution, reward eligibility and reward claiming, plus export/restore state methods.

**Important architectural boundary:** the service explicitly does not edit blocks, load chunks, spawn entities, award items or touch Bukkit state. Runtime adapters must perform those actions only after safety and acceptance gates. Therefore, a declared event kind is not proof that a full event implementation exists.

### Encounter Director

Source: `src/main/java/com/platinum/core/encounter/EncounterDirector.java`

Generic encounter types include BOSS, MINI_BOSS, HORDE, DUNGEON, ARENA and WAVE. It stores encounter identity, entity identity, timestamps, state and per-player contribution.

The encounter ledger persists state and interrupts active encounters on restart rather than silently replaying them. This is a safe default against duplicate encounters/rewards, but it is not a resumable instance system. V2 needs an explicit recovery policy for each encounter type: safely resume, cancel/refund, or require staff recovery.

### Boss phase and contribution rules

Source: `src/main/java/com/platinum/core/combat/BossPhaseRules.java`

- Four health-based phases are calculated at 75%, 50% and 25% health thresholds.
- Contribution XP is proportionally allocated from damage contribution and capped at 50 total XP by the pure rules method.

This is a reusable starting point, not a complete boss authoring system. It does not by itself define telegraphs, special attacks, mechanics, arena boundaries, loot tables, support roles, spectators, difficulty tiers or a public event schedule.

### Quest and activity hooks

Source: `src/main/java/com/platinum/core/quest/QuestService.java`

The service has quest acceptance/abandonment/prerequisite/progress and reward methods, achievements, titles, challenge periods and event participation. Event listeners include block breaking, fishing, entity death, movement, villager interaction, crafting, join/quit and bed-leave activity.

This provides a way to turn vanilla actions into objective progress. The actual quest catalogue and the full per-loop reward design still need to be inventoried.

### Exploration discovery

Source: `src/main/java/com/platinum/core/explorer/DiscoveryService.java`

First-discovery records are idempotently recorded and persisted through a discovery store. This can underpin biome, landmark, structure and dimension discovery, but a discovery record is not the same as a permanent Wayfinder unlock or a paid return-travel service.

### Starter village NPCs

Source: `src/main/java/com/platinum/core/spawn/SpawnVillageService.java`

The source includes starter blueprint generation, safe region editing, undo/redo, spawn setting and NPC interaction code. This is a starter-spawn feature, not yet a general NPC framework with reusable schedules, pathing, roles, service actions, dialogue packs and developer-created NPC definitions.

## 3. Vanilla loop source-status matrix

| Vanilla loop / activity | Current source evidence | V2 status |
|---|---|---|
| Ender Dragon first kill | Generic boss/encounter and quest reward foundations; no dedicated first-dragon milestone adapter confirmed in this focused pass | **Not confirmed / planned** |
| Repeatable Dragon hunts | Generic BOSS encounter type, phases and contribution rules | **Partial foundation; Dragon-specific content missing/unconfirmed** |
| Dragon egg stewardship | No dedicated unique-item ownership, museum, guild trophy or quest-catalyst journey confirmed | **Not confirmed / planned** |
| Dragon's Breath / End Crystals | Generic item/content identity and economy foundations; no Dragon material loop confirmed | **Not confirmed / planned** |
| End Gateways / outer islands | Discovery/Atlas foundations; no gateway progression adapter confirmed | **Partial generic discovery only** |
| End Cities / End Ships / Shulkers / Elytra | Generic exploration, quests, professions, mobs and movement foundations | **Partial generic foundations; authored expedition loops not confirmed** |
| Wither / Beacon | Generic boss/encounter/phase foundations and item/economy systems | **Partial generic foundations; Wither/Beacon chain not confirmed** |
| Ocean Monument / Elder Guardians | Generic mob profiles, encounters, quests and survival foundations | **Partial generic foundations; underwater raid chain not confirmed** |
| Woodland Mansion / Illagers | Generic mob and quest foundations | **Partial generic foundations; repeatable mansion expedition not confirmed** |
| Pillager Outposts / patrols / raids | Quest activity and mob foundations | **Partial generic foundations; settlement defence loop not confirmed** |
| Ancient Cities / Warden | Generic mob, quest and encounter foundations | **Partial generic foundations; stealth/noise expedition not confirmed** |
| Trial Chambers / Ominous Vaults | Generic dungeon/arena/wave encounter types and quest/reward primitives | **Partial generic foundations; trial/vault adapters not confirmed** |
| Bastions / Piglin bartering | Generic economy, quest and exploration foundations | **Partial generic foundations; faction/barter contracts not confirmed** |
| Nether Fortresses / Blaze hunts | Generic mobs, quests and encounters | **Partial generic foundations; fortress expedition not confirmed** |
| Strongholds / End portal | Generic discovery, quests and spawn/world support | **Partial generic foundations; portal milestone journey not confirmed** |
| Mineshafts / mining expeditions | Profession and block-break XP hooks; discovery foundation | **Partial generic foundations; authored expedition not confirmed** |
| Ruined portals / portal restoration | Discovery and world/teleport foundations | **Not confirmed / planned** |
| Villages / settlement protection | Starter village, villager interaction, community and property systems | **Partial; no full settlement simulation/raid defence** |
| Villager professions / trading | Villager interaction hooks, economy and profession foundations | **Partial; merchant reputation, contracts and regional demand not confirmed** |
| Wandering Trader | General shop/economy foundations | **Not confirmed / planned** |
| Piglin bartering | General economy and item foundations | **Not confirmed / planned** |
| Fishing / tournaments | Fishing activity hook, profession progression and event framework | **Partial; species collections/tournaments/treasure contracts not confirmed** |
| Archaeology / pottery / fossils | General item/content and quest foundations | **Not confirmed / planned** |
| Sniffer / ancient plants | Farming/profession foundations | **Not confirmed / planned** |
| Mob heads / music discs / trims / banners | Item identity and collection-related profile foundations | **Not confirmed as complete collection journeys** |
| Elytra / mount / boat / minecart travel | Movement, aerial traversal, companion and vehicle foundations; vehicle module disabled | **Partial/gated; route races and delivery loops not confirmed** |
| Beacon / conduit community projects | Economy, property and community foundations | **Not confirmed / planned** |

**Interpretation:** “Partial generic foundation” means the plugin has reusable systems that could support the loop. It does not mean the named Minecraft activity is already implemented.

## 4. Ender Dragon: proposed implementation contract

The Dragon should be treated as a flagship V2 world loop, but built after shared encounter, event, party, loot and recovery contracts are ready.

### First encounter
- Record a unique first-kill milestone per server/world policy.
- Grant the first-kill achievement/quest/title through the shared reward transaction service.
- Treat the first dragon egg as a unique stewardship item. Do not duplicate it by default.
- Provide configurable options for personal ownership, server museum display, guild trophy or quest custody.

### Repeat encounters
- Preserve vanilla respawn behaviour by default.
- Add repeat contracts and event encounters around the vanilla fight rather than replacing it.
- Separate vanilla world fights from public event instances.
- Public event can offer registration, schedule, party limits, eligibility, transport, spectators, contribution, support roles, rewards and leaderboard.
- If a separate arena/instance is used, define its own dragon/egg/gateway rules and do not mutate the main End.

### Dragon reward policy
- Separate first-kill rewards from repeat rewards.
- Define unique-item handling for the egg and other first-time trophies.
- Use configurable repeat drops for dragon breath, materials, cosmetics, currencies and collection credit.
- Require meaningful participation and contribution thresholds; prevent AFK, tag-only and repeated low-effort reward claims.
- Every reward must be idempotent and recoverable across disconnect, cancellation and restart.

### Event recovery
- Decide whether an interrupted Dragon event is resumed, cancelled/refunded or requires staff intervention.
- Never silently respawn a boss or re-award rewards after restart.
- Persist participant eligibility, contribution and claim state.
- Ensure the main world's dragon, egg, portal and gateways remain untouched by a separate public event unless explicitly configured.

## 5. Additional vanilla loop opportunities to keep in the register

The existing Minecraft Loop Reuse Register already captures the broad opportunity set. This source audit adds the following implementation considerations:

- **Structure lifecycle:** a structure may be naturally generated, player-built, regenerated or part of an event instance. The plugin must identify which state it is allowed to modify.
- **Unique reward stewardship:** first-time eggs, trophies, rare drops, maps and relics need one authoritative ownership/claim record.
- **Vanilla event detection:** raid completion, trial chamber completion, portal activation and boss death should be observed without cancelling or duplicating vanilla mechanics.
- **Repeatability policy:** each loop needs a cooldown, reset rule, world policy, contribution policy and repeat reward table.
- **Dimension travel:** discovery, unlock, access permission and currency-paid return are four separate states; do not collapse them into one teleport permission.
- **World resets:** resource worlds and event instances must not reset player builds, unique trophies or unrelated progression.
- **Version compatibility:** structure IDs, loot tables, entity behaviour and trial/vault mechanics vary by Minecraft version. Version-aware adapters/content definitions are required.

## 6. Next source-audit tasks

1. Search the full active source tree for direct vanilla event/entity/structure integrations, then add exact source/test references for each confirmed loop.
2. Trace Event Director runtime adapters and identify which declared event kinds actually have a live handler.
3. Trace generic encounter creation from boss events through contribution, completion, rewards and restart interruption.
4. Inventory all quest definitions/objectives and map each to vanilla activities.
5. Audit item collection and unique reward ownership before adding Dragon egg/trophy mechanics.
6. Map discovery records to biome/landmark/structure/dimension definitions and to the Wayfinder unlock pipeline.
7. Define the first Dragon vertical slice acceptance criteria, but do not implement it until shared foundations and the relevant batch are approved.

**Conclusion:** the universal plugin already has reusable event, encounter, quest, discovery and starter-NPC foundations. The Minecraft Loop Reuse Register is still predominantly future content. The next work is to connect real vanilla triggers and authored loop definitions to those shared services, while preserving vanilla behaviour and unique rewards.
