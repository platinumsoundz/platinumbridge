# PlatinumBridge — Phase 2: Character Progression and RPG

**Date:** 2026-11-12  
**Owner-facing roadmap phase:** Phase 2 — Character Progression and RPG  
**Technical V2 cross-reference:** V2-08 (Character progression and attributes) and related parts of V2-09/V2-10  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Source checkpoint:** `1ae354c1f663f7886d7faa30f34dea84bca9ab44`  
**Audit type:** read-only source inspection and design planning  
**Verification boundary:** no source code changed; no Gradle build, JUnit test, Paper runtime, Bedrock runtime, deployment or MineKeep operation was performed.

## 1. Purpose and scope

Phase 2 is the owner-facing roadmap's character progression and RPG phase. This document starts the phase by identifying what already exists, what is only a foundation, what is missing, and what must be designed before implementation.

The aim is to extend the existing PlatinumBridge systems rather than replace them. The 5 Sleeves prototype remains on hold and is excluded from universal requirements.

This is a source audit, not a feature-completion or release certification. Test files are evidence that tests were authored; they were not executed.

## 2. Executive result

PlatinumBridge already has meaningful native progression foundations:

- Overall cumulative Platinum XP and levels.
- Independent skill XP and levels.
- A six-node character build tree.
- Three specialisations: Vanguard, Scout and Artisan.
- Derived attribute calculations.
- Respec and a limited prestige milestone.
- Level-based ability unlocks.
- Event-driven XP awards for several player actions.
- Profession progression and active-job bonuses.
- A player-facing menu, command routes and live-session leaderboards.
- Profile persistence for exact integer counters, including legacy skill-counter migration.

However, the current system is not yet a complete configurable RPG character platform. The major missing or incomplete areas are a broad attribute allocation system, configurable/authored trees, classes and subclasses, repeatable prestige design, complete progression-source ownership, balanced anti-farming, and proof that derived attributes are applied consistently across gameplay systems.

**Source assessment:** substantial foundations exist; the full Phase 2 player journey remains partial and unverified.

## 3. Existing source inventory

| Area | Source evidence | Current source assessment |
|---|---|---|
| Overall XP and levels | `core/profile/ProgressionService.java` | Implemented (unverified): cumulative XP, configurable curve, level cap and progress snapshot |
| Independent skills | `core/profile/SkillProgressionService.java`, `SkillProgressionModule.java` | Implemented (unverified) as an independent progression engine |
| Character builds | `core/profile/CharacterBuildService.java`, `CharacterBuildModule.java` | Partial: six fixed nodes, three fixed specialisations, build points and respec |
| Gameplay XP awards | `core/profile/ProgressionGameplayModule.java` | Partial: event-driven award hooks and some anti-farm controls |
| Ability unlocks | `core/profile/ProgressionUnlockService.java` | Implemented (unverified) for configured level-gated ability IDs |
| Profile persistence | `core/profile/PlayerProfile.java`, `PlayerProfileStore.java`, `PlayerProfileService.java`, `PlayerProfileModule.java` | Strong persistence foundation; synchronous file operations and runtime durability remain unverified |
| Leaderboards | `core/profile/LeaderboardService.java` | Partial: four metrics, loaded-player-only ranking and privacy opt-out |
| Profession progression | `core/profession/ProfessionProgressionService.java`, `ProfessionModule.java` | Partial: 12 fixed professions, active job and action-based XP |
| Player UI | `com/platinum/menu/PlatinumMenu.java` | Source routes exist for progression, skills, character build, professions and leaderboards |
| Player/admin commands | `com/platinum/command/PlatinumCommand.java` | Source routes exist for progress, skills, staff XP adjustments and staff level adjustments |

### 3.1 Overall Platinum XP

- `ProgressionService` uses cumulative XP.
- The configured curve defaults to 100 XP for the first level and an additional 50 XP per completed level.
- The configured maximum level is 1,000,000.
- The service calculates levels from cumulative XP and provides current-level progress snapshots.
- Negative XP and invalid level values are rejected.
- The menu and `/platinum progress` command display the player's current progress.
- Staff-only `/platinum xp` and `/platinum level` routes adjust online player profiles and attempt to save and audit the change.

### 3.2 Independent skills

The default catalogue contains 11 skills:

- Archery
- Fighting
- Defense
- Farming
- Foraging
- Mining
- Fishing
- Excavation
- Agility
- Alchemy
- Enchanting

Each skill has its own cumulative XP and level curve. Current defaults are 50 base XP, 25 additional XP per level and a maximum level of 10,000.

The service uses exact long-integer counters in player profiles. The skill menu lists the configured catalogue and individual skill progress.

### 3.3 Character build and attributes

The current character-build service contains six fixed nodes:

- Endurance
- Fortitude
- Precision
- Efficient Miner
- Resourcefulness
- Trailblazer

Build points are earned from overall level milestones, currently one point per five levels by default. Nodes can have prerequisites and contribute fixed derived-stat bonuses.

The three fixed specialisations are:

- **Vanguard:** health and defence bonuses.
- **Scout:** stamina and damage bonuses.
- **Artisan:** gathering yield and mining speed bonuses.

The service also provides:
- Available and spent point calculations.
- Node unlock validation.
- One-time specialisation selection until a confirmed respec.
- A build snapshot and restoration method for failed saves.
- A confirmed respec that clears only build-owned choices.
- A prestige counter and a maximum-level prestige award method.

The current tree and specialisation catalogue are hard-coded in Java. They are not yet a configurable content catalogue.

### 3.4 Prestige limitation

The existing prestige method awards a milestone once the configured maximum level is reached. It records the maximum level at which prestige was last awarded, but it does not reset or otherwise advance the player's level. With a fixed maximum-level setting, the current method therefore does not establish a repeatable prestige cycle.

The character-build menu displays the prestige count, but no player-facing prestige claim action was identified in the inspected menu route. Treat prestige as a narrow service foundation, not a completed prestige system.

### 3.5 Progression unlocks

`ProgressionUnlockService` reads configured level gates and reconciles eligible ability unlocks. Current defaults include movement abilities at levels 5, 10 and 20. Existing manual unlocks and explicit locks are preserved.

The broader RPG unlock system still needs a unified model for classes, skills, build nodes, abilities, items, titles, professions and content progression.

### 3.6 Gameplay award sources

The inspected progression gameplay module awards overall XP for:
- Hostile mob kills, excluding mobs marked as spawner-created.
- Grounded movement milestones, using the legacy step-counter's recorded movement distance.

It awards skill XP for:
- Mining, farming, foraging and excavation block breaks.
- Fishing catches.
- Archery hits.
- Defending against damage, with a cooldown.
- Brewing potions.
- Enchanting items.
- Agility movement milestones.
- Fighting through hostile mob kills.

Some awards use the loaded profile and rely on profile autosave/session-save rather than synchronously writing a profile for every ordinary action. Hostile-mob and movement rewards use the reward transaction ledger and profile saves.

### 3.7 Professions

The profession service currently has 12 default professions and supports:
- Independent profession XP and levels.
- One active job selection.
- A 25% active-job XP bonus.
- Action cooldowns and profile-backed last-award timestamps.
- Event-driven awards for gathering, fishing, mob kills, crafting, refining, enchanting, potion use and exploration.

Professions are adjacent to the character progression phase because they contribute to player identity and progression, but their full gameplay loops remain a separate expansion area.

### 3.8 Menus, commands and leaderboards

The Nether Star menu has source routes for:
- Overall Platinum progression.
- Skills and individual skill detail.
- Character build, node unlocks, specialisations and confirmed respec.
- Professions and active-job selection.
- Leaderboards and player leaderboard visibility.

The command tree includes:
- `/platinum progress [online-player]`
- `/platinum skills [online-player]`
- `/platinum skills give <online-player> <skill> <xp>`
- Staff-only `/platinum xp` and `/platinum level` adjustment routes.

The inspected leaderboard ranks only currently loaded profiles. It supports overall XP, achievement points, combined skill levels and combined profession levels, with a player visibility opt-out.

### 3.9 Profile storage

