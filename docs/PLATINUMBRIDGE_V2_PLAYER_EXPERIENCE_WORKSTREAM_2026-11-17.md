# PlatinumBridge V2 — Player Experience Upgrade Workstream

**Date:** 2026-11-17  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Active branch:** `feature/standalone-core-v2`  
**Status:** PX-01 through PX-04 source batches are implemented at their documented first-pass scope; PX-05 weapon mastery choices, per-target anti-farm and ranked humanoid mob equipment are now source-implemented with focused tests authored; local build/test and Paper/Bedrock acceptance remain pending  
**Authority:** This is the active player-experience workstream addendum to [Project Status and V2 Roadmap](PLATINUMBRIDGE_PROJECT_STATUS_AND_V2_ROADMAP_2026-11-16.md). It does not reopen V1 or replace the V2 feature register.

## 1. Owner decision and working method

The Owner approved this as the next major V2 work series on 2026-11-17.

The goal is to make PlatinumBridge feel like one joined-up survival RPG rather than a collection of disconnected plugin menus. Prioritise complete, rewarding player journeys and visible gameplay improvements while extending existing services. Do not rebuild systems that already exist.

**Session style is explicitly changed:** work in large, coherent batches. During a working session, continue through the assigned batch and its safe dependent subtasks without stopping for mini-reports, repeated approval prompts for already-approved in-scope work, or tiny progress summaries. Do not stop after each file or small test. Deliver one consolidated end-of-session report covering the whole session: completed work, commits, tests actually run, failures/limitations, and what remains. If a genuine blocker, scope conflict, destructive action, live-server operation, paid service, or decision outside this approval is encountered, stop only that affected action and continue other independent approved work where safe.

This is not permission to alter the live MineKeep server, production player/economy/world data, merge, release, deploy, change external plugin configuration, introduce paid services, or perform irreversible operations. Those still require separate explicit approval. Local Termux build/test remains the Owner's normal verification route. Keep source implementation, automated verification, Paper runtime, Java/Bedrock acceptance and release certification as separate statuses.

## 2. Product decisions captured from Owner feedback

### Character and progression
- Bring player profile, level/XP, attributes, skills, skill trees and professions together in one Character destination.
- Explain where stats and bonuses come from and what affects them.
- Complete meaningful skill progression: XP sources, levels, rewards, prerequisites, skill points, active/passive abilities, branch unlocks, profession links and safe respec rules.
- Connect stats/builds to real gameplay consumers; do not leave a catalogue of decorative values.
- Benchmark against AuraSkills and SkillTree behaviours, while implementing original Platinum-owned systems.

### Menus and navigation
- Reduce unnecessary menu depth. A top-level tab should open its useful content rather than a second page containing one lonely button.
- Community should expose Friends, Parties, Guilds and related destinations directly in its page where the platform allows.
- Establish one shared navigation/session convention and use it consistently.
- Standard page Back action: arrow in the bottom-centre slot of the 54-slot inventory.
- Reserve the red stop-sign control for reset actions; it is not a generic close/back button.
- Put Emergency Respawn in a bottom corner. Place Return to Kingdom and Return Home alongside it; show Return to Guild in the same area when applicable.
- Audit the existing live-designed menus and external DeluxeMenus/EconomyShopGUI configuration before migrating or replacing their layouts. Preserve existing entry points and rollback routes. Do not invent a replacement visual design from Java class names alone.
- Keep Bedrock/mobile and controller usability in scope; Java inventory parity alone is not acceptance.

### HUD, scoreboard and encounters
- Retain thirst and stamina as fixed meters.
- Evaluate and implement mana and temperature as additional fixed meters only where their authoritative gameplay values, update lifecycle and client rendering are sound. Do not display decorative/unbacked values.
- Make the rotating scoreboard accurate and useful: level/XP, money, health/important condition, injuries (e.g. poisoned or broken leg), active buffs/debuffs and selected relevant activity/world information. Avoid clutter.
- Ordinary mobs must not occupy the boss bar merely because they are nearby. Use unseen / genuinely spotted / actively engaged states, with sensible expiry and priority. Bosses and elite encounters take precedence. Avoid duplicating ordinary overhead nametags.

### Equipment and creatures
- Extend the existing `EquipmentMasteryModule`; do not create a parallel weapon XP system.
- Weapons should gain mastery through legitimate use, retain per-item progression, and unlock balanced bonuses/enchantment choices at milestones. Verify anti-farm, transfer, durability, projectile and persistence behaviour.
- Add stronger mob equipment by deliberate archetype/tier (e.g. veteran, elite, champion, boss), not random gear on every ordinary mob. Connect equipment, abilities, difficulty, loot and encounter display rules.

### Shop and companions
- Audit and rebalance the shop using item rarity, protection/damage/usefulness, acquisition effort, progression stage, buy/sell relationships and economy health. Do not simply make every armour piece a different arbitrary price.
- Recover parity gaps including catalogue navigation, quantity selection, confirmations, receipts/history, safe failure states and the old SellGUI drag-and-drop journey where relevant.
- **Narrow companion scope is re-approved:** make companions already supported by the current system purchasable through the shop, with a clear catalogue and safe purchase/ownership flow. This does not reactivate broad taming, flying mounts, advanced vehicles or other previously deferred companion expansion.

### World and chat announcements
- Add controlled player-facing announcements for meaningful boss/elite kills, valuable/rare drops, important drops left uncollected beyond a configured duration, major weather changes, Blood Moon/world events, supply drops and important community events.
- Use severity, audience, cooldowns, deduplication and configurable thresholds. Ordinary mob deaths and routine item drops must not spam chat.
- Console diagnostics remain detailed; player chat receives only useful, curated events.

### Test Mode
- Complete Test Mode only after proving isolation from production profiles, economy, world, permissions, storage and external integrations.
- Keep the current global activation barrier in place until the safety conditions and owner-controlled activation path are verified.
- Test Mode is a separately gated workstream; never claim it is available merely because the Control Catalogue or setup wizard exists.

## 3. Historical benchmark checklist to reuse

Use the existing parity and benchmark documents as requirements evidence, not as a reason to copy third-party code or binaries:

