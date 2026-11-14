# V2-19 P6 — Opt-in guild invitation expiry

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added timestamps to new guild invitations in the existing CommunityStore data.
- Added configurable `core.community.guild-invite-expiry-seconds`.
- Default `0` preserves existing behaviour: guild invitations do not expire unless an operator opts in.
- Expired invitations are filtered from the Community Hub, pruned during online reads/re-invites and rejected during acceptance.
- Legacy guild invitations without timestamps remain valid.
- Reuses the tested `CommunityInviteExpiryRules` policy used by party invitations.
- Existing guild role, owner/officer invitation authority, size limits, social-block checks and membership persistence remain unchanged.

## Boundaries

- Party and guild expiry are independently configurable.
- Expiry removes only pending invitations; it does not remove existing party or guild membership.
- No invite notification or cross-server invitation transport was introduced.

## Verification

Shared expiry policy tests are authored but not run. No Gradle build, compilation, test execution, CI, JAR, Paper runtime, MineKeep/live-server, deployment, merge or release operation was performed.
