# PlatinumBridge V2-08 B31 — transaction integration contract tests (2026-11-13)

Working branch: `work/batch-14-and-source-backlog-2026-11-12`

## Scope

B31 adds an isolated integration-contract test fixture that composes the existing B21–B28 primitives across representative transaction outcomes. Tests are authored only; they have not been run, compiled or verified by Gradle/CI.

Source:
- `src/test/java/com/platinum/core/setup/ServerSetupTransactionIntegrationTest.java`

## Scenarios authored

1. **Verified application path:** exact source capture, capture-bound backup, coordinator backup/preflight/write/reload progression, persisted-byte/runtime snapshot verification, terminal APPLIED audit record.
2. **Reload failure and successful rollback:** post-save verifier rejects reload, coordinator enters rollback, exact backup recovery restores the original bytes and runtime snapshot, terminal ROLLED_BACK audit record is appended.
3. **External edit during recovery:** an edit after the simulated failed save is preserved; rollback refuses to overwrite it; coordinator reaches RECOVERY_FAILED and the matching terminal audit outcome is recorded.
4. **Audit persistence failure:** a deliberately unusable audit target causes IOException to propagate after a pre-write FAILED terminal state; the test asserts that the transaction is not reclassified as success.

All fixtures use JUnit temporary directories and fake parser/reload/runtime callbacks. No real plugin configuration or server instance is accessed.

## Important test boundary

The test intentionally writes the candidate bytes directly to model the output of the independently tested durable-writer boundary. It does **not** invoke the complete production durable writer because there is no production transaction orchestrator yet. B25's dedicated tests continue to cover its atomic-save behavior. The integration fixture must not be described as proving the entire production apply path.

The tests also do not prove crash/restart recovery, durable journal reconciliation, module-specific Paper reload behavior, process-concurrent audit appends, or startup blocking for unresolved transactions. Those depend on components not yet implemented and remain B30/B32 follow-up requirements.

## B31 outcome

- Added four isolated transaction integration-contract tests for success, verified rollback, external-edit refusal/critical recovery failure, and audit persistence failure.
- No production execution command, transaction executor, durable journal or reload implementation was added.
- Tests are authored but **not run** under the source-only instruction.
- No build, Gradle task, CI, Paper runtime, Java/Bedrock client test, merge, release, deployment or live-server action was performed.

## Next

B32 — author recovery-focused tests for restart/journal classification and interrupted transaction boundaries once the durable journal contract exists. Until then, add explicit tests for the currently implemented recovery primitives and preserve the documented limitation that crash recovery is not yet implemented. Keep the owner apply command disabled.
