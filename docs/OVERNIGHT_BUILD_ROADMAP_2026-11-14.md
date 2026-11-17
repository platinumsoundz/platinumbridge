> **Superseded — 2026-11-16:** This overnight roadmap was created for the V1 source-continuation period. Platinum Core V1 is now closed and frozen; do not use its V1 batch queue as the active project roadmap. Use [Current Project Status and V2 Roadmap](PLATINUMBRIDGE_PROJECT_STATUS_AND_V2_ROADMAP_2026-11-16.md) and [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md) for future work. Historical batch definitions remain for traceability.

---

> **Updated operating baseline — 2026-11-15:** Read [Platinum Core V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md) before starting. All work stays directly on `feature/standalone-core`; no per-batch or temporary working branches. Current merge baseline is `807329afc82a640aad16f29045f2f2d519f61917`. Owner discovery remains first-player based and owner-configurable. Continue approved source/test-authoring/documentation batches in order with coherent commits and one consolidated report. Build/JAR verification is still deferred, and live MineKeep/server changes, deployment, release and data operations remain prohibited without separate approval. The snapshot's V1 reliability queue takes priority over stale next-batch pointers below; historical batch definitions remain preserved.

# PlatinumBridge Overnight Source-Build Roadmap

**Created:** 2026-11-14  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Active branch:** `feature/standalone-core`  
**Roadmap status:** Owner-approved planning baseline; source implementation may proceed in long, uninterrupted sessions.  
**Current delivery mode:** Source and documentation first. Consolidated JAR/build verification is deferred until the Owner asks to reopen that gate.

## 1. Purpose and operating promise

This document is the execution plan for extended PlatinumBridge development sessions. The Owner should be able to start a session with one instruction such as:

> **“Run the PlatinumBridge overnight build session from the current roadmap. Continue through every ready batch in order, without stopping for mini-reports. Stay source-only, commit coherent checkpoints, update the docs, and give me one final report.”**

When that instruction is given, work through the ordered batches below in one continuous run. Do not pause after every batch to ask whether to continue and do not send routine progress messages between batches. Keep working while the next batch is clear, safe, in scope and independent of any unresolved decision.

This does not mean ignoring blockers. If one batch requires an Owner decision, record it as blocked, explain the exact decision needed in the final report, and continue with other independent approved batches. Stop the whole session only when continuing would risk data loss, security, an irreversible action, a live service, unexpected cost, or a change outside the approved scope.

## 2. Non-negotiable session boundaries

### Allowed during a source-build session

- Read and inspect the current branch, source, tests, configuration, workflows and documentation.
- Implement approved source features and supporting tests.
- Refactor or connect existing systems when the change is necessary for the approved playable loop and preserves existing behaviour.
- Update configuration defaults only when the feature is safe, complete at source level and the change is within the approved scope. Keep unverified/high-risk features disabled.
- Add or update specifications, roadmap entries, indexes, changelogs and handover notes.
- Make small, coherent commits on the existing development branch.
- Perform static/code-level review and inspect diffs. Tests may be authored and reviewed but are not to be represented as executed unless actually run.

### Not included unless separately authorised

- Running the consolidated Gradle/JAR build or claiming build success.
- Installing or testing a JAR on MineKeep or any live server.
- Changing live server configuration, worlds, player data, inventories, economy balances or installed plugins.
- Deploying, publishing, merging to `master`, creating a release, or force-pushing.
- Deleting historical code, data, branches, workflows, dependencies or assets.
- Introducing paid services, paid APIs, new infrastructure or unexpected recurring costs.
- Enabling Player Vitality before its later build and disposable-Paper acceptance gate passes.
- Expanding the 5 Sleeves prototype, minigame catalogue or dungeon catalogue while those areas are on hold.

**Branch rule:** continue on `feature/standalone-core`. Preserve `master` as the legacy/reference branch. Do not create a branch per batch.

## 3. How uninterrupted execution works

For each batch, silently prepare a short task plan, then implement and review it before moving on. The plan must cover dependencies, files, data/config impact, permissions, security, economy/exploit risks, performance, Java/Bedrock implications, acceptance criteria and rollback.

At the end of each batch:

1. Inspect the diff for accidental unrelated changes.
2. Add or update focused tests where appropriate; do not claim they ran if they did not.
3. Update the relevant specification and the batch ledger.
4. Commit the coherent batch to `feature/standalone-core`.
5. Record the commit SHA and any unresolved items in the active work log.
6. Continue directly to the next ready batch.

