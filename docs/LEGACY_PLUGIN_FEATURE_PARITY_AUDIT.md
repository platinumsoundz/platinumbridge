# Legacy Plugin Feature-Parity Audit

**Branch:** `feature/standalone-core`  
**Audit date:** 2026-11-09  
**Purpose:** Reconcile the historical PlatinumSurvival plugin ecosystem against the current standalone Platinum implementation.  
**Evidence level:** Source-tree review and historical startup/plugin discussion. The supplied `server.properties` does not contain a plugin inventory. Exact live MineKeep plugin versions and current installation state remain unverified.

## Executive finding

**No: Platinum does not yet replace every feature from the former server ecosystem.** The standalone foundation is real and several core systems have native implementations, but a number of replacements are partial, configuration-only, prototypes, or not started.

The migration rule remains: no external gameplay-plugin dependency in the final Platinum JAR. Paper API and MineKeep's managed Java/Bedrock connection infrastructure are platform services, not gameplay dependencies. This audit does not authorise removing plugins from the live server.

Status meanings:
- **Implemented foundation** — first-party code exists and has meaningful behaviour, but may still need testing/hardening.
- **Partial** — only some of the former plugin's feature set is represented.
- **Missing** — no equivalent native feature has been verified in the current branch.
- **Infrastructure / retain outside Platinum** — server/platform responsibility, not a feature that Platinum should absorb.
- **Not a genuine old integration** — previous adapter was a stub/heuristic rather than a real implementation of that plugin's API.

## 1. Historical plugin inventory and parity

