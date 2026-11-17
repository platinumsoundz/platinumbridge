# V2-03G — Read-only transaction recovery inspection

**Date:** 2026-11-14  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`  
**Scope:** staff visibility into unresolved Forge and Guild Bank transactions  
**Status:** source implementation complete; verification pending.

## Delivered

Added `/platinum recovery [all|forge|guildbank]`, gated by `admin.panel`.

The command provides a read-only view of:
- Forge PREPARED, DEBITED, COMMITTING, COMPENSATION_PENDING and MANUAL_REVIEW operations, including operation ID, player UUID, upgrade ID and amount.
- Guild Bank PROCESSING and MANUAL_REVIEW requests, including request ID, member UUID, guild UUID, action and amount.
- Journal-unavailable states, explicitly reported rather than shown as an empty queue.
- Exact original-debit and deterministic-refund receipts for Forge, and exact sender/recipient/amount/request receipts for Guild Bank. Unsupported providers and failed receipt lookups are shown distinctly.

Successful views are recorded in the audit log. The command cannot retry, refund, clear, mark complete or otherwise mutate a transaction.

## Safety boundary

Manual reconciliation remains a human-reviewed operation. Staff must compare the native economy receipt with the relevant player inventory/profile or guild account state before any compensation is approved. No automated refund or retry command is exposed in this batch.

## Verification boundary

V2-03H adds exact read-only economy receipt evidence to the queue. Source and documentation only. No tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations were performed.
