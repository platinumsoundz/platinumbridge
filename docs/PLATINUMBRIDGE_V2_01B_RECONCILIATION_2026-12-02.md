# PlatinumBridge V2-01B — Feature Reconciliation, Audit Exit Pack

**Date:** 2026-12-02 · **Repo:** `platinumsoundz/platinumbridge` · **Branch:** `master` · **Head verified:** `2d6a0480aa162f4c9693d2564b039e8a68eac49f`
**Batches:** V2-01B-1 (gameplay domains) · V2-01B-2 (commands, UI, permissions, persistence) · V2-01B-3 (dependencies, service calls, Java/Bedrock)
**Status:** audit exit evidence pack (V2-01B-5) for **Gate G-0** — owner approval that every catalogue row has a defensible status.
**Method:** read-only GitHub source inspection at head `2d6a0480`. No build, test run, Paper runtime, or live-server check. No status is promoted above **implemented-unverified**: nothing in this pack is build-, runtime- or feature-verified. A status was never assigned from a class name, config key, menu item, README statement or successful compilation alone.

**Working papers (local, not in this repo):** `V2-01B-1-reconciliation.md`, `V2-01B-2-reconciliation.md`, `V2-01B-3-reconciliation.md` (overhaul working directory). This document is the consolidated exit record; the working papers hold the row-level tables.

---

## 1. Family verdicts

All 30 register families were covered at least by the dependency/Bedrock pass (V2-01B-3). Seventeen families received a full row-level check (passes A and B). The rest keep their V2-01 baseline and are marked accordingly — they are **not** silently promoted.

| Family | Verdict after V2-01B | Pass | Headline |
|---|---|---|---|
| CORE-00 Core lifecycle, modules, profiles | Dependency-traced only | C | 34 modules registered (was 33); row check not done |
| CORE-01 Player identity, profiles, persistence | **Partial** | B | All 16 stores have a recovery path; migration contract unadopted; no universal backup coordinator |
| CORE-02 Permissions, capabilities, audit | **Partial** | B | Capability registry real and fail-closed; 18 admin capabilities collapse to one node; audit log drops records when its queue fills |
| CORE-03 Shared services, developer API | Dependency-traced only | C | Platform detection dormant; public API bootstrap-owned |
| CORE-04 Configuration, diagnostics | Not row-checked | — | Setup journal contents not verified; rest on V2-01 baseline |
| PLAYER-01 Character, profile, progression | **Partial** | A | XP/skills/build engines real; classes, multiclass, stat consumers, ranks absent |
| COMBAT-01 Combat and abilities | **Partial** | A | Damage pipeline + abilities real; magic, PvP modes, full defence absent |
| ITEM-01 Items, equipment, crafting | **Partial** | A | Identity + Forge engine real; Forge player actions disabled; affixes/sockets/repair absent |
| PROF-01 Professions and gathering | **Partial** | A | 13-profession engine real; nodes/contracts absent; count mismatch (13 vs 12) |
| SURV-01 Survival and environment | **Partial** | A | Thirst/stamina/temp/injury/medical real; sleep/fatigue/seasons/oxygen absent |
| MOB-01 Mobs, bosses, ecology | **Partial** | A | Profiles/scaling/elites real; loot tables empty; bestiary/taming gated off |
| QUEST-01 Quests and objectives | **Partial** | A | 13-quest starter engine real; no authored campaigns, sharing, repeatables |
| NPC-01 NPC framework and services | Not row-checked | — | Rests on V2-01 Parts 2/7 baseline |
| WORLD-01 Exploration and travel | **Partial** | A | Waypoint storage + countdown real; Wayfinder journey absent; warps/RTP unverified |
| DUNGEON-01 Dungeons, instances, arenas | **Partial (gated)** | A | Run/wave code real but `core.dungeons.enabled: false` — not playable as shipped |
| ECON-01 Economy, shops, markets | Dependency-traced only | C | Journal + ledgers checked in pass B (stores); economy provider active identity untraced |
| SOCIAL-01 Parties, guilds, factions | Not row-checked | — | Rests on V2-01 baseline |
| LAND-01 Claims, properties, protection | Not row-checked | — | Rests on V2-01 baseline |
| SPAWN-01 Spawn, onboarding, setup | Not row-checked | — | Rests on V2-01 baseline |
| EVENT-01 Events and world state | Not row-checked | — | Rests on V2-01 baseline |
| UI-01 Menus, HUD, accessibility | **Partial** | B | 64-page menu router + HUD real; tab completion, holograms, tab list missing; HUD ownership split |
| ADMIN-01 Admin, security, operations | **Partial** (stores/audit only) | B | Moderation stores + audit writer checked; full ops suite not row-checked |
| DEV-01 APIs, extensions, content packs | Dependency-traced only | C | Public API bootstrap-owned; no content-pack tooling verified |
| PROPERTY-01 Housing, settlement simulation | Not row-checked | — | Rests on V2-01 baseline |
| WORLD-02 World generation and lifecycle | Not row-checked | — | Rests on V2-01 baseline |
| NETWORK-01 Multi-server, proxy support | **Deferred** | B/C | No network layer; Geyser/Floodgate is host infrastructure, not a Platinum adapter |
| RETAIN-01 Retention and collections | Not row-checked | — | Rests on V2-01 baseline |
| MODE-01 Server modes, minigames | Not row-checked | — | Mode templates not implemented (V2-01B) |
| INTEGRATION-01 Specialist adapters | **Adapter / observation-only** | B | ViaVersion observes only; no working adapters; Vault/LuckPerms/etc. missing |