- AuraSkills: skill XP sources, level rewards, stats, abilities, anti-farming and integration surface.
- SkillTree: branches, prerequisites, unlock points and respec.
- EliteMobs: elites, bosses, phases, abilities, encounters, dungeons and loot.
- LevelledMobs: deterministic level scaling, caps, display rules and custom drops.
- SmartSurvivalRPG: thirst, stamina, temperature, injuries, weather/events, hordes, supply drops and survival statistics.
- EconomyShopGUI: categories, subsections, buy/sell, quantity, pricing, multiple currencies/discounts where approved, receipts, history and Bedrock usability.
- DeluxeMenus: conditional visibility, action-time permission checks, disabled reasons, confirmation, pagination and consistent navigation.
- SimpleScore: a useful scoreboard coordinated with action bars, boss bars, titles and nameplates.

Retain the existing policy: Platinum owns its gameplay, profiles, progression, survival, economy, items and player journeys; mature specialist infrastructure such as WorldGuard, CoreProtect, LuckPerms, Geyser/Floodgate, ViaVersion and profiling tools remains external unless a separately tested migration is approved.

Reference records:
- [Standalone Parity and Dependency Review](STANDALONE_PARITY_AND_DEPENDENCY_REVIEW.md)
- [Current Plugin Benchmark](PLATINUMBRIDGE_CURRENT_PLUGIN_BENCHMARK_2026-11-10.md)
- [UI Integration and Preservation Rules](UI_INTEGRATION_AND_PRESERVATION.md)
- [V2 Feature Register](PLATINUMBRIDGE_V2_FEATURE_REGISTER.md)
- [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md)

## 4. Large implementation batches

These are delivery batches, not one-file tasks. During each session, complete as much of the coherent batch as possible, including focused tests and documentation. Split only where a real dependency, safety boundary or reviewability issue requires it.

### PX-01 — Source audit, dependency map and player-journey design
- Inspect current source for Character/profile, stat provider, skill definitions, build nodes/specialisations, professions, menu router/session framework, HUD coordinator, EquipmentMasteryModule, companion catalogue/shop, economy catalogue and announcement/event services.
- Reconcile source against the feature register and historical parity checklist.
- Trace each journey from entry point through permission/capability checks, service calls, persistence, feedback and recovery.
- Identify duplicate authorities, dead menu routes, missing consumers, unfinished screens and existing tests.
- Record exact existing source to extend and an implementation dependency graph.
- Import/review existing menu/shop configuration only if the Owner supplies it; otherwise preserve external designs and document that visual parity cannot yet be verified.
**Exit:** an evidence-based implementation map and final acceptance checklist; no speculative rebuild.

### PX-02 — Character, skills, professions and stat integration
- Build the unified Character destination on existing profile/stat/build/skill/profession services.
- Complete the connected player journey for profile, level/XP, attributes, skills and profession progression.
- Connect skill XP, level rewards, stat effects and unlocks to real gameplay actions.
- Implement meaningful skill-tree branches, prerequisites, points, active/passive unlocks and safe respec where existing contracts support it.
- Show explanations for stat/bonus sources and locked/unavailable reasons.
- Add persistence, anti-farm, offline/restart and permission tests.
**Exit:** a player can understand their character and make meaningful progression choices; displayed values are backed by real services.

### PX-03 — Shared menu navigation and consolidation
- Establish/reuse one shared menu session/router and reusable page navigation.
- Implement the agreed Back/reset/respawn/return navigation convention.
- Flatten Community and Character routes; remove unnecessary intermediary pages and one-action screens where safe.
- Integrate the character/skills experience into the main menu without adding a competing launcher.
- Preserve commands, existing entry points, permission visibility, external configuration and rollback.
- Add click/drag/shift-click, stale-session, permission, disabled-route and navigation tests.
**Exit:** consistent shallow navigation across the migrated pages, with no dead clickable controls or accidental reset/close behaviour.

### PX-04 — HUD, scoreboard, status and combat-aware boss bars
- Audit every current writer for sidebar, action bar, boss bar, titles, tab and nametags.
- Extend the shared UI coordinator rather than allowing modules to compete.
- Retain thirst/stamina and add mana/temperature only after confirming authoritative service values and update rules.
- Make rotating scoreboard fields accurate, prioritised, readable and configurable.
- Implement unseen/spotted/engaged enemy display states, expiry and boss/elite priority.
- Add Java/Bedrock fallback and coexistence tests.
**Exit:** stable four-meter HUD where supported, accurate useful scoreboard and encounter displays that do not track arbitrary nearby mobs.

### PX-05 — Weapon mastery, enchantments and mob equipment
- Extend and harden EquipmentMasteryModule for per-item XP, levels and milestone rewards.
- Define balanced enchantment/bonus selection and compatibility with item rarity/metadata.
- Prevent trivial XP farming and validate persistence, item transfer, durability, armour and projectile behaviour.
- Add controlled equipment/loadout archetypes for stronger mobs and bosses.
- Integrate mob gear with scaling, encounter priority, drops and loot balance.
**Exit:** repeatable, testable weapon progression and distinct stronger enemy tiers without ordinary-mob gear spam.

### PX-06 — Shop, pricing, SellGUI parity and companion purchases
- Audit the current native catalogue against available legacy shop evidence; explicitly record missing legacy exports rather than guessing.
- Produce a price review using rarity, tier, protection/damage, effort, progression and buy/sell economy.
- Implement only evidence-backed price changes and regression tests; avoid arbitrary bulk repricing.
- Complete safe catalogue, quantity, confirmation, receipt/history and selling journeys.
- Add shop purchases for companions already supported by the existing companion system; validate ownership, duplicate purchase, refund/failure and persistence rules.
**Exit:** coherent, auditable shop journeys and companion purchases without reopening deferred mount/taming scope.

### PX-07 — Curated world announcements
- Add a central, bounded announcement policy/service or extend the existing event/UI infrastructure.
- Wire only meaningful events: boss/elite kills, rare/valuable drops, long-uncollected important drops, major weather, Blood Moon, supply drops and community events.
- Add cooldown, deduplication, severity, audience and configuration controls.
- Test that ordinary deaths/drops remain quiet and that restart/repeated events do not spam.
**Exit:** useful in-game information with no routine chat flood.

### PX-08 — Test Mode isolation and activation gate
- Audit the setup wizard, Control Catalogue, storage namespaces, module lifecycle, command/capability enforcement, world/economy/profile services and external adapters.
- Prove that Test Mode cannot mutate production data or gain production permissions.
- Add disposable test fixtures and negative isolation tests.
- Implement owner-controlled activation/deactivation and safe status visibility only after every isolation prerequisite passes.
- Keep unavailable/blocked with explicit reasons if any boundary remains unproven.
**Exit:** Test Mode is either genuinely isolated and accepted or remains safely blocked; never expose a false-positive mode.

