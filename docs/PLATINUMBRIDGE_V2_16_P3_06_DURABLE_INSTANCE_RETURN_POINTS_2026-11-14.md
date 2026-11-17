# PlatinumBridge V2-16 P3-06 — Durable Dungeon Participant Return Points — 2026-11-14

## Added

- Added `DungeonInstanceReturnStore`, a bounded YAML store under the plugin data folder's `dungeons/return-points.yml`.
- Each record binds a player UUID to its dungeon run ID, instance lease ID, original world UUID/name and exact X/Y/Z/yaw/pitch.
- The record is persisted atomically before the player is teleported into the managed instance. If persistence fails, instance entry is refused.
- Records are retained while participants are offline or dead, and are cleared only after a successful return/respawn outside a managed dungeon world.
- On restart, run state remains INTERRUPTED and lease state remains ORPHANED. A reconnecting participant is returned to the original world when that exact world UUID is loaded; otherwise recovery searches non-managed worlds for a safe spawn in an already-loaded chunk. It does not force-load chunks and rejects unsafe/obstructed spawn positions. If no safe fallback is available, the record is retained and a warning is logged.
- The store is bounded to 40 records (eight active parties of up to five participants) and 256 KiB, validates UUIDs, run/lease IDs, world names, finite bounded coordinates and rotations, rejects symbolic-link paths, uses atomic replacement, and repairs the primary file from a verified backup.
- Added focused tests for round-trip/reopen, idempotent removal, invalid values, bounded capacity and backup recovery.

## Related P3-05 hardening

- Managed worlds now reject CUSTOM creature spawns unless the spawn is being made inside the dungeon encounter service's own scoped spawn call. Ambient and third-party CUSTOM spawn calls are otherwise cancelled.
- This is still not a complete security sandbox: synchronous third-party event listeners invoked during a trusted spawn, plugin commands, administrative tools, claims and other plugin-owned world mutations require disposable-server integration review.

## Safety and remaining acceptance

- Instance mode remains disabled by default. The durable return store is required before an isolated run can start; missing/corrupt storage fails closed.
- Existing ORPHANED world folders are not deleted or adopted automatically. The owner/staff-reviewed recovery path remains separate work.
- Full third-party/claim/command isolation and disposable Paper acceptance remain outstanding.
- Source and test files were authored; tests were not executed. Maven compilation, GitHub Actions diagnosis, Paper runtime and multiplayer acceptance remain unverified.
- No merge, release, deployment, JAR publication or live MineKeep server change was performed.
