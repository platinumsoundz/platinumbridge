> **V2 scope notice (2026-11-12):** This document remains a source-aware historical feature-gap audit. The approved forward product scope is now [V2 Universal Platform Plan](PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md), tracked through [V2 Feature Register](PLATINUMBRIDGE_V2_FEATURE_REGISTER.md) and [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md). Earlier statements that limit future work to the Platinum Sword/Sleeve prototype or include The 5 Sleeves as a future profile are superseded. The 5 Sleeves is on hold and excluded from V2 universal requirements. Preserve this audit's source evidence and historical context.

# PlatinumBridge Master Feature-Gap Register

**Review date:** 2026-11-12  
**Branch reviewed:** `work/batch-14-and-source-backlog-2026-11-12`
**Baseline:** `feature/standalone-core` at `df4eee82d1bb5cf4db149472f22bf03a6f138f88`
**Cross-reference:** [Gameplay Feature Checklist Audit](GAMEPLAY_FEATURE_CHECKLIST_AUDIT_2026-11-12.md)  
**Purpose:** Maintain the complete long-term feature scope identified by the Paper/Bedrock plugin benchmark. This is a design and planning register, not a claim that listed systems are implemented or release-ready.

> **Current source-pass scope (Owner decision, 2026-11-12):** This register remains the long-term roadmap. The active task is to stabilise and document existing PlatinumBridge source only. Do not start the P1/P2 feature expansions listed below during this pass. Incomplete systems must remain disabled or accurately labelled. Build/test execution, merge, release and MineKeep deployment remain separate approval gates.

## Status vocabulary

- **Implemented (unverified):** relevant source implementation exists, but build/runtime/gameplay verification is outstanding.
- **Partially implemented:** a foundation exists, but the complete player/staff journey is missing.
- **Planned:** accepted into the long-term roadmap; implementation has not been established.
- **External infrastructure:** deliberately remains the responsibility of a specialist platform/plugin/service, with optional integration where appropriate.
- **Deferred / decision required:** potentially useful, but needs a separate design or owner decision before implementation.

Do not promote a feature to verified based on a config key, menu icon, class name or documentation alone. Every feature needs persistence, permissions, failure recovery, UI, performance limits and Java/Bedrock support assessment.

## Product-wide design requirements

1. One authoritative server-side gameplay model; Java and Bedrock clients receive platform-appropriate presentation and input.
2. One profile/progression model, one economy/transaction engine, one item identity registry, one objective/quest engine, one encounter director and one UI/HUD coordinator.
3. Player actions belong in the Nether Star control centre; staff controls belong in a separate permission-gated admin centre. Commands may be shortcuts or staff tools.
4. No external gameplay-plugin dependency and no copied/bundled third-party code or binaries without verified licensing and provenance.
5. Every module and sub-feature has independent configuration, permissions, readiness reporting, safe defaults and explicit performance budgets.
6. Incomplete features stay disabled or clearly marked Coming Soon. Transactions and rewards must be idempotent and recoverable.
7. No merge, release, deployment, live server changes, migrations or player-data edits without explicit Owner approval.
8. Historical scope note superseded by V2: the universal roadmap includes configurable equipment and weapon systems. The 5 Sleeves-specific equipment/story systems remain excluded.

## 1. Core foundations and cross-platform experience

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Module lifecycle and readiness | Partially implemented | Report enabled, disabled, unavailable, failed and reason; isolate module failures; safe startup/shutdown. |
| Shared player profiles | Partially implemented | Versioned schema, migration, bounded saves, corruption recovery, backup/restore and restart tests. |
| Nether Star player centre | Partially implemented | Audit every page/click path, pagination, back/close, disabled reasons, no dead ends or item duplication. |
| Separate staff/admin centre | Partially implemented | Distinct admin, moderator, developer and owner capabilities; sensitive actions require confirmation and audit. |
| Unified UI coordinator | Partially implemented | Priority/ownership for boss bars, action bars, titles, sidebar, nameplates and temporary overlays. |
| Java/Bedrock platform resolver | Partially implemented | Provider-neutral platform identity; unknown platform safely falls back. |
| Bedrock Forms renderer | Planned | Optional Geyser/Floodgate adapter; simple, modal and custom forms; same permissions/actions as Java menus. |
| Platform capability registry | Planned | Declare support for each item, entity, animation, UI element, input and pack feature by client/version. |
| Resource-pack pipeline | Partially implemented | Canonical content IDs, separate Java/Bedrock outputs, versioned manifests/mappings, hashes and safe fallback. |
| Localization and accessibility | Planned | Configurable language strings, concise feedback, readable menus, non-colour-only status cues and adjustable display options. |
| Native API / extension contracts | Planned | Stable public service contracts and optional adapters without core dependency on external plugins. |
| Module diagnostics / performance | Planned | Per-module health, task/scan budgets, timings, warnings, bounded queues and admin diagnostics. |

**External infrastructure:** Geyser/Floodgate proxy operation and protocol translation; specialist permissions (e.g. LuckPerms), block-history/rollback (e.g. CoreProtect), region editing/protection where appropriate, hosting, backups and external payments. PlatinumBridge may integrate; it should not pretend to replace mature infrastructure prematurely.

