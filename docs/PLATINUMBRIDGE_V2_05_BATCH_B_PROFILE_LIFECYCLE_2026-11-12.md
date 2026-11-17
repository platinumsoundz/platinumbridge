# V2-05B — Profile lifecycle metadata and load outcomes

**Date:** 2026-11-12  
**Status:** Source implemented; automated verification pending.

## Implemented

- Increased the profile schema from 6 to 7. Schemas 0–6 remain readable with zero defaults for the new optional lifecycle fields.
- Added `createdAtMillis`, `firstJoinedAtMillis`, `lastJoinedAtMillis` and `lastSeenAtMillis` to `PlayerProfile`.
- Timestamps are established only by a successful session. Merely constructing or migrating a profile does not invent a first-join timestamp.
- Added `recordJoin` and `recordLeave` with non-negative and chronological validation.
- Added `ProfileLoadResult` with NEW, PRIMARY, BACKUP and ALREADY_LOADED origins.
- Kept the existing `load(UUID)` API intact; additive `loadWithStatus(UUID)` exposes the origin.
- The store reports BACKUP when it selects the recovery backup, including primary YAML parse failure.
- The profile session module records join/leave timestamps and saves the join metadata. A failed load still throws and cannot be treated as NEW.
- Added tests for new/primary/backup origin, lifecycle round-trip, schema-6 compatibility defaults and invalid timestamp ordering.

## Semantics

- `createdAtMillis`: first successful Platinum session that establishes lifecycle metadata. It is not the operating-system file creation time.
- `firstJoinedAtMillis`: first successful player session observed by this plugin.
- `lastJoinedAtMillis`: most recent successful join.
- `lastSeenAtMillis`: most recent confirmed leave. While a player is currently online this can precede the latest join; it is not an online-presence indicator.
- `NEW` is emitted only when neither a primary profile nor a valid backup exists and storage paths are safe. Corrupt, unsafe, oversized-without-backup or unreadable files remain failures.
- `BACKUP` is an explicit recovery outcome, not a new-player outcome.

## Deliberate non-goals

No starter rewards, items, money, XP, onboarding completion, profile slots, character creation, privacy preferences or player-visible welcome flow were added. Those belong to later sub-batches and need their own idempotency/privacy design.

## Verification

Source-level tests have been added but have not been executed in this work session. No Gradle/Maven build, Paper runtime, Java/Bedrock client or MineKeep server verification is claimed.
