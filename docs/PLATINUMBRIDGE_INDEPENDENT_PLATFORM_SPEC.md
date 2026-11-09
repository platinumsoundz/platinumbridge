# PlatinumBridge — Independent Platform & In-Game Control Panel Specification

**Status:** Owner-approved product direction / planning specification  
**Prepared:** 2026-11-08  
**Repository:** `platinumsoundz/platinumbridge`  
**Planning branch:** `docs/platinumbridge-blueprint-2026-11-08`  
**Implementation status:** Design only; this document does not claim that the described systems have been implemented.

---

## 1. Product decision

PlatinumBridge is to become a **fully independent, all-in-one Minecraft Paper server platform**, delivered as one plugin JAR.

It will own the gameplay and server-management systems that are deliberately brought into scope: player profiles, permissions, economy, rewards, progression, skills, combat, items, gathering, entities, quests, worlds, protection, marketplace, interfaces, moderation and administration.

The one-JAR requirement applies to deployment, not to internal code structure. PlatinumBridge must remain internally modular, with clear boundaries, service contracts, configuration ownership and dependency rules. It must not become one giant unmaintainable class or package.

Paper/Minecraft, the Java runtime, MineKeep hosting, networking and client protocol support remain underlying infrastructure. PlatinumBridge does not attempt to replace the server platform or hosting provider.

### Product principles

1. **Full independence:** core gameplay features are implemented and owned by PlatinumBridge rather than requiring third-party gameplay plugins.
2. **One deployable JAR:** all native PlatinumBridge modules ship together.
3. **Modular internals:** each subsystem has explicit dependencies, lifecycle, services and configuration.
4. **In-game owner control:** routine administration and advanced game tuning should be possible through an in-game control panel.
5. **Easy-to-find variables:** settings and content definitions are organised by feature, clearly named, documented and validated.
6. **Data-driven content:** items, mobs, abilities, quests, jobs, rewards and events should be definable without writing Java where practical.
7. **Preserve before replacing:** audit existing source, mechanics, commands, data and behaviour before refactoring or retiring dependencies.
8. **Player-data safety:** UUID identity, versioned schemas, backups, migrations and tested restore procedures.
9. **Security and accountability:** least privilege, explicit confirmations, audit trails and safe limits for powerful controls.
10. **Performance:** no blocking database or file I/O on the server tick thread; bounded background work and module-level diagnostics.
11. **Human-controlled releases:** develop on branches, review changes and obtain owner approval before merges, live server changes or deployments.

## 2. In-game control panel — primary administration experience

The primary owner/admin experience will be an **in-game PlatinumBridge Control Panel**. A separate web editor is not required for the initial product direction. The design must work naturally with Minecraft inventory interfaces and chat input.

Suggested entry points:

- `/platinum` — open the main control panel.
- `/platinum help` — command help.
- `/platinum status` — system and module health.
- `/platinum modules` — module overview.
- `/platinum reload <module>` — reload only settings that are safe to reload.
- `/platinum diagnose` — diagnostics and configuration validation.

Commands must have permission checks and tab completion. The GUI is the main experience; commands remain useful for fast actions, console operation and diagnostics.

### 2.1 Two control modes

#### Admin Mode

Designed for routine server operations:

- Player lookup and profile overview.
- Player moderation and staff notes.
- Permissions and role management.
- Economy overview and transaction history.
- Shops, prices and marketplace controls.
- Rewards and event management.
- Quest and progression overview.
- World, region and claim administration.
- Module status and safe configuration reloads.
- Backups, audit logs and diagnostics.

#### Developer Mode

An advanced mode for the owner and explicitly authorised developers. It exposes detailed game variables and controlled player/game-state tools without requiring source-code edits.

Examples of editable values:

- Player cash/balance adjustments.
- Player XP and overall level.
- Individual skill levels and skill XP.
- Job levels and profession XP.
- Reward amounts and multipliers.
- Drop chances and loot weights.
- Mob health, damage, level scaling and spawn values.
- Item prices, rarity, stats and upgrade costs.
- Mining limits, mining rewards and gathering multipliers.
- Ability damage, duration, cooldown and resource cost.
- Quest objectives and reward definitions.
- Event durations, thresholds and reward schedules.
- Global progression rates and server economy tuning.

Developer Mode must distinguish **configuration changes** from **player-data operations**. Changing the default XP curve is a configuration edit. Giving one player 10,000 cash or setting their skill level is an audited player-data action. They must not be treated as the same kind of write.

### 2.2 Control panel navigation

Proposed layout:

- Dashboard
- Players
- Economy
- Progression & Skills
- Combat & Abilities
- Items & Equipment
- Gathering
- Entities & Bosses
- Quests & Adventures
- Worlds & Protection
- Marketplace
- Rewards & Events
- Guilds & Social
- Interfaces & Messages
- Modules
- Developer Tools
- Backups & Audit
- Diagnostics

Each section should have consistent search, filters, breadcrumbs, help text and a clear back action. The dashboard should show server health, enabled modules, recent warnings, recent administrative actions and important system counters.

### 2.3 Editing experience

Every editable setting or content field should show:

