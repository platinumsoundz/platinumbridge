# PlatinumBridge V2 — Universal Modular Platform Master Plan

**Decision date:** 2026-11-12  
**Version:** V2 — Owner-approved product direction  
**Repository:** platinumsoundz/PlatinumBridge  
**Active branch:** work/batch-14-and-source-backlog-2026-11-12  
**Baseline branch head:** f564486fb6d96e4fdb195b83f73b1e13a5fbd8ab  
**Document status:** Accepted direction and planning baseline; implementation status must be proven separately.

## 1. V2 product decision

The Owner has approved the universal-platform direction in this document. PlatinumBridge is to become one comprehensive, modular, standalone Minecraft Paper gameplay platform: one plugin, one coherent set of shared services, and a large catalogue of independently configurable gameplay and administration modules.

The aim is to consolidate the useful capabilities normally spread across many overlapping gameplay plugins, while retaining specialist infrastructure and administration tools where rebuilding them would be wasteful or unsafe. Server owners and developers must be able to choose a complete server experience or switch off individual modules and features without breaking unrelated systems.

This is a long-term product direction, not a claim that every listed feature is already implemented or that every feature must ship in the first release. New ideas can be added through the same register and extension architecture without redesigning the core.

### Explicit scope decisions

1. **Universal Minecraft plugin:** build for multiple server styles, not only Platinum Survival.
2. **One plugin delivery:** keep one primary plugin JAR with internally separated modules and shared services wherever practical.
3. **Independent controls:** support global, module, feature, world, region, player, permission, server-profile and integration-level controls where relevant.
4. **Self-contained first:** prefer native PlatinumBridge gameplay systems. Use adapters for optional specialist integrations and content packs for authored content.
5. **No forced server style:** support Survival, SMP, RPG/MMO, town/nation, factions, hardcore/seasonal, prison, skyblock/OneBlock, minigame and custom configurations through profiles and module selection.
6. **The 5 Sleeves is on hold:** exclude all 5 Sleeves-specific mechanics, story, equipment, lore and server-profile requirements from this universal roadmap. Preserve any existing prototype safely and isolated, but do not expand it as part of V2 unless the Owner reopens that separate project.
7. **No live-server action:** this roadmap does not authorise installation, restart, configuration changes, player-data migration or any other change on MineKeep or another live server.
8. **No automatic merges:** all V2 documentation and source work stays on the existing active branch. No merge or branch creation is part of this checkpoint.
9. **Build verification remains separate:** the current branch head has not been verified by a new build/test/runtime cycle. Do not describe source-only work as tested or release-ready.
10. **Lite/Pro is a future packaging decision:** plan for possible Lite (free) and Pro (paid) editions, but do not implement payment, licensing, feature locks or edition restrictions until the Owner separately approves the commercial model. Core survival and essential RPG foundations should not be paywalled.

## 2. Product principles

- **One source of truth:** one profile, progression, economy, item identity, objective/quest, encounter, party, permissions/capability, world-access and interface model.
- **Modular by design:** a disabled module must not register unnecessary listeners, commands, repeating tasks, menus, storage or background work.
- **Dependency-aware:** before a module or feature is disabled, show what depends on it. Block unsafe changes or offer a clear degraded mode.
- **Useful when partially configured:** server presets should provide coherent starting points, while every important feature remains individually adjustable.
- **Safe by default:** permissions, region checks, world checks, cooldowns, transaction integrity, anti-exploit limits and recovery are part of feature design—not later add-ons.
- **Player-friendly:** Nether Star control centre remains the primary player GUI, with optional NPC, sign, command and other access routes. Do not force every player to use menus or NPCs.
- **Java and Bedrock aware:** keep one authoritative server-side gameplay model, with platform-appropriate controls and presentation. Never claim an interaction works on Bedrock until tested.
- **Performance bounded:** entity, chunk, task, database, storage, menu and event work must have explicit limits and diagnostics.
- **Extendable:** new content should be addable through APIs, definitions and content packs rather than hard-coded into unrelated systems.
- **No unnecessary duplication:** one shared service should power related features. For example, one teleport pipeline serves homes, warps, biome travel, party travel and events.
- **Honest status:** a class, menu, config key or document is not proof of a complete feature.

