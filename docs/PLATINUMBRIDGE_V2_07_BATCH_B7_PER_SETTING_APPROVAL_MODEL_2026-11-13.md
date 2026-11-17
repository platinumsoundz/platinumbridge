# V2-07B7 — Per-setting owner approval evidence

**Date:** 2026-11-13  
**Status:** Pure approval evidence model implemented; authorization, persistence and application are not implemented.

## Change

- Added `ServerSetupApproval`, recording one setting path, the exact plan fingerprint, the exact snapshot fingerprint, an owner identifier and approval time.
- Added `ServerSetupApprovalSet`, an immutable collection that rejects duplicate approvals for the same setting in the same plan/snapshot.
- A plan is fully approved only when every effective change has its own matching approval.
- No-op changes need no approval; stale approvals stop matching if either the plan or captured configuration changes.
- Added source tests for individual approval coverage, stale plan/snapshot rejection, no-op plans, invalid approval evidence and duplicate records.

## Safety boundary

This is evidence modelling only. It does not identify or authenticate an authorized owner, collect a click/command confirmation, persist approvals, or apply settings. The future command/GUI layer must verify the actor's owner permission, create one approval per exact proposed change, persist it safely, recapture configuration and recompute the plan immediately before any write. Any mismatch must cancel the operation and show a fresh preview.

## Verification

Source tests were authored but not run. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance occurred. No merge, release or deployment occurred.
