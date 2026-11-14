# V2-19 P14 — Continuous siege attacker presence

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** source implementation and focused policy tests authored; verification pending.

## Delivered

- A siege is now tied to the exact attacking player as well as the attacking and defending group identities.
- The attacker must remain in the target chunk for the full five-minute objective.
- Crossing a chunk boundary, changing worlds or disconnecting immediately cancels the active siege and records the interruption through the property audit path.
- Movement within the same chunk does not interrupt the siege.
- A server restart invalidates an in-progress siege because uninterrupted online presence cannot be proven across process restarts. The next interaction safely begins a fresh five-minute objective.
- The runtime-only active-siege index avoids scanning the property store on every player movement event.
- Added pure `SiegePresenceRules` boundary logic and tests for same-chunk movement, chunk crossing, world changes and missing world identities.

## Existing rules retained

- Formal war is still required between the attacking and defending groups.
- Online defenders in the target chunk can contest the final capture attempt and restart the timer.
- Spawn-village protected chunks remain excluded.
- Destination group territory caps remain enforced.
- Claim ownership still transfers through the canonical PropertyService store.

## Verification boundary

The new JUnit tests are authored but not run. No Gradle build, compilation, CI, JAR, Paper runtime, Java/Bedrock acceptance, MineKeep/live-server, deployment, merge or release operation was performed.
