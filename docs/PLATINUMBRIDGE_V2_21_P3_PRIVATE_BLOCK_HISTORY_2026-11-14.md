# V2-21 P3 — Private social block history

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation and UI integration complete; verification pending.

## Delivered

- Every successful block/unblock action now appends an account-owned history entry to the existing CommunityStore.
- Entries contain action, target UUID and timestamp; no target name is treated as an identity key.
- Each account's history is bounded to the latest 1,000 entries.
- Added paginated, account-private Block History from the Manage Blocks screen.
- The page shows block/unblock action, resolved display name (or UUID fallback) and timestamp.
- History read APIs return immutable snapshots and skip malformed rows with a warning.

## Privacy and safety

- A player can only request their own history; there is no arbitrary UUID lookup API.
- The view is not exposed to other players or ordinary staff.
- Existing bilateral block policy, pending-contact cancellation and reports remain unchanged.
- This history is an audit aid, not a moderation case-management workflow.

## Verification

Source and documentation only. No build, compilation, JUnit, CI, JAR, Paper runtime, Java/Bedrock client, MineKeep/live server, deployment, merge or release operation was performed.
