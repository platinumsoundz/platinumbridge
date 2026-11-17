# B39 — focused category-routing tests (2026-11-13)

## Scope
Extract the B38 category-entry availability decisions into a small pure helper so the rules can be tested without constructing Bukkit inventories or a running Paper server.

## Changes
- Added `CategoryMenuAvailability`, with explicit category types and an immutable state input for current module, configuration, trading and permission state.
- Rewired `PlatinumMenu.categoryEntryUnavailableReason` to adapt live plugin/player state into the pure helper. The actual click routing and destination-level checks remain unchanged.
- Added `CategoryMenuAvailabilityTest` covering all guarded category slots in the available state, disabled player/progression modules, both spawn gates, trading blocker propagation, economy dependencies, VIP/developer permission gates, unrelated slots and invalid inputs.
- Confirmed the developer capability identifiers against the central capability registry: `developer.tools`, `admin.panel` and `developer.diagnostics` are registered.

## Verification boundary
- Source and test files were written to the existing work branch and fetched again for content/SHA verification.
- Tests are authored only and have **not** been run. No Gradle/build/test/CI/Paper runtime/Java or Bedrock client checks were performed.
- No permissions, plugin descriptor, configuration, player data or live server were changed. No merge, release or deployment was performed.

## B29 remains separate
B39 closes the B38 routing-test source task. It does not unblock the Server Setup owner execution command. The B29 production transaction lifecycle still needs exact-byte production parser/serializer adapters, durable write-ahead journaling and startup reconciliation, settings-owner-safe reload handling, one orchestrator for apply/rollback/audit, and clear audit-pending/recovery outcomes. Keep `/platinum setup apply` unavailable until those are implemented and verified.

## Commits
- PlatinumMenu adapter: `ace93b287bf67d2cc8312251e4efd3e97ec2ae6b`
- Pure availability helper: `95f3f47a2b8150bdf7161f94652b018e96d7413e`
- Focused tests: `af3e4bf4685e95d3cc87407bd89c9615c89dd792`
