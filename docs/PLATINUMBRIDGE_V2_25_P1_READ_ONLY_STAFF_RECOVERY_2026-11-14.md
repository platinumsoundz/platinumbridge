# V2-25 P1 — Read-only staff recovery and stewardship inspection

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source inspection tools present; verification pending.

## Delivered across the current source slices

- `/platinum recovery [all|forge|guildbank]` is gated by the `admin.panel` capability.
- The recovery view reports unresolved Forge and Guild Bank operation IDs, ownership, amounts and states.
- Unavailable/corrupt recovery journals are reported explicitly rather than presented as empty queues.
- The recovery command is read-only: it cannot retry, refund, clear, complete or mutate a transaction.
- `/platinum dragon status [world-uuid]` is gated by `admin.panel`, reads only the opt-in Dragon Stewardship ledger and records a successful inspection in the audit log.
- Recovery and stewardship commands do not rely on menu visibility as an authorization boundary.

## Remaining V2-25 scope

- Staff-approved, audited reconciliation actions with exact before/after evidence and explicit confirmation.
- Backup/restore and rollback orchestration with dry-run preview and bounded retention.
- Maintenance mode, emergency shutdown, resource/performance monitoring and anti-exploit reports.
- Permission audit of every sensitive command, menu action and service mutation.
- Disposable Paper acceptance of all recovery and staff inspection flows.

## Verification boundary

Source and documentation review only. Tests/builds/CI/runtime/JAR/deployment/merge/release were not run.
