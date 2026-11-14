# PlatinumBridge V2-16 P3-05 — Managed Instance World Protections — 2026-11-14

## Added

- Managed dungeon worlds now reject block breaking/placing, bucket empty/fill, block and entity explosions, entity block changes, burning and ignition.
- Non-CUSTOM creature spawning is cancelled in managed dungeon worlds so ambient/spawner/patrol/raid spawns do not leak into a run.
- Player-versus-player damage is disabled in managed dungeon worlds.
- Existing run-tagged mob targeting and damage checks remain responsible for participant-only encounter combat.
- The existing teleport boundary still prevents unregistered players entering managed worlds and limits participant exits to their recorded return point.

## Boundaries

- These are PlatinumBridge-owned protections. They do not guarantee isolation from every third-party plugin, administrative command, custom entity spawner, claim system, or server-level world-management plugin.
- CUSTOM creature spawns are allowed because the dungeon encounter service uses the Bukkit custom spawn path. Other plugins that also use CUSTOM remain outside this filter.
- The feature remains disabled by default and must not be enabled on a live server before disposable Paper testing.
- Return locations remain in memory. Restarted leases are ORPHANED and are never auto-deleted; staff review is required.

## Verification

- Source changes are committed on `feature/standalone-core`.
- Maven, automated tests and Paper runtime acceptance remain unverified. Current GitHub Actions jobs fail immediately without accessible step logs.
- No merge, release, deployment or live-server change was performed.