## 5. Estimated working sessions

**Planning estimate: 8 substantial working sessions, with PX-08 potentially requiring a ninth session if isolation gaps are larger than the current documents suggest.** This is an effort estimate, not a calendar promise. One session may cover more than one sub-batch when dependencies and tests allow; do not artificially stop at a batch boundary.

| Session | Main coverage | Intended substantial result |
|---|---|---|
| 1 | PX-01 plus initial PX-02 implementation | Complete source map and begin/complete the core Character/Skills service integration where evidence permits. |
| 2 | PX-02 continuation | Finish the connected Character, skill-tree, profession and stat-explanation journey with tests. |
| 3 | PX-03 | Shared navigation and meaningful menu consolidation across the agreed pages. |
| 4 | PX-04 | HUD/scoreboard/boss-bar coordination and focused tests. |
| 5 | PX-05 | Per-item weapon mastery progression and stronger mob equipment archetypes. |
| 6 | PX-06 | Shop audit/rebalance, selling parity and existing-companion purchase journey. |
| 7 | PX-07 plus cross-workstream integration | Curated announcements and end-to-end checks across the player-facing work. |
| 8 | PX-08 | Test Mode isolation audit, negative tests and activation gate; reserve a ninth session if required. |

A realistic range is **8–9 large sessions**, not eight tiny commits or eight guaranteed calendar days. The source audit may change the exact effort. If a workstream has more missing foundations than expected, record the evidence and adjust the session estimate rather than pretending it is complete.

## 6. Session execution and reporting rules

- Do not send mini-reports after each subtask, file or commit.
- Do not stop after a small batch merely to ask whether to continue within this approved workstream.
- Work through the session's connected tasks, tests and documentation in one sustained pass.
- Prefer a few coherent commits per session over a stream of tiny commits.
- Keep the working tree and branch state safe; inspect before writes and never overwrite unrelated work.
- Run focused tests as they are added and the broadest practical local test/build at the end of the source session when feasible.
- If a full test suite is too expensive or fails, report exact scope and do not claim success.
- Do not claim Paper runtime, Bedrock, MineKeep or release acceptance from unit tests.
- End each session with one concise consolidated report: session/batches covered, commits, files/systems changed, tests and exact outcomes, remaining blockers, and next session. No running commentary unless a genuine blocker requires the Owner.
- At the end of the full workstream, provide one consolidated roadmap reconciliation and updated session estimate.

### PX-05 implementation continuation — 2026-11-17

- Existing per-item mastery remains the sole authority. Melee and projectile combat XP now require a successful hostile-mob hit and are claimed once per item/target; spawner-generated mobs do not grant combat XP. Rewards scale within a bounded range by saved mob rank and level.
- Bow/crossbow XP is awarded on projectile impact rather than on firing, so missed shots grant no mastery. PvP does not receive weapon mastery damage bonuses or combat XP.
- Level 5 and 10 now expose category-specific, compatibility-checked enchantment choices through an Equipment Mastery subpage. Each choice is permanent for that item; existing legacy automatic milestone enchantments are recognised and preserved.
- Added deterministic loadouts for supported humanoid Veteran/Elite/Champion/Boss mobs. Common/Hardened and unsupported/non-humanoid mobs receive no generated equipment. Existing equipment is preserved; rank-based drops are low and configurable.
- Added focused pure-rule tests for combat claim caps, rank-scaled XP and mob loadout selection. Tests are authored, not run; Paper runtime and item-drop balance remain unverified.

## 7. Verification and release boundaries

For each vertical, track separately:
1. Source implementation.
2. Local automated tests/build (normally run by the Owner in Termux).
3. Disposable Paper startup, lifecycle, restart and recovery.
4. Java and Bedrock/mobile/controller player acceptance.
5. Production deployment/release decision.

No step implies the next. The Owner retains approval over live MineKeep changes, production data/configuration, merge, release and deployment.

## 8. Initial status

All PX batches are **APPROVED / PLANNED**, not implemented by this planning document. PX-01 is the first execution batch. The current source branch is `feature/standalone-core-v2`; `feature/standalone-core` remains frozen as the historical V1/backup reference.


### Latest continuation — 2026-11-17

- Character skills and professions now preserve the Character overview as their return destination, including skill details, Equipment Mastery and active-job confirmation.
- Skill detail screens explain configured per-level stat bonuses and supported reward-source IDs; skill list display/click order is aligned.
- Community category entry points are flattened into Friends, Groups & Guilds, Mailbox, Player Trading, Trade Requests and Community Tools, with click-time guards and updated regression tests.
- Source-only; local Gradle verification and in-game acceptance are still required. No live server, economy, deployment, merge, release or Test Mode changes.


### Shared menu navigation foundation — 2026-11-17

- Added reusable bottom-centre navigation slot calculation and unit tests for 9–54 slot inventories.
- Migrated category roots, Character/Profile/Survival/Progression/Skills/Professions/Equipment Mastery/skill details/Forge and shop/market back controls to the shared bottom-centre slot.
- Category roots use a back arrow to close; Emergency Respawn now sits at the bottom-left of Player & Profile and its confirmation back control is bottom-centre.
- Reset/destructive actions remain separate and explicitly confirmed. Local build/test and in-game acceptance are pending.


### Compact community navigation — 2026-11-17

Applied the shared bottom-centre back layout to compact community menus and confirmation screens.
Community Groups: Diplomacy moved to slot 24, Back at 22. Party Travel: Decline moved to 21, Accept remains 20, Back at 22. Towns & Nations: nation-election action moved to 23, Back at 22.
Faction and settlement confirmations now have explicit Back controls. Treasury History uses a 36-slot inventory to retain its 17 entries while placing Back at slot 31. The Handbook keeps its original footer because its bottom-centre slot is occupied by Village Services.
Unit tests already cover 27- and 36-slot bottom-centre positions; local Gradle and in-game verification remain pending.

PX-04 — Character gameplay integration, first pass — 2026-11-17

### Character gameplay integration — 2026-11-17

