# PlatinumBridge V2-16 P3-03 — Paper Dungeon World Provider — 2026-11-14

## Added

- `BukkitDungeonInstanceWorldProvider` performs template-backed world staging and Paper loading on the primary server thread.
- Template IDs are allowlisted and constrained to safe folder names beneath `plugins/platinum-core/dungeons/templates/`.
- Templates must contain `level.dat` and a region directory. Symbolic links and special files are rejected; copy size is bounded to 8 GiB and 100,000 files.
- Player data, advancements, statistics, `uid.dat` and `session.lock` are excluded from the template copy.
- Each newly staged world receives a lease-bound ownership marker before Paper loads it.
- Release requires a persisted RELEASING lease, a matching ownership marker, no players/entities, successful Bukkit unload and a second check that the world is no longer loaded. Only then is the owned folder removed and the lease retired.
- Startup ORPHANED leases can only be cleared automatically when both the Bukkit world and its folder are absent. Existing folders are left untouched for owner-reviewed recovery.
- `Platinum` now initialises the registry/provider only when both `core.dungeons.enabled` and `core.dungeons.instances.enabled` are true and at least one approved template ID is configured. Defaults remain disabled.

## Important boundaries

- This is the first actual Paper world provider, but it is not yet the complete dungeon runtime integration.
- Existing dungeon runs are not yet bound to a lease/world; player entry/return teleports, run routing, and per-world claims/events/entity isolation are not implemented here.
- Template folders must be staged by the server owner. The provider does not download, generate or modify templates.
- The provider is not automatically invoked by the existing dungeon lobby flow yet. Do not enable the instance switches on a live server until the remaining routing/isolation work and disposable-server acceptance are complete.
- Failed staging is fail-closed. If an unexpected failure leaves an unmarked or ambiguous folder, the provider does not delete or adopt it.

## Verification

- Source and startup wiring were committed on `feature/standalone-core`.
- Automated tests, Maven build and Paper runtime acceptance have not been run; recent GitHub Actions runs were failing immediately with unavailable logs.
- No merge, release, deployment or live-server change was performed.
