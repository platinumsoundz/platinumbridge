# Third-Party Plugin Documentation Review

**Reviewed:** 2026-11-09  
**Branch:** `feature/standalone-core`  
**Purpose:** use upstream user/developer documentation to identify complete player journeys, configuration controls, administrative workflows, integration seams and safety requirements. This is a behaviour and architecture review, not permission to copy upstream code.

## Decisions

1. PlatinumBridge remains a standalone-first Paper gameplay plugin.
2. Optional adapters remain a supported architectural direction. A server should not need Vault, PlaceholderAPI, LuckPerms or a gameplay plugin merely to run PlatinumBridge.
3. Keep host infrastructure and specialist operational tools external where replacing them would duplicate a separate responsibility (protocol translation, permissions, region protection, block history/rollback, external payments).
4. Reimplement desired gameplay in original Platinum-owned code. Do not copy code or bundle binaries unless the exact source, version and licence permit the intended use.
5. A feature comparison must include player UI, staff controls, configuration, API/integration behaviour, persistence, permissions, edge cases and failure recovery—not just the headline mechanic.

## Reviewed documentation and design clues

| Reference | Documentation / source | Useful documented behaviours | PlatinumBridge direction |
|---|---|---|---|
| AuraSkills | https://github.com/Archy-X/AuraSkills/wiki/skills | Skills gain XP from defined sources; level-ups can grant stats, abilities, permissions, items and money. | Turn the 11-skill catalogue into meaningful progression with unlocks, rewards, perks, source cooldowns and a real GUI tree. |
| AuraSkills API | https://github.com/Archy-X/AuraSkills/wiki/api | Stable API modules are separated from unstable internals; integrations can register skills, stats and abilities. | Publish a PlatinumBridge API/service contract and optional compatibility adapter rather than exposing internal classes. |
| SmartSurvivalRPG | https://modrinth.com/project/smartsurvivalrpg | Stamina drains from sprinting, jumping and sword swings; exhaustion affects movement; thirst and temperature; Blood Moon presentation/rewards; Toxic Rain; zombie hordes; supply drops; survival stats; party XP and admin event controls. | Prioritise configurable jump/swing stamina, exhaustion, bossbar/HUD, event phases, hordes, supply drops, survival history and staff event controls. |
| EliteMobs | https://www.blackspigot.com/resources/elitemobs.40090/ and https://modrinth.com/mod/elitemobs | Leveled elite mobs with powers, bosses, dungeons, arenas, adventures, events, custom loot and optional content packs. | Build reusable mob templates, level scaling, abilities, encounter phases, loot tables and content packs. Keep each encounter independently configurable. |
| LevelledMobs | https://arcaneplugins.gitbook.io/levelledmobs-the-ultimate-mob-levelling-solution | Rules combine levelling strategies/modifiers (for example distance, Y-level, random/weighted and player variables); custom drop tables and third-party item-generator integration are documented. | Use deterministic spawn contexts, composable rule conditions, caps, display policies, custom loot and anti-farm safeguards. |
| CelestCombat Pro | https://modrinth.com/project/celestcombat-pro | Combat tags, combat-logout penalties/rewards, safe-zone forcefields and an external API for combat state/opponent/time remaining. | Design a native combat-state service with timers, logout policy, safe-zone integration and an optional external API. **Licence is CC BY-NC-SA 4.0; do not copy its code into PlatinumBridge without a licence review.** |
| EconomyShopGUI | https://wiki.gpplugins.com/economyshopgui | GUI categories/subsections, unlimited items, in-game editing without restart, discounts/multipliers, seasonal pricing, multiple currencies, item conditions, transaction logs, special item types and Bedrock support. | Add a staff catalogue editor, quantity/bundle selection, discounts, seasonal price rules, purchase conditions, receipts/history and explicit transaction confirmation. |
| DeluxeMenus | https://wiki.helpch.at/helpchat-plugins/deluxemenus | Open/view/click requirements, placeholder conditions, success/deny actions and distinct click actions. | Platinum's menu framework should support permission/capability visibility, disabled reasons, context checks, click confirmation and consistent back/close/pagination. Keep one Nether Star navigation model. |
| EssentialsX | https://essentialsx.net/ and https://github.com/EssentialsX/Essentials/wiki | Broad utility command coverage: homes/warps, teleports and requests, messaging, moderation, kits, player/server information and API hooks. | Deliberately scope useful player journeys (homes, warps, requests, kits, messaging) instead of blindly recreating every administrative command. |
| LuckPerms | https://luckperms.net/wiki/Home | Group inheritance, tracks, contexts, storage, web editor, metadata and developer API. | Keep mature role/group administration external initially; use Bukkit permissions and a narrow adapter boundary. Avoid building a half-complete replacement permission editor. |
| PlaceholderAPI | https://wiki.placeholderapi.com/ | Placeholder consumption, provider expansions, developer guides and an ecosystem of third-party expansions. | Keep native Platinum placeholders; add an optional expansion bridge so external plugins can consume Platinum values. Never make PAPI a core dependency. |
| DecentHolograms | https://wiki.decentholograms.eu/ | Clickable holograms, page switching, commands/messages, per-player visibility permissions, text animations, multiple line types and API. | If native displays are prioritised, support persistent display definitions, permissions, click actions, animation and chunk lifecycle. Avoid competing with a mature external tool until needed. |
| SimpleScore | https://modrinth.com/plugin/simplescore | Animated scoreboard without flicker; conditional display by permissions, worlds and regions; compatibility with temporary scoreboard changes. | Build a single scoreboard/channel coordinator with conditional layouts, stable updates, priority and plugin coexistence. |
| VeinMiner | https://github.com/2008Choco/VeinMiner and https://dev.bukkit.org/projects/vein-miner | Bukkit implementation is GPL-3.0; offers a companion Fabric client mod, custom messaging protocol and a documented API. Release notes highlight tool durability, block aliases, anti-cheat/protection integrations and avoiding economy charges when a vein mine fails. | Implement bounded connected-block mining only with per-block caps, tool durability, protection checks, event firing, XP idempotency and cancellation safety. Do not copy GPL code into a differently licensed distribution without a deliberate licence decision. |
| TreeChopper / TreeFeller | https://hangar.papermc.io/UltraBread72938/TreeFeller/ (a modern related listing; exact legacy TreeChopper product remains unconfirmed) | The reviewed TreeFeller listing describes sneak-to-activate connected log/ore breaking, axe/pickaxe checks and durability-limited stopping. It credits TreeFella as its predecessor. | Do not assume this is the same product the old server used. Confirm exact legacy JAR/version before matching its configuration or edge cases. |
| MiningBoost | https://github.com/kezdev/MC-MiningBoost and https://modrinth.com/plugin/miningboost | The name refers to distinct projects: one current Paper 26.1.* project modifies base mining speed and Efficiency contribution via config; another older project grants Haste I for five seconds after breaking a block and lists a Kotlin plugin dependency (CC-BY-NC-4.0). | Confirm which product/version was used historically. If wanted, implement a Platinum mining modifier with clear stacking, expiry, affected materials and UI rather than blindly reproducing either variant. |
| DeadChest | https://stellionix.github.io/Deadchest and https://modrinth.com/plugin/dead-chest | The reviewed modern project describes inventory capture at death, owner/admin/public access modes, configurable expiry, holograms, permissions, and a documented admin recovery workflow. A separate current DeathChest project also documents SQLite persistence, XP claiming, per-player limits and unlock timers. | Confirm which historical implementation is the reference. A Platinum death cache must persist full item metadata/XP, prevent duplicate claims, recover after restart, support admin giveback and define expiry/permissions. |
| WorldGuard | https://worldguard.enginehub.org/en/latest/ | Regions, flags, build permissions, interactions, game-rule overrides, blacklists and protection against common block abuse. | Keep external until Platinum has a complete, tested claims/region engine. Add optional protection queries to high-impact block mechanics. |
| CoreProtect | https://docs.coreprotect.net/ | Block/container logging, lookup, rollback/restore, database migration, purging and API for other plugins to record changes. | Keep external for world-history/rollback. Platinum's economy/audit log is not a substitute for world block history. |
| WorldEdit | https://worldedit.enginehub.org/en/latest/ | Selection, brushes, clipboard/schematic operations, generation, snapshots and developer API. | Keep as staff world-editing infrastructure; no reason to reproduce this in the gameplay JAR. |
| ViaVersion | https://docs.viaversion.com/ | Protocol translation allows client/server version interoperability; related Via projects extend backwards support. | Keep external. Test Platinum menus/items on the actual supported client matrix. |
| Geyser | https://geysermc.org/wiki/geyser/api/ | API can identify Bedrock players, expose connection information and support Bedrock-specific capabilities such as custom items. | Keep Geyser as the translation layer; use an optional adapter for platform detection and Bedrock-specific UI fallbacks. |
| Floodgate | https://geysermc.org/wiki/floodgate/api/ | API identifies Floodgate players, exposes player/link information and can send Bedrock forms. | Optional platform adapter; don't assume Java inventory GUIs are equally usable on every Bedrock device. |
| Tebex | https://docs.tebex.io/plugin and https://docs.tebex.io/plugin/official-plugins | External webstore order fulfilment, server commands, package links, lookup and debug controls. | Keep payments and order verification external. Platinum should expose safe, idempotent entitlement fulfilment—not process card payments itself. |

