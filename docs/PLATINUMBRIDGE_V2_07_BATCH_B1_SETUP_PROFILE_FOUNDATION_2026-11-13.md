# V2-07B1 — Preview-only server setup profile foundation

**Date:** 2026-11-13  
**Status:** Source foundation implemented; interactive wizard and configuration application are not implemented.

## Change

- Added `ServerSetupProfile` with five descriptive archetypes: SURVIVAL, RPG, TOWN_COMMUNITY, MINIGAMES and CUSTOM.
- Added tolerant input parsing for common aliases and safe fallback to CUSTOM for missing or unrecognized input.
- Added stable player-facing display names.
- Explicitly marks every archetype as preview-only. This class does not read or write server configuration, enable modules, alter worlds, give items or change spawn settings.
- Added source tests for parsing, aliases, fallback and display names.

## Deliberate safety boundary

This is a data-model foundation, not a finished setup wizard. Selecting a profile must not mutate a running server. The next batch must build an immutable setup preview from the current configuration, clearly distinguish proposed changes from existing settings, and require an explicit owner confirmation before applying anything. Applying a plan must preserve unrelated values and provide a rollback record.

No profile-to-module mapping has been applied because several modules are independently gated and some remain intentionally disabled pending acceptance. Guessing a blanket profile mapping could enable unfinished gameplay systems.

## Remaining wizard work

- Read-only current-configuration snapshot.
- Explicit proposed-change list with current value, proposed value and reason.
- Spawn mode selection and validation against existing safe-spawn rules.
- Owner confirmation and cancellation.
- Minimal-diff application, backup/rollback and audit entry.
- GUI/command entry point and first-run detection.

## Verification

Added source tests only. No build, tests, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run. No merge, release or deployment occurred.
