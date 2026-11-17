# PlatinumBridge V2-08 B34 — owner setup onboarding (2026-11-13)

Working branch: work/batch-14-and-source-backlog-2026-11-12

## Welcome

The server setup tools are being developed to help the Owner review proposed spawn and respawn configuration changes safely. The current stage is deliberately **review and approval only**. It is not yet a tool for applying changes to the live server.

This guide is for the server Owner. It explains what the current screens/commands mean, what an approval does, and where to stop.

## The setup journey today

### 1. Check owner identity

The setup owner check compares the authenticated in-game player's UUID with the explicitly configured setup-owner UUID.

- A matching UUID confirms that the configured owner identity is present for this check.
- An operator role, OP status, player name, nickname or console identity does not replace that UUID match.
- If the owner UUID is missing, malformed or does not match, stop. Do not try to work around the check by changing permissions.

The identity check does not itself approve or apply a setting.

### 2. Preview a proposal

The read-only preview presents a proposed setup plan and the current values for the supported allowlisted settings.

Read the proposal as a comparison, not as an instruction:

- **Current value** is what the captured configuration currently says.
- **Proposed value** is what the selected proposal would change it to.
- **Reason** explains why the proposal includes that setting.
- **Validation/blocker** identifies whether the proposal is acceptable for the checks currently implemented.
- **Plan and snapshot fingerprints** identify the exact proposal and configuration state being reviewed.

A profile is descriptive input. It does not mean every module or unrelated setting should be changed automatically. No-op settings do not need approval.

### 3. Approve individual changes

The approval workflow is intentionally one setting at a time. An approval records the configured owner identity, setting path, exact plan fingerprint, exact snapshot fingerprint and approval time.

Before approving, check that:

1. the current value is the one you expect;
2. the proposed value is the one you intend;
3. the reason and validation result make sense;
4. the plan and snapshot are the exact versions you have reviewed.

Approvals are time-limited (15 minutes) and bound to the exact plan and snapshot. If the plan changes, the configuration changes, or an approval expires, review again and provide fresh approval evidence. An approval for one setting does not approve other settings.

**Approval is not an apply command.** It stores evidence that you approved a specific proposed change. It does not save configuration, reload modules, restore a backup or change the live server.

### 4. Review approval evidence

The read-only approval listing/review path helps show which individual changes have matching approval evidence and whether the current plan is ready according to the implemented checks.

A readiness result is not a promise that the whole production transaction can safely run. It only reports the checks that the current readiness components perform.

## Where to stop

**Stop after preview, approval and review. There is currently no supported /platinum setup apply command.**

Do not:
- invent an apply command or use an undocumented command;
- edit the live configuration manually to imitate the missing apply workflow;
- assume that all approvals together make a transaction executable;
- treat a ready preflight as proof that module reload, rollback, restart recovery and audit orchestration are complete;
- ask an operator to bypass a failed owner, approval, capture or backup check.

The apply command remains intentionally unavailable until production parsing/serialization, durable transaction journaling, startup recovery, module-safe reload/rollback and one complete orchestrator are implemented and reviewed.

## What the safety building blocks mean

The development branch contains separate foundations for exact-byte capture, backup integrity checks, isolated candidate preparation, final preflight, atomic file replacement, post-save verification, guarded rollback and terminal audit outcomes.

These are not yet one complete owner-facing operation. Some rely on callbacks that are not wired to production module lifecycles. The transaction coordinator is in memory; there is no durable journal or automatic restart recovery. A matching configuration snapshot does not prove that every module's runtime state has refreshed.

The current backup store keeps at most ten backups and is not aware of unresolved transactions. Do not assume it can pin the backup needed by a future interrupted transaction.

## If something looks wrong

| Situation | Owner action |
|---|---|
| Owner identity does not match | Stop; ask the project maintainer to verify the configured owner UUID through the approved process |
| Proposed setting is unexpected | Do not approve it; request a fresh review |
| Current config or plan changed | Discard the old review and approval evidence; capture/review the new state |
| Approval expired | Review the current proposal again and re-approve only intended settings |
| Backup is missing or fails verification | Do not restore or substitute another backup; preserve evidence and request manual review |
| External edit is detected | Preserve the external change; do not overwrite or retry |
| Reload/runtime check fails | Treat the state as unresolved; do not claim full recovery or repeat operations blindly |
| Audit append fails | The transaction result and audit result are separate; preserve details for reconciliation |
| Server restarts during a suspected setup operation | Do not guess the transaction phase or restore the newest backup; preserve files/logs and request manual review |

For detailed incident steps, use the [B33 operator guide](PLATINUMBRIDGE_V2_08_BATCH_B33_OPERATOR_GUIDE_2026-11-13.md).

## Owner approval checklist

Before approving any individual setting, confirm:

- [ ] I am signed in as the configured setup owner.
- [ ] I understand the current and proposed values.
- [ ] I understand why this setting is included.
- [ ] The plan and snapshot are the exact versions I reviewed.
- [ ] I intend to approve this one setting.
- [ ] I understand that approval does not apply or save the change.

If any item is unclear, do not approve yet.

## Current status and expectations

This onboarding document describes the current source design, not a verified live-server feature. The current work has not been built or tested in this source-only phase. The Owner will perform consolidated verification later.

The next engineering work must continue closing the missing production transaction and recovery requirements. Until those gates are satisfied, setup remains preview/review/approval only.

## B34 outcome

- Added an owner-facing explanation of identity checking, preview interpretation, individual approvals, expiry and readiness review.
- Made the stop point explicit: no supported apply command exists, and approvals do not mutate live configuration.
- Added practical guidance for unexpected proposals and recovery/audit incidents.
- No production source, permissions, configuration, live server or command behaviour changed.
- No tests/build/Gradle/CI/Paper runtime/client test, merge, release, deployment or live-server action was performed.

## Next

B35 — player onboarding: explain the player-facing arrival/spawn experience and what players should expect, without exposing owner-only setup or approval controls.