- Wayfinder's `ability:trail-mark` now has a real Ability Engine registration in MovementAbilityModule. AbilityService continues to enforce the profile entitlement before and after the pre-activation event. It requires the Character Build gameplay feature, a nearby living hostile `Monster`, and 8 stamina; it has a 30-second cooldown. Activation points the player's compass at the nearest valid hostile within 24 horizontal / 12 vertical blocks, then restores the previous target after 8 seconds only if the player has not changed the compass target in the meantime.
- Bulwark's `passive:unyielding` contributes +0.02 defence; Duelist's `passive:measured-strike` contributes +0.02 outgoing damage. Both appear in the canonical derived-stat source breakdown and flow through the existing bounded PvE CharacterBuildDamageModifier. PvP and named boss protections remain unchanged.
- Added service-level regression coverage for both passive contributions and their source attribution.
- `passive:deep-survey` is still declared but has no safe gameplay consumer yet. Mining speed / gathering yield remain projections only; do not present this passive as active. It needs a separate anti-farm and block-drop/mining adapter design.
- Source-only. Tests/build and Paper runtime behaviour have not been verified. No live server, deployment, merge, release, economy mutation or Test Mode activation.

### HUD progression and temperature pass — 2026-11-17

### HUD progression and temperature pass — 2026-11-17

- The fixed resource area now keeps Thirst and Stamina and adds a permanent Temperature meter whenever the existing Survival temperature feature is enabled. It uses the configured hypothermia/heatstroke thresholds, displays the actual °C value, and changes to warning/critical colours at the real danger bands.
- Sidebar rotation now has three panels: Player (level, XP, cash), Character (active profession and level plus Mining, Fighting, Defence and Agility skill levels), and Survival (injury/illness count and other survival context). The repeated Agility/Temperature rows were removed from the Survival panel where they are now represented in the fixed meter / Character panel.
- Added pure helper tests for temperature range mapping, threshold colours and warning output.
- Mana remains intentionally absent from the HUD: source audit has not identified a dedicated mana resource service or gameplay consumer. A decorative or fabricated meter would be misleading. The next resource batch needs to introduce a profile-backed, bounded resource with real ability costs/regeneration before displaying it.
- Source-only; Gradle and in-game verification pending.

### Mob tracker visibility and encounter priority — 2026-11-17

### Mob tracker visibility and encounter priority — 2026-11-17

- Mob tracker bars no longer appear solely because a hostile is nearby. A mob must currently be in the viewer's line of sight, be within the short spotted-memory window after being seen, or be in/just out of combat with that viewer.
- Spotted memory lasts 3 seconds. Engagement is remembered for 6 seconds and is recorded from mob targeting and player/mob damage events (including projectile shooters).
- The tracker prefers higher encounter ranks (Boss, Champion, Elite, Veteran, Hardened, Common) and then prefers an engaged mob within the same rank before distance.
- Added pure policy tests for unseen/spotted/engaged expiry and rank priority. Existing per-viewer opt-in, scan limits and single tracked bar are preserved.
- Source-only; Gradle and live Paper behaviour remain unverified.


### PX-02 continuation — canonical Character stat snapshot hardening — 2026-11-17

- Hardened the read-only Character stat projection so snapshot entries must use valid, known stat IDs and each map key must match the contained stat definition.
- Source-contribution IDs are now validated as nonblank, bounded identifiers before they enter immutable snapshots. Non-finite contribution values remain rejected.
- Added regression coverage for mismatched keys, unknown stat IDs, blank source IDs and overlong source IDs, while preserving defensive-copy/immutability coverage.
- This is a data-integrity boundary only: it does not apply any additional gameplay effects or change balance.
- Source-only. Automated tests/build have not been run in this environment; local Termux verification and Paper runtime acceptance remain outstanding.


### PX-02 continuation — profession reward anti-farm and duplicate-source pass — 2026-11-17

- Profession Hunter now rejects hostile mobs marked as spawner-spawned. The Profession module records the spawner origin itself, so this guard does not depend on the general progression listener being active.
- Profession rewards for breaking tracked placed blocks are suppressed. The tracking set is bounded to 100,000 block locations; placed blocks and ore-like block formations are recorded, and the marker is consumed when the block is broken.
- Removed the duplicate Foraging skill award from Woodcutter and Forager profession actions. The native skill progression listener remains the sole owner of the foraging skill XP for those same block-break actions; profession XP remains separate.
- Added a pure reward policy and regression tests for hostile-kill eligibility, spawner exclusion and placed-block exclusion.

- Profession XP listeners now evaluate cancellable gameplay events at Bukkit MONITOR priority with ignore-cancelled enabled, preventing rewards from being granted before protection or other plugins make their final cancellation decision.
- Explorer profession cooldowns now use the profile-backed per-profession last-award timestamp instead of a session-only map. The cooldown survives normal profile save/reload and a backwards system-clock adjustment cannot shorten it; deterministic boundary tests cover the policy. As with ordinary skill/profession XP, an abrupt crash before the next profile autosave can still lose recent state.
- Important limitation: the profession placed-block marker is in-memory and bounded, so it does not survive a server restart and very old entries can be evicted. It is an additional session-level anti-farm layer, not durable provenance. A persistent block-provenance design remains necessary before claiming restart-proof placed-block protection.
- Source-only. Gradle tests/build and Paper runtime behaviour have not been run in this environment. No MineKeep, live configuration, deployment, merge or release changes.


### PX-02 continuation — quest and Guild objective anti-farm pass — 2026-11-17

- QuestService now marks spawner-created hostile mobs and excludes them from the Monster Hunter quest, rotating challenge and downstream Guild Monster Hunt progress.
- QuestService tracks placed resource blocks and ore-like block formations for the current session. Breaking a marked block does not advance Gather Wood or Mine Ore objectives, so the same protection applies to linked rotating and Guild objectives.
- Consolidated the Gather Wood and Mine Ore block-break routing so one block event consumes one provenance marker and cannot accidentally pass through two separate listeners.
- Added pure eligibility policy tests for hostile-mob and block objective provenance.
- Limitation: as with the native skill/profession trackers, quest block provenance is currently bounded in-memory state and does not survive restart. Durable world/block provenance remains open; do not claim restart-proof protection.
- Source-only. Gradle tests/build, Paper runtime and Guild challenge acceptance remain unverified. No live server, deployment, merge or release changes.


### PX-02 continuation — reward-source ownership and Character stat consistency — 2026-11-17

