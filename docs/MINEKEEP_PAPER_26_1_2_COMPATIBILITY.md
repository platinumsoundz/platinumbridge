# MineKeep Paper 26.1.2 compatibility target

## Verified server facts

The PlatinumSurvival startup log supplied on 2026-11-09 reports:

- Paper 26.1.2 (build 74)
- Java 25 (Temurin)
- Linux amd64
- MineKeep-managed Bedrock proxy; the server log explicitly says Geyser/Floodgate are handled globally and should not be installed in the server plugin directory.
- DeluxeMenus 1.14.1-Release loads five configured menus, but reports that its NMS hook is unavailable for this server version. Avoid relying on DeluxeMenus NBT item options until the installed plugin's supported options are verified.

These are observations from the supplied log, not a live server inspection.

## Build target

The feature branch now targets:

- Paper API `26.1.2.build.+`
- Java toolchain and bytecode release 25
- Bukkit-compatible `plugin.yml` loading, rather than switching to the experimental Paper plugin loader
- `api-version: "26.1"`

The versioned Paper build coordinate follows PaperMC's post-26.1 versioning scheme. The dynamic build selector intentionally follows the latest published 26.1.2 API build; pin a specific stable build later if reproducible dependency locking is required.

## Compatibility boundary

This is a compile-time alignment, not proof that the complete plugin works on MineKeep. The project still requires:

1. A successful Gradle compile and JUnit run against the selected API.
2. Runtime verification on a disposable Paper 26.1.2 test server.
3. A dependency audit for AuraSkills, PlaceholderAPI, Vault, EconomyShopGUI, DeluxeMenus and the other optional integrations.
4. A menu regression check using the actual MineKeep DeluxeMenus YAML before changing any live menu.
5. Java and Bedrock presentation checks through MineKeep's managed proxy before enabling custom resource-pack delivery.

Do not install Geyser/Floodgate server-side jars or change the MineKeep proxy based solely on this plugin branch.

## Existing reward-manager startup error

The supplied log contains repeated bridge registration failures reporting that `Platinum.getRewardsManager()` returned null. In the current feature-branch source, `Platinum.onEnable()` constructs `RewardsManager` before constructing and initializing `BridgeManager`. Therefore, the supplied log cannot be assumed to come from this exact source revision. It may be produced by an older installed JAR or a different Platinum build.

Compare the installed JAR's build/commit identity with this branch before changing bridge registration logic. Do not mask the error with null checks until the deployed artifact is identified.

## Verification status

- Source configuration updated to the MineKeep Paper/Java generation.
- GitHub Actions has not yet demonstrated a successful build for this revision.
- No merge, release, deployment, proxy change, live server edit, or player-data migration has been performed.
