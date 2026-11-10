# Legacy plugin and repository scope audit

**Status:** Read-only source/repository audit  
**Reviewed ref:** `feature/standalone-core`  
**Date:** 2026-11-10  
**Purpose:** Establish what the current repository proves about legacy plugins, integration code, server files and world scoping before designing runtime adapters.

## 1. Executive findings

1. The active standalone descriptor at `src/main/resources/plugin.yml` has no hard or soft gameplay-plugin dependencies. PlatinumBridge is currently described as a standalone Paper plugin.
2. The active `src/main/java` tree contains no `integration` or `bridge` source package matching the historical adapter inventory. The old integration-centric design is therefore reference material, not an active adapter implementation in this branch.
3. `docs/INTEGRATION_CAPABILITY_MATRIX.md` describes an earlier integration branch/ref (`docs/fresh-server-gradle-foundation`) and must not be treated as a verified inventory of current active source.
4. The `libs/` directory contains 52 legacy/reference JARs. Its README explicitly says they are not Gradle/Maven runtime dependencies and are retained for reference/migration analysis. Their presence does not prove installation, API compatibility, licence rights or runtime activation.
5. The Git tree contains 493 paths under `server/`, including world data, server configuration and cached runtime/library files. These are tracked repository content, not evidence of the current MineKeep server state. Do not edit, upload, restore or use these as the live world.
6. The repository tree query found no plugin JARs under `server/plugins/`. This does not establish which plugins are currently installed on MineKeep; only a current MineKeep plugin inventory can prove that.
7. Current `config.yml` has module/feature switches but no explicit world-to-profile mapping or feature-provider ownership registry.
8. The current source therefore does not yet implement the approved two-profile ownership model. The first implementation should be a small, testable world-profile/feature-ownership foundation—not a bulk adapter port.

## 2. Evidence from active branch

### 2.1 Plugin descriptor

Current file: `src/main/resources/plugin.yml`

- Plugin name: `Platinum`.
- Version: `0.1.0-test`.
- Main class: `com.platinum.Platinum`.
- Declares `platinum.admin`, `platinum.developer` and moderator capabilities.
- Declares `platinum` and `menu` commands.
- Declares no `depend` or `softdepend` section.

**Implication:** The active standalone branch does not require AuraSkills, PlaceholderAPI, Vault, EssentialsX, LuckPerms, WorldGuard or other gameplay plugins through its descriptor. This is consistent with the standalone-first direction.

### 2.2 Current configuration

Current file: `src/main/resources/config.yml`

- Contains core module switches for profiles, adventure, vehicles, quests, community, marketplace, properties, abilities, movement, mobs, combat, economy, shop, skills, professions, survival and related modules.
- Contains feature-level switches and safety defaults (for example trade escrow remains unverified/disabled, Forge interactions remain disabled, mob scaling is disabled).
- Contains no declared `world-profiles`, world assignment list, provider registry or adapter ownership configuration in the inspected file.

**Implication:** Existing module switches are not a substitute for world scoping. A feature being enabled at module level must not be assumed to be safe to activate differently in two worlds.

### 2.3 Active source tree

The recursive Git tree for `feature/standalone-core` returned no source paths under `src/main/java/` matching `integration` or `bridge`. Native economy and profile/progression services are present, but there is no active compatibility adapter package to extend directly.

**Implication:** Build a small adapter contract and ownership registry around existing native services. Do not copy the historical bridge classes wholesale.

### 2.4 Historical integration capability matrix

`docs/INTEGRATION_CAPABILITY_MATRIX.md` identifies its reviewed ref as `docs/fresh-server-gradle-foundation`. It documents historical adapters such as AuraSkills, CelestCombat, EconomyShopGUI, EssentialsX, LevelledMobs, EliteMobs, PlaceholderAPI, Vault and others, including several placeholder/no-op behaviours and lifecycle risks.

Important historical findings worth preserving as review warnings:
- some classes called “bridges” did not call the named plugin's API;
- several listeners/providers registered even when the external plugin was absent;
- adapter reload did not clearly unregister listeners/providers/expansions;
- optional third-party API imports could create class-loading risks;
- EconomyShopGUI/Vault service lookup could fail when no provider was registered;
- reward providers could duplicate or lose rewards on inventory overflow;
- a plugin-name mismatch was recorded for CelestCombat.

These findings are historical source-review evidence, not proof that the same code exists in the current standalone branch.

### 2.5 Legacy reference libraries

`libs/README.md` states that the directory is reference material and is not added to Gradle or Maven classpaths. The active tree contains 52 JARs in `libs/`.

**Implication:** Before any adapter is selected, record exact plugin identity, version, public API, provenance and licence. Do not bundle, shade, decompile-copy or install these JARs as part of this work.

### 2.6 Tracked server/world files

The active Git tree includes 493 paths under `server/`, including:
- `server/world`, `server/world_nether` and `server/world_the_end` data;
- Paper/Bukkit configuration;
- cached Minecraft/runtime libraries and server files;
- other server state such as bans and console history.