## 3. Supported server profiles

Profiles are starting configurations, not separate codebases. A server may combine them or build a custom profile.

- Survival / enhanced survival
- SMP / community survival
- RPG / action RPG
- MMO / persistent world
- Towns and nations
- Factions / guild territory
- Hardcore / seasonal survival
- Prison
- Skyblock
- OneBlock
- Creative plots / building
- Minigames and arenas
- KitPvP / duels
- BedWars / SkyWars / Survival Games
- Parkour / racing / challenge server
- Custom hybrid

Each profile selects modules, features, defaults, menu layout, spawn flow, world rules, permissions and progression. It must not silently enable unfinished features.

## 4. Universal feature catalogue

The catalogue below captures the approved brainstorm. Each entry still requires a source audit, implementation decision, dependencies, configuration scope, permissions, acceptance criteria and status evidence. Use the companion V2 phases/batches plan for delivery order and the Minecraft Loop Reuse Register for vanilla content opportunities.

### A. Core platform and shared foundations

- Module lifecycle, dependency graph, readiness states, failure isolation, startup/shutdown ordering and emergency disable.
- Shared player identity, UUID profiles, profile privacy, player settings, session state and cross-server identity hooks.
- Versioned data schemas, migrations, atomic writes, bounded files, backups, corruption recovery, restart recovery and import/export.
- Unified permission/capability service, role boundaries, per-world/region/player permissions and optional permission-provider adapters.
- Unified configuration validation, defaults, migration, presets, hot-reload safety and configuration diagnostics.
- Shared event bus, service registry, API contracts, placeholder system, audit trail and developer diagnostics.
- One authoritative economy/transaction engine, item identity registry, content registry, objective engine, encounter director, party service, teleport pipeline and UI/HUD coordinator.
- Module and feature dependency viewer; readiness reasons; health dashboard; configuration diff and safe rollback.
- Server profile presets and first-run setup wizard.
- Feature status states: planned, disabled, unavailable, blocked, failed, implemented-unverified, build-verified, runtime-verified, feature-verified and release-ready.

### B. Character, RPG and progression

- Character level, XP curves, level caps, soft caps, prestige and rebirth.
- Attributes such as strength, dexterity, intelligence, vitality, luck, wisdom, charisma and endurance.
- Attribute points, automatic growth, derived stats, stat caps and diminishing returns.
- Skill points, branching skill trees, prerequisites, unlock paths, active/passive abilities, respec and saved build presets.
- Classes, subclasses, specialisations, prestige classes and optional multiclass systems.
- Ranks, reputation, fame, titles, biographies and public/private character profiles.
- Character appearance and cosmetic identity systems.
- Weapon, armour, tool and profession mastery.
- Rested XP, catch-up progression, party bonuses and anti-boosting rules.
- Daily, weekly, seasonal and lifetime progression; global progression campaigns.
- Leaderboards and privacy-aware profile comparisons.
- Build loadouts, saved character presets and progression history.

### C. Combat, abilities and magic

- Melee styles, weapon proficiency, combos, critical hits, weak points, finishers and kill streaks.
- Blocking, parrying, dodging, counters, stamina costs and configurable movement/combat interactions.
- Ranged weapons, bows, crossbows, throwables and projectile rules.
- Magic/spell systems, wands, spellbooks, mana as an optional distinct resource, targeting and spell progression.
- Elemental and damage types, resistances, vulnerabilities, status effects, buffs and debuffs.
- Active abilities, passives, ultimates, transformations, summons, area effects and cooldown queues.
- Ability costs, cooldowns, target rules, region checks, cancellation, feedback and input mapping.
- PvP arenas, duels, tournaments, ranked matches, ratings, matchmaking and leaderboards.
- PvP protection, combat tagging, logout rules, command restrictions, safe zones, friendly-fire controls and combat logging.
- Damage attribution, assists, contribution scoring, death effects and reward rules.
- Training dummies, target ranges, damage meters, practice arenas and optional combat replays.
- Avoid creating multiple competing resource bars; shared stamina should be reused where appropriate. Add mana only when it serves a distinct gameplay purpose.

