# CORE-09 — Read-Only Server Profile Preview and First-Run Setup

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source preview/approval/transaction foundation complete; profile scope and runtime acceptance pending.

## Current first-run and profile flow

The current setup surface is command-led and intentionally read-only until the owner separately approves each effective change:

1. `/platinum setup owner` checks the configured owner identity.
2. `/platinum setup preview <profile> [spawn-mode] [respawn-mode]` captures the current settings, builds a deterministic plan and validates the spawn proposal.
3. Preview output shows the current snapshot fingerprint, preview fingerprint, each current/proposed value and whether separate approval is required.
4. `/platinum setup approve <profile> <spawn-mode> <respawn-mode> <setting-path>` records one approval for one effective setting, bound to the exact preview, exact current snapshot and owner identity.
5. Approvals expire after 15 minutes. Future-dated, expired, wrong-owner, wrong-plan and stale-snapshot approvals do not count.
6. `/platinum setup review` is read-only and reports blockers.
7. `/platinum setup apply` proceeds only when every effective change has its own valid owner approval and the final execution gate passes.
8. Apply uses the durable transaction journal, config backup/fingerprint, narrow config allowlist, post-save verification and rollback/recovery workflow. Ambiguous recovery blocks another apply.

The supported setup profile labels are Survival, RPG, Town & Community, Mini-Games and Custom. At this stage, profile labels are descriptive plan metadata; the explicit supported setting changes are the spawn mode and respawn mode. The builder does not silently infer a broad set of settings from a profile name.

## Safety properties

- Preview does not save or apply configuration.
- Approval is per-setting, not one blanket approval for the whole profile.
- Approval is bound to the owner ID, plan fingerprint and latest configuration snapshot.
- The apply preflight re-captures current config and revalidates spawn constraints.
- Only explicitly supported config paths can be proposed.
- Protected reload runs on the Paper primary thread and only accepts the exact setup allowlist.
- Transaction journal stores phase, fingerprints and verified backup evidence.
- Startup inspects an interrupted journal and blocks a new apply when recovery is ambiguous.
- Recovery never silently overwrites a changed config file; it requires the recorded hashes and owner review.
- Approval-store reads and writes now reject symbolic-link parent paths and non-regular files; writes already require forced temp data and atomic replacement.

## Current limitations

- The command-led preview is functional but not yet a polished in-game first-run wizard.
- Profile labels do not yet define broad profile-specific settings. Any expansion must add explicit, individually reviewable proposal paths and safe defaults rather than infer a bulk configuration.
- The current preview has only the supported spawn/respawn setting allowlist.
- No runtime apply has been performed or verified in this work session.

## CORE-09 exit status

**Read-only preview, per-setting owner approval, readiness gate, durable apply journal and recovery foundation are present and source-reviewed.** Approval-store path validation was hardened in this pass and a symlink-parent test was authored. First-run wizard polish and additional profile settings remain future source scope; runtime/restart/rollback acceptance is pending. No tests/builds/server changes were performed.
