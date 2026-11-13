# PlatinumBridge V2-08 B37 — final release-readiness review (2026-11-13)

Working branch: `work/batch-14-and-source-backlog-2026-11-12`

## Decision

**V2-08 documentation and source-authoring checkpoint is consolidated; PlatinumBridge is not certified release-ready.** This is a source/documentation review only. No release, merge, deployment or live-server action is authorized or performed.

The most important safety decision remains unchanged: **do not expose or run `/platinum setup apply`.** B29 is blocked because the repository does not yet contain a complete production transaction executor, durable restart journal/recovery, and settings-owner-safe reload lifecycle.

## Scope reviewed

This final review consolidates the V2-08 progress record and the B29–B36 findings:

- B21–B28: transaction coordinator and individual exact-byte, backup, writer, verifier, rollback and audit primitives.
- B29–B30: command integration blockers and end-to-end failure-window analysis.
- B31–B32: authored transaction/recovery tests and their explicit coverage limits.
- B33–B35: operator, owner and player onboarding documentation.
- B36: permission boundaries and disabled-category click-routing review.

This review does not claim that source-authored tests have passed. The owner has reserved builds and consolidated tests for a later verification window.

## Readiness summary

| Area | Current position | Release consequence |
|---|---|---|
| Existing player and staff access boundaries | Source-reviewed; central capability allowlist fails closed for unknown IDs | Preserve current permission defaults; verify in the owner's test window |
| Grey disabled category routing | Inconsistent click-time module-state recheck identified | Correct the routing and add focused tests before treating the menu as polished |
| Setup preview and individual approvals | Read-only preview/review and owner-bound, time-limited approval primitives exist | Do not imply that approval applies configuration |
| Exact-byte capture, backup, candidate writer and atomic file writer | Separate source primitives and tests are authored | Not a complete production transaction |
| Persisted-file verification and rollback | Separate callback-driven primitives exist | No production module-safe reload/orchestrator wiring |
| Transaction restart recovery | No durable versioned write-ahead journal or startup reconciliation service | Critical blocker for setup execution |
| Audit | Bounded local audit store and terminal outcome adapter exist | Not tamper-proof; pending-audit recovery and transaction-bound retention remain open |
| Owner apply command | Not implemented | Keep unavailable |
| Tests/build/runtime | Test sources authored but not run; no current consolidated verification | No release certification or compatibility claim |
| Operator/owner/player guidance | B33–B35 guides added | Documentation does not replace implementation or verification |

## Blocking work before any setup apply command

All B29/B30 acceptance criteria remain binding:

1. Production exact-byte parser and isolated-candidate serializer, with strict round-trip validation.
2. Capture-bound, independently verified backup that remains retained until transaction and pending audit reconciliation finish.
3. Durable, versioned write-ahead transaction journal before the first write, with phase updates and safe startup classification.
4. Startup recovery that refuses corrupted, missing, contradictory or ambiguous evidence and never guesses.
5. Settings-owner lifecycle callbacks for every executable setting: prepare, apply, rollback and runtime health verification on the correct Paper thread.
6. One production orchestrator owning owner identity, approvals, capture, backup, final gate, candidate serialization, save, verification, rollback, journal and audit.
7. Explicit outcomes for pre-write failure, verified apply, verified rollback, critical recovery failure and audit pending/failure.
8. No overwrite or blind retry after an external edit or evidence mismatch.
9. Integration tests for crash/restart boundaries, each journal phase, partial module reload, rollback and audit reconciliation.

Until these are implemented and reviewed, the owner command must refuse before the first write. Do not substitute a generic Bukkit reload for module-safe lifecycle handling.

## Other pre-release work

- Fix the B36 disabled-category routing gap: each entry should carry explicit availability, recheck it in the click handler, remain on the category page when unavailable, and explain whether it is disabled, unavailable or permission-restricted. Keep destination-level checks as defence in depth.
- Add focused tests for player/staff permission separation and enabled/disabled click routing.
- Reconcile the broader roadmap's remaining feature and compatibility work against the actual repository state; this review does not certify every PlatinumBridge module, Paper version, Java client or Bedrock client.
- Define and execute the owner's consolidated verification plan: clean build, full automated tests, static/source review, then controlled Paper and Java/Bedrock acceptance checks as appropriate. Record actual results and environment versions; do not infer success from authored tests.
- Review documentation against the final verified implementation after fixes. Keep player guidance free of owner-only commands.

## Safe release gate

A future release candidate should not be called ready until all applicable items below are evidenced:

- [ ] B36 click-routing issue corrected and focused tests authored.
- [ ] B29 transaction executor blockers closed, or setup apply explicitly excluded from the release scope and kept unavailable.
- [ ] Owner-run build and full automated test suite pass; results and environment are recorded.
- [ ] Paper runtime smoke/acceptance checks pass on the intended supported version.
- [ ] Java and Bedrock client compatibility checks are completed for the advertised support matrix.
- [ ] Permission checks, profile persistence/recovery, spawn/respawn safety and player menu flows are verified in runtime.
- [ ] Known limitations, configuration defaults, upgrade/rollback instructions and operator guidance match the tested build.
- [ ] Owner explicitly approves the release, merge, deployment and any live-server action separately.

This checklist is a gate, not a claim that any item has already passed.

## B37 outcome

- Consolidated the B21–B36 source, documentation and verification position.
- Identified the remaining release blockers and distinguished authored work from tested/verified work.
- Confirmed the setup apply command remains unavailable until the full B29/B30 transaction safety criteria are met.
- Recorded the B36 player-menu routing correction as outstanding pre-release work.
- No Java source, permissions, plugin descriptor, configuration, player data or live server was changed by this review.
- No Gradle/build/test/CI/Paper runtime/Java or Bedrock client tests were run.
- No merge, release, deployment or live-server action was performed.

## Next

V2-08 review checkpoint is documented. Remaining work is implementation of the B29 transaction lifecycle and B36 defensive-routing fix, followed by owner-run consolidated verification. Continue on the same branch; do not merge, release, deploy, run CI or touch a live server without explicit approval.
