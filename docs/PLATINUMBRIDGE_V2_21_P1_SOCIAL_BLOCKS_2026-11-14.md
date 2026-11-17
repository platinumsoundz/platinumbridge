# V2-21 P1 — Persistent social blocks and direct-contact enforcement

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation and policy tests authored; verification pending.

## Delivered

- Added persistent per-player block lists in the existing CommunityStore.
- Added block/unblock actions to the Community Hub, with one-page management capped at 36 blocked users.
- Blocking removes the friendship in both directions and removes pending friend requests in both directions.
- Blocking cancels pending mail composition and in-memory teleport requests between the two players.
- Bilateral block checks guard friend requests/acceptance, party invitations/acceptance, guild invitations/acceptance, private mail composition/delivery and teleport requests/acceptance. P2 extends this to each recipient of private party and guild chat.
- Existing shared party/guild membership is not silently removed; direct invitations between blocked players are refused.
- Reports remain available so players can still report abuse by a blocked user.
- Block and unblock changes use the existing durable CommunityStore save and audit path.
- Added a pure policy test proving direct interaction is denied when either party has blocked the other.

## Safety and limits

- Blocking is bilateral for the covered direct-contact actions.
- A block does not ban, mute or kick the other player; it does not alter staff moderation permissions or shared group membership.
- Block records are keyed by UUID, not player name.
- The UI currently exposes online users for new blocks and offline UUID-backed users for unblock.
- The current one-page UI caps new block records at 36; pagination can be added later if the product needs a larger list.

## Remaining

- Add a full block-management audit/history view and optional report-to-moderator workflow.
- Review any future cross-server messages and additional private channels against the same policy before enabling those features. P2 closes the current party/guild chat gap.
- Complete Java 25 / Paper 26.1.2 compile, tests and multi-client acceptance later.

## Verification boundary

Tests were authored but not run. No build, compile, JUnit, CI, JAR, Paper runtime, client, MineKeep/live server, deployment, merge or release operation was performed.
