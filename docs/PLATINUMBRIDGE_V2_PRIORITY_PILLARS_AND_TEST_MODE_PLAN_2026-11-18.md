# V2 Priority Gameplay Pillars and Test Mode Execution Plan

Date: 2026-11-18
Working branch: `feature/standalone-core-v2`
Integrated source branches: `feature/v2-priority-pillars-test-mode` + `feature/character-skills-menu-component`
Comparison baseline: `feature/standalone-core`

## Owner priority

The next implementation work is restricted to these three player-facing pillars, followed by safe private Test Mode activation:

1. Character & Skills — finish the combined player experience and connect progression to legitimate gameplay events.
2. RPG — complete abilities, progression, combat and equipment integration.
3. Survival — complete gathering, professions, resources and world mechanics.
4. Test Mode — complete isolation and safety verification, then enable it only on a disposable private test server.

Lower-priority V2 systems are deferred unless they are a direct dependency or a safety requirement for these pillars.

## Current evidence and boundaries

The existing source has substantial foundations for character builds, derived attributes, skill tracks, professions, ability activation/cooldowns, combat modifiers, gathering and world interactions. These must be extended rather than duplicated.

The existing audit describes skills/progression, abilities/movement and combat as source foundations that remain partial. In particular, each advertised skill still needs a verified legitimate gameplay source, anti-farm controls, caps and visible progression feedback. Abilities require a full audit of input paths, stamina/cooldowns, permission/region checks, cancellation and module-off behaviour. Combat remains incomplete as a full defensive and weapon-family experience.

Test Mode is not currently proven safe to activate. Repository searches did not establish a complete, implemented Test Mode isolation module or activation guard. Treat Test Mode as blocked until source inspection establishes otherwise; do not bypass or weaken existing global safety barriers.

No live MineKeep server changes, player-data migrations, real economy operations, deployments, merges or releases are included in this workstream.

## Implementation batches

### PP-00 — Menu modularisation foundation

The central `PlatinumMenu.java` is 6,512 lines on the selected source baseline. Before expanding the player-facing pillars, establish a small menu coordinator and extract cohesive feature modules in staged, behaviour-preserving changes. The separate OpenHands branch contains a 4,463-line version but is substantially diverged; do not merge or copy it wholesale. The detailed audit and extraction sequence is in [PLATINUMMENU_MODULARISATION_AUDIT_AND_PLAN_2026-11-18.md](PLATINUMMENU_MODULARISATION_AUDIT_AND_PLAN_2026-11-18.md).

- Trace menu event entry points, page/payload contracts, feature method groups and cross-module dependencies.
- Define a narrow shared menu context/navigation API; keep permission, transaction, persistence and reward authority in existing core services.
- Extract Character & Skills first, then RPG and Survival, so the refactor directly supports the approved gameplay priorities.
- Preserve current layouts and behaviour; add focused tests after each extraction before deleting old paths.

Acceptance: the coordinator delegates to independently testable feature modules, with no circular dependencies or behaviour regressions.

### PP-01 — Character & Skills completion

- Map every character/build attribute to its actual gameplay consumer and document the calculation path.
- Verify all skill tracks against legitimate event sources; reject synthetic, repeated, self-generated or farmable events where appropriate.
- Verify caps, XP awards, cooldowns, persistence, offline/reconnect behaviour and duplicate-event idempotency.
- Complete skill/profession feedback: progress, next threshold, reward, active profession and locked/unavailable reason.
- Verify menu navigation, Back/Close, permissions and Java/Bedrock interaction constraints.
- Add focused regression tests for each corrected source/event path.

Acceptance: every displayed progression source has a real, bounded, test-covered gameplay path; displayed character values match the effects actually applied; persistence and navigation are covered by tests.

### PP-02 — RPG abilities, progression and equipment

- Inventory existing abilities and classify implemented, partial, planned and disabled features.
- Connect ability unlocks and progression to character builds, skill/profession prerequisites and equipment where the design calls for it.
- Verify activation, costs, cooldowns, stamina, permissions, regions, cancellation and module disable behaviour.
- Verify equipment stat modifiers, stacking order, caps, invalid/removed equipment and reconnect behaviour.
- Add focused tests for unlock requirements, effect calculations, activation rejection and cleanup.

Acceptance: the player can understand, unlock, equip, activate and progress the supported ability set without bypassing costs, permissions or safety rules.

### PP-03 — Survival gathering, professions and world mechanics

- Inventory gathering/resource event sources and connect them to the relevant skills and professions.
- Verify placed-block, Silk Touch, fortune, custom drops, duplicate callbacks, chunk/world changes and plugin-generated resources cannot multiply rewards.
- Connect profession selection and progression to meaningful survival actions and feedback.
- Verify resource yields, tool/equipment modifiers, stamina and world-state effects remain bounded and consistent.
- Add regression tests for legitimate gathering and known exploit paths.

Acceptance: core survival loops award the correct resources and progression exactly once, respect player choices and remain safe across world/chunk/restart boundaries.

### PP-04 — Test Mode isolation and activation

- Identify every persistent store and runtime subsystem touched by the three pillars: profiles, inventories, economy/wallets, rewards, skills, professions, cooldowns, world blocks/entities, quests, scheduled tasks, caches and external plugin hooks.
- Define explicit test/production namespaces and reject ambiguous or missing scope.
- Prove that test actions cannot write production player data, balances, inventories, rewards, world state or scheduled work.
- Add owner-only, explicit activation with preview, confirmation, visible status and restart requirements where needed.
- Add safe shutdown/disable and cleanup; never delete production data as part of reset.
- Add isolation tests including reconnect, restart, crash/recovery and concurrent test/production activity.
- Keep activation blocked by default until all gates pass.

Acceptance: automated isolation tests pass, the owner can explicitly enable/disable Test Mode, and test state cannot leak into production or alter the live server.

### PP-05 — Private test-server acceptance

- Build and run the full test suite after source batches are complete.
- Inspect the packaged JAR and dependencies.
- Boot a disposable Paper server with isolated data and test configuration.
- Exercise Character & Skills, RPG and Survival as a real player, including persistence/restart.
- Verify Java and Bedrock paths where supported.
- Record logs, exact versions, test results and known limitations.

Acceptance: all three pillars pass the agreed private test checklist and Test Mode isolation is proven. This is not permission to deploy to MineKeep.

## Verification discipline

- Source edits and source-level tests may be prepared on this feature branch.
- Do not claim tests/builds passed unless they were actually executed and results captured.
- Do not merge, deploy, change the live server, migrate production data or activate production features without separate approval.
- If the current connector cannot run a build/test, mark it unverified and hand off the exact command for local execution.
