# V1 Feature Batch — Emergency Respawn and Permanent Tombstones

**Date:** 2026-11-13  
**Status:** Approved scope; implementation and verification outstanding  
**Product stage:** Platinum Core V1 incremental expansion

## Owner-approved behaviour

- Add an **Emergency Respawn** action to the Player menu.
- Selecting it opens a confirmation screen. The confirmation explains that the player's carried items will be placed in a tombstone at or near their death location.
- Confirming causes a genuine player death and follows the normal respawn destination rules. Cancelling causes no death and no inventory change.
- Keep the existing **Return to Spawn** action as the non-death teleport option.
- On ordinary player deaths, secure the items that would otherwise drop, including armour and offhand items, in a chest-style tombstone.
- A sign beside the tombstone records the player's name, readable death cause, and date/time.
- The deceased player alone may retrieve the contents during the first 10 minutes.
- At 10 minutes, the tombstone becomes available to every player. No staff bypass is implied during the protection window.
- Tombstones do not expire. Unclaimed contents remain available indefinitely, including across server restarts.

## Safety and recovery requirements

1. Use UUIDs as owner identity; names are display-only.
2. Never leave the same item both in a tombstone and in a player's inventory or vanilla death drops.
3. A failed save must leave vanilla drops intact rather than deleting the only copy.
4. Retrieval must be transaction-safe: a crash or save failure must not duplicate or destroy items.
5. Protect tombstone containers and signs from ordinary breaking, explosions, pistons, fire and hopper extraction.
6. Do not force-load chunks. Prefer a safe location in the loaded area near the death point.
7. Avoid replacing existing blocks or placing graves inside known protected/claimed areas.
8. If a safe physical marker cannot be placed, retain the items in durable recovery storage and expose a player-facing recovery route. Never silently discard the items.
9. Persist the grave identity, owner UUID, world UUID/key, coordinates, timestamp, death cause, item contents and schema version.
10. On restart, reconcile interrupted creation/retrieval transactions before allowing access.
11. Bound file sizes, item counts, disk work and scheduled tasks. Keep file/database I/O off the server tick thread where the event lifecycle permits.
12. Do not change the server's global keep-inventory rule or the existing respawn-mode setting as a side effect.

## Acceptance checks

- Emergency Respawn confirmation and cancellation.
- Emergency Respawn uses the same tombstone path as a normal death.
- Normal death stores all eligible drops once, with armour and offhand represented.
- Owner access succeeds before 10 minutes; another player is denied.
- Another player can retrieve after 10 minutes.
- Tombstone contents remain after 10 minutes, days, and a server restart.
- Partial retrieval and full retrieval through the actual tombstone interaction both work without item loss or duplication.
- Opening the information interface is read-only and never transfers items.
- Death in lava, water, void, unsafe terrain, unloaded chunks or protected regions uses a safe nearby marker or the read-only tombstone information interface, with a separately protected retrieval path.
- Chest/sign protection covers player actions and automation.
- Simulated interrupted creation and retrieval recover safely.
- Existing bed/anchor/world respawn behaviour and Return to Spawn remain unchanged.

## Scope exclusions

- No V2-only systems or broad architecture rewrite.
- No forced deployment, MineKeep installation, live configuration changes or production testing.
- No automatic grave expiry, deletion timer, or paid storage dependency.

## Delivery evidence

Implementation must be labelled **Implemented (unverified)** until source review and tests pass. A clean build and automated tests are required before a private test candidate is offered. Runtime and gameplay verification remain separate acceptance gates.
