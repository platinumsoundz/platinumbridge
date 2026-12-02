# V2-01B — Phase 0 reconciliation, standalone-core pass

**Batch:** V2-01B-1/2/3 (standalone-core) · **Date:** 2026-12-02
**Repo:** `platinumsoundz/platinumbridge`, branch `feature/standalone-core`
**Branch head verified:** `15ab6d214cc51480dfbc24dc9b4c63c31a396269` ("Record Forge and Guild Bank fault injection coverage", 2026-11-18T13:46:15Z)
**Scope:** feature register vs actual source on this branch (V2-01B-1), command tree / menu / HUD / permissions / persistence (V2-01B-2), module dependency trace + Java/Bedrock status + unowned resources (V2-01B-3).
**Method:** read-only GitHub inspection at the branch head. The branch's own docs were read (`PLATINUMBRIDGE_V2_FEATURE_REGISTER.md`, `STANDALONE_PARITY_AND_DEPENDENCY_REVIEW.md`, `PLATINUMBRIDGE_V2_02_BATCH_C3_MODULE_RESOURCE_OWNERSHIP_2026-11-13.md`, `MODULE_DEPENDENCY_AND_STARTUP_MAP.md`, `DEPENDENCY_AND_SOURCE_REGISTER.md`, V2-01 audit Parts 1 and 5, `CROSS_PLATFORM_BEDROCK_ARCHITECTURE.md`) and the following source files were read in full or grepped at head: `Platinum.java`, `config.yml`, `plugin.yml`, `PlatinumCommand.java`, `ModuleRegistry.java`, `PopulationModule.java`, `SurvivalModule.java`, `MobProfileModule.java`, `ProfessionModule.java`, `ProfessionProgressionService.java`, `LeaderboardService.java`, `QuestService.java`, `QuestModule.java`, `DungeonChallengeService.java`, `HudModule.java`, `AdventureModule.java`, `VehicleModule.java`, `PlatformModule.java`, `PlayerVitalityModule.java`, `StarterKitModule.java`, `MajoritySleepModule.java`, and the `core/population/` directory listing (51 files).
**Out of scope (not done here):** build verification / compilation / test runs, Paper runtime, live-server or MineKeep action. No status is promoted above **implemented-unverified**.
**Note on prior work:** a master-scoped V2-01B-1/2/3 pass (head `2d6a0480`) was used as method reference only. Every verdict below was re-checked against `feature/standalone-core` at `15ab6d21`. Where a master-pass verdict still holds it is marked "confirmed at branch head"; where the branch differs it is marked "CHANGED on this branch". Master-scoped findings (draft PRs #15/#16/#17, master build failure, 34-module register) are moot here and are not carried over.

## Status vocabulary (per register)

- **implemented-unverified** — real implementation read in source at head, wired, but no build/runtime/feature proof.
- **partial** — a real foundation exists but the complete player journey or catalogue is not present.
- **gated** — code exists but is disabled by default config and is not playable as shipped.
- **planned** — in the V2 catalogue but no implementation evidence found in the files inspected.
- **unsupported** — explicitly not present.
- **unverified — needs deeper check** — could not confirm or deny in this pass; the missing evidence is named.

A status is never promoted from a class, config or menu name alone.

## 0. Headline findings

1. **38 modules are registered at branch head, not 35.** `Platinum.java` (`registerSafely`, lines 444–495) registers 38 IDs. The register, C3 and Part 5 all still say 35. Three modules were added after those docs: `vitality` (`PlayerVitalityModule`, deps `profiles`), `starter-kit` (`StarterKitModule`, no deps), `majority-sleep` (`MajoritySleepModule`, no deps). The register count must be corrected to 38 before it is used as a checklist.
2. **`population` EXISTS on this branch — verdict: confirmed, substantial, and gameplay-enabled.** `PopulationModule` (`core/population/PopulationModule.java`, 774 lines) is registered in `Platinum.java:493`, the `core/population/` package holds 51 files (NPC directory/repository, behaviour rules, gathering, combat, respawn, extraction/recovery journals, interaction menu, patrol/roam coordinators), its listeners and repeating tasks are context-owned, and `config.yml` now enables it (`core.population.enabled: true`, all seven child features true, "enabled for V1 staging tests"). The C3 count gap is therefore NOT the population entry: C3's 35 is short by the three new modules in §0.1, not by population. C3 needs a re-review for the three new modules, not a population correction.
3. **Three registered modules have no `core.modules.*.enabled` switch.** `config.yml` declares 35 module switches; `vitality`, `starter-kit` and `majority-sleep` are absent. `ModuleRegistry.enableAll` defaults a missing switch to `true` (`ModuleRegistry.java:153`), so all three load as enabled by default with no explicit owner switch. Gate G-0 must confirm that is intended or add the switches.
4. **V1 staging gate flips.** Compared with the master pass, the shipped defaults on this branch now enable: `core.dungeons.enabled` (was false), `core.adventure.enabled` + bestiary + pets (were false), `core.population.enabled` (was false), `core.mobs.enabled` (was false), `core.flight.enabled` (was false), `core.event-director.enabled` (was false), `core.death-recovery.enabled` + tombstones (new). Still gated off: Forge player actions (`forge.enabled: false`, all 3 upgrades `enabled: false`), `trade`, `vehicles`, `sleeves` modules, dungeon instances (`dungeons.instances.enabled: false`, no approved templates), safe-zone regions (`regions: []`), boss-loot tables (all `entries: []`). The flips are labelled "V1 staging tests" in config comments; re-gating before production is a Gate G-0 decision.
5. **Command surface is far larger than the register records: 44 top-level commands.** `plugin.yml` declares 44 commands (was 3 on master) and `Platinum.java:553–596` binds them all — `platinum` plus 42 roots routed through `PlatinumCommand` (`menu`, `population`, `grave`, `tombstones`, `feedback`, `vitals`, `balance`, `pay`, `market`, `guildbank`, `trade`, `companions`, `progress`, `xp`, `level`, `skills`, `abilities`, `ability`, `survival`, `event`, `moderate`, `admin`, `diagnostics`, `health`, `modules`, `platform`, `config`, `setup`, `rewards`, `money`, `economy`, `plugins`, `debug`, `performance`, `onboarding`, `profile`, `challenge`, `recovery`, `dungeon-recovery`, `world`, `tester`) plus `atlas` → `AtlasCommand`. **Tab completion now exists** (`PlatinumCommand implements TabCompleter`, `onTabComplete` at line 543, capability-filtered suggestions) — the master pass's "missing" verdict is reversed on this branch.
6. **Tombstones are now wired.** `TombstoneService` is constructed in the bootstrap (`Platinum.java:545–546`), registered via `GuardedEventRegistrar`, exposed through `/grave` and `/tombstones`, and enabled in config (`core.death-recovery.tombstones.enabled: true`, 10-minute owner-only window). The master pass's "tombstone/death unwired, zero production callers" verdict is reversed on this branch. Ownership is still bootstrap-level, not module-level (see §5).
7. **Dungeons are now enabled as shipped — Dungeon Delver is completable in principle.** `DungeonChallengeService.start()` gates on `featureEnabled("dungeons.core")` / `dungeons.arena` (FeatureRegistry) and `core.quests.enabled`; with `core.dungeons.enabled: true` and arena true, the master pass's quest/dungeon contradiction (quest requiring a disabled dungeon) no longer holds at config level. Caveat: the `dungeons.core` → config-path binding was not fully re-traced in this pass, and there is still **no `dungeons` module ID** — the services remain lifecycle-owned by `quests` (`QuestModule.java` constructs `DungeonRunCoordinator`, `DungeonRunStore`, `DungeonInstanceReturnStore`, `DungeonChallengeService`). Managed dungeon instances now exist in source (`DungeonInstanceReturnStore`, `dungeons.instances` config) but are gated off with no approved templates.
8. **Profession count discrepancy is half-fixed.** `LeaderboardService` now derives its profession list from `ProfessionProgressionService.DEFAULT_PROFESSIONS` (13 incl. `woodcutter`) — the leaderboard omission is fixed at branch head. But `config.yml` `money-cooldowns-ms` and `money-daily-caps` still list only 12 professions (`woodcutter` missing) while `rewards` and `money-payouts` list 13. Woodcutter has no payout cooldown or daily cap as shipped.
9. **All 7 undeclared soft dependencies from the master pass persist on this branch** (§4.1): `survival → combat`, `survival → quests`, `mob-profiles → survival`, `hud → survival`, `professions → economy`, `adventure → properties`, `vehicles → properties`. All remain guarded (try/catch or null-check), so this is a declaration gap, not a crash risk — but the registry still cannot block or order on them.
10. **Bedrock status is "unknown" for every gameplay feature.** `ClientPlatformService` exists and `PlatformModule` constructs it, but no provider is registered and no production code calls `resolve()` in the files inspected; the only Geyser/Floodgate reference in production code is a backend-presence diagnostic in `PlatinumCommand.java:3781–3787`. Pack manifest/archive generators (`core/pack`) produce files only — no textures, models, mappings, delivery or MineKeep configuration. No S23+ acceptance run is evidenced. Do not claim Bedrock parity for any feature.

## 1. V2-01B-1 — Feature register vs source (family verdicts)

Family verdicts below are the master-pass verdicts re-checked at branch head. Rows re-verified at `15ab6d21` are marked (re-verified); rows carried from the master pass's file reads at `2d6a0480` without a fresh fetch are marked (carried — not re-fetched). No family is promoted above Partial.

| Family | Verdict | Headline at branch head |
|---|---|---|
| PLAYER-01 | **Partial** | XP/skills/build engines real (carried); 13-profession engine real, leaderboard now derives from it (re-verified); classes/multiclass still planned; derived-stat consumers still unverified |
| COMBAT-01 | **Partial** | Damage pipeline + abilities real (carried); elemental multipliers all 1.0, safe zones `regions: []`, boss-loot tables empty (re-verified in config); magic/PvP modes still planned |
| ITEM-01 | **Partial (gated)** | Identity + Forge engine real (carried); **Forge player actions still disabled** (`forge.enabled: false`, all 3 upgrades `enabled: false`, re-verified); affixes/sockets/repair still planned |
| PROF-01 | **Partial** | 13 professions (re-verified); woodcutter still missing from money-cooldowns/daily-caps (re-verified); nodes/contracts still planned |
| SURV-01 | **Partial** | Thirst/stamina/temp/injury/medical real (re-verified — `SurvivalModule.java` read at head); sleep/fatigue/seasons/oxygen still planned; death/recovery now wired via `TombstoneService` (re-verified) |
| MOB-01 | **Partial** | Profiles/scaling/elites real (re-verified — `MobProfileModule.java` read at head); **bestiary/companions now enabled in config** (`core.adventure.enabled: true`, bestiary/pets true — CHANGED); loot tables still empty; factions/taming still planned/gated |
| QUEST-01 | **Partial** | 13-quest starter engine real (re-verified — `QuestService.java` read at head); sharing/repeatables still planned; Dungeon Delver now completable in principle (CHANGED, §0.7) |
| DUNGEON-01 | **Partial (enabled, not gated)** | Run/wave code real, now enabled by default config (CHANGED); isolated instances now partially implemented in source but gated off with no templates; no `dungeons` module ID |
| WORLD-01 | **Partial** | Waypoint storage + countdown real (carried); Wayfinder journey still planned; warps/RTP still unverified |
| CORE-00 | **Partial** | 38 modules registered (re-verified); 3 lack config switches (re-verified); bootstrap still starts legacy managers outside the registry (re-verified in `Platinum.java`) |
| CORE-01 | **Partial** | Stores/ledgers with recovery paths (carried from master pass); tombstone/death-recovery now wired (re-verified); no universal backup coordinator (carried) |
| CORE-02 | **Partial** | Capability registry fail-closed, 28 capabilities (carried); 18 `admin.*` → 1 node `platinum.admin` collapse (carried); Atlas/VIP direct `hasPermission` bypass (carried); **new population/tombstone permission nodes** in `plugin.yml` (`platinum.population.*`, `platinum.tombstone.admin`, `platinum.dungeons.instance.bypass` — re-verified) |
| CORE-03 | **Partial** | Shared services/API foundations (carried); platform detection dormant (re-verified) |
| CORE-04 | **Partial** | Config/diagnostics foundations (carried); setup transaction journal still bootstrap-owned (re-verified in `Platinum.java`) |
| NPC-01 | **Partial** | No dedicated NPC module; spawn-village NPC roles + **population module now a real NPC system** (re-verified — see §2); full reusable NPC framework still unaudited |
| ECON-01 | **Partial** | Journalled economy/shop/marketplace foundations (carried); some flows gated/unverified (carried) |
| SOCIAL-01 | **Partial** | Community/guild/party foundations (carried); full social journeys unaudited |
| LAND-01 | **Partial** | Property/claim foundations (carried); full parity/acceptance open |
| SPAWN-01 | **Partial** | Spawn village foundations (carried); spawn coordinates unset by default (carried — `spawn-location` world `""` in config) |
| EVENT-01 | **Partial** | Event Director now **enabled** in config (CHANGED); zombie-horde/supply-drop event types enabled in config (CHANGED); runtime adapters still unverified |
| UI-01 | **Partial** | 64-page menu router, HUD coordinator (carried); tab completion now exists (CHANGED); tab list + holograms still missing (carried) |
| ADMIN-01 | **Partial** | Admin/moderation/audit foundations (carried); audit queue-full record drop (carried) |
| DEV-01 | **Partial** | Content schema/internal extension foundations (carried); public API/content-pack tooling unaudited |
| PROPERTY-01 | **Partial** | Properties/furniture/settlement foundations (carried) |
| WORLD-02 | **Partial / adapter** | No dedicated world-generation module (carried) |
| NETWORK-01 | **Deferred / adapter** | No network layer (carried); Geyser/Floodgate is host infrastructure, not a Platinum adapter |
| RETAIN-01 | **Partial** | Achievement/reward/collection foundations (carried) |
| MODE-01 | **Partial** | Foundations only; full mode templates future scope (carried) |
| INTEGRATION-01 | **Adapter candidates** | Adapters observation-only (carried); no Vault/LuckPerms/WorldGuard/etc. adapter (carried) |
| FND-01–FND-08 | **Planned / partial** | Founding/Bedrock-first work packages (carried from register); FND-08 Bedrock-first acceptance still open (§3) |

### 1.1 Rows re-verified at branch head (changed vs master pass)

- **DUNGEON-01 wave challenges — enabled, not gated.** `core.dungeons.enabled: true`, `arena: true`; `DungeonChallengeService.start()` refuses only when the FeatureRegistry feature is off. (Config + service read at head.)
- **MOB-01 bestiary / companions — enabled, not gated.** `core.adventure.enabled: true`, `adventure.bestiary.enabled: true`, `adventure.pets.enabled: true`. (Config read at head.)
- **PROF-01 leaderboard — fixed.** `LeaderboardService.DEFAULT_PROFESSIONS` derives from `ProfessionProgressionService.DEFAULT_PROFESSIONS` (13). (Both files read at head.)
- **SURV-01 death/recovery — wired.** `TombstoneService` in bootstrap + `/grave` + `/tombstones` + config enabled. (Bootstrap, plugin.yml, config read at head.)
- **ITEM-01 Forge — still gated.** `forge.enabled: false`; all 3 upgrade definitions `enabled: false`. (Config read at head.)
- **COMBAT-01 safe zones / boss loot — still empty.** `safe-zones.regions: []`; all four boss-loot tables `entries: []`. (Config read at head.)

### 1.2 Rows that could not be re-verified in this pass (carry to a deeper check)

- Slot-by-slot audit of all 64 menu pages; per-route console policy and argument-validation matrix for the 44 commands; whether every command/menu route rechecks module readiness (only trade/sleeves spot-checked on master).
- Derived-attribute runtime consumers (Phase 2 open item); ability catalogue contents; `QuestService.recordEventParticipation` signature; `PropertyService.maySpawnOwnedEntity` signature.
- Service-internal dependency confirmation for `character-build`, `forge`, `community`, `properties`, `spawn-village`, `quests`, `equipment-mastery`, `shop`, `combat`, `movement-abilities`, `aerial-traversal` (declared deps live inside `*Service` classes not read in this pass).
- The `dungeons.core` FeatureRegistry definition's exact config-path binding.
- The 91 stable feature-ID count (V2-02D) against the 38-module registry — the three new modules' feature definitions were not counted in this pass.

## 2. The `population` verdict (open question resolved)

**Exists on this branch. It was never removed; it is not planned-only.**

- Registered: `Platinum.java:493` — `registerSafely("population", PopulationModule::new)`.
- Entry point: `src/main/java/com/platinum/core/population/PopulationModule.java` (774 lines, 41 KB). Declares 8 features (`population.enabled`, `spawning`, `roaming`, `combat`, `respawning`, `gathering`, `interactions`, `companions`), each with a config path and defaults. Listeners (`PopulationNpcCombatListener`, `PopulationNpcDefeatListener`, interaction menu, loaded-entity index, extraction-recovery listener) and repeating tasks (roaming tick, respawn tick, extraction-recovery tick) are all registered through `ModuleContext` (context-owned, rollback-safe).
- Package: 51 files in `core/population/` — NPC directory/repository/life/inventory stores, behaviour repository/rules, gathering coordinator/rules, combat coordinator/policy, respawn planner/coordinator, patrol/roam coordinators, extraction journal/recovery, interaction menu, mannequin movement/entity adapters, runtime limits/tick budget, permissions, diagnostics snapshot.
- Config: `core.modules.population.enabled: true`; `core.population.enabled: true` ("Living Population gameplay is enabled for V1 staging tests"), all seven child features true, `maximum-npcs-per-world: 250`, `maximum-npcs-per-chunk: 4`. This **corrects** the register's statement that "the separate `core.population.enabled` gameplay master remains false" — it is now true on this branch.
- Commands/permissions: `/population [status|create|spawn]` (plugin.yml + bound in bootstrap); permission nodes `platinum.population.view/manage/spawn/remove/debug/admin/interact` and `platinum.population.action.guide.*`.
- Gaps to record, not to hide: `PopulationModule.dependencies()` returns an **empty list** although the module works with player profiles/identity and the adventure/pets systems (companions also require `core.adventure.enabled` and `core.adventure.pets.enabled` per config comment). Its dependency declaration needs the same review as the other modules (§4). C3 reviewed the module's entry-point resource ownership on 2026-11-13; that review predates the V1 staging enablement and the package's later growth — re-review is a follow-up, not a blocker for this reconciliation.
- **C3 count correction:** C3 lists 35 registered module entry points. That count was correct for the modules it reviewed (including `population`), but the branch now registers **38**. The three unreviewed modules are `vitality`, `starter-kit`, `majority-sleep`. C3's contract (ModuleContext tracking, rollback, reverse shutdown) is consistent with the module files read at head; its inventory is stale, not its contract.

## 3. V2-01B-2 — Commands, menu, HUD, permissions, persistence (branch deltas)

| Area | Branch-head status | Evidence |
|---|---|---|
| Command tree | **Implemented-unverified, 44 top-level commands** | `plugin.yml` declares 44; `Platinum.java:553–596` binds all 44. `/platinum` root keeps its subcommand switch (43 cases incl. `population`, `grave`, `tombstones`, `companions`, `dungeon-recovery`, `world`, `tester`, `onboarding`, `challenge`, `recovery`). The `plugin.yml` usage line for `/platinum` still documents only a subset of routes (same gap as master). |
| Tab completion | **Implemented-unverified (CHANGED — was missing)** | `PlatinumCommand implements TabCompleter`; `onTabComplete` (line 543) with capability-filtered root suggestions and per-route second-arg suggestions. |
| Unknown-subcommand handling | **Partial (unchanged)** | Unknown first arg still falls through to the `admin.panel` gate then `openMain(player)` (`PlatinumCommand.java:341–344`); a normal player typing a typo gets a permission denial, not "unknown subcommand" help. `/atlas` handles this correctly; `/platinum` does not. |
| `/menu` | Implemented-unverified (carried) | Opens player menu directly; console gets "only opened in-game". |
| `/atlas` | Implemented-unverified (carried) | Waypoint sub-actions real; direct `hasPermission("platinum.explorer.atlas")` check (capability bypass, unchanged). |
| Menu router (64 pages) | Implemented-unverified (carried) | Not re-read at branch head; no evidence of change. Slot-level audit still pending. |
| Sleeves menu page / `/platinum sleeves` | Implemented-unverified, gated residue (carried) | Module disabled by default; page shows "disabled" lore, equip refused. Still player-facing surface for an excluded feature; hide/disable per Part 3 disposition. |
| HUD | Implemented-unverified / partial (carried) | Scoreboard/nameplates/boss bars/action bars real; split ownership (`UIModule` vs `HudModule`) unchanged; tab list + holograms still missing. |
| Capability registry | Implemented-unverified (carried) | Fail-closed; 28 named capabilities. Admin/developer node collapse unchanged (18 `admin.*` → `platinum.admin`). |
| Permissions — new nodes | Implemented-unverified (re-verified) | `plugin.yml` adds `platinum.population.*` (7 nodes), `platinum.tombstone.admin`, `platinum.dungeons.instance.bypass`, `platinum.feedback.review`, `platinum.performance.notify`, `platinum.explorer.scope`. 51 `platinum.*` permission entries total. |
| Persistence | Implemented-unverified (carried) | All 16 Part 4 named stores have a recovery path (backup + atomic move, or journal + tail repair). No universal backup coordinator. Audit-log queue-full drop still open. |
| Trade escrow | Partial, gated (carried) | Module disabled; `core.trade.escrow-verified: false`. |
| Integrations | Adapter candidates / observation-only (carried) | `ViaVersionAdapter` Bukkit-metadata only; no Vault/LuckPerms/WorldGuard/etc. adapter. |

### 3.1 Dead routes (branch head)

- `com.platinum.commands.CommandHandler` — still a stub (`// Your logic goes here`), still unbound; safe to remove in a cleanup batch (carried from master pass; class not re-read at head, only its absence from `bindCommand` sites confirmed in `Platinum.java`).
- `/platinum <unknown-arg>` — dead-end branch (misrouted to admin panel), re-verified at head (§3 table).
- No dead menu pages found on master; not re-audited at branch head.

## 4. V2-01B-3 — Dependency trace (branch head)

### 4.1 Declared dependencies (verified at head for the modules read)

| Module ID | Declared depends-on | Config | Notes |
|---|---|---|---|
| `profiles` | — | enabled | Foundation |
| `abilities` | — | enabled | |
| `combat` | profiles, ui | enabled | `ui` evidenced (BossPhaseListener); `profiles` service-internal |
| `content` | — | enabled | |
| `items` | content | enabled | |
| `equipment-mastery` | profiles, items | enabled | |
| `platform` | — | enabled | Dormant detection (§4.3) |
| `ui` | — | enabled | |
| `mob-profiles` | ui, hud | enabled | + undeclared `survival` (§4.2 #3) |
| `mob-behaviours` | ui | enabled | |
| `audit` | — | enabled | |
| `economy` | audit | enabled | |
| `shop` | economy, items | enabled | |
| `skills` | — | enabled | |
| `character-build` | profiles, skills | enabled | Service-internal, not traced |
| `professions` | profiles, skills | enabled | + undeclared `economy` (§4.2 #5) |
| `hud` | profiles, economy, skills, ui | enabled | + undeclared `survival` (§4.2 #4) |
| `admin` | audit | enabled | |
| `sleeves` | profiles | **disabled** | Prototype, out of V2 scope |
| `placeholders` | — | enabled | |
| `progression-gameplay` | profiles, skills | enabled | |
| `survival` | profiles, items, ui | enabled | + undeclared `combat`, `quests` (§4.2 #1, #2) |
| `vitality` | profiles | **no switch (defaults enabled)** | NEW on this branch; blocked in Test Mode |
| `starter-kit` | — | **no switch (defaults enabled)** | NEW on this branch; blocked in Test Mode |
| `majority-sleep` | — (no override) | **no switch (defaults enabled)** | NEW on this branch |
| `movement-abilities` | abilities, survival, profiles, ui | enabled | |
| `aerial-traversal` | survival, profiles, ui | enabled | |
| `forge` | profiles, economy, items, audit, skills | enabled | Service-internal, not traced |
| `trade` | — | **disabled** | Verified item-only; empty declaration correct |
| `spawn-village` | profiles, audit | enabled | Service-internal, not traced |
| `community` | profiles, audit, economy | enabled | Service-internal, not traced |
| `properties` | profiles, audit, community | enabled | Service-internal, not traced |
| `quests` | profiles, combat, community, properties, spawn-village | enabled | Owns dungeon services (§5); broad deps still block whole module if one dep is off |
| `marketplace` | economy, community | enabled | |
| `adventure` | profiles | enabled | + undeclared `properties` (§4.2 #6) |
| `population` | — | enabled | NEW verdict: declares none; uses profiles/adventure implicitly — needs declaration review |
| `vehicles` | profiles | **disabled** | + undeclared `properties` (§4.2 #7) |
| `explorer` | — | enabled | Verified self-contained |

Modules not individually re-read at branch head (declarations carried from the master pass at `2d6a0480`): `abilities`, `combat`, `content`, `items`, `equipment-mastery`, `platform`, `ui`, `mob-behaviours`, `audit`, `economy`, `shop`, `skills`, `character-build`, `admin`, `sleeves`, `placeholders`, `progression-gameplay`, `movement-abilities`, `aerial-traversal`, `forge`, `trade`, `spawn-village`, `community`, `properties`, `quests`, `marketplace`, `explorer`. The branch head is 27 minutes after the master head and no declaration change was evidenced in the files read; treat the carried rows as provisional pending the service-internal trace (§1.2).

### 4.2 Undeclared (soft) dependencies — all 7 persist at branch head

| # | Caller | Undeclared callee | Call site (branch head) | Guard | Effect if callee absent/blocked |
|---|---|---|---|---|---|
| 1 | `survival` | `combat` | `SurvivalModule.java:806, 1243, 1279, 2170` — `getCombatModule().encounters().complete(...)` | try/catch, ignored | Horde completion not forwarded to Encounter Director |
| 2 | `survival` | `quests` | `SurvivalModule.java:199` — `getQuestModule().recordEventParticipation(...)` | try/catch, ignored | Event participation not recorded as quest progress |
| 3 | `mob-profiles` | `survival` | `MobProfileModule.java:354` — `getSurvivalModule().eventDirector().snapshots()` | try/catch, ignored | Event difficulty multiplier stays neutral |
| 4 | `hud` | `survival` | `HudModule.java:398` — sidebar survival lines via `plugin.getSurvivalModule()` | null-guarded | Survival sidebar lines omitted |
| 5 | `professions` | `economy` | `ProfessionModule.java:211` — `getEconomyModule().service().deposit(...)` | try/catch, warning logged | Profession money payout skipped with warning |
| 6 | `adventure` | `properties` | `AdventureModule.java:1480–1481, 1871` — `getPropertyModule().service().maySpawnOwnedEntity(...)` | try/catch, fail-closed | Companion retrieval blocked |
| 7 | `vehicles` | `properties` | `VehicleModule.java:341` — same `maySpawnOwnedEntity` check | try/catch, fail-closed | Vehicle deployment blocked |

**Recommendation for Gate G-0:** declare these seven as optional dependencies (registry support for optional deps, or a documented soft-dependency list) or remove the calls. The registry's blocking/order logic cannot reason about calls it cannot see. Every call is guarded, so this is a declaration gap, not a crash risk.

### 4.3 Java/Bedrock status (branch head)

Applies to every V2 family: **Unknown**. Evidence basis: Paper API 26.1.2 / Java 25 compile target; `ClientPlatform` enum (`JAVA/BEDROCK/UNKNOWN`); `ClientPlatformService` constructed by `PlatformModule` but with **no provider registered and no production `resolve()` call** in the files inspected; no Floodgate/Geyser imports in core; the only Geyser/Floodgate reference in production code is a backend-presence diagnostic (`PlatinumCommand.java:3781–3787`, Bukkit plugin-manager check, diagnostics text only). `core/pack` manifest/archive generators produce files only — no textures, models, mappings, delivery, or MineKeep configuration. The `CROSS_PLATFORM_BEDROCK_ARCHITECTURE.md` §8 S23+ acceptance tests have no evidenced run. Server-authoritative gameplay working through Geyser is an expectation, not evidence. Per-feature Bedrock declarations + S23+ test run remain open for every feature.

## 5. Unowned resources (branch head, proposed owners for Gate G-0)

| Resource | Evidence (branch head) | Proposed owner |
|---|---|---|
| `core/dungeon/` — `DungeonChallengeService`, `DungeonRunCoordinator`, `DungeonRunStore`, `DungeonInstanceReturnStore` | Constructed/tracked inside `QuestModule.enable()`; no `dungeons` module ID; `dungeons.instances` config exists but gated off, no approved templates | New `dungeons` module ID (preferred), or formally record as `quests`-owned sub-service with a feature definition |
| `core/tombstone/` + `core/death/` — `TombstoneService`, `TombstoneRepository`, `TombstoneDirectory`, `TombstoneTransactionJournal`, etc. | **CHANGED: now wired** — constructed in bootstrap (`Platinum.java:545–546`), listener-registered, `/grave` + `/tombstones` commands, config enabled. But no module owns it; it is bootstrap-owned | `survival` module (death/recovery journey) or a new `death` module |
| `core/encounter/` — `EncounterDirector` | Constructed + tracked inside `CombatModule`; consumed by `survival` via undeclared call (§4.2 #1) | Formally record as `combat`-owned; add `combat` to the encounter feature definition |
| `ClientPlatformService` provider registry + `resolve()` | Owned by `platform`, dormant: no provider, no production caller | Keep in `platform`; register a real provider (Floodgate adapter, when host boundary is confirmed) or record the detector as dormant |
| `core/setup/` transaction package (28 files) | Driven only through bootstrap + `/platinum setup` command; journal inspected at startup (`Platinum.java:168–206`); no owning module | New `setup` owner or CORE-04; setup wizard must cover world-ownership assignment |
| `PlatinumMenu` + `PlatinumCommand` + `AtlasCommand` | Constructed in bootstrap (`Platinum.java:553–596`); not owned by `ui`/`hud` | `ui` module (menus/commands are its stated remit); until moved, record as bootstrap-owned |
| `EventsRegister` | Registers the event collection outside module contexts | Keep bootstrap-owned as CORE-03 event bus, or distribute to owning modules |
| `MechanicsManager` (legacy) | Separate guarded legacy startup stage | Retire after migration; no new features here |
| `RewardsManager` (optional, nullable) | Constructed outside registry; consumed by `progression-gameplay`, `BossPhaseListener`, `PlatinumCommand` | `economy` module or CORE-03 shared services — needs the shared reward contract (multiple transaction owners still open) |
| `TeleportCountdownService` | Constructed in bootstrap; registered via `GuardedEventRegistrar` | WORLD-01 travel owner — no travel module exists; candidate `explorer`, or a new travel owner |
| `RuntimeHealthMonitor`, `DiagnosticService`, `BootstrapStageRunner`, `GuardedEventRegistrar` | Bootstrap-owned health/diagnostics | CORE-04 |
| `WorldProfileConfiguration`, `WorldProfileContextResolver`, `FeatureOwnershipService` | Constructed in bootstrap; world assignments empty, feature-ownership empty, fallback `legacy` | New `world` module or CORE-00; setup wizard must cover ownership assignment |
| `CapabilityService` | Constructed in bootstrap; fail-closed | CORE-02 |
| `ConfigurationEngine` + config stores | Bootstrap-owned | CORE-04 |
| `PluginInventoryService`, `LegacyIntegrationRegistry`, `ViaVersionAdapter` | Bootstrap-owned, observation only | `platform` module (INTEGRATION-01) |
| `DefaultPlatinumApi` + `api/` | Registered with Bukkit services manager in bootstrap | DEV-01 / CORE-03 |
| `core/persistence/` — `SchemaMigration`, `YamlSchemaMigrationChain` | Exists; no production caller (carried); caller graph not traced | Proposed CORE-01 — unverified, needs deeper check |
| `AtlasRewardLedger` (owned by `explorer`) | Second balance authority by design ("intentionally separate from global currency") — decision needed, not reassignment | Owner `explorer`; confirm it stays non-fungible |
| `GuildBankService` | Lives in `core/community/` but constructed by `MarketplaceModule` | Confirm single owner: `community` or `marketplace` |
| `vitality`, `starter-kit`, `majority-sleep` | Registered modules with no C3 resource-ownership review and no config switch | C3 re-review + explicit config switches (Gate G-0) |

## 6. Document corrections applied in this pack

- **Feature register:** status banner corrected to 38 registered modules; population gameplay-master statement corrected (now enabled); note added that `vitality`, `starter-kit`, `majority-sleep` have no config switch and default on; 91-feature-ID count flagged for recount.
- **C3 resource-ownership doc:** dated correction note — 35 reviewed entry points, branch now registers 38; `population` confirmed present; the three new modules await the same review.
- **Stale-document notes (no edit made here, flag for follow-up):** `MODULE_DEPENDENCY_AND_STARTUP_MAP.md` still lists only 8 modules in its registration table; `DEPENDENCY_AND_SOURCE_REGISTER.md` was reviewed at `209111a` and its `libs/` inventory / build metadata were not re-verified at this head; V2-01 audit Parts 1/5 still say 33 modules; the register's V2-01 Part 5 section still says "33 registered module classes" and "12 declare none" — all superseded by the 38-module count.

## 7. Gate G-0 asks (this branch)

1. **Approve this reconciliation** (draft PR: reconciliation doc + register banner correction + C3 correction note). Docs only; no source change, no merge in this pass.
2. **Declare or remove the 7 undeclared soft dependencies** (§4.2) — optional-dependency support or a documented soft-dependency list.
3. **Assign owners** (§5): `dungeons` module ID vs `quests`-owned sub-service; tombstone/death owner (`survival` or new `death` module); `TeleportCountdownService` travel owner; `RewardsManager` shared reward contract; `GuildBankService` single owner; `AtlasRewardLedger` non-fungible confirmation; `core/setup` owner; platform-detection dormant vs Floodgate provider decision.
4. **Config switches for `vitality`, `starter-kit`, `majority-sleep`** — add explicit `core.modules.*.enabled` entries or confirm default-on is intended. Same for `population`'s empty dependency declaration.
5. **Fix the woodcutter config gap** — add `woodcutter` to `money-cooldowns-ms` and `money-daily-caps` (12 → 13 entries).
6. **Confirm the V1 staging gate flips are staging-only** (§0.4) and define the re-gating checklist before any production use (dungeons, adventure/bestiary/pets, population, mobs, flight, event-director, death-recovery).
7. **Decide dungeon instances** — source exists but gated off with no approved templates and no module ID; approve the instance path or keep it deferred.
8. **Bedrock:** confirm the S23+ acceptance plan (architecture doc §8) and the provider approach; nothing is Bedrock-capable on current evidence.
9. **Recount the V2-02D feature IDs** (91 across 21 modules) against the 38-module registry, and run the C3 resource-ownership review for `vitality`, `starter-kit`, `majority-sleep`.
10. **Confirm Phase 1 may start** — only after G-0 items 1–9 are decided or explicitly deferred. Do not start Phase 1 in this pass.
11. **Build/runtime verification is still open and explicitly out of scope here** — no Gradle build, test run, Paper boot or live-server check was performed in this pass; the branch head's build status is unknown and must not be assumed from this reconciliation.

## 8. Sources (all read at branch head `15ab6d21` unless noted)

- `Platinum.java` (1,183 lines), `config.yml` (1,823 lines), `plugin.yml`, `PlatinumCommand.java` (4,967 lines), `ModuleRegistry.java`.
- Module classes read at head: `PopulationModule.java`, `SurvivalModule.java`, `MobProfileModule.java`, `ProfessionModule.java`, `HudModule.java`, `AdventureModule.java`, `VehicleModule.java`, `PlatformModule.java`, `PlayerVitalityModule.java`, `StarterKitModule.java`, `MajoritySleepModule.java`, `QuestModule.java`.
- Service classes read at head: `ProfessionProgressionService.java`, `LeaderboardService.java`, `QuestService.java`, `DungeonChallengeService.java`.
- `core/population/` directory listing (51 files).
- Docs read at head: feature register, parity review, C3 resource ownership, module dependency/startup map, dependency/source register, V2-01 audit Parts 1 and 5, cross-platform Bedrock architecture.
- Carried from the master-scoped pass at `2d6a0480` (method reference only; not re-fetched at this head): remaining module `dependencies()` declarations (§4.1 note), menu-router/HUD/persistence/integration row detail (§3 "carried" rows), and the 9-family sub-feature tables of V2-01B-1/2/3.