Do not send a mini-report to the Owner after each batch. Keep a concise internal/session ledger and provide one consolidated final report with completed batches, commits, files/systems changed, test status, blockers, remaining work and the next recommended session.

### Safe continuation rule

If a batch is blocked by an unresolved design choice, do not invent a consequential policy. Record the question and continue with unrelated batches. Use the safest reversible default where it is obvious, keep new behaviour disabled where necessary, and do not silently broaden scope. If the blocker affects shared contracts or would make later work unsafe, stop dependent batches but continue independent documentation or review work.

## 4. Product priority

The immediate product objective is a coherent **Platinum Survival survival-RPG playable loop**, not completion of the entire V2 catalogue.

Priority order:

1. Reliable player identity, profiles, persistence and recovery.
2. Survival systems and player status that behave consistently.
3. RPG levels, skills, professions and clear progression feedback.
4. A small balanced combat/equipment loop.
5. Objectives and exactly-once rewards.
6. A clear Nether Star player journey and readable HUD.
7. Reconnect/restart reliability and a focused private playtest candidate.

Minecraft's native health and hunger HUD remains authoritative. Platinum's custom sidebar should focus on the ten-segment thirst and stamina bars. Do not duplicate health/hunger rows. Minigames and dungeon expansion remain on hold; preserve their existing source and roadmap records without extending them. The 5 Sleeves remains out of scope and on hold.

## 5. Phases and batches

Batch IDs below are roadmap identifiers, not Git branches. A batch can contain several small commits if that keeps shared-file changes safe and reviewable.

### Phase 0 — Baseline, direction and session controls

**Status:** Planning baseline established.

| Batch | Scope | Exit condition |
|---|---|---|
| 0.1 | Confirm active branch, latest source state, owner decisions and current verification truth | No stale branch/status assumption is used |
| 0.2 | Reconcile active work, release readiness, feature specs and current priority | One consistent handover |
| 0.3 | Establish this long-session execution protocol and batch ledger | A single start instruction can safely launch the work |

**Status:** roadmap and session protocol documented. Continue to refresh the baseline at the start of every future session.

### Phase 1 — Player safety, survival and quality of life

**Goal:** make the core player survival experience understandable, recoverable and dependable.

| Batch | Work package | Scope and completion checks |
|---|---|---|
| 1.1 | Emergency Respawn and Permanent Tombstones | Existing implementation found and source-audited: confirmation/cancellation, UUID ownership, exact ten-minute public boundary, permanent records, bounded atomic storage, protected markers and journalled claims are present. Treat as Implemented (unverified); close remaining source/test gaps under Batch 1.2 and keep all feature gates disabled until build and disposable-Paper acceptance. See [V1 Tombstone Source Audit](V1_TOMBSTONE_SOURCE_AUDIT_2026-11-14.md). |
| 1.2 | Tombstone interaction and recovery safety | Close the audit gaps: add focused service/storage/claim tests, exercise full inventory, disconnect, death, restart, unavailable storage and competing retrieval, review malformed pending-record visibility and external claim-provider boundaries, and measure synchronous storage impact. Preserve manual-review-only handling for ambiguous claims. |
| 1.3 | Survival systems integration review | Trace thirst, stamina, temperature, injuries/conditions, food/water, treatment and environmental effects through their existing shared profile/config/HUD services. Fix genuine gaps rather than duplicating systems. |
| 1.4 | Player Vitality integration review | Review the already implemented virtual health/hunger progression and its interaction with native Minecraft HUD, food, profile persistence and other survival modules. Keep `core.vitality.enabled: false` until the later verification gate passes. |
| 1.5 | Player QoL and Feedback Centre review | Review warnings, level-up notices, food feedback, safe-zone notices, `/vitals`, Feedback Centre menu/chat flow, staff review, file bounds and restart persistence. Correct source-level defects and keep the spec current. |

**Phase exit:** player death/recovery rules are clear and source-complete; survival systems share consistent data ownership; feedback and status paths are safe and coherent. Build/runtime acceptance remains a later gate.

### Phase 2 — RPG progression and equipment loop

**Goal:** connect existing progression systems into a small understandable player journey.