## 2. Character progression and RPG development

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Eleven native skills and XP paths | Partially implemented | Existing skill catalogue/event XP; add exploit controls, source cooldowns, balance and complete player UI. |
| Skill trees | Partially implemented | Character build tree, point allocation, prerequisites, specialisations and respec exist; per-skill branching trees and richer node paths remain. |
| Attributes / character stats | Implemented in source (verification open) | Character build has derived attributes and stat allocation; balance, explanatory UI and runtime acceptance remain. |
| Passive perks | Partially implemented | Specialisation/derived-stat effects exist; a broader passive-perk catalogue and stacking policy remain. |
| Active abilities | Partially implemented | Movement abilities exist in source; expand combat, gathering and survival abilities with costs/cooldowns. |
| Specialisations | Planned | Meaningful playstyles (e.g. miner, ranger, medic, explorer) without locking players out of all other content. |
| Prestige / mastery | Planned | Optional long-term progression after caps, with transparent rewards and no destructive reset. |
| Achievements / milestones | Implemented in source (verification open) | Profile-backed achievements and atomic reward/cosmetic unlocks exist; expand catalogue and complete runtime acceptance. |
| Titles / ranks / cosmetics | Partially implemented | Earned titles and cosmetic collection are profile-backed; richer equip/display and moderation controls remain. |
| Collections / bestiary | Partially implemented | Batch 7 records hostile species kill/discovery counts and biome discoveries; item/fish/location/boss collections and full collection UI remain planned. |
| Leaderboards | Partially implemented | Live-session rankings cover XP, achievement points, combined skill levels and profession levels; offline indexing and more categories remain. |
| Daily / weekly challenges | Implemented in source (verification open) | Daily/weekly/monthly challenge claims use atomic profile reward transactions; reset-window and player acceptance remain. |
| Character profile page | Partially implemented | Character build, achievements, titles, cosmetics, privacy and live leaderboards are connected; richer unified summary and offline records remain. |

## 3. Economy, marketplace and trading

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Native currency and balances | Source implemented; verification open | BigDecimal balances, checksummed append-only journal, atomic multi-account transfers, idempotency and restart reconciliation; build/runtime proof remains open. |
| Native shop/catalogue | Partially implemented | Catalogue exists; complete purchase/sell, quantity, confirmation, stock/conditions and staff editing. |
| Transaction receipts/history | Source implemented | Player history reads immutable journal receipts; staff audit records and read-only reconciliation/analytics are available. Build/runtime proof remains open. |
| Atomic item/money transactions | Partially implemented | Marketplace listing settlement, fee burn, mailbox delivery and native transfers are journalled/idempotent; general item trade escrow remains separately gated. |
| Player-to-player transfers | Source implemented | `/platinum pay` uses one atomic journalled transfer, validates amount and target, and records audit/risk signals; interactive/runtime acceptance remains open. |
| Auction House | First source vertical slice | Player listings, item escrow, search/category filters, buyer offers, buy-now, expiry, fee burn, settlement recovery, receipts and mailbox delivery. Runtime acceptance remains open. |
| Player-owned shops/stalls | Partially implemented | Seller listing board and Nether Star marketplace browsing are present; physical stalls, stock blocks/signage and claim/chunk lifecycle remain future work. |
| Buy/sell orders | Partially implemented | Fixed-price sell listings and buyer offers/bids are supported; a separate reserved-funds global buy-order book is deferred. |
| Mailbox / item delivery | Partially implemented | Marketplace item parcels have durable receipts, capacity bounds, player-data save-before-close and restart retry; general currency parcels/expiry remain future work. |
| Trading | Partially implemented | Invitation and in-memory escrow UI/service; remains disabled until durable escrow and atomic currency transfer. |
| Discounts / seasonal pricing | Planned | Rule-based, bounded pricing modifiers with clear player display and staff controls. |
| Supply/demand pricing | Deferred / decision required | Optional controlled economy simulation; avoid volatile prices and manipulation. |
| Banks / savings / interest | Deferred / decision required | Only if a clear gameplay purpose exists; avoid inflation and exploit loops. |
| Currency sinks | Partially implemented | Marketplace fees are atomically destroyed by the transfer journal; additional gameplay sinks remain planned. |
| Bounties / contracts | Planned | Reward escrow, target eligibility, anti-boosting, expiry and dispute/audit handling. |
| Economic analytics | Source implemented | Staff reports cover deposits, withdrawals, transfers, fee destruction, market sales volume and ask-price ranges; suspicious transaction signals are advisory audit entries. |

