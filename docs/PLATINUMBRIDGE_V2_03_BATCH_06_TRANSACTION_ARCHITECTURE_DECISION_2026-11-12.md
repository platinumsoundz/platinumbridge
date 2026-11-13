# V2-03C5 — Transaction Architecture Decision and Phase Exit

**Date:** 2026-11-12  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Decision:** Keep recovery store-specific; do not introduce a global transaction coordinator

## Decision

A single generic coordinator is not justified by the current codebase. The audited operations cross fundamentally different authorities:

- economy journal/provider owns money movement;
- marketplace/shop ledgers own listings, order intent and parcel receipts;
- player inventory/PDC/player save owns item presence and delivery markers;
- trade escrow owns item-for-item transfer;
- profile storage owns Platinum XP and claim markers;
- Forge combines profile, inventory, economy and audit;
- property storage owns claims and furniture state.

None of these stores can participate in one true atomic commit. A generic manager could falsely imply that they can, obscure each store's recovery evidence, or introduce a new persistence dependency.

## Shared contracts retained

Use shared primitives where they genuinely remove ambiguity:
- `IdentityKey` for typed cross-domain identity.
- `TransactionId` for namespaced, deterministic/retryable operation identity.
- `SchemaMigration` / `YamlSchemaMigrationChain` for explicit in-memory schema transforms.
- Existing store-specific durable state machines and exact provider receipt checks.

Use a common vocabulary in documentation and diagnostics, but let each domain keep its own persisted states and recovery handler. Never force an enum migration merely to make names look consistent.

## Required safety rules

1. Persist operation intent before irreversible effects.
2. Reuse the same operation ID for every retry of the same intent.
3. Query the authoritative store for evidence of committed effects.
4. Treat compensation/refund as a new operation that can independently fail.
5. Keep ambiguous operations pending or in manual review; do not blindly repeat payment or item delivery.
6. Keep recovery bounded, observable and safe when an external provider cannot confirm transaction history.
7. Preserve existing wire IDs and file formats unless a separate compatibility migration is designed and tested.

## Phase exit

V2-03 source contracts now include typed identity, reusable schema migration, typed transaction identity, selected call-site adoption and documented store-specific recovery boundaries. Shop recovery tests have been authored; Marketplace ledger recovery tests already exist. Full Java25/Paper26.1.2 test execution and service-level fault injection remain verification work.

**V2-03 status:** source design/implementation complete; verification pending. Next: V2-04 shared permissions, events, API and configuration.


## V2-03D follow-up (2026-11-13)

The store-specific recovery acceptance matrix is recorded in [V2-03D Store Recovery Acceptance](PLATINUMBRIDGE_V2_03_BATCH_D_STORE_RECOVERY_ACCEPTANCE_2026-11-13.md). Forge refund identity now uses a deterministic typed `forge-refund` TransactionId and has authored source tests. The durable Forge compensation journal and Guild Bank caller-intent receipt remain explicit implementation gaps; no global coordinator is introduced. Tests/build/runtime verification remain pending.