- Human-readable name.
- Stable internal key/ID.
- Current value.
- Value type and accepted range/options.
- Short explanation of what it affects.
- Whether the change applies immediately, on safe module reload, or after restart.
- Default value and current override where relevant.
- Last editor and change timestamp where practical.

Input methods may include inventory menus, clickable options, chat prompts, anvil-style text input and validated command arguments. Numeric input must be parsed and range-checked. Invalid input must not change the saved value.

Provide:
- Search by name, category or key.
- Preview before applying consequential changes.
- Save/apply/cancel controls.
- Reset-to-default action.
- Confirmation for destructive or high-impact actions.
- Clear success/failure messages.
- A link from an error or setting to its documentation/key.

### 2.4 Permissions and safety model

Use separate permissions for opening Admin Mode, opening Developer Mode and performing individual sensitive actions. Suggested role model:

- **Owner:** unrestricted platform control, including security-sensitive settings and recovery.
- **Administrator:** routine server management, with explicitly granted scopes.
- **Developer:** technical configuration and approved content tools; no automatic right to issue currency, alter player data or change security-critical permissions.
- **Moderator:** moderation and player-safety tools only.
- **Player:** no administrative controls.

The exact role names and grants remain configurable. Do not rely on a single broad `platinum.admin` permission for every action.

Sensitive operations must include:
- A reason/note where appropriate.
- Confirmation for destructive or high-impact changes.
- Before/after values in the audit record.
- Actor UUID and target UUID where applicable.
- Timestamp and action identifier.
- Permission decision and outcome.
- Reversal/compensation path where technically possible.

Examples of sensitive actions include granting or removing currency, changing player levels, resetting progression, deleting player data, mass editing balances, changing permissions and rolling back world data.

Provide configurable limits, such as maximum single cash adjustment and maximum batch size. Owner-only override may be supported, but must still be audited. Prevent accidental negative balances or invalid levels unless a deliberate, validated feature explicitly supports them.

### 2.5 Configuration source of truth

The GUI must not become a separate hidden configuration system.

- YAML/config files remain the portable, inspectable source for server settings and content definitions.
- The in-game panel edits the same validated settings model used by the engine.
- Persistent player balances, levels and progression live in the data layer, not in YAML.
- GUI changes must use the same validation, migration, backup and audit services as file-based changes.
- The panel must clearly distinguish default values, configured overrides and runtime/player data.
- Do not silently overwrite manual file edits. Detect stale settings and reload conflicts.
- Back up a configuration file before a schema migration or risky bulk rewrite.

A setting registry should expose metadata (key, type, description, category, default, bounds, reload policy and permission requirement) so the GUI can discover settings without hardcoding every screen.

## 3. Easy-to-find configuration and content layout

The proposed folder structure is a design target, not a statement that it already exists:

```text
plugins/PlatinumBridge/
├── config.yml
├── modules.yml
├── permissions/
│   └── roles.yml
├── player/
│   ├── profiles.yml
│   └── preferences.yml
├── economy/
│   ├── settings.yml
│   ├── currencies.yml
│   ├── jobs.yml
│   ├── shops.yml
│   └── rewards.yml
├── progression/
│   ├── experience.yml
│   ├── levels.yml
│   ├── classes.yml
│   ├── skills.yml
│   └── attributes.yml
├── combat/
│   ├── settings.yml
│   ├── weapons.yml
│   ├── abilities.yml
│   └── damage.yml
├── gathering/
│   ├── mining.yml
│   ├── woodcutting.yml
│   ├── farming.yml
│   └── fishing.yml
├── items/
│   ├── materials.yml
│   ├── equipment.yml
│   ├── rarities.yml
│   └── crafting.yml
├── entities/
│   ├── mobs.yml
│   ├── bosses.yml
│   └── loot-tables.yml
├── quests/
│   ├── settings.yml
│   ├── daily.yml
│   ├── repeatable.yml
│   └── story.yml
├── worlds/
│   ├── settings.yml
│   ├── regions.yml
│   └── claims.yml
├── marketplace/
│   ├── shops.yml
│   ├── auctions.yml
│   └── trading.yml
├── events/
│   ├── calendar.yml
│   ├── seasonal.yml
│   └── announcements.yml
├── interfaces/
│   ├── menus.yml
│   ├── messages.yml
│   ├── scoreboards.yml
│   ├── bossbars.yml
│   └── holograms.yml
├── content/
│   ├── items/
│   ├── mobs/
│   ├── bosses/
│   ├── abilities/
│   ├── quests/
│   ├── dungeons/
│   └── events/
├── backups/
├── logs/
└── data/
```

Keep settings, content definitions, player data, logs and backups separate. Do not store persistent economy/player records in ordinary YAML files.

Every configuration file should have:
- Comments and examples.
- A schema/config version.
- Clear units (seconds, ticks, percent, blocks, currency).
- Validated types and bounds.
- Documented reload behaviour.
- A matching entry in the configuration reference.

## 4. Internal architecture

One JAR, internally modular:

```text
PlatinumBridge.jar
├── bootstrap/
├── core/
│   ├── lifecycle/
│   ├── modules/
│   ├── services/
│   ├── events/
│   ├── scheduler/
│   ├── configuration/
│   ├── persistence/
│   └── diagnostics/
├── player/
├── permissions/
├── economy/
├── rewards/
├── progression/
├── skills/
├── combat/
├── items/
├── gathering/
├── entities/
├── quests/
├── adventures/
├── worlds/
├── protection/
├── marketplace/
├── guilds/
├── social/
├── interfaces/
├── administration/
├── creator/
└── compatibility/
```

Each module declares:
- Unique ID and version.
- Enabled state.
- Required and optional modules.
- Services provided and required.
- Configuration schema.
- Commands and permission nodes.
- Event listeners and scheduled tasks.
- Data migrations.
- Startup, reload and shutdown hooks.

The module manager validates dependencies and detects cycles before enabling modules. Modules initialise in dependency order and shut down in reverse order. A failed optional module must not crash unrelated modules. Reload must not duplicate listeners, tasks, commands or reward providers.

## 5. Shared platform engines

These services should be shared across modules:

1. **Player Profile Engine:** UUID identity, profile cache, statistics, preferences and profile lifecycle.
2. **Permission Engine:** groups, inheritance, contexts and fine-grained permission checks.
3. **Economy Engine:** currencies, wallets, bank accounts, transaction ledger and atomic transfers.
4. **Reward Engine:** reward definitions/providers, eligibility, multipliers, cooldowns, history and idempotency.
5. **Progression Engine:** XP curves, levels, skill progression, attributes, classes and prestige.
6. **Item Registry:** stable namespaced IDs, item definitions, metadata and custom behaviour.
7. **Event Engine:** typed internal domain events and controlled event dispatch.
8. **Configuration Registry:** typed setting metadata, validation, reload policies and GUI discovery.
9. **Audit Engine:** actor, target, reason, before/after values, timestamps and action IDs.
10. **Persistence Engine:** repositories, schema migrations, transactions, backups and restore.

Example: a boss defeat event can award combat XP, progress a quest, update a guild objective, pay currency, generate loot and update leaderboards without tightly coupling the boss implementation to every receiving system.

The RewardsManager startup failure seen in the supplied MineKeep log is an early lifecycle test case: reward services must exist before providers register. Module dependencies and service readiness must make this impossible to repeat silently.

## 6. Capability inventory and replacement plan

The MineKeep startup log supplied on 2026-11-08 reported 44 plugins and identified the following capability families. Exact installed state, configuration and actual usage must be rechecked before removal. Repository `libs/` contents are not proof that a JAR is installed or active.

| Existing plugin/family from log or project inventory | Capability to audit | PlatinumBridge destination |
|---|---|---|
| LuckPerms | Groups, inheritance, contexts, permission checks | Permissions |
| Vault | Shared economy/permission API compatibility | Native service APIs and temporary adapters |
| EssentialsX | Homes, warps, teleport, player utilities, moderation, economy hooks | Player Utilities and Administration |
| TitanEconomy | Balances, currency and transactions | Economy |
| EconomyShopGUI | GUI shops, buy/sell, prices, shop categories | Marketplace |
| AuraSkills | Skills, XP, levels, abilities, leaderboards | Skills and Progression |
| AuraMobs | Mob-related skill/progression interactions | Entities and Progression |
| SkillTree | Unlockable branches and skill progression | Skills |
| SimpleSurvivalRPG | RPG systems and progression | Progression |
| RPGTools | Custom weapons/equipment/tools | Items and Combat |
| CelestCombat-Pro | Combat tagging, combat rules and combat features | Combat |
| VeinMiner | Multi-block mining and tool restrictions | Gathering |
| TreeChopper | Tree harvesting | Gathering |
| MiningBoost | Mining multipliers and bonuses | Gathering and Progression |
| EliteMobs | Elite mobs, bosses, loot, encounters | Entities and Adventures |
| LevelledMobs | Mob level/difficulty scaling | Entities |
| Multiverse | Multiple worlds, world routing and management | Worlds |
| WorldGuard | Regions, flags and protection | Protection |
| DecentHolograms | Holograms and displays | Interfaces |
| PlaceholderAPI | Placeholder expansion ecosystem | Native placeholder registry and temporary adapters |
| Skript | Server-side scripts and automation | Data-driven content and safe automation |
| CMILib | Shared library functions | Replace only required functionality; verify licence |
| PluginPortal | Optional premium feature ecosystem | Audit actual usage; no assumed replacement |
| Geyser/Floodgate | Bedrock protocol/player identity support | Hosting/protocol infrastructure; not automatically part of gameplay plugin |
| RCON | Remote server administration protocol | Server infrastructure, not a gameplay replacement |

Other detected or repository-listed plugins must receive the same audit: commands, permissions, configuration keys, player data, storage, hooks, event behaviour, performance and licence. Candidate references from the repository include menu plugins, scoreboards, NPCs, world-editing, maps, backups, analytics, voting, Discord, crates and custom-item systems. Confirm their actual presence before adding them to the migration scope.

### Replacement rule

Do not remove a third-party plugin just because a PlatinumBridge module exists. Retire it only after feature parity for the features actually used, data migration, permission/config compatibility, staging tests, recovery plan and owner approval.

