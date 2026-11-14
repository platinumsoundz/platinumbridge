# PlatinumBridge V2-16 P3-04 — Dungeon Run Instance Routing — 2026-11-14

## Added

- Existing public/private lobby starts and direct party starts now call the same instance-entry path when `core.dungeons.instances.enabled` is true.
- The configured `template-crypt` or `template-arena` ID must also appear in `approved-templates`; no unapproved or missing template is guessed.
- Each run reserves a durable lease, copies and loads its approved template, and moves the whole online party to checked spawn positions in that world.
- The lease transitions from ALLOCATED to LOADED to IN_USE. Entry failure rolls participants back to their original locations and attempts guarded cleanup.
- Original return locations are now persisted before teleport, including world UUID/name and exact coordinates/rotation. Completion and failure return online participants; disconnected participants retain a durable return record. See [P3-06](PLATINUMBRIDGE_V2_16_P3_06_DURABLE_INSTANCE_RETURN_POINTS_2026-11-14.md).
- Failed-run deaths use the stored original location as their respawn destination before the instance can be released.
- A teleport boundary prevents non-participants entering managed instances and prevents participants leaving except through their recorded return location. Staff with `platinum.dungeons.instance.bypass` can bypass the boundary.
- A player reconnecting into an instance that became an ORPHANED restart instance is evacuated to the first non-managed world. The orphan world is not deleted.

## Configuration and safety

- Both `core.dungeons.enabled` and `core.dungeons.instances.enabled` must be true before the provider starts; both remain false by default.
- Configure `core.dungeons.instances.approved-templates`, `template-crypt` and/or `template-arena` only after staging complete Java world folders beneath the plugin data folder's `dungeons/templates/` directory.
- If instance mode is enabled but the required provider/template is unavailable, dungeon start is refused; it does not silently fall back to shared terrain.
- This is still not a full isolation boundary for arbitrary third-party plugins, claims, commands or external teleport systems. The plugin's own dungeon participant teleport checks are in place, but broader world policy integration and disposable-server acceptance remain required.
- Return points survive restart. Runs still become INTERRUPTED and leases ORPHANED; reconnecting players return to their original loaded world or a safe non-managed spawn if the original world is unavailable. No automatic folder deletion or run resume occurs. Existing orphan folders require staff review.

## Verification

- Source integration and documentation are committed on `feature/standalone-core`.
- Automated tests, Maven build and Paper runtime acceptance have not been run. GitHub Actions failures currently expose no useful Maven step logs.
- No merge, release, deployment or live-server change was performed.
