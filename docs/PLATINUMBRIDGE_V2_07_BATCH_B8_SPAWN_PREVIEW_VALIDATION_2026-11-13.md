# V2-07B8 — Spawn setup preview validation

**Date:** 2026-11-13  
**Status:** Pure proposal validator implemented; live-world safety validation remains runtime-owned.

## Change

- Added `ServerSetupSpawnValidator` to validate proposed spawn and respawn mode values without silently applying the existing configuration fallback.
- Accepts only the existing spawn modes `WORLD_SPAWN`, `CUSTOM` and `VILLAGE_HUB`, plus respawn modes `WORLD_DEFAULT` and `SERVER_SPAWN`.
- Requires a non-empty configured world and finite numeric coordinates/rotation whenever CUSTOM, VILLAGE_HUB or SERVER_SPAWN needs the configured arrival point.
- Validates proposed values rather than only the old snapshot values.
- Returns an immutable list of validation errors.
- Added source tests for defaults, configured arrivals, invalid modes, incomplete coordinates and immutable results.

## Deliberate limitation

This is preflight data validation only. It does not confirm that a world exists or is loaded, that the target chunk is loaded, or that the destination has safe floor, clearance, border and hazard conditions. Those checks remain with the existing runtime safe-spawn service and must be repeated immediately before any future teleport/apply action.

## Verification

Source tests were authored but not run. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance occurred. No merge, release or deployment occurred.