### D. Equipment, weapons, items and crafting

- One canonical item/content identity system shared by shops, crafting, loot, trading, mastery, upgrades and collections.
- Item rarity, tiers, random stats, prefixes, suffixes, item levels and identification/appraisal.
- Custom weapons, armour, tools, accessories and specialist equipment definitions.
- Enchantments, custom enchantments, gems, sockets, reforging, rerolling and evolution.
- Durability, repair, salvage, recycling, binding, soulbound and trade restrictions.
- Set bonuses, equipment mastery, loadouts and transmog/cosmetic appearance.
- Consumables, potions, food, utility items and configurable item effects.
- Recipe discovery, recipe books, crafting quality, critical success/failure, crafting queues and specialist stations.
- Item collections, lore, inspection, provenance and transaction history.
- Item conservation and idempotent delivery/consumption for every transaction.

### E. Professions, jobs and gathering

- Mining, woodcutting, foraging, farming, fishing, hunting, excavation, archaeology, herbalism and taming.
- Blacksmithing, cooking, alchemy, enchanting, engineering and additional configurable crafts.
- Vein mining and tree felling with protection checks, tool durability, limits and anti-exploit rules.
- Custom ore/resource nodes, rare resources, tool progression and region-based resource tables.
- Resource regeneration and living resource regions: harvesting depletes a bounded resource pool; the region recovers over time or through events.
- Crop quality, seasons, animal breeding, livestock and farm progression.
- Fishing species, bait, rods, tournaments, treasure and collection completion.
- Profession contracts, work orders, daily tasks, crafting orders and delivery jobs.
- Crafting stations, automated processing and optional generators/spawners.
- Profession XP, leaderboards, achievements and anti-farming income controls.
- Weather, season and event modifiers for resource availability.

### F. Survival and environment

- Optional thirst, stamina, body temperature, fatigue, injuries, illness, infection, poison and recovery.
- Medical supplies, first aid, treatment recipes, treatment stations and injury-specific care.
- Shelter quality, insulation, wetness, drying, heat/cold exposure and protective clothing.
- Water contamination, purification, food freshness, spoilage, cooking and nutrition.
- Sleep, rest, fatigue and recovery.
- Heatwaves, blizzards, droughts, toxic fog, acid rain, floods, storms and configurable environmental disasters.
- Optional oxygen, underwater pressure, radiation or other hazardous-zone systems.
- Camps, tents, sleeping bags, portable shelters and survival equipment.
- Seasons, crop/weather interactions and world-specific difficulty.
- Hardcore/permadeath options, death penalties, graves, lost-item recovery and death history.
- Every mechanic independently configurable so a server can retain vanilla hunger while disabling thirst, injuries or temperature.

### G. Mobs, creatures, bosses and ecology

- Mob levels, health/damage scaling, biome/world-specific variants and difficulty profiles.
- Elite/champion mobs, minibosses, world bosses and multi-phase boss encounters.
- Boss telegraphs, enrage, special attacks, contribution, target rules, cleanup and recovery.
- Custom mob definitions, equipment, abilities, spawn conditions, schedules, limits and drop tables.
- Factions, hostility, territory, patrols and reputation.
- Breeding, domestication, taming, capture and creature progression.
- Bestiary, discovery journal, bounties, hunting contracts and creature collections.
- Dynamic populations, ecological rules and living world behaviour.
- Rewards may be personal, shared, party-based or contribution-based with duplicate-safe claims.
- World reputation may improve or worsen based on hunting, protecting or assisting creature factions and settlements.

