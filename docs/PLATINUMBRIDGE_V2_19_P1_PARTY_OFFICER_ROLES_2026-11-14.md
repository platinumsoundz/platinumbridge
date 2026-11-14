# V2-19 P1 — Party officer roles and leadership succession

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Objective

Advance the existing durable party foundation without creating a second social store or changing the established guild role policy.

## Delivered

- Added a dedicated, fail-closed `PartyRoleRules` policy for owner, officer and member roles.
- Party creation persists the owner role in the existing CommunityStore-backed `community.yml` data.
- Accepted party invitations persist the member role.
- Party owners can promote/demote other party members as officers; only the owner can manage ranks.
- Party officers may invite players, while ordinary members cannot.
- When a party owner leaves, leadership transfers to the next existing member and the remaining officer/member roles are preserved.
- Added party roster access for the existing Community Hub.
- Added a Community Hub party-rank management entry for the party owner, reusing the existing online-member picker.
- Existing UUID membership, social-block enforcement, durable CommunityStore writes and audit recording remain in use.

## Safety and compatibility

- Existing parties without a role map remain compatible: the party key owner is treated as owner and all other members default to member.
- Unknown or malformed role values fail closed to member.
- No separate party database, currency, reward, or transaction path was introduced.
- Party officer privileges are limited to inviting players; rank management remains owner-only.
- Leadership succession follows the existing deterministic member order. There is not yet a player-selected succession workflow.
- Party chat, invitation expiry, richer party roles, cross-world party travel and party lifecycle recovery remain open.

## Tests

- Added pure policy tests for invitation authority, rank-management authority and unknown-role fallback.
- Tests were authored but not executed.
- Service-level persistence, rank-toggle, social-block, role-preserving succession and Community Hub interaction tests remain required.

## Verification boundary

Source/documentation only. No Gradle build, compilation, test execution, CI, JAR, Paper runtime, Java/Bedrock acceptance, MineKeep/live-server, deployment, merge or release operation was performed.
