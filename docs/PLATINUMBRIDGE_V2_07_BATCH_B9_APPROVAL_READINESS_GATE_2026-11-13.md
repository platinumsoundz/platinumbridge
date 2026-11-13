# V2-07B9 — Owner-bound setup approval and apply-readiness gate

**Date:** 2026-11-13  
**Status:** Read-only preflight implemented; no configuration apply operation exists.

## Change

- Tightened approval matching so the caller must provide the expected owner identifier. An approval from another identifier does not count.
- Added `ServerSetupPlanReadiness`, a read-only final preflight that checks each planned current value against a freshly captured snapshot, reruns spawn proposal validation and requires individual approvals for every effective change.
- Stale values, invalid proposals, missing snapshot keys, missing approvals or a different owner produce blockers.
- No-op plans remain clear of unnecessary approvals.
- Added source tests for successful preflight, changed current values, missing/wrong-owner approvals, invalid proposals and no-op plans.

## Safety boundary

This class does not authenticate the owner identifier; the future command/GUI layer must obtain it from a trusted permission/identity check. It does not persist approval evidence, write configuration, create backups, roll back or apply a plan. A successful result means only that this in-memory preflight passed. It is not a deployment or authorization token.

## Verification

Source tests were authored but not run. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance occurred. No merge, release or deployment occurred.
