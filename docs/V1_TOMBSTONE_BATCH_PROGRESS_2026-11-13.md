# V1 Permanent Tombstones — Source Progress

**Date:** 2026-11-13  
**Branch:** `master`  
**Status:** Foundation source added; feature batch remains in progress  
**Verification:** Not run by owner instruction

## Implemented in this source pass

- Added `TombstoneRecord`, an immutable record keyed by tombstone UUID and owner UUID.
- Records retain display name, world UUID/key, coordinates, creation timestamp, readable death cause, serialized item payload and retrieval marker.
- Added a ten-minute owner-only access rule; after the protection window, any player may access an unclaimed record.
- Item payload bytes are defensively copied and bounded to 2 MiB per record. Item stack count is bounded to 256 when records are created from Bukkit items.
- Added `TombstoneRepository`, a bounded YAML index with schema versioning, duplicate identity rejection, primary/backup loading, corruption and malformed item-payload fail-closed behaviour, symbolic-link/path checks, a forced temporary-file write and mandatory atomic replacement (unsupported atomic moves fail closed).
- Added `TombstoneDirectory`, which requires explicit loading, exposes immutable snapshots and persists a new tombstone before publishing it in memory.
- Added source tests for owner/public access timing, defensive payload copying, repository round-trip and duplicate identity rejection. Tests are authored only and have not been executed.

## Deliberately not claimed complete

This is the durable data foundation, not the complete player-facing tombstone feature. The following remain open:

1. Death-event capture and exact eligible inventory/drop handling, including armour and offhand.
2. Emergency Respawn menu confirmation and genuine-death flow.
3. A journalled create/retrieve transaction that safely reconciles crashes and prevents item duplication or loss.
4. Physical chest/sign placement in already-loaded safe terrain, with fallback recovery access when placement is unsafe.
5. Protection against breaking, explosions, pistons, fire and hopper extraction.
6. Read-only information UI and actual physical tombstone retrieval.
7. Startup reconciliation and lifecycle wiring.
8. Focused acceptance tests and owner-run runtime verification, which remain prohibited for this phase.

No block placement, inventory mutation, death handling, command/menu wiring, config changes or server operations were performed in this pass. The next source step is the journalled tombstone transaction/recovery layer; event and UI integration must wait until its safety boundary is implemented.

## Source files

- `src/main/java/com/platinum/core/tombstone/TombstoneRecord.java`
- `src/main/java/com/platinum/core/tombstone/TombstoneRepository.java`
- `src/main/java/com/platinum/core/tombstone/TombstoneDirectory.java`
- `src/test/java/com/platinum/core/tombstone/TombstoneRecordTest.java`
- `src/test/java/com/platinum/core/tombstone/TombstoneRepositoryTest.java`

