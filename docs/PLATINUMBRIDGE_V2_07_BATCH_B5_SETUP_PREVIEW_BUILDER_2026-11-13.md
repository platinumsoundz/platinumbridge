# V2-07B5 — Explicit setup preview generation

**Date:** 2026-11-13  
**Status:** Pure preview builder implemented; profile defaults and live configuration adapter are not implemented.

## Change

- Added `ServerSetupPlanBuilder`, which combines an existing immutable snapshot with explicit proposed values.
- Each proposal must identify a supported setting path already present in the snapshot and include a reason.
- The builder creates a sorted list of current-versus-proposed differences and delegates no mutation or configuration writing.
- Unsupported proposal paths and missing snapshot values are rejected rather than guessed.
- Empty proposal sets produce a no-op plan requiring no owner confirmation.
- Added source tests for effective and unchanged changes, missing values, unsupported paths and no-op plans.

## Deliberate limitation

The builder does not decide what Survival, RPG, Town & Community or Minigames should change. No profile-to-setting mapping has been guessed. The first integration must define safe, owner-reviewed proposals and use a genuine read-only configuration adapter to create the snapshot. This batch only supplies the deterministic preview-generation layer.

## Verification

Source tests were authored but not run. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance occurred. No merge, release or deployment occurred.