## 4. Survival, environment and world events

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Thirst, stamina, temperature | Partially implemented | Persistent survival needs, configurable drains and recovery; balance and persistence tests. |
| Injuries / medical items | Partially implemented | Bleeding, fractures, sprains, concussion, infection and food poisoning have treatment; tagged medical supplies include charcoal; owner-bound Medical Stations support five-second cancellable treatment with save-before-consume handling. Runtime and balance acceptance remain. |
| Blood Moon | Partially implemented | Event windows, mob buffs, boss-bar progress; add phases, rewards, spawn director and full cleanup. |
| Acid Rain | Partially implemented | Exposure/shelter checks, armour mitigation and boss-bar progress; add richer phases, effects and rewards. |
| Zombie Horde | Partially implemented | Region warning/phase announcements, loaded-chunk-only capped waves, persistent event mob tags, in-region kill contribution, region-limited targeting/cleanup, player nearby/status/claim commands and atomic profile XP claims; richer HUD and runtime acceptance remain. |
| Supply Drops | Partially implemented | Event Director creates at most three tagged items in an already-loaded event-region centre, restricts pickups to the region, records contribution, expires/cleans drops and avoids duplicate respawn after restart. Landing animation, contested objective depth and runtime acceptance remain. |
| Blizzard / cold snap | Partially implemented | Regional body-temperature cooling, lit-campfire mitigation and campfire-use contribution objective; visibility/movement effects, richer shelter/equipment counterplay and runtime acceptance remain. |
| Heatwave | Partially implemented | Regional body-temperature and thirst pressure plus water-bottle contribution objective; crop effects, richer warning/recovery feedback and runtime acceptance remain. |
| Toxic fog / plague | Partially implemented | Regional intensity-scaled infection pressure, roof mitigation, warning/status HUD and milk countermeasure/contribution are wired; masks/filters, wider disease treatment and runtime acceptance remain. |
| Drought | Planned | Region-scoped staged water-source recession, water scarcity, crop/farm effects and recovery. |
| Flood | Planned | Region-scoped staged water rise, overflow, lowland inundation, warnings, safe routes and recovery. |
| Meteor shower | Planned | Forecast and impact zones, bounded terrain changes, rare resources and protected-player-build rules. |
| Mob migration | Planned | Region/biome movement or spawn-pressure shifts with strict entity budgets. |
| Survival statistics/history | Partially implemented | Profile-backed survival time, dehydration/temperature/injury/infection exposure, medical treatments, food illness, hydration restored and events survived are recorded and shown in survival status; richer event history and personal-best views remain. |
| Shelter quality | Partially implemented | Player assessment scores roof coverage, enclosure, insulating materials, lit heat sources and nearby water, checks loaded chunks only and reports through `/platinum survival shelter`; live balance and protection acceptance remain. |
| Medical stations | Partially implemented | Craftable/issuable smoker stations are owner-bound; five-second treatment cancels on leaving the station area, damage, logout or station removal. Supplies are consumed only after successful profile save, so cancelled/failed treatment preserves them. Runtime acceptance remains. |
| Contamination / disease | Partially implemented | Food illness and staged wound infection are profile-backed; natural water collected in selected swamp/jungle biomes is tagged as potentially contaminated, can cause food illness, and can be boiled at a lit campfire. `/platinum survival water` identifies nearby lower-risk/potentially contaminated sources; outbreak/fever/immunity systems remain planned. |
| Event Director | Partially implemented | Bounded plans/regions, preview/schedule/start/pause/resume/cancel, phase lifecycle, validated backup persistence, staff/player commands, Nether Star master toggle, regional contribution HUD and five adapters (Zombie Horde, Blizzard, Heatwave, Toxic Fog, Supply Drop) are wired. Runtime acceptance, richer landing/claim flow, full event history and broader admin UI remain. |
| Event rewards/history | Partially implemented | Capped participation, per-action anti-AFK cooldowns, persisted contribution history and one-time reward markers exist; player XP uses the shared atomic profile reward transaction. Event history and broader reward types remain. |
| Wildlife Survey activity | Partially implemented | Batch 7 adds an opt-in rotating hostile-species hunt with per-player profile progress and save-before-XP completion; a full Event Director and broader activities remain planned. |

### Drought and flood safety contract

Water is represented by individual world blocks; there is no universal adjustable Minecraft water-height variable. These events must therefore use a controlled simulation, not indiscriminate world edits.

- Operate only inside explicitly selected, bounded regions and eligible natural-water blocks.
- Never alter player-placed blocks, containers, protected regions, claimed land or blocks changed by another plugin/player during the event.
- Record original block state and event ownership before every mutation; use bounded queues and per-tick edit budgets.
- Drought should recede in visible stages; flood should rise/overflow in visible stages. Avoid instant mass conversion.
- Define eligible water types, flow handling, source/flowing-water rules, block update behaviour and chunk-loaded policy.
- Warn players and provide an event map/status cue before hazardous changes reach inhabited areas.
- Provide pause, cancel, emergency restore and restart recovery; restore only blocks still matching the event's last-applied state.
- Never load chunks solely to run an event. Stop or defer safely when chunks unload.
- Test redstone, farms, containers, crops, boats, ice, waterlogged blocks, portals, player structures and third-party protection.
- Allow region-specific intensity, duration, water-depth cap and cooldown; default both events off until runtime-tested.
- If safe restoration cannot be guaranteed for a target block/region, simulate the effect with particles, overlays, crop modifiers or non-destructive mechanics instead.

## 5. Mobs, combat and encounters

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Mob profiles / levels / ranks | Partially implemented | Persistent metadata and nameplates exist; verify scaling, migrations and rank balance. |
| Ground / agile / spider / aerial / aquatic / crawler AI | Partially implemented | Source behaviours exist; disabled-by-default until compile and runtime tuning. |
| Elite mob templates | Planned | Configurable modifiers, names, abilities, resistance, loot and spawn rules. |
| Mini-bosses / world bosses | Planned | Unique identity, spawn conditions, announcement, arena/region, phases and cleanup. |
| Boss phases and telegraphs | Planned | Readable wind-up cues, attack zones, cooldowns, phase transitions and counterplay. |
| Boss bars / encounter HUD | Partially implemented | Owner-scoped bar arbitration exists; connect encounter director and test priority/cleanup. |
| Mob families / pack behaviour | Planned | Coordinated hunting, retreat, support and reinforcements with strict limits. |
| Custom loot tables | Planned | Weighted, condition-aware, level/event/boss rewards and duplicate-safe claims. |
| Combat tagging | Planned | Central combat state, timers, logout policy, opponent/time information and safe-zone integration. |
| Safe zones | Planned | Configurable combat/ability restrictions and clear visual state. |
| Bounties / kill contracts | Planned | Shared contract engine, anti-boosting and escrowed payouts. |
| Kill/death/damage records | Planned | Player statistics, encounter contribution and privacy controls. |
| Difficulty scaling | Partially implemented | Distance/depth foundations; add deterministic composable world/biome/event/player rules and hard caps. |
| Anti-farm / anti-boost | Planned | Diminishing rewards, repeated-target detection, spawn ownership and party abuse controls. |
| Encounter Director | Planned | Shared engine for elites, bosses, hordes, dungeons, arenas, waves, loot and cleanup. |

