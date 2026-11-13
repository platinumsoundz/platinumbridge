# V2-07B3 — Stable setup preview fingerprint

**Date:** 2026-11-13  
**Status:** Source foundation implemented; approval persistence and plan application are not implemented.

## Change

- Added a deterministic SHA-256 fingerprint to `ServerSetupPlan`.
- The fingerprint covers the selected profile and every change's setting path, current value, proposed value and reason.
- Changes are sorted by setting path before hashing, so harmless presentation/order changes do not create a different preview identity.
- Any meaningful plan-content change produces a different fingerprint.
- Added source tests for order independence, content sensitivity and the 64-character hexadecimal digest format.

## Approval boundary

The fingerprint is an identity for a preview, not proof of approval and not an authorization token. No approval is stored, no configuration is changed and no plan can be applied by this model. When the owner-approval workflow is implemented, it must compare the approved fingerprint with the exact current plan immediately before applying it. If the fingerprint differs, approval must be rejected and a new preview shown.

The fingerprint does not include a server identity, timestamp or current-configuration revision because this batch has no server snapshot or persistence boundary. Those must be designed before approval can safely survive a restart or be shared between server instances.

## Verification

Source tests were authored but not executed. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run. No merge, release or deployment occurred.
