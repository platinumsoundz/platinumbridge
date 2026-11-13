> **Historical safety review — implementation follow-up completed in B40/B41:** This review records the risks identified before the executor was wired. B40 implemented the missing source workflow and B41 reconciled remaining hardening into V2-25/V2-27. The residual limitations below remain valid where noted; do not treat this historical document as the current B29 blocker status.

# PlatinumBridge V2-08 B30 — transaction safety review (2026-11-13)

Working branch: `work/batch-14-and-source-backlog-2026-11-12`

## Decision

**B30 review completed. B29 remains blocked. Setup execution must remain disabled.**

B21–B28 provide separate safety primitives, but they do not yet constitute a crash-safe transaction service. B29 correctly withheld the owner apply command because production byte parsing/serialization, module-safe reload callbacks and full orchestration are missing. This B30 review adds explicit system-level failure analysis and acceptance criteria; it does not weaken any existing guard.

## Components reviewed

- B21 `ServerSetupTransactionCoordinator`: in-memory immutable state transitions and ordering constraints.
- B22 `ServerSetupConfigCapture`: bounded exact-byte capture, parser binding and source identity/metadata checks.
- B23 `ServerSetupConfigurationWriter`: approved allowlisted mutation of an isolated in-memory candidate.
- B24 `ServerSetupFinalExecutionGate`: owner, approval, exact capture and backup consistency checks.
- B25 `ServerSetupDurableConfigWriter`: staged exact candidate, sibling process lock for cooperating writers, mandatory atomic replacement and post-stage checks.
- B26 `ServerSetupPostSaveVerifier`: persisted-byte verification followed by supplied reload/runtime checks.
- B27 `ServerSetupRollbackRecovery`: exact backup restoration only if the live file still matches the failed save, followed by supplied reload/runtime checks.
- B28 `ServerSetupAuditStore` / `ServerSetupTransactionAuditor`: bounded local audit history and terminal outcome mapping.
- B29 command/lifecycle review: no production apply command or end-to-end transaction executor exists.

## Failure-window analysis

| Failure window | Current protection | Remaining requirement |
|---|---|---|
| Before capture / invalid owner | Owner identity and read-only planning checks exist | Orchestrator must refuse before creating a backup or touching config |
| Approval expires or plan changes | Readiness and final gate recheck individual approvals and fingerprints | Rebuild the exact plan from the byte-bound snapshot and repeat the final gate immediately before write |
| Capture races with file replacement | B22 checks identity, size, modification time and exact bytes | Keep fail-closed; document that metadata checks are not a universal filesystem lock |
| Backup creation or verification fails | Backup store validates payload digest and capture-bound creation | Retain backup evidence; do not proceed to preflight/write |
| Candidate contains unapproved values | B23 expected-result snapshot and B25 parser comparison | Production serializer/parser must operate only on supplied bytes/candidate; reject extra changes |
| Process crashes before atomic replacement | Temp file may remain; original config should remain intact | Startup recovery scanner must identify stale temp files safely, without guessing or deleting unknown files |
| Process crashes during/after atomic replacement | Atomic move reduces torn-file risk | There is no durable transaction journal. On restart, current state cannot reliably distinguish an interrupted setup transaction from an external edit |
| Persisted file fails verification | B26 reports recovery required | Orchestrator must attempt B27 only when the live file still exactly matches the failed save |
| Reload callback fails or only partly refreshes modules | B26 detects callback failure/runtime snapshot mismatch | Implement owning-module prepare/apply/rollback lifecycles and per-module runtime verification; a config snapshot alone does not prove cached services refreshed |
| Rollback sees external edits | B27 refuses to overwrite a file that no longer matches the failed save | Preserve external changes; mark recovery critical and provide explicit operator instructions, never retry automatically |
| Rollback file restores but reload/runtime check fails | B27 returns incomplete recovery | Durable journal and operator recovery path must retain original backup and transaction evidence |
| Audit append fails after apply/rollback | B28 propagates IOException | Distinguish transaction outcome from audit persistence outcome; preserve a recoverable pending-audit journal and never claim fully audited success |
| Two server processes or external editors write concurrently | B25/B27 sibling lock coordinates cooperating processes | Audit store also needs cross-process serialization; external writers ignoring the lock remain an explicit limitation |
| Audit file is truncated, replaced or tampered with | B28 detects malformed structure/digest-free schema errors only | Add integrity chaining or externally anchored evidence if tamper evidence is required; local file must not be described as immutable |
| Audit history reaches retention limit | B28 retains at most 1,000 recent records | Define archival/export policy before production use; retention must not erase unresolved transaction evidence |
| Server shuts down during setup | No end-to-end executor or durable journal | Execution should run on a controlled server-thread lifecycle and shutdown must not silently save/overwrite an in-flight setup candidate |

## Key design findings

### 1. The coordinator is not a durable journal

`ServerSetupTransactionCoordinator.State` is immutable and enforces valid in-memory transitions, but no transaction state is persisted between phases. The `PREPARED` audit outcome is not currently used as a durable write-ahead record. A process restart after the config atomic replacement but before reload verification/audit can leave an ambiguous result.