## 6. Quests, activities and exploration

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Shared objective engine | Partially implemented | Profile-backed quest/contract objective tracking covers multiple activity types; broaden authoring, recovery and objective catalogue. |
| NPC dialogue / branching quests | Partially implemented | Bounded branching dialogue graph and starter Village Guide exist; broader authored story content and dialogue-to-quest integration remain. |
| Main story / side quests | Planned | Repeatable narrative content, chapter progression and optional rewards. |
| Repeatable contracts | Planned | Rotating tasks from NPCs/boards using shared objective engine. |
| Exploration discoveries | Partially implemented | Biome discovery and archaeology/treasure objective foundations exist; structure/landmark maps and regional rewards remain. |
| Treasure maps / caches | Planned | Clues, bounded spawn locations, expiry, anti-xray/exploit and reward claims. |
| Dungeons | Partially implemented | Cooperative three-wave Forgotten Crypt/Arena sessions exist in safe loaded terrain; isolated instances, deeper rooms, loot tables and robust recovery remain. |
| Arenas / wave challenges | Planned | Solo/group instances or bounded regions, waves, leaderboards and reward rules. |
| Fishing competitions | Planned | Scheduled contests, catch scoring, anti-AFK and reward distribution. |
| Mining/gathering competitions | Planned | Time-bounded objectives, fair eligibility and anti-macro controls. |
| Archaeology / excavation | Planned | Discoverable finds, tools, rarity and collection integration. |
| Biome/structure exploration rewards | Planned | First discovery and repeatable exploration milestones. |
| Activity Board | Partially implemented | Nether Star Activity Board connects quests/contracts, professions, events, guild goals and dungeon/arena entry; broaden activities and UI acceptance. |

## 7. Social, parties, guilds and multiplayer

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Player profiles / public stats | Partially implemented | Profile-backed achievements, skills, titles, cosmetic collection, privacy opt-out and live-session leaderboards for XP/achievement/skill/profession totals are implemented; offline leaderboard indexing, richer history and expanded public-stat controls remain. |
| Friends / online status | Planned | Requests, remove/block, privacy and cross-platform identity handling. |
| Parties | Partially implemented | Existing party roster supports cooperative dungeon/arena participation; full invite/role/chat, shared loot/XP policy and durable recovery need a dedicated audit. |
| Party chat | Planned | Permission-aware channel, mute/block and platform-safe delivery. |
| Guilds | Partially implemented | Membership/roles and a native treasury/bank exist; shared storage, territory, guild progression and full disband recovery remain. |
| Guild storage | Planned | Permissioned durable storage with item audit and capacity limits. |
| Guild achievements / challenges | Planned | Shared milestones and contribution-aware rewards. |
| Reputation | Planned | Transparent sources, decay/appeal policy and anti-manipulation. |
| Duels / competitive arenas | Planned | Opt-in challenges, kit/rule presets, spectator and reward limits. |
| Towns / alliances / wars | Planned | Depends on claims, diplomacy, roles, upkeep and conflict safeguards. |
| Community challenges | Planned | Server-wide contribution goals and duplicate-safe milestone rewards. |

## 8. Equipment, crafting and gathering

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Platinum Sword | Partially implemented | Preserve canonical item identity; verify combat modifier and grants. |
| Sleeve prototype | Existing prototype only; out of V2 scope | Preserve safely; do not expand under the universal roadmap while The 5 Sleeves remains on hold. |
| Forge / upgrade transactions | Partially implemented | Registry/service/menu foundation; crash-safe ledger and blueprint tests required. |
| Armour specialisation | Planned | Utility-based upgrades and protection roles; no unapproved melee catalogue. |
| Durability / repair | Planned | Clear costs, repair caps, anti-dupe and item identity preservation. |
| Enchantment progression | Planned | Balanced unlocks/effects and compatibility with vanilla enchantments. |
| Gathering tool upgrades | Planned | Progression and utility upgrades, bounded effects and durability costs. |
| Mining specialisations / vein mining | Planned | Protection checks, per-block caps, event firing, XP idempotency and cancellation safety. |
| Tree felling | Planned | Natural-tree validation, block limits, tool durability and protection checks. |
| Fishing progression | Planned | Equipment, catches, rarity, locations, contests and collection records. |
| Farming progression | Planned | Crop quality, specialisation, seasons/events and harvest anti-exploit. |
| Resource refinement | Planned | Processing stations, recipes, costs and economy integration. |
| Crafting stations / specialist recipes | Planned | Permission, ownership, recipe discovery and transaction safety. |
| Rare materials | Planned | Sources tied to bosses, events, exploration and professions; clear drop odds. |

