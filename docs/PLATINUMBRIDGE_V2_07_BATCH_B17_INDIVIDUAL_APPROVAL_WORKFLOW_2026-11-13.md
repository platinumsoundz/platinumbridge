# PlatinumBridge V2-07 Batch B17 — Individual owner approval workflow

Date: 2026-11-13  
Status: source and documentation authored; verification deliberately deferred.

## Delivered

- Added `ServerSetupApprovalWorkflow`, which accepts a server-authenticated configured owner identity, a freshly captured snapshot, an explicit plan, and exactly one setting path.
- The workflow rechecks that every planned current value still matches the supplied snapshot and reruns spawn proposal validation before issuing approval.
- Only one effective setting present in that exact plan can be approved per call. Unknown and no-op setting paths are rejected.
- Approval evidence is bound to the plan fingerprint, snapshot fingerprint, owner UUID and approval timestamp.
- The approval is appended to the existing bounded atomic store. Persistence must complete before the workflow returns a successful approval.
- Added owner-only `/platinum setup approve <profile> <spawn-mode> <respawn-mode> <setting-path>`. It uses the configured UUID identity rather than OP status or a display name; it does not require the general admin capability once the configured owner identity is verified.
- `/platinum setup owner` remains an identity check. Preview remains capability-gated and read-only.

## How to use the approval command

1. Run `/platinum setup preview <profile> <spawn-mode> <respawn-mode>` to inspect the exact proposed plan.
2. As the configured owner, approve one effective setting at a time using the same profile and both explicit mode values, plus the exact setting path shown by the preview.
3. Repeat the approval command separately for each effective setting.

The command currently exposes the allowlisted spawn and respawn settings only. Because approvals bind to the exact plan fingerprint, the same profile and both explicit mode values must be supplied consistently. Approvals expire after 15 minutes under the existing readiness gate.

## Safety boundary

This batch does **not** apply configuration, reload Bukkit configuration, restore backups, or provide a commit/apply command. It does not yet wire approval loading into a complete startup-to-apply lifecycle or create a durable audit event for approvals. A future apply step must load the stored records, capture a fresh snapshot, recheck owner identity and recent per-setting approvals, create and verify a backup, and then perform a separately reviewed minimal-difference write with recovery handling.

## Verification

No Gradle tasks, tests, CI workflows, Paper runtime or client tests were run. Verification remains deferred until the owner's consolidated test pass.
