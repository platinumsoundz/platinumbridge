# V1 Living Population and Companion System

**Date:** 2026-11-13  
**Status:** Owner-approved feature direction; initial implementation specification  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `master`

## Owner-approved direction

Begin V1 work on two connected but separately owned systems:

1. **Living Population:** persistent world inhabitants (friendly, neutral and hostile NPCs).
2. **Player Companions:** creatures/characters explicitly recruited, unlocked or purchased by a player and managed through Platinum menus.

These are new V1 feature batches. They do not authorise a MineKeep/live-server deployment, config changes on a live server, paid dependencies, or changes outside this feature scope.

## 1. Living Population

### NPC roles and visual identity

Every population NPC has a stable UUID, display name, player-like skin/appearance where supported, visible nametag, role, faction, home/territory, inventory, health, equipment, behaviour state and persistence record.

NPCs are world entities only:
- They must never appear in the server player list/tab list.
- They must never establish a network client connection or consume a real player slot.
- They must not be counted as real online users in analytics, economy or player limits.
- A player-style nametag is shown above the world entity.

### Movement and group rules

- **Hostile NPCs roam in groups.** A group has a leader, members, shared faction/hostility and bounded group size. They patrol, defend one another and can attack players and eligible friendly/neutral NPCs.
- **Neutral NPCs roam individually.** They gather and explore, generally avoid combat, and react defensively when threatened.
- **Friendly NPCs roam individually.** They gather, explore and can assist nearby players or defend themselves.
- Group/role identity should be recognisable from appearance, equipment and behaviour. Optional nameplate/faction styling may supplement, not replace, the visual distinction.

### Combat and mob interaction

The implementation must use server-side entities that participate in Bukkit/Paper combat and target APIs. A client-only fake-player packet illusion is not sufficient: ordinary mobs must be able to recognise and attack population NPCs, and NPCs must be able to take damage and fight back.

Do not assume a Bukkit `Player` can be safely fabricated through the public API. First prototype and verify a supported server-side entity representation, player-like skin/nameplate rendering, mob targeting, damage attribution, drops and persistence on the target Paper API. Do not add NMS or version-pinned packet tricks without a documented compatibility decision and owner review.

NPC combat must not:
- count as a real player kill, online user or player-slot occupant;
- award player-only progression, quests, economy or anti-cheat penalties by default;
- bypass spawn protection, claims, safe zones, world ownership or region protections;
- create an infinite combat/loot/reward loop.

### Gathering, inventories and loot

NPC gathering must be bounded and real:
- NPCs collect only resources they have actually obtained through permitted world interactions or explicitly modelled gathering actions.
- Inventory capacity, tool requirements, gathering rates, storage and activity budgets are configurable.
- Hostile NPC death may drop eligible carried inventory and equipped loot according to explicit drop rules.
- Friendly/neutral NPC death and respawn must not duplicate carried items. The default policy is to preserve non-dropped inventory in the NPC's persistent record; any drop/loss policy must be explicit.
- No arbitrary loot generation to simulate a carried inventory.

### Defeat and respawn

Owner-approved direction: NPCs respawn rather than being permanently removed.
- Friendly: return at their assigned home/settlement after a configurable delay.
- Neutral: return at their home/territory after a configurable delay.
- Hostile: return at their faction camp/spawn area after a configurable delay.
- Respawn uses safe, loaded, valid locations; never force-load chunks or spawn inside blocks, lava, protected claims or unsafe regions.
- Persist identity, faction, personality and progression. Inventory restoration/drop policy must be transaction-safe and duplication-resistant.
- Stagger respawns and avoid spawning directly in a player's immediate view or inside active combat.

### Persistence and performance

- Stable IDs and versioned records; survive plugin/server restarts.
- Reconcile missing/dead/unloaded entities without duplicating them.
- Do not force-load chunks. Unload/hibernate population state outside configured active areas.
- Per-world enablement, population caps, group caps, active simulation radius, tick/activity budgets and per-role controls.
- Fail closed on corrupt/unknown records; preserve recoverable data and report diagnostics.
- NPCs must not run unrestricted commands or receive elevated permissions.

## 2. Player Companions

### Acquisition

No literal capture mechanic is required. Supported acquisition routes:
- recruitment/trust for eligible friendly NPCs;
- rescue encounters;
- in-game marketplace purchases;
- achievements/quests;
- exploration discoveries and special events.

The marketplace is an acquisition catalogue, not a promise that every creature can be bought. Each entry has availability, unlock conditions, currency price (if any), rarity and capability metadata. No real-money purchase or paid service is included.

### Initial creature families

Start with a small, testable set:
- wolf: protection/combat support;
- cat: non-combat/pet behaviour;
- horse: mount/travel;
- parrot: exploration/cosmetic behaviour.