The tracked world is repository content. It is not confirmed as the Owner's current live world or a safe staging copy.

**Implication:** Treat this directory as sensitive historical/runtime material. Do not use it as the target for two-world development or modify it during architecture work. A future staging test must use an explicit disposable backup/copy with clear provenance.

### 2.7 Current plugin installation evidence

No `.jar` paths were found beneath `server/plugins/` in the inspected Git tree. The historical `libs/` folder is separate and does not prove installation.

**Implication:** The actual MineKeep plugin list and versions remain unknown from this repository audit. The user-provided server console/plugin inventory must be used for that check when requested; do not infer installation from names in docs or `libs/`.

## 3. Preliminary scope classification

Until the actual installed plugin versions and configs are supplied or inspected, classify all candidates as **unknown scope**. Unknown must be treated as server-global for conflict prevention.

| Candidate | What current repo evidence supports | Scope classification now | Safe next step |
|---|---|---|---|
| AuraSkills | Historical reference JAR and old integration review; no active adapter in current source | Unknown | Confirm current installation/version/API and whether old-world progression depends on it |
| PlaceholderAPI | Historical reference/integration docs; no active hard dependency in current descriptor | Unknown | Optional consumer compatibility only; do not make it a core requirement |
| Vault/economy provider | Historical integration review; native Platinum economy exists in active source | Unknown | Identify the actual authoritative legacy wallet/provider before any economy adapter |
| EconomyShopGUI | Historical reference JAR/docs; no active dependency in descriptor | Unknown | Confirm installation and whether it shares a global economy provider |
| EssentialsX | Historical reference/integration review; no active dependency in descriptor | Unknown | Identify required utilities and actual plugin configuration |
| LuckPerms | Documented as specialist external permission infrastructure | Unknown | Keep as external authority unless actual scope/API is audited |
| WorldGuard | Historical JAR/reference and specialist protection guidance | Unknown | Keep protection external; inspect world/region configuration before any Platinum block-changing feature |
| CoreProtect | Specialist rollback/history guidance; no installation evidence in current tree | Unknown | Keep external if installed; never substitute Platinum economy audit for block history |
| LevelledMobs | Historical reference JAR/docs; no active adapter | Unknown | Confirm version, world rules and whether scaling is global/context-aware |
| CelestCombat-Pro | Historical reference and old adapter review | Unknown | Verify exact plugin name/version and combat tag ownership |
| DeluxeMenus | Historical menu assets/reference | Unknown | Preserve old menu interactions; no global inventory click interception |
| ViaVersion/Geyser/Floodgate | Infrastructure guidance only; not gameplay plugin dependencies | Unknown | Treat as host/proxy infrastructure and verify actual MineKeep-managed setup separately |

This table is deliberately conservative. No plugin is declared world-aware based only on its name or documentation.

## 4. Architecture implications

### 4.1 First runtime foundation should be provider-neutral

The first implementation should introduce:
- a `WorldProfile` model with stable IDs such as `legacy` and `platinum`;
- explicit world-to-profile assignments;
- a safe fallback for unassigned worlds;
- validation against duplicate/unknown world mappings;
- a feature ownership record with scope and provider;
- provider states that cannot silently switch from legacy to native;
- tests for cross-world movement, respawn and reconnect context refresh.

Do not connect an external API until the contract and scope tests exist.

### 4.2 Do not immediately make every current feature world-scoped

Some current systems may have server-global registries, tasks, event listeners or persistence. The first pass must identify those boundaries. Where isolation is not yet implemented, keep the feature on one provider across both worlds or disable the conflicting native path in the legacy profile.

### 4.3 Do not start with economy or permissions

Economy and permissions have high data-loss/security impact. Start with a low-risk read-only adapter after inventory and scope verification. Keep LuckPerms as the external role authority and do not introduce a competing role hierarchy.

### 4.4 World Atlas must respect specialist protection

Before Atlas discovery, spawn placement or block/structure scanning can run in a world, it must respect world borders and available protection APIs. No scan may force mass chunk generation or expose protected locations.

## 5. Open evidence needed before selecting an adapter

- Current MineKeep installed-plugin names and versions (not the repository's `libs/` list).
- Which legacy world(s) and Nether/End dimensions belong to the existing world profile.
- Whether any installed plugins apply globally or support documented per-world contexts.
- Which legacy features must remain unchanged in the old world.
- Which native Platinum features should be enabled in the new world first.
- Whether the tracked `server/` directory is obsolete historical material, a test fixture, or still intentionally retained.

No secrets, server passwords or private connection details are needed for this audit.

## 6. Audit conclusion

**Batch B source/repository inspection is complete, but installed-plugin scope verification is not.** The repository confirms that the current branch is standalone-first and does not yet contain the proposed compatibility layer or world-profile mapping.

Recommended next batch: implement only the provider-neutral `WorldProfile` and `FeatureOwnership` contracts, configuration validation and unit tests. Defer all live adapters until actual plugin versions/scope are confirmed. Do not edit the tracked `server/` directory, the old world or MineKeep.
