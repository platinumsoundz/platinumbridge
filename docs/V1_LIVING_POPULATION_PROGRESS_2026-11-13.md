# V1 Living Population and Companions — Progress

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core` (working branch; no merge or deployment)  
**Specification:** [V1 Living Population and Companion System](V1_LIVING_POPULATION_AND_COMPANIONS_SPEC_2026-11-13.md)

## Work started

- Owner-approved feature scope and acceptance requirements recorded.
- Ten delivery batches defined: LP-01–LP-07 and CP-01–CP-03.
- Existing companion source audited before changing behaviour.

## Existing source findings

- `AdventureModule` already provides partial tameable-companion support: ownership markers, saved roster registration, name tags, sit/follow toggle, stable/retrieve methods and progression hooks.
- `core.adventure.pets` is disabled by default; `maximum-per-player` currently defaults to 3. Stable and progression are independently disabled.
- Companion death currently marks the roster record `DECEASED`; no recoverable automatic respawn cycle has been implemented.
- `MobProfileModule` has vanilla monster profiles/nameplates and pack identity, but it is not the requested faction-based Living Population system.
- No dedicated NPC identity, faction, gathering, persistent inventory or Living Population framework was found in the inspected source.

## LP-01 technical feasibility findings

Reviewed the configured Paper API generation (`26.1.2.build.74-stable`) and its public API documentation.

- Paper exposes `LivingEntity`/NPC-related interfaces and normal entity spawning, but the public API does not expose a general-purpose factory for creating a true server-side `Player` NPC with player skin and full player rendering.
- Paper's `Mob#setTarget(LivingEntity)` can direct a mob at a living entity, and `EntityTargetEvent#setTarget` can replace its target. This provides a possible route for mobs to attack a server-side NPC entity, but natural target selection and combat behaviour still require a runtime prototype.
- A packet-only player illusion would not be a sufficient server-side combat entity.
- Therefore LP-01 must compare: (a) native living entity plus controlled player-like presentation, and (b) an optional, explicitly versioned disguise/NPC adapter. No NMS or third-party dependency has been selected.
- Exact player-skin rendering, vanilla mob targeting, tab-list exclusion, damage attribution, drops and persistence must be proven together before selecting the production representation.

## LP-01 candidate discovered: Paper Mannequin

The Paper 26.1.2 API exposes `org.bukkit.entity.Mannequin` as a damageable `LivingEntity`, with a configurable `ResolvableProfile` skin, equipment, visible name/description, and an immovable toggle. It is not a `Player` or `Mob`, so it should not occupy a player slot or appear as a real online player. This is a promising native visual/entity candidate for the requested player-like NPC.

Paper's `Mob#setTarget(LivingEntity)` accepts a living entity, so hostile mobs can potentially be directed at a mannequin. However, the API signatures alone do not prove that vanilla pathfinding/melee attacks work correctly against a mannequin, nor that it can be moved with reliable collision-aware AI. Those are the decisive LP-01 runtime tests.

**Provisional direction:** prototype a Paper Mannequin as the visible/player-skin entity, with Platinum-owned movement/behaviour logic and controlled mob targeting. Do not select it for production until a disposable Paper test proves damage, attack animations/knockback, pathfinding, nameplate, equipment, death/loot, chunk persistence and no player-list/slot impact. If any critical requirement fails, evaluate an explicitly versioned adapter rather than silently falling back to a packet-only illusion.

## Delivery plan (10 batches)

| Batch | Scope | Status |
|---|---|---|
| LP-01 | Entity representation, appearance, nametag and mob-targeting feasibility | API review started; runtime proof open |
| LP-02 | Stable NPC identities, roles, factions and persistence | Identity model and map codec implemented; persistence integration open |
| LP-03 | Friendly/neutral solo roaming and hostile group patrols | Not started |
| LP-04 | Combat, defeat and respawn | Not started |
| LP-05 | Resource gathering, inventories and hostile loot | Not started |
| CP-01 | Companion ownership, recovery and respawning | Existing foundation audited; implementation open |
| CP-02 | Acquisition catalogue, recruitment/rescue and menus | Not started |
| CP-03 | Follow/stay/defend/attack/stable management | Partial legacy controls; reconcile and extend |
| LP-06 | Safe NPC interactions and registered actions | Not started |
| LP-07 | Configuration, permissions, performance and acceptance | Not started |

## Verification and safety

- Added `PopulationNpcIdentity`, a UUID-based immutable identity model with role, stable faction ID, display name and home world/block anchor.
- Added a version-1 map codec with strict validation for required fields, UUIDs, role values, namespaced world keys, faction IDs and integer coordinates.
- Added focused JUnit tests for round-trip storage, all three roles, normalization, malformed data and unsupported schema versions. Test source is committed but has not been executed.
- This is LP-02 groundwork only: there is not yet a live YAML repository, NPC spawn integration, entity adapter, faction AI, movement, combat, gathering or menu workflow.
- LP-01 remains API-reviewed but runtime-unproven. Paper Mannequin is still only a candidate; no production entity representation has been selected.
- No build, unit test, CI run or Paper runtime test has been performed for this phase.
- No MineKeep configuration, live server, deployment, paid dependency or external plugin has been changed or installed.
- Existing companion defaults remain unchanged.
- No fake-player implementation is being claimed as complete.

## Next work

1. Finish the LP-01 disposable-server prototype for mannequin rendering, mob targeting, damage, movement, death and persistence before choosing the production representation.
2. Continue LP-02 with a bounded durable repository and restart/recovery tests, keeping entity UUIDs as replaceable references rather than NPC identity.
3. Start CP-01 after the profile persistence and stable/retrieve transaction paths have been fully reviewed; make defeat recoverable without duplicating the companion or its inventory.
4. Keep each implementation batch independently testable and record exact build/test evidence.
