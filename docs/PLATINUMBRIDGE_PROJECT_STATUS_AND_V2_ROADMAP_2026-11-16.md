## Owner-approved next workstream — 2026-11-17

The Owner has approved the **V2 Player Experience Upgrade Workstream** as the next major development series. It prioritises a joined-up Character/Skills/Professions journey, shallow shared menu navigation, accurate HUD and combat-aware boss bars, per-item weapon mastery and stronger mob archetypes, shop rebalance and purchases for already-supported companions, curated world announcements, and a separately gated Test Mode isolation completion.

PX-01 source audit is complete and recorded in [PX-01 Character Source Audit](PLATINUMBRIDGE_PX01_CHARACTER_SOURCE_AUDIT_2026-11-17.md). The connected Character overview, exact stat-source attribution, configurable per-level skill-to-stat foundation, and branching skill-tree foundation (multi-parent prerequisites, ten built-in nodes and typed unlock entitlements) are source-implemented on `feature/standalone-core`; focused regression tests are authored but not yet run locally. The central AbilityService now enforces declared `ability:<id>` tree entitlements before activation and rechecks after pre-activation events; existing abilities without a declared entitlement retain their current access rules. Passive consumers and an actual implementation for the built-in trail-mark entitlement remain outstanding. Local build/test and Paper/Bedrock acceptance remain pending. The detailed batches, acceptance criteria, historical plugin-parity checklist, and estimate of **8 substantial working sessions (allowing a ninth for Test Mode)** are in [V2 Player Experience Upgrade Workstream](PLATINUMBRIDGE_V2_PLAYER_EXPERIENCE_WORKSTREAM_2026-11-17.md). The Owner explicitly prefers sustained sessions that work through large coherent batches without mini-reports, followed by one consolidated session report.

This work extends existing V2 services; it does not reopen frozen V1 or authorise live MineKeep changes, production data/configuration changes, merge, release or deployment. The narrow purchase flow for companions already supported by the existing system is re-approved; broad taming, mount and advanced vehicle expansion remains deferred. Test Mode remains blocked until isolation is proven.

---

# PlatinumBridge — Project Status and V2 Roadmap

**Reviewed:** 2026-11-16  
**Repository:** `platinumsoundz/PlatinumBridge` (private)  
**Active development branch:** `feature/standalone-core`  
**Reference branch:** `master` (preserved; not the active work line)  
**Project stage:** Platinum Core V1 closed; universal-platform V2 in progress  
**Release status:** Not release-certified

This is the current, plain-language status authority for the project. It supersedes older status statements in dated handovers, historical batch reports and older roadmap snapshots where they conflict. Those records remain available as development history.

## 1. Executive status

- **Platinum Core V1 is complete and closed.** V1 delivered the initial standalone Platinum Survival platform. Its feature scope is frozen; do not reopen V1 or add another V1 feature batch unless the Owner explicitly changes that decision.
- **V2 is the active development programme.** It expands the V1 foundation into the approved universal, modular Minecraft Paper platform. V2 is not starting from zero: substantial architecture and feature slices are already present in source, but many complete player journeys remain unfinished.
- **Latest locally verified source checkpoint:** `c7a3d6794e1be798d013b4ccafd7d865b48742a0`. The Owner ran `bash ./gradlew --no-daemon clean test build --console=plain` in Termux and reported **BUILD SUCCESSFUL** (57 seconds). Compilation, test compilation, test execution, JAR assembly, `check` and `build` passed at that checkpoint.
- That local build result does **not** prove Paper runtime behaviour, Java/Bedrock feature acceptance, a verified release artifact/checksum, or production readiness. The Termux native-integration environment warning is not a project compile/test failure.
- No live MineKeep changes, deployment, release, merge to `master`, or production data/configuration operation is authorised by this status update.

Do not assign an overall V2 completion percentage. The feature register contains many partial foundations, and a single percentage would imply a level of completion that has not been measured.

## 2. What V1 means — and why it is closed

V1 is the first-generation PlatinumBridge product focused on Platinum Survival: a standalone Paper plugin with the initial shared profile/progression, survival, combat, economy, shop, community, world, menu and operational foundations.

V1 is **closed as a product-development phase**. The later V2 roadmap is where further platform-wide features, expansions and deeper universal systems belong. The reliability work and verification performed around the V1 foundation do not create an open-ended V1 feature programme.

V1 closure is not the same as public release certification. The latest local Gradle build passed, but Paper startup/shutdown, real player journeys, Java/Bedrock compatibility and release sign-off remain separate evidence gates.

## 3. V2 product direction

V2 is one universal, modular Minecraft Paper platform delivered as one primary plugin JAR. Shared services should own player identity, progression, economy, item identity, permissions, objectives, encounters, parties, travel, UI and world ownership. Server owners should be able to select server profiles and independently enable or disable modules/features without breaking unrelated systems.

Target server profiles include Survival/SMP, RPG/MMO, towns/nations, factions, Hardcore/seasonal, Prison, Skyblock/OneBlock, Creative, minigames and custom hybrids.

Scope decisions that remain in force:

- The 5 Sleeves is on hold and excluded from the universal V2 roadmap. Preserve its prototype safely; do not add its mechanics, story or equipment to V2.
- Companion, mount and advanced vehicle expansion remains deferred unless the Owner explicitly reactivates it.
- Lite/Pro editions, licensing, payments and feature locking are undecided and not authorised.
- Cross-server features require a real proxy/shared-state adapter; the current standalone identity foundation is not cross-server support.
- Destructive world lifecycle operations and terrain-changing events must remain blocked until backup, protection, bounded execution and recovery are proven.
- Incomplete or unverified player features must remain disabled, unavailable or clearly marked Coming Soon.

## 4. V2 progress by phase

