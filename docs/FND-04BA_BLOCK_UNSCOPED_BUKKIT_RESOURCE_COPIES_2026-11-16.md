# FND-04BA — Block unscoped Bukkit resource copies in Test Mode — 2026-11-16

## Why the earlier guard was too narrow

`JavaPlugin.saveResource(resourcePath, replace)` always resolves its destination beneath the plugin's ordinary data folder. Blocking only `config.yml` still left a direct path for other plugin resources to overwrite LIVE files such as economy, profile, community, or other stores when a TEST-scoped plugin instance called the inherited API.

## Source change

- `Platinum.saveResource()` now rejects every call while the captured scope is TEST.
- The guard uses the shared `ConfigurationEngine.requireLiveMutationScope` policy and fails closed if the storage scope has not yet been captured.
- LIVE behavior remains unchanged and delegates to Bukkit's original `saveResource()` implementation.
- Future Test Mode resource initialization must use a separate explicit helper that resolves the destination with `TestModeStoragePaths` and applies the same symlink/path safety checks as the owning store. No generic scoped resource copier is introduced in this batch.
- `PlatinumConfigResourceGuardTest` now covers TEST rejection, LIVE compatibility, and rejection before scope capture.

## Limits

This blocks the normal JavaPlugin resource-copy API only. It does not prevent third-party code from writing directly through filesystem APIs or reflection. The external plugin/direct caller and host filesystem boundaries remain UNVERIFIED.

Test source was added but not run. No files were copied, no live data was changed, and no build, runtime, CI, deployment, merge or release was performed.