**Required:** a versioned, bounded, atomically persisted transaction journal written before the first mutation and updated at each durable boundary. It must include transaction UUID, owner, plan/snapshot fingerprints, original config digest, backup filename/digest, intended candidate digest, phase, timestamps and enough evidence to classify the current file after restart. Journal corruption or mismatch must stop automatic recovery and require operator review.

### 2. Atomic replacement is not a complete transaction

B25/B27 protect the config file replacement and force staged file bytes, but the workflow also changes in-memory runtime state and writes audit evidence. Atomic replacement of one file cannot atomically commit those other effects.

**Required:** an explicit recovery protocol with durable phase boundaries and idempotent restart classification. Do not claim all-or-nothing behavior across disk, runtime modules and audit history.

### 3. Runtime reload must be module-aware

A matching `ServerSetupSnapshot` verifies the selected settings representation, not every cached service, listener, scheduler, registry or module instance.

**Required:** each affected settings owner provides a safe prepare/apply/rollback callback and a post-apply health assertion. If any module cannot guarantee safe refresh and rollback, exclude its settings from executable setup.

### 4. Audit history is evidence, not an immutable ledger

The current local audit file is bounded to 1,000 records, rewrites the full record set on append, and does not have a cross-process lock or cryptographic integrity chain. The transaction UUID is currently embedded in detail text rather than a dedicated record field. The temporary file is synced before atomic replacement, but the parent directory is not explicitly synced after the rename.

**Required:** add a dedicated transaction ID field in a versioned format, cross-process append serialization, explicit retention/archive handling, and a documented durability/tamper model. If audit append fails, preserve pending audit evidence in the transaction journal for later reconciliation. Do not claim tamper-proof or immutable audit.

### 5. Filesystem locks have a defined boundary

The persistent sibling lock protects cooperating PlatinumBridge writers/recovery. It cannot stop arbitrary editors or processes that ignore it, nor does it provide a universal lock on all platforms/filesystems.

**Required:** preserve final source re-capture and exact-byte checks; on any mismatch, refuse replacement/restoration. Explain that external writes can still cause a manual recovery requirement.

## B29 unblock acceptance criteria

B29 must not be reopened for command wiring until every item below is satisfied:

1. A production parser reads only the exact supplied byte array and creates the same immutable setup snapshot used by planning.
2. A production serializer serializes only the isolated candidate and round-trips to the exact expected result snapshot.
3. The backup is created from the original capture, independently verified, transaction-bound and retained until the transaction and any pending audit are reconciled.
4. A durable versioned transaction journal is created before the first write and updated around every irreversible boundary.
5. Startup recovery can classify each nonterminal journal entry against the current config and backup without guessing; ambiguous or corrupted evidence stops for operator intervention.
6. The module-safe reload lifecycle covers every setting in the executable allowlist, including prepare/apply/rollback and runtime health verification on the correct Paper thread.
7. One orchestrator owns owner validation, approvals, capture, backup, final gate, candidate serialization, durable save, post-save verification, rollback, journal updates and audit.
8. Every failure before the write ends as a pre-write failure; every failure after write attempt either completes a verified rollback or ends in critical recovery failure.
9. Rollback never overwrites external changes and never retries automatically after a mismatch.
10. Terminal audit append is reconciled with the journal; an audit failure is separately visible and cannot be reported as an audited success.
11. The command reports applied, rolled back, pre-write failed, recovery failed, or audit pending distinctly. It must not use a generic success message.
12. Missing dependency, journal corruption, backup mismatch, stale approval, parser/serializer mismatch or unavailable reload callback causes refusal before the first write.

## Integration test acceptance criteria for B31–B32

Author tests (do not run them during the current source-only phase) for at least:

- crash/restart classification at every journal phase;
- crash immediately before and after atomic config replacement;
- malformed, missing, truncated and mismatched journal;
- expired approval and changed plan/source before final gate;
- backup corruption and backup retention during unresolved recovery;
- candidate serialization with extra/unapproved settings;
- module prepare/apply/rollback callback failure at each stage;
- persisted verification, reload failure and partial runtime refresh;
- rollback success, external-edit refusal, atomic-move unsupported and rollback reload failure;
- audit append failure, duplicate reconciliation and process-concurrent appends;
- unresolved transaction blocks a second apply;
- command refuses when any required production callback is absent.

Tests must use isolated temporary directories and fake module callbacks; no real server config or live server mutation.

## B30 outcome

- Reviewed B21–B29 as one transaction workflow.
- Documented failure windows, restart ambiguity, module reload limitations, audit-store limits, concurrency boundaries and operator recovery requirements.
- Defined B29 unblock acceptance criteria and B31/B32 integration/recovery test scenarios.
- No source code or live configuration was changed.
- B29 remains blocked; no executable setup command is enabled.
- No builds, tests, CI, Paper runtime, Java/Bedrock client tests, merge, release, deployment or live-server actions were performed.

## Next

B31 — author end-to-end integration test coverage against the required transaction contract, using isolated test fixtures and fake module callbacks. Tests remain unrun under the source-only restriction. Keep the apply command disabled.