- Skill definitions now act as an actual allow-list for gameplay XP sources. Native event rewards check the declared source before adding XP; hostile-kill Fighting and movement Agility use the same check even though those rewards are applied inside their larger progression transactions.
- Alchemy distinguishes brewing-stand progression (`potion.brew`) from Alchemist potion-use progression (`potion.throw`). Both are declared by the default Alchemy definition, and a server owner can disable either path by removing its source from that skill's configured allow-list. Profession-linked skill XP now respects that allow-list too.
- Defensive skill XP cooldowns now use the profile-backed `skills.defense.last_award_at` timestamp rather than a session-only map. The deterministic policy rejects a backwards clock adjustment and is covered at the cooldown boundary. The timestamp follows normal profile autosave durability; an abrupt crash before autosave can still lose the most recent cooldown update.
- Character build bonuses now derive skill levels from the canonical cumulative XP and that skill's configured curve, rather than trusting a cached `skills.<id>.level` field. This keeps Character attributes aligned with the Skills screen's XP-derived level even when the cached level field is missing or stale.
- Character stat values now validate that `base + bonus = total` and that the sum of named source contributions equals the bonus. The Character overview can therefore rely on a consistent source breakdown instead of presenting a mismatched explanation.
- Added/expanded regression coverage for source allow-lists, potion-use Alchemy, persisted cooldown policy, XP-derived Character bonuses, and stat-source reconciliation.
- Source-only. Gradle tests/build and Paper runtime verification have not been run in this environment. No MineKeep, deployment, merge or release changes.

- Follow-up validation tightened the stat snapshot contract further: enabled snapshots must contain all six canonical attributes, source IDs are normalized to lowercase and must remain unique after normalization, and each source list must reconcile exactly (within floating-point tolerance) to the declared bonus and total. Tests cover incomplete snapshots and duplicate normalized source IDs.
- Character build/stat tests now seed cumulative skill XP rather than cached level fields, matching the corrected production source-of-truth rule.


### PX-02 continuation — boss reward ownership and encounter separation — 2026-11-17

- Added `boss.contribution` as a distinct, configurable Fighting XP source. BossPhaseListener now checks the active Fighting definition before opening contributor reward transactions; removing that source disables this route without disabling ordinary Fighting rewards.
- Ordinary hostile-mob progression now excludes entities identified as bosses (vanilla boss types and custom mobs marked with the shared `mob_rank=boss` persistent-data key). This prevents a custom boss that is also a Bukkit Monster from receiving both ordinary kill Fighting XP and boss contribution Fighting XP for the same encounter.
- Added a pure policy test for ordinary-hostile versus boss reward ownership and expanded the default Fighting source tests.
- Hunter profession progression remains its own profession track; it no longer grants linked Fighting XP. Boss contribution is the separate Fighting reward path for boss encounters.
- Source-only. Gradle tests/build and Paper runtime verification remain outstanding. No MineKeep, deployment, merge or release changes.


### Shared resource-block provenance — 2026-11-17

- Replaced three separate in-memory placed/formed-block trackers in Progression Gameplay, Professions and Quests with one shared service.
- Markers are stored in the owning Paper chunk's persistent data, so they survive ordinary server restarts and chunk unload/reload. Every listener reads the marker before a next-tick cleanup, ensuring all reward systems see the same provenance for the same break event.
- Per-chunk marker storage is bounded. A full or malformed marker catalogue switches that chunk to a persistent fail-closed state instead of evicting old markers and allowing farmed blocks to pay out. Unsupported world heights also fail closed for the affected chunk.
- Added pure codec/coordinate tests for negative and positive heights, round-trip encoding, malformed data and capacity bounds. These tests are authored but not run; local Gradle compilation, Paper startup, chunk persistence and event-order verification remain outstanding.


- Follow-up hardening: immature ageable crops are now marked when planted, not only after they mature. This closes the placed-crop farming gap that remained when placement checks required a mature crop. Marker cleanup scheduling failure retains the marker and logs once, preserving fail-closed reward handling.


### Character stat gameplay consumers — 2026-11-17

- Added a gated Character Build gameplay-effects listener for the previously projection-only Mining Speed and Gathering Yield stats.
- Mining Speed is applied through Paper's native player block-break-speed attribute using one stable, transient Platinum modifier. The modifier is refreshed on join and every second, removed when the feature is disabled, and cleaned up on module shutdown.
- Gathering Yield applies a bounded bonus chance to eligible natural ore, mature crop and wood/leaf drops. It checks the shared persistent provenance service first, so player-placed or formed resources do not receive the bonus. Per-item stack sizes remain within their normal maximum.
- Added pure bounded-rule tests for mining multiplier caps, yield probability boundaries and invalid inputs. Source-only; local Gradle and live Paper behaviour still need verification.


### Reward-path and Character consumer hardening — 2026-11-17

- Hardened boss-contribution reward setup and per-player ledger start handling so unavailable reward services or malformed contribution entries are skipped safely rather than escaping the death listener.
- Documented the /platinum skills give command as an administrative override; it is permission-gated and intentionally bypasses gameplay reward-source allow-lists.
- Mining Speed's transient attribute modifier is now only replaced when its value actually changes, avoiding unnecessary per-second attribute churn. Gathering Yield is limited to crop and wood/leaf drops by default; mining progression affects mining speed, not unrelated resource-yield bonuses.


### Character stat coverage and Deep Survey — 2026-11-17

- Connected the Health stat to the native maximum-health attribute with a 20-HP bonus cap. Current health is never increased when the maximum rises; it is only clamped if a reduction would leave current health above the new maximum. The transient modifier is removed on quit/shutdown and when the gameplay feature is disabled.
- Implemented the Prospector's Deep Survey passive as a bounded additional 5% ore-drop yield chance. It only applies to natural ore, requires the actual build entitlement, and uses shared persistent block provenance to exclude placed/formed resource blocks.
- Added pure tests for health caps/current-health preservation and Deep Survey gating/caps. The Character stat set now has native consumers for health, stamina, mining speed, gathering yield, outgoing damage and defence. Paper runtime and balance acceptance remain outstanding.


- Player-facing Character build node lore now explains the actual effect and limits of each shipped entitlement. Unregistered/custom entitlement IDs are explicitly shown as having no registered gameplay effect rather than being presented as functional.
- Character health is labelled in health points (20 HP = 10 hearts), matching Paper's native maximum-health attribute and preventing the previous unit ambiguity.


### Gathering-yield anti-duplication hardening — 2026-11-17

- Character gathering-yield effects reject Silk Touch tools before modifying resource drops. This prevents duplicating the ore/log/leaf block item itself.
- Added a pure eligibility rule and regression cases for placed resources, Silk Touch and the Deep Survey ore gate.
- Natural-resource provenance remains a required independent check; this is an additional guard, not a replacement.
- Verification is source-only; the local Gradle test/build and Paper runtime remain outstanding.


### Fighting kill progression ownership — 2026-11-17

