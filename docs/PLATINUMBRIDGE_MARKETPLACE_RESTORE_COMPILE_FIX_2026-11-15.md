# Marketplace restore compile correction — 2026-11-15

## Trigger

The user's Termux run of:

```bash
bash ./gradlew --no-daemon clean test build --console=plain
```

successfully passed the previous ten reported Java compile blockers and stopped on one remaining error:

```
MarketplaceLedger.java:189: error: unreported exception InvalidConfigurationException; must be caught or declared to be thrown
    loadAndValidate(temporary);
```

The two Bukkit API deprecation/removal warnings in AdventureModule and MajoritySleepModule were warnings, not compilation blockers.

## Correction

In `MarketplaceLedger.restoreBackup(Path)`, the staged backup copy is still validated before the damaged primary is archived or replaced. The call to `loadAndValidate(temporary)` is now wrapped in a targeted `catch (InvalidConfigurationException)` and rethrown as an `IOException` with the original exception retained as its cause.

This preserves the restore method's existing `throws IOException` contract and its fail-closed behaviour. It does not bypass YAML validation or weaken backup verification.

## Commit

- `2a3adabf7fff7e95db7806b535a5327b37c42096` — Handle invalid YAML during marketplace backup restore
- `689cf98847b3d495d4870e632db09829f117fe7c` — Record this correction in ACTIVE_WORK

## Verification boundary

Source-only correction. No Gradle build, tests, CI, JAR packaging, Paper runtime, MineKeep/live-server operation, deployment, merge or release was run. The user must rerun the local clean test build; compilation and tests are not yet confirmed.
