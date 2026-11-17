# FND-04X — Test Mode command control-plane boundary — 2026-11-16

## Scope

This batch adds a second-line command policy for a future isolated Test Mode. It does not create a Test Mode selector, change the registry activation barrier, or make any subsystem safe to run against test data.

## Command policy

`TestModeCommandPolicy` permits only:

- The safe `/setup catalogue [category] [page]` route.
- The nested `/setup wizard` route with `start`, `resume`, `status`, `profile`, `spawn`, `respawn`, `answer`, `preview` and `cancel` actions, using the exact argument counts required by the actual command handler.
The separate diagnostics roots are deliberately **not** permitted: their existing output includes module failure details and diagnostic messages that are not redacted for Test Mode. Only the safe setup catalogue is exposed.

The policy is applied at the start of `PlatinumCommand.onCommand`, before command-specific handlers, aliases, feedback, player status, economy, trading, marketplace, moderation, admin, tester, world or gameplay routes can execute. Both the direct `/setup` entry point and `/platinum setup ...` form are recognised. Unknown or malformed routes fail closed.

This is deliberately a small allow-list. It does not grant permission to use the permitted commands; existing owner identity and capability checks remain in force. The safe catalogue is read-only and its existing data-redaction rules remain unchanged.

## Tests

Added `TestModeCommandPolicyTest` for:
- Rejection of all separate diagnostic roots because their output is not redacted.
- Both direct `/setup` and `/platinum setup` command forms.
- Every nested wizard action and the safe catalogue route.
- Exact argument counts, blocked wizard help/apply and malformed catalogue input.
- Rejection of economy, gameplay, moderation, staff and UI routes.

Tests are authored but have not been run.

## Remaining bootstrap boundaries

The later FND-04AD through FND-04AQ batches have closed several of the original gaps:

- `MechanicsManager` now tracks its listener instances, rolls back partial registration and unregisters them at shutdown. It remains LIVE-only; handler cooldown/state and world/player effects are not isolated.
- `RewardsManager` now receives an explicit scope and rejects TEST before constructing its reward ledger/provider pipeline.
- `EventsRegister` is a compatibility no-op; the global events stage skips death, teleport and legacy event listener registration under TEST.
- `FeedbackCentre`, `PlayerQualityOfLife` and `PlatinumMenu` now own/cancel their pending tasks and are skipped by the TEST bootstrap.
- `PlatinumCommand` applies a strict nested setup-wizard allow-list to execution and tab completion. Atlas and the inventory listener are not registered under TEST.
- Bukkit service-provider registration of `PlatinumApi` is disabled under TEST. Direct access through the plugin instance and public getters remains a separate UNVERIFIED boundary.
- Legacy progression services, progression gameplay listeners, adaptive performance auditing and runtime health monitoring are LIVE-only.
- Diagnostic report files and setup wizard drafts now resolve under the captured session namespace. Server console/log output, shared configuration and external provider diagnostics are not isolated.

The central `TestModeIsolationRegistry` now includes explicit boundaries for diagnostics/health, setup drafts, command/tab-completion, external API/direct callers and shared server logs. All remain UNVERIFIED.

## Activation status

`ModuleRegistry` continues to reject every TEST storage scope with its unconditional activation barrier. The normal bootstrap still uses LIVE scope. No Test Mode owner switch, isolated runtime, player-data redirection, gameplay feature unlock, role change or mode transition was added.

This command policy is defence in depth only. It is not evidence that any data boundary is isolated and must not be used to weaken the registry barrier.

## Verification and operational limits

- Source changes committed to `feature/standalone-core` only.
- Focused tests added, not executed.
- No build, CI, JAR, Paper runtime, Bedrock acceptance or MineKeep verification.
- No merge, release, deployment, production configuration change or live-server operation.

## FND-04AP correction — 2026-11-16

A handler-level review corrected the earlier flat-command assumption. The actual handler expects `wizard` as a nested route; the policy now matches `/setup wizard ...` and `/platinum setup wizard ...`, includes the profile/spawn/respawn questionnaire steps, and rejects unexpected argument counts. The earlier test list above has been corrected to reflect the actual implementation. See `FND-04AP_TEST_MODE_SETUP_COMMAND_GRAMMAR_2026-11-16.md` for the focused correction record.


## FND-04AQ correction — tab completion — 2026-11-16

The command policy now governs tab completion as well as execution. Under TEST scope, `PlatinumCommand.onTabComplete` returns only the setup root, safe catalogue categories/pages and static owner wizard/questionnaire options. It bypasses the LIVE suggestion engine, so it does not query or expose online player names, tombstone IDs, moderation targets, diagnostic details, plugin inventory or other LIVE records. Focused tests were added but not run. See `FND-04AQ_TEST_MODE_TAB_COMPLETION_PRIVACY_2026-11-16.md`.
