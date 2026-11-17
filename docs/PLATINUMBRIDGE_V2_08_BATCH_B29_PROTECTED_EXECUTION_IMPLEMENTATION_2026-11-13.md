> **Checkpoint clarification (2026-11-13):** This B29 note records the first source-integration checkpoint. The work was subsequently formalized as B40 (protected transaction executor) and B41 (final source/readiness audit). The earlier 39/39 count refers only to the original B1–B39 sequence; the current V2-08 source sequence is B21–B41, 21/21 complete.

# PlatinumBridge V2-08 B29 — protected owner execution implementation (2026-11-13)

Working branch: `work/batch-14-and-source-backlog-2026-11-12`

## Outcome

**B29 source implementation is complete.** The previously isolated setup transaction components are now connected through one configured-owner execution path. This closes the last outstanding source batch in the original 39-batch roadmap.

This is a source-completion checkpoint, **not a release certification**. No Gradle build, unit test, CI job, Paper runtime test, Java/Bedrock client test or live-server test was run. The owner must perform the consolidated verification pass before treating the workflow as operationally accepted.

## Production implementation

### Exact-byte YAML parser and candidate serializer
- Added `ServerSetupYamlCodec`.
- Decodes supplied bytes as strict UTF-8 and parses only those bytes; it does not reopen the live file.
- Rejects malformed YAML, malformed UTF-8, oversized files and schema-invalid values.
- Serializes only an isolated candidate created from the exact captured source bytes.
- Re-parses the emitted candidate and requires its allowlisted setup snapshot to equal the exact expected result.

### Durable transaction journal and startup classification
- Added versioned, bounded `ServerSetupTransactionJournal`.
- Journal writes use a same-directory temporary file, force the staged bytes and require atomic replacement.
- Updates enforce transaction identity, increasing timestamps and legal phase progression.
- Journal evidence binds transaction UUID, owner, plan/snapshot fingerprints, original and candidate digests, backup filename/digest, phase and detail.
- Startup inspects any previous journal, captures the current config and classifies original/candidate/divergent states.
- Startup independently verifies required backup evidence.
- Ambiguous, nonterminal or recovery-failed states require manual review; startup never performs an automatic restore.
- Added read-only `/platinum setup journal` inspection. New apply attempts remain blocked until the previous journal is safely closed.

### Settings-safe reload lifecycle
- Added `ConfigurationEngine.reloadSetupSettings`.
- It runs only on the Paper primary thread, refuses changed paths outside the setup snapshot allowlist, parses the persisted exact config and confirms the expected setup snapshot before reload.
- After reload it validates the active config and checks the active setup snapshot.
- The current allowlist contains spawn mode, respawn mode and configured spawn-location fields. `SpawnVillageService` reads these settings dynamically rather than caching them at construction.
- Added read-only live-world destination validation. Configured spawn changes are refused unless the world is loaded, the target chunk is already loaded, the position is inside the world border, and feet/head/floor clearance and hazard checks pass. No chunk is loaded by this check.
- The original configured destination is checked before writing so rollback to an unsafe original destination is not falsely reported as verified.

### One transaction orchestrator and owner command
- Added `ServerSetupTransactionExecutor` to own the complete transaction:
  1. Authenticate the online player against the configured owner UUID.
  2. Refuse unresolved journal state and unreadable audit history.
  3. Capture and parse one exact source byte sequence.
  4. Recheck individual owner approvals and prepare the allowlisted candidate.
  5. Validate any configured spawn destination in the live world.
  6. Create a backup from the exact capture and independently verify it.
  7. Re-capture the source and run the final execution gate.
  8. Persist the transaction journal before the atomic write boundary.
  9. Atomically save the verified candidate.
  10. Verify persisted bytes, run the allowlist-scoped reload and verify active runtime state.
  11. If post-write verification fails, restore only when the live file still exactly matches the failed candidate; verify the restored file and runtime.
  12. Append a terminal audit outcome and persist an audit-reconciliation marker.
- Added configured-owner-only `/platinum setup apply <profile> <spawn-mode> <respawn-mode>`.
- The command reports APPLIED, ROLLED_BACK, FAILED_BEFORE_WRITE, RECOVERY_FAILED and audit-pending outcomes separately.
- It refuses no-op plans and never reports success on file-write alone.
- A post-write ambiguity, recovery failure or audit/journal closure failure blocks subsequent setup apply attempts pending manual review.

## Additional hardening

- Candidate YAML parsing enables comment parsing so operator comments are retained when the isolated candidate is serialized.
- The transaction state machine now has a distinct `WRITE_NOT_APPLIED` terminal phase for a save invocation that failed while the exact original bytes remain present. It is not conflated with a pre-write failure or a recovery failure.
- Backup evidence is attached only at `BACKUP_VERIFIED` and retained by the coordinator for all subsequent states; journal records continue to bind the backup filename and digest.
- If the journal update before rollback fails, the executor still performs exact-byte guarded recovery and records the verified terminal rollback directly if that final journal write succeeds.

## Tests authored (not run)
- `ServerSetupYamlCodecTest`: exact-byte YAML snapshot parsing, strict UTF-8 rejection, malformed YAML and size bounds.
- `ServerSetupTransactionJournalTest`: journal persistence, phase progression, startup classification, terminal audit reconciliation, backup requirements and malformed/truncated journal rejection.
- Existing B31/B32 transaction and recovery-focused test sources remain part of the coverage set.
- **None of these tests have been executed.** No test result is claimed.

## Operational boundaries
- No configuration, permission, player-data or live-server file was changed by this source implementation.
- No build, Gradle task, test, CI job, Paper runtime, Java/Bedrock client test or deployment was run.
- No merge, release or MineKeep action was performed.
- `/platinum setup apply` exists in source, but should not be used on a live server until the consolidated owner verification pass has succeeded.

## Original roadmap status

- B1–B38: complete.
- B39: focused category-routing tests authored; not run.
- B29: protected owner execution implementation now wired; tests and runtime verification deferred.

**Original source roadmap: 39/39 batches complete (100%).** Verification and release acceptance remain separate gates.
