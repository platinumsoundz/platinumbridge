# PlatinumBridge Integration Capability Matrix

**Status:** Source-level capability audit; runtime compatibility and installed-plugin parity are unverified.
**Reviewed ref:** `docs/fresh-server-gradle-foundation`
**Scope:** Read-only inspection of bridge implementations, manager registration and plugin descriptor. No Java source was changed.

## 1. Adapter inventory

| Adapter | External API actually called? | Current behaviour in source | Registration / activation | Assessment |
|---|---|---|---|---|
| AuraSkills | Yes — AuraSkills API types and user/skill/stat registry | Reads skill levels and stats; listens for skill-level-up; caches combined skill levels; can grant gold ingots as a reward provider | Created by BridgeManager; listener registers only if AuraSkills or Celest combat detected; provider registration is unconditional | Real API integration, but provider registration currently depends on RewardsManager already existing |
| CelestCombat | No named API; checks plugin name and Bukkit metadata | Treats metadata keys `combat-tagged` / `tagged` as combat state; clears cached combat state on quit | BridgeManager creates it; listener registers unconditionally | Detection/event adapter, not a verified API integration; plugin-name mismatch risk |
| EconomyShopGUI | Vault Economy API only; no EconomyShopGUI API | Pays killer a calculated reward on entity death | BridgeManager creates it; listener registration follows an unchecked service lookup | Misnamed/mis-scoped integration; null registration can throw before listener registration |
| EliteMobs | No EliteMobs API in this class | Watches inventory titles containing “Custom Upgrade”, “Elite Shop” or “Upgrade”; blocks click below a cached power threshold | BridgeManager creates it; listener registers unconditionally | Bukkit GUI heuristic, not an EliteMobs API hook; title changes can break it or affect unrelated menus |
| EssentialsX | Yes — EssentialsX plugin interface/classes | Reads nickname, AFK status and home count | BridgeManager creates it; no listener | Genuine API lookup, but getters assume a valid player/user result |
| HereNavy | No HereNavy API | Registers join listener; adds a fixed 15 to cached skill points when plugin is present, otherwise zero; can grant cod for a maritime trigger | BridgeManager creates it; listener and reward provider register regardless of plugin presence | Mostly placeholder/simulated integration; arbitrary fixed value and no event from HereNavy |
| LevelledMobs | No LevelledMobs API | Multiplies player-caused entity damage by cached Elden multiplier when plugin is detected | BridgeManager creates it; listener registers unconditionally | Bukkit event modifier gated by plugin presence; can stack with other damage modifiers |
| MiningBoost | No MiningBoost API | Writes fixed 2.5 into the player's mining-boost cache on every block break | BridgeManager creates it; listener registers unconditionally | Placeholder behaviour; not a read/write integration with MiningBoost and not an actual calculated boost |
| QuestAccept | Yes — EliteMobs `QuestAcceptEvent` | Reflectively tries quest ID/name getters and stores accepted-quest metadata | BridgeManager creates it; listener registers unconditionally | Real event dependency but reflection-based quest identity is fragile |
| QuestComplete | Yes — EliteMobs `QuestCompleteEvent` | Reflectively resolves quest identity then removes corresponding metadata next tick | BridgeManager creates it; listener registers unconditionally | Real event dependency; event/API version and identity matching need runtime tests |
| RPGTools | No RPGTools API | Blocks Netherite main-hand interaction when cached blended power is below 10 | BridgeManager creates it; listener registers unconditionally | Generic Bukkit rule, not a verified RPGTools integration |
| SimpleSurvivalRPG | No SimpleSurvivalRPG API | On join, scales max health to 20 × cached Elden multiplier when plugin detected; can grant cooked beef for a milestone trigger | BridgeManager creates it; listener and reward provider register regardless of plugin presence | Mixed: generic Bukkit attribute mutation plus placeholder reward provider; can conflict with other health systems |
| SkillTree | No SkillTree API or event | Registers a reward provider that can grant experience bottles for a named trigger | BridgeManager creates it; provider registration unconditional | Reward stub only; no observed trigger source or SkillTree API integration |
| TreeChopper | No TreeChopper API or event | Logs a “hooked” message only | BridgeManager creates it | Placeholder/no-op |
| VeinMiner | No VeinMiner API or event | Logs a “hooked” message only | BridgeManager creates it | Placeholder/no-op |
| VaultBridge | Yes — Vault Economy service API | Finds economy provider and grants currency for every trigger if called | Exists in source but is not included in BridgeManager's adapter array | Real but currently unwired; broad `shouldReward()` returns true for every trigger |
| DecentHologramsBridge | Yes — DecentHolograms DHAPI | Can create/update persistent holograms | Exists in source but is not included in BridgeManager; its `setup()` is not called by inspected bootstrap | Real but currently unwired |

