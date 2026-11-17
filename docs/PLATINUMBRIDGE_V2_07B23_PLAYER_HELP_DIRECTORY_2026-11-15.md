# V2-07B23 — Player help directory and onboarding route refinement

**Date:** 2026-11-15  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added a small, immutable help-topic catalogue to `PlayerOnboardingService`.
- Added `/platinum onboarding help`, a read-only player help directory covering the main menu, progression, companions, Atlas, death recovery, feedback and the optional quick-start guide.
- Help entries use the existing player-facing command aliases and explain that features may be disabled or unavailable on a particular server.
- Added focused source coverage for topic uniqueness, usable command prefixes, case-insensitive lookup and unknown topics.
- Tightened onboarding status argument handling so extra arguments are no longer silently accepted as a status request.

## Safety and scope

- The help directory is informational only: it does not change profiles, inventory, permissions, currency, teleport state or feature configuration.
- It does not promise that a listed feature is enabled; server-side feature availability remains authoritative.
- Existing onboarding step IDs, profile schema and saved progress remain unchanged.
- No starter items or automatic rewards were introduced. The starter-kit grant ledger remains a separate open V2-07 task.

## Verification boundary

Tests were authored but not run. No build, compile, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed.
