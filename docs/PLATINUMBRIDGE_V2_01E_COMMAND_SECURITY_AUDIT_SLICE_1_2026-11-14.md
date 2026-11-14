# V2-01E — Command authorization and administrative mutation audit (slice 1)

**Date:** 2026-11-14  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`  
**Starting commit:** `b0eec1d293426b79d17d99c2f6fef7b05ed5614f`  
**Scope:** focused command-route security review and source hardening  
**Status:** two command-path gaps addressed; broader command matrix remains open.

## Reviewed routes

Static review covered the following command families and their current boundaries:

- `/grave` and `/tombstones`: personal list/open routes are player-only and ownership/public-access policy is delegated to the tombstone service; interrupted-claim review requires `admin.tombstones.review`.
- `/population`: create/spawn require `population.spawn`; read-only status requires `population.debug`. Creation is player-only and uses the module's safe-home/spawn pipeline.
- `/platinum onboarding`: self-service player profile progress; no staff permission.
- `/platinum profile export`: exports the invoking player's own profile. Import is staff-only via `admin.progression.manage`, same-UUID and unloaded-profile constraints are delegated to the profile service.
- `/platinum debug`: console-first read-only diagnostics; player use requires `developer.diagnostics`.
- `/platinum moderate`: player-only, community/moderation-module gated, with separate warn/mute/kick/tempban capabilities. Admin panel capability intentionally acts as the administrator override.
- `/platinum survival`: status/water/shelter are player read-only routes; supply issuance is staff-only via `admin.survival.manage`.
- `/platinum event`: nearby/status/claim are player routes; event administration requires `admin.events.manage`.
- `/platinum economy`: journal analytics/reconciliation view requires `admin.economy.reconcile` and records an audit event.
- `/platinum market analytics|reconcile`: staff-only via `admin.marketplace.manage`; player listing routes remain in-game and require the marketplace module to be enabled.
- `/platinum config`: all operations require `admin.config`; preview is read-only and reload is validated.
- `/platinum plugins`: read-only plugin inventory requires `admin.plugins.inspect`.

This is a focused route sample, not a complete handler-by-handler inventory of the 3,549-line command router.

## Gaps found and changes made

### 1. Medical supply issuance lacked a success audit event

The privileged `/platinum survival give` route already checked `admin.survival.manage`, validated the online target, used an allowlisted medical item ID and bounded the amount to 1–64. It did not record the successful inventory mutation.

**Changed:** after issuing the item, the command now records `admin.survival.supply_issue` with actor, target UUID, stable item ID and amount. If audit recording is unavailable or rejected, the completed grant is not replayed or rolled back; a server warning records the audit failure.

The route now also checks that the Survival module exists and is ENABLED before creating or issuing the item. If unavailable, it exits before changing inventory.

### 2. Denied moderation capability checks were not audited

The moderation-specific capability helper denied unauthorized requests but did not record the denial, unlike the shared `requireCapability` helper.

**Changed:** denied moderation capability checks now attempt to record the same `permission.denied` audit event. Audit queue rejection is logged; audit exceptions are reported through diagnostics when available. The authorization result remains deny-by-default.

## Remaining command audit

The remaining work includes a complete command/subcommand-to-capability matrix, successful mutation audit review, console/player policy, service-layer ownership checks, confirmation and idempotency review, module/feature readiness and world/provider ownership. Menu slot routing and Java/Bedrock interaction parity remain separate acceptance work.

## Verification boundary

Source changes and documentation only. No tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations were performed. The changes are unverified until the separately authorized verification stage.
