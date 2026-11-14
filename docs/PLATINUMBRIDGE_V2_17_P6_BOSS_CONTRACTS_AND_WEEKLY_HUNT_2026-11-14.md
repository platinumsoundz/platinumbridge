# V2-17 P6 — Boss contracts and weekly boss hunt

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source integration complete; verification pending.

## Delivered

- Added the allowlisted `boss_hunter` quest objective.
- Added the optional `Endgame Champion` quest: contribute to one committed boss defeat.
- Added the `Boss Hunter` weekly challenge: contribute to two committed boss defeats in the current weekly period.
- QuestService now listens for the immutable `PlatinumBossDefeatedEvent`.
- Only players present in the committed encounter contribution snapshot and online when the event is delivered are advanced.
- Each player can receive progress only once per boss entity UUID; repeated event delivery cannot count the same boss twice.
- Progress uses the existing quest/challenge reward transaction path and existing profile authority.

## Boundaries

- The event is emitted only after the shared Encounter Director commits a boss defeat.
- This does not create duplicate boss-health, encounter, contribution or reward ledgers.
- Offline contributors are not granted progress by this listener; offline delivery/replay is not implemented.
- The weekly challenge does not claim to cover raids, monuments, trial chambers or other non-boss structure journeys.
- Existing reward and persistence failure behaviour is retained.

## Verification

Focused objective and immutable boss-event contract tests are authored but not run. No Gradle build, compilation, CI, JAR, Paper runtime, Java/Bedrock client, MineKeep/live-server, deployment, merge or release operation was performed.