## 9. Pets, mounts and companions

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Tameable companions | Partially implemented (expanded in Batch 14) | Durable profile roster, owner-verified recruitment of nearby tamed wolf/cat/horse/parrot, Nether Star route to the full manager, stable/retrieve, rename, stance/attack controls and opt-in XP progression are wired in source; rescue/quest/achievement/exploration/event acquisition adapters, missing-entity recovery and feature acceptance remain. |
| Pet levels / loyalty | Partially implemented | Optional bounded XP/levels from eligible nearby owner kills are saved and shown in the roster; loyalty behaviours and level-based effects remain. |
| Pet passive bonuses | Planned | No passive bonus catalogue is enabled; design stacking, opt-in settings and balance before implementation. |
| Companion active abilities | Planned | Requires the shared ability/resource layer, target validation, cooldowns and Bedrock-safe controls. |
| Mounts | Partially implemented | Owner-bound mounting for supported rideable tameables and safe loaded-ground dismount guards exist; summon/traversal/equipment/stamina progression remain. |
| Stables / pet storage | Partially implemented | Opt-in durable stable/retrieve and paged roster UI exist; missing-entity recovery and runtime acceptance remain. |
| Pet cosmetics / names | Partially implemented | Owner rename via anvil-named name tag is saved and restored; cosmetic catalogue and moderation policy remain. |
| Mount equipment / stamina | Planned | Optional equipment and progression with fair movement caps. |
| Nether Star pet controls | Partially implemented | Paged roster shows state/level/XP, retrieves stabled companions and mounts supported active companions; advanced abilities and full Bestiary interactions remain. |

### Batch 7 vehicle and ecology first slice

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Starter vehicle garage | Partially implemented | Profile-owned starter minecart uses a validated registry, persisted entity identity, owner protection, safe nearby rail deployment and owner-only nearby storage; remote recall/recovery, fuel, repair and additional vehicle types remain. |
| Checkpoint racing | Partially implemented | Configurable start/checkpoint/finish markers and profile-backed completion/best time; course editor, multiplayer heats and leaderboards remain planned. |
| Biome exploration | Partially implemented | First-visit biome counters and a bounded discovery cap; landmarks, archaeology, map completion and regional exploration rewards remain planned. |
| Full ecology / migration | Planned | Habitat populations, migration, seasons and resource regeneration with strict entity/world budgets. |
| Authored custom creatures | Planned | Custom spawn tables, authored models/animations, genetics, breeding, loyalty and tactical companion abilities. |

## 10. Land, protection and world ownership

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Native claims | Partially implemented | Profile-backed property claims, trust, public visits, safe homes and furniture protection exist; broader chunk access roles, expiry, land lifecycle and runtime boundary acceptance remain. |
| Container/door protection | Partially implemented | Claim trust and furniture ownership protections exist; complete container/door/explosion/piston interaction matrix and bypass acceptance remain. |
| Chunk access roles | Partially implemented | Owner/trusted-builder and public-visit checks exist; richer member/visitor roles and cross-plugin protection parity remain. |
| Public/private regions | Partially implemented | Private claims and public-visit policy exist; broader region flags and acceptance remain. |
| Land sale/rental | Planned | Escrow, ownership transfer, expiry and claim data recovery. |
| Towns / town roles | Planned | Shared ownership, taxes/upkeep and member permissions. |
| Anti-grief audit | Planned | Record actor/action/location with bounded storage and staff search. |
| Rollback | External infrastructure / integration | Do not claim parity with CoreProtect until a complete audited design and recovery test exists. |
| Region editing | External infrastructure / integration | Keep specialist tools external unless a narrowly scoped native feature is justified. |

## 11. Player utilities and server services

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Homes / warps | Partially implemented | Property home and public-visit destinations have safe loaded-chunk/world-border/hazard checks; general multi-home/warp catalogue remains. |
| Teleport requests | Implemented in source (verification open) | Consent-based requests have expiry, cooldown, capacity, combat-tag and safe-destination checks; requests are intentionally ephemeral and clear on disconnect. |
| Kits | Planned | Cooldowns, permission, item identity and delivery recovery. |
| Messaging / ignore | Planned | No complete private-message/friend-block player workflow was confirmed in this audit; check existing command routes before adding one. |
| Mail / notifications | Partially implemented | Durable text inbox, message read-state, marketplace item parcels and delivery receipts exist; general offline item/currency parcels and notification preferences remain. |
| Holograms / displays | Deferred / decision required | Native displays only if scope is justified; avoid conflicts with specialist display plugins. |
| Placeholder bridge | Partially implemented | Internal native Platinum placeholder resolver exists; optional external PlaceholderAPI adapter and full placeholder catalogue remain. |

## 12. Administration, moderation and operations

