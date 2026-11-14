# V2-19 P5 — Opt-in party invitation expiry

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added a timestamp for new party invitations in the existing CommunityStore data.
- Added configurable `core.community.party-invite-expiry-seconds`.
- Default `0` preserves existing behaviour: invitations do not expire unless an operator opts in.
- When configured, expired invitations are filtered from the Community Hub, pruned during online reads/re-invites and rejected during acceptance.
- Legacy invitations without a timestamp remain valid for compatibility.
- Clock rollback, non-positive expiry and arithmetic overflow fail safe without prematurely expiring invitations.
- Added pure tests for disabled/legacy behaviour, expiry boundary and fail-safe clock/overflow handling.
- Corrected party leave cleanup so leaving a party does not disable a separate guild-chat session.

## Boundaries

- This slice changes party invitations only; guild invitation expiry remains open.
- It does not automatically remove party/guild membership or cancel unrelated social relationships.
- Operators must explicitly set a positive expiry value to enable the behaviour.

## Verification

Tests authored but not run. No Gradle build, compilation, test execution, CI, JAR, Paper runtime, MineKeep/live-server, deployment, merge or release operation was performed.