| Phase | Scope | Current position |
|---|---|---|
| 0 — Scope and source reconciliation | V2 plan, feature catalogue, source-to-feature audit | V2-00 documentation baseline is complete. The 30-family V2-01B crosswalk is complete. V2-02D records 90 stable feature IDs across 21 feature-owning modules, with all 35 registered module entry points reviewed. Deeper action-level, lifecycle, permission, persistence and runtime evidence remains open. The latest V2-01 source slice now routes Explorer Scope, Auto-Sell Chest and native spawner administrator checks through named capabilities, and hardens identity-safe module resource tracking; the repository-wide action sweep is still incomplete. |
| 1 — Universal core architecture | Module/feature registry, identity, transactions, permissions, API and configuration | V2-02A–D are source-complete at module/feature scope: 90 stable feature IDs across 21 feature-owning modules, and all 35 module entry points reviewed. V2-03 has typed identity/transaction/schema contracts, store-specific recovery design, Forge compensation and Guild Bank intent receipts; explicit staff actions can escalate eligible Forge/Guild Bank requests to durable MANUAL_REVIEW and reconcile them to REFUNDED/COMMITTED only when exact durable refund/transfer receipts already exist. These actions update journal status only; they do not issue money transfers. Store-level persistence fault injection now covers fail-closed rollback for both journals. Pure Forge and Guild Bank receipt-verifier seams now isolate provider lookups; focused tests inject exact/missing receipts, unsupported providers and provider exceptions while asserting exact transaction/transfer identity. These tests are authored but unrun; inventory-side failure injection, end-to-end service transaction rollback and any actual compensation/replay remain open. V2-04 has API 1.1, capability convergence, events and a transactional config-reload coordinator; HUD refresh and Explorer Scope range/cooldown now have service-owned prepare/apply/verify/rollback participants. Remaining reload owners and full action-route acceptance remain open. |
| 2 — Player journey and interface | Profiles, onboarding, menus, HUD, accessibility and server setup | Existing onboarding/privacy, spawn modes, UI/HUD ownership and access-item safety remain. FND-01 has a durable shared console/in-game setup session; FND-02 has the initial canonical questionnaire; FND-03 has a read-only catalogue over existing capability/module/feature registries. These source slices are not yet locally built/tested or runtime-accepted. The complete player journey, accessibility/localisation, remaining menu/inventory safety and Java/Bedrock acceptance remain unfinished. |
| 3 — RPG, combat and items | Character progression, combat/abilities, equipment and crafting | V2-08 has a canonical stat provider, configurable skill catalogue and configurable character-build nodes/specialisations; V2-09 has cooldown/pipeline safety foundations; V2-10 has canonical metadata for selected items and an existing EquipmentMasteryModule. Stat/build consumers, complete ability/combat loops, wider equipment/crafting and balance remain open. |
| 4 — Survival, professions and creatures | Survival, gathering, jobs, mobs, ecology and loot | Existing survival/profession/mob foundations have received targeted safety improvements. GatheringChainService already contains bounded tree-felling and connected-ore paths with separate gates, and Woodcutter/Forager entries already exist. The remaining work is restart-safe anti-farm behaviour, protection-plugin compatibility, full resource/job loops, creature/ecology breadth, content and balance — not reimplementing the existing gathering paths. |
| 5 — Quests, exploration and repeatable content | NPCs, quests, travel, dungeons, challenges and endgame | Dialogue safety, party travel, dungeon public/private lobbies and matchmaking, dedicated-instance lease/provider/routing/recovery source slices, objective/boss/reconnect/revival rules, weekly and community challenges, vanilla boss stewardship and landmark hooks exist. Remaining work includes broader tournament/target-range/treasure activities, challenge-editor UX, third-party isolation limits, disposable-Paper instance acceptance and full travel/quest journeys. |
| 6 — Economy, ownership and community | Marketplace, parties, guilds, factions, towns, land and social | Marketplace/mailbox receipt gates, party/guild roles and leadership, party/guild chat, guild storage/progression, factions, towns/nations, diplomacy, territory, taxes/upkeep, war PvP and five-minute siege capture, treasury receipts/history and persistent social blocks have source slices. Remaining work includes richer siege/recapture, treasury governance, complete marketplace stalls/auctions/orders, housing/claims breadth, messaging/community tools, cross-system recovery and multiplayer/Paper acceptance. |
| 7 — World operations and networking | Dynamic events, world lifecycle and multi-server support | Event persistence hardening and read-only world lifecycle preflight/path resolution exist. The world executor is not wired; create/reset/import/export/delete remain unavailable. V2-24 has server identity and readiness diagnostics only: no concrete proxy adapter, shared-state transport or global transaction authority is implemented. |
| 8 — Administration, developer ecosystem and release | Recovery tools, API/content packs, compatibility and release engineering | Read-only recovery inspection, API 1.1 boss event, bounded data-only content-pack loader and Java 25/Paper 26.1.2 compatibility declaration exist. Staff reconciliation, complete extension tooling, actual Paper/Java/Bedrock compatibility and performance acceptance, migration/restore rehearsal and release certification remain open. |

## 5. V2 batch register — completed source slices and remaining work

The labels below describe source/documentation progress, not runtime certification.

## 5A. Existing V2 work that must not be rebuilt

These are important source facts from the active branch and the dated V2 evidence. They are easy to miss if the older archive is read as a list of features still waiting to be ported.

| Existing active-source work | Correct next step |
|---|---|
| **Equipment Mastery** — `EquipmentMasteryModule` is registered, with menu/configuration wiring. | Audit its per-item XP/levels, bonuses, transfer behaviour and item metadata. The archive review identified restart-resetting player-placed-block anti-farm tracking; replace that with a restart-safe design and verify durability, projectile and armour calculations. |
| **Tree felling and connected-ore gathering** — `GatheringChainService` contains bounded paths, separate feature gates and profession integration; Woodcutter and Forager are registered. | Harden restart-safe anti-farm state, protection-plugin cancellation, chunk/work bounds, replanting edge cases, profession rewards and balance. Do not create a duplicate gathering engine. |
| **Dungeons and challenges** — source now covers lobbies, matchmaking, instance leases/provider/routing, first-party protections, recovery inspection, objectives, reconnect/revival rules and multiple weekly/community challenge types. | Finish the still-open tournament/activity catalogue and challenge-editor experience, then run disposable Paper instance and multiplayer acceptance. Do not describe current shared-world challenges as production-certified private instances. |
| **Groups and settlements** — party/guild/faction/town/nation roles, diplomacy, territory, taxes/upkeep, siege and treasury receipt/history slices already exist. | Complete richer siege/treasury/social journeys, cross-system recovery and Paper multiplayer acceptance; do not rebuild parallel group, territory or economy authorities. |
| **World operations and networking** — safe read-only preflight/path resolution and server identity/readiness contracts exist. | The actual world executor and concrete proxy/shared-state adapter are still missing. Readiness diagnostics are not operational support. |