### H. Quests, story and NPCs

- Main, side, daily, weekly, repeatable, seasonal and hidden quests.
- Kill, collection, exploration, crafting, delivery, timed, escort, defence, puzzle and multi-stage objectives.
- Branching dialogue, choices, consequences, prerequisites, quest chains and player history.
- Quest sharing, party objectives, journals, trackers, rewards and reusable templates.
- NPC services, shops, schedules, routines, patrols, guards, dialogue, markers, faction reputation and trading routes.
- NPC interaction behaviours and movement should be configurable and bounded.
- NPCs at spawn can link to PlatinumBridge menus, but must be optional and replaceable.
- Example NPC roles: adventurer (character/skills), blacksmith (mastery/forge), merchant (shop), auctioneer (auction house), banker (wallet/treasury), stable master (companions/mounts), cartographer (exploration/travel), quest master (journal), healer (medical/survival), guild representative (guild/party), event master (events/arenas/dungeons), guide (tutorial/help) and settings assistant.
- Admins choose NPC appearance, name, location, dialogue, menu action, permission and availability.
- Alternative entry points include Nether Star menus, commands, signs, buttons, physical buildings and other configured interactions.
- No single NPC plugin should be mandatory; native NPC support or a verified optional adapter can be selected after architecture review.

### I. World exploration and travel

- Homes, public/private warps, spawn points, TPA, TPA-here, requests, /back and death-return options.
- Request privacy, block/ignore, pending-request limits, clickable accept/deny messages and request expiry.
- Random teleport with safe landing, cached candidate points, async chunk-aware planning, biome/block filters and world-border checks.
- Biome/region discovery, landmarks, points of interest, maps, player waypoints, route guidance and exploration journal.
- Group/party teleport, guild hubs, event travel, portals, travel passes and dimension gateways.
- Configurable costs, cooldowns, warmups, safe landing, cancellation and destination revalidation.
- Per-world spawn/respawn, inventory/progression policies and world-specific access.
- Nether, End and other dimension progression/access rules.
- **Platinum Wayfinder:** visiting a biome/region records discovery; the player may separately unlock it as a return destination; travelling back can cost earned in-game currency. Remote/dangerous locations can cost more. Quests, ranks, items or exploration milestones may unlock destinations. Nether and End destinations have their own progression and safety rules. Party discounts, event destinations, guild hubs and travel passes are optional.
- Teleports must not bypass progression, claims/protection, world borders, region restrictions or dimension access. One shared teleport pipeline handles all PlatinumBridge travel, with cancellation, refund and audit rules.

### J. Dungeons, instances, arenas and challenges

- Public, private and instanced dungeons; authored and procedural layouts; rooms, objectives and boss stages.
- Solo/co-op matchmaking, party entry, difficulty, keys, entry requirements and time limits.
- Checkpoints, revival, failure handling, disconnect/restart recovery and completion rewards.
- Modifiers, random layouts, weekly rotations, endless modes and challenge tiers.
- Wave arenas, mob arenas, PvP arenas and tournaments.
- Parkour, races, vehicle courses, archery, fishing, treasure hunts, scavenger hunts, puzzles, escape rooms and survival challenges.
- Player-created challenges with moderation, validation and reward limits.

### K. Economy, shops, markets and trading

- Wallets, balances, multiple currencies, banks, deposits, withdrawals and transaction receipts.
- Guild treasury, taxes, fees, upkeep, sinks and economic controls.
- NPC shops, player shops, physical stalls, shop rental/ownership and configurable catalogues.
- Auction house with buy-now, bidding, buy/sell orders and escrow.
- Player-to-player item/currency trading with confirmation, escrow, duplicate protection and restart recovery.
- Mail, parcels, offline delivery and claim/retrieval workflows.
- Stock, restocking, supply/demand and dynamic pricing.
- Merchant reputation, black markets, collectors, rotating offers, discounts and rank-based pricing.
- Trading history, receipts, leaderboards, analytics, anti-inflation and staff investigations.
- Regional economy: town-, biome- or dimension-specific demand and prices; resources valuable in one region may be worth more elsewhere.
- All currency and item movements must be journalled, idempotent, recoverable and auditable.

