# Standalone parity and dependency review

**Reviewed branch:** `feature/standalone-core`  
**Review date:** 2026-11-09  
**Purpose:** Compare current PlatinumBridge source against the historical gameplay plugins and establish which dependencies should remain external versus which behaviours should be implemented natively.

## Executive decision

PlatinumBridge should remain one standalone Paper gameplay plugin. Do not shade, embed, or copy third-party plugin JARs into it. The legacy `libs/` directory is reference material and is not on the Gradle or Maven classpath. The current build descriptors declare Paper API and JUnit only; `plugin.yml` has no hard or soft gameplay-plugin dependencies.

The correct approach is to **reimplement the required behaviours against Paper API**, with Platinum-owned services, data models, GUIs, configuration and tests. Reuse third-party source code or binaries only if the exact upstream licence expressly permits the intended use and attribution/redistribution requirements are met. No such permission has been established for the legacy JAR inventory.

Paper API is the one platform compile-time dependency. The server supplies it at runtime. Java 25 is the configured toolchain and Paper API is pinned to 26.1.2 build 74; this is a target configuration, not yet a verified successful build.

## Startup correction made in this review

The current bootstrap declared a `TradeModule tradeModule` field and registered it with `ModuleRegistry`, but never instantiated it. Since `ModuleRegistry.register()` rejects null, this caused startup to abort before the plugin could finish enabling.

Fixed in `src/main/java/com/platinum/Platinum.java` by constructing `new TradeModule()` alongside the other first-party modules before registration. This corrects the identified null registration. It does **not** prove the entire plugin starts: a successful build and clean Paper boot are still required.

## Reference feature comparison

| Reference plugin | What the reference product provides | Current PlatinumBridge coverage | Parity gaps / next work |
|---|---|---|---|
| AuraSkills | Skill XP/levels, stats, progression, skills and placeholders | Native 11-skill catalogue, profile-backed XP/levels, gameplay XP events and internal placeholders | Full branching skill trees, attribute/stat depth, skill perks/unlocks, respec, data migration and GUI polish |
| SkillTree | Branching unlock progression | Progression unlock foundation and configurable ability unlocks | Real tree graph, prerequisites, point economy, respec and clickable Nether Star tree |
| SmartSurvivalRPG | Health, stamina, thirst, temperature, Blood Moon, toxic rain, zombie hordes, supply drops, HUD and survival statistics | Persistent thirst/stamina/temperature, injuries, infection, food poisoning, medical items, Blood Moon buffs and Acid Rain exposure | Jump/swing stamina drain, complete event presentation, zombie hordes, supply drops, event rewards/XP, survival stats/history, stronger bossbar/HUD, expanded environment and medical systems |
| EliteMobs / AuraMobs | Elite variants, levels, bosses, loot, quests and encounters | Blood Moon mob buffs; native content/module foundations | Native mob-level engine, elite templates, boss phases, spawn conditions, drops, encounter/quest integration |
| LevelledMobs | Mob levels, scaling, health/damage and level-aware rewards | Native combat modifier service, but no full mob-level service | Mob level assignment, health/damage scaling, display, regional rules, loot/reward scaling and anti-farm rules |
| CelestCombat-Pro | Combat tags, logout rules, safe zones, restrictions, cooldowns and kill/death handling | Native combat modifier pipeline and Platinum Sword modifier | Combat timers, logout punishment, safe zones/claims, pearl/trident protections, newbie protection and full kill/death policy |
| Titan Economy / EconomyShopGUI | Category GUI, buy/sell, editable catalogue, transaction history and special products | Native economy provider, shop service, 8 catalogue categories, 101 explicit products plus generated vanilla catalogue, Auto-Sell Chest and native spawners | Full sell/quantity/confirmation UX, staff catalogue editor, discounts/multipliers, receipts/history, seasonal pricing and complete special-product validation |
| DeluxeMenus | Configurable inventory menus, requirements, dynamic placeholders, click actions and navigation | Native Nether Star menu and system-specific inventory screens | Reconstruct all original layouts and interactions, live refresh, consistent pagination, permissions/role filtering, confirmations and accessibility |
| EssentialsX | Homes, warps, kits, teleport requests, messaging, moderation and utility commands | Basic Platinum command root and profile foundations | Homes, warps, spawn, teleport requests, kits, messaging and selected moderation utilities; decide deliberately which admin functions stay external |
| LuckPerms | Permission groups, inheritance, contexts and role management | Two Platinum permissions: admin and developer | Not parity. Keep LuckPerms external unless a complete first-party role/permission system is deliberately scoped |
| SimpleScore | Configurable sidebar scoreboard | Internal placeholder resolver and actionbar/title/bossbar UI foundation | Native scoreboard renderer, objective rotation, tab list, nametag and display-channel ownership |
| PlaceholderAPI | Cross-plugin placeholder expansion | Internal `%platinum_...%` resolver | Not required for Platinum itself; optional compatibility bridge only if another external plugin must consume Platinum placeholders |
| DecentHolograms | Persistent floating text/displays | No complete hologram renderer | Optional native display-entity service if requested; persistence, chunk lifecycle, editing and permissions |
| VeinMiner | Connected-block mining | No complete equivalent verified | Matching rules, limits, tool durability, protection checks, XP accounting and anti-exploit |
| TreeChopper | Connected tree felling | No complete equivalent verified | Tree detection, limits, durability, protection, leaves validation and anti-exploit |
| MiningBoost | Mining multipliers and timed boosts | Mining skill XP exists | Actual boost sources, stacking, expiry, affected materials, UI and economy/skill integration |
| DeadChest | Death inventory storage/recovery | No complete death-chest/mailbox service | Death capture, ownership, expiry, secure retrieval GUI and restart recovery |
| WorldGuard / CoreProtect / WorldEdit | Region protection, world rollback/audit and large-scale editing | Platinum audit logs cover Platinum transactions only | Keep dedicated tools external for now. Do not claim claims, region flags or world rollback parity until a native protection/history engine exists |
| ViaVersion / Geyser / Floodgate | Protocol translation and Java/Bedrock connection infrastructure | Platinum platform detection foundations | Keep as host/server infrastructure; Platinum should be Bedrock-aware, not replace protocol translation |
| Tebex | External web store, payment processing and verified fulfilment | Native in-game economy/shop only | Keep payment provider external; implement secure entitlement/reward fulfilment only if separately specified |