| V2 batch | What is already in source | What remains |
|---|---|---|
| **V2-01 — Source-to-feature audit** | Parts 1–9, 30-family source classification, feature crosswalk, package/config/route/capability/persistence evidence, and follow-up audits V2-01C onward through post-commit action areas. | Close remaining action-level permission and lifecycle/resource traces; reconcile any residual feature rows; attach executed test, Paper and Java/Bedrock evidence. |
| **V2-02 — Module/feature architecture** | Feature registry, HUD/Atlas migration, read-only readiness/dependency diagnostics, read-only server-profile preset preview, module resource ownership review and feature-level adoption (**90 stable IDs across 21 feature-owning modules; all 35 registered module entry points reviewed**). | Runtime lifecycle/fault-injection proof, any remaining bootstrap-owned feature gates and full integration acceptance. |
| **V2-03 — Shared data and recovery contracts** | Typed identity/transaction foundations, schema migration framework, typed economy operations, store-specific recovery matrix, Forge compensation journal, Guild Bank request receipts and read-only recovery/receipt inspection. | Service-level Bukkit inventory/world fault injection, explicit staff reconciliation actions, provider failure acceptance and restart/recovery drills. No global transaction coordinator is planned. |
| **V2-04 — Permissions, API, events and configuration** | Capability descriptor/command convergence slices, public API/event foundations, typed config definitions and service-owned prepare/apply/rollback/verify reload for the first setting. | Finish the complete command/menu/NPC/service action matrix, remaining reload participants, negative permission tests and API compatibility acceptance. |
| **V2-05 — Identity, profiles and onboarding** | Profile lifecycle/onboarding progress, privacy preferences, first-join/recovery flow, transaction-safe onboarding rollback, guided owner setup wizard and player help directory. | Finish the full first-player journey and remaining setup content such as starter-kit receipts, information points, portal/server selection and reusable NPC hub templates where approved. |
| **V2-06 — UI, HUD and accessibility** | Menu/UI ownership audits, persistent interface preferences, reduced-motion/title work, shared transient HUD coordination and menu access-item hand-swap protection. | Finish accessibility/localisation and Java/Bedrock fallbacks, complete route and inventory-safety coverage, third-party scoreboard coexistence and in-game acceptance. |
| **V2-07 — Spawn and server setup** | Custom spawn and spawn-mode foundations, first-join/respawn routing, guided setup wizard and onboarding help. | Finish the complete server-mode selection/configuration journey, remaining setup integrations and recovery/rollback acceptance. |
| **V2-08 — Character progression** | Character stat provider, configurable skill definitions/XP curves and configurable character-build nodes/specialisations. | Connect stats/builds to gameplay consumers; complete class/build progression, caps/overflow, repeatable prestige and balance/acceptance. |
| **V2-09 — Combat and abilities** | Cooldown arithmetic safety and ordered combat-modifier pipeline groundwork. | Complete shared ability activation, defensive actions, combat states/PvP rules, status effects, training and full balance/permission/protection acceptance. |
| **V2-10 — Equipment and crafting** | Canonical metadata/tags for selected built-in items; Forge foundations; **EquipmentMasteryModule, menu and configuration path already exist in active source**. | Reconcile and harden existing per-item mastery (restart-safe anti-farm tracking, bonus/transfer/durability/projectile tests and balance); then complete broader rarity/affixes/enchantments/repair/crafting/loadouts and item-conservation acceptance. Do not reimplement the existing mastery module. |
| **V2-11 — Survival and environment** | Stamina value/eligibility safety and existing survival/medical/environment foundations. | Complete condition lifecycle, shelter/weather/food/water systems, seasons and safe reversible environmental events. Drought/Flood/Meteor terrain changes remain blocked pending world-change journalling and rollback. |
| **V2-12 — Professions and resources** | Stable profession identity/migration; existing profession XP; **GatheringChainService already contains bounded tree-felling and connected-ore paths with separate feature gates; Woodcutter and Forager are registered**. | Harden restart-safe anti-farm tracking and protection-plugin/event compatibility; complete resource regeneration, nodes, job loops, contracts/orders, quality/seasons and player acceptance. Do not rebuild the existing tree-felling/vein-mining paths. |
| **V2-13 — Mobs, ecology and loot** | Mob-rank/weight safety, boss encounter foundations and existing bestiary/companion foundations. | Complete archetypes, population/ecology/factions, loot, taming and reusable encounter content. Companion expansion remains deferred unless reapproved. |
| **V2-14 — Quests, dialogue and NPCs** | Dialogue-session expiry safety and existing quest/objective/NPC foundations. | Reusable NPC schedules/behaviours, authoring, full quest chains, branching dialogue, sharing and offline/restart-safe rewards. |
| **V2-15 — Exploration and travel** | Atlas/waypoint safety, party-travel eligibility/consent and shared interruptible teleport countdown integration. | Complete Wayfinder unlock/return, homes/warps/TPA/RTP/back, dimensions, safe landing and full travel acceptance. |
| **V2-16 — Dungeons and challenges** | Public/private lobbies and matchmaking; P3-01–P3-07 lease registry, approved-template Paper provider, routing, return points, first-party protections, command guards and staff-reviewed orphan recovery; P4 objectives/boss checkpoints; P5 interruption/reconnect/revival rules; P6 weekly fishing/marksman/night-watch/bullseye/parkour/puzzle/community challenges; P7 race and Dungeon Delver; P8 deterministic tournament bracket rules. | Finish tournament registration/scheduling/disconnect and synchronized race flows, target-range arenas/accuracy leaderboards, treasure hunts/timed survival arenas, challenge-editor UX and bounded third-party isolation. Run disposable Paper instance creation/entry/exit/restart/reconnect/isolation/recovery and multiplayer acceptance. Instance gameplay remains disabled by default. |
| **V2-17 — Vanilla loops and endgame** | Immutable boss-defeat event; opt-in Dragon and disabled-by-default Wither stewardship with atomic shared ledger; allowlisted/idempotent discovery for Nether Fortresses, Bastions, End Cities, End Gateways and Strongholds; weekly Landmark Explorer. | Player-facing boss contracts/rewards, broader raids/monuments/trial chambers/ancient-city and structure journeys, broader discovery catalogue, offline replay/recovery and reward acceptance. |
| **V2-18 — Economy and marketplace** | Mailbox delivery ordering audit, durable payment-receipt gate for marketplace settlement and read-only settlement recovery evidence. | Physical stalls, auctions/buy-sell orders, full stock/pricing/parcel journeys and crash/concurrency/provider acceptance. Ambiguous settlements must remain reserved for manual review. |
| **V2-19 — Parties, guilds, factions and towns** | P1–P7 party/guild roles, leadership, chat and invite-expiry; P8 guild progression; P9 guild item storage; P10–P12 factions, towns/nations, diplomacy, tax/upkeep; P13 territory, treasury contribution/withdrawal and war PvP/siege effects; P14 continuous five-minute siege-presence rule; P15 durable treasury history/receipts and UI. | Richer siege objectives/recapture, treasury governance and spending categories, service/Paper integration and recovery tests, complete player GUI journeys and cross-server consistency after V2-24 transport. |
| **V2-20 — Land and settlements** | Property backup rotation hardening. | Full claims/subdivisions/trust/flags/rent/rollback, housing, functional buildings, residents and settlement simulation. |
| **V2-21 — Social and community tools** | Persistent social blocks, bilateral contact enforcement and private block history. | Complete private messages/channels, profiles, noticeboards, reports/appeals, polls, suggestions, recruitment and community events. |
| **V2-22 — Dynamic events** | Event Director persistence/backup-rotation hardening and existing bounded event foundations. | Broader event catalogue, participation/announcements/contribution/recovery, reversible regional changes and restart acceptance. |
| **V2-23 — World lifecycle** | World lifecycle source audit, read-only create/import/export/reset/delete preflight and managed-world path resolver. | Actual safe world executor, verified backup provider, transaction index, rollback, bounded async execution and disposable-world acceptance. Destructive operations remain blocked. |
| **V2-24 — Multi-server and proxy** | Typed server/network identities, standalone fallback, adapter-neutral transport/transaction-authority contracts and read-only `/platinum platform` readiness diagnostics. | Select the proxy target and shared-storage strategy; build the concrete proxy adapter, durable transport and global transaction authority; then cross-server profiles/economy/groups/transfers and failure/reconnect acceptance. Until then, all state remains server-local. |
| **V2-25 — Administration and operations** | Read-only staff recovery and Dragon stewardship inspection. | Staff-reviewed reconciliation/compensation actions, complete operations centre, monitoring, maintenance/emergency controls, backup/restore and anti-exploit coverage. |
| **V2-26 — API, extensions and content packs** | Public API 1.1 boss event; bounded namespaced data-only content-pack loader and manifest foundations. | Broader stable extension lifecycle/contracts, dependency resolution, schema/content validation tooling, sample packs, developer diagnostics and distribution. No script/class execution is part of the current data-only loader. |
| **V2-27 — Compatibility and release engineering** | Declared Java 25 / Paper 26.1.2 compatibility snapshot and release gate inventory. | Actual Paper version matrix, Java/Bedrock device acceptance, optional adapter matrix, performance/security testing, migration/restore rehearsal, release documentation and Owner sign-off. Lite/Pro/payment work remains unapproved. |

