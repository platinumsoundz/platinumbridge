# Termux test-source compile correction — 2026-11-15

## Local diagnostic

The user's latest Termux run confirmed that production Java compilation, resource processing, class assembly and JAR task completed. Test compilation then reported:

- Three unresolved Map.of(...) references in ShopTransactionRecoveryTest because java.util.Map was not imported.
- One Bukkit API mismatch in AtlasWaypointStoreTest: YamlConfiguration.save(Path) is unsupported; Bukkit accepts File or String.

## Source-only fixes

- Added import java.util.Map; to ShopTransactionRecoveryTest.
- Changed the test to call yaml.save(file.toFile()).

No production code, persisted data, feature gates or runtime settings were changed. No Gradle build, tests, CI, JAR packaging, Paper runtime, MineKeep/live-server operation, deployment, merge or release was run by this pass.

## Next verification

Pull feature/standalone-core and rerun the local clean test build:

    git pull --ff-only origin feature/standalone-core
    bash ./gradlew --no-daemon clean test build --console=plain

The existing Bukkit deprecation/removal warnings in AdventureModule and MajoritySleepModule are not compile blockers in the reported run and should be handled separately.
