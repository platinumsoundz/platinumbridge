# PlatinumBridge — Current Plugin Benchmark

**Review date:** 2026-11-10  
**Branch:** \`feature/standalone-core\`  
**Purpose:** compare PlatinumBridge's intended native systems with real, maintained Minecraft plugins and platform APIs.  
**Evidence rule:** upstream documentation establishes documented capabilities, not that a particular server has the plugin installed or that PlatinumBridge has achieved parity.

## 1. Executive decisions

PlatinumBridge should be a strong native gameplay platform, not an attempt to replace every mature server tool. The best long-term design is:

- Native ownership for Platinum's own gameplay, profiles, progression, survival, economy, quests, items, marketplace and player UI.
- Optional adapters for mature external APIs.
- Keep specialist infrastructure external until a replacement has passed a separate acceptance and migration process.
- Compare complete player/staff journeys, not just feature names.
- Never copy code, assets or binaries from benchmark plugins without checking the exact source and licence.

## 2. Current upstream references checked

| Product / platform | Current evidence checked | What it does well | PlatinumBridge decision |
|---|---|---|---|
| Paper | [Developer documentation](https://docs.papermc.io/paper/dev/) and [API guides](https://docs.papermc.io/paper/dev/api/) | Official lifecycle, event, inventory, scheduling, persistent-data, plugin messaging and Folia/Paper guidance | Treat Paper API as the platform contract. Recheck API compatibility against the exact MineKeep runtime before release. |
| EssentialsX | [Official site](https://essentialsx.net/), [wiki](https://www.essentialsx.net/wiki/introduction), [downloads](https://essentialsx.net/downloads) | Broad utility suite; official site advertises 160+ commands. Homes, warps, kits, teleports, messaging, moderation and economy hooks | Recreate only the player journeys Platinum actually needs. Do not spend the project rebuilding every utility command. Official downloads page showed 2.22.1 development builds; the reviewed GitHub release page showed stable 2.22.0. |
| LuckPerms | [Official site](https://luckperms.net/), [usage](https://luckperms.net/wiki/Usage), [permissions](https://luckperms.net/wiki/Permissions) | Group inheritance, tracks, contexts, storage choices, web editor, permission inspection and API | Keep external as the specialist permission/group engine initially. Platinum's capability service remains its own least-privilege gate. Add an optional metadata/permission adapter later; do not create a competing partial group editor. Official site showed 5.5.87 at review time. |
| CoreProtect Community Edition | [Official docs](https://docs.coreprotect.net/), [API](https://docs.coreprotect.net/api/) | Block/container history, lookup, rollback/restore, undo, purge and an API for logging third-party changes | Retain as specialist world-history and rollback infrastructure. Platinum's economy/audit journal is not a substitute for world rollback. API docs identify API v13 and plugin v25.0+. |
| WorldGuard | [Official docs](https://worldguard.enginehub.org/en/latest/), [developer API](https://worldguard.enginehub.org/en/latest/developer/) | Regions, flags, spatial queries, protection checks and custom flags | Platinum claims are useful for its own property gameplay, but do not claim full WorldGuard parity. Add optional protection checks around block-changing gameplay and keep WorldGuard during migration. |
| Vault / VaultUnlocked | [VaultUnlocked project](https://modrinth.com/plugin/vaultunlocked) | Unified permissions, chat and economy provider API; VaultUnlocked describes itself as a modern fork with Paper/Folia support and enhanced APIs | Platinum can run its native economy without Vault. Add a deliberate optional Vault/VaultUnlocked provider bridge only if other installed plugins need to consume Platinum balances. Never make it a core dependency. |
| PlaceholderAPI | [Official wiki](https://wiki.placeholderapi.com/) | Placeholder consumption and expansion ecosystem, including developer APIs for providers | Keep native Platinum placeholder resolution. Add a separate optional expansion adapter so other plugins can read Platinum values; no hard dependency. |
| Geyser / Floodgate | [Geyser API](https://geysermc.org/wiki/geyser/api/), [Floodgate API](https://geysermc.org/crp/wiki/floodgate/api/), [setup](https://geysermc.org/wiki/geyser/setup/) | Platform identification, Bedrock connection metadata, forms and Bedrock-specific extensions | Keep protocol translation external. Platinum should detect platform capabilities and choose an appropriate UI renderer; Java inventory menus must not be assumed to be equivalent on Bedrock. |
| ViaVersion family | [Official documentation](https://docs.viaversion.com/) | Protocol translation and client-version compatibility | Keep external. Platinum should test supported client/server combinations and avoid claiming that protocol translation guarantees UI or item parity. |
| spark | [Paper profiling guide](https://docs.papermc.io/paper/profiling/) | Runtime profiling of tick time, CPU, memory and hot methods | Prefer the spark profiler bundled with modern Paper where available. Do not build a competing profiler; expose actionable Platinum module timings and diagnostics. |
| EconomyShopGUI | [Official documentation](https://wiki.gpplugins.com/economyshopgui) | GUI categories/subsections, item conditions, quantity and pricing controls, multiple currencies, discounts, transaction logs and Bedrock support | Platinum's shop should benchmark against these workflows: catalogue editing, quantity selection, confirmations, receipts, history and clear purchase failure states. |
| DeluxeMenus | [Official documentation](https://wiki.helpch.at/helpchat-plugins/deluxemenus) | Menu open/view/click requirements, conditional visibility, deny/success actions and configurable click actions | Platinum's menu needs capability-aware visibility, action-time permission checks, disabled reasons, confirmation, pagination, back/close behaviour and item movement protection. |
| AuraSkills | [Skills wiki](https://github.com/Archy-X/AuraSkills/wiki/skills), [API wiki](https://github.com/Archy-X/AuraSkills/wiki/api) | Skill XP sources, level rewards, stats, abilities and integration API | Platinum's eleven skill tracks are a foundation. Still benchmark skill trees, meaningful unlock rewards, stats, anti-farming and a public integration API. |
| EliteMobs | [Project page](https://www.blackspigot.com/resources/elitemobs.40090/) | Elite mobs, bosses, dungeons, arenas, adventures, events, loot and content packs | Platinum's mob/encounter systems need reusable templates, deterministic scaling, abilities, phases, loot, spawn budgets and recovery—not just custom mob names. |
| LevelledMobs | [Documentation](https://arcaneplugins.gitbook.io/levelledmobs-the-ultimate-mob-levelling-solution) | Composable level strategies/modifiers, display rules and custom drops | Benchmark deterministic spawn context, configurable scaling, caps, display and anti-farm safeguards. |
| DecentHolograms | [Official documentation](https://wiki.decentholograms.eu/) | Persistent clickable displays, pages, animations, per-player visibility and API | Keep as an optional specialist display tool unless native persistent displays become a clear product requirement. |
| SimpleScore | [Project page](https://modrinth.com/plugin/simplescore) | Conditional and animated scoreboards with stable presentation | Platinum HUD needs a single owner/coordinator for sidebar, boss bars, action bars and nameplates, with priorities and coexistence rules. |

### Version observations

These are version facts from the upstream pages at the review date, not claims about MineKeep's installed versions:

- LuckPerms official homepage displayed **5.5.87**.
- EssentialsX downloads displayed **2.22.1-dev+24-49a2f10**; its reviewed release page identified **2.22.0** as the latest stable release.
- CoreProtect API documentation described **API v13** and plugin **v25.0+**.
- VaultUnlocked's project page listed compatibility through Minecraft **26.3** and had been updated two months before this review.
- Paper's current developer documentation includes the modern lifecycle, inventory, persistent-data and scheduler API guides.
- Geyser's current setup guidance references Java server acceptance at **26.3** for the described current setup. This is not a reason to change the MineKeep server version without a separate compatibility test.

## 3. PlatinumBridge comparison and gaps

| Platinum area | Existing source foundation | Benchmark gap / required acceptance |
|---|---|---|
| Main menu | Nether Star menu, central page dispatch, custom inventory holder, protected menu key | Verify every page opens and every click is safe. Add action-level tests, visible disabled reasons, and Java/Bedrock renderer parity. |
| Commands | Large command root plus \`/menu\` and console diagnostics | Add consistent help/tab completion and ensure failures produce useful diagnostics instead of generic command exceptions. |
| Permissions | Named capabilities mapped to granular Bukkit permission nodes | Verify every action rechecks permission; test role hierarchy, moderator boundaries, VIP separation and LuckPerms coexistence. |
| Profiles | UUID-based profile store, versioned data, backups and autosave | Crash/restart/corruption tests, bounded I/O, backup restore and offline-profile indexing before scale. |
| Skills/progression | Eleven skill catalogue, XP sources, progression and character builds | Complete unlock tree, clear rewards, respec UX, anti-farming and source cooldown review. |
| Economy | Native provider, journal, atomic transfers, receipts and reconciliation | Run crash/replay/duplicate/retry tests; publish an optional provider API if external plugins should use Platinum balances. |
| Shop/marketplace | Native catalogue, purchase service, player listings/offers, escrow records and mailbox | Full quantity/confirmation/admin editing/conditions/history journeys; test item identity, inventory-full delivery, restart and concurrent purchase. |
| Combat/mobs | Combat service, tags, boss phases, mob profiles/behaviours and budgets | Compare full EliteMobs/LevelledMobs behaviour; prove spawn caps, targeting, scaling, loot, protection checks and cleanup under load. |
| Properties/world | Native player claims and spawn-village region safety | Do not treat claims as complete WorldGuard parity. Verify every block interaction, explosions, pistons, fluids, hoppers, entity griefing and third-party protection hooks. |
| HUD | Sidebar, action bar, boss bar, nameplate and tracker foundations | Test priority arbitration, plugin coexistence, no flicker, per-player privacy, world changes and Bedrock display fallbacks. |
| Integration | Plugin inventory, service discovery and ViaVersion observation | Metadata discovery cannot infer every plugin's feature set or safely decide that a native replacement is equivalent. Each adapter needs explicit plugin/version/API support, feature-level health and safe ownership handover. |

## 4. High-value gaps discovered for the next acceptance passes

1. **Menu failure reporting:** the \`/platinum\` root route previously dereferenced the menu service without a null check; a failed menu bootstrap could therefore become a command exception. The route now reports a clear unavailable state. The shared player-menu entry point also records rendering failures and reports them to the player. This improves diagnosis; it does not prove the menu now renders correctly.
2. **Real menu testing:** the existing \`/platinum debug test menu\` is a static prerequisite/layout check. It does not construct the GUI, simulate clicks, or validate all page handlers. Batch 18 must add/perform real inventory acceptance.
3. **Plugin inventory limits:** Bukkit metadata and ServicesManager discovery are useful for cataloguing plugins, commands, permissions and registered service types. They cannot infer every plugin's feature set or safely decide that a native replacement is equivalent. Feature takeover must use tested adapters and explicit approval.
4. **Current API compatibility:** the build targets Paper API 26.1.2 while MineKeep's previously reported server runtime was Paper 26.2. Confirm the exact host build and Java runtime against a disposable Paper server before upgrading API targets or using newer APIs.
5. **Specialist infrastructure:** LuckPerms, CoreProtect, WorldGuard, Geyser/Floodgate, ViaVersion and spark solve mature operational problems. Keep them external until a specific, proven reason exists to replace them.
6. **Repository hygiene:** tracked \`server/\` world/runtime files and \`libs/\` plugin binaries are historical/reference material, not Gradle dependencies. Preserve them; verify backup, provenance and licence before any removal or redistribution.

## 5. Required benchmark method for future batches

For every major feature:

1. Select at least one maintained upstream product with official documentation.
2. Record its documented user workflow, staff workflow, permissions, configuration, APIs, persistence, compatibility and recovery.
3. Compare current Platinum source and tests against each behaviour.
4. Mark each item as **matched**, **partial**, **missing**, **not applicable** or **not verified**.
5. Implement only original Platinum-owned code and approved integration contracts.
6. Add tests for normal, invalid, denied, retry, persistence/restart and failure cases.
7. Verify Paper runtime and actual Java/Bedrock player journeys before marking it working.

A feature is not complete because it has a class, config key, menu icon or a passing unit test alone.