## 6. Recommended V2 order from here

Continue on the existing active branch and keep changes small and dependency-aware. The sensible order is:

1. **Close the remaining foundation audit gaps:** command/action permissions, module resource ownership, persistence failure injection, provider recovery, config reload coverage and setup rollback.
2. **Finish the complete player journey:** V2-05/06/07 route coverage, accessibility, inventory safety, onboarding and spawn/setup acceptance.
3. **Complete the core playable RPG loop:** V2-08/09/10 progression → combat → equipment → rewards, with stats connected to actual gameplay.
4. **Complete repeatable world gameplay:** V2-11/12/13 survival, gathering, professions, mobs and rewards; then V2-14/15 quests, NPCs and exploration.
5. **Finish social and multiplayer activities:** V2-16 through V2-21 dungeons, endgame, economy, groups, territory, land and community.
6. **Finish operations and platform scale:** V2-22 through V2-27 events, world lifecycle, proxy support, administration, developer ecosystem and release engineering.
7. **Run formal verification gates:** clean Gradle build/tests on the current source, JAR inspection/checksum, disposable Paper 26.1.2 lifecycle and recovery drills, real player acceptance, Java/Bedrock matrix, performance/security checks and Owner release decision.

This is the recommended dependency order, not an instruction to enable unfinished systems or skip verification.

## 7. Archive and legacy feature handling

The 2026-11-13 archive review remains historical evidence. Its candidate ideas — including per-item Equipment Mastery and expanded tree-felling/vein-mining/gathering behaviour — must be reconciled against the current source and V2 Feature Register before any further implementation. Do not blindly copy old branches or count an archived proposal as delivered. Preserve the 5 Sleeves prototype without expanding it under V2.

## 8. Verification and release gates

| Evidence level | Current position |
|---|---|
| Source implementation | Many V2 slices are present; many catalogue journeys remain partial. |
| Local Gradle build/tests | **Passed at the reported checkpoint** `c7a3d679` using the Owner's Termux run. |
| JAR assembly | Gradle `jar` task passed in that build; separate artifact inspection/checksum is still outstanding. |
| CI | Not used as proof for the latest local pass; previous runner failures must not be treated as a code result. |
| Paper startup/enable/disable/restart | Not yet certified by this checkpoint. |
| Feature/player acceptance | Open by feature; no broad end-to-end V2 acceptance is claimed. |
| Java/Bedrock compatibility | Open; declarations and abstractions are not device acceptance. |
| Production/live MineKeep | No change or deployment authorised/performed. |
| Public release | **Not ready / not certified.** |