| Former plugin / component | What it contributed or was intended to contribute | Current Platinum replacement | Status / remaining work |
|---|---|---|---|
| **AuraSkills** | Skills, levels, XP, stats, skill progression and placeholders | Native 11-skill catalogue (archery, fighting, defense, farming, foraging, mining, fishing, excavation, agility, alchemy, enchanting), profile-backed XP/levels and gameplay XP events | **Partial.** Core skills work exists. Full skill trees, unlock choices, broad attribute/stat system, mana, wisdom, luck, regeneration, toughness, critical stats and migration of old AuraSkills data are not complete. |
| **AuraMobs** | Custom/modified mobs and RPG encounters (exact old config needs recovery) | Blood Moon currently buffs newly spawned hostile mobs; no general mob framework verified | **Missing / very partial.** Need native mob definitions, levels, scaling, variants, loot, spawn rules, bosses and encounter controls. |
| **SkillTree** | Skill-tree progression, unlocks and rewards | Native skills plus progression unlock service and ability-unlock configuration foundation | **Partial.** No complete graphical branching skill-tree UI, prerequisites, respec, unlock economy or full reward catalogue verified. Historical SkillTree adapter was only a reward-provider stub. |
| **SmartSurvivalPlugin / SimpleSurvivalRPG** | Survival needs, environmental hazards, injuries/conditions and RPG survival features | Native thirst, stamina, temperature, bleeding, fractures, broken arm, sprains, concussion, infection, food poisoning, medical items, Blood Moon and Acid Rain | **Partial.** Good survival foundation, not full parity. Needs stationary acid-rain exposure checks, contamination, fever, immunity, natural healing, shelter/protection, treatment recipes/stations, event visuals and more world events. |
| **RPGTools** | RPG gear/tools and associated restrictions/features (exact old configuration required) | Platinum Sword and Sleeve prototype identity systems; native item identity service | **Partial.** Only the approved Platinum Sword and Sleeve prototype are in current test scope. No general RPG gear catalogue, item affixes, tool progression or RPGTools migration. |
| **EliteMobs** | Elite mobs, custom encounters, quests, upgrades/shops and rewards | Blood Moon mob buffs and native content registry foundation | **Missing / partial.** No complete elite mob, boss, quest, upgrade or encounter engine. Old adapter only inspected inventory titles and blocked clicks; it did not use the EliteMobs API. |
| **LevelledMobs** | Mob levels, scaling and level-aware combat | Combat service and skill progression exist, but no verified native mob-level engine | **Missing.** Need mob level generation, health/damage scaling, level display, configurable spawn regions and loot/reward scaling. |
| **CelestCombat-Pro** | Combat tagging/log-out punishment, safe zones/claim forcefields, flight/Elytra and command restrictions, pearl/trident anti-glitch/cooldowns, newbie protection, kill rewards and death effects | Native combat service and Platinum Sword damage modifier; some event/reward foundations | **Partial.** Combat tagging/timers, logout punishment, safe-zone/claim integration, command/flight restrictions, pearl/trident rules, newbie protection, kill rewards and death effects are not all implemented. Historical bridge did not call a real Celest API; it inferred combat state from metadata. |
| **Titan Economy** | Balances, transaction economy, category marketplace, buy/sell prices and special products | Native YAML economy provider, balance/money commands, shop service and a 54-slot shop UI foundation; marketplace rebuild specification documented | **Partial.** Product catalogue currently empty by default. Full category navigation, buy/sell, transaction history, receipts, price controls, auto-sell chest, spawners, beacon buffs and other special mechanics are not complete. Old prices are reference only, not approved balance values. |
| **EconomyShopGUI** | Graphical category shop and item buy/sell | Native Platinum menu/shop and ShopService purchase path | **Partial.** Basic purchase transaction exists; full original catalogue, sell flow, category/product UI, confirmation screens, economy audit and special product mechanics remain. |
| **Vault** | Economy service bridge used by other plugins | Native Platinum economy provider/service | **Implemented foundation as a replacement, not Vault compatibility.** Platinum no longer needs Vault. Any other plugin that still requires Vault will not automatically use Platinum's economy. |
| **Essentials / EssentialsX** | Homes, warps, spawn, teleport requests, kits, utility commands, AFK, nicknames, moderation utilities and related features | A few player/admin commands and profile foundations | **Mostly missing.** The old Essentials bridge read nickname, AFK and home count only. Need decide which utilities belong in Platinum; not every Essentials feature should automatically be recreated. |
| **EssentialsChat / DeluxeChat** | Chat formatting, prefixes, channels and message presentation | No complete native chat ownership system verified | **Missing.** Need chat formatting, rank/prefix integration, channels, moderation filters and Java/Bedrock formatting policy if desired. |
| **LuckPerms** | Permission groups, inheritance, contexts and role management | Platinum has `platinum.admin` and `platinum.developer` permissions in plugin.yml | **Not a replacement.** Keep a dedicated permissions platform unless a complete native permission system is explicitly designed. Platinum's two permissions do not replace LuckPerms groups/ranks. |
| **DeluxeMenus** | Original Platinum Hub, Player Status, shop, skills, mobs, essentials and other graphical menu layouts | Native PlatinumMenu with Nether Star entry, survival page and 54-slot shop screen | **Partial.** The main menu and survival page exist, but original layouts and navigation have not been faithfully reconstructed. Need preserve the supplied designs rather than flatten them into generic menus. |
| **SimpleScore** | Sidebar scoreboard and display layouts | Internal placeholder resolver and UI coordinator for actionbar/title/bossbar | **Partial / renderer gap.** Scoreboard configuration exists but no full sidebar renderer has been verified. Tab list and nametag composition are also not complete. |
| **PlaceholderAPI** | Shared placeholder expansion for other plugins | Internal `%platinum_...%` resolver | **Implemented internally, not as a PlaceholderAPI expansion.** This is correct for standalone operation, but other external plugins cannot consume these tokens without an optional compatibility adapter. |
| **DecentHolograms** | Persistent world holograms | No native hologram renderer verified | **Missing.** Need decide on floating text/display entities, persistence, editing UI and chunk lifecycle. Old bridge existed but was not wired into the active manager. |
| **VeinMiner** | Mine connected ore/block veins | No native vein-mining engine verified in current standalone modules | **Missing.** Need block matching, limits, tool durability, permissions, protection checks, anti-exploit and XP accounting. Old adapter was a no-op. |
| **TreeChopper** | Fell connected tree/log structures | No native tree-felling engine verified | **Missing.** Need tree detection, limits, leaves/log validation, durability, protection checks and anti-exploit. Old adapter was a no-op. |
| **MiningBoost** | Mining multipliers/boosts | Mining skill XP exists; mining-boost placeholder is not a complete boost system | **Missing / partial.** Need real timed/permanent boost sources, stacking rules, affected block/value definitions, UI and expiry. Old bridge only wrote a fixed 2.5 cache value on block break. |
| **DeadChest** | Death inventory storage/recovery | No native death-chest/mailbox system verified | **Missing.** Need death capture, secure storage, expiry, ownership, protection, retrieval UI and recovery after restart. |
| **Multiverse-Core** | Multiple worlds and world management | Paper world APIs only; no Platinum world-management module | **Infrastructure / optional server plugin.** Do not recreate world creation/management unless the project requires it. |
| **WorldEdit** | Large-scale world editing | No equivalent native feature | **External administration tool.** Keep outside Platinum; not a gameplay replacement target. |
| **WorldGuard** | Region protection and flags | No full region-protection engine verified | **External protection service.** Keep outside Platinum or deliberately choose a separate protection integration. Do not claim safe-zone/claim parity without it. |
| **Chunky** | Chunk pre-generation | No native equivalent | **Infrastructure / admin tool.** Not a Platinum gameplay feature. |
| **CoreProtect** | Block/container logging and rollback | Platinum audit log is for Platinum-owned actions, not world-history rollback | **Not a replacement.** Keep dedicated world audit/rollback protection unless a full equivalent is built. |
| **DynamicLights** | Client-side dynamic lighting | No native equivalent verified | **Client-side cosmetic feature.** Could require resource-pack/client support; not part of current core. |
| **HorseGuard** | Horse ownership/protection controls | No native equivalent verified | **Missing if still desired.** Needs ownership, theft prevention, access and death/transfer rules. |
| **Tebex** | Donations, web store and payment delivery | Native economy/shop only | **Not a replacement.** Payment processing, web store, entitlements and verified donation fulfilment are not implemented by the in-game economy. |
| **Skript** | Custom server scripts and event automations | Native Java modules replace only features explicitly ported | **Unknown / not parity-mapped.** Need inventory of active scripts before deciding what to port. |
| **HereNavy** | Historical server plugin; exact product/config feature set not yet recovered | No HereNavy dependency or native maritime module | **Not currently required based on old bridge evidence.** The former HereNavyBridge did not call a HereNavy API: it added a fixed 15 to cached skill points on join when detected and offered a cod reward for a trigger, but no real HereNavy event source was connected. This was a stub, not feature parity. Need recover the actual HereNavy plugin identity/config/commands before asserting what it did. |
| **CMILib** | Shared library dependency for other plugins | No Platinum dependency | **Not needed by standalone Platinum.** |
| **ProtocolLib** | Packet-level API used by other plugins | No Platinum dependency verified | **Not needed for current core.** Revisit only if a concrete packet-level feature requires it. |
| **Kotlin** | Runtime/library dependency for plugins written in Kotlin | No Platinum dependency | **Not needed by standalone Platinum.** |
| **LagFixer / spark** | Performance diagnostics/optimisation | No complete replacement | **Server operations tooling.** Keep appropriate host/admin diagnostics outside Platinum. |
| **PluginPortal** | Plugin installation/management | No Platinum feature | **Hosting/admin infrastructure.** |
| **ViaVersion** | Protocol-version compatibility | No Platinum feature | **Infrastructure.** |
| **Geyser / Floodgate** | Java/Bedrock proxy and identity support | Platinum platform module provides client-platform detection foundations | **Infrastructure remains external.** Platinum should be Bedrock-aware, not replace the proxy/translator. |
| **CatchUpAddon** | Exact installed add-on role not confirmed | No mapped native equivalent | **Unknown.** Need identify its plugin description/config before mapping. |