## SmartSurvivalRPG parity notes

The reference describes four primary survival concerns (health, stamina, thirst and temperature), sprint/jump/swing stamina use, dehydration damage, biome/weather temperature, Blood Moon, toxic rain, zombie hordes, supply drops, event rewards, survival statistics and player-facing HUD.

PlatinumBridge currently has meaningful implementations for thirst, stamina (sprint drain and passive recovery), temperature, injuries/conditions, medical treatment, Blood Moon hostile-mob buffs and periodic Acid Rain damage with shelter/leather protection. It is therefore **on the right architectural track but not full feature parity**. The most obvious gaps to prioritise are:
1. stamina drain for jumping and weapon swings, configurable and exploit-safe;
2. Blood Moon visuals/phases, survival HUD and event history/rewards;
3. Zombie Horde event with controlled spawn budget, warnings, rewards and cleanup;
4. Supply Drop event with a persisted, contestable loot container and expiry;
5. survival statistics (days survived, kills, events survived) and a proper GUI;
6. contamination/fever/immunity and richer treatment progression.

Do not copy SmartSurvivalRPG's plugin code or binary. Reproduce only the desired behaviour in original Platinum code.

## Dependency policy

### Keep in Platinum's own code
- Economy, transaction journal, marketplace, player shops and auction house.
- Player profiles, skill progression, skill trees, attributes and unlocks.
- Survival needs, injuries, medical treatment and world events.
- Combat rules, custom mob levels, elites, bosses and loot.
- Native items, Sleeve system, Forge upgrades and crafting.
- Nether Star GUI, HUD, placeholders, scoreboard and player-facing workflows.
- Homes/warps/teleports, claims, parties, jobs, quests and pets if those features remain in the approved roadmap.

### Keep external / platform-level unless a specific requirement changes
- Paper API and Java runtime.
- MineKeep/server hosting and its Java/Bedrock proxy stack (including Geyser/Floodgate where the host uses them).
- LuckPerms for mature permission groups and inheritance.
- WorldEdit for staff world editing.
- WorldGuard or another mature protection system until Platinum has a fully tested claims/region engine.
- CoreProtect for block/container history and rollback until an equivalent is built and tested.
- ViaVersion for protocol compatibility.
- spark or host diagnostics for server performance.
- Tebex or another payment provider for real external payments.

These are not gameplay plugin dependencies of the Platinum JAR. Keeping them external is a deliberate separation of responsibilities, not a failure of standalone gameplay.

### Do not add as dependencies
AuraSkills, SkillTree, SmartSurvivalRPG, EliteMobs, AuraMobs, LevelledMobs, CelestCombat, Titan Economy, EconomyShopGUI, DeluxeMenus, EssentialsX, Vault, PlaceholderAPI, DecentHolograms, VeinMiner, TreeChopper or MiningBoost. Their desired gameplay features should be implemented natively. Optional interoperability adapters can be considered later, behind isolation boundaries, only where there is a concrete need.

### Licensing and source reuse
The checked-in legacy `libs/` inventory has unknown provenance/licence metadata. Do not package, shade, decompile-and-copy, or redistribute those binaries. For any upstream project considered for code reuse, record the canonical source, exact version, licence, copyright notices, modification obligations and redistribution rights before using it. A dependency is not automatically safe to embed because its JAR exists in this repository.

## Build and runtime verification status

- The missing TradeModule initialization is fixed in source.
- The latest Gradle workflow attempt for the fixed commit failed before exposing any job steps or logs. The GitHub Actions job did not provide a compiler diagnostic, so this is not evidence of a Java source compilation failure or success.
- No successful Java 25 / Paper 26.1.2 build has yet been observed in this review.
- No clean Paper server boot has yet been verified.
- Do not install this branch on a test or production server until a JAR is produced by a successful build and the startup path is checked.

## Next engineering priorities

1. Re-run the build on a functioning runner and repair every concrete compiler/test failure reported.
2. Add a bootstrap test/guard ensuring every registered module instance is non-null and module registration is deterministic.
3. Add a clean startup smoke test and module-state report.
4. Implement durable trade escrow/recovery before enabling public trading.
5. Bring SmartSurvivalRPG parity gaps into the survival roadmap (hordes, supply drops, HUD/history, stamina actions).
6. Complete player shop/auction transactions and native player-facing menus.
7. Continue parity work by priority, not by copying whole third-party dependencies.

**Bottom line:** PlatinumBridge is becoming a standalone gameplay platform, not a bundle of old plugin JARs. The native architecture is the right direction, but feature parity and successful runtime verification are still incomplete.
