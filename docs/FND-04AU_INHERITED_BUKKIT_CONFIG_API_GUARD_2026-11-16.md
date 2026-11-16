

## FND-04AU — inherited Bukkit config API guard — 2026-11-16

`Platinum` now overrides the inherited `JavaPlugin` configuration entry points for future TEST scope:

- `getConfig()` loads only an existing regular, non-symlink LIVE `config.yml` and returns a detached in-memory `YamlConfiguration` snapshot. Callers cannot mutate JavaPlugin's cached LIVE configuration object through the returned reference.
- `saveConfig()`, `reloadConfig()` and `saveDefaultConfig()` fail closed in TEST scope.
- `saveResource()` refuses attempts to replace the root `config.yml`, including normalized `./config.yml`, `folder/../config.yml` and Windows-separator variants. Other resource copies are unaffected.
- Initial snapshot loading calls `super.reloadConfig()` internally after validating the file, so the public reload prohibition does not prevent the first read.
- The common `ConfigurationEngine.requireLiveMutationScope` policy is now public and reused by the plugin entry point.

Added `PlatinumConfigResourceGuardTest` for normalized config-resource path detection. It is authored but not run.

This closes the ordinary public JavaPlugin config save/reload/default-resource paths and detaches the config object returned by `getConfig()`. It is not a filesystem sandbox against third-party plugins using direct NIO, reflection or other APIs. The direct plugin-instance/external caller and server-configuration isolation boundaries remain UNVERIFIED; the global TEST activation barrier remains closed.