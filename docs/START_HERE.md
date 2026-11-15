> **Latest handover — 2026-11-15:** Start from [Platinum Core V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md). Active branch: `feature/standalone-core`; merge baseline: `807329afc82a640aad16f29045f2f2d519f61917`. Do not create extra working branches. Reliability changes are merged but build verification remains unverified because the GitHub Actions build/test workflow failed without a confirmed successful Gradle run. Overnight source work should continue directly on this branch with coherent commits, updated docs and one final report. Owner discovery remains first-player based with owner-configurable UUID. No build/JAR, MineKeep/live-server operation, deployment or release until the relevant gate is explicitly reopened.

# PlatinumBridge — Project Start Guide

## Extended development sessions — 2026-11-14

The Owner can start one uninterrupted source session by saying: **“Run the PlatinumBridge overnight build session from the current roadmap. Continue through every ready batch in order, without mini-reports. Stay source-only, commit coherent checkpoints, update the docs, and give me one final report.”**

Follow [Overnight Source-Build Roadmap](OVERNIGHT_BUILD_ROADMAP_2026-11-14.md). Work through independent approved batches without pausing for routine confirmation. If a batch needs an Owner decision, record it as blocked and continue safe independent work. Do not run the consolidated JAR build, deploy, merge, publish, change MineKeep/live servers or modify live data unless separately approved. The next approved implementation is Emergency Respawn and Permanent Tombstones: owner-only retrieval for 10 minutes, public access thereafter, and no automatic expiry.


This is the current handover document. Read this before changing code.

## What we are building

PlatinumBridge is one standalone Paper plugin JAR with modular internals, intended to become a universal gameplay platform for multiple Minecraft server styles. The Owner-approved V2 future-scope source of truth is [Universal Platform Plan](PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md), [Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md), [Minecraft Loop Reuse Register](PLATINUMBRIDGE_V2_MINECRAFT_LOOP_REGISTER.md) and [V2 Checkpoint](PLATINUMBRIDGE_V2_CHECKPOINT_2026-11-12.md). The 5 Sleeves is on hold and excluded from this universal roadmap.

## Current delivery priority — 2026-11-14

The Owner has reset the immediate priority to foundations-first stabilisation and a private playtest candidate. Read [Foundations-First Stabilisation and Playtest Plan](FOUNDATIONS_FIRST_STABILISATION_AND_PLAYTEST_PLAN_2026-11-14.md) before selecting new work. Build the shared foundations, connect the existing systems, review what is already implemented, and prepare one small playable slice. Do not wait for all advanced V2 roadmap content. Current branch work remains source/unverified until the separate build, test and disposable Paper gates have passed.

## Current gameplay priority — 2026-11-14

Survival and RPG features are the immediate gameplay focus. Minigames and dungeon expansion are on hold without deleting existing work. The V1 sidebar uses visual thirst/stamina bars and leaves health/hunger to Minecraft's native HUD. See [Survival RPG Playable Priority](SURVIVAL_RPG_PLAYABLE_PRIORITY_2026-11-14.md).

## Test build preparation — 2026-11-14

The survival-RPG candidate is saved on `feature/standalone-core`. Build preparation is documented, but no successful build or JAR exists yet. Review [Test Build Readiness Checkpoint](TEST_BUILD_READINESS_CHECKPOINT_2026-11-14.md) before running the build gate.

## Current source of truth

- [Foundations-First Stabilisation and Playtest Plan](FOUNDATIONS_FIRST_STABILISATION_AND_PLAYTEST_PLAN_2026-11-14.md) — new immediate delivery strategy and first build/playtest gate.
- [V2-01B Feature Reconciliation](PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md) — completed source-level family-row reconciliation.
- [V2-01B Feature Crosswalk](PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md), [Source Package Index](PLATINUMBRIDGE_V2_01B_SOURCE_PACKAGE_EVIDENCE_2026-11-13.md) and [Module Dependency Recheck](PLATINUMBRIDGE_V2_01B_MODULE_DEPENDENCY_RECHECK_2026-11-13.md) — current source/config/route/capability/persistence/test evidence.