A successful compile is not a successful runtime. Runtime startup is not full feature acceptance. A test JAR is not a release. Each gate needs its own evidence and explicit approval.

## 9. Working rules

- Continue source and documentation work on `feature/standalone-core`; preserve `master` as the legacy/reference line.
- Do not create task branches, merge, release, deploy, install to MineKeep or change live settings/data without explicit Owner approval.
- Do not run builds/tests/CI or produce/publish artifacts unless the Owner authorises that verification step. The 2026-11-16 local build result is historical evidence supplied by the Owner.
- Do not enable trade, tombstones, dungeon instances, world lifecycle operations or other gated features merely because source exists.
- Keep the append-only economy journal and its 64 MiB guard; journal compaction remains disabled unless a separately reviewed and approved recovery design proves it safe.
- No unexpected paid services, licensing or commercial split.
- Record source status, build evidence, runtime evidence and player acceptance separately.


## 11. Finalised position and agreed next-work checkpoint — 2026-11-16

The V2 source/roadmap reconciliation is now treated as the agreed planning baseline. V1 remains closed; V2 is already in progress and must be continued from existing source rather than restarted. The authoritative concise handover is [Finalised V2 Position and Next Work Checkpoint](PLATINUMBRIDGE_FINALIZED_V2_POSITION_AND_NEXT_WORK_2026-11-16.md). It records the fixed decisions, confirmed implementation boundaries, dependency-aware remaining-work sequence and verification limits. The immediate priority is to finish the remaining V2-01/V2-03/V2-04 permission, lifecycle, recovery and configuration-authority gaps before completing the player journey and connecting the RPG vertical. Existing EquipmentMasteryModule, GatheringChainService, dungeon/instance, groups/territory/treasury and world/network foundations must be extended, not duplicated.

## 10. Source-of-truth document order

1. **This document** — current project status and V2 roadmap.\n2. [Finalised V2 Position and Next Work Checkpoint](PLATINUMBRIDGE_FINALIZED_V2_POSITION_AND_NEXT_WORK_2026-11-16.md) — agreed decisions and next-work sequence.
2. [README](../README.md) — project overview and navigation.
3. [Active Work](ACTIVE_WORK.md) — chronological source-development log and immediate handover.
4. [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md) — detailed dependency order and batch specifications.
5. [V2 Feature Register](PLATINUMBRIDGE_V2_FEATURE_REGISTER.md) — family-by-family source status and evidence links.
6. [Release Readiness](RELEASE_READINESS.md) — build/runtime/feature/release gates.
7. [V1 Closeout and V2 Handover](V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md) — historical V1 boundary and V2 transition.
8. [Archive Review](PLATINUMBRIDGE_V2_ARCHIVE_REVIEW_2026-11-13.md) — preserved candidate disposition.
9. [Platinum Core V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md) — historical reliability/source evidence; not an open V1 roadmap.
## 14. Owner-approved V2 workstream — Founding, Setup and Test Mode

On 2026-11-16 the Owner approved the planning direction for a unified founding/setup assistant, safe administrative Control Catalogue, isolated Test Mode, future collaborative founding/voting and Kingdom Hub journey. This is an approved roadmap direction, **not implemented feature status**.

Decisions: future voting = **mixed**; onboarding = **console and in-game using one shared saved session**; Test Mode visibility = **safe**; initial operating model = **solo owner**, with collaborative founding disabled. Test Mode is planned as the initial default, subject to owner confirmation, and must use isolated test data so test balances, items, transactions, purchases, permissions, properties and progression never contaminate Normal Mode.

**Bedrock-first requirement:** Bedrock mobile/touch and controller playability is a core design and acceptance requirement. Keep gameplay server-authoritative and favour vanilla-compatible interactions, concise tap/select UI, and chat/command fallbacks. Do not assume Java inventory menus are equivalent on Bedrock. Bedrock forms, custom packs/mappings, proxy integrations and other Geyser-dependent capabilities are conditional on what MineKeep actually exposes. The MineKeep-managed Geyser/Floodgate proxy must not be modified or duplicated by installing backend jars without separate evidence and approval. Verify the actual MineKeep Paper/Java runtime; the repository's configured Paper 26.1.2 / Java 25 target is not runtime proof.

Extend existing V2-07 setup/spawn, V2-02 profile previews, V2-04 capability/configuration contracts, V2-03 persistence/recovery and existing UI/platform abstractions. Do not duplicate these systems. The detailed scope, source mapping, work packages and acceptance criteria are in [the Founding/Setup/Test Mode/Bedrock-first plan](PLATINUMBRIDGE_V2_FOUNDING_SETUP_TEST_MODE_AND_BEDROCK_FIRST_PLAN_2026-11-16.md).

Suggested work order: shared durable console/in-game setup session → full questionnaire → safe Control Catalogue → proven isolated Test Mode → protected approval integration → shared voting service (disabled initially) → mixed vote policy → Kingdom Hub journey → MineKeep Bedrock acceptance. No source changes, live server changes or deployment are included in this planning approval.


## 15. FND-04 Test Mode isolation gate — source foundation only

FND-01 shared setup session, FND-02 initial questionnaire and FND-03 read-only Control Catalogue are source-implemented but remain unbuilt/unaccepted. FND-04 now adds a fail-closed `TestModeIsolationRegistry`: all required data/authority subsystems begin unverified, and readiness requires each to be proven isolated or explicitly disabled in Test Mode. This registry does not switch modes or redirect stores; Test Mode is not implemented and must not be activated.