Only add creatures after their movement, ownership, interaction, persistence and safety behaviour are verified. Avoid making every vanilla mob automatically ownable.

### Ownership and menu controls

- Stable owner UUID, companion UUID, type, name, level/experience if enabled, health/state, equipment/cosmetics and persistent storage reference.
- Menu actions: browse/acquire, summon, follow, stay, defend, attack eligible targets, return/stable, rename and inspect details.
- One active companion per player initially; configurable cap may be raised after performance tests.
- Companion actions are player-owned and permission-checked. NPC action bindings must never grant companion ownership or bypass purchase/recruitment checks.
- Companions cannot attack protected players, bypass safe zones/claims, exploit mob drops or generate rewards through repeated combat.
- Companion death/defeat is recoverable: return to a safe stable/recovery state after a configurable delay. Do not permanently destroy paid/unlocked companions or duplicate inventory.
- Summoning requires a safe location and must not force-load chunks.

### Configuration and integration

Existing `core.adventure.pets` settings are present but default disabled, with a configured maximum of three. Treat these as an existing configuration surface to reconcile; do not silently change defaults. Keep module-load state separate from gameplay feature switches.

Add a distinct, independently gated population configuration section only after its schema and module lifecycle are reviewed. No live config migration is authorised by this specification.

Integrate with:
- Platinum menu for companion collection and management;
- existing currency/marketplace services for in-game acquisition only;
- existing permissions, claims, safe zones and world-profile ownership;
- the existing persistence/diagnostics patterns;
- the controlled NPC action registry described in `V1_COMMAND_REGISTER_AND_NPC_ACTIONS_2026-11-13.md`, when that registry is implemented.

## 3. NPC action/interaction safety

NPCs may later expose registered Platinum actions (guide, banker, quest giver, job adviser, companion recruiter). Use stable action IDs and the same underlying permission-checked service as direct commands. No arbitrary command strings, console impersonation, permission elevation, or confirmation bypass. Tombstone information NPCs remain read-only; they never redeem items.

## 4. Delivery batches

| Batch | Scope | Exit criteria |
|---|---|---|
| LP-01 | API feasibility spike: server-side entity representation, player-like appearance/nametag, mob targeting and damage | Paper API compatibility decision backed by tests; no NMS assumption |
| LP-02 | NPC identity, role/faction models and versioned persistence | Stable IDs, restart/reconciliation tests |
| LP-03 | Friendly/neutral solo roaming and hostile group movement | Bounded AI, safe-world/claim checks, population limits |
| LP-04 | Combat, death, respawn and mob targeting | Ordinary mobs target NPCs; no player-slot/tab-list entry; no dupes |
| LP-05 | Real gathering, inventory and hostile loot | Collected-only resources, bounded gathering, transactional death handling |
| CP-01 | Companion ownership and initial wolf/cat/horse/parrot adapters | Owner-bound persistence, safe summon/return, restart tests |
| CP-02 | Companion menu and acquisition catalogue | Purchase/recruitment validation, no duplicate ownership or currency |
| CP-03 | Follow/stay/defend/attack/stable and recoverable defeat | Permission/claim/safe-zone checks and combat exploit tests |
| LP-06 | NPC interaction/action registry integration | Same permission-checked handlers; no arbitrary command execution |
| LP-07 | Performance, world configuration, admin controls and acceptance pass | Load tests, bounded ticking, config migration review and documentation |

Build the smallest independent batches first. LP-01 is the first implementation task because the player-like NPC requirement plus normal mob targeting is the key technical risk. Do not build a fake-player illusion and later discover that mobs cannot target it.

## 5. Acceptance and safety gates

Before any MineKeep/live deployment:
- Owner-run clean build and full tests pass.
- Disposable Paper staging tests prove entity appearance, nameplate, mob targeting, combat, persistence and restart recovery.
- Confirm zero real player slots consumed and zero tab-list/player-count pollution.
- Confirm hostile groups vs solo neutral/friendly movement.
- Confirm NPC/companion inventory and loot cannot duplicate or vanish across death, crash and restart scenarios.
- Confirm no reward, currency, quest, profession or player progression exploits.
- Confirm claims, safe zones, spawn protection, world ownership and chunk-loading boundaries.
- Confirm population caps and performance under configured worst-case load.
- Review config defaults/migration and permissions.
- No live server installation or deployment without separate explicit approval.

## Current implementation status

- Owner-approved feature direction recorded.
- Existing config contains an Adventure pets feature surface, currently disabled; this is not proof that a working companion gameplay system exists.
- No NPC entity framework, NPC AI, gathering, faction population, companion ownership/menu/acquisition or live NPC integration has been verified in source yet.
- First code batch: LP-01 technical feasibility spike.
- No build, tests, CI, Paper runtime, Java/Bedrock, MineKeep or live-server verification has been performed as part of this specification.