| Batch | Work package | Scope and completion checks |
|---|---|---|
| 2.1 | Profile and progression contract audit | Confirm one source of truth for player level/XP, skills, professions, unlocks and session state. Identify stale or duplicated paths. |
| 2.2 | Level, skill and profession journey | Connect player-facing status and progression pages to existing services. Check XP sources, caps, cooldowns, offline behaviour and exactly-once claims. |
| 2.3 | Equipment identity and stats | Review canonical item IDs, rarity, stats, equipment slots and serialization. Ensure items remain identifiable after restart and are not trusted by display name alone. |
| 2.4 | Basic combat and stamina integration | Select a modest existing combat slice. Ensure costs, cooldowns, protection/safe-zone rules, damage ordering and rewards use shared services. Do not add a large new ability catalogue. |
| 2.5 | Crafting, gathering and profession connections | Connect only the recipes/gathering/profession actions required for the initial playable loop. Preserve disabled or incomplete features behind readiness gates. |

**Phase exit:** a player can understand and improve a character, use a supported item/equipment path and participate in a modest combat loop without duplicate progression or item identity.

### Phase 3 — Objectives, rewards and player journey

**Goal:** make one repeatable survival-RPG journey work end-to-end.

| Batch | Work package | Scope and completion checks |
|---|---|---|
| 3.1 | Quest/challenge source audit | Identify the smallest existing objective path with complete persistence and reward ownership. |
| 3.2 | Exactly-once objective rewards | Verify eligibility, completion, retries, disconnects, duplicate events and restart behaviour. Reuse the shared reward/profile contract. |
| 3.3 | Player menu and status journey | Audit every visible player-menu route involved in join → status → progression → gameplay → objective → reward. Hide, disable or label unsafe/incomplete destinations. |
| 3.4 | HUD and notification consistency | Preserve native health/hunger; keep thirst/stamina visual bars clear; avoid competing action-bar/title/sidebar writers and notification spam. |
| 3.5 | Reconnect and restart journey | Trace the complete selected loop through leave/rejoin and server restart. Correct only verified source gaps. |

**Phase exit:** one small supported journey can be followed from login through gameplay and reward, with clear UI and durable state.

### Phase 4 — Reliability and integration hardening

**Goal:** remove avoidable failures before a consolidated candidate build is requested.

| Batch | Work package | Scope and completion checks |
|---|---|---|
| 4.1 | Persistence ownership and recovery audit | Map every selected-loop store, schema, writer, backup, atomicity and recovery rule. Do not migrate or delete live data. |
| 4.2 | Permissions and exploit review | Review player/staff/owner boundaries, item duplication, economy/reward replay, tombstone access, command abuse and invalid inputs. |
| 4.3 | Lifecycle and performance review | Check task ownership/cancellation, event listeners, bounded scans, file I/O, caches, chunk/entity access and shutdown behaviour. |
| 4.4 | Configuration and feature readiness review | Ensure incomplete features default safely, dependencies are explicit and menus accurately represent readiness. |
| 4.5 | Java/Bedrock presentation review | Review capability-aware UI, fonts, item/menu presentation and fallbacks. Record unverified areas without claiming client acceptance. |
| 4.6 | Integrated source review | Review the combined diff, focused tests, generated indexes, docs and unresolved TODOs. Resolve source defects that are clearly in scope. |

**Phase exit:** source-level candidate is internally coherent, documented and ready to hand to the later build gate. This is not a build or release certification.

### Phase 5 — Consolidated build and disposable-server verification (deferred)

**Status:** Deferred — wait for explicit Owner instruction.

This phase is deliberately separate from overnight source-build sessions. Do not begin it merely because Phases 1–4 are complete.

| Batch | Verification work | Exit condition |
|---|---|---|
| 5.1 | Reconfirm exact branch/commit and build-tool decision; inspect CI diagnostics | Reproducible Gradle command and trustworthy logs |
| 5.2 | One consolidated clean Gradle test/build | Compile, tests and packaging pass on the exact commit |
| 5.3 | Inspect JAR contents, metadata, dependencies, filename and SHA-256 | Exact artifact is recorded and reproducible |
| 5.4 | Disposable Paper boot/enable/disable/restart acceptance | No production data or live server involved |
| 5.5 | Feature acceptance for the selected survival-RPG loop | Named workflows and failure paths pass |
| 5.6 | Owner review and private test-candidate handover | Candidate and limitations presented for approval |