The source audit identified an existing owner-tester join path in `PlayerProfileModule` that previously modified the owner's real profile progression and native economy balance while attaching tester permissions. FND-04E removed the automatic join-time mutation calls, and FND-04G removed the now-unreferenced private max-progression/top-up routines. The configured owner's scoped permission attachment and legacy offline restore/reconciliation path remain. This does not create isolated test data; the owner-tester boundary remains unverified. Focused tests have been added but not run. No build/runtime/Bedrock/MineKeep verification is claimed.


FND-04B source audit confirms that economy, profiles, community/mail, guild storage/bank requests, properties, trade escrow, marketplace, shop, tombstones and dungeon runs/instances currently use separate live persistence paths. There is no common Test Mode namespace or universal scope-aware store router. World and external plugin data remain unresolved. All these boundaries remain unverified; Test Mode is unavailable. See the detailed plan for the path inventory.


FND-04C expanded the isolation registry and source inventory to include companion purchases, forge compensation, Atlas exploration/rewards/waypoints, population/NPC repositories, world events, boss stewardship, audit/moderation, tombstone transaction journals, dungeon instance/world lifecycle, skills/gathering/quests/loadouts and external plugin/generated-world state. These all remain unverified blockers; Test Mode remains unavailable.


FND-04E safety change: the verified owner's join path no longer automatically modifies live profile progression/unlocks or native economy balance. Existing scoped owner permission attachment remains controlled by owner identity and tester config. Legacy restore/reconciliation remains available for older sessions. This is not isolated Test Mode; owner-tester isolation remains unverified and the activation gate remains blocked.


FND-04F expanded the audit to native player data/ender chests, world chunks/generated world files, server configuration/setup approvals, resource-pack/client delivery, scheduled tasks/caches/in-memory state and external economy/network provider state. Additional store owners include companion purchase, audit JSONL, Atlas reward/waypoint/discovery, Forge compensation, population extraction/NPC repositories, boss stewardship, guild storage/bank requests, moderation, property cache/recovery, setup approval/audit/transaction/config backups, shop order/sale ledgers and spawn-village blueprints. See [FND-04F Native and Cross-Cutting Test Mode Boundary Audit](FND-04F_NATIVE_AND_CROSS_CUTTING_TEST_MODE_BOUNDARY_AUDIT_2026-11-16.md).

FND-04H added an immutable `TestModeStorageScope` value; FND-04I added a safe plugin-relative scoped path resolver and scope-aware constructors for Atlas discoveries, waypoints and reward claims. FND-04J carries one captured scope through `ModuleRegistry` into every `ModuleContext`, and `ExplorerModule` passes that scope to the Atlas stores. The production Platinum bootstrap still uses LIVE by default. The Atlas adapters are not currently selected in a Test Mode session, and all global activation boundaries remain unverified. Focused tests have been added but have not been run.

No Test Mode controller, owner mode switch, global store router, player/world isolation environment or external-provider adapter exists. Test Mode remains unavailable. No local build/test, Paper runtime, Bedrock device or MineKeep verification is claimed.




FND-04K added scope-aware path constructors and module wiring for companion-purchase and population-extraction journals, with focused separation tests. Adventure and Population modules now explicitly disable themselves when a TEST scope is supplied because their remaining player/entity/inventory/NPC/world/recovery state is not isolated. This is deliberate fail-closed behaviour; neither gameplay subsystem is considered isolated or enabled in Test Mode. Tests/build/runtime checks remain unrun.



FND-04L added a scoped Forge compensation-journal path and a Forge Test Mode fail-closed guard. Forge remains disabled/unverified in TEST scope because its player profile/XP, economy, inventory, item identity and recovery dependencies are not isolated. Focused tests were added but not run.



FND-04M added scope-aware spawn-village blueprint and property-claim paths, plus fail-closed Test Mode guards for both modules. Their world block edits, claims/protection, homes, furniture, siege and rollback state remain unisolated, so both are disabled under TEST scope. A property store separation test was added but not run.



FND-04N adds an unconditional global barrier: ModuleRegistry refuses TEST scope until the complete isolation assessment and activation gate are integrated. This prevents a partially scoped module graph from running against LIVE dependencies. Existing bootstrap remains LIVE-only. A focused test was added but not run.



FND-04O added scoped shop order/sale ledger paths and a fail-closed ShopModule guard. Shop gameplay remains unavailable in TEST scope because wallet, inventory, item delivery, auto-sell and recovery paths are not isolated. A focused test was added but not run.



FND-04P added scope-aware player profile persistence through the store/service/module stack, including backup/temp/export paths, with separation tests. PlayerProfileModule is disabled under TEST scope because owner identity, tester permissions, imports/exports, reconciliation and lifecycle side effects remain unverified. This is not yet a usable Test Mode profile service.



FND-04Q added scoped native economy balance/journal storage and a fail-closed EconomyModule guard. The economy module remains disabled under TEST because audit trails, profile-linked transfers, risk monitoring and external-provider state are not isolated. A focused test was added but not run.



FND-04R added scoped append-only audit log storage and a separation test. Setup approvals, moderation, owner/security records and external audit integrations remain separate unverified boundaries; the audit adapter alone does not mark them isolated.



FND-04S added scoped community/moderation document paths and a separation test. CommunityModule remains disabled in TEST because guild/party/mail/moderation, faction/town/nation, storage/banking, treasury and scheduled settlement paths remain unisolated.

## FND-04T — trade, marketplace, guild-bank and tombstone transaction storage scope — 2026-11-16

Added captured-scope path resolution for the player trade escrow ledger, marketplace ledger and Guild Bank request journal. `PlayerTradeService` now uses the scope carried by its `ModuleContext`; `GuildBankService` receives the same immutable scope from `MarketplaceModule`. Existing LIVE paths remain unchanged.

`TradeModule` and `MarketplaceModule` explicitly refuse TEST startup. This is required because the transaction paths still touch server-managed player inventories and item PersistentDataContainer markers, `Player#saveData`, marketplace mail/parcels, economy settlement, guild treasury state, delayed settlement and restart recovery. A scoped YAML journal alone is not enough to isolate those effects.

