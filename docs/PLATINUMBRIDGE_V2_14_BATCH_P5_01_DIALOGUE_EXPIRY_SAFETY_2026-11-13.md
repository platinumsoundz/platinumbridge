# V2-14 P5-01 — Dialogue session expiry safety

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Expired village-guide dialogue sessions are now removed before processing an incoming chat message.
- The expired message remains ordinary player chat instead of being cancelled and consumed by an already-expired conversation.
- The player receives an expiry notice through the server thread.
- Existing dialogue graph, choice flags, session cap and 30-second timeout remain unchanged.
- No quest rewards, objective progress or persistent player data are changed.

## Remaining

- Expand the current starter guide into configurable NPC dialogue/content packs, schedules and services.
- Add durable story/quest dialogue state only where the content design requires it.
- No tests/builds/runtime/deployment/merge/release were run.