# PlatinumBridge V2-16 P3-02 — Durable Instance Lease Registry — 2026-11-14

## Added source

- `DungeonInstanceLeaseStore`: bounded YAML registry with primary/backup files, temporary-file verification, forced writes and atomic replacement.
- `DungeonInstanceLeaseRegistry`: server-thread-owned state machine for reservation, ALLOCATED → LOADED → IN_USE transitions, release gating and persistence rollback.
- On registry load, every lease not already in RELEASING state becomes ORPHANED. A restart never assumes that the Bukkit world is loaded, empty or still owned.
- ORPHANED leases consume capacity and cannot be entered or automatically deleted. The registry can clear an orphan only when the Paper adapter proves the Bukkit world and managed folder are both absent and there are zero players/entities. Existing folders remain blocked for a separate owner-reviewed recovery path.
- Duplicate lease IDs/world names, unapproved templates, unsafe IDs, invalid capacity and excessive lifetime are rejected.

## Tests authored

- Registry round-trip and transition persistence.
- Restart conversion to ORPHANED and capacity retention.
- Release requires zero players, zero tracked entities and an unloaded world.
- Orphan reconciliation requires the world and its managed folder to be absent, with zero players/entities.
- Invalid transitions and expired leases fail closed.
- Store validation, duplicate world rejection and symlink refusal.

Tests have not been run.

## Still required before real dedicated dungeons

This is durable registry/state-machine source, not the Paper world executor. Still required:

1. A staged, immutable template catalog and template-integrity validation.
2. Paper adapter to safely copy a staged template into the managed world container and load it.
3. Run-to-world binding and participant teleport/return handling.
4. Entity/claim/event isolation and ownership checks.
5. Safe unload, cleanup and restart reconciliation for ORPHANED/RELEASING leases.
6. Disposable Paper-server integration and multiplayer tests.

Until those exist, live dungeon challenges remain in the existing shared-world mode. No claim of isolated instances is made.