Some infrastructure features may remain external by design: Paper, Java, hosting, Bedrock protocol support, proxy/client compatibility and specialist server tooling. Full independence means ownership of PlatinumBridge's gameplay and administration systems, not pretending to replace the underlying Minecraft server.

## 7. Broader Paper ecosystem research backlog

Use other Paper plugins as capability and UX references, not as code to copy. Check current documentation, supported versions, maintenance activity and licensing before deciding to implement or integrate.

| Reference/category | Capabilities to study | Potential PlatinumBridge expansion |
|---|---|---|
| Oraxen / ItemsAdder | Custom items, blocks, furniture, resource packs | Native item/block registry and resource-pack pipeline |
| Citizens | NPC creation and interactions | NPCs, dialogue, trainers and merchants |
| MythicMobs / ModelEngine | Custom mobs, skills, models and animations | Configurable entity/ability framework; advanced models may need resource-pack/client constraints |
| CoreProtect | Block logging, inspection and rollback | Audit and recovery engine |
| BlueMap / Dynmap | Web world maps and markers | Optional map data/API; map renderer may remain a separate service |
| ExcellentCrates | Keys, crates, weighted loot and animations | Loot tables, treasure containers and collection systems |
| ExcellentEnchants / custom enchantment plugins | Custom enchantments and effects | Enchantment registry and item effects |
| GriefPrevention / Lands | Claims, trust, land ownership | Claims, towns, guild territory and permissions |
| Jobs Reborn | Professions, job XP, payouts | Native jobs and profession progression |
| mcMMO | Gathering/combat proficiency and active abilities | Unified skill mastery and active ability engine |
| BetonQuest | Narrative quests and dialogue | Story, branching objectives and dialogue |
| DiscordSRV | Game/community communication | Optional, permission-scoped Discord adapter |
| VotingPlugin | Voting rewards and streaks | Optional vote provider and reward integration |
| Plan | Player/server analytics | Privacy-conscious aggregate analytics |
| Chunky | World pre-generation | World operations integration; heavy chunk work stays controlled |
| spark | Performance profiling | Diagnostics integration and module-level timings |
| ViaVersion family | Client protocol compatibility | Keep as infrastructure/adapter unless a justified protocol project exists |

Potential feature expansions:
- Adventure and dungeon engine with configurable encounters, parties and instance-like experiences.
- Dynamic world events, seasonal content, exploration discoveries and world bosses.
- Player guilds, shared banks, guild quests, territory and competitions.
- Pets, mounts, companions, collection books and pet progression.
- Player businesses, supply/demand pricing, auctions and trading.
- Reputation, friends, parties, social profiles and community challenges.
- Custom resource packs, cosmetic collections, furniture and decorative blocks.
- Server creator tools for defining content through validated configuration.
- Optional multi-server identity and progression only when an actual network architecture exists.

## 8. Core gameplay feature catalogue

### Player and permissions
- UUID profiles, preferences, statistics and session tracking.
- Groups, inheritance, contextual permissions and staff roles.
- Homes, warps, spawn, teleport requests and safe travel.
- Moderation, reports, warnings, mutes, bans and staff notes.

### Economy and jobs
- Multiple currencies, wallets, banks and transaction history.
- Atomic transfers, idempotency, anti-duplication and audit logs.
- Server shops, player shops, auctions and player-to-player trading.
- Jobs, professions, salaries, taxes, money sinks and economic reporting.
- Dynamic pricing only with bounds and anti-manipulation safeguards.

### RPG and progression
- XP, levels, classes, specialisations, attributes and skill trees.
- Mining, farming, fishing, combat, archery, defence, foraging, excavation, alchemy and crafting skills.
- Active/passive abilities, cooldowns, leaderboards, prestige and milestones.
- Daily/weekly progression and configurable caps/multipliers.

### Combat and equipment
- Weapons, armour, weapon mastery, combos, dodge, parry, blocking and stamina/mana.
- Critical hits, elemental effects, set bonuses, custom enchantments and upgrades.
- Item rarity, affixes, sockets, repair, durability and crafting.
- Preserve/audit existing PlatinumBridge movement mechanics (dash, back-dash, roll, grapple, slide and other existing classes) before changing them.

### Gathering and crafting
- Vein mining, tree harvesting, crop harvesting, fishing and excavation.
- Tool restrictions, durability costs, skill bonuses, rare discoveries and resource regeneration.
- Configurable custom drops, resource zones and gathering events.

### Entities, quests and adventures
- Mob levels, attributes, loot tables, spawn rules, elite enemies and bosses.
- Boss phases, telegraphed attacks, resistances, arenas and contribution rewards.
- NPCs, dialogue, quest chains, dailies, weeklies, repeatable and story quests.
- Dungeons, puzzles, exploration, parties, timed challenges and world events.

### Worlds, protection and recovery
- World registry, teleport routing, per-world settings and region rules.
- Claims, trusted players, towns, guild territories and flags.
- Block/container audit, staff inspection, rollback preview and restore.
- Backup, retention, recovery and disaster procedures.

