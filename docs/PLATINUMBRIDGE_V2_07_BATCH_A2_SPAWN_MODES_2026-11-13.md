# V2-07A2 — Explicit server spawn modes

**Date:** 2026-11-13  
**Status:** Source implemented; verification deferred to the Owner's consolidated final pass.

## Change

Added three explicit values under `core.spawn-village.mode`:

- `WORLD_SPAWN` — use the current world's vanilla spawn. This is the safe default for existing installations and preserves natural survival starts.
- `CUSTOM` — use the separately saved Platinum custom server spawn.
- `VILLAGE_HUB` — use that same separately saved safe location, labelled as the hub arrival.

The custom/village modes require a saved non-blank world name and X coordinate, a loaded destination world and the existing safe-location validation. The target must be in an already-loaded chunk, inside the world border and height limits, with a solid non-liquid floor, two clear arrival blocks and no rejected hazardous materials. The existing teleport countdown and destination recheck remain in use.

Missing or unrecognised mode values resolve to `WORLD_SPAWN`, preventing malformed settings from silently sending players to an unconfigured custom location.

## Compatibility and boundaries

- Default mode is `WORLD_SPAWN`; existing servers retain vanilla world-spawn behaviour.
- Existing custom spawn coordinates remain at `core.spawn-village.spawn-location`.
- This is configuration-backed mode selection, not yet an interactive first-run wizard.
- This does not create or edit blocks, load chunks, create portals, or alter respawn events.
- The optional village-builder region continues to govern blueprint editing only.

## Verification

Added pure source tests for defaults, invalid values, case-insensitive parsing and location-selection rules. No build, tests, CI runner, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run. No merge, release or deployment occurred.

## Remaining V2-07 work

First-run server setup wizard, automatic first-join and respawn routing, tutorial route, starter kits, information points, optional portals/server selector and preview-confirm-rollback NPC hub templates remain open.
