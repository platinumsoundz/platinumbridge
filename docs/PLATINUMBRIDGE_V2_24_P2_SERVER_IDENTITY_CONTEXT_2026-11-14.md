# V2-24 P2 — Standalone server identity context

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added a `ServerIdentityProvider` contract for canonical server identity and proxy-connected status.
- Added `LocalServerIdentityProvider` as the standalone fallback; it always reports no proxy transport.
- Added `NetworkIdentityService` to expose the server identity and server-scoped network-player identity.
- Added `core.network.server-id`, defaulting to `standalone`; no unused proxy-enable switch was exposed before an adapter exists.
- Initialized the service during plugin bootstrap and exposed it through the Platinum plugin API surface.
- Invalid configured server IDs fail safely to the standalone identity rather than preventing the plugin from loading.
- Added tests for canonical server IDs, server-scoped player IDs, no-proxy fallback and invalid provider identities.

## Boundaries

- This is an identity foundation, not multi-server support.
- No proxy API, plugin-message channel, player transfer, shared profile store, shared economy, party/guild synchronization or distributed transaction protocol was added. Proxy presence is explicitly separate from durable cross-server transport readiness.
- `crossServerTransportAvailable()` remains false with the local provider.
- Existing single-server YAML stores remain authoritative and unchanged.

## Owner decisions still required

- Select the first proxy target (Velocity, BungeeCord-compatible or remain adapter-only).
- Select a durable shared-state strategy before cross-server profiles, currency or group state can be synchronized.
- Any external database/service or operating cost requires separate approval.

## Verification

Tests authored but not run. No Gradle build, compilation, test execution, CI, JAR, Paper runtime, proxy, external service, MineKeep/live-server, deployment, merge or release operation was performed.
