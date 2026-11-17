# V2-19 P4 — Explicit party leadership transfer

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added an owner-only leadership transfer operation to the party service.
- The new owner must already be a member of the same party.
- The previous owner becomes an officer, preserving their ability to invite members without retaining rank-management authority.
- Other members retain their existing officer/member roles.
- The Community Hub exposes a transfer action to the current owner and uses the online party-member picker.
- The operation writes the updated party membership/role map through the existing CommunityStore save and audit path.
- Added pure policy tests for new-owner promotion, former-owner demotion to officer and preservation/fallback of other roles.

## Safety

- The target cannot be the current owner or a player outside the party.
- Only the current owner can initiate the transfer.
- The existing automatic succession path remains available if the owner leaves without transferring leadership.
- No party membership, chat, invitation or currency data is moved to another store.

## Remaining V2-19 work

Party invite expiry, party travel, richer lifecycle recovery, service-level tests, guild storage, expanded guild progression, territory/factions/towns/nations and cross-server synchronization remain open.

## Verification

Tests were authored but not run. No Gradle build, compilation, test execution, CI, JAR, Paper runtime, Java/Bedrock acceptance, MineKeep/live-server, deployment, merge or release operation was performed.