### Player experience
- Unified inventory GUI/menu framework, scoreboards, bossbars, action bars, notifications and placeholders.
- Chat channels, formatting, private messages and moderation.
- Holograms/displays, NPC interaction and player collection/profile screens.
- Optional resource-pack pipeline for custom models, items and cosmetics.

### Social and seasonal systems
- Guilds, parties, friends, guild bank and guild progression.
- Seasons, event calendar, limited-time rewards, community goals and competitions.
- Pets, mounts, titles, badges and cosmetic collections.

## 9. Data, persistence and migrations

Proposed initial storage:
- SQLite for a simple single-server installation.
- PostgreSQL-ready repository interfaces for future network scale.
- UUID as primary player identity.
- Versioned schemas and migrations.
- Transactional economy ledger.
- Persistent player profiles and progression.
- Backups, export, restore and recovery drills.

Do not store cash balances, player levels or other durable player state in YAML. YAML is for defaults, server settings and data-driven content. Database records are authoritative for player state.

Before replacing economy, permissions, skills, quests or other data-owning plugins:
1. Identify actual storage format and version.
2. Take verified backups.
3. Build read-only import and validation tooling.
4. Compare source and imported record counts/samples.
5. Test migration and rollback on staging.
6. Obtain owner approval before live migration.

## 10. Performance, security and compatibility

- Keep blocking disk/network/database work off the server tick thread.
- Use bounded queues, caches with clear invalidation, and controlled task scheduling.
- Measure tick impact, memory, database latency and task count.
- Avoid expensive scans over all entities/chunks on every tick.
- Restrict all admin/developer tools with granular permissions.
- Validate all input and content definitions.
- Rate-limit expensive or abuse-prone actions.
- Keep secrets out of source control and logs.
- Audit high-impact actions.
- Protect against reward duplication and economy race conditions.
- Respect Paper/Bukkit thread rules; investigate Folia only with a deliberate region/entity scheduling design.
- Confirm the actual MineKeep Paper and Java runtime before selecting the build target. The supplied log reported Paper 26.1.2; the repository's then-reviewed build files appeared to target an older Paper API. Treat this as a compatibility audit item, not a reason to blindly update the live server.
- Compatibility adapters are transitional and optional; core startup must not require Vault, PlaceholderAPI, AuraSkills or another gameplay plugin.

## 11. Development roadmap

Each phase should be a separate reviewable batch with acceptance criteria and tests.

0. **Repository and capability audit:** source, builds, libraries, JAR inventory, plugin configs, commands, permissions, storage, licensing and server matrix.
1. **Core platform:** single build system, bootstrap, module registry, service lifecycle, event bus, typed configuration and diagnostics.
2. **In-game control panel:** Admin Mode, Developer Mode, setting registry, searchable GUI, validated inputs, permissions and audit trail.
3. **Player foundation:** UUID profiles, permissions, persistence, moderation and admin commands.
4. **Economy and rewards:** ledger, currencies, wallets, rewards, jobs and shop APIs.
5. **RPG and progression:** XP, levels, skills, attributes, classes, achievements and quests.
6. **Gameplay:** combat, equipment, abilities, gathering, crafting and existing movement mechanics.
7. **Entities and adventures:** mobs, bosses, NPCs, dungeons and events.
8. **World and protection:** worlds, claims, regions, logging, rollback and backups.
9. **Interfaces and creator tools:** menus, displays, content validation and data-driven definitions.
10. **Advanced ecosystem:** guilds, pets, seasons, custom resource packs, optional integrations and multi-server capabilities.
11. **Independence migration:** staged feature parity, data migration and third-party plugin retirement with owner approval.

### Foundation release acceptance

The first major foundation milestone should:
- Build reproducibly from a clean checkout.
- Start without optional gameplay plugins.
- Initialise core services in deterministic dependency order.
- Fix the RewardsManager/provider lifecycle failure.
- Load and validate modular configuration.
- Expose module health diagnostics.
- Provide a basic in-game Admin/Developer control-panel shell with secure permission checks.
- Demonstrate safe editing of a small set of non-destructive test settings.
- Include audit logging and automated tests.
- Preserve existing live server and player data; no live changes are part of this milestone.

## 12. Repository and delivery rules

