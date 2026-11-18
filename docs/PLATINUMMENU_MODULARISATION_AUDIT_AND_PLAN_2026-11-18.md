# PlatinumMenu Modularisation Audit and Refactor Plan

Date: 2026-11-18
Target branch: `feature/standalone-core-v2`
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

## Implementation progress on `feature/standalone-core-v2`

- **M-00:** the audit and source baseline are recorded above. The divergent OpenHands branch remains excluded.
- **M-01 (in progress):** `CharacterSkillsMenuComponent` owns defensive-copy slot contracts and sorted click resolution for Skills, Professions, Character Build nodes and specialisations. `PlatinumMenu` uses the shared contracts for rendering and click routing. Focused tests cover sorted routing, unused slots and defensive-copy behaviour.
- **M-02 (in progress):** the read-only presentation boundary now creates immutable skill cards/details, profession progression cards, Character Build node cards and specialisation cards. The build-node snapshot includes prerequisites, missing prerequisites, attributes, unlocks and current unlock eligibility. The specialisation snapshot includes sorted IDs, selected state and immutable attribute bonuses; `PlatinumMenu` now renders from those cards rather than separately joining service maps. The profession projection deliberately does not call `activeJob`, because that legacy-compatible accessor may migrate profile state; selection migration remains in the action/menu flow. Rendering consumes these snapshots while persistence and state-changing actions remain in `PlatinumMenu` and core services.
- **M-01 renderer seam:** `CharacterBuildMenuRenderer` now owns the Character Build inventory layout, display copy, build-node/specialisation presentation, skill/profession summaries and derived-attribute formatting. It receives only the profile, read-only/core service references and a three-operation presentation context (create the fixed page inventory, create a button, format legacy text). The private menu-page enum and inventory holder remain encapsulated in `PlatinumMenu`.
- **M-02 presentation continuation:** `CharacterProgressionMenuRenderer` now owns the Skills catalogue, individual Skill Detail screen and Professions catalogue presentation. It receives immutable skill/profession snapshots and explicit display inputs through a narrow context for inventory creation, item buttons, text formatting, progress bars and icon selection. `PlatinumMenu` retains module/profile checks, page creation, return-target routing, skill selection, active-job selection/clear confirmation, click handling, rollback and profile saves. Profession payout and daily-cap values are read by the coordinator and passed as display data; the renderer does not read plugin configuration or mutate profiles.
- **M-02 equipment mastery presentation:** `EquipmentMasteryMenuRenderer` now owns the equipped-item mastery overview and milestone reward-choice inventory layouts. It receives the existing mastery service and current item snapshots for read-only display. `PlatinumMenu` retains module availability checks, equipment-slot lookup, reward-click interpretation, reward selection, item replacement and player messaging. The renderer has no access to the plugin, profile persistence, or inventory event routing.
- **M-03 profile presentation:** `CharacterProfileMenuRenderer` now owns the self-profile summary and privacy/interface-preference screen layouts. It receives the loaded profile as read-only display input. `PlatinumMenu` retains profile availability checks, privacy/interface setting mutations, save/rollback handling and click routing. The renderer has no persistence or mutation authority.
- **M-03 RPG settings presentation:** `RpgSettingsMenuRenderer` now owns the seven administrative RPG settings layouts (systems, combat, survival, HUD feedback, mob ranks, advanced movement/AI and world scaling). It receives immutable display snapshots of config toggle values and a narrow button/text context. `PlatinumMenu` retains admin permission checks, config reads, click routing, save/rollback, live refreshes and all setting mutations. The renderer has no plugin/configuration or mutation authority. Focused constructor/slot validation tests were added; they have not been run.
- **M-03 player movement/HUD presentation:** `MovementHudMenuRenderer` now owns the player-facing Movement & Freerunning and HUD & Display Settings layouts. It receives immutable progression/ability snapshots and the player's four HUD preference values. `PlatinumMenu` retains module/profile readiness checks, config and skill reads, HUD preference reads, click routing, per-player toggle actions and messaging. Stable inventory slots and defensive snapshot copying have focused tests; no Bukkit event, permission, persistence or mutation authority moved into the renderer.
- **M-03 Survival status presentation:** `SurvivalMenuRenderer` now owns the player-facing Survival status layout for hydration, stamina, temperature, injuries/conditions, food illness, Blood Moon and Acid Rain. `PlatinumMenu` gathers the live profile/module/world state and passes a read-only snapshot; feature availability and all gameplay state remain authoritative in the existing services. Stable display slots and snapshot requirements have focused tests.
- **M-03 progression summary presentation:** `ProgressionSummaryMenuRenderer` now owns the Platinum level/XP summary layout. The coordinator retains profile readiness, progression-service lookup, page identity, return navigation and progress-bar calculation, passing only display values to the renderer. Focused snapshot/slot tests were added.
- **M-03 leaderboard presentation:** `LeaderboardMenuRenderer` now owns the metric selector, visibility indicator, live standings and empty-state layout. `PlatinumMenu` retains profile readiness, active skill/profession catalogue selection, live profile ranking, online-name resolution, privacy mutation, save/rollback and click routing. Snapshot tests protect the four metric slots, nine ranking slots and defensive copies.
- **M-03 achievement/title presentation:** `AchievementMenuRenderer` now owns the achievement milestone and title collection layouts. `PlatinumMenu` retains quest-service reads, achievement point totals, title selection, unlock enforcement and action routing. Snapshot tests protect stable slots, selection invariants and immutable entry lists.
- **M-03 quest/challenge board presentation:** `QuestBoardMenuRenderer` now owns the combined activity-board layout for quests, rotating challenges, activity summary and dungeon entry states. `PlatinumMenu` retains feature availability, authoritative quest/challenge state reads, prerequisite descriptions, profession lookup, dungeon feature gates and click actions. Focused tests protect the 13 quest slots, 25 challenge slots, feature-gate relationship and snapshot bounds.
- **M-03 Adventure hub and journal presentation:** `AdventureMenuRenderer` now owns the Adventure hub's seven feature cards, Bestiary and Exploration journal grids, and the compact checkpoint-racing/world-activity summaries. `PlatinumMenu` retains feature/module gates, profile/service reads, companion routing, vehicle checks and navigation. Focused tests protect stable slots, immutable snapshots and display-capacity bounds.
- **M-03 dungeon matchmaking presentation:** `DungeonLobbyMenuRenderer` now owns public/private lobby creation cards, own-lobby actions, public/invited lobby lists and nearby-player invitation presentation. `PlatinumMenu` retains safe lobby discovery, leader-name resolution, player proximity/world filtering, invitation payload construction and all lobby/join/start/cancel actions. Focused tests protect slot maps, lobby capacities and immutable invitation snapshots.
- **M-04 community hub presentation:** `CommunityHubMenuRenderer` now owns the main Community Hub layout, including party/guild controls, friend and teleport request indicators, mailbox, reports and moderation entry cards. `PlatinumMenu` retains module/profile readiness, service reads, permission decisions, online-name resolution, unread counts and every click/action path. Focused tests protect independent membership states, moderation flags and consistent request snapshots.
- **M-04 community group navigation and party travel presentation:** `CommunityGroupsMenuRenderer` now owns the Guilds/Factions/Territory hub layout and consent-based Party Travel layout. `PlatinumMenu` retains all membership/service reads, leader and requester name resolution, invitation ordering, group actions, territory claims, travel requests, consent decisions and countdown behaviour. Focused tests protect independent guild/faction states and consistent pending-invitation snapshots.
- **Coordinator size checkpoint:** `PlatinumMenu.java` is now 6,082 lines at this source checkpoint, down from 6,512 lines on the V1 baseline (430 lines fewer). The latest Community Hub, community group and party travel extractions reduced the coordinator from 6,126 to 6,082 lines. This is a source-size observation, not a build or runtime result.
- **Extraction guardrail:** `PlatinumMenu` still owns feature/profile availability checks, profile lookup, service selection, active-profession resolution, page identity, Bukkit event lifecycle, permissions, click routing, gameplay mutations and durable saves. The renderer does not receive the plugin, persistence service, module registry or event listener. This keeps the new boundary presentation-only and prevents it from becoming a second action authority.

## Immediate next step

Continue the player-facing audit with town/nation and diplomacy screens, then extract cohesive guild storage/bank, treasury and economy presentation seams. Companion management is already delegated to the Adventure module's owner-scoped catalogue; audit its action flow separately without duplicating that UI. The administrative RPG settings, movement/HUD, Survival status, progression summary, leaderboard, achievement/title, quest/challenge board, Adventure hub, Bestiary, Exploration, checkpoint-racing, activity, dungeon matchmaking, community group navigation and party travel presentations are now extracted behind narrow read-only contexts. Keep the central menu as the authority for event lifecycle, task cleanup, permissions, state changes, configuration writes and persistence. The remembered local OpenHands reduction must be reconciled before any attempt to reuse or merge that unpushed work.

Build and test verification for the current source changes has not been run; it remains pending for the user's planned verification pass.