0. [V1 Closeout and V2 Handover](V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md) — authoritative V1/V2 boundary, current branch state and source/verification status.

0. [V2 Universal Platform Plan](PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md) and [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md) — approved future product scope and forward delivery plan.

1. [Release Readiness](RELEASE_READINESS.md) — current code inventory, confidence labels, blockers and private test-candidate gates.
2. Root [ROADMAP.md](../ROADMAP.md) — current delivery phases and priorities.
3. [Implementation Backlog](IMPLEMENTATION_BACKLOG.md) — dependency-ordered work.
4. [Decision Register](DECISION_REGISTER.md) — confirmed direction and unresolved decisions.
5. [Standalone Parity and Dependency Review](STANDALONE_PARITY_AND_DEPENDENCY_REVIEW.md) — feature comparison and dependency policy.
6. [UI Integration and Preservation](UI_INTEGRATION_AND_PRESERVATION.md) — preserve existing menus and centralise navigation.
7. [Configuration and Feature Map](CONFIG_AND_FEATURE_MAP.md) — existing configuration and feature notes.
8. [Core Foundation Implementation](CORE_FOUNDATION_IMPLEMENTATION.md) — historical implementation notes; some status/target details predate the current branch and are superseded by Release Readiness.

If older documents say implementation has not started, use the current branch evidence and Release Readiness instead. Historical audits are retained for traceability; they are not the current project status.

## Owner's operating rules

- **Single development line:** continue on the repository's main/default branch after consolidation. Do not create a branch for each batch or feature. Make normal incremental commits on the same line. Create a temporary branch only when a genuinely isolated experiment or conflict-resolution requirement makes it necessary.
- Keep V1/V2 as product roadmap stages, not separate long-lived development branches. Release versions are assigned separately when the Owner is ready to publish.

- Continue on `feature/standalone-core` as the active development branch. `master` is retained as the legacy/reference branch, not the development target. Do not merge, rename or delete branches without explicit Owner approval.
- GitHub repository is the source of truth; do not require the Owner to clone the project locally.
- No SSH, shell access, local IDE setup or local clone is required from the Owner for normal code changes.
- Do not merge to the default branch, create a public release, deploy, install on MineKeep, change live settings, alter live data or remove existing plugins without explicit approval.
- The Owner will test on a separate server when a private test candidate is ready.
- Do not add third-party gameplay plugin dependencies. Paper API and the Java runtime are platform requirements.
- Do not copy or package old plugin JARs or upstream source unless exact provenance and licence rights are verified.
- Keep player actions accessible through the Nether Star GUI. Commands are optional shortcuts or staff/diagnostic tools.
- Preserve the existing menu designs and improve them in place; do not create competing menu systems.
- Show incomplete features as Coming soon or Disabled. Do not expose broken actions, empty screens or unfinished transactions.
- Existing Platinum Sword and Sleeve code is part of the current source baseline only. The V2 universal roadmap now includes configurable equipment systems; 5 Sleeves-specific mechanics remain out of scope.
- The 5 Sleeves is on hold and excluded from the V2 universal plugin requirements. Preserve any existing prototype safely; do not expand it under this roadmap.
- Ask before irreversible data/schema/content changes. Report exact commits, tests, limitations and rollback.
- Never claim a build, startup or feature test passed unless the relevant evidence exists.

## Current branch and verification

**Current active development branch:** `feature/standalone-core`  
**Legacy/reference branch:** `master`  
**Latest source checkpoint before documentation closeout:** `4cd8cdde658d9d41387f0eccfba79786ae9e1603`  
**Tracked source status:** active sequence B1–B41 complete (41/41); historical original B1–B39 complete (39/39); V2-08 B21–B41 complete (21/21). V1 is the initial Platinum Survival product generation, not a label for every numbered batch. This closes the tracked source batches, not every feature in the V2 catalogue.

