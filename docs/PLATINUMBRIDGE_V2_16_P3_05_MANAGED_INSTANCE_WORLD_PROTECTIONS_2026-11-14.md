# PlatinumBridge V2-16 P3-05 — Managed Instance World Protections — 2026-11-14

## Added

- Managed dungeon worlds now reject block breaking/placing, bucket empty/fill, block and entity explosions, entity block changes, burning and ignition.
- Managed worlds also cancel fluid flow, block spread, piston extension/retraction, leaf decay, block/entity block formation, fertilisation and structure growth. These are first-party vanilla-event guards, not a universal third-party plugin sandbox.
- Creature spawning is cancelled in managed dungeon worlds unless it is a scoped CUSTOM spawn made synchronously by the dungeon encounter service itself. Ambient/spawner/patrol/raid and unrelated third-party CUSTOM spawn calls are rejected.
- Player-versus-player damage is disabled in managed dungeon worlds.
- Existing run-tagged mob targeting and damage checks remain responsible for participant-only encounter combat.
- The existing teleport boundary still prevents unregistered players entering managed worlds and limits participant exits to their recorded return point.

## Boundaries

- These are PlatinumBridge-owned protections. They do not guarantee isolation from every third-party plugin, administrative command, custom entity spawner, claim system, or server-level world-management plugin.
- The encounter service uses a scoped spawn-depth guard for its own CUSTOM spawn call. A third-party listener that synchronously creates another entity while that trusted spawn event is being dispatched may still share the same scope; disposable-server integration review is required. Plugin commands, admin tools, claims and other plugin-owned world mutations are not comprehensively sandboxed.
- The feature remains disabled by default and must not be enabled on a live server before disposable Paper testing.
- Durable participant return records are covered by [P3-06](PLATINUMBRIDGE_V2_16_P3_06_DURABLE_INSTANCE_RETURN_POINTS_2026-11-14.md). Restarted leases are ORPHANED and are never auto-deleted; staff review is required.

## Verification

- Source changes are committed on `feature/standalone-core`.
- Maven, automated tests and Paper runtime acceptance remain unverified. Current GitHub Actions jobs fail immediately without accessible step logs.
- No merge, release, deployment or live-server change was performed.

## Additional first-party boundaries — 2026-11-14

- Common player travel/claim/world-management command roots are denied inside managed instances, with a declared staff bypass permission.
- Entity portal travel, hanging entity placement/breakage, armour-stand manipulation and damage to unowned non-player entities are blocked.
- These are targeted guards only. They do not sandbox arbitrary plugin APIs, unknown third-party command aliases or external claim databases; disposable Paper compatibility review remains required.