- Separated ordinary hostile-mob Fighting XP from Platinum XP eligibility. Fighting no longer depends on Platinum kill XP being enabled or the Platinum XP cooldown being ready.
- Added its own persisted per-player cooldown statistic and configuration key, `core.skills.rewards.fighting-kill-cooldown-seconds` (default 3 seconds).
- Both reward channels remain under one per-mob transaction and share the spawner/boss exclusions. Each channel is only applied when its own configured amount, source allow-list and cooldown permit it.
- Added pure policy coverage for Fighting eligibility. Local Gradle verification and Paper runtime validation remain outstanding.


### Skill-source and profession rollback audit — 2026-11-17

- Alchemy now distinguishes drinking a potion (`potion.consume`) from throwing a splash potion (`potion.throw`); brewing remains `potion.brew`. The profession bridge now labels potion consumption correctly, and the default Alchemy allow-list/tests cover both action types.
- Profession reward rollback now restores the in-memory cooldown entry as well as profile XP/level/timestamp state. Runtime failures during the linked-skill award path also trigger rollback instead of leaving profession XP half-applied.
- These changes are source-implemented; test/build execution and live Paper behaviour remain unverified.


### Archery reward anti-farm — 2026-11-17

- Archery XP now requires a successful arrow hit on a living target and uses a persisted per-player cooldown, separate from the Fighting and Platinum kill cooldowns.
- Added `core.skills.rewards.archery-cooldown-seconds` (default 1 second). The cooldown timestamp is only advanced after the skill allow-list accepts and the XP award succeeds.
- Source-only change; local Gradle and Paper/Bedrock verification remain pending.


### Character combat boss exclusion consistency — 2026-11-17

- Character-build PvE damage modifiers now read the shared persistent `mob_rank=boss` marker directly rather than relying on the Mob Profile module's runtime state. Custom bosses therefore keep their boss damage exclusions even if that optional module is unavailable.
- Added normalized boss-rank policy tests. Vanilla boss exclusions, PvP exclusions and the existing damage caps remain unchanged.


- Shared provenance cleanup now checks that the original block position is still air before consuming its marker. If another plugin/player immediately replaces the block, the marker is retained rather than accidentally clearing provenance from the replacement. Added a focused policy test.


### Equipment mastery resource provenance — 2026-11-17

- Equipment mastery now marks resource blocks created by block-form events as non-natural, in addition to player-placed blocks. This closes the obvious cobblestone/stone/ore formation farming path for tool mastery XP.
- The check is limited to block types that can award tool mastery, avoiding needless per-coordinate chunk metadata for unrelated block formations.
- Existing marker storage and cleanup remain backward compatible. Added classification tests; runtime event ordering and chunk persistence still require Paper verification.


### Equipment mastery boss-target coverage — 2026-11-17

- Equipment mastery combat bonuses and per-item target claims now include the four named vanilla bosses and custom entities carrying `mob_rank=boss`, even when they do not implement Bukkit's `Monster` interface.
- The same target classification is used for weapon XP, projectile XP, armour-use XP and combat bonuses. Ordinary passive living entities remain excluded.
- Added pure target-eligibility tests. Paper runtime, boss damage balance and item-transfer acceptance remain outstanding.


- Follow-up: named vanilla bosses without a custom rank PDC value now receive the Boss mastery reward tier, not the common-mob baseline. Added rank-normalisation coverage.


- Equipment mastery block-break rewards also consult the shared resource provenance service, in addition to their legacy per-coordinate marker. This keeps its XP path aligned with the same placed/formed resource exclusions used by Skills, Professions and Quests.


- Equipment mastery marker cleanup is now deferred until the next server tick and removes a marker only if the block position is still air. If a replacement block appears, its non-natural marker is retained; scheduler failure also keeps the marker fail-closed and logs once.

### Defence skill reward source hardening — 2026-11-17

- Defence XP now requires damage from a player or hostile mob, directly or through a projectile. Environmental damage (falling, fire, drowning, cactus, void and similar sources) no longer grants Defence XP.
- The existing persisted cooldown remains in place as a second anti-farm layer. The source check is deliberately independent of the cooldown.
- Added deterministic policy tests for combat-source eligibility. This remains source-only until the local Gradle suite and Paper event behaviour are verified.

### Player-facing prestige milestone — 2026-11-17

- Connected the existing CharacterBuildService prestige milestone to the Character overview menu.
- Players can now claim the milestone once they reach the configured maximum Platinum level. The overview shows current prestige, maximum level and whether the milestone is ready/already claimed.
- Claiming prestige is non-destructive: XP, level, inventory, build nodes and specialisation are not reset.
- The prestige count and claimed-level marker are saved together through the player profile store. If the save fails, both values are restored in memory and the player is told the claim did not complete.
- Existing service tests already cover reaching maximum level and rejecting a duplicate claim. Menu interaction and persistence still require Paper acceptance.

### Shared spawner-origin anti-farm policy — 2026-11-17

- Added one shared spawn-origin policy used by Platinum XP/Fighting XP, Professions, Quests and Equipment Mastery.
- Ordinary gameplay rewards are now suppressed for standard spawners, spawn eggs, dispenser-spawned eggs and trial spawners. Previously, some systems only excluded the standard SPAWNER reason.
- Natural, chunk-generation and reinforcement spawn reasons remain eligible under their other existing rules.
- Added pure regression tests for the excluded and retained spawn reasons. These tests are authored but not run; Paper spawn-event coverage remains part of runtime acceptance.

### Alchemy reward attribution and water-bottle farming — 2026-11-17

- Brewing-stand owner attribution is now consumed by the first completed brew batch. A player who merely opened a stand can no longer receive repeated Alchemy XP from unattended hopper-fed batches.
- Potion consumption and splash/lingering throws now require a potion item with a base effect or custom effects; plain water bottles no longer count as Alchemy actions.
- Added deterministic tests for effect-potion eligibility. Brewing owner consumption and actual Paper potion metadata/event behaviour still require runtime acceptance.

### Skill reward failure isolation — 2026-11-17

- A player-specific skill award failure (for example, malformed or overflowing profile XP) no longer disables that skill's reward hook for every player on the server.
- Missing skills in the active catalogue remain disabled fail-closed; individual award errors are logged once per skill and skipped only for the affected event/profile.
- This prevents one bad profile from taking progression away from the entire player population. Source-only; failure-injection and Paper acceptance remain pending.

### Boss contribution spawn-origin protection — 2026-11-17