The active source contains 35 registered modules, 35 explicit module switches, 35 expected-default test rows and 47 declared permission nodes. V2-01B's 30-family source-row reconciliation is complete; the broader V2-01 audit remains open for deeper sub-feature, resource ownership, runtime event-adapter and Java/Bedrock evidence. V2-02C2 (server-profile presets/read-only preview) and V2-02C3 (35-module resource ownership audit) are source-complete. V2-02D is source-complete at module-feature scope: 85 stable feature IDs across 21 module owners; all 35 module entry points reviewed. See [V2-02D Feature-Level Adoption](PLATINUMBRIDGE_V2_02_BATCH_D_FEATURE_LEVEL_ADOPTION_2026-11-13.md).

No build/test/CI/Paper runtime/Java/Bedrock acceptance was performed during this closeout. The owner-run consolidated verification gate remains open. No live-server change, release or deployment is authorised.

Read [V1 Closeout and V2 Handover](V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md), [Release Readiness](RELEASE_READINESS.md) and [Active Work](ACTIVE_WORK.md) before continuing.
## Development order

1. Complete the profile → action → progression/skill → reward → item identity → GUI/HUD → persistence/audit journey.
2. Harden profile repositories, schema versioning, atomic writes and restart recovery.
3. Audit every Nether Star menu click path; hide/disable unavailable features.
4. Harden shop/economy, trade escrow, survival, combat and Forge.
5. Keep build/package and Paper runtime checks as separate release evidence; do not pause source implementation for them.
6. Produce a private test candidate only after the required evidence is available and the Owner approves.

## Definition of done

A feature is not done just because a class or button exists. It must have:
- validated configuration and module readiness;
- permission checks and safe failure behaviour;
- working player-facing GUI path;
- persistence/restart behaviour where state is involved;
- automated tests plus a documented manual acceptance path;
- no known duplication, exploit or transaction-loss path;
- clear status and rollback notes.

No production or public release action is implied by a development task.


## Latest first-test preparation

- Nether Star main-menu entries are now gated by module readiness; incomplete/disabled destinations show Unavailable or Coming Soon.
- The normal profile explicitly disables Sleeve development and Player Trading.
- The test archive is intended to be `PlatinumBridge-0.1.0-test.jar`; the internal plugin name remains `Platinum` to preserve its data folder.
- Follow [Private Test Server Checklist](PRIVATE_TEST_SERVER_CHECKLIST.md) only after a verified build artifact is available.


## Additional hardening completed

- Module dependencies are now checked before startup; missing/disabled prerequisites mark a module as BLOCKED and explain why in diagnostics.
- Added unit tests for dependency readiness and ID normalization.
- Auto-Sell Chest break protection is now registered, and the custom chest is protected against explosions, fire and piston movement.
- The normal config explicitly enables the implemented foundation modules and keeps Sleeves and Trading disabled.
- No successful build artifact or runtime acceptance evidence is recorded yet.


- Nether Star interaction now accepts the marked access item in either hand; the main-hand-only restriction has been removed while the event still requires the actual tagged menu item.


### Documentation-led development update — 2026-11-09

- Upstream documentation review is recorded in [Third-Party Documentation Review](THIRD_PARTY_DOCUMENTATION_REVIEW.md).
- Jump and weapon-swing stamina costs have been added to the survival source alongside sprint drain. Config defaults are documented in `src/main/resources/config.yml`; helper tests are added but have not been run.
- Owner preference: continue meaningful source implementation independently of hosted build automation; keep verification evidence separate and never label untested code as verified or provide an unbuilt JAR.


## Reconfigured remaining batches — 2026-11-10

The current remaining delivery order is now explicit:
- Batch 4 — Economy, shops, marketplace and durable transactions.
- Batch 5 — Combat, equipment, crafting, gathering and professions.
- Batch 6 — Onboarding, spawn village, quests, achievements, community, guilds and housing.
- Batch 7 — World/adventure systems, original creatures, pets, ecology, vehicles and activities.
- Batch 8 — Java/Bedrock polish, admin/security/operations, backup/restore and private release preparation.

The spawn village is a planned native Paper-world feature for Batch 6. It can place blocks from a first-party blueprint without WorldEdit, but generation must be previewed, confirmed, bounded, protection-aware and reversible. See the Master Roadmap and Master Feature-Gap Register.
