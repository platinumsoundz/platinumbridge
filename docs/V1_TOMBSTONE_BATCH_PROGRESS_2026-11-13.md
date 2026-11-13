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
- Added `TombstoneTransaction` with explicit create/retrieve phases and illegal-transition rejection.
- Added `TombstoneTransactionJournal` with bounded, schema-versioned, backup-protected persistence, forced temporary-file writes, mandatory atomic replacement, duplicate-operation prevention and an unresolved-transaction view.
- Added persist-before-publish `TombstoneDirectory.markRetrieved`; it refuses unknown/already-claimed records.
- Made the ten-minute access check safe against timestamp overflow.
- Added a no-write placement planner that only considers already-loaded chunks, world-border-safe coordinates, solid support blocks, clear chest/sign footprints and caller-supplied claim/region permission checks. It refuses adjacent chest merging and never places blocks.
- Added persistent PDC identity markers for tombstone blocks and a protection listener covering player breaking, fire, block/entity explosions, piston movement and hopper inventory transfers. Malformed marker data fails closed. The listener is a source component and is not yet registered by the plugin lifecycle.
- Interrupted retrievals can be marked `DELIVERY_REVIEW_REQUIRED`; the journal intentionally provides no automatic replay or automatic completion for that ambiguous state.
- Added source tests for owner/public access timing, defensive payload copying, repository round-trip and duplicate identity rejection. Tests are authored only and have not been executed.

## Deliberately not claimed complete

This is the durable data foundation, not the complete player-facing tombstone feature. The following remain open:

1. Death-event capture and exact eligible inventory/drop handling, including armour and offhand.
2. Emergency Respawn menu confirmation and genuine-death flow.
3. Add a durable, idempotent delivery receipt/mailbox protocol and integrate it with the journal before any inventory transfer is enabled. The directory can now persist the claimed marker, but that method must only be called after delivery is independently confirmed. The journal state model and durable storage now exist, but they are not yet wired to item transfer and do not by themselves guarantee crash-safe delivery.
4. Integrate the placement planner into the eventual creation coordinator, then place chest/sign blocks only after the durable tombstone record is committed. The planner and persistent markers exist, but actual placement and fallback recovery access remain open.
5. Register and integrate the block protection listener with the feature lifecycle; verify hopper/holder behaviour and add protection for any additional supported block mechanics.
6. Read-only information UI and actual physical tombstone retrieval.
7. Startup reconciliation and lifecycle wiring.
8. Focused acceptance tests and owner-run runtime verification, which remain prohibited for this phase.

No block placement, inventory mutation, death handling, command/menu wiring, config changes or server operations were performed in this pass. The next source step is to define an idempotent, player-owned recovery mailbox/receipt model for item delivery and then integrate the journal with controlled inventory transfer. Death-event and UI integration must wait until that safety boundary is complete.

## Source files

- `src/main/java/com/platinum/core/tombstone/TombstoneRecord.java`
- `src/main/java/com/platinum/core/tombstone/TombstoneRepository.java`
- `src/main/java/com/platinum/core/tombstone/TombstoneDirectory.java`
- `src/main/java/com/platinum/core/tombstone/TombstoneTransaction.java`
- `src/main/java/com/platinum/core/tombstone/TombstoneTransactionJournal.java`
- `src/main/java/com/platinum/core/tombstone/TombstonePlacementPlan.java`
- `src/main/java/com/platinum/core/tombstone/TombstonePlacementPlanner.java`
- `src/main/java/com/platinum/core/tombstone/TombstoneBlockMarker.java`
- `src/main/java/com/platinum/core/tombstone/TombstoneBlockProtectionListener.java`
- `src/test/java/com/platinum/core/tombstone/TombstoneRecordTest.java`
- `src/test/java/com/platinum/core/tombstone/TombstoneRepositoryTest.java`
- `src/test/java/com/platinum/core/tombstone/TombstoneTransactionTest.java`
- `src/test/java/com/platinum/core/tombstone/TombstoneTransactionJournalTest.java`
- `src/test/java/com/platinum/core/tombstone/TombstoneDirectoryTest.java`
- `src/test/java/com/platinum/core/tombstone/TombstonePlacementPlanTest.java`

