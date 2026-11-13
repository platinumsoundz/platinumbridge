# PlatinumBridge V2-08 B28 — terminal transaction audit integration

Date: 2026-11-13  
Branch: `work/batch-14-and-source-backlog-2026-11-12`

## Delivered

- Extended `ServerSetupAuditStore.Outcome` with `RECOVERY_FAILED`, preserving existing outcome names and the version-1 binary record layout.
- Added `ServerSetupTransactionAuditor` to translate terminal transaction state into a bounded immutable audit record.
- Terminal mapping:
  - `VERIFIED` → `APPLIED`
  - `ROLLED_BACK` → `ROLLED_BACK`
  - `FAILED` → `FAILED`
  - `RECOVERY_FAILED` → `RECOVERY_FAILED`
- Records include owner, plan fingerprint, original snapshot fingerprint, backup filename, transaction UUID, terminal phase, backup digest and state detail.
- Non-terminal states are rejected by the terminal-record adapter.
- Added `appendTerminal`; audit persistence errors propagate to the caller and must not be treated as successful transaction completion.
- Added four source tests for terminal outcome mapping, rejection of non-terminal states, evidence preservation and append/read-back.

## Important integration boundary

This batch provides the transaction-to-audit adapter, not automatic lifecycle wiring. The future owner execution workflow must call it at every terminal state and surface audit persistence failure. In particular, an audit write failure must not hide or downgrade a `RECOVERY_FAILED` state.

The existing store is bounded local history, not cryptographically tamper-proof or an external immutable ledger. Its append operation uses atomic replacement but is not a cross-process transaction coordinator.

The existing `PREPARED` outcome remains available for a future explicit preparation event; B28's adapter intentionally records terminal states only. Transaction-state persistence and crash recovery across process restart remain separate concerns.

## Verification status

Tests are authored but not run, per the project testing hold. No Gradle task, build, CI, Paper runtime, Java/Bedrock client test, deployment, merge, release or live-server operation was performed.

## Next

B29: add the explicit owner execution command only after the command can orchestrate the full guarded path and the safe reload/recovery callbacks are concretely available. It must fail closed if those dependencies are not configured; no partial "save only" execution path.