**Rows checked:** 98 (pass A) + 56 (pass B) = **154 rows**, plus the 34-module dependency trace and the per-family Bedrock table (pass C).

---

## 2. Headline findings

### 2.1 Things the catalogue could be read as having, which it does not (pass A)

1. **Dungeons are not playable as shipped.** `DungeonRunCoordinator` + `DungeonChallengeService` are real code (2 challenge IDs, 3 waves each, safe-spawn, orphan cleanup), but `core.dungeons.enabled: false` makes `start()` refuse. The starter quest "Dungeon Delver" (150 XP) is therefore **uncompletable** — a live catalogue contradiction.
2. **Forge upgrades: engine real, journey off.** `ForgeTransactionService` is solid (clone-before-mutate, overflow guard), but `forge.enabled: false` and only 3 upgrade definitions mean the player-facing Forge is a Coming Soon page.
3. **Bestiary / taming / companions gated off.** All live in the Adventure module, which is entirely off (`core.adventure.enabled: false`).
4. **Wayfinder journey absent.** No config key, no payment code, no unlock journey.
5. **Classes / multiclass absent.** No class service or catalogue kind exists.
6. **Sleep / fatigue / seasons / oxygen / wetness absent.** Zero hits for any of them in the full 2,135-line `SurvivalModule`.
7. **Affixes / sockets / custom enchants / repair / transmog / binding / loadouts / recipe discovery** — no evidence anywhere.
8. **Quest sharing / repeatables** — no sharing or repeat logic in `QuestService`.
9. **Magic / PvP modes** — no spell ecosystem; no PvP mode system.
10. **Dungeons are not instanced.** Runs happen in already-loaded terrain; no rooms, checkpoints, matchmaking, or inventory isolation.
11. **Boss-loot tables are empty.** Config tables exist for wither / ender_dragon / warden / elder_guardian but all `entries: []`.
12. **Safe zones: switch on, nothing configured.** `combat.safe-zones.regions: []`.

### 2.2 New discrepancies found at head `2d6a0480` (pass A)

- **Profession count is 13, not 12.** `DEFAULT_PROFESSIONS` and config rewards/payouts list 13 (incl. `woodcutter`), but `LeaderboardService.PROFESSIONS`, `money-cooldowns-ms` and `money-daily-caps` have only 12 — **woodcutter is missing from the leaderboard total** and has no payout cooldown/cap.
- **Skills catalogue is consistent (11).** Config `skills.catalogue` (11) matches `LeaderboardService.SKILLS` (11).

