# PlatinumBridge Dependency and Source Register

**Reviewed branch:** `feature/standalone-core`  
**Reviewed commit:** `209111ad4d0bf1dff74dd73123093a8e42aeded8`  
**Status:** current build metadata reviewed; retained third-party binary provenance remains unverified

## 1. Authoritative build path

Gradle is the canonical build path.

| Dependency | Scope | Purpose |
|---|---|---|
| `io.papermc.paper:paper-api:26.1.2.build.74` | `compileOnly` | Paper/Bukkit API at compile time |
| `io.papermc.paper:paper-api:26.1.2.build.74` | `testImplementation` | Paper API available to tests |
| JUnit Jupiter 5.11.4 | `testImplementation` | Unit tests |

The Gradle Java toolchain and compiler release are Java 25. The JAR base name is `PlatinumBridge`.

The current Gradle build does **not** declare a `fileTree(libs)` dependency, does not add the contents of `libs/` to the compile classpath, and does not shade or copy those JARs into the PlatinumBridge artifact.

## 2. Maven descriptor

The root `pom.xml` is a parallel compatibility/legacy descriptor. It declares Paper API as `provided`, JUnit Jupiter 5.11.4 for tests and Java 25. The checked repository workflows invoke Gradle, not Maven. Maven packaging has not been verified and is not the canonical build path.

Disposition: retain for now; remove only after the Owner confirms no external contributor or automation depends on it.

## 3. Reference binaries in libs/

The tracked `libs/` directory contains 54 files: 52 JAR files, `README.md` and `platinum_main.yml`.

These binaries are historical/reference material, not current PlatinumBridge dependencies. Their presence in Git does not prove they are installed on MineKeep, required by source, or safe to redistribute.

### Filename inventory

- `[PP] Plugin Portal (MODRINTH).jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `AuraMobs_A_mob_levels_add-on_for_AuraSkills-2.2.1.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `AuraSkills-2.3.12.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `AuraSkills-CatchUp-Addon-1.0.0.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `CelestCombat-Pro-2.0.0.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `Chunky-Bukkit-1.5.3.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `Citizens.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `CMILib1.5.9.9.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `CommandHook.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `CoreProtect-CE-24.0.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `CreateYourOwnMenus-0.6.4.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `DecentHolograms_1.8_-_26.2_Displays_PAPI_Support_No_Dependencies-2.9.10.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `deluxechat-0.1.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `DeluxeMenus-1.14.1-Release.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `Dynmap-3.8-spigot.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `EconomyShopGUI-7.1.1.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `Elden-0.2.2-Beta.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `EliteMobs.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `EssentialsX-2.22.0.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `EssentialsXChat-2.22.0.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `HereNavy-1.1.2.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `HorseGuard-1.3.1.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `LagFixer-1.6.5.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `LevelledMobs-4.5.3.1 b155.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `LuckPerms-Bukkit-5.5.53.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `MiningBoost-1.2.0.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `multiverse-core-5.7.2.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `MyCommand.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `PlaceholderAPI-2.12.3.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `platinum bridge 1.0-1.1.0.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `platinum-1.0-SNAPSHOT.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `ProtocolLib.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `Random_Enchanted_Rewards_for_AuraSkills-0.0.4.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `RPGTools-1.1.4.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `SimpleScore-4.2.0.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `SkillTree-1.0.1-26.1.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `Skript-2.16.0-pre1.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `skript-worldguard-1.0.1.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `SmartSurvivalPlugin-3.1.0.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `spark-1.10.173-bukkit.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `tebex-bukkit-2.4.3-d51129a.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `TitanEconomy-1.1.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `TreeChopper-1.7.0.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `Vault.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `veinminer-paper-2.11.1.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `ViaBackwards-5.10.1-SNAPSHOT.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `ViaRewind-4.1.3-SNAPSHOT.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `ViaVersion-5.10.1-SNAPSHOT.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `ViaVersion-5.11.0-SNAPSHOT.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `ViaVersion.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `worldedit-bukkit-7.4.4.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**
- `worldguard-bukkit-7.0.17.jar` — upstream, embedded version, licence, checksum and runtime use: **unverified**

### Handling rules

- Do not bundle, shade, redistribute, install or remove a reference JAR based on its filename alone.
- Before reuse, record upstream project/release, verify embedded metadata, obtain the applicable licence/notice, calculate SHA-256 and establish whether the source actually needs it.
- Prefer official Maven dependencies for legitimate compile-time integrations rather than committing opaque plugin binaries.
- Optional runtime integrations must be isolated behind capability checks and must not become mandatory gameplay dependencies.
- Keep existing binaries until their purpose and backup/disposition have been agreed.

## 4. Local server snapshot

The `server/` directory is a tracked historical server snapshot, not a build dependency. It contains server/world data and is excluded from the generated project source index. Preserve it until a verified backup and separate Owner decision exist.

## 5. Evidence limits

This register describes repository build metadata and tracked filenames. It does not prove a successful Gradle/Maven build, live-server installation of any reference JAR, binary licence/provenance, absence of optional runtime integrations, or Java/Bedrock acceptance.