- Overall XP and level are stored in the player profile.
- Exact long counters are persisted under the profile's counter section.
- Skill XP/level counters are loaded and saved as exact integer values.
- Legacy skill counters stored as doubles are migrated only when they are safely representable as whole numbers.
- The profile module autosaves loaded profiles at a configurable interval (300 seconds by default), saves on unload/quit and saves during module shutdown.
- The profile store documents synchronous main-thread file operations and has bounded YAML, backup and safe-path protections.

This is meaningful source protection, but it does not replace later restart, disk-failure, performance and player-acceptance testing.

## 4. Important findings and risks

### P0 — Skill XP may be awarded through overlapping event paths

Both `ProgressionGameplayModule` and `ProfessionModule` listen to overlapping gameplay actions and can award the same skill:

- Mining and ore breaking.
- Farming harvests.
- Foraging.
- Fishing.
- Fighting/mob kills.
- Enchanting.

The two modules have separate reward configuration values. This may be intentional stacking, but the effective player reward is not obvious and may be higher than either configuration suggests. Create one documented reward-source policy and ensure every action has one authoritative skill-XP award path, unless explicit stacking is deliberately designed.

### P0 — Configurable skill catalogue and hard-coded award hooks can disagree

The skills module accepts a configurable catalogue, while gameplay award handlers call fixed skill IDs. If an administrator removes a built-in skill from the catalogue but leaves the relevant gameplay award enabled, the award call can fail and log an error repeatedly.

Acceptance requirement: validate reward hooks against the active catalogue, disable or clearly diagnose unavailable hooks, and never generate repeated error logs during normal play.

### P0 — Progression gameplay relies on a global reward manager without a declared module dependency

Bootstrap can continue when reward-ledger construction fails and leaves the reward manager unavailable. The progression gameplay module declares profile and skill dependencies, but its movement and hostile-mob reward paths directly use the global reward manager.

Acceptance requirement: expose reward-ledger readiness as an explicit dependency/service, or disable only the affected reward paths safely with a clear diagnostic. A missing reward service must never cause an event-handler failure.

### P1 — Character build is fixed and narrow

The current six-node tree and three specialisations are hard-coded. There is no established content-authoring route for server owners to create, reorder, balance or version trees without a code change.

### P1 — Attribute allocation and RPG stat catalogue are incomplete

The derived-stat calculation currently covers health, stamina, mining speed, gathering yield, damage and defence. The wider planned attribute catalogue (for example strength, dexterity, intelligence, vitality, luck, wisdom, charisma and endurance) is not established as a complete player allocation system.

### P1 — Derived-stat consumers need tracing

The build service calculates derived values and the menu displays them. The complete list of gameplay services that consume those values has not yet been established. Before adding more attributes, map each value to the combat, survival, movement, crafting and profession systems that should use it.

### P1 — Prestige is not a repeatable player journey

The current prestige method does not define a repeatable cycle, player claim action, prestige rewards, reset policy, prestige caps or interaction with saved builds and skill levels.

### P1 — XP and skill caps need an explicit overflow policy

At maximum level, the progression snapshots show the cap as reached, but the underlying cumulative XP counters can still increase. Decide whether excess XP is discarded, banked, converted, or retained for a future prestige system. Apply the same policy consistently to overall XP and independent skills.

### P1 — Skill anti-farming is uneven

The current source has spawner-kill exclusion, a hostile-mob cooldown, a defence cooldown and a temporary in-memory non-natural-block tracker. It does not yet establish one consistent, durable anti-farming policy across every skill award source. Some ordinary skill awards have no dedicated cooldown in the progression gameplay module.

### P1 — Leaderboards are session-limited and use fixed metric catalogues

Only loaded profiles are ranked. Skill and profession totals use fixed ID lists rather than deriving from the active configured catalogues. Decide whether leaderboards should include offline players and derive their totals from the same catalogue used by the progression services.

### P1 — Main-thread persistence and reward handling need performance review

Profile storage is synchronous and main-thread-only. Some reward paths save profiles and write reward-ledger records during gameplay events. Keep the current safe persistence contract for now, but measure event cost and define batching/queueing only through a separately designed storage contract.

### P2 — Broader RPG identity features are not established

The inspected progression systems do not establish a complete class/subclass/multiclass framework, saved build presets, full branching skill trees, progression biographies, progression history, rested/catch-up XP, seasonal progression or a complete public character profile journey.

These remain roadmap requirements, not implemented features.

## 5. Phase 2 work packages

| Work package | Objective | Priority |
|---|---|---|
| P2-01 — Reward-source ownership | Map every XP/skill/profession award, remove accidental duplication, define stacking and anti-farm policy | Critical |
| P2-02 — Attributes and derived stats | Define the attribute catalogue, point earning/spending, caps, formulas and gameplay consumers | Critical |
| P2-03 — Character builds and skill trees | Make trees, nodes, prerequisites, unlocks and saved builds configurable and versioned | High |
| P2-04 — Classes and specialisations | Design classes, subclasses, role identity, class changes and optional multiclass rules | High |
| P2-05 — Prestige, ranks and reputation | Define repeatable prestige, ranks, fame/reputation and reward policies | High |
| P2-06 — Player progression journey | Complete profile UI, skill details, progression history, privacy, leaderboard policy and feedback | High |
| P2-07 — Persistence and acceptance design | Define save/restart/migration/failure tests and manual Paper acceptance scenarios | Critical |

No package in this list authorises a build, test, runtime action or live-server change. Those remain separately gated.

## 6. Required acceptance criteria

- XP curves are deterministic, bounded, configurable and consistent at exact level boundaries.
- Maximum-level and overflow behaviour is explicit for overall XP and every skill.
- Every reward source is mapped to one authoritative service, with documented stacking where intentional.
- Duplicate event delivery cannot award XP twice.
- Spawner, placed-block, repeated-action, alt-account and other relevant farming paths have documented controls.
- Configured skill IDs and reward hooks cannot silently diverge.
- Attribute points cannot be overspent; caps and formulas are validated; respec requires confirmation and only resets owned fields.
- Classes, subclasses and specialisations have explicit prerequisites, switching rules and persistence.
- Saved builds survive restart and content-definition updates without silently changing player choices.
- Prestige is repeatable only if deliberately designed; each award/reset/reward is idempotent and recoverable.
- Derived stats have named gameplay consumers and consistent formulas; UI values match actual gameplay effects.
- Leaderboard privacy is respected and the online/offline ranking policy is clear.
- Player-facing menus, commands and any future NPC/sign access use the same service rules.
- Profile save failure restores the prior progression state or leaves a recoverable transaction.
- Disabled modules and features cannot award progression through alternate event paths.
- Java and Bedrock clients receive understandable equivalent progression feedback.
- Automated tests are authored and later executed; Paper player journeys are separately accepted.

## 7. Decisions intentionally left open

No assumptions are being silently locked in for:
- The final attribute list and whether players spend points manually or use hybrid automatic growth.
- The class/subclass catalogue and whether multiclassing is allowed.
- Whether skill trees are shared, class-specific, profession-specific or a combination.
- How often players may respec and whether it costs currency/items or has a cooldown.
- Whether prestige resets level, preserves level, or uses a separate prestige level.
- What happens to XP after reaching the maximum level.
- Whether offline players appear on leaderboards.
- Whether reward sources intentionally stack between skills and professions.
- Which content definitions are built in versus server-authored content packs.

## 8. Next source/design sequence

1. Complete a single reward-source matrix across progression gameplay, professions, quests, challenges, events, combat and staff grants.
2. Trace every derived attribute consumer before expanding formulas.
3. Produce the complete player attribute/build/class design, with no code changes.
4. Define prestige and maximum-level policies.
5. Finalise player-facing progression flows and permission boundaries.
6. Add exact acceptance cases to the feature register before implementation is proposed.

## 9. Current status

- Phase 2 has started.
- Initial source inspection is complete for the core XP engine, skill engine, character-build service, progression gameplay award module, ability unlock service, profile persistence, menus/commands, leaderboards and adjacent profession progression.
- This is a first source pass, not a complete catalogue reconciliation.
- **Phase 2 progress estimate: 15%** (initial source inventory and gap identification; detailed design, full reward-source trace and acceptance mapping remain).
- No source code changed.
- No build, test, Paper/Bedrock runtime, deployment, merge, MineKeep change or live data operation was performed.