## 2. Existing Platinum systems confirmed in the current branch

The current source tree contains these first-party foundations:

- Module lifecycle/registry and configuration loading.
- UUID player profiles with periodic autosave.
- Native level progression and unlock-service foundation.
- Eleven configurable skills and event-based XP awards.
- Native economy provider and balance/admin money commands.
- Native shop catalogue loader and purchase transaction path.
- Stable item identity service and Platinum Sword.
- Combat modifier pipeline.
- Ability service and movement-ability migration path.
- Existing legacy movement handlers remain in the code; ability-engine migration is opt-in and disabled by default in configuration.
- Sleeve registry, loadout and item factory; Sleeve module is disabled by default and remains a developer sandbox.
- Platform/client detection foundation.
- UI coordinator for actionbar, titles and bossbars; this does not yet prove scoreboard/tab/nametag/hologram parity.
- Audit log service.
- Internal placeholder resolver.
- Survival module with thirst, stamina, temperature, injuries, infection, food poisoning, medical supplies, Blood Moon and Acid Rain.
- Main Nether Star menu, survival page and a native 54-slot shop screen.

These are code-presence findings, not successful runtime verification. The branch still needs a successful Java 25 / Paper 26.1.2 build and clean-server tests.

## 3. Important gaps and design decisions

### A. Do not treat every former plugin as something Platinum must absorb

