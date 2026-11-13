# V2-07A1 — Standalone custom server spawn

**Date:** 2026-11-13  
**Status:** Source implemented; verification deferred to the Owner's consolidated final pass.

## Change

- The server arrival point can now be saved anywhere the developer is standing, provided the location passes the existing safety checks.
- Saving a server spawn no longer requires the optional spawn-village editing cuboid to exist or contain the developer.
- Teleporting to the configured server spawn no longer depends on the village-builder cuboid being configured.
- The village-builder region remains authoritative for blueprint editing and protected-area operations; this change does not widen the blueprint editing area.
- Existing spawn coordinates remain stored at `core.spawn-village.spawn-location` for backward compatibility.
- Added a pure configuration rule requiring a non-blank world name and saved X coordinate before a custom spawn is considered configured.

## Safety retained

The destination still must resolve to a loaded world, be in an already-loaded chunk, remain inside the world border, fit within world height, have two clear/passable arrival blocks, have a solid non-liquid floor, and avoid the configured hazardous materials. Validation does not force-load chunks. Teleportation still uses the existing countdown and rechecks destination safety before moving the player.

## Verification

Added source tests for configured/unconfigured custom spawn values. No build, tests, CI runner, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run. No merge, release or deployment occurred.

## Follow-up

V2-07 still needs the first-run server-mode wizard, spawn-mode selection, safe first-join/respawn routing, tutorial route, starter kits, information points, optional portals/server selector, and reviewable NPC hub templates. Any block placement or world change must remain previewed, confirmed and reversible.
