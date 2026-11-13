# PlatinumBridge V2-08 B41 — final source/readiness audit and roadmap reconciliation

**Date:** 2026-11-13  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Scope:** final read-only review of V2-08 B21–B40 and reconciliation of the V2-08/V2 master roadmap.

## 1. Outcome

<badge>Source audit complete</badge>

**B41 is complete as a documentation and readiness-audit batch.** The V2-08 protected setup source sequence B21–B40 is now connected and documented; B41 closes the audit/reconciliation work. The current V2-08 source batch series is **B21–B41, 21/21 batches complete**.

This is **not** a claim that the plugin is built, tested, operationally verified or release-ready. No Gradle/build/test/CI/Paper runtime/Java or Bedrock client checks were run. No live configuration, permissions, player data, world or server state was changed. No merge, release or deployment was performed.

## 2. B29/B40 execution acceptance review

| Required capability | Source result | Remaining verification |
|---|---|---|
| Exact-byte production parser | Implemented by `ServerSetupYamlCodec`; strict UTF-8, bounded input, exact supplied bytes, schema validation | Run codec tests and verify against real server config |
| Isolated candidate serializer | Implemented; reparses candidate and checks exact expected allowlisted snapshot; operator comments are parsed for preservation | Run round-trip tests against representative operator config |
| Capture-bound verified backup | Executor creates backup from exact capture and independently compares bytes/digest | Test backup corruption, filesystem permissions and restart recovery |
| Durable versioned transaction journal | Implemented with atomic replacement, forced staged bytes, immutable transaction evidence, legal phase transitions and audit-reconciliation marker | Run crash/restart tests at every phase; parent-directory durability remains a hardening item |
| Startup recovery classification | Implemented; compares live digest, verifies required backup evidence, refuses ambiguity and never auto-restores | Test missing/corrupt/mismatched journal and backup on disposable Paper |
| Settings-safe reload | Implemented only for the current spawn setup allowlist; primary-thread check, changed-path allowlist, persisted snapshot and active runtime snapshot comparison | Runtime-test all supported settings; do not generalize to unrelated modules |
| Live configured-spawn safety | Read-only check for loaded world/chunk, border, height, floor, clearance and hazards; no forced chunk loads | Paper world tests, unload/restart and Java/Bedrock player journey |
| One transaction orchestrator | Implemented: owner, individual approvals, capture, backup, final gate, serialization, atomic save, verification, guarded rollback, journal and audit | Exercise every failure window and concurrency case |
| Exact-byte rollback | Only restores if live bytes still match the failed candidate; verifies restored file and runtime | Test rollback and external-edit refusal on disposable server |
| Audit reconciliation | Terminal outcomes distinguish applied, rolled back, failed, recovery failed and audit pending; journal marker gates closure | Test disk-full, append failure, duplicate reconciliation and restart |
| Owner command | Configured-owner-only `/platinum setup apply`; read-only `/platinum setup journal` | Verify owner mismatch, stale approval, permissions and user-facing messages in Paper |
| Fail-closed outcomes | No-op, invalid source, stale approval, invalid candidate, missing backup, unresolved journal, unsafe spawn or out-of-allowlist reload refuses; ambiguous post-write outcomes block further apply | Test each refusal path and confirm no config write |

## 3. V2-08 source batch reconciliation

| Batch range | Result |
|---|---|
| B21–B28 | Transaction contract, capture, isolated writer, final gate, durable save, post-save verification, rollback and audit primitives are implemented; test sources authored |
| B29–B30 | Owner execution blocker and system-level safety review documented; the original B29 review is a historical decision record |
| B31–B32 | Integration and recovery test sources authored; not run |
| B33–B35 | Operator, owner and player onboarding documentation completed |
| B36–B39 | Permission/player experience review, final readiness review, defensive category routing and focused routing tests completed in source |
| B40 | Protected transaction executor, exact-byte codec, safe reload, journal/startup classification, live spawn check, apply command and audit closure implemented |
| B41 | Final source/readiness audit and roadmap reconciliation completed |

B29's original review said the apply command was blocked. That was correct at the time. B40 later implemented the missing source integration; the historical review remains in the repository as the record of that earlier decision.

## 4. Remaining hardening — explicitly not claimed complete

B30 identified several broader operational-hardening concerns. B40 did not silently claim to solve them. They remain tracked for the V2 operations/release phases:

1. **Audit integrity and concurrency:** the local audit history is bounded and does not yet have a tamper-evident hash chain or cross-process append lock. Transaction identity is still represented in the audit detail rather than a dedicated structured field.
2. **Filesystem durability:** staged file contents are forced before atomic replacement, but parent-directory metadata is not explicitly synced after rename on every platform.
3. **Backup retention:** retention is bounded and not explicitly transaction-pinned. An unresolved journal blocks another apply, but a formal retention lease/archive policy remains desirable before production use.
4. **Crash-left temporary files:** startup classifies the journal but does not automatically delete or repair arbitrary stale temporary files. Unknown files must not be guessed at or removed.
5. **External writers:** the sibling lock coordinates cooperating PlatinumBridge writers only. External editors/processes that ignore it can still cause a manual-review outcome; exact byte re-capture prevents blind overwrite.
6. **Manual recovery workflow:** ambiguous or recovery-failed states require an operator to inspect the journal, backup and current config. The source includes read-only journal inspection, not an automatic recovery wizard.
7. **Operational evidence:** all source tests remain unrun; no Paper, Java or Bedrock acceptance evidence exists.

These items belong in the V2-25 operations/security and V2-27 release-engineering work. They remain release-readiness blockers where applicable; B41 does not waive them.

## 5. Current command and configuration boundary

- `/platinum setup apply <profile> <spawn-mode> <respawn-mode>` is present in source and requires the configured owner UUID plus valid individual approvals.
- `/platinum setup journal` is read-only and owner-only.
- The executable reload allowlist remains deliberately narrow: spawn mode, respawn mode and configured spawn-location values.
- The setup command is not a universal module hot-reload command and does not apply arbitrary server presets.
- Do not use the apply command on the live MineKeep server until the Owner's consolidated verification pass has succeeded.

## 6. Verification handover

The Owner's later consolidated pass must include:

- Java 25 / Paper API 26.1.2 Gradle clean test/build.
- All existing and newly authored unit tests.
- Descriptor/JAR inspection and artifact checksum.
- Disposable Paper server startup, shutdown, restart and config migration.
- Setup preview, individual approval expiry, owner mismatch, stale-source and invalid-candidate refusal.
- Apply success, persisted/runtime verification, exact rollback, external-edit refusal and audit-pending paths.
- Journal restart classification after every durable phase, plus corrupt/missing journal and backup cases.
- Spawn mode/respawn behaviour, unloaded world/chunk, border, floor/hazard and rollback tests.
- Java and Bedrock menu, inventory interaction, permissions, touch layout and message readability.
- No live-server test until the disposable-server gate passes and the Owner explicitly authorises deployment.

## 7. Next roadmap

The protected setup sequence is closed in source. The next development roadmap is the already Owner-approved universal V2 plan, rebaselined in [Post-setup V2 upgrade roadmap](PLATINUMBRIDGE_V2_POST_SETUP_UPGRADE_ROADMAP_2026-11-13.md).

**Next planned source batch: V2-02C2 — server-profile preset model and read-only preset preview.** This begins the wider feature-upgrade work; it does not enable a preset or change server configuration.