## 10. Follow-up source pass — quests, challenges and event rewards

The first pass was extended to trace additional overall-XP sources and the transaction paths used to grant them.

### Quest and challenge rewards

Source: `src/main/java/com/platinum/core/quest/QuestService.java`

- The starter quest catalogue defines fixed XP rewards in source.
- Daily/weekly/monthly challenge definitions also carry fixed reward-XP values.
- Completing quests and challenges grants overall Platinum XP.
- Achievement grants can add achievement points and cosmetic collection ownership.
- Quest and challenge completion can also award separate guild XP; guild XP is not player Platinum XP.
- Quest/challenge XP uses `ProfileRewardTransaction`, which writes a per-profile claim marker, updates XP/level, stages the related achievement, saves the profile and restores the in-memory profile state if the save fails.

Source: `src/main/java/com/platinum/core/quest/ProfileRewardTransaction.java`

### Event rewards

Source: `src/main/java/com/platinum/core/survival/SurvivalModule.java`

- Eligible Event Director participants can claim overall Platinum XP.
- Default event reward is 50 XP, with a configurable minimum contribution threshold (default 10).
- Event rewards use the same profile-level claim transaction helper as quests/challenges, then record the event reward claim in the event director.
- Event Director domain declarations alone do not award XP; the SurvivalModule runtime adapter owns the player-facing claim flow.

### Boss/encounter contribution

Source: `src/main/java/com/platinum/core/combat/BossPhaseRules.java` and `src/main/java/com/platinum/core/encounter/EncounterDirector.java`

- Pure boss contribution rules calculate proportional contribution XP capped at 50 total XP.
- This source evidence does not by itself establish that the calculated contribution is wired to a complete player reward transaction for every boss/encounter type.
- Keep runtime reward ownership and encounter restart/cancellation policy in the acceptance matrix.

### Expanded reward-source picture

| Source | Reward type | Transaction/persistence path | Current finding |
|---|---|---|---|
| Hostile mob kills | Overall XP + Fighting skill XP + kill statistic | RewardTransactionLedger plus profile save | Implemented in source; reward manager readiness and duplicate skill path need resolution |
| Grounded movement milestones | Overall XP + Agility skill XP | RewardTransactionLedger plus profile save | Implemented in source; depends on legacy step counter |
| Block breaks, fishing, archery, defence, brewing, enchanting | Skill XP | Loaded profile; autosave/session-save | Implemented in source; anti-farm and duplicate paths need review |
| Profession actions | Profession XP + sometimes linked skill XP | Profile-backed counters and action cooldown | Partial; linked skill rewards overlap other event listeners |
| Quests | Overall XP + achievement/cosmetic grant | ProfileRewardTransaction | Implemented for fixed starter catalogue; authoring breadth is partial |
| Daily/weekly/monthly challenges | Overall XP + achievement/cosmetic grant | ProfileRewardTransaction | Implemented for fixed challenge catalogue; repeat/reset and reward balance need full audit |
| Event participation | Overall XP | ProfileRewardTransaction plus Event Director claim | Implemented in source for the inspected event claim path; runtime recovery unverified |
| Boss contribution | Calculated contribution XP | Pure calculation evidence only in this pass | Runtime reward wiring not established |
| Staff XP/level adjustments | Overall XP/level | Direct profile save plus audit record | Admin route exists; failure/rollback path present |
| Ability unlocks | Ability entitlement, not XP | Profile reconciliation/save | Implemented in source for configured level gates |

### Additional risk — multiple reward transaction owners

Overall XP is granted through more than one transaction mechanism:
- `RewardTransactionLedger` is used by progression gameplay movement and hostile-mob rewards.
- `ProfileRewardTransaction` is used by quest, challenge and Event Director rewards.
- Staff adjustments use direct save-and-rollback logic.

Each has a distinct purpose, but Phase 2 must define one shared reward contract or explicitly document why each transaction path remains separate. Acceptance must cover duplicate delivery, save failure, retry, restart and rollback across all sources.

### Updated Phase 2 estimate

**Phase 2 progress estimate: 20%.** The source inventory now includes the main overall-XP award families and their distinct transaction paths. Full source reconciliation, derived-stat consumer tracing, attribute/class/build design and complete acceptance mapping remain open.


## 11. Follow-up source pass — derived attributes, UI, tests and catalogue consistency

### Derived attribute values and actual gameplay consumers

Source: `core/profile/CharacterBuildService.java`

The current derived-stat calculation starts from:
- Health: 20
- Stamina: 100
- Mining speed: 1.0
- Gathering yield: 1.0
- Damage: 1.0
- Defence: 0.0

It adds skill-level contributions:
- Defense skill -> defence.
- Agility skill -> stamina.
- Mining skill -> mining speed.
- Farming and Foraging skills -> gathering yield.

It adds build-node and specialisation bonuses. These are calculations over the profile and are returned as a `DerivedAttributes` snapshot.

The character-build menu displays these six values. The menu is therefore a confirmed presentation consumer.

### Gameplay consumer trace performed

The following sources were inspected for calls to the character-build service or consumption of its derived attributes:
- `core/combat/CombatService.java`
- `core/combat/CombatModule.java`
- `core/combat/PlatinumSwordDamageModifier.java`
- `core/combat/ArmorSetDamageModifier.java`
- `core/combat/ElementalDamageModifier.java`
- `core/profession/ProfessionModule.java`
- `core/profession/GatheringChainService.java`
- `core/survival/SurvivalModule.java`
- `core/ability/AbilityService.java` and `AbilityModule.java`
- `core/forge/ForgeTransactionService.java` and `ForgeModule.java`
- `core/ui/HudModule.java`

**Finding:** no runtime gameplay consumption of the six CharacterBuildService-derived values was found in these inspected paths. The combat pipeline currently applies its registered sword, armour-set and elemental modifiers; profession gathering and rewards use their own configuration and cooldown rules; survival stamina and health systems use their own profile/configuration values. The HUD displays level, XP, agility skill level and survival resources, but not the derived character-build values.

This is a bounded source inspection, not proof that no consumer exists anywhere in the repository. The next pass must search every remaining gameplay and legacy mechanic source before finalising the consumer matrix.

### Required attribute integration contract

Do not directly change Bukkit attributes from the menu or duplicate formulas in individual modules. Phase 2 should define a shared, read-only character-stat provider that:
- Resolves the current profile and active build consistently.
- Exposes named base, additive and multiplicative values with clear units.
- Defines whether each stat is a flat amount, percentage, multiplier, cap or rating.
- Has one authoritative formula and explicit bounds.
- Is consumed by combat, survival, gathering, crafting and movement through small optional adapters.
- Has no effect when Character Builds or the relevant feature is disabled.
- Does not silently overwrite vanilla attributes or third-party modifiers.
- Is refreshed safely after level-up, skill-up, build unlock, specialisation change, respec, profile load and relevant equipment change.
- Has a clear policy for temporary buffs/debuffs stacking with permanent build stats.

Initial intended mapping (design proposal only):
| Derived stat | Intended gameplay owner | Intended effect to define |
|---|---|---|
| Health | Survival/character vitals | Maximum health and/or survivability; avoid changing current health unexpectedly |
| Stamina | Survival/abilities | Maximum stamina and/or action-cost efficiency |
| Mining speed | Gathering | Break-time modifier with tool, block and world restrictions |
| Gathering yield | Gathering/professions | Additional yield chance or amount, with anti-farm and drop-safety rules |
| Damage | Combat | Outgoing damage modifier, with PvP/boss/weapon caps |
| Defence | Combat/survival | Incoming damage reduction or defence rating, with strict caps |

These are not approved balance values; they are the consumers that need to be designed and connected.

### Test-source coverage review

