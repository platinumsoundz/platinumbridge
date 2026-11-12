# V2-05C — Versioned onboarding progress

**Date:** 2026-11-12  
**Status:** Source implemented; automated verification pending.

- Increased profile schema to 8.
- Added an onboarding contract version. Newly created profiles default to version 1; legacy profiles without onboarding metadata load as version 0.
- Added a maximum of 64 completed step IDs per profile.
- Step IDs use the same strict lowercase stable-ID validation as other profile keys and are limited to 64 characters.
- Each completion stores a non-negative millisecond timestamp.
- `completeOnboardingStep` is idempotent: it returns true only for the first completion and never overwrites the original timestamp.
- Exposes completed steps as an immutable map.
- Persistence uses `onboarding.version` and `onboarding.completed.<step-id>`.
- Invalid persisted onboarding state rejects the profile load instead of silently resetting progress.
- Added tests for round-trip, idempotency, immutable reads, legacy defaults and invalid inputs.

No starter rewards, inventory grants, currency, XP, UI, forced navigation or first-join automation were added. The onboarding contract stores progress only; the later player journey will decide which steps are shown and when they are completed.

No build, tests, Paper runtime or live server verification has been run.
