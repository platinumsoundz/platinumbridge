# V1 Living Population and Companions — Initial Progress

**Date:** 2026-11-13  
**Branch:** `master`  
**Specification:** [V1 Living Population and Companion System](V1_LIVING_POPULATION_AND_COMPANIONS_SPEC_2026-11-13.md)

## Work started

- Recorded the owner-approved Living Population and Companion scope.
- Defined hostile group roaming, neutral/friendly solo roaming, world-only nametags, mob targeting, resource gathering, loot, respawn and persistence requirements.
- Defined companion acquisition, initial creature families, ownership, menu actions, stable/recovery and safety requirements.
- Split delivery into small implementation batches, beginning with LP-01 entity feasibility.

## Existing source findings

- `AdventureModule` already provides a partial tameable-companion foundation: ownership markers, roster registration, name tags, sit/follow toggling, stable/retrieve methods and companion progression hooks.
- Existing `core.adventure.pets` config is disabled by default and currently has `maximum-per-player: 3`; stable and progression are separately disabled.
- The existing companion death handler marks a companion `DECEASED` and retains a roster-history record. It does **not** implement the newly approved recoverable respawn cycle.
- Existing `MobProfileModule` handles vanilla monster profiles/nameplates and pack identity, but that is not the requested hostile/friendly/neutral NPC population system.
- No dedicated Living Population entity/AI/gathering/faction framework was found in the inspected source files.

## Current status

- Specification: committed.
- Existing companion implementation: partial foundation, not yet aligned with the new respawn/acquisition/menu requirements.
- Living Population implementation: not started.
- LP-01 feasibility spike: next coding batch.
- No builds, tests, CI, Paper runtime, MineKeep or live-server changes were performed.
- No configuration defaults or live settings were changed.

## Immediate next steps

1. Prototype a supported Paper server-side NPC representation that can be attacked by ordinary mobs, has a visible player-like nametag/appearance, and does not enter the player list or consume a player slot.
2. Test mob target acquisition, damage/death, entity persistence and chunk unload/reload in isolated tests/staging.
3. Select the implementation only after evidence; avoid unverified NMS/packet-only fake-player shortcuts.
4. In parallel, map existing AdventureModule companion paths against the new owner-approved respawn and acquisition requirements before changing them.