| Feature | Status | Scope / acceptance direction |
|---|---|---|
| Event Director admin UI | Partially implemented | Staff commands support preview/schedule/start/pause/resume/cancel and the Nether Star page exposes the master toggle; a full in-menu event editor remains. |
| Boss/elite management | Planned | Spawn templates, inspect, despawn, loot preview and permissions. |
| Player inspection | Planned | Profile, progression, inventory identity and history with privacy/audit controls. |
| Economy investigation | Partially implemented | Staff analytics and read-only reconciliation/transaction signals exist; searchable ledger casework and audited reversal/refund workflow remain. |
| Shop/auction moderation | Planned | Remove listing, freeze settlement, refund and audit. |
| Item recovery | Planned | Admin recovery workflow with source, owner, reason and duplicate prevention. |
| Reports / staff inbox | Partially implemented | Player reports, paged review, resolution and moderation history exist; assignment/notes workflow and full runtime acceptance remain. |
| Punishments / appeals | Deferred / integration | Define moderation scope; mature external moderation/permissions may remain specialist infrastructure. |
| World/event configuration | Planned | Validated presets, previews, bounded regions and safe rollback. |
| Performance dashboard | Planned | Tick/task/entity budgets, queue sizes, module health and warnings. |
| Config editor | Planned | Read/validate/preview/reset with permission and audit; no unsafe live reload. |
| Staff action audit | Partially implemented | Sensitive moderation/config/economy actions use audit foundations; complete action coverage and review UI remain. |
| Backup/restore tooling | External infrastructure / integration | Use host/server backup capability; document and rehearse restore. |

## 13. Release and verification backlog

- Restore a functioning CI runner and obtain a clean Gradle build/test/package.
- Compile and test all source-only movement, mob, HUD, survival and transaction changes.
- Maintain automated unit tests for pure logic and integration/acceptance tests for player journeys.
- Test fresh install, upgrade, restart, corrupt data, disk/write failure, shutdown and rollback.
- Test one Java and one Bedrock client on the actual supported proxy path.
- Verify menus, permissions, accessibility, platform fallbacks and all transaction failure cases.
- Measure server tick impact under bounded high-entity/event load.
- Keep a verified compatibility matrix for Paper, Java, Minecraft, Geyser, Floodgate and Bedrock versions.
- Produce a JAR only from a successful CI build; never use placeholder artifacts.
- Owner approval remains required for private handover, public release and any live deployment.

## Suggested implementation dependency order

1. Stabilise profiles, module readiness, item identity, transaction journal, UI coordinator and platform capability services.
2. Finish current player-facing systems and menu audit; complete economy/shop and trading safety.
3. Build shared objective engine, Activity Board and complete character progression.
4. Build Encounter Director and event framework; then elites, bosses, hordes, supply drops and event rewards.
5. Expand survival environment systems, including carefully reversible drought/flood simulations.
6. Add professions, quests, exploration, dungeons and arenas.
7. Add parties, guilds, claims, player shops, auction house and mailbox on top of safe shared services.
8. Add pets, mounts, advanced crafting/gathering and wider utilities.
9. Complete admin operations, cross-platform polish, performance and release acceptance.

This ordering is a dependency guide, not permission to skip verification or enable unfinished systems. Every vertical slice must be reviewed before it becomes player-accessible.


## 13. Additional completeness review — 2026-11-10

The following areas were identified in the pre-Batch-4 review and are now explicit requirements in the reconfigured Batch 4–8 plan. They expand the design catalogue; they are not implemented merely by being listed here.

### Player onboarding and hub
- First-join tutorial and starter journey.
- Searchable in-game handbook/help index, discoverable menus and contextual explanations.
- Configurable central spawn point, new-player routing and return-to-spawn shortcut.
- Native spawn village blueprint with plaza/fountain, welcome/tutorial building, merchant street, blacksmith, adventurers' guild, notice board, travel points and future stable/garage area.
- Hub safe-zone rules, NPC interaction contracts, navigation markers and event announcements.
- Staff preview, bounded build/repair, region validation, backup and restoration before any block placement.

### Spawn/world editing safety contract
PlatinumBridge can manipulate blocks through the Paper world API; it does not need WorldEdit to place its own first-party structures. The spawn-village system must nevertheless be treated as a high-impact world mutation:
- Use a versioned first-party structure blueprint/palette with relative coordinates and explicit block data; do not copy third-party schematics/assets without licence review.
- Resolve a configured world and anchor coordinates; validate world, height, loaded chunks, border, region protection and a bounded build footprint before preview or placement.
- Default to a new/empty designated hub footprint or an explicit admin-selected location. Never silently flatten terrain or overwrite existing player builds.
- Preview the footprint and planned block changes, then require an authorised staff confirmation. Generation must be idempotent and recognise its own placed blocks.
- Apply a configurable small block budget per server tick; never perform a huge synchronous paste or load chunks just to build.
- Record original block states and the structure version/ownership marker. Provide pause, cancel, repair and rollback; restore only blocks still matching the plugin's last-applied state.
- Respect claims/protection plugins through optional adapters where available; fail closed if protection status is unknown in a protected/claimed area.
- Handle containers, inventories, signs, redstone, tile-state data, fluids, lighting, physics and neighbouring blocks deliberately; avoid unsafe generic block copying.
- Keep spawn building and spawn routing independently configurable. A missing/disabled structure must not prevent normal plugin startup.
- Provide a dry-run/preview and a staging-world acceptance checklist before any production use.

### Economy and marketplace additions
- Player-owned shops/stalls, auction house with search/filters, bid/buy-now policy, listing expiry and settlement recovery.
- Durable mailbox/item delivery, player payments/transfers, transaction receipts/history, bank/savings only if economy balance supports it.
- Currency creation/destruction dashboards, suspicious transaction/price detection, anti-inflation sinks and staff reconciliation.
- Offline-safe purchase delivery and recovery.

