# V2-21 P2 — Social block enforcement for private group chat

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation complete; existing policy tests cover bilateral blocks; runtime verification pending.

## Delivered

- Party chat delivery now checks the sender/recipient bilateral block policy for each current party member.
- Guild chat delivery now checks the same policy for each current guild member.
- A member who has blocked the sender, or whom the sender has blocked, does not receive that sender's private group messages.
- Existing group membership and chat-session state are not silently changed by blocking.
- Friend, invite, mail and teleport block enforcement remains unchanged.

## Safety boundary

- This affects only PlatinumBridge's private party/guild chat delivery.
- It does not change public server chat, staff moderation, group membership or external chat integrations.
- Delivery remains server-side and session-scoped; no durable chat archive was added.

## Verification

The pure bilateral block policy test already exists and is authored but not run. No build, compilation, tests, CI, JAR, Paper runtime, client acceptance, MineKeep/live-server, deployment, merge or release operation was performed.