### L. Social, community, guilds and factions

- Friends, blocking, private messages, chat channels and configurable chat presentation.
- Parties, invitations, leadership, roles, party chat, group XP/loot policies and durable recovery.
- Guilds/clans with roles, permissions, banks, storage, progression, reputation, quests and challenges.
- Guild territories, wars, alliances and diplomacy.
- Towns/nations with claims, elections, taxes, upkeep, shared projects and reputation.
- Shared homes, bases, public profiles, achievements, titles, showcases and configurable visibility.
- Reputation, reviews, recruitment and community noticeboards.
- Reports, appeals, moderation history and case handling.
- Community events, announcements, mail, polls, voting, suggestions and feedback.
- Optional Discord/webhook integration; core gameplay must work without it.

### M. Land, building and protection

- Claims, subdivisions, trust, guest permissions and role inheritance.
- Town/guild claims, public/private regions, flags and region-specific feature controls.
- Block, container, entity, vehicle, furniture and interaction protection.
- Explosion, fire, fluid, piston, PvP, mob-spawn and build permissions.
- Region rent/purchase, claim taxes/upkeep, plot worlds and creative zones.
- Schematic/template placement only with bounded previews, permission checks, confirmation and rollback.
- Spawn protection, region visualisation and claim expiry/abandonment.
- Anti-grief logs, block/container history, rollback/restore and staff inspection.
- Keep specialist protection adapters possible; do not fight or silently override an existing protection provider.

### N. Spawn, onboarding and server setup

- First-run wizard selects server mode and creates a safe starter configuration.
- Spawn modes: starter village, custom-built spawn, or natural survival start. They can be combined across worlds or customised.
- First-join and respawn destinations, world-specific spawns and safe-spawn validation.
- Starter village templates/buildings, NPCs, portals, selector, rules/info, tutorial route, welcome flow and starter kits.
- NPC/menu access to character, skills, shops, economy, quests, travel, events, guilds and settings.
- Starter quests, onboarding milestones, new-player protection and returning-player guidance.
- Configurable spawn footprints, protection regions, menu access points and tutorial tracking.
- Physical buildings, signs and NPCs are optional; Nether Star menu and commands remain alternatives.
- Setup wizard must identify missing world/configuration prerequisites and explain what it will change before applying anything.

### O. Events and changing world state

- Blood Moons, hordes, invasions, supply drops, meteors, droughts, floods and weather hazards.
- World bosses, dungeon openings, treasure events and timed region unlocks.
- Double XP, profession bonuses, economy events and seasonal festivals.
- PvP tournaments, guild wars, community challenges and server-wide goals.
- Schedules, manual triggers, announcements, participation, contribution scoring, rewards, cancellation and recovery.
- Temporary world-state changes can alter mob populations, merchant prices, resource availability, weather, NPC schedules and regional danger without permanently changing terrain.
- Events must be safe to cancel, restart and recover; reward claims must be idempotent.

### P. Interface, presentation and accessibility

- Nether Star main control centre, searchable/paginated menus and consistent navigation.
- Alternative access via NPCs, signs, commands and physical interaction points.
- HUD, sidebar, boss bars, action bar, tab list, nameplates, holograms, notifications and progress displays.
- Icons, themes, menu layouts, sounds, particles, titles, subtitles and cooldown indicators.
- Player-specific visibility and effect settings; reduced effects and accessibility options.
- Interface profiles such as Compact, Classic, RPG, Minimal and Accessibility.
- Localization, formatting controls and Java/Bedrock-compatible fallbacks.
- UI ownership/priority coordinator to prevent competing modules overwriting the same display channel.
- Every menu action needs readiness feedback, permissions, empty states, back/close behaviour and item-conservation checks.

