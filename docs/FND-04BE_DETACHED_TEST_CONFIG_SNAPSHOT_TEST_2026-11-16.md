# FND-04BE — Verify detached Test Mode config snapshots — 2026-11-16

`Platinum.getConfig()` in TEST scope now delegates its copy operation to a small package-visible helper, `detachedConfigSnapshot(FileConfiguration)`. It copies the loaded YAML into a separate `YamlConfiguration` and preserves the original defaults object without sharing the mutable root configuration.

Added a focused test that mutates the detached snapshot and verifies the loaded LIVE configuration value remains unchanged, while inherited defaults remain readable from the detached copy. The test is authored but not run.

This proves the in-memory copy helper's behavior only. It does not sandbox direct filesystem/reflection access or third-party plugin callers, and it does not activate Test Mode.