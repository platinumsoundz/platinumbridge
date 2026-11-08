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