- Extended the shared spawner-origin exclusions to the boss contribution Fighting XP path. Custom bosses spawned from standard spawners, spawn eggs, dispensers or trial spawners are now marked and cannot grant contribution XP.
- Boss phases, encounter announcements and configured loot remain separate from this XP exclusion; the change only closes the progression reward route.
- Uses the same spawn-origin policy already covered by the new pure tests. Boss spawn/death acceptance remains a Paper runtime check.

### Activity-to-quest objective mapping — 2026-11-17

- Fixed a buried-treasure quest progression gap: the discovery event advanced the shared `discover_structure` activity objective, but the one-time quest is identified as `treasure_hunter`. The shared objective policy now maps that activity to the correct quest ID while retaining the same objective for rotating challenges.
- Added regression coverage for the mapping and normal same-ID quest objectives. This closes the missing quest progress path in source; end-to-end treasure chest interaction and reward persistence still need Paper acceptance.

### Boss-sourced Defence progression — 2026-11-17

- Extended combat-only Defence XP eligibility to vanilla bosses and custom entities marked `mob_rank=boss`, including boss-fired projectiles. Player attacks and hostile mob attacks remain eligible; environmental damage and non-hostile entity damage remain excluded.
- Projectile shooter eligibility is resolved against the originating entity, so a dispenser or other non-entity projectile source cannot manufacture Defence XP.
- The existing persisted per-player cooldown remains the rate limit. Event-level Paper acceptance is still required.

### Skills-to-Equipment Mastery navigation closure — 2026-11-17

- Restored the visible Equipment Mastery entry in the Skills menu at slot 25. It now reflects whether the feature is available and explains the item-specific XP and level/reward loop.
- The existing click route opens the equipped-item mastery view, where supported items lead to their level-5 and level-10 permanent reward choices. Back navigation returns to the same Skills context.
- Updated the menu action matrix so the documented interaction matches the actual menu. UI interaction still needs Java and Bedrock Paper acceptance.

### Defence attacker classification test seam — 2026-11-17

- Extracted the final Defence attacker classifier into a pure rules class while keeping projectile-shooter resolution in the gameplay listener.
- Added deterministic tests for players, ordinary hostile mobs, all four supported vanilla bosses, explicitly ranked custom bosses, and passive/non-boss entities.
- This makes the previously embedded boss eligibility rules independently regression-testable. The new tests have not yet been executed locally.

### PX-06 continuation — companion catalogue from Economy & Trading — 2026-11-17

- Added a feature-gated **Companions & Stable** entry to the Economy & Trading category. It opens the existing owner-scoped companion catalogue and reuses the current acquisition, purchase confirmation and receipt-history services rather than creating a second companion purchase system.
- The entry is shown only when the Adventure module and companion feature are actually available; click-time routing rechecks live feature readiness. The existing catalogue still shows marketplace purchasing as unavailable when the marketplace feature or a valid configured price is absent. No prices were invented or enabled.
- Purchase history now distinguishes an unavailable marketplace/journal from a genuinely empty purchase history, avoiding a misleading “No purchases recorded” message when the service is disabled or failed to open.
- Added pure category-routing tests for the companion feature gate. Tests/build and Java/Bedrock menu acceptance remain pending.


### PX-02 continuation — player-readable skill XP sources — 2026-11-17

- Skill detail screens now show a concise “How to earn this skill XP” section using player-facing actions (for example, eligible natural mining, successful projectile hits, boss contribution, brewing, potion use and fishing catches) instead of internal event/source identifiers.
- Added one shared label catalogue for all supported reward-source IDs. Unknown values remain explicit rather than being misrepresented as a supported action.
- Regression tests derive the supported-source set from the default skill catalogue, ensuring future default reward-source additions must also have readable labels.
- Source-only. Tests/build and Java/Bedrock Paper menu acceptance remain outstanding.


### PX-02 continuation — profession progression explanations — 2026-11-17

- Character summaries and the Jobs & Professions screen now use consistent player-facing profession names.
- Each profession entry explains the activity that currently earns its XP, based on the implemented reward listeners and successful marketplace commerce hook. The descriptions do not advertise unimplemented routes.
- Added regression tests covering every default profession and explicit fallback behaviour for unknown IDs.
- Source-only. Tests/build and Java/Bedrock Paper menu acceptance remain outstanding.


### PX-02 correction — mature planted crops and farming progression — 2026-11-17

- Found a real progression gap during the reward-loop review: the shared resource provenance marker correctly excluded placed/formed resources, but it also blocked the intended player-grown farming loop. Mature planted crops were marked when placed and then rejected before Farming skill or Farmer profession XP could be awarded.
- Both reward paths now allow a block through the provenance gate only when it is one of the supported fully mature farming crops. Immature crops remain ineligible; placed/formed ore, wood, leaves and excavation resources remain excluded. The shared crop classifier keeps skill and profession rules aligned.
- The crop marker is still consumed through the existing deferred cleanup path, preserving the shared provenance lifecycle and natural-resource gathering-yield exclusion.
- Added pure regression coverage for supported crop types, maturity boundaries, unsupported ageable blocks and the marked-resource exception.
- Source-only. Gradle tests/build and Paper event-order/runtime acceptance remain outstanding.


### PX-02 continuation — Wayfinder Trail Mark and Character tree usability — 2026-11-17

- Completed the player input path for Wayfinder Trail Mark. A player with the Wayfinder entitlement can sneak while grounded and not sprinting when an eligible hostile is within 24 blocks. It costs 8 stamina and uses a 30-second cooldown.
- Trail Mark now follows the hostile's moving location through the compass for an eight-second window, refreshing every five ticks. It stops if the player disconnects, dies or changes world; if the target dies or becomes invalid; or if the player changes their compass target. It restores the previous compass target only while the ability still owns the current target. Task cleanup is registered with module lifecycle and player quit handling.
- Tracking errors fail safely and attempt to restore the prior compass target. Added pure rules/tests for activation conditions, tracking continuation, compass ownership and bounded duration.
- Character build menus now use consistent readable names for built-in nodes, specialisations, attributes and unlocks; internal entitlement IDs are no longer presented as player-facing titles.
- Source-only. Gradle tests/build and live Paper input/compass acceptance remain outstanding.


### PX-02 follow-through — menu clarity and challenge availability — 2026-11-17