No JAR should be described as verified until these checks actually pass. MineKeep/live deployment, merge, release and production changes require separate explicit approval even after this phase.

### Phase 6 — Owner playtest and focused correction

**Goal:** use real playtest evidence to guide the next source session.

- Collect exact reproduction steps, expected/actual behaviour, logs and client/server versions.
- Prioritise crashes, data loss, exploits, broken navigation and transaction defects.
- Fix and document findings in small batches.
- Re-run only the verification needed for the changed candidate after the Owner reopens that gate.
- Do not add broad new content while core playtest defects remain.

### Phase 7 — Future expansion after the playable loop

This phase is not part of the immediate overnight target. Reopen individual areas only when the Owner asks or when playtest evidence justifies them.

Potential future areas, in dependency order:
1. Deeper survival/RPG content, balanced abilities and equipment.
2. More quests, world exploration, creatures, companions and professions.
3. Economy/marketplace depth after transaction and recovery acceptance.
4. Community, parties, guilds, property and server operations improvements.
5. Cross-server and advanced Java/Bedrock capabilities after their foundations are proven.
6. Minigames and dungeon expansion only after the Owner explicitly reactivates them.

The full V2 catalogue and its existing specifications remain the long-term feature inventory. This phased playable-first plan controls immediate execution priority; it does not delete or silently rewrite the V2 catalogue.

## 6. Batch status ledger

Update this table as work proceeds. Use evidence labels exactly; do not use a percentage unless it is derived from completed acceptance checks.

| Batch | Status | Evidence / commit |
|---|---|---|
| 0.1–0.3 | Documented | This roadmap, 2026-11-14 |
| 1.1 | Implemented (unverified); source audit complete | [Source audit](V1_TOMBSTONE_SOURCE_AUDIT_2026-11-14.md); audit commit `b3fc06260f57884eae02c583696f0bfc7f77cfc0` |\n| 1.2 | Source work in progress | Primary/backup selection, backup-only recovery, byte preservation and claim-stage ordering now have focused tests authored; full service-level death/claim/restart and runtime failure injection remain open |
| 1.3–1.5 | Source review in progress | Survival integration, Player Vitality food-event ordering, QoL lifecycle, Feedback Centre storage, EventDirectorStore/CompanionPurchaseJournal hardening and strict UTF-8 coverage across first-party stores; build/runtime acceptance deferred |
| 2.1–2.5 | Existing source; integration review pending | Record exact source evidence per batch |
| 3.1–3.5 | Existing source; playable-loop selection pending | Record exact source evidence per batch |
| 4.1–4.6 | Partially covered by existing audits; integrated review pending | Record exact source evidence per batch |
| 5.1–5.6 | Deferred | Owner instruction required |
| 6 | Not started | Wait for private playtest evidence |
| 7 | Deferred / selective | Owner direction required |

## 7. Definition of done for a source batch

A source batch is complete only when:

- The intended player/staff outcome is implemented or the exact remaining gap is recorded.
- Shared services are reused; no duplicate profile, reward, item, economy or UI authority is introduced.
- Permissions, validation, invalid inputs and failure paths are covered.
- Persistent state has a clear owner, bounded storage, schema/migration and recovery strategy where applicable.
- Focused tests are added or updated for important normal and failure cases.
- Configuration defaults and feature readiness are safe.
- Documentation, batch status and generated indexes are refreshed where affected.
- The final diff is reviewed and a commit SHA is recorded.

A source batch can be **Implemented (unverified)** or **Code reviewed**. It cannot be called Build verified, Runtime verified, Feature verified or Release ready without the corresponding evidence.

## 8. Final report format for an overnight session

One report at the end, not one report per batch:

1. Session start and end commit SHAs.
2. Branch used.
3. Batches completed, partially completed, blocked and skipped.
4. Commit list with short descriptions.
5. Player-visible changes and source systems changed.
6. Tests authored/updated and whether any were actually executed.
7. Build/JAR/runtime status (expected to remain deferred during source-only sessions).
8. Configuration, persistence, permissions and migration impacts.
9. Known risks, unresolved decisions and exact Owner input required.
10. Documentation/indexes refreshed.
11. Next batch to run.

---

**Standing instruction:** keep building through every ready, approved source batch in order. Do not interrupt the Owner with routine mini-reports. Protect live systems and approval boundaries, record honest evidence, and finish with one consolidated handover.
