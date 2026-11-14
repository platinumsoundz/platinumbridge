# V2-16 P1 — Public and private dungeon lobby admission

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation and focused tests authored; not run.

## Added

- Dungeon run snapshots now declare PUBLIC or PRIVATE access.
- Existing create callers retain PUBLIC as the compatibility default.
- Private lobbies accept participants only after an explicit invitation from the run leader.
- Invitations are accepted only while the run is in LOBBY, before expiry, and while participant capacity remains.
- Public lobbies preserve open join behaviour.
- An invitation is consumed when its recipient joins.
- Duplicate invitations, self-invitations, non-leader invitations, invitations to public runs, and invitations after start are rejected.

## Tests authored

- Public open admission and private invitation-only admission.
- Non-leader and stranger rejection.
- Duplicate invitation rejection.
- Private lobby capacity and post-start invitation rejection.

## Scope limits

This is the coordinator admission foundation only. It does not yet provide player-facing lobby discovery, invite delivery/acceptance UI, a dedicated instance world/arena allocator, dungeon room/checkpoint persistence, reconnect recovery, revival/restart, or the wider challenge catalogue. The existing DungeonChallengeService still runs its bounded wave activity around the party leader in already-loaded terrain; it does not create isolated dungeon worlds or edit blocks.

## Verification

Tests authored but not run. No Gradle build, Paper runtime, Java/Bedrock acceptance, deployment, merge or live-server operation was performed.
