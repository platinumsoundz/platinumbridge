# V2-19 P2 — Session-scoped party chat

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added a private party-chat toggle in the Community Hub for current party members.
- Messages are intercepted only while the player has party chat enabled and are delivered to online members of their current party.
- Party chat uses plain text, strips control characters and enforces a 1–300 character limit.
- Muted players remain unable to send chat; pending moderation, report and mailbox composition retain precedence over party chat.
- Party chat is session-scoped and clears when a player leaves the party or disconnects.
- If a player is no longer in a party when the queued message is processed, the private channel is disabled and no public fallback is sent.
- Added pure message-cleaning and length-boundary tests.

## Boundaries

- This is a party-only private channel, not cross-server chat, guild chat, global chat or a persistent message archive.
- Party chat does not change party membership, invitations, roles or permissions.
- Offline members do not receive queued messages.

## Remaining V2-19 work

- Service-level and live Paper tests for role changes, leadership succession, social blocks, async chat routing, mute precedence and disconnect handling.
- Party invitation expiry, leader-selected succession, party travel and richer party lifecycle recovery.
- Guild chat, storage, expanded progression, territory, factions, towns/nations and diplomacy remain open.
- Cross-server party/guild synchronization depends on V2-24 transport and shared-state decisions.

## Tests and verification

- Added party chat sanitizer/length policy tests; authored but not run.
- No Gradle build, compilation, test execution, CI, JAR, Paper runtime, Java/Bedrock acceptance, MineKeep/live-server, deployment, merge or release operation was performed.
