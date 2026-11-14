# V2-24 P1 — Proxy and multi-server boundary audit

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Focused source audit complete; proxy transport and cross-server persistence remain open.

## Findings

- The typed `IdentityKey` contract already distinguishes `SERVER` and `NETWORK_PLAYER` identities and canonicalizes a network player as server ID plus player UUID.
- This is an identity foundation only. It does not identify the connected proxy/server at runtime, transfer a player, synchronize a profile, or reconcile cross-server state.
- The current Gradle dependency set compiles against Paper and contains test-only JUnit/MockBukkit dependencies; no Velocity or BungeeCord API is declared.
- The plugin descriptor does not declare a proxy adapter or proxy-specific soft dependency.
- Existing YAML-backed profile, economy, community and transaction stores remain local to one plugin data folder. A typed server ID does not make these stores shared or safe for concurrent multi-server writes.
- No cross-server currency, party, guild, event, leaderboard, messaging or moderation transport is established by the inspected source.

## Recommended dependency order

1. Define an adapter-neutral `ServerIdentityProvider` and `ProxyTransport` contract with a deterministic single-server fallback.
2. Add a read-only connection/route diagnostic before enabling transfers.
3. Choose one supported proxy protocol and implement it as an optional adapter, not a core dependency.
4. Define authoritative shared storage and idempotent transfer receipts before synchronizing profiles, currency or group state.
5. Add transfer recovery, duplicate-session policy, moderation/audit propagation and offline fallback.
6. Keep proxy features disabled when the adapter or shared backend is unavailable.

## Owner decisions required before live network integration

- Choose the first supported proxy target (Velocity, BungeeCord-compatible, or adapter-only until a target is selected).
- Choose the shared-state strategy. Plugin messaging alone is not a durable shared database and must not be treated as one.
- Approve any external service, database, hosting or operational cost separately. Single-server PlatinumBridge must continue working without proxy infrastructure.

## Verification

This is a source boundary audit only. No proxy dependency, network connection, shared database, external service or server transfer was added or tested. No build, tests, CI, JAR, Paper runtime, MineKeep/live-server, deployment, merge or release operation was performed.