### Q. Administration, security and operations

- Admin/developer panels, role/capability controls and module/feature controls.
- Staff mode, vanish, freeze, teleport, inspection and player support tools.
- Moderation, punishments, reports, appeals, evidence and case history.
- Player/inventory/ender-chest inspection with explicit permission and audit.
- Anti-exploit, duplication, bot and connection-abuse protections; optional specialist anti-cheat adapters.
- Transaction audit, block/container history, player rollback and staff investigations.
- Automated backups, restore previews, recovery tests, config backup and migration tools.
- Performance monitoring for ticks, entities, chunks, tasks, memory, disk and database/storage.
- Compatibility diagnostics, dependency viewer, health dashboard and failure alerts.
- Emergency feature shutdown and maintenance mode.
- Safe reload only where the module explicitly supports it; otherwise require restart with a clear explanation.
- Do not claim native anti-cheat or full CoreProtect parity unless the feature has been deliberately implemented and verified.

### R. Developer tools, APIs and integrations

- Public, versioned Java API with stable service contracts and documented events.
- Extension/add-on module framework with lifecycle, dependency declarations and permissions.
- Custom menu actions, NPC actions, items, recipes, quests, objectives, mobs, loot tables, skills, abilities, regions and events.
- Economy, permissions, placeholders, protection, NPC and proxy adapters.
- Content packs using validated YAML/JSON definitions and optional platform assets.
- Content pack schemas, IDs, validation, dependency checks, versioning, import/export and rollback.
- Webhooks, Discord integrations, metrics and external service hooks.
- Developer diagnostics, dependency viewer, examples, templates and compatibility reports.
- Content pack authors should be able to add content without modifying PlatinumBridge core source.
- Optional integrations must be isolated; absence or failure must not break native core gameplay.

### S. World ownership, housing and settlement simulation

- Player properties, homes, islands, towns and guild headquarters.
- Settlement upgrades, functional buildings, resource management, population and NPC residents.
- Town reputation, territory income, public transport and community projects.
- Furniture, decorations, seating, emotes, mailboxes, noticeboards, player stalls and interactive signs.
- Housing interiors, cosmetic customisation, celebrations and fireworks.
- Player-created buildings/blueprints require bounded placement, permissions, rollback and protection integration.

### T. World generation and lifecycle

- Custom world presets and configurable generation profiles.
- Resource/mining worlds with scheduled resets and protected reset zones.
- World borders, scheduled regeneration, chunk pre-generation adapters and world-specific difficulty.
- Biome distribution, structure discovery and optional custom structure placement.
- Schematic event arenas, world import/export and world lifecycle management.
- Per-world inventories, progression, permissions and travel policy.
- Keep host-level world creation and heavy chunk operations bounded and optional; do not make server hosting tools mandatory parts of gameplay.

### U. Multiplayer and networked server support

- Server selector and multi-server player profile.
- Cross-server currency, friends, parties, guilds, permissions, leaderboards, events and messaging.
- Proxy integration, server transfer recovery and presence synchronisation.
- Cross-server punishment and audit records.
- Clear single-server fallback when no proxy/network provider exists.
- Shared data consistency, idempotency and offline operation rules.

### V. Retention, collections and long-term goals

- Daily login rewards, streaks, calendars, spins/wheels and rotating offers.
- Daily/weekly/seasonal challenges, battle-pass-style progression and milestones.
- Collections for mobs, fish, ores, items, recipes, relics, cosmetics, trophies and museum exhibits.
- Completion percentages, collection rewards, hidden achievements and discovery milestones.
- New-player protection, returning-player bonuses and configurable onboarding analytics.
- No manipulative or pay-to-win reward defaults; every reward source must be configurable and auditable.

