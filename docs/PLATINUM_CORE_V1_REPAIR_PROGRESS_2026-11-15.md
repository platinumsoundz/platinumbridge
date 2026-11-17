> **Superseded handover — 2026-11-15:** This was the temporary repair-branch progress note. Its changes have since been merged into `feature/standalone-core` at `807329afc82a640aad16f29045f2f2d519f61917`. Do not continue work on or create another repair branch. Current status, verification boundaries and next tasks are in [Platinum Core V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md) and [Active Work](ACTIVE_WORK.md). The source is merged but remains build/test unverified.

# Platinum Core V1 Reliability Repair Progress — 2026-11-15

## Scope and safety boundaries

This repair branch is based on `feature/standalone-core` at
`ea35212c81b8780ab1ce361a71e5880c026da83b`.

Branch: `repair/platinum-core-v1-reliability`

The owner identity and tester-mode behaviour are intentionally excluded from this repair.
The agreed behaviour remains: first logged-in player can be discovered as owner, and the
owner can later set an explicit UUID in configuration. No owner defaults or owner-selection
logic are changed.

No MineKeep configuration, server files, gameplay feature gates, or deployments are changed.
The original `feature/standalone-core` branch is untouched.

## Changes made so far

- Tombstone access rules fail closed for zero/invalid creation timestamps.
- Added regression coverage proving a zero timestamp never permits public access.
- Tombstone loading now attempts a validated backup if the primary is missing, oversized,
  unreadable, or semantically invalid.
- Tombstone record decoding rejects malformed item rows and invalid pending-claim state
  rather than silently dropping data.
- Native economy snapshots now have a 64 MiB bound, symbolic-link/path checks, forced
  temporary-file writes, and fail-closed atomic replacement.
- Added focused native economy storage-policy tests for regular files, oversized files, and
  symbolic-link rejection.
- Community, Adventure, Mob Profile, Vehicle, and Player Profile follow-up tasks now use
  their owning ModuleContext so module shutdown can cancel them.
- Mob nameplate refreshes are coalesced per entity to avoid scheduling a separate one-tick
  task for every damage event.
- Diagnostic report writes now use symlink checks, a forced temporary file, and atomic
  replacement only.
- Runtime diagnostics are refreshed to disk every five minutes rather than only at
  startup and shutdown.

## Validation status

The source changes have been committed to this isolated branch. GitHub Actions runs were
created for the branch, but the observed runs terminated as failures within a few seconds,
with no job steps exposed and no downloadable job logs available through the connected
GitHub interface. This does not identify a source compilation failure; the build still
needs a real Gradle test run.

The previous successful user-side build (1,115 tests) applies to the base commit, not these
new changes. Do not treat the repair branch as build-verified yet.

## Remaining work

1. Run the full Java 25 Gradle clean/test/build on this branch and correct any failures.
2. Add focused service-level tombstone tests for primary/backup recovery, malformed records,
   and interrupted claim handling.
3. Add native economy provider integration tests covering snapshot restore, symlink/path
   rejection, oversized snapshots, journal replay, and duplicate transaction behaviour.
4. Review economy journal growth and design a safe checkpoint/compaction strategy. Do not
   truncate or rotate the journal without a proven recovery protocol.
5. Complete the module dependency and task-ownership inventory. Do not add hard dependencies
   where they would unnecessarily disable otherwise independent feature groups.
6. Expand tests for commands, menus, trade and cross-system transactions.
7. Review the remaining large classes for small, behaviour-preserving extractions.
8. Reconcile release metadata and resolve the deprecated sleep API only after confirming
   the supported Paper API replacement.

All gameplay features that were disabled before this repair remain disabled.
