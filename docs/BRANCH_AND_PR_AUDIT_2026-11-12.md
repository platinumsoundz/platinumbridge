# PlatinumBridge — Branch and Pull Request Audit

**Audit date:** 2026-11-12  
**Default branch:** `master`  
**Working source branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Purpose:** Record the actual branch/PR state before any consolidation or merge decision.

## Current branch inventory

GitHub returned 13 branches:

- `master` (default)
- `feature/standalone-core`
- `feature/cross-platform-bedrock-foundation`
- `docs/platinumbridge-blueprint-2026-11-08`
- `docs/fresh-server-gradle-foundation`
- `docs/ecosystem-alignment-2026-11-04`
- `docs/ecosystem-batches-2026-11-04`
- `fix/compile-errors-batch-1`
- `architecture/dual-world-legacy-compatibility`
- `snapshot/pre-test-2026-11-10`
- `work/batch-1b-build-validation-2026-11-12`
- `work/batch-14-and-source-backlog-2026-11-12`
- `work/full-audit-2026-11-12`

**Important:** Branch existence does not mean that a branch has been merged. The working source branch is not merged into `feature/standalone-core` or `master`.

At the latest comparison, `work/batch-14-and-source-backlog-2026-11-12` compared with `feature/standalone-core` as **536 commits ahead, 0 behind** (working head `6c3c42b84154a97b3c8163ab9ac3bb27572f558b`). This is a large consolidated source delta, not a routine small PR.

## Open pull requests

GitHub returned seven open PRs:

| PR | Title | Base ← head | GitHub state at audit | Recommendation |
|---:|---|---|---|---|
| #1 | docs: align Platinum Bridge with SmartHub ecosystem | `master` ← `docs/ecosystem-alignment-2026-11-04` | Open, not draft, mergeable flag true; branch comparison shows 1 ahead / 25 behind | Reconcile the documentation with the current source docs, then close as superseded or update deliberately. Do not merge the stale branch unchanged. |
| #2 | docs: align ecosystem direction and personal-test batches | `master` ← `docs/ecosystem-batches-2026-11-04` | Open draft; mergeable flag false; 8 ahead / 25 behind | Documentation-only historical branch. Reconcile useful material, then close/update after review. |
| #3 | Prepare Gradle build and fresh Paper test-server foundation | `docs/platinumbridge-blueprint-2026-11-08` ← `docs/fresh-server-gradle-foundation` | Open draft; mergeable flag true; 167 ahead / 0 behind | First PR in a stacked documentation/build-foundation chain. Keep draft until the source candidate and build evidence are ready. |
| #4 | Advance PlatinumBridge survival core and cross-platform foundation | `docs/fresh-server-gradle-foundation` ← `feature/cross-platform-bedrock-foundation` | Open draft; mergeable flag true; 164 ahead / 0 behind | Child of #3. Do not merge independently or out of sequence; review its source against the consolidated candidate. |
| #7 | Fix Batch 6 Java compilation errors | `feature/standalone-core` ← `fix/compile-errors-batch-1` | Open draft; mergeable flag false; 77 ahead / 426 behind | Diverged historical repair branch. Review its unique fixes against current source and selectively port only anything still missing; do not merge wholesale. |
| #8 | Build dual-world profile and legacy ownership foundation | `feature/standalone-core` ← `architecture/dual-world-legacy-compatibility` | Open draft; mergeable flag false; 160 ahead / 426 behind | Diverged architecture branch. Compare its unique design/code against current source and preserve only still-needed work; do not merge wholesale. |
| #9 | Batch 1B: validate the Gradle/Paper build baseline | `feature/cross-platform-bedrock-foundation` ← `work/batch-1b-build-validation-2026-11-12` | Open draft; mergeable flag true; 11 ahead / 0 behind | Child of #4. Contains removal of tracked generated Gradle/build outputs plus documentation/workflow adjustments. Review exact cleanup and keep draft until consolidated build verification. |

## Safe consolidation order

1. Keep the current working source branch as the candidate source of truth while the source-only pass is completed.
2. Compare PR #7 and #8 unique changes against current source; cherry-pick or reimplement only demonstrably missing fixes. Their branch histories are heavily diverged.
3. Reconcile PR #1 and #2 documentation into the current docs if any content remains useful; do not merge their old branches unchanged.
4. Review the stacked #3 → #4 → #9 build foundation chain as one unit, including workflow target branches and generated-output cleanup.
5. Once the candidate is source-frozen, obtain explicit approval for the chosen merge target and exact merge sequence. Then run the consolidated build/test cycle against the exact candidate before release/deployment decisions.

## Safety and verification status

- No PR was merged or closed during this audit.
- No branch was deleted, force-updated or rebased.
- No build, test, JAR packaging, MineKeep deployment or live-data/configuration change was performed.
- GitHub's `mergeable` metadata is not a substitute for compilation, tests or runtime acceptance.
- The Owner's standing approval boundary remains in force: do not merge, release or deploy without explicit approval of the target and action.

## Targeted review of diverged historical PRs

A small source comparison was performed rather than treating branch mergeability as proof of safety:

- PR #7: `SleeveRegistry.java` is byte-for-byte identical to the current working branch. `ShopSaleLedger.java`, `CommunityService.java`, `MobProfileModule.java`, `SpawnVillageService.java` and `PlatinumMenu.java` differ from the current versions. Those files have evolved independently and need targeted diff review; wholesale merging would overwrite or conflict with newer source.
- PR #8: `FeatureOwnershipService.java` is byte-for-byte identical to current source. `WorldProfileConfiguration.java` differs. The PR's `DUAL_WORLD_COMPATIBILITY_ARCHITECTURE.md` and `LEGACY_PLUGIN_SCOPE_AUDIT.md` are not present at the same paths in the current branch, so any still-useful architecture content must be reconciled into the current cross-platform/world-profile documentation rather than merging the branch wholesale.

These checks establish that the old branches are not simply absent, but they do not prove every PR-specific fix is already present. The remaining unique changes need a line-by-line review before the PRs can be marked superseded or closed.