## Cross-cutting requirements learned from the documentation

### Progression
- Each skill needs explicit XP sources, anti-farm/cooldowns, level curve, rewards, unlock prerequisites, reset/respec policy and a player-facing explanation.
- Rewards should be typed and idempotent (stat, ability, item, permission/entitlement or currency), not arbitrary unvalidated command strings.
- Provide API contracts that survive internal refactors.

### Survival and events
- Stamina must account for sprint, jump and weapon swing, with tunable costs, recovery, exhaustion behaviour and clear HUD feedback.
- Events need warning, active, escalation, completion/failed, rewards, cleanup and restart/disable behaviour.
- Hordes need spawn budgets, target/region constraints, anti-farm, despawn/cleanup and reward eligibility.
- Supply drops need persisted ownership/claim state, contest rules, expiry and restart recovery.
- Survival statistics should be visible in the Nether Star interface.

### Economy and commerce
- Catalogue editing must validate item identity, amount, price bounds, currency and permission.
- Purchases/sales need confirmation for risky or bulk actions, unique transaction IDs, inventory rollback, durable receipts and retry safety.
- Discounts and multipliers need explicit stacking precedence and caps.
- Special items/spawners require type allowlists and metadata-safe handling.

### Combat, mobs and protection
- Combat state needs one authoritative service and a clear logout policy.
- Mob levels/elite abilities must be bounded and deterministic, with reward anti-farm.
- Block-changing mechanics must honour protection events/claims and avoid bypassing other plugins.
- Keep CoreProtect as the world rollback/history source until a native equivalent is proven.