Test files are present for:
- Overall XP curves, exact level boundaries, setting level, invalid XP/levels and maximum-level snapshots.
- Independent skill curves, exact long counters, invalid skills/XP and maximum-level snapshots.
- Character build point milestones, prerequisites, one-time specialisation, confirmed respec, derived-stat arithmetic, prestige milestone and build snapshot restoration.
- Profession catalogue, XP/level changes, active-job bonus and invalid awards.
- Leaderboard ranking, privacy opt-out and combined skill/profession totals.
- Profile-level quest/challenge reward transaction duplicate claims and save-failure rollback.
- Reward transaction ledger recovery, duplicate prevention, malformed data and manual reconciliation.

These test sources provide useful unit-level acceptance foundations. They do **not** prove tests have passed, because no tests were run. The inspected suite also does not establish complete integration coverage for:
- Duplicate XP from overlapping Bukkit event listeners.
- Skill catalogue/configuration mismatch.
- Missing reward-ledger service at runtime.
- Derived attributes affecting actual combat/survival/gathering behaviour.
- Prestige repeat cycles.
- Offline leaderboard loading and privacy.
- Full profile restart and Java/Bedrock player journeys.

### Skill and profession catalogue reconciliation

The default skill catalogue has 11 IDs. The leaderboard's fixed skill list also has 11 IDs, but it is maintained separately from the configured skill catalogue.

The profession progression service has a default catalogue of 12 IDs, while the leaderboard's fixed profession list contains 11 IDs. This means at least one default profession is omitted from the combined-profession leaderboard. Both metric lists should be derived from the authoritative active catalogue, rather than maintained as independent hard-coded lists.

The same principle should apply to future class, subclass, attribute, ability and build content: one validated definition source, consumed by gameplay, UI, persistence migration and leaderboards.

### Updated Phase 2 status

**Phase 2 progress estimate: 25%.** The source audit now covers the main progression reward families, their transaction paths, derived-stat calculations, selected gameplay consumers, menu/HUD presentation, catalogue discrepancies and the existing unit-test source coverage.

Still open: repository-wide consumer search, complete reward ownership and anti-farm matrix, final attribute model, configurable skill/build definitions, classes/subclasses, prestige/overflow policy, offline leaderboard policy, complete player journey and acceptance mapping. No builds or tests were executed.


## 12. Follow-up source pass — classes, content definitions and progression caps

### Classes and subclasses

The inspected source inventory contains no dedicated class/subclass/multiclass service or class definition catalogue. The current player progression model is built from:
- Overall Platinum level.
- Independent configured skills.
- A fixed character build tree.
- One fixed specialisation choice (Vanguard, Scout or Artisan).
- Independent professions.
- Configured level-gated abilities.

The generic content registry currently defines content kinds ITEM, BLOCK, ENTITY, VEHICLE, EFFECT, SLEEVE and OTHER. It supports numeric attributes, tags and namespaced extension references, but this does not constitute a class, subclass or skill-tree authoring system.

**Design requirement:** classes should be an optional layer above the shared character profile, skill, build and ability foundations. A class definition should declare role, starting identity, allowed/bonus skills, class tree, unlocks, ability loadout, equipment restrictions (if any), progression curve, respec/change rules and versioned migration. A class should not duplicate the player's overall XP or replace the shared profile. Multiclassing remains an explicit undecided option, not an assumed feature.

### Configurable skill definitions

The active skill module currently loads a list of skill IDs from `core.skills.catalogue`, plus one shared XP curve. The service stores independent XP and levels by skill ID. It does not load per-skill display metadata, descriptions, icons, reward-source definitions, caps, specialisations or skill-tree branches from content definitions.

**Design requirement:** evolve the simple ID list into a validated skill definition catalogue, while preserving existing IDs and profile counters. Definitions should include display metadata, category, XP curve override (optional), reward sources, progression cap, attribute links and optional unlock/tree references. The catalogue must validate all award hooks at startup and explain disabled or unknown hooks without repeated runtime errors.

### Maximum-level and XP overflow policy

Overall progression and skill progression cap the displayed level, but cumulative XP can continue increasing after the configured maximum level is reached. Existing tests cover the maximum-level snapshot, not the final policy for excess XP.

Prestige currently awards one milestone at the configured maximum level without resetting level or XP. Because it records the maximum level as the last awarded level, the current fixed-cap method does not provide a repeatable prestige loop.

**Decision required before implementation:**
- Overall XP after cap: discard, bank separately, retain as lifetime XP, or convert to prestige progress.
- Skill XP after cap: discard, retain as lifetime skill XP, or use a separate mastery tier.
- Prestige: no reset, full/partial reset, or separate prestige progression; define exactly which profile fields and build choices persist.
- Prestige rewards: cosmetic, titles, permanent small bonuses, access unlocks or other rewards; avoid uncapped power creep.
- Level and skill caps: server-wide defaults with optional per-world/profile overrides, or fixed global caps.

### Updated Phase 2 status

**Phase 2 progress estimate remains 25%.** This pass adds the class/content-definition and maximum-level policy gaps to the blueprint. No implementation or verification work was performed.


## 13. Follow-up source pass — reward ownership, duplicate awards and anti-farming

This pass traced the event handlers and reward writes in `ProgressionGameplayModule`, `ProfessionModule`, `QuestService`, `SurvivalModule`, `BossPhaseListener`, `BossPhaseRules` and `ProfileRewardTransaction`. It also checked the marketplace, shop and trade module entry points for the profession commerce callback. This remains a bounded source audit, not runtime proof.

### Confirmed same-action skill XP overlaps

| Player action | Native progression award | Profession award | Finding |
|---|---|---|---|
| Break ore | Mining skill XP | Miner profession XP and linked Mining skill XP | Confirmed duplicate Mining skill route |
| Harvest mature crop | Farming skill XP | Farmer profession XP and linked Farming skill XP | Confirmed duplicate Farming skill route |
| Break logs/leaves | Foraging skill XP | Forager profession XP and linked Foraging skill XP | Confirmed duplicate Foraging skill route |
| Catch fish | Fishing skill XP | Fisher profession XP and linked Fishing skill XP | Confirmed duplicate Fishing skill route |
| Kill a hostile `Monster` | Fighting skill XP (when the overall mob-kill reward passes its gate) | Hunter profession XP and linked Fighting skill XP | Confirmed overlapping Fighting skill route; the two paths use different cooldowns |
| Enchant an item | Enchanting skill XP | Enchanting profession XP and linked Enchanting skill XP | Confirmed duplicate Enchanting skill route |

The profession `award` helper deliberately adds the profession reward amount to its linked skill when that skill exists. The progression gameplay module separately listens to several of the same Bukkit events and awards that skill again. These are independent writes, not one shared reward transaction. The effective skill gain can therefore be the sum of both configured amounts.

### Related rewards that are distinct rather than exact duplicates

- Brewing: Native Alchemy XP is awarded when a brewing stand completes a brew and credits the remembered stand user. The Alchemist profession adds linked Alchemy XP when a player consumes or throws a potion. These are different actions, so they are not proven duplicate handling of one event; they should be listed as separate authored Alchemy sources.
- Archery and Defense currently have their own Native Skills award paths. No corresponding profession-linked skill route was found in the inspected ProfessionModule.
- Excavation has a Native Skills block-break path but no corresponding profession-linked skill award in the inspected profession event handlers.
- Explorer, Blacksmith, Engineer, Chef and Merchant profession XP are separate profession progression, not linked skill XP in the current helper calls.
- Merchant has a public `recordCommerce` callback, but no call was found in the inspected MarketplaceModule, MarketplaceService, ShopModule or TradeModule. Its live wiring is therefore unconfirmed, not declared absent repository-wide.

### Boss and hostile-mob stacking

The general hostile-mob handler awards overall Platinum XP and Fighting skill XP only for eligible `Monster` kills. The ProfessionModule separately awards Hunter profession XP and linked Fighting XP for a killed `Monster`, without checking the progression module's spawner marker or its overall kill cooldown.

The boss listener independently awards Fighting XP to contributors using a unique boss/player transaction ID. The calculation allocates at most 50 total Fighting XP across contributors, rounding each share down.