### 2.3 Commands, UI, permissions, persistence (pass B)

- **Tab completion is missing repo-wide.** No `onTabComplete` anywhere (only doc hits).
- **Holograms and tab-list header/footer are missing.** 25 hologram hits, all in docs, zero in `src/`.
- **Fine-grained admin permissions are partial.** All 18 `admin.*` capabilities map to the single node `platinum.admin`; same collapse for `developer.*` → `platinum.developer`.
- **Audit logging is partial.** Real queued JSONL writer, but records are **dropped** when the 10k queue fills, and audit files have no backup/rotation.
- **Schema migration contract is unadopted.** `YamlSchemaMigrationChain` exists but has no production caller; profile migration is inline.
- **Dead routes (2):** `commands/CommandHandler.java` — a literal `// Your logic goes here` stub, never bound; and `/platinum <unknown-arg>`, which misroutes to the `admin.panel` gate + admin panel instead of an unknown-subcommand message. All 64 menu pages are live/routed; no dead menu pages found.
- **Duplicate authorities (7):** admin capabilities → one node; developer capabilities → one node; Atlas/VIP direct `hasPermission` bypasses of `CapabilityService`; native economy vs Atlas points (second balance, intentional but must stay explicit); multiple reward-transaction owners; `NativeEconomyProvider` vs `TransactionalEconomyProvider` (active one untraced); split HUD ownership (`UIModule` vs `HudModule`).
- **Stores with NO recovery path: 0 of 16.** Every named store has backup + atomic-move or journal + tail-repair. Gaps are uniformity (no universal backup coordinator), single-generation backups, and audit-log loss under pressure.
- **Corrections to earlier audits:** Atlas stores *do* have a recovery path (`AtlasYamlPersistence`: atomic move + `.bak` last-known-good); `developer.spawn.edit` *is* used (spawn-editor menu slot); `openVillageNpc` is *not* dead (called from `SpawnVillageService`).

### 2.4 Dependencies and service calls (pass C)

- **34 registered modules, not 33.** A new `equipment-mastery` module (deps `profiles, items`, enabled in config) is missing from the register, Part 1, and Part 5. The register must be updated to 34 before it is used as a checklist.
- **7 undeclared (soft) service-call dependencies.** All guarded (try/catch or null-check) so they fail safe, but none is declared, so the registry cannot block/order on them: `survival → combat`, `survival → quests`, `mob-profiles → survival`, `hud → survival`, `professions → economy`, `adventure → properties`, `vehicles → properties`. Each should be declared (as optional) or removed.
- **Part 5's dependency table is stale in 6 places** (`ui` added to combat, survival, aerial-traversal, mob-behaviours, hud; `mob-profiles` gained `ui, hud`). Part 5's open trade question is closed (item-only escrow, no cross-module calls — empty declaration is correct).
- **V2-01B fix #3 confirmed live** (mob-profiles → `ui, hud` with real call sites).
- **C3's "35 modules" does not match master.** The extra `population` module has zero hits anywhere on master head — do not cite C3's count as master state.
- **Config: 31 of 34 modules enabled.** Disabled: `vehicles`, `sleeves`, `trade`.

### 2.5 Java/Bedrock (pass C)

- **Bedrock status is "unknown" for every gameplay feature.** No production code calls `ClientPlatformService.resolve()`; zero platform providers are registered; no Floodgate/Geyser imports in core. The only Bedrock-capable code is pack manifest/archive generation (`core/pack`) — metadata only, no textures/models/mappings/delivery. Nothing gameplay-related may be called Bedrock-capable on current evidence.

### 2.6 Unowned resources (proposed owners for Gate G-0)