`TombstoneRepository` and `TombstoneTransactionJournal` now provide explicit scope-aware constructors while preserving LIVE-default constructors. Added `TombstoneScopedStorageTest` for record and transaction-journal separation between LIVE and a distinct TEST session. This is storage-adapter support only: there is no integrated tombstone gameplay module or proof that player inventory, world marker/block state, delivery and recovery are isolated.

No subsystem is marked ISOLATED by this batch. The global `ModuleRegistry` TEST-scope barrier remains unconditional. Tests were added but not executed; no build, runtime, Bedrock or MineKeep verification was performed.


## FND-04U — dungeon history, return anchors and challenge moderation scope — 2026-11-16

Added explicit scope-aware constructors for `DungeonRunStore`, `DungeonInstanceReturnStore` and `PlayerChallengeGovernance`. Their primary, backup and temporary files now resolve beneath the captured TEST session namespace while preserving the historical LIVE paths. `QuestModule` passes its immutable `ModuleContext` scope to these stores and refuses to start quests, dungeons, arenas and endgame in TEST scope. The guard runs before challenge-store loading, dungeon recovery and orphan-entity cleanup.

Added `DungeonScopedStorageTest` covering separation of run history, instance return anchors and player-created challenge governance between LIVE and two independent TEST sessions.

This does not isolate the actual Bukkit world, player inventories, entity/PDC state, profile/quest rewards, NPCs, scheduled callbacks or external instance/world providers. The dungeon wave activity uses loaded server terrain and shared player/profile state; no isolated disposable dungeon world is available from this work. The quest/dungeon module remains disabled in TEST and no isolation status is promoted. The global `ModuleRegistry` TEST barrier remains unconditional. Tests were authored but not run; no build or runtime verification was performed.


## FND-04V — event director and boss stewardship scope; survival module guard — 2026-11-16

Added scope-aware storage to `EventDirectorStore` for event schedules, participation and reward claims. `SurvivalModule` passes its captured context scope to the store and now blocks TEST startup before loading event history, initialising player survival state, registering recipes/listeners or scheduling world/event tasks. This is necessary because survival effects, medical stations, event mobs/drops, player state and event rewards are not isolated.

Added scope-aware constructors through `BossStewardshipLedger`, the Dragon/Wither ledger facades and their endgame services; `QuestModule` passes the captured scope to those services. The wider QuestModule remains fail-closed in TEST as recorded in FND-04U, so this does not enable boss progression or world interaction in Test Mode.

Added `EventDirectorScopedStorageTest` for separation of event schedule/reward-claim storage between LIVE and independent TEST sessions. No boss or event subsystem is marked ISOLATED: actual world state, player state, spawned entities, item drops, event reward/profile effects and scheduled work still require end-to-end isolation and acceptance. The global `ModuleRegistry` TEST barrier remains unconditional. Tests were authored but not run; no build/runtime verification was performed.


## FND-04W — bootstrap-owned gameplay and task lifecycle boundary — 2026-11-16

A second bootstrap audit found important gameplay services that sit outside the registered module graph. `TombstoneService` is created in the global events bootstrap and directly captures vanilla death drops, writes durable tombstone records, places protected world markers and restores items into vanilla player inventories. It now receives the exact immutable `ModuleRegistry.storageScope()` value and rejects TEST scope until vanilla player data, world marker state and claim/restart recovery can be isolated. A focused pure guard test covers LIVE acceptance and TEST rejection.

`TeleportCountdownService` also receives the registry scope. It refuses to begin player/world teleport operations in TEST scope; a focused guard test covers both scope outcomes. This prevents shared-world movement from silently crossing the Test Mode boundary.

The plugin now constructs `ModuleRegistry` immediately after configuration loading, before legacy mechanics, rewards, progression bootstrap and dungeon recovery. Its immutable scope is then passed to the dungeon instance bootstrap, which explicitly skips loading the LIVE lease registry or creating a world provider under TEST scope. This closes an ordering hole where live gameplay bootstrap could run before the registry's global TEST barrier had a chance to reject activation. `ModuleRegistry.storageScope()` is now the single scope accessor for bootstrap-owned services as well as registered modules.

**Remaining bootstrap gap:** the two-argument `ModuleRegistry` constructor still defaults to LIVE, and no owner-controlled Test Mode selector or durable activation workflow exists. Legacy `MechanicsManager`, `RewardsManager`, progression services, menus, player quality-of-life and several global command/event services still need explicit scope-aware review before a future TEST scope can be selected. The unconditional registry TEST barrier remains in place; this batch does not enable Test Mode.

**Task ownership audit:** module-owned timers/delayed work should use `ModuleContext` so partial startup rollback and module shutdown cancel them. The source scan also found older direct scheduler paths in legacy mechanics, menus, quest dialogue, spawn/community callbacks and mob-profile callbacks. Marketplace join recovery and player-trade retry recovery were rechecked in the current source and already use their owning `ModuleContext`; they are not counted as outstanding escapes. Some global services have their own `AutoCloseable` shutdown owners (UI, audit and runtime health); the remaining direct callbacks still need explicit task handles, failure handling and cancellation. This list is a follow-up audit inventory, not a claim that every callback has been migrated. Tests were authored but not run; no build, runtime, Bedrock or MineKeep verification was performed.


## FND-04AM — diagnostic report isolation — 2026-11-16

Scoped `DiagnosticService` report persistence by immutable storage scope; TEST reports resolve under a session UUID namespace while LIVE retains the old path. The main bootstrap captures one LIVE scope before constructing diagnostics and shares it with `ModuleRegistry`. Runtime health monitoring is restricted to LIVE until configuration/storage observations are scope-aware. Focused test authored but not run. This does not isolate server logs, shared config, setup recovery or external diagnostics; Test Mode remains blocked.

## FND-04AN — setup wizard session isolation — 2026-11-16

Scoped the durable setup wizard draft by immutable storage scope while preserving the historical LIVE path. The command layer passes the registry scope so console and in-game use one draft per session. A focused cross-session test was added but not run. Test Mode approval/apply remains blocked and activation is still unavailable.

## FND-04AO — scope consistency guard

