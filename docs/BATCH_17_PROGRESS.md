# Batch 17 — Core stabilisation and Paper runtime acceptance

**Status:** source review and defensive fixes complete; current-head clean build/test, JAR verification and disposable Paper lifecycle acceptance are the remaining exit gates.  
**Branch:** \`feature/standalone-core\`  
**Review date:** 2026-11-10

## Objective

Turn the existing source/build baseline into a safe private Paper test candidate. Fix defects found during the source review, compare major systems with maintained upstream plugins, and keep source, build, runtime and feature evidence separate.

## Work completed in this pass

### 1. Source and bootstrap review

Inspected the current branch's:
- \`build.gradle\`, \`settings.gradle\`, \`gradle.properties\`
- \`plugin.yml\` and default \`config.yml\`
- \`Platinum.java\` startup/shutdown sequence and command binding
- \`PlatinumCommand.java\` player menu route and diagnostics
- \`PlatinumMenu.java\` command entry, player entry point and main inventory creation
- \`ModuleRegistry.java\`, \`ModuleContext.java\`
- \`GuardedEventRegistrar.java\`
- \`PluginInventoryService.java\`
- current checkpoint, release-readiness, feature-gap, dependency, third-party review and repository-hygiene documents

### 2. Defensive menu-entry fixes

The root \`/platinum\` command previously called \`plugin.getPlatinumMenu().openPlayerMenu(player)\` without checking whether the menu service existed. Since command and menu bootstrap are separate guarded startup stages, a menu-stage failure could leave the root command bound and produce a null dereference when a player used it.

Changes committed:
- **\`62cc7a33c26fb8d237a6a9a1b9a21b4c70747411\`** — route the menu command through the shared player-menu entry point; catch rendering failures, record them in Platinum diagnostics (or server log if diagnostics are unavailable), and show the player a useful message.
- **\`793e08e99b8cd43d87b9be4482b39d06bcff6ce1\`** — guard the \`/platinum\` route when the menu service is unavailable; report a clear message and diagnostic instead of throwing a command exception.
- **\`981b82e5117b62ae3804cf6b47afab9abdc1a01b\`** — route Nether Star right-click through the same guarded player-menu entry point.

These are defensive fixes and improve error visibility. They do **not** establish the original menu failure's root cause or prove that the menu renders correctly.

### 3. Initial static menu source audit

Rechecked the current `PlatinumMenu.java` after the defensive changes:
- **51/51** declared `MenuPage` values appear in the central click-dispatch switch.
- **51/51** declared pages have at least one `createInventory(MenuPage...)` construction path.
- **210** literal `inventory.setItem(...)` calls were scanned; literal slots range from 2 to 53, with no literal index outside the global 54-slot maximum.
- The 27-slot main menu's intended slots are 0–26; the main menu's fixed button positions are within that range.

This is a static source scan. It does not prove each page uses the correct inventory size, that dynamic slot arrays are safe in every state, that clicks behave correctly, or that the GUI renders on a real client.

### 4. Fresh static menu re-audit

Re-ran a brace-aware source scan against source head `f1e1945cc497a18c45c3b83042cb8b95d241deec` (subsequent commits in this pass only updated documentation):
- **51/51** `MenuPage` values have a central click-dispatch case.
- **51/51** declared pages have at least one `createInventory(MenuPage...)` construction path.
- **214** literal `setItem` calls were found; literal slot values range from 2 to 53, with none outside the global 54-slot maximum.
- The inventory factory rejects sizes below 9, above 54 or not divisible by 9.

This remains a static source check. It does not validate dynamic slot calculations, actual page-specific inventory sizing, runtime rendering or click outcomes.

### 5. Current plugin benchmark

Added [PLATINUMBRIDGE_CURRENT_PLUGIN_BENCHMARK_2026-11-10.md](PLATINUMBRIDGE_CURRENT_PLUGIN_BENCHMARK_2026-11-10.md), comparing the design and source foundations against current upstream documentation for:
- Paper
- EssentialsX
- LuckPerms
- CoreProtect Community Edition
- WorldGuard
- Vault / VaultUnlocked
- PlaceholderAPI
- Geyser / Floodgate
- ViaVersion
- spark
- EconomyShopGUI
- DeluxeMenus
- AuraSkills
- EliteMobs
- LevelledMobs
- DecentHolograms
- SimpleScore

The comparison recommends native ownership for Platinum gameplay, but retaining mature specialist infrastructure until replacements pass explicit tests and migration review.

### 6. Repository and architecture observations

- Recursive Git tree at the review point: **1,055 entries**.
- The tree includes a historical \`server/\` snapshot and reference binaries under \`libs/\`. The Gradle build does not declare \`libs/\` as a dependency and does not package those JARs.
- Do not delete or redistribute those files without verified backup, provenance, licence and owner-approved disposition.
- \`PluginInventoryService\` discovers Bukkit plugin metadata and registered services. This is a useful inventory, but it cannot infer all plugin features or prove semantic compatibility. It must not automatically disable or take over another plugin.
- The build currently targets Paper API **26.1.2** and Java **25**. The previously reported MineKeep runtime was Paper **26.2**. Confirm the exact host version and Java runtime on a disposable server before changing the API target.
- The current plugin descriptor targets API version 26.1.
- Existing module and event isolation foundations are present; runtime acceptance remains necessary.

**Current source head for the next build:** `f1e1945cc497a18c45c3b83042cb8b95d241deec`. The current branch also contains the first Batch 18 configuration-save transaction and Batch 19 moderation recovery slices. A clean build/test on this head is required to validate all committed source together, not just the original Batch 17 menu changes.

## Verification evidence

| Gate | Current result |
|---|---|
| Source inspection | Completed for the files listed above; current-head menu scan refreshed |
| Upstream benchmark | Completed for the named upstream documentation |
| Baseline clean Gradle build | User-confirmed pass at baseline commit \`457b0f4e92a26a366ed5f310a6590d8a10585e2d\` |
| Current-head build after menu fixes and Batch 18/19 source additions | **Not yet run** |
| Automated tests on current head | **Not yet run** |
| JAR contents and checksum | Outstanding |
| Disposable Paper boot | Outstanding |
| Enable/disable/restart | Outstanding |
| \`/platinum\`, \`/menu\`, Nether Star menu opening | Outstanding live acceptance |
| Menu page/click regression | Outstanding |
| Player profile save/reload | Outstanding |
| Java/Bedrock acceptance | Separate later batch |
| MineKeep live deployment | Not authorised and not performed |

The three menu changes were committed after the user-confirmed build baseline. A fresh clean build and full test run must be performed against the new head before those changes can be called build-verified.

## Remaining Batch 17 acceptance checklist

1. Pull the latest \`feature/standalone-core\` head and run the canonical clean Gradle build and full tests.
2. Capture the complete compiler warning list; do not suppress warnings or mass-rewrite APIs.
3. Inspect the produced JAR: descriptor, main class, resources, dependencies and absence of bundled reference plugin JARs.
4. Calculate and record a SHA-256 checksum for the exact test JAR.
5. Boot a disposable Paper server matching the declared API/runtime target and record the exact Paper and Java versions.
6. Verify startup diagnostics and module readiness; no unexplained severe errors.
7. Verify clean disable, restart and second enable.
8. Test \`/platinum\`, \`/platinum menu\`, \`/menu\` and Nether Star right-click as a normal player and as staff.
9. Verify profile creation, save, quit/rejoin and reload.
10. Preserve the current MineKeep installation; do not upload or deploy this candidate during this batch.

## Next batches

- **Batch 18 — Player/staff journey and UI acceptance:** walk all 51 menu pages and every visible action; verify pagination, back/close, item protection, permission changes, VIP boundaries, moderator hierarchy, guild roles/bank, mail, teleport requests, properties, quests, marketplace, survival and staff diagnostics.
- **Batch 19 — Persistence, economy and legacy coexistence drills:** crash/restart/retry/backup/restore acceptance for profiles, economy, marketplace, mailbox, guild treasury, events and moderation records.
- **Batch 20 — Java/Bedrock parity.**
- **Batch 21 — Legacy parity and adapter completion.**

Companions and vehicles remain on hold. No deployment, migration, plugin removal, production config change or paid service is included in this batch.
