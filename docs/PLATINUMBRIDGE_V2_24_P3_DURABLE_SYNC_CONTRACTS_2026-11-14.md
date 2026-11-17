# V2-24 P3 — Durable sync and transaction-authority contracts

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Adapter-neutral source contracts implemented; no concrete adapter selected.

## Delivered

- `NetworkStateEnvelope` carries a message ID, canonical origin server, aggregate type/ID, monotonic revision, schema version, bounded opaque payload and creation timestamp.
- `NetworkStateTransport` defines durable publish, oldest-first receive and acknowledgement after the owning domain store commits.
- The contract explicitly requires at-least-once delivery, message-ID deduplication and aggregate revision ordering.
- `NetworkTransactionAuthority` separates globally serialized transactions from message transport. A queue is not treated as proof of atomic cross-server economy transfers.
- `ServerIdentityProvider` can optionally expose these adapters.
- `NetworkIdentityService` reports cross-server readiness only when durable transport is explicitly available and ready; transaction readiness additionally requires an available transaction authority.
- The standalone provider remains local-only. Existing YAML and economy stores remain authoritative.

## Not enabled

- No Velocity, BungeeCord or other proxy adapter is implemented.
- No shared database, remote outbox/inbox, message consumer, profile replication, cross-server group state, shared treasury or global transaction implementation is active.
- No automatic cross-server reconciliation is claimed.

## Owner decisions before concrete implementation

1. Select the first proxy target (Velocity, BungeeCord-compatible, or remain adapter-only).
2. Select the durable shared-state store and its hosting/backup model.
3. Approve any paid infrastructure separately.
4. Define migration and authority rules for existing per-server YAML records and player balances.

## Verification

- Source tests cover envelope validation and transport/transaction readiness gates; they are not run.
- No build, compilation, CI, JAR, Paper/proxy runtime, deployment, merge or release was performed.