Added a constructor invariant requiring ModuleRegistry and DiagnosticService to share the same storage scope. Mismatch test added but not run; Test Mode activation remains blocked.

## FND-04AP — setup command allow-list correction

Corrected the Test Mode command policy to match the actual nested wizard route, including profile/spawn/respawn steps and strict argument counts. Tests updated but not run; no activation change.

## FND-04AQ — Test Mode command suggestions

Restricted tab completion to the safe setup/control surface; no LIVE player or administrative suggestions are exposed. Tests added but not run.

## FND-04AR — isolation register expanded

Added five unverified control-plane/observability boundaries to the Test Mode gate. Direct plugin getter access and shared server logs remain unresolved; all new boundaries block activation. Tests updated but not run.

## FND-04AS — protected setup/config LIVE-only boundary — 2026-11-16

Added scope-aware configuration engine restrictions and blocked LIVE setup recovery/transaction paths under TEST. Missing shared config is not auto-created in TEST; configuration preview/reload/save are blocked. Startup does not inspect LIVE setup journal/backups in TEST. Setup transaction executor rejects TEST before opening LIVE stores. Shared config is only a read-only LIVE dependency and remains unverified for Test Mode. Focused tests added but not run; Test Mode activation remains blocked.

## FND-04AT — direct configuration writer safeguards

Added TEST refusals for developer settings and SpawnVillage server spawn/region config writes. Other known direct config writers remain excluded through menu bootstrap and command allow-list guards. Public plugin-instance/getConfig access remains unverified; no Test Mode activation or config isolation claim.

## FND-04AU — Bukkit config API protection

Added a detached Test Mode config snapshot and blocked inherited JavaPlugin config save/reload/default/resource-copy entry points. Normalized config-resource path test added but not run. External filesystem/reflection access remains outside the guard; direct plugin caller and server config isolation remain UNVERIFIED.

## FND-04AV — content namespace and resource delivery audit

ContentModule external definitions/packs now load from scoped directories, with LIVE path compatibility and per-session TEST paths. Added path test, not run. Only local pack manifest/archive utilities were found; no first-party player delivery path was identified. Bedrock/Geyser delivery remains unsupported/unverified; isolation boundary stays open.

## FND-04AW — module Test Mode gates

Added/normalized early TEST-scope module blocks across UI, HUD, item/equipment, combat, sleeves, abilities, progression, professions, mobs, movement, vehicles, vitality, starter kits, sleep, Explorer and placeholders. Corrected earlier guards to publish BLOCKED rather than a false ENABLED state. Platform detection remains read-only; Content and Audit are scoped. No activation status promoted; tests not run.

## FND-04AX — shared-log containment

Test-scoped DiagnosticService no longer writes detailed diagnostic/recovery messages to the shared server logger; reports remain in the session namespace. TEST startup skips LIVE legacy data migration and external plugin inventory scanning. Focused test added, not run. External server/host/third-party logging remains unverified.

## FND-04AY — isolation registry expansion

Added separate UNVERIFIED gates for content/custom packs and module lifecycle/feature readiness. Added tests for blocker registration and intentional module BLOCKED/rollback semantics; tests not run.

## FND-04AZ — scoped diagnostic fallbacks

`ModuleContext` now preserves its immutable scope when constructing fallback diagnostics and rejects mismatched collectors. Audit logging validates scope agreement and suppresses direct TEST logger fallbacks. Content loader output is routed to session-scoped diagnostics in TEST. Tests added, not run; external host/third-party logging remains unverified.

## FND-04BA — resource-copy guard widened

All inherited JavaPlugin resource copies are now refused in TEST scope because their destination is the shared plugin data folder. The guard fails closed before scope capture and leaves LIVE behavior unchanged. Updated test authored, not run; direct filesystem/reflection writes remain outside scope.

## FND-04BB — core diagnostic fallback hardening

Configuration, module registry and module context now create scoped fallback diagnostic collectors and reject scope mismatches. The unconditional TEST activation barrier remains; no test/build/runtime verification was performed.

## FND-04BC — shutdown config save guard

Test Mode shutdown now skips the LIVE configuration save and records a scoped informational diagnostic. No runtime verification performed.

## FND-04BD — registry coverage expansion

Added 11 explicit UNVERIFIED first-party boundaries for UI, items/PDC, combat, abilities/movement, mobs/entities, player attributes, world time/weather, vehicles, starter kits, placeholders and plugin migration/shutdown writes. Registry test assertions added but not run.

## FND-04BE — detached config copy test

Added a focused test for detached Test Mode config snapshot behavior and defaults preservation. Not run; external plugin and filesystem access remains unverified.

## FND-04BF — setup wizard error containment

Test-session draft storage failures now use scoped diagnostics and no longer write raw path details to the shared server logger. No tests/runtime performed.

## FND-04BG — report failure containment

Test Mode diagnostic report write failures now use scoped diagnostics and do not emit stack traces into the shared server log. Not runtime-tested.

## FND-04BH — safe Test Mode readiness visibility

Added a read-only catalogue entry showing Test Mode as BLOCKED/CRITICAL with the count of unverified boundaries and no activation action. Assessment persistence/owner approval is explicitly not yet integrated. Test updated, not run.

## FND-04BI — constructor scope inheritance

Core plugin-based convenience constructors now inherit Platinum's captured storage scope; MechanicsManager rejects TEST construction. This closes a first-party default-LIVE bypass, not external direct filesystem access. Tests/runtime not run.

## FND-04BJ — direct constructor bypass guards

Known public API/player-facing constructors now reject TEST scope even when called directly rather than through Platinum bootstrap. External plugin and filesystem access remains unverified; tests/runtime not run.

## FND-04BK — captured-scope constructor hardening

Plugin-bound convenience constructors now inherit the Platinum instance's captured scope across profiles, economy, properties, shop, forge and boss stewardship; ModuleContext convenience constructors inherit scope as well. Removed an unreachable LIVE diagnostic fallback. Test Mode config defaults are detached rather than shared. Tests/build not run; low-level path-only constructors remain caller-scoped and external direct file access remains outside these guards.