### UI and interoperability
- Menu items need open, view and click requirements, clear denial reasons, confirmations, pagination, navigation and Bedrock-safe alternatives.
- HUD channels (sidebar, bossbar, action bar, titles, tab/nametag) need a single coordinator to prevent plugin conflicts.
- Native placeholders should be usable internally; external PlaceholderAPI compatibility should be optional.
- Optional adapters must fail closed/disable only the adapter when the external plugin is absent or incompatible.

## Research confidence and follow-up

This is a first documentation pass. TreeChopper, MiningBoost and DeadChest names map to multiple projects or forks; the specific historical reference used on the old server still needs exact identification before we claim parity. LevelledMobs' linked wiki identifies its documentation as written for 4.3.1.1 (May 2025), so recheck the current release before relying on version-specific syntax.

The checked-in legacy JAR directory is not proof of installation, provenance or licence rights. Keep a source/version/licence register for every future compatibility adapter or code reuse decision.

## Proposed implementation order informed by this review

1. Stabilise the existing private-test slice without pausing all development for CI runner allocation.
2. Complete survival action costs and HUD feedback; then event lifecycle, hordes, drops and statistics.
3. Expand skills into reward-bearing progression with anti-farm controls and a real GUI.
4. Finish shop buy/sell/quantity/confirmation, staff editing and transaction history.
5. Add native mob levels/elite templates and combat state.
6. Build optional adapters for Vault, PlaceholderAPI, LuckPerms, Geyser/Floodgate and protection APIs only where concrete compatibility value exists.
7. Keep WorldGuard/CoreProtect/WorldEdit, ViaVersion/Geyser/Floodgate and Tebex as specialist external infrastructure until a replacement is genuinely justified.