- **Truly unowned / unwired:** `core/tombstone/` (9 files) + `core/death` — zero production callers; death-chest/mailbox recovery is not wired. Proposed owner: `survival` or a new `death` module.
- **No module ID:** dungeon services are lifecycle-owned by `quests` but have no module ID — proposed new `dungeons` module (preferred) or formally record as `quests`-owned. `core/encounter/` — formally record as `combat`-owned.
- **Bootstrap-owned (no module owner):** `PlatinumMenu`/`PlatinumCommand`/`AtlasCommand` (proposed `ui`); `EventsRegister` (keep bootstrap or distribute); `MechanicsManager` (legacy — retire after migration); `RewardsManager` (proposed `economy` or CORE-03 — needs the shared reward contract); `TeleportCountdownService` (proposed `explorer` or new travel owner); diagnostics (CORE-04); world-profile/ownership (new `world` module or CORE-00); `CapabilityService` (CORE-02); config stores (CORE-04); integration observation (proposed `platform`); `DefaultPlatinumApi` (DEV-01 / CORE-03).
- **Open ownership question:** `GuildBankService` lives in `core/community/` but is constructed by `MarketplaceModule` — one owner must be confirmed at Gate G-0.

---

## 3. What changed in the feature register (this exit)

- Module count corrected 33 → 34 (`equipment-mastery` added) and the register's "current state" now records the completed V2-01B-1/2/3 row-level reconciliation.
- The "Detailed audit" column now carries the 2026-12-02 verdict for the 17 row-checked families (passes A and B); families not row-checked keep their V2-01 baseline and say so.
- Dated historical evidence sections (V2-01 Parts 1–9 baselines, 2026-11-12/13) were **not** rewritten — they are dated snapshots and remain as history.

---

## 4. Explicit unknowns (carried forward, not resolved by this audit)

1. 14 pass-A rows + 3 pass-B rows marked "unverified — needs deeper check" (ability catalogue breadth, warps/RTP/dimension travel, crafting stations, offline recovery, per-route console policy, Bedrock HUD parity, setup journal contents — see working papers §10/§6 for the full lists).
2. 11 declared dependencies whose evidence lives inside `*Service` classes not read in this pass (pass C §1.2) — not contradicted, not confirmed.
3. Method signatures not re-read: `QuestService.recordEventParticipation`, `PropertyService.maySpawnOwnedEntity`.
4. Active economy provider (`NativeEconomyProvider` vs `TransactionalEconomyProvider`) untraced.
5. Whether all config files route through `AtomicConfigStore`; `core/persistence/` caller graph untraced.
6. Per-feature Bedrock declarations + S23+ test runs — entirely open.
7. `population` module — exists on `feature/standalone-core` only, removed, or planned; reconcile before citing C3 counts.
8. Slot-by-slot audit of all 64 menu pages; per-route console/argument matrix for all 32 `/platinum` routes; which staff actions call `AuditLogService.record()`.
9. No build, test, Paper runtime, or gameplay verification was performed in this audit — all verdicts are source-level. The build question (Gate G-1) is answered separately in the overhaul log.

---

## 5. Gate G-0 asks (owner decisions)

1. **Approve this exit pack** — every catalogue row now has a defensible status (Partial or better-evidenced, with the unknowns listed above, not hidden).
2. **Assign the proposed owners** (§2.6): tombstone/death, dungeons module ID, encounter ownership, bootstrap-owned items (menu/command, RewardsManager, teleport, world-profile), and confirm the single owner for `GuildBankService`.
3. **Decide the 7 undeclared soft dependencies** (§2.4): declare as optional or remove the calls.
4. **Decide the gated features:** dungeons (`core.dungeons.enabled: false`) and Forge (`forge.enabled: false`) and Adventure (`core.adventure.enabled: false`) stay off by default, or an enablement plan is set — and the "Dungeon Delver" quest contradiction is fixed either way.
5. **Decide the profession-count fix:** reconcile all catalogues to 13 professions (add woodcutter to the leaderboard, cooldowns and caps) — a V2-01B-4 defect-fix item.
6. **Confirm Phase 1 may start** (V2-02C2-1, server-profile preset model + read-only preview) once G-0 passes.

**Nothing in Phase 1 starts before this gate passes.**