### Combat, crafting and professions additions
- Weapon mastery only for approved weapons; armour sets/roles, durability/repair, enchantment progression and status/element interactions.
- Boss phases, telegraphed attacks, elite templates, encounter contribution and safe loot claims.
- Gathering specialisations, bounded vein mining/tree felling, resource refinement and specialist stations.
- Profession framework with initial blacksmith, engineer, chef, alchemist, hunter, farmer, miner, fisher, merchant and explorer paths.

### Community, challenge and progression additions
- Parties, friends, guild ranks/progression, guild bank/storage, guild challenges and shared events.
- Daily, weekly and monthly challenge rotation; achievement points, hidden achievements, titles, profile badges and cosmetic rewards.
- Player reputation, mail, reports, moderation/appeals and staff activity history.
- Homes, plots, furniture, visitor permissions, storage upgrades and guild properties.

### World, creature and vehicle additions
- Instanced dungeons, group matchmaking/entry rules, arena waves, treasure maps, archaeology, landmark discovery and exploration completion.
- Dynamic invasions, travelling merchants, meteor events and world bosses with bounded spawn/terrain effects.
- Creature temperament, loyalty/bonding, genetics, breeding, competitions and tactical battles.
- Vehicle garages, land-first vehicle progression, fuel/battery, durability, repair, passengers, storage, upgrades, customisation and racing.
- Ecology/habitats, migration, seasons and resource regeneration with bounded entity/world simulation.

### Operations and security additions
- Backup scheduling and restore rehearsal; profile, transaction and world-structure recovery.
- Player reports, moderation history, rollback/inspection tools, anti-exploit/dupe detection and staff audit.
- Performance/lag monitoring, entity/chunk budgets, maintenance mode and safe config backup.
- These tools complement, rather than prematurely replace, specialist protection/rollback infrastructure.

All additions are assigned to the reconfigured batches in [Master Roadmap](../ROADMAP.md). External integrations remain optional; the standalone plugin must continue operating if an adapter is unavailable.

### Spawn Village Developer Editor — explicit requirement

The Batch 6 spawn-village scope must include a dedicated Nether Star Developer Centre editor with an explicit **Edit Mode** toggle and **Save Changes** action. Required workflow and safeguards:

- Developer with the dedicated `developer.spawn.edit` capability opens the editor and explicitly enables Edit Mode; ordinary players and moderators cannot enter it by default.
- While Edit Mode is active, the editor clearly displays the selected world, village footprint, blueprint version and unsaved-change state. The editing area is bounded to the approved spawn-village region.
- Developers may customise blocks and approved structure details in that region using normal in-world building interactions; the plugin tracks changes against the current saved blueprint and records the editor identity.
- **Save Changes** validates the footprint, creates a versioned blueprint snapshot and backup, and only then marks the changes saved. It must not silently paste/rebuild the village or overwrite unrelated world blocks.
- Provide **Undo**, **Redo**, **Preview**, **Discard Unsaved Changes**, **Exit Edit Mode**, **Restore Previous Version** and **Repair From Saved Blueprint** controls where safe and supported.
- Saving blueprint data and applying/rebuilding the blueprint in the world are separate operations. Any rebuild/restore requires a preview and explicit confirmation, a bounded per-tick block budget, protection checks and safe rollback.
- Edit Mode automatically ends on logout, permission revocation, world change, timeout or plugin shutdown; unsaved changes are clearly warned about and are not silently committed.
- Every save/restore/discard action is audited. The feature is independently configurable and remains unavailable if the designated region or protection status cannot be validated.

### Staff roles and moderator workflow — explicit design direction

The community/admin roadmap must provide a least-privilege staff role between player and administrator. A moderator may handle player reports, chat/player conduct, warnings, mutes, kicks and time-limited bans where authorised; review evidence and staff history; and help host approved community events. Moderators do not automatically receive owner, operator, console, file, economy-edit, configuration, world-backup/restore or Developer Centre permissions. Spawn-village editing remains a dedicated developer capability. All staff actions are permission-checked, reason-recorded and audited; sensitive/permanent actions can require senior review. Roles are configurable and revocable, and staff activity is visible to the owner.


## Batch 5 source implementation note — 2026-11-10

Combat/equipment/crafting/gathering/profession foundations have now been added to `feature/standalone-core`: combat tagging and safe-zone PvP rules, neutral-by-default elemental affinities, optional matching armour bonuses, Platinum Sword Fighting mastery, boss rank/phase/telegraph/contribution/bonus-loot foundations, bounded optional vein mining/tree felling, and eleven profile-backed professions surfaced in the Nether Star Skills UI. A separate permission-gated Admin & Developer Nether Star page exposes the new feature toggles and logout policy.

This updates the source status only. Safe-zone coordinates are not populated; armour bonuses, chain gathering and boss-rank generation remain disabled; boss loot tables are empty; elemental modifiers remain neutral. Existing Forge upgrades, vanilla repair and enchanting skill hooks are reused rather than creating an unapproved weapon catalogue. The committed tests are unexecuted and Paper staging acceptance remains outstanding.


## Batch 6 implementation checkpoint — 2026-11-10

Implemented foundations on `feature/standalone-core`: developer-only versioned spawn editing and recovery, configured safe spawn routing, player handbook/onboarding, starter quests and UTC daily/weekly/monthly challenges, achievements, friends/parties/guild ranks and XP, private mail/reports, the least-privilege Platinum Moderator role and sanctions, chunk property claims/trust/homes/furniture, and spawn/property overlap protection.

