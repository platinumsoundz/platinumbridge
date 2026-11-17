# V2-16 P5-02 — Durable dungeon run interruption

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added a bounded YAML run-history store under `plugins/PlatinumBridge/dungeons/runs.yml`.
- Added a validated backup and temporary-file rotation flow with forced writes and atomic replacement only.
- Primary load falls back to a validated backup; invalid primary repair is allowed only when a valid backup exists.
- The coordinator can restore validated snapshots, converting any previously active lobby/run to INTERRUPTED rather than resuming it.
- Non-leader participants receive a 120-second reconnect grace after disconnect; after it expires they are removed from the active run and cannot claim its completion reward.
- Startup loads and normalizes run history before enabling dungeon activities. If storage is unsafe or invalid, dungeon activities remain disabled. Plugin-tagged orphan dungeon mobs are removed on startup even when the feature is disabled or its run store is unavailable.
- Lobby creation, join, start, cancellation, disconnect membership changes and wave transitions persist run state.
- Storage failure interrupts all active runs, removes their tracked dungeon mobs and suppresses rewards.
- Run completion is committed before the existing reward path, preventing a restart from replaying an already completed reward.

## Recovery boundary

- Restart recovery is safe interruption, not automatic resume. No mob, wave or reward is replayed after restart.
- Objective progress and checkpoint markers remain in-memory; they are not restored because interrupted runs cannot resume.
- Private invitations remain session-scoped and are not persisted.
- After a checkpoint has been reached, each participant may use one in-memory revival per run. Respawn is redirected to a newly checked safe, already-loaded location near the expedition group; a missing/unsafe location fails the run without a reward. Death before the first checkpoint or a second death still fails the run. This is not a durable continue mechanic.
- A non-leader disconnect preserves their participant record; on reconnect they are told to return near the leader while the session remains active. The leader disconnect still cancels the lobby/run. There is no separate reconnect grace period beyond the run's 15-minute session timeout.

## Tests and verification

- Added coordinator tests for interrupted restoration and rejection of invalid snapshots.
- Added store tests for save/load, validated backup fallback/repair and history bounds.
- Tests authored but **not run**. No build, Paper runtime, Java/Bedrock acceptance, deployment, merge or release was performed.