### W. Server modes and minigame foundations

The platform should provide reusable foundations for Skyblock, Prison, OneBlock, Lifesteal, Factions, BedWars, SkyWars, KitPvP, Survival Games, Parkour, Creative plots and other modes.

Not every minigame needs to ship in the first release. The universal platform should make them possible through shared profiles, currencies, arenas, queues, parties, rewards, permissions, statistics, world management and content definitions.

## 5. Native, adapter and content-pack policy

Every capability must be assigned one implementation route:

- **Native:** PlatinumBridge owns and maintains the gameplay system.
- **Adapter:** PlatinumBridge connects to a specialist plugin/platform when present. The adapter is optional and isolated.
- **Content pack:** a developer or server owner adds definitions and assets without changing core code.
- **External infrastructure:** deliberately remains outside PlatinumBridge, such as hosting, proxy translation, payment processing or heavy world-editing tools.
- **Deferred:** useful idea requiring further design, evidence or approval.

Do not bundle third-party binaries or copy upstream source without verified provenance and licence rights. Do not require multiple overlapping gameplay plugins when a coherent native system is appropriate. Equally, do not rebuild specialist infrastructure merely to claim the plugin replaces everything.

## 6. Configuration contract

Where relevant, each feature must support:
- Global enable/disable.
- Module enable/disable.
- Feature-level enable/disable.
- Server profile defaults.
- World-specific overrides.
- Region-specific overrides.
- Player/rank/permission overrides.
- Integration/provider enable/disable.
- Limits, cooldowns, costs and performance budgets.
- Clear readiness and dependency explanations.
- Safe config validation, migration and rollback.

The configuration model must avoid a single giant unstructured file. Group settings by module and feature, provide documented defaults, and validate cross-feature dependencies.

## 7. Lite and Pro direction — undecided commercial design

Potential future model:
- Lite: valuable standalone foundation, core RPG/progression, survival, economy, basic NPCs/menus, essential admin and modular gameplay.
- Pro: advanced content authoring, more complex NPC behaviours, advanced event automation, deeper customisation, expanded analytics and professional server management.

This is a planning possibility only. Exact feature split, licensing, payment, entitlement verification and distribution are undecided. No feature locks, licensing code, payments or paid services are authorised by this plan. Essential survival and basic RPG should remain available without payment.

## 8. Feature definition of done

A feature is not complete because it has a class, menu icon, config key or documentation entry. Its record must include:
1. Unique feature ID and owning module/service.
2. Player/admin/developer user journey.
3. Source files and registration path.
4. Configuration and migration behaviour.
5. Permission/capability rules.
6. Dependencies and disabled/degraded behaviour.
7. Persistence, idempotency and recovery where state is involved.
8. World/region/player scope and safety checks.
9. Java/Bedrock capability assessment.
10. Performance limits and diagnostics.
11. Automated test coverage and manual acceptance steps.
12. Status evidence, known limitations and rollback notes.

## 9. Source-of-truth documents

- This document: approved product direction and full feature catalogue.
- V2 Phases and Batches: dependency-ordered delivery plan.
- V2 Minecraft Loop Reuse Register: vanilla gameplay loops and repeatable content opportunities.
- Existing Master Feature-Gap Register: source-aware gap evidence; reconcile it with this V2 direction.
- Existing Release Readiness: actual verification and release gates.
- Existing Decision Register: decisions and unresolved questions; V2 decisions supersede earlier conflicting future-scope notes.
- Existing implementation specifications and batch records: detailed technical/source evidence.

## 10. Scope boundary and change control

This V2 direction is broad and intentionally expandable. It does not mean every feature is to be implemented immediately. The phase/batch plan defines order; each batch still needs acceptance criteria and source evidence. Continue on the current active branch. Do not merge, release, deploy, install on MineKeep, alter live settings or migrate live data without separate explicit approval.

**Owner-approved V2 direction recorded 2026-11-12.**
