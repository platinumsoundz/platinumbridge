

## FND-04AU — inherited Bukkit config API guard — 2026-11-16

`Platinum` now overrides the inherited `JavaPlugin` configuration entry points for future TEST scope:

- `getConfig()` loads only an existing regular, non-symlink LIVE `config.yml` and returns a detached in-memory `YamlConfiguration` snapshot. Callers cannot mutate JavaPlugin's cached LIVE configuration object through the returned reference.
- `saveConfig()`, `reloadConfig()` and `saveDefaultConfig()` fail closed in TEST scope.
- `saveResource()` is blocked entirely in TEST because JavaPlugin always writes beneath the shared LIVE plugin data folder. Future TEST resources must use an explicitly scoped, path-safe copy helper.
- Initial snapshot loading calls `super.reloadConfig()` internally after validating the file, so the public reload prohibition does not prevent the first read.
- The common `ConfigurationEngine.requireLiveMutationScope` policy is now public and reused by the plugin entry point.

Updated `PlatinumConfigResourceGuardTest` to verify that all JavaPlugin resource copies are refused in TEST and remain available in LIVE. It is authored but not run.

This closes the ordinary public JavaPlugin config save/reload/default-resource paths and detaches the config object returned by `getConfig()`. It is not a filesystem sandbox against third-party plugins using direct NIO, reflection or other APIs. The direct plugin-instance/external caller and server-configuration isolation boundaries remain UNVERIFIED; the global TEST activation barrier remains closed.

## FND-04BA — broadened resource-copy refusal

The initial config-only resource-copy guard was too narrow: any other bundled resource could also overwrite a LIVE store through JavaPlugin's ordinary data-folder path. `Platinum.saveResource()` now rejects all calls in TEST and rejects calls before scope capture. LIVE behavior is unchanged. A future session resource copy must explicitly resolve and validate its destination under the TEST namespace. Tests are authored but not run.