- Keep one authoritative build system after auditing Gradle/Maven usage.
- Do not commit generated build output or server runtime files unless explicitly required.
- Audit bundled JARs and licences; do not bundle third-party plugin JARs as gameplay dependencies.
- Maintain source documentation, configuration reference, module API reference and operator guide.
- Work on scoped branches and record tests, limitations and rollback notes.
- Do not merge to `master), deploy or modify the live MineKeep server without explicit owner approval.
- This document is a design decision and planning reference, not an implementation report.

## 13. Immediate next work

1. Audit current `master` source against this specification.
2. Inventory every active plugin from the current server and map actual features/config/data.
3. Inspect existing PlatinumBridge managers, APIs, commands, mechanics and the RewardsManager startup defect.
4. Confirm Paper/Java build compatibility without changing the live server.
5. Create a detailed Foundation Batch issue/branch plan.
6. Prototype the in-game settings registry and GUI with safe test settings before exposing cash/level mutation tools.
7. Review the specification with the owner before implementation scope expands.

---

**Owner-approved direction:** one independent PlatinumBridge JAR, modular internal architecture, easy-to-find configuration and content definitions, and an in-game administration panel with a separately permissioned Developer Mode for advanced game variables and player-state tools.


## 14. Reference repository destinations and implementation plan

The following repositories were supplied by the owner as research references. They are now part of the PlatinumBridge planning inventory. **A reference is not a dependency, an endorsement, permission to copy code, or proof that the feature has been implemented.** The long-term destination is a native PlatinumBridge module inside the single Paper JAR wherever practical.

### 14.1 Repository-to-module map

| Reference repository | Destination in PlatinumBridge | What to study and how to use it | Reuse / compatibility decision |
|---|---|---|---|
| [EliteMobs](https://github.com/magmaguy/elitemobs) | Entities & Bosses; Adventures; Quests; Parties; Loot; optional NPC/content tooling | Study elite mob levels, boss phases, dungeons, arenas, quests, parties, custom loot/items, events, spawn rules and admin/content workflows. Translate selected mechanics into data-driven mob, boss, encounter and dungeon definitions. Connect boss completion to the shared Reward, Progression, Quest and Event engines. | Strong feature reference. Repository identifies GPL-3.0; do not copy or adapt source into PlatinumBridge unless the project deliberately accepts and complies with GPL obligations. Prefer independent implementation from documented behaviour. |
| [EconomyShopGUI-API](https://github.com/Gypopo/EconomyShopGUI-API) | Compatibility layer only; Marketplace API design | Study public shop integration contracts and the way external plugins query shop capabilities. Use this to inform a narrow transitional adapter if a real migration needs it. | This is a mock API intended for IDE/development use, not the complete shop implementation. Do not mistake it for a shop engine or bundle it as one. |
| [Minecraft-Custom-Economy-including-shop](https://github.com/Sunnymittal112/Minecraft-Custom-Economy-including-shop) | Economy; Marketplace; Auction House; Banking; Rewards | Inspect the original implementation and history for wallet/balance handling, category shops, quantity purchasing, selling, auction listings and bank-note concepts. Use feature ideas to build against PlatinumBridge's own transactional Economy Engine and ledger. | Licence and provenance must be verified from the exact repository before any code reuse. Compare its history with TitanEconomy forks; do not assume a fork's licence applies to the original. |
| [RPGTools](https://github.com/andrewletz/RPGTools) | Items & Equipment; Combat; Custom Tool Registry | Audit custom weapon/tool definitions, stats, item metadata, abilities and player-facing interactions. Map useful concepts to namespaced item definitions and the shared Item Registry; integrate item effects with Combat and Progression. | Source, licence, maintenance and target-version compatibility remain to be verified. Reference-only until audited. |
| [Passive-Skill-Tree](https://github.com/Daripher/Passive-Skill-Tree) | Progression & Skills; Skill Tree UI; passive bonuses | Study large branching passive trees, node prerequisites, point allocation, build planning and passive effect composition. Adapt the design into a server-authoritative Paper skill-tree model with validated node definitions. | Appears to be a Minecraft mod rather than a Bukkit/Paper plugin. Use as a design reference only; no mod loader or client mixin dependency in PlatinumBridge. Verify licence before considering any reuse. |
| [Skill-Tree](https://github.com/JammingDino/Skill-Tree) | Progression & Skills; Developer Content Editor | Study data-driven skill definitions, prerequisites, unlock costs, altar/interaction flows and the in-game developer editing concept. Recreate the useful authoring workflow in PlatinumBridge's Developer Mode and YAML/content registry. | Fabric mod for Minecraft 1.20, not a Paper plugin. Design reference only. Inspect exact licence and assets before reuse. |
| [skill-trees](https://github.com/ThizThizzyDizzy/skill-trees) | Progression & Skills; Skill Tree UI | Inspect node layouts, unlock paths, prerequisites, skill effects and progression balance. Compare against the other two skill-tree references and consolidate into one native skill-tree engine rather than implementing three competing systems. | Source, licence, project type and compatibility require a direct audit before reliance. |
| [TreeChopper](https://github.com/BeanFeed/TreeChopper) | Gathering; Woodcutting Skill; Tool Rules | Study safe tree detection, connected-log handling, supported wood variants, tool durability, XP/reward hooks and configurable behaviour. Implement a bounded native woodcutting action, integrated with tool checks, skill XP, drops and anti-exploit limits. | Paper plugin reference; README reports testing through a 1.21.x version. Verify current source, licence and behaviour on the target Paper 26.1.x runtime before implementation. |
| [RandomEnchantments2](https://github.com/Hir0shiyt/RandomEnchantments2) | Items & Equipment; Enchantment Registry; Loot | Study enchantment concepts, effect definitions, rarity and loot integration. Use only concepts that can be independently implemented through supported Paper APIs and PlatinumBridge's item/effect registry. | Identified as a Forge mod, not a Paper plugin. MIT licence was reported, but verify the exact repository licence and asset/dependency notices. Reference only for architecture and ideas; no Forge code in the plugin. |
| [RealisticSurvival](https://github.com/ValMobile/RealisticSurvival) | Survival Systems; Player Needs; Environment; World Events; optional RPG integration | Audit survival mechanics such as temperature, thirst/hydration, nutrition, injury/health, environment hazards and modular survival rules. Decide which are actually wanted for the server; make each selected mechanic independently toggleable and tuneable in Admin/Developer Mode. | GPL-3.0 reported. The project warns that some versions/features are immature and compatibility gaps exist. Treat as feature research; no source reuse without accepting GPL obligations. Do not assume its mod/plugin integrations are available on MineKeep. |
| [SmartSurvivalRPG v2.0.0-beta](https://github.com/SHAURYASANYAL3/SmartSurvivalRPG/releases/tag/v2.0.0-beta) | Survival RPG; Entities; World Events; Progression | Study post-apocalyptic survival/RPG loops, intelligent zombie encounters, world-event pacing and survival progression. Consider selected mechanics as an optional PlatinumBridge survival profile, not as mandatory base gameplay. | Beta release: verify repository source, release assets, licence, dependencies and exact Paper/Java support. Do not treat a beta release listing as production-ready evidence. |
| [Plugin Portal](https://github.com/flytegg/plugin-portal) | Admin Mode; Plugin/Module Diagnostics; Optional External Plugin Manager | Study search/install/update UX, plugin discovery, compatibility messaging and administrator workflows. PlatinumBridge should provide its own module health, capability status, migration checklist and safe diagnostics; it should not silently download or replace server plugins. | Source Available License is not OSI-approved open source, and hosted/premium components may be separate. Do not copy code or assume redistribution rights. This is a UX reference, not a core gameplay dependency. |
| [MC-MiningBoost](https://github.com/kezdev/MC-MiningBoost) | Gathering; Mining Skill; Tool/World Multipliers | Study per-tool mining boosts, configurable efficiency/break-speed values, toggles and reload behaviour. Implement bounded mining modifiers as part of the Gathering engine, with world/tool/permission conditions and skill/reward hooks. | MIT licence reported; Paper 26.1.x and JDK 25 reported. Particularly relevant as a target-version comparison, but still verify source, API usage and tests before implementation. |

### 14.2 Additional combat reference

[CelestCombat-Pro](https://github.com/ShyamStudios/CelestCombat-Pro) and its archived upstream [CelestCombat](https://github.com/OpenVdra/CelestCombat) map to the **Combat & Player Protection** module.

Study and independently specify:
- Combat tagging, remaining combat time and opponent tracking.
- Flight/Elytra restrictions and configurable command blocklists/allowlists while tagged.
- Logout handling, attacker rewards and staff exemptions.
- Safe-zone behaviour, region/claim integration and pearl/trident restrictions.
- New-player protection, anti-farming kill rewards and per-world combat profiles.
- Bossbar/actionbar feedback, combat history and staff inspect/release tools.

Expose durations, exemptions, world rules, cooldowns, rewards and safe-zone behaviour through the setting registry and Developer Mode. Connect combat rewards to the shared Reward/Economy engines and record punitive or administrative actions in Audit.

**Licensing caution:** the Pro repository was reported as CC BY-NC-SA 4.0 while crediting an upstream project reported as GPL-3.0. That provenance/licence relationship is unresolved. Do not copy, port or bundle either codebase until rights and obligations are clarified. Treat the feature list and public behaviour as research only and implement independently.

### 14.3 Consolidated module destinations

The references are grouped into these native destinations so we do not create one module per inspiration project:

1. **Economy & Marketplace:** native wallet/ledger, currencies, banks, shops, sell flows, auction house, trading, price controls and reward payouts. References: Custom Economy/TitanEconomy lineage and EconomyShopGUI-API.
2. **Progression & Skills:** unified XP, levels, jobs, skill trees, passive nodes, active abilities, prerequisites, points, prestige and leaderboards. References: Passive-Skill-Tree, JD Skill Tree, skill-trees, RPGTools and SmartSurvivalRPG.
3. **Items, Equipment & Enchantments:** custom item definitions, tool stats, rarity, affixes, enchantments, upgrades, repair and loot integration. References: RPGTools, RandomEnchantments2 and EliteMobs.
4. **Gathering:** mining boosts, vein mining, tree chopping, tool durability, world restrictions, skill XP, resource drops and anti-exploit limits. References: MC-MiningBoost and TreeChopper.
5. **Combat & Player Protection:** combat tags, safe zones, logout rules, cooldowns, protection exceptions, kill rewards and staff controls. Reference: CelestCombat-Pro/upstream, subject to the licence restriction above.
6. **Entities, Bosses & Adventures:** elite mobs, scaling, bosses, arenas, dungeons, parties, quests, encounter rewards and world events. References: EliteMobs and SmartSurvivalRPG.
7. **Survival Systems:** optional hydration/temperature/nutrition/environmental survival mechanics and survival profiles. Reference: RealisticSurvival.
8. **Admin & Developer Tooling:** module health, dependency diagnostics, configuration search, compatibility reports and safe content editing. Reference: Plugin Portal UX only; PlatinumBridge owns its implementation.

### 14.4 How the reference research feeds the delivery roadmap

| Delivery phase | Work to perform using the references | Exit condition |
|---|---|---|
| Phase 0 — Reference and licence audit | Confirm each repository's source tree, project type, licence, dependencies, latest meaningful activity, release status and Minecraft/Java compatibility. Inspect original/fork lineage where relevant. Record code, documentation, assets and dependency licences separately. | Each reference is marked **feature reference**, **possible adapter**, **code-reuse eligible after review**, or **excluded**. No unclear licence is treated as permission. |
| Phase 1 — Shared platform foundation | Define stable module contracts, setting registry, event contracts, item IDs, reward provider lifecycle, persistence and audit. Use the references to derive requirements, not to create direct dependencies. | Core builds and starts independently; optional reference projects are not required at runtime. |
| Phase 2 — Economy & Marketplace | Design the ledger first, then wallet/bank, shop catalogue, buy/sell, quantity selection, auction house and trade safety. Use the economy/shop repositories as behavioural checklists. | Transactions are atomic, auditable, restart-safe and protected against duplication; shop/auction flows pass staging tests. |
| Phase 3 — Progression & Skills | Consolidate the skill-tree references into one node/prerequisite model, then add XP curves, points, passive effects, jobs and active skills. Build the in-game Developer Mode content editor after the data model is stable. | One skill engine supports multiple tree layouts without separate incompatible progression stores. |
| Phase 4 — Items, Combat & Protection | Implement namespaced items, equipment stats and enchantment/effect registry; then combat tagging, world rules, safe zones and configurable abilities. Preserve existing PlatinumBridge movement mechanics after source audit. | Item/effect definitions are data-driven; combat state and permissions are testable; no unresolved third-party code is copied. |
| Phase 5 — Gathering & Survival | Add mining and woodcutting actions with tool durability, bounded block selection, per-world/tool modifiers and progression rewards. Survival needs remain optional modules with independent toggles. | No unbounded block scans or excessive synchronous work; tools, drops and XP behave consistently on target Paper. |
| Phase 6 — Entities, Bosses & Adventures | Implement mob profiles, level scaling, boss phases, encounter arenas, loot tables, party support, quests and event triggers. Connect to the shared reward/progression engines. | A complete test encounter can spawn, run, reward once, record completion and clean up safely. |
| Phase 7 — Admin/Developer experience | Expose module status, setting search, preview/apply/reset, content validation and audit trails. Use Plugin Portal only as a workflow/UX reference. | Admins can manage approved settings in-game; sensitive economy/player edits remain separately permissioned and audited. |
| Phase 8 — Migration and retirement | Compare actual installed plugin features and data with PlatinumBridge parity. Build read-only importers, validate counts and samples, test rollback and prepare a per-plugin retirement checklist. | No third-party gameplay plugin is removed until parity, migration, staging, recovery and explicit owner approval are complete. |

### 14.5 Reference handling rules

- Keep a source register recording repository URL, owner, project type (Paper plugin/mod/API/library/tool), licence, release/tag inspected, commit inspected, dependencies, compatibility evidence, intended module and decision.
- Recheck repository state at implementation time; repository names, default branches, licences and supported versions can change.
- Read the actual licence file and inspect code/assets/dependencies separately. A README claim or a fork's licence is not sufficient.
- Do not copy code from repositories with missing/unclear licences, source-available restrictions, non-commercial terms or unresolved provenance.
- GPL code reuse may impose obligations on a combined/derivative distribution; CC BY-NC-SA adds non-commercial and share-alike restrictions. Obtain appropriate legal review before any such reuse.
- Prefer independent implementations against Paper APIs and PlatinumBridge's own interfaces. Preserve attribution where required even for permitted reuse.
- Do not bundle another plugin JAR inside PlatinumBridge as a shortcut to the one-JAR design.
- A mod-only reference can inform mechanics and UX, but PlatinumBridge must implement the feature using server-supported Paper APIs. Do not add Fabric/Forge loaders, client mixins or mod runtime dependencies.
- Verify every feature on the actual target Paper and Java versions; a repository badge or release note alone is not acceptance evidence.
- Keep the original projects' names in this research register for traceability, not as promises of partnership, endorsement or dependency.

### 14.6 Updated implementation priority

The immediate priority remains **Phase 0 + Foundation Batch 1**, not building all referenced features at once:

1. Re-audit the current PlatinumBridge source and build against the MineKeep Paper 26.1.2 / Java 25 environment without changing the live server.
2. Verify the RewardsManager initialisation defect and establish the module/service lifecycle.
3. Produce the source/licence/compatibility register for the 13 supplied repositories plus CelestCombat and already identified installed-plugin references.
4. Inventory actual server features, commands, permissions, configurations and player data before setting retirement scope.
5. Define the shared Economy, Reward, Progression, Item, Combat and Gathering service contracts before parallel feature development.
6. Deliver the first testable vertical slice: core startup, module diagnostics, setting registry, safe in-game control-panel shell and one non-destructive Developer Mode setting.
7. Implement subsequent feature batches in the phase order above, with branch-based review and staging evidence.

This expanded reference roadmap changes planning scope only. It does not claim that any module, feature, migration or compatibility adapter has been implemented. No third-party plugin is to be removed, no live server setting changed, and no deployment or production migration is authorised by this research plan.
