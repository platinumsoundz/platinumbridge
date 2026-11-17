# FND-04BK — Scope inheritance for plugin-bound convenience constructors — 2026-11-16

## Finding

A review of public convenience constructors found several first-party services whose one-argument plugin constructor still selected LIVE explicitly. A caller could therefore accidentally bypass the plugin's captured storage scope by using a convenience constructor rather than the explicit-scope overload.

## Changes

The following plugin-bound convenience constructors now inherit the scope captured by Platinum when the supplied plugin is a PlatinumBridge instance, while retaining LIVE compatibility for unrelated JavaPlugin implementations:

- PlayerProfileService(JavaPlugin)
- PlayerProfileStore(JavaPlugin)
- NativeEconomyProvider(JavaPlugin)
- PropertyService(Platinum)
- ShopService(Platinum)
- ForgeTransactionService(Platinum)
- BossStewardshipLedger(JavaPlugin, bossId)

The package-level ModuleContext convenience constructors now inherit the plugin scope too. Its event-registration path no longer contains an unreachable fallback that could construct a LIVE-scoped diagnostic collector; the constructor guarantees a non-null collector whose scope matches the context.

Existing explicit-scope constructors remain authoritative. Path-only compatibility constructors cannot infer a plugin scope and continue to represent an explicitly chosen LIVE path; all first-party TEST-capable call sites must pass a captured scope.

## Detached configuration defaults

The Test Mode config snapshot now deep-copies the Bukkit defaults configuration instead of retaining the LIVE defaults object by reference. Nested sections, maps, lists, sets and primitive arrays are copied. The focused snapshot test now mutates the detached defaults and verifies the original defaults remain unchanged.

## Safety boundary

This is defense in depth for ordinary first-party constructor use, not a sandbox against third-party code that directly accesses plugin files or constructs low-level path-only stores. The external API/direct plugin caller boundary remains UNVERIFIED. No registry assessment was promoted, and the global ModuleRegistry TEST-scope activation rejection remains in place.

Tests were authored/updated but not run. No build, CI, JAR, Paper runtime, deployment, merge, release or MineKeep operation was performed.