Consequences:
- A custom boss that is also a Bukkit `Monster` can receive the ordinary hostile-mob award, the Hunter-linked Fighting award and the separate boss-contribution Fighting award. This is a confirmed multi-route stack for that entity shape.
- Vanilla Ender Dragon, Wither, Warden and Elder Guardian are recognised by the boss listener, but are not Bukkit `Monster` instances in the inspected general-mob/profession checks; they receive boss-contribution Fighting XP rather than those Monster-only rewards.
- Boss contribution rewards are based on recorded damage contribution and have a per-encounter/per-player ledger key. The cap is per shared encounter pool, not 50 XP per player.

### Quest, challenge, achievement, guild and event rewards

Quest and challenge completion are intentional bonus reward layers on top of the activity that advances them:
- One-time quest rewards grant overall Platinum XP through `ProfileRewardTransaction`; accepted quests progress from mapped activities such as logs, hostile kills, fishing, ore, crafting, biome discovery, dungeon completion, world-event participation, NPC interaction, sleeping through a night, archaeology and treasure discovery.
- Daily, weekly and monthly challenges grant their own overall Platinum XP when their period-specific target is reached. Several objectives (hostile kills, fish, ore, crafting, biome discovery and event participation) can progress a quest and a challenge from the same action. These are distinct claim keys and appear designed as separate reward layers, not duplicate delivery of one claim.
- Quest completion also attempts a separate 10 Guild XP award; challenge completion attempts 5 Guild XP and advances the guild challenge. Guild XP is not player Platinum XP.
- First-quest and first-challenge achievement grants add achievement points/cosmetic ownership, not another Platinum XP amount.
- Event participation is recorded once per player per unique event for the quest objective. An eligible player separately claims the configurable Event Director reward (default 50 Platinum XP) after meeting the configured contribution threshold (default 10). The profile claim marker is authoritative and the event claim is persisted after the profile transaction. This is a distinct event reward, not the same as quest/challenge XP.

### Anti-farming and award-quality gaps

| Source | Current protection observed | Remaining weakness / design gap |
|---|---|---|
| Hostile mob overall XP | Spawner-created mobs are tagged; default per-player kill cooldown is 3 seconds; unique mob/player transaction ID; profile save and reward ledger | Profession Hunter ignores the spawner marker and uses its own 2-second profession cooldown, so spawner kills can still award Hunter and linked Fighting XP |
| Native block skill XP | Player-placed eligible blocks are tracked in an in-memory set and skipped by the Native Skills block-break handler | Profession block-break handler does not consult that set; placed logs/leaves can still award Forager profession and linked Foraging XP. The set is not durable and is bounded/evicted |
| Profession actions | Default 2-second per-player/per-profession cooldown; last-award timestamp stored in profile | Cooldown is broad per profession rather than per event/action identity; different event listeners can still produce intended or unintended stacking |
| Movement XP | Grounded same-world movement milestones, distance threshold, teleport exclusion, persisted claimed milestone and ledger transaction | Depends on the mechanics step-counter/profile statistic path; audit still needs to establish all ways that distance can be added or manipulated |
| Defense skill XP | Positive final damage and default 5-second in-memory per-player cooldown | Any qualifying damage source appears eligible; no explicit source allowlist or durable cooldown was established |
| Archery skill XP | Requires an Arrow shot by a player and positive final damage | No per-target, per-action or time cooldown was found in this handler |
| Alchemy brewing | Credits the player last recorded interacting with the brewing stand | Ownership is held in memory; no durable brew-job identity or completion de-duplication was found in this handler |
| Boss contribution | Damage contribution tracking, proportional shared 50-XP cap, unique transaction per boss/player | Must define whether the separate boss Fighting award intentionally stacks with Monster kill/profession rewards for custom Monster bosses |

The Native Skills award hooks use fixed skill IDs even though the skill catalogue is configurable. The profession helper only applies linked skill XP if the linked skill is present. Startup validation should report disabled/missing award destinations and avoid repeated runtime failures.

### Reward transaction ownership matrix

| Reward path | Current owner | Persistence / idempotency observed |
|---|---|---|
| Movement milestone and eligible hostile-mob progression | `RewardTransactionLedger` | Stable transaction ID; profile save; rollback on failure |
| Ordinary Native Skills actions | Loaded player profile / profile autosave or session save | No per-action durable transaction ID in the inspected helper |
| Profession and linked-skill actions | Loaded player profile / profile autosave or session save | Per-profession cooldown timestamp; no shared event transaction ID |
| Quest and challenge completion | `ProfileRewardTransaction` | Claim marker, XP and staged achievement committed in one profile save; in-memory rollback on failure |
| Event Director claim | `ProfileRewardTransaction` plus Event Director claim store | Profile claim marker is authoritative if event-ledger persistence follows a crash |
| Boss contribution | `RewardTransactionLedger` | Boss/player transaction ID; profile save and rollback |
| Staff XP/level adjustments | Staff command's direct save/rollback route | Audit record and profile save; not the same transaction owner as gameplay rewards |
| Achievement-only grants | QuestService profile save/rollback | Achievement flags, points and cosmetic ownership; no Platinum XP by themselves |
| Guild XP/challenge progress | Community/Guild progression service | Separate guild progression store/path; not player Platinum XP |

### Required design correction

Before implementation, define one reward-source registry with explicit destination and stacking policy for every activity. Each source should identify:
- Trigger/action identity and eligibility conditions.
- Which destinations it can award: overall Platinum XP, one or more skills, profession XP, Guild XP, achievement points, items or event contribution.
- Whether destinations intentionally stack with other sources.
- Cooldown, repeatability, daily/weekly limits and anti-farm classification.
- Transaction identity, persistence owner, retry/rollback behaviour and audit reason.
- Module dependency and behaviour when the destination module is disabled.

The default policy should be one authoritative skill-XP award per action/skill unless a definition explicitly opts into a second named reward source. Quest/challenge/event rewards can remain additive bonuses, but should be visible as separate sources in the reward history. Spawner exclusion, placed-block provenance and boss reward stacking need explicit shared rules rather than separate listener-specific assumptions.

### Updated Phase 2 status

**Phase 2 progress estimate: 30%.** This pass confirms six same-action skill overlaps, the spawner-to-Hunter/Fighting bypass, placed-block-to-Forager/Fighting-style profession gaps, boss reward stacking conditions, quest/challenge layering, event reward ownership and the current transaction-owner split. Remaining work includes the complete repository-wide call-site audit, full anti-farm matrix, attribute consumer search, configurable progression design, classes, prestige/overflow, offline leaderboard and end-to-end acceptance mapping. No implementation, build, test, runtime or live-server verification was performed.


## 14. Follow-up source pass — XP currency boundaries and attribute consumers

### XP currencies are not interchangeable

The VehicleModule race completion path:
- Saves race completion count and best time to the player profile.
- Reads a configurable reward (default 25, clamped to 1–250).
- Calls Bukkit `Player.giveExp(reward)`, which awards vanilla Minecraft experience.
- Sends a generic `+N XP` message.

This is not Platinum XP. It is a separate vanilla XP reward stream. It is repeatable by design when players complete races, but the player-facing message does not identify the currency. The progression catalogue and reward history must distinguish at least:
1. Platinum XP (plugin-wide player level).
2. Skill XP (individual Platinum skills).
3. Profession XP (individual professions).
4. Guild XP (guild progression).
5. Achievement points (achievement progression).
6. Vanilla Minecraft XP (the vanilla experience bar/levels).
7. Other spendable currencies such as economy balance/tokens, which are not XP.

Forge upgrade definitions consume Platinum XP through `ProgressionService.setExperience`, not vanilla Minecraft XP. This reinforces that the words “XP” and “experience” need explicit currency labels in menus, chat messages, reward configuration and transaction records. Race reward is a deliberate vanilla-XP reward unless the product design later chooses to migrate it; do not silently convert it.

### Attribute-consumer search — additional evidence

A further bounded inspection covered CombatModule/CombatService/CombatRulesListener/CombatDamageRules, SurvivalModule, AbilityService/AbilityModule, MovementAbilityModule, AerialTraversalModule, GatheringChainService, ForgeTransactionService/ForgeModule, VehicleModule and MechanicsManager/StepCounterHandler.

Confirmed:
- Combat's runtime damage pipeline applies registered weapon, armour-set and elemental modifiers. No CharacterBuildService-derived damage or defence value was found in the inspected pipeline.
- Survival stores and updates stamina independently on a 0–100 scale. Its stamina consumption and recovery do not use the derived stamina attribute from CharacterBuildService.
- Movement abilities check the independent Agility skill level for ability requirements and charge Survival's separate stamina pool. They do not consume the derived character stamina attribute.
- Aerial traversal also charges Survival's separate stamina pool.
- Vehicle race XP is vanilla Minecraft XP and does not feed Platinum progression.
- Forge uses Platinum XP as an upgrade cost and skill-level requirements as separate gates; it does not apply derived character attributes.
- No derived gathering-yield or mining-speed consumer was found in the inspected gathering/profession path.
- No health-cap consumer was found in the inspected survival path; the derived health number remains a displayed build statistic in the inspected scope.

This remains a bounded source inspection. It does not establish that no consumer exists anywhere in all 248 Java source files or in external integrations. The design requirement remains one shared stat provider, with explicit optional gameplay adapters and tests for each enabled consumer.

### Updated Phase 2 status

**Phase 2 progress estimate: 32%.** Added the vanilla-vs-Platinum XP currency boundary and inspected further combat, survival, movement, gathering, forge and vehicle paths for derived-stat use. The remaining audit should close the full call-site matrix, including dungeon completion and any less obvious activity adapters, then complete the player-facing progression design and acceptance mapping. No implementation, build, test, runtime or live-server verification was performed.


## 15. Follow-up source pass — dungeon reward flow and offline participants

### Dungeon completion reward flow

The inspected `DungeonChallengeService`:
- Runs a bounded three-wave challenge using tagged, plugin-spawned Monster entities and the shared Encounter Director.
- Requires the run's participant to land the kill; outside kills cancel the run.
- Records each wave's contribution and completion before advancing.
- On final completion, loops through the run participant IDs and resolves each participant with `Bukkit.getPlayer`.
- Only online participants are passed to `awardParticipant`.
- Each online participant receives a fixed 50 Platinum XP via `ProfileRewardTransaction`, with claim key `dungeons.rewards.<runId>` and a profile save.
- After the 50 Platinum XP commit, it separately calls `QuestService.recordActivity(..., "complete_dungeon")`, which can progress the accepted Dungeon Delver quest (150 Platinum XP in the current catalogue).
- The message explicitly says +50 Platinum XP and quest progress.

### Confirmed dungeon reward design and gaps

- The 50 Platinum XP run reward uses the same idempotent profile claim transaction as quest/challenge rewards. The unique run ID prevents a completed run from paying the same participant twice through this path.
- The 150 Platinum XP Dungeon Delver quest is a separate optional claim, not a duplicate of the direct 50 reward. It is a designed additive reward layer.
- The dungeon mobs are Bukkit Monsters tagged with the dungeon run ID, but the inspected general mob XP and Profession Hunter paths only exclude spawner-created mobs. No dungeon-specific exclusion or reward policy was found. Consequently dungeon monster kills can also receive ordinary overall hostile-mob XP, Native Fighting skill XP and Hunter profession/linked Fighting XP, on top of the dungeon-clear reward. This should be explicitly included in the shared reward-source registry and dungeon balance rules.
- **Offline participant gap:** if a participant is offline when the final wave completes, `Bukkit.getPlayer` returns no online Player and the loop does not call `awardParticipant` or record dungeon quest activity for that participant. The run is already completed, and the inspected code has no pending-reward queue or join-time recovery path. Offline participants therefore appear to miss the completion reward and quest progress.
- **Two-stage commit gap:** the 50 Platinum XP reward is committed first; quest activity is recorded afterwards in a separate call. If quest progress persistence fails after the XP commit, the player can keep the 50 XP while missing the Dungeon Delver quest progress. That may be an acceptable separation, but it should be deliberate and visible in transaction history/recovery design.
- Active dungeon runs are in-memory and are not resumed after restart, so a restart interrupts the run rather than replaying its final reward. This avoids duplicate completion payouts but means active-run recovery is not provided.

### Acceptance requirements to add

- Complete a dungeon with every participant online: each receives exactly one 50 Platinum XP reward.
- Complete a dungeon with one participant offline at the final wave: define and verify either a durable pending reward/quest-progress claim or an explicit eligibility rule shown to players.
- Force profile-save failure during payout: verify no duplicate payment and a recoverable claim state.
- Force quest-progress save failure after the 50 XP transaction: verify the documented partial-success/recovery behaviour.
- Confirm dungeon kills receive only the intended combination of ordinary mob rewards, Hunter/linked Fighting rewards and dungeon-clear rewards; no accidental stacking.
- Restart during an active run: confirm the run is marked interrupted/cleaned up and no partial or duplicate clear reward is issued.

### Updated Phase 2 status

**Phase 2 progress estimate: 34%.** Added the dungeon reward path, online-only participant payout behaviour, separate quest bonus, per-run idempotency, dungeon-mob XP stacking and the two-stage persistence boundary. Remaining work includes final source-wide reward hook closure, full player progression design, class/build definitions, prestige/overflow, offline leaderboard and complete acceptance mapping. No implementation, build, test, runtime or live-server verification was performed.


## Additional reward-source audit — guild, companion, Atlas and adventure rewards (2026-11-12)

### Guild XP and Guild challenges

The Guild progression path is distinct from player Platinum XP and skill/profession XP.

- CommunityService stores guild XP and guild level in the community data store. Guild level is capped at 10 by the current read path.
- Two built-in guild challenges are defined: daily Guild Supply Drive (gather_wood, target 100, reward 100 Guild XP) and weekly Guild Monster Hunt (monster_hunter, target 100, reward 250 Guild XP).
- Guild challenge progress advances from QuestService objective activity routing. Progress is shared at guild level; completion updates Guild XP and level in the same community-store save.
- Individual quest completion also attempts to award 10 Guild XP; individual daily/weekly/monthly challenge completion attempts to award 5 Guild XP. These are separate from the Platinum XP granted by the quest/challenge.
- Guild XP awards are conditional on the Community module being enabled and the player belonging to a guild. The quest path catches failures from Guild XP calls, so a failed Guild XP save does not roll back an already-committed Platinum XP quest reward.
- Guild challenge reward is committed with its challenge progress and guild XP in the same YAML save, but this is not the same transaction owner as player profile reward transactions.

**Design requirements:** keep Guild XP as its own destination; define whether individual quest/challenge bonuses should remain additive with Guild challenge rewards; make cross-store partial success visible/recoverable; define guild-member contribution rules and anti-farming; ensure disabling Community/Guild features does not break player quests or Platinum XP.

### Companion / pet XP

AdventureModule awards companion XP when the owner kills an eligible Bukkit Monster:

- Pet progression and pets must both be enabled.
- The active companion must be a valid, alive, owned tameable entity in the same world and within the configured range (default 12 blocks).
- Only the nearest eligible active companion receives the award.
- Default award is 5 companion XP per kill; configurable 1–25.
- Default maximum companion level is 20; configurable 1–100. Default XP per level is 100; configurable 10–10,000.
- Companion XP and level are stored on the companion ContentInstance inside the player's profile, not in player Platinum XP or skill XP.
- The profile is saved after the award; on save failure the selected companion instance is restored in memory.

**Design requirements:** treat companion progression as an independent progression track with its own caps, reward-source definitions, owner/companion eligibility, offline/summoned state rules, and persistence tests. Clarify whether a companion should receive credit for every qualifying monster kill or only kills it actively assists with.

### Atlas discovery points

- AtlasLandmarkListener grants configurable Atlas points when a player discovers a landmark. Default is 1 point per discovery; configured amount is clamped from 0 to 1,000,000.
- AtlasRewardLedger is a durable claim ledger scoped by world, world profile, player and discovery ID. Duplicate claims are rejected; the ledger is capped at 100,000 claims.
- Atlas points are explicitly documented in source as separate from global currency and shared character XP. The ledger exposes a balance calculation but no spend/debit API was found in the inspected Atlas implementation.
- Atlas reward persistence is separate from player profile persistence and the general economy journal.

**Design requirements:** do not reuse Atlas points as the future general wallet, teleport currency or economy balance without an explicit migration/design decision. If Atlas points become spendable, add a transactional debit/credit ledger, balance display, audit and recovery rules.

### Other vanilla Minecraft XP reward paths

Two additional reward sources use Bukkit Player.giveExp, which awards vanilla Minecraft experience rather than Platinum XP:

- Vehicle race completion: saves race completion/best-time profile statistics, then awards configurable vanilla XP (default 25; clamped 1–250).
- Wildlife Survey completion: the first player to reach the configured target for the active species (default 10 qualifying kills) receives configurable vanilla XP (default 50; clamped 1–500). Activity progress/completion is saved before giveExp.

Both messages currently say +N XP without naming vanilla Minecraft XP. Because the progress/claim save happens before the vanilla XP grant, a crash between the save and giveExp may leave the activity marked complete while the XP is not delivered. This is a potential lost-reward boundary, not a confirmed runtime failure.

**Design requirements:** name the currency in messages, menus and configuration; use a durable pending-reward/claim transaction or a deliberate at-most-once policy; test crashes between activity save and vanilla XP delivery.

### Reward destination matrix — additional confirmed destinations

| Activity/source | Destination | Current owner / storage | Notes |
|---|---|---|---|
| Quest completion | Platinum XP + achievement grant; attempts Guild XP bonus | ProfileRewardTransaction in player profile, then separate Community save | Guild bonus is not atomic with player reward |
| Challenge completion | Platinum XP + achievement grant; attempts Guild XP bonus | ProfileRewardTransaction in player profile, then separate Community save | Guild bonus is not atomic with player reward |
| Guild daily/weekly challenge | Guild XP | Community YAML save | Shared guild challenge progress and XP committed together |
| Owner monster kill near active companion | Companion XP | Companion ContentInstance in player profile | Nearest eligible active companion only |
| Atlas landmark discovery | Atlas points | Separate world/profile/player discovery claim ledger | Separate from global currency and Platinum XP |
| Vehicle race completion | Vanilla Minecraft XP | Profile stats saved before Bukkit giveExp | Potential crash gap after save |
| Wildlife Survey completion | Vanilla Minecraft XP | Activity progress saved before Bukkit giveExp | Potential crash gap after save |

### Leaderboard scope and catalogue gap

LeaderboardService currently ranks only the profiles supplied by the live-session caller. Its own class documentation explicitly says only currently loaded profiles are ranked. A durable player opt-out flag (leaderboards.hidden) is respected.

- Overall Platinum XP, achievement points, combined skill levels and combined profession levels are supported.
- The skill IDs are hard-coded separately from the configurable skill catalogue.
- The profession IDs are hard-coded and omit the currently configured enchanting profession.
- This is not an all-time/offline/global leaderboard; offline players are absent from the ranking set.

**Design requirements:** define live-session versus all-time/offline leaderboard modes; derive totals from active catalogues; preserve privacy opt-out across every mode; specify whether deleted/disabled skills or professions count in historical totals.

### Phase 2 audit coverage update

The source audit now includes the Guild, companion, Atlas, vehicle-race and Wildlife Survey reward paths, plus the live-session leaderboard limitation. The broader reward matrix remains open until the remaining activity adapters and cross-module call sites have been closed out. No code, build, test, runtime or live-server work was performed.


## Reward-provider pipeline and legacy compatibility audit (2026-11-12)

### Shared reward-provider pipeline

The legacy RewardsManager is still constructed during plugin startup and exposes a provider-based reward extension point:

- RewardProvider implementations declare a provider ID, decide whether they accept a trigger, and perform their own reward side effect.
- RewardsManager calculates a generic base value of 10.0, with optional step-count multipliers (+0.5 above 5,000 steps and +1.0 above 10,000 steps). This calculated value is passed to providers as context; the manager itself does not define that value as Platinum XP.
- Providers are registered/unregistered at runtime and receive per-provider diagnostics.
- Platinum.java constructs RewardsManager but the inspected first-party bootstrap contains no registerProvider call. The standalone bootstrap comment says third-party bridges are not loaded or required. External integrations may still use the exposed manager, but no such external registration can be established from this repository inspection.
- The manager and native progression gameplay share RewardTransactionLedger. ProgressionGameplayModule uses this durable ledger directly for movement and hostile-mob progression reward transactions; the boss contribution path also uses stable reward transaction IDs.

### Transaction behaviour and remaining boundary

- The stable-ID distribution overload records STARTED before provider execution and transitions to COMPLETED or FAILED.
- STARTED and FAILED entries are not automatically replayed because a provider may have completed an external side effect before throwing or the process may have stopped.
- A provider failure can leave other providers already completed; the transaction is marked FAILED and requires operator reconciliation.
- The compatibility overload generates a fresh random transaction ID for every call. A caller that retries through this overload does not get duplicate protection; retry-capable callers must supply a stable transaction ID.
- The ledger has durable backup/recovery handling and disables reward distribution if it cannot load or save safely. Its bounded file size is 16 MiB.
- This shared ledger is useful infrastructure, but it does not make every reward path transactional: ordinary skill/profession profile updates, QuestService profile transactions, Guild community-store saves, Atlas claims, companion profile updates and vanilla giveExp paths still have their own owners and failure boundaries.

**Design requirements:** make the central reward-source registry the single routing layer above explicitly named reward destinations, but preserve adapters for existing durable stores. Every provider must declare idempotency, stable transaction identity, side-effect ordering, partial-failure behaviour, recovery/reconciliation and module dependencies. Remove or clearly quarantine random-ID compatibility calls for any retryable gameplay source.

### Legacy API distinction

LevelAPI is a read-only facade over the native player profile level. SkillsAPI is a read-only facade that sums skill level statistics. Neither inspected API grants XP or mutates progression. RewardProvider is an extension contract, not a currency definition; a provider's reward destination must be explicit rather than inferred from the generic calculated_value field.


## Quest objective source closure — native activity adapters (2026-11-12)

### Confirmed objective triggers

The QuestService owns several objective listeners directly, in addition to public adapter calls from other modules.

| Objective | Confirmed trigger | Current notes |
|---|---|---|
| gather_wood | Break log, wood or stem block | No placed-block provenance check in this QuestService listener |
| monster_hunter | Kill any Bukkit Monster with a player killer | No spawner-created-mob exclusion in this listener |
| angler | PlayerFishEvent reaches CAUGHT_FISH | One objective increment per qualifying event |
| mine_ore | Break material ending _ORE or ancient debris | Separate quest progress from Mining skill/profession XP |
| craft_item | CraftItemEvent | Event-based progress; amount/shift-click semantics should be acceptance-tested |
| explore_biome | First recorded visit to each biome | Quest-specific biome registry and cap 256 |
| interact_npc | Right-click a Villager with main hand | It is specifically a Villager interaction, not every custom NPC |
| survive_night | Leave bed while world time is at or before 1,000 ticks | Quest progress only |
| archaeology | Right-click suspicious sand/gravel with a brush | Per-player coordinate de-duplication, cap 128 |
| discover_structure | Right-click a chest/trapped chest with a vanilla buried-treasure loot table | Per-player coordinate de-duplication, cap 64 |
| complete_dungeon | Dungeon completion adapter | Called after the direct dungeon Platinum XP reward commits |
| event_participant | Successful unique event participation adapter | Event ID persisted per player; cap 256 |
| deliver_item | Successful send through Platinum Mailbox | Despite objective ID, this represents sending a message, not a physical item delivery |

Quest and rotating challenge objectives share the same normalized objective activity. A single qualifying action can therefore advance an accepted quest and matching daily/weekly/monthly challenge(s); completion rewards are separate Platinum XP claims. The Community module also advances its matching Guild challenge from the same objective. This stacking is deliberate in architecture but needs to be visible in reward history.

### Newly confirmed anti-farming and correctness gaps

- QuestService's monster_hunter objective accepts any player-killed Bukkit Monster and does not itself exclude spawner-created mobs. The ProgressionGameplayModule has a separate spawner marker/cooldown for its own overall XP path; that protection does not automatically cover QuestService quest/challenge or Guild challenge progress.
- QuestService's gather_wood objective accepts log/wood/stem breaks without consulting the placed-block provenance set used by Native Skills. Player-placed logs can therefore contribute to quest/challenge/Guild objective progress unless another protection layer prevents it.
- Community Guild Monster Hunt and Guild Supply Drive progress from the same QuestService objective routing, so the same mob/block provenance gaps apply to those shared Guild challenges.
- AdventureModule and QuestService both listen for biome movement/discovery and persist their own biome records. This is separate tracking, not duplicate XP, but should eventually use a shared discovery event so caps, exclusions and persistence outcomes remain consistent.
- QuestService's NPC objective specifically recognizes Villagers; custom NPC systems need an explicit adapter if they are to count.
- Crafting progress is event-count based in the inspected listener; test normal crafting, shift-click crafting and plugin/automation-generated craft events before deciding the intended award unit.
- Mailbox delivery objective increments when a message is successfully sent. Its internal ID is deliver_item, but the configured quest title/description correctly describe a message-running activity; keep the internal name from misleading future reward-source definitions.

### Merchant profession and economy activity boundary

- ShopService calls ProfessionModule.recordCommerce after successful player shop purchases and successful player shop sales. The default Merchant profession award is 1 XP per successful transaction; no linked skill XP is configured for Merchant.
- Auto-Sell Chest credits the owner's native economy account directly through the economy service and does not call ShopService's merchant progression callback in the inspected path. Automatic sales therefore do not currently use that Merchant award path.
- Player-to-player Marketplace settlement and Guild Bank transfers use the native economy transaction gateway; no Merchant profession callback was found in the inspected settlement paths.
- These are economy balance transfers, not Platinum XP. If commerce progression is intended to cover all commercial activity, the source registry must distinguish player-initiated shop trades, auto-sell, player marketplace and guild treasury transfers to prevent unintended farming.

### Property, social and achievement sources

- Property claim success awards the property_owner achievement; furniture placement awards decorator.
- Accepting a friend link awards first_friend to both parties; creating a party awards party_founder; creating a guild awards guild_founder.
- Each first-time achievement grant adds 10 achievement points and unlocks its matching cosmetic collection item; achievements do not directly grant Platinum XP.
- Quest and challenge completion can separately grant achievement first_quest or challenge_first, also with the same 10-point/cosmetic mechanism.

### Phase 2 progress

Progress estimate moves from 34% to 36%: the native quest objective trigger set and several remaining commerce/social/achievement paths are now traced. This remains source inspection and documentation only. No code, build, tests, runtime or live-server actions were performed.


## Player-facing progression UI and catalogue reconciliation (2026-11-12)

### Current player-facing screens

The PlatinumMenu currently exposes separate destinations for:
- Overall Platinum level, total XP and next-level progress.
- Individual skill level, total skill XP, progress bar and XP to next level.
- Character build, fixed build tree, specialisation and derived attribute display.
- Professions, active job, per-profession level/XP and active-job bonus.
- Live-session leaderboards with a saved visibility opt-out.
- Quests, rotating challenges, achievements and titles.

The inspected progression screens are snapshot-oriented. No unified per-player reward history, activity timeline, source breakdown, pending reward inbox or transaction reconciliation view was found in these menu paths. Those should be designed as part of the future progression journey, especially because the same action may pay multiple distinct destinations and cross-store partial success can occur.

### Two additional player-facing correctness issues

1. The Handbook text in PlatinumMenu says "Completed quests award vanilla XP", but QuestService commits quest rewards through ProfileRewardTransaction and ProgressionService and labels them "Platinum XP". This is a misleading currency label and should be corrected during the later UI/content implementation.
2. The current Profession menu has 13 profession slots and the active default catalogue has 13 professions, so the earlier 11-slot finding is stale. The leaderboard's former hard-coded list did omit Woodcutter; this is now corrected by deriving totals from the active skill and profession catalogues. The live menu passes the registered catalogue sets to LeaderboardService, while the backwards-compatible default overload uses the canonical default catalogues.

### Player journey requirements

The complete player journey should show:
- One clear identity/profile overview and overall Platinum level.
- Skill, profession, class, build, attribute and prestige pages with consistent XP currency labels.
- Activity/reward history with source, destination, amount, timestamp, transaction status and any bonus/stacked reward.
- Pending/offline rewards and a clear explanation of eligibility/claim expiry.
- Clear cap/maximum-level and XP-overflow status.
- Privacy controls for leaderboard visibility, public profile details and optional statistics.
- Readable explanations when a progression module is disabled, unavailable or its catalogue entry has been retired.

**Phase 2 progress:** estimate moves from 36% to **37%**. This adds a focused player-facing screen and catalogue audit; broader design and acceptance work remains. Source inspection and documentation only.


## 16. Source implementation continuation — canonical stat provider and live catalogues (2026-11-13)

### Shared character-stat provider

Added `CharacterStatProvider` as the canonical read-only projection over `CharacterBuildService.derivedAttributes`. It defines the six existing stats with explicit names and units (hearts, stamina points, multipliers and damage-reduction ratio), records each current value and its bonus over the base value, and exposes immutable snapshots. When Character Builds is unavailable, the provider exposes no active bonus values and callers can retain their native defaults.

The provider deliberately does not change Bukkit attributes, current health, stamina pools, combat damage, movement, mining speed or drops. Those consumers require separate, narrowly scoped adapters and their own vanilla/protection/anti-farm rules. The Character Build menu now reads through the provider rather than calling the calculation directly. Focused source tests cover baseline/bonus values, units, disabled state, immutability and invalid values; tests were authored but not run.

### Catalogue-driven leaderboards

The default profession catalogue contains 13 entries, including Woodcutter. LeaderboardService previously maintained a separate 12-entry list and omitted Woodcutter. It now has an overload accepting the exact active skill/profession catalogues, and the live leaderboard menu supplies the current registered sets. The compatibility overload uses canonical defaults. The default skill catalogue is now exposed once by SkillProgressionService and reused by its module and leaderboard defaults.

Focused tests cover all 13 default professions and a custom server catalogue. No test/build/runtime verification was run.

**V2-08 source slices delivered:** shared read-only character-stat provider and catalogue-driven leaderboard totals. Classes/multiclass rules, configurable build trees, repeatable prestige, XP overflow and actual combat/survival/gathering stat effects remain separate design or implementation work; no balance policy has been silently invented.


## 17. Source implementation continuation — configurable skill definitions (2026-11-13)

The skill ID list now loads through a validated `SkillDefinitionCatalog`. Each active skill has immutable metadata for display name, category, its own XP curve and cap, linked attributes and known reward-source identifiers. Existing shared XP settings remain the fallback, so existing configurations and persisted `skills.<id>` counters remain compatible. Optional per-skill overrides are supported beneath `core.skills.definitions.<id>`.

`SkillProgressionService` now applies the per-skill curve to level calculation and snapshots while retaining its previous constructor and shared-curve helper methods. The player skill list and detail view show configured display names, category, XP curve and linked attributes. The click-slot mapping for the final skill entry was corrected. The current menu capacity is 12; startup rejects larger catalogues rather than silently hiding entries until pagination is delivered.

Reward-source metadata is restricted to the known existing event-source identifiers. It is descriptive only and does not create new XP award handlers. Source tests cover defaults, per-skill overrides, curve calculation and invalid catalogue entries; not run.

See [V2-08 P2-03 Configurable Skill Catalogue](PLATINUMBRIDGE_V2_08_BATCH_P2_03_CONFIGURABLE_SKILL_CATALOGUE_2026-11-13.md).

## 18. Combat and ability engine safety continuation (2026-11-13)

V2-09 source hardening added overflow-safe monotonic ability cooldown arithmetic, rejected unrepresentable cooldown durations, and changed the combat damage pipeline to cache its immutable priority-sorted modifier list between registration changes. Existing activation gates, cancellation events, post-success events and damage formulas are preserved. No combat balance or character-stat effects were invented. Cooldowns remain session-scoped; action rollback and durable cooldown persistence are not claimed. Focused cooldown tests were authored only. See [V2-09 P3-01](PLATINUMBRIDGE_V2_09_BATCH_P3_01_COMBAT_ABILITY_SAFETY_2026-11-13.md).
