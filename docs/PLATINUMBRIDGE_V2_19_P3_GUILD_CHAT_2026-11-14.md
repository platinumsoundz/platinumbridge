# V2-19 P3 — Session-scoped guild chat

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added a private guild-chat toggle in the Community Hub for current guild members.
- Guild messages are delivered only to online members of the sender's current guild.
- Guild chat uses the shared plain-text sanitizer and 1–300 character message bound.
- Party chat and guild chat are mutually exclusive per session; enabling one disables the other.
- Muted players remain unable to send chat; pending moderation, report and mailbox composition retain precedence.
- Guild chat state clears on disconnect and when a player leaves the guild.
- If guild membership no longer exists when a queued message is processed, the private channel is disabled and no public fallback is sent.

## Boundaries

- This is a local, session-scoped guild channel. It is not cross-server messaging or a durable message archive.
- Offline members do not receive queued messages.
- No guild role can bypass existing membership or social-block rules for invitations; chat visibility is based on current guild membership.

## Remaining V2-19 work

- Service-level and live Paper tests for party/guild chat routing, mute/compose precedence and disconnect handling.
- Party invitation expiry, leader-selected succession, party travel and lifecycle recovery.
- Guild storage, expanded progression, territory, factions, towns/nations, diplomacy and cross-server synchronization remain open.

## Verification

No Gradle build, compilation, test execution, CI, JAR, Paper runtime, Java/Bedrock acceptance, MineKeep/live-server, deployment, merge or release operation was performed.
