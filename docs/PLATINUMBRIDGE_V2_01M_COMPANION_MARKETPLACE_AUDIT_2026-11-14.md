# V2-01M — Companion marketplace post-commit audit

**Date:** 2026-11-14  
**Branch:** feature/standalone-core  
**Status:** Source implemented; verification pending.

## Delivered

- Companion marketplace purchase journal transitions to GRANTED now emit a post-commit audit with purchase ID, owner, catalogue ID and price.
- Successful recovery that detects an already-granted profile marker emits a separate recovery audit.
- Unresolved purchases moved to REVIEW_REQUIRED emit an audit status transition after the journal write.
- Successful refunds of unresolved purchases emit a refund audit with purchase ID, catalogue ID, amount and refund transaction ID.
- AdventureModule wires the domain service to the shared PostCommitAudit boundary.
- Existing two-argument service construction remains compatible for tests/other callers; the default audit callback is a no-op.
- Audit writer failures cannot change purchase, grant, refund or recovery results.

## Safety

- The purchase journal and profile purchase marker remain authoritative.
- No refund is retried because an audit failed.
- Audit is emitted after the journal/profile state transition, not before.
- No companion acquisition source, ownership limit, price, currency or recovery policy was changed.

## Verification

No CompanionMarketplaceService transaction integration test was added; existing roster/history tests remain. All tests are authored but not run. No Gradle build, compilation, test execution, CI, JAR, Paper runtime, companion purchase/refund, MineKeep/live-server, deployment, merge or release operation was performed.

## Remaining V2-01 work

Full Marketplace/Economy/Shop/Property/Trade/Companion/Quest mutation route parity, service-level audit integration tests, NPC/sign/menu command parity, module/feature/world ownership checks and runtime storage/concurrency acceptance remain open.
