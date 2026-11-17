# V2-07B12 — Structured approval identity hardening

**Date:** 2026-11-13  
**Status:** Source hardening implemented.

## Change

- Replaced delimiter-concatenated approval duplicate keys with a structured immutable key containing owner ID, plan fingerprint, snapshot fingerprint and setting path.
- This avoids relying on assumptions about delimiter characters inside owner identifiers.
- Approval matching behaviour is unchanged: each effective setting still requires its own exact-plan, exact-snapshot approval from the expected owner.

## Verification

Source change committed. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run. No merge, release or deployment occurred.