## 2. Manager and lifecycle findings

- BridgeManager creates 15 adapters. It does not create VaultBridge or DecentHologramsBridge.
- It calls `bridge.init()` and only adds the bridge to its active list after init returns. If init registers a Bukkit listener and then throws, that partially initialized listener is not in the shutdown list.
- AuraSkillsBridge, HereNavyBridge and SimpleSurvivalRPGBridge register themselves with RewardsManager during init. This makes the current startup ordering important: RewardsManager must exist before BridgeManager initializes them.
- Several adapters register listeners even when their external plugin is absent. Some listeners are guarded by `isHooked`; others continue to apply Platinum rules regardless of plugin presence.
- `reload()` shuts down and reinitializes adapters, but there is no visible provider unregister method and listener registrations are not explicitly removed per adapter. Repeated reloads risk duplicate listeners/providers.
- BridgeManager registers a new PlaceholderAPI expansion on each init when PlaceholderAPI is present. No unregister/replace handling is visible in this manager.
- `disable()` implementations are mostly empty. The interface has no standard registration handle, rollback hook or readiness result.
- `System.out.println` is used by multiple adapters instead of the plugin logger, and several messages claim a successful “hook” despite no external API being called.
- CelestCombat checks the plugin name `CelestCombatPro`, while `plugin.yml` declares soft dependency `CelestCombat-Pro`. Confirm the actual installed plugin's internal name before relying on detection.
- QuestAcceptBridge and QuestCompleteBridge directly import EliteMobs event classes, but EliteMobs is only a soft dependency. This can create class-loading/linkage risk when the plugin/API is absent or incompatible, depending on when the JVM resolves those types.
- EconomyShopGUIBridge calls `getRegistration(Economy.class).getProvider()` without checking whether a registration exists. Its listener is registered after this dereference, so a missing Vault economy service aborts init.
- VaultBridge's broad reward predicate would deposit money for every trigger if wired into RewardsManager; this must be narrowed before activation.
- Reward-provider examples grant inventory items without checking the returned leftover map, so full inventories can lose overflow rewards.

## 3. Descriptor and dependency implications

- `plugin.yml` declares AuraSkills and PlaceholderAPI as hard dependencies. Their absence prevents the plugin from being treated as a normal optional-adapter configuration.
- The descriptor lists CelestCombat-Pro, LevelledMobs, EliteMobs, RPGTools and other integrations as soft dependencies, but source-level optionality is inconsistent.
- Directly imported third-party types include AuraSkills, PlaceholderAPI, Vault, EssentialsX, DecentHolograms and EliteMobs event classes.
- Several adapter classes are named after plugins without importing or calling those plugins' APIs. Do not count them as completed integrations or promise feature parity based on the adapter class name.
- The local `libs/` folder is a build-time inventory, not evidence that a JAR is installed on MineKeep.

## 4. Recommended integration architecture (design only)

1. Separate **API adapters** (compile/runtime linkage to a supported public API) from **Bukkit event policies** (Platinum-owned rules reacting to ordinary server events) and **placeholders/no-op stubs**.
2. Give every adapter explicit states: unavailable, detected, initializing, ready, degraded, failed, shutting down.
3. Have init return a registration/cleanup handle or use a lifecycle context that tracks listeners, tasks, services and expansions as they are created. Roll back partial init on failure.
4. Make optional integrations truly optional at class-loading boundaries. Avoid direct references to optional API classes from always-loaded classes.
5. Register and unregister reward providers by stable ID; validate trigger ownership and make grants idempotent.
6. Resolve economy providers safely and define one authoritative economy path. Do not activate both a direct Vault reward provider and a separate mob-kill economy listener without a deduplication policy.
7. Log detected plugin name/version/API capability accurately. Never log “hooked successfully” for a presence check or a no-op.
8. Add integration contract tests with absent, present-compatible, present-incompatible and partially failing plugin scenarios.

## 5. Evidence still required

- Current MineKeep installed-plugin names, versions and enabled/disabled status.
- Supported API versions and upstream documentation/source for each actual API import.
- Whether the HereNavy, MiningBoost, RPGTools, SkillTree, TreeChopper, VeinMiner, CelestCombat and EliteMobs GUI behaviours are intended custom Platinum rules or intended external integrations.
- Which economy provider and reward triggers are authoritative.
- Runtime verification against the chosen Paper/Java target.

**Approval boundary:** Audit and proposed design only. No adapter was wired, disabled, renamed or rewritten. No dependency, descriptor, production plugin or server configuration was changed.