Still open within the broader community/progression requirement: guild bank/storage; title unlocks/selections, profile badges and cosmetic rewards; expanded property upgrades and end-to-end GUI/runtime acceptance. Guild bank remains blocked by a design dependency, not a runner: EconomyService needs a durable atomic two-account transfer before a shared balance can be safe. Shared daily/weekly guild challenges are now implemented; chunk properties support owner-controlled public home visits (default off) without granting visitor build access. The `platinum.moderator` parent role now grants only its explicit child permissions for report review, reason-recorded warnings, persistent timed mutes, kicks and Paper profile temporary bans, plus unmute/unban for sanctions created by this system. Moderators can now select targets and actions in the Nether Star GUI and enter reasons privately in chat; `/platinum moderate` remains a staff shortcut. Moderators cannot sanction operators, administrators or developers; administrator capability is the explicit override.

The spawn editor deliberately supports ordinary non-tile blocks only. Blueprint save never changes the world; confirmed apply fills air only, skips occupied blocks, invokes build-protection events and is bounded per tick. Tile entities, redstone/interactive block state and arbitrary structure data are not part of this editor's supported snapshot format.


## Source continuation addendum — 2026-11-15

The following source-level increments supersede earlier gap notes where they conflict, but do not change the verification or release status:

- **Companions:** Nether Star routing opens the full catalogue; owner-verified recruitment is available through the explicit command; stable/retrieve, rename, stance, attack and defeated-companion recovery exist in source. The catalogue now has a profile-verified claim action for eligible achievements, quests, events and biome discoveries. Trusted rescue encounter initiation/completion is present as a service boundary but still lacks a connected player-facing encounter adapter. The companion feature remains disabled by default and all changes are unverified.
- **Bestiary and Exploration:** dedicated journal pages are present and reachable from the Adventure hub. Their menu descriptions now reflect the implemented destinations.
- **Character builds:** the derived stat provider now has an opt-in PvE combat adapter. Outgoing damage is capped at 1.15x and mob damage reduction at 10%; PvP and the Ender Dragon, Wither, Warden and Elder Guardian are excluded. The feature gate defaults off. Pure policy regression tests are authored but not run.
- **Verification:** the user explicitly deferred all tests, Gradle builds, GitHub Actions and JAR creation until later. Nothing in this addendum is build- or runtime-verified; no live server, player data, deployment, merge or release was changed.


## Further player-facing source continuation — 2026-11-15

- **World Activities:** the Adventure menu now opens a dedicated Wildlife Survey page with current target, saved player progress, completion state and remaining duration (or next-survey wait). The activity engine and rewards are unchanged.
- **Companion NPC rescue:** begin/claim actions are registered for wolf, cat, horse and parrot and remain gated by the Population companion feature plus Adventure/Pets configuration and the completed Village Protector quest. The interaction opens a 15-minute claim window; it does not spawn a separate physical rescue encounter. This distinction is now explicit in code and player messaging.
- **Verification remains deferred:** the user instructed that no tests, Gradle builds, GitHub Actions or JARs be run until later. The newly added rescue-action registration test is source-only and unexecuted.


- **Mob difficulty presets:** the Nether Star/admin settings help text previously claimed preset modifiers were not implemented. Source review confirmed bounded preset composition is already wired into first-time hostile mob profiling alongside rank, level and configured context factors. The menu text now accurately describes its one-time application and that vanilla world difficulty is untouched.


- **Mob level source controls:** the staff Distance and Depth toggles now gate the corresponding distance/depth contributions to first-time mob level calculation; disabled sources no longer affect level. Level-scaling remains independently gated and bounded.


- **Vehicle checkpoint racing:** Adventure & Vehicles now exposes a gated player page with saved completed-race count, personal best, course marker order and owned-minecart instructions. Course setup and race mechanics remain operator-configured and unchanged.


- **Companion rescue route correction:** the existing trusted rescue claim service is now confirmed connected to Friendly Living Population NPC interactions. The companion catalogue now describes the real route: complete the Village Protector quest, then use a friendly inhabitant's Begin Rescue / Claim Rescue actions. This creates a 15-minute claim window, not a spawned physical rescue scene.


- **Companion rescue UX:** Friendly NPC service menus now show Begin Rescue only after Village Protector completion and when the family is not owned and no matching rescue window is active; Claim Rescue appears only while the exact owner-bound 15-minute window remains valid. Click handlers continue to recheck eligibility.

The racing page now also shows configured marker materials and the player's current race stage/elapsed time when a race is in progress.

Character-build combat bonuses now explicitly exclude Platinum entities carrying the persisted `boss` rank as well as the four named vanilla boss types.


- **Character-build stamina:** the derived stamina capacity now feeds the existing Survival stamina owner when the dedicated character-build gameplay gate is enabled. Capacity is bounded 100–200 and percentage-preserving when build changes; sprint drain, action costs and recovery use the same cap. Disabled/unavailable build gameplay retains 100. Regression test source is committed but unexecuted.

The Survival menu and sidebar now both render stamina as a percentage of the active capacity rather than treating raw points as a percentage.

The Companion catalogue now reflects the actual Population interaction/companion and Adventure/Pets gates before marking NPC rescue available; disabled server profiles see a disabled status instead of a misleading route.