- Trail Mark refresh now restores the original compass target before starting a replacement session, avoiding a stale marker becoming the next session's saved compass target.
- Character and Skills menus render attribute names consistently; Jobs & Professions and the Activity Board show the player's active profession using its player-facing title. Profession XP and payout notifications now use the same titles.
- Quest-chain prerequisite names are presented as readable quest titles rather than internal IDs.
- Rotating challenge availability now checks the relevant optional feature gates, including `vehicles.racing.enabled`; unsupported custom objective IDs are hidden rather than advertised as activities that cannot progress.
- Added regression coverage for readable prerequisite titles and optional challenge availability. Source-only; Gradle tests/build and Paper gameplay acceptance remain outstanding.


### PX-02 skill and quest presentation polish — 2026-11-17

- Skill detail pages now show readable category and attribute labels. Default Defence uses the server's British spelling, and skill level-up notifications use each configured skill's display name.
- Archery reward guidance now matches the implemented successful-arrow-hit listener instead of implying every projectile type qualifies.
- Activity Board challenge visibility is fail-closed for unsupported objective IDs and respects the checkpoint-racing feature toggle. The quest prerequisite and active profession labels use player-facing names.
- Source-only; focused tests are authored but not run, and Paper gameplay verification remains outstanding.


### PX-02 Wayfinder entitlement enforcement correction — 2026-11-17

- Fixed an identifier mismatch between the registered `trail_mark` ability and its Character-tree entitlement `ability:trail-mark`. The central AbilityService previously derived an underscore-based entitlement and therefore did not recognise the declared kebab-case unlock.
- Added a validated shared mapping that converts registered snake_case ability IDs to stable kebab-case Character entitlement IDs. AbilityService now uses the mapping for its normal pre-activation gate and its recheck after pre-activation events.
- Kept the Character catalogue and player-facing menu on the existing kebab-case entitlement ID; the movement input gate checks the same ID. Added mapping tests and a cross-component assertion against the Character build catalogue.
- Trail Mark target selection is now a true inclusive 24-block three-dimensional radius, matching the player-facing description. Added range-boundary and invalid-number tests.
- Source-only; tests/build and Paper gameplay verification remain outstanding.


### PX-05 continuation — ranked equipment loot anti-farm — 2026-11-17

- Found that the existing shared MobSpawnRewardPolicy already excluded spawner, spawn-egg, dispenser-egg and trial-spawner mobs from ordinary gameplay rewards, but ranked mob equipment still received its normal vanilla equipment drop chances.
- MobProfileModule now marks those spawn origins before profile/loadout creation. Their generated ranked gear remains usable by the mob but has zero equipment drop chance, closing the repeatable gear-farming route without weakening the encounter.
- Centralised per-slot equipment drop chance validation in MobEquipmentRules: configured multipliers and base chances are bounded, while non-finite or invalid values fail closed to zero.
- Added regression tests for suppressed spawn origins, malformed/negative configuration and bounded loadout drop chances.
- Existing natural-spawn rank tiers, deterministic archetypes and ordinary/hardened no-gear rules are preserved. Source-only; Gradle tests/build and Paper loot/runtime acceptance remain outstanding.


### PX-05 loot-balance follow-through — 2026-11-17

- A further loot review found that Bukkit rolls each equipment slot independently. Applying the full rank drop chance to four armour slots plus weapon and shield made the total chance of receiving at least one item substantially higher than the documented per-rank figure.
- The rank loot budget is now distributed across the maximum six generated equipment slots. At the default boss 10% budget, each slot receives approximately 1.67%, keeping the combined chance of any equipment drop below 10% when all six slots are generated.
- Updated the configuration comment to explain the per-mob budget and the existing no-drop rule for player-controlled spawn sources. Added a regression test for the combined six-slot probability.
- This is a source-level balance correction; actual vanilla/Paper drop behaviour still requires runtime acceptance.


- Follow-through: equipment drop eligibility now delegates directly to the shared MobSpawnRewardPolicy used by the other gameplay reward systems. Added tests for all four excluded spawn origins and for natural/chunk-generated mobs remaining eligible.

 
> **Complete spawn-origin equipment drop suppression (2026-11-17):** Followed the anti-farm path through mobs that do not receive a ranked loadout. Previously, the no-drop marker was only applied to newly generated ranked items; existing vanilla equipment on a spawner/egg/trial-spawner mob could retain its own drop chance, and common/hardened mobs returned before any drop chance was changed. The equipment pass now zeros all six equipment-slot drop chances for excluded spawn origins before checking whether a ranked loadout exists. Natural/chunk-generated equipment retains its existing vanilla drop chance. Added pure-rule regression tests for both behaviours. Source-only; Paper runtime validation remains pending.


> **PX-05 combat mastery transfer and mob-scaling eligibility (2026-11-17):** A deeper anti-farm audit found that combat mastery claims were stored as player-plus-item pairs. Passing the same physical item to another player therefore allowed it to claim mastery XP again from a mob it had already hit. Claims now follow the item's persistent UUID alone, so ownership transfers do not reset the one-item/one-target reward. Existing stored player:item claims are migrated when read, preserving prior claims without wiping entity metadata. UUID matching is canonicalised case-insensitively. Also excluded dead, spectator and creative players from nearby-player mob difficulty selection; only living survival/adventure players can influence progression and party scaling. Added regression coverage for transfer claims, legacy metadata migration, UUID case handling and eligible player modes. Source-only; Gradle tests/build and Paper runtime verification remain pending.


> **PX-05 equipment progression reward timing and mob scaling isolation (2026-11-17):** Equipment mastery for resource blocks is now awarded at MONITOR only after the block break remains successful, instead of at HIGHEST where a later handler could cancel the break after mastery XP had already been granted. The mining XP bonus remains at HIGHEST because it modifies the break event's XP drop. A shared pure eligibility rule and tests cover disabled mastery, creative/spectator modes and non-natural resources. Also separated player-progression and party-size mob scaling fallbacks: a missing profile/skill service no longer disables an otherwise available party-size adjustment, and a party-service failure no longer discards valid player progression scaling. Source-only; Gradle and Paper runtime verification remain pending.


> **PX-05 mastery completion hardening (2026-11-17):** Moved block-break mastery XP awards to MONITOR so a later cancellation at HIGHEST cannot grant progress for a block that never successfully broke. Kept the mining XP-drop adjustment at HIGHEST, where event mutation belongs. Added a shared block-reward eligibility rule with tests for disabled mastery, creative/spectator modes and non-natural resources. Isolated player-progression and party-size scaling fallbacks so one unavailable supporting service does not neutralise the other valid modifier. Finally bounded the public equipment mastery XP threshold helpers themselves (base, increment and maximum level), not only their config callers, with regression tests for negative and extreme inputs. Source-only; Gradle tests/build and Paper runtime verification remain pending.
