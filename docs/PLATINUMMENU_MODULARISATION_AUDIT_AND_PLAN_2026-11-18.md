# PlatinumMenu Modularisation Audit and Refactor Plan

Date: 2026-11-18
Target branch: `feature/v2-priority-pillars-test-mode`
Source baseline: `feature/standalone-core` at `8ac0aa42c18a74cbaa8d9a41b6c173ee3963f135`

## Findings

- The current `feature/standalone-core` version of `src/main/java/com/platinum/menu/PlatinumMenu.java` is **6,512 lines** (418,951 characters).
- The separate OpenHands/DeepSeek-related branch `fix/tombstone-compile-and-build-catalog` contains a **4,463-line** version of the same file.
- That branch's latest commit is `c3ee7e8ba21e0a8be0d8e80eac327c2de594c141`. Its 17 commits ahead / 3,865 behind comparison against `feature/standalone-core` shows the branches have diverged substantially. The compared changes do not include a `PlatinumMenu.java` extraction.
- The remote source therefore confirms some reduction from the 6,512-line version to 4,463 lines on the separate branch, but it does **not** confirm the remembered reduction to around 2,000 lines or a completed module split. The local OpenHands workspace may contain additional unpushed work; that cannot be inferred from GitHub.
- Existing extracted helpers on the current source branch include `CategoryMenuAvailability`, `MenuItemSafetyRules` and `MenuNavigationLayout`. These are useful seams, but they do not yet make the central menu modular.

## Refactor objective

Turn `PlatinumMenu` into a small, stable menu coordinator and event boundary. Move cohesive player-facing features into independently testable menu modules. Preserve current inventory layouts, menu identifiers/payloads, permissions, server-authoritative checks, persistence ordering, Java/Bedrock behaviour and all safety protections.

Do not split by arbitrary line ranges or simply move large blocks unchanged. Each extraction must have a clear responsibility, a narrow dependency surface and focused tests.

## Proposed module boundaries

1. **Menu core / coordinator** — event listener registration, lifecycle and task cleanup, access-item handling, inventory event routing, menu holder/page routing, shared navigation and a small context/API for modules.
2. **Character & Skills** — character build, derived-stat presentation, skill catalogue/details, professions, equipment mastery and related navigation. This is the first feature extraction because it directly supports priority pillar PP-01.
3. **RPG** — ability and combat settings, movement, HUD and RPG configuration screens; connect to the existing RPG services rather than duplicating calculations.
4. **Survival** — survival status, gathering/profession-facing screens and survival-specific actions; keep authoritative reward logic in core services.
5. **Adventure** — quests, dungeons, achievements, titles, bestiary, exploration, activities, vehicles and companions.
6. **Community** — groups, party travel, factions, towns/nations, settlements, diplomacy, guild storage/bank/challenges, property and community mail.
7. **Economy** — player trading, marketplace, shop/search/categories and sell-inventory transaction flow.
8. **Administration / diagnostics** — reports, moderation, developer centre and diagnostics, with permissions checked at action time.
9. **Shared menu components** — inventory creation, safe item/button construction, text/lore formatting, category availability, navigation and typed menu state/payload parsing.

The final package names and class split should be adjusted to match the existing service architecture after dependency tracing; this list is a responsibility map, not a mandate to create one enormous class per category.

## Safe extraction sequence

- **M-00 — Baseline and seam map:** record the exact source commit, line counts, method groups, callers, event entry points, page/payload contracts and tests. Do not merge the divergent OpenHands branch as a shortcut.
- **M-01 — Shared menu contracts:** establish the smallest module context and navigation/action contracts without changing visible behaviour.
- **M-02 — Character & Skills extraction:** move the cohesive character-build, skills, professions and equipment-mastery presentation/actions behind a dedicated module. Keep progression calculations and persistence in existing core services.
- **M-03 — RPG and Survival extraction:** split these as separate modules and connect them to the existing core services.
- **M-04 — Remaining feature groups:** extract Adventure, Community, Economy and Administration in separate, reviewable slices.
- **M-05 — Slim coordinator:** remove feature-specific rendering/action code from `PlatinumMenu`; leave only lifecycle, event routing and module dispatch.
- **M-06 — Verification:** run focused tests after each extraction, then the full Gradle suite, project-index check and private Paper acceptance. Confirm menu behaviour, permissions, inventory safety, cleanup and Java/Bedrock paths.

## Non-negotiable safeguards

- Preserve existing menu behaviour and user-facing labels unless a separately approved feature change requires otherwise.
- Keep server-side permission, ownership, region, module-availability and transaction checks at action time.
- Never move persistence or reward authority into presentation-only menu classes.
- Preserve task cancellation and pending-chat cleanup on quit/close/disable.
- Avoid circular dependencies between menu modules; share a small context/service API instead.
- Do not delete the old implementation until the extracted module is wired, tests pass and the old path is demonstrably unused.
- No live MineKeep changes, production data migrations, deployment, merge/release or Test Mode activation are included.

## Immediate next step

Trace and extract the Character & Skills menu slice first, after defining the minimal module context. The source is large enough that a staged refactor is warranted, but the remembered local OpenHands reduction must be reconciled before any attempt to reuse or merge that unpushed work.
