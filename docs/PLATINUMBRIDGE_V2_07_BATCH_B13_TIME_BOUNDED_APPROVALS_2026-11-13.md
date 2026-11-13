# V2-07B13 — Time-bounded setup approvals

**Date:** 2026-11-13  
**Status:** Source implementation committed; verification deferred.

## Change

- Added a time-bounded approval check to the setup approval set.
- The final read-only readiness gate now accepts approvals only when they match the exact owner, setting, plan fingerprint and current snapshot fingerprint, and were recorded no more than **15 minutes** before the readiness check.
- Future-dated approvals are rejected to avoid treating clock-skewed records as valid early.
- Added a clock-injected readiness overload so expiry behaviour can be tested deterministically.
- Marked the older identity-only `fullyApproves` helper deprecated and explicitly non-authoritative for applying changes; future apply code must use the time-bounded check.
- Added source test cases for valid, expired and future-dated approvals.

## Safety boundaries

This is still a readiness check only. It does not authenticate the owner, persist approvals, write configuration, create backups, roll back changes or apply a setup plan. The 15-minute window is a short-lived evidence rule, not proof of identity. Trusted owner authentication and the full protected apply workflow remain open.

## Verification

Source files and tests were committed. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run. No merge, release or deployment occurred.
