# PlatinumBridge V2-16 P3-07 — Staff-Reviewed Dungeon Orphan Recovery — 2026-11-14

**Branch:** `feature/standalone-core`  
**Status:** Source implementation committed; build/tests/Paper acceptance intentionally left to the owner.

## Purpose

A persisted instance lease becomes `ORPHANED` after restart because the process cannot assume that a Bukkit world or its on-disk folder is safe to resume. Existing world folders must never be deleted or adopted automatically. P3-07 adds a staff review path that preserves the world data while allowing the lease slot to be reconciled.

## Recovery-only startup

- The durable instance registry and provider now initialise even when dungeon gameplay and instance creation are disabled.
- An empty approved-template list is valid for recovery-only operation. It does not permit new lease allocation or template world creation.
- Historical lease records are structurally validated independently of the current template allow-list, then converted to `ORPHANED` on startup. New reservations and non-orphan persisted leases still require a currently approved template.
- Gameplay remains controlled by `core.dungeons.enabled` and `core.dungeons.instances.enabled`, both false by default. Loading the recovery registry does not create, load, resume, or delete a world.

## Staff command surface

All commands require the existing `admin.panel` capability.

- `/platinum dungeon-recovery list` — read-only list of orphan leases and their recovery blockers.
- `/platinum dungeon-recovery inspect <lease-id>` — read-only lease, world, template and ownership-marker inspection.
- `/platinum dungeon-recovery quarantine <lease-id> --confirm` — explicitly preserve a matching, unloaded orphan world by atomically moving its complete folder into `plugins/platinum-core/dungeons/recovery/`.
- `/platinum dungeon-recovery reconcile-absent <lease-id> --confirm` — clear only an orphan lease whose world and folder are already absent.

## Quarantine safeguards

- Only an `ORPHANED` lease can be inspected or reconciled by this workflow.
- The Bukkit world must not be loaded.
- The world folder must be directly inside the configured world container, have a matching PlatinumBridge ownership marker, and contain no symbolic links or special filesystem entries.
- The complete folder is inspected within bounded file-count and byte limits.
- The destination must be new and inside the plugin's recovery directory.
- The move must be atomic. If the filesystem cannot provide an atomic move, the operation fails closed and leaves the original world folder in place.
- A review manifest records the lease, world, reviewer and timestamp.
- The folder is quarantined, not deleted. The lease is removed only after the move has succeeded and the registry confirms that the original world folder is absent.
- If the move succeeds but lease persistence fails, the world remains preserved in quarantine and the ORPHANED lease remains available for later absent-folder reconciliation.
- Existing quarantine archives are never overwritten.

## Explicit limitations

This is staff-reviewed filesystem recovery, not automatic world restoration. It does not load a quarantined world, merge player data, resume a dungeon run, or remove the archive. It also does not claim universal isolation from arbitrary third-party plugins, claims systems or administrative commands.

## Verification boundary

Source and documentation only. No Maven/Gradle build, automated tests, Paper runtime test, user test, merge, release, deployment or live MineKeep change was performed. Owner verification remains required before any enablement.
