# V2-13 P4-03 — Mob rank chance validation

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added a pure weighted rank selector for the existing common/hardened/veteran/elite/champion/boss hierarchy.
- Enabled rank weights must be finite, non-negative, individually no greater than 100%, and collectively no greater than 100%.
- Invalid or overcommitted weights fail closed to Common rather than accidentally biasing or suppressing other ranks.
- The unused remainder of the 100% roll remains Common.
- MobProfileModule now uses the validated selector; existing configured chance values and persistent rank identity are preserved.
- Added focused source tests; not run.

## Remaining

- Mob AI, special movement/attacks, faction/pack tactics and boss phase behaviour remain separate feature work.
- Existing rank/level/context multiplier caps remain unchanged.
- No build, tests, runtime, server, deployment, merge or release operation was performed.