Keep dedicated infrastructure and admin tools where they are better suited:
- Geyser/Floodgate and MineKeep's Java/Bedrock proxy.
- WorldEdit, WorldGuard, CoreProtect and Chunky unless a specific native requirement emerges.
- LuckPerms unless a complete permissions/rank system is deliberately designed.
- Tebex or another payment provider for actual external payments.
- Performance diagnostics and host management tools.

The goal is one standalone **gameplay plugin**, not one plugin that reimplements the entire server host and admin toolchain.

### B. Feature parity priorities

1. **Core survival and world events:** finish SmartSurvivalRPG-style survival, fix periodic Acid Rain exposure, add contamination/fever/immunity/natural healing/shelter and medical recipes, then expand world events.
2. **RPG progression:** finish skill trees, attributes, unlocks, rank/job decisions and old-data migration.
3. **Mobs and encounters:** implement native mob levels, elite variants, bosses, spawn rules, loot and quests.
4. **Combat rules:** implement combat tags, logout punishment, safe zones, newbie protection, cooldowns, pearl/trident protections and kill/death rewards.
5. **Marketplace:** recreate the old Titan Economy categories and DeluxeMenus shop UX, with buy and sell, history, receipts and properly implemented special products.
6. **Movement and tools:** reconcile the legacy double-jump, air dash, floor slide, combat roll, grapple and crossbow behaviours; then implement vein mining, tree felling and real mining boosts.
7. **Server utility and social:** decide which Essentials commands, chat features, homes/warps/teleports and horse protections are wanted.
8. **UI and world presentation:** complete scoreboard, bossbar rotation, tab/nametag policy, holograms and full graphical menu recreation.

### C. HereNavy evidence requirement

The old adapter is not reliable evidence of HereNavy's actual features. Before building a maritime module, recover its exact plugin name/vendor, plugin.yml metadata, configuration, commands and the server log lines showing it enabled. Do not invent a feature set from the adapter's cod reward or fixed skill-point placeholder.

### D. Data migration

Do not silently discard or overwrite old player balances, AuraSkills levels, ranks, homes, inventories or other plugin-owned data. Each data family needs an explicit owner, import format, preview/dry-run, conflict policy and rollback plan. The current branch has not demonstrated a complete migration from the former plugins.

## 4. Server properties supplied on 2026-11-09

The supplied `server.properties` is server configuration, not a plugin list. It confirms:
- Java server port 25565, max players 10, Easy difficulty, Survival default gamemode.
- `online-mode=false`, which may be intentional behind MineKeep's proxy; do not change without host confirmation.
- RCON enabled and management server configured. Credentials were exposed in the chat message and must be rotated.
- Whitelist disabled; view and simulation distance are both 10.

These settings do not establish which plugins are currently installed or enabled. Obtain the live plugin inventory and versions from a safe read-only MineKeep plugin list before any live migration or removal.

## 5. Release gates

Platinum is not ready to replace the old plugin stack until:
- Java 25 / Paper 26.1.2 compilation succeeds.
- Automated unit/integration tests pass.
- A clean test server boots with only Platinum plus required server infrastructure.
- Each migrated feature passes gameplay acceptance tests.
- Java and Bedrock UI/gameplay paths are checked.
- Old player data has a tested migration or explicit decision not to migrate.
- No live plugin is removed until its replacement is accepted by the owner.

**Bottom line:** The standalone foundation has advanced substantially, but we do not have everything yet. This audit is the parity checklist; it prevents us from calling a plugin "replaced" merely because a similarly named module or adapter exists.


## Native gathering follow-up — 2026-11-12

The historical VeinMiner and TreeChopper rows above are superseded for source presence by the current feature/standalone-core implementation. A bounded native GatheringChainService now handles connected ore mining and tree felling, and Woodcutter has been added to the profession catalogue. See Gathering Feature Parity Review for the upstream source/licence comparison and exact implementation limits.

This is **Implemented (unverified)**, not feature parity or release readiness: physical tree-fall animation, leaf cleanup, auto-replanting, advanced protection classification, custom ore whitelists and live MineKeep acceptance remain open. The upstream GPLv3 VeinMiner source was inspected for design comparison but not copied. No third-party gameplay JAR has been added as a runtime dependency.
