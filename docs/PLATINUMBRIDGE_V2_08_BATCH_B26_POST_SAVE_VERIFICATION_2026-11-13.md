# PlatinumBridge V2-08 B26 — Post-save reload and runtime verification

Date: 2026-11-13  
Branch: `work/batch-14-and-source-backlog-2026-11-12`

## Purpose

B25 introduced the atomic durable file replacement. B26 adds the mandatory next stage: prove that the exact saved bytes are on disk, ask the caller to perform an appropriate configuration reload, and verify that the active runtime setup snapshot matches the saved result.

## Delivered

- Added `ServerSetupPostSaveVerifier`.
- Re-captures the saved file through the bounded, no-symlink configuration capture.
- Parses the exact captured bytes through the supplied parser.
- Requires the persisted byte count, SHA-256 digest and parsed setup snapshot fingerprint to match B25's `SaveResult`.
- Does not invoke reload if persisted verification fails.
- Invokes a caller-supplied reload action only after persistence is proven.
- Reads a caller-supplied runtime snapshot after reload and compares its fingerprint to the exact saved result.
- Returns explicit persisted/reload/runtime flags, blockers and a `recoveryRequired` outcome.
- Any failure after B25 has replaced the file is marked as requiring recovery; B26 does not automatically restore the backup.
- Added five source tests covering success, persisted mismatch, reload failure, runtime mismatch and parser failure.

## Important integration boundary

This verifier deliberately does not call `JavaPlugin.reloadConfig()` itself. The existing `ConfigurationEngine.reloadValidated()` refuses changed configuration paths until their owning modules have a prepare/apply/rollback reload lifecycle. A plain Bukkit config reload could otherwise leave constructor-time service state stale.

The caller must therefore provide a reload action that is safe for the specific changed settings and execute Bukkit/Paper operations on the correct server thread. The runtime reader must inspect the active configuration after that action. Matching the allowlisted runtime snapshot proves that the active configuration values are present; it does not independently prove every module's cached service state. Any service with cached setup-dependent state must be included in a future module-specific lifecycle/reload integration before the owner execution command is enabled.

No command or plugin lifecycle is wired in B26. This is an orchestration/verification primitive, not permission to execute live server changes.

## Verification status

Tests are authored but not run, per the project testing hold. No Gradle task, build, CI, Paper runtime, client test, deployment, merge, release or live-server operation was performed.

## Next

B27: exact-byte rollback and critical recovery failure. It must restore only the independently verified original backup, verify the restored bytes and runtime state, and report a distinct critical state if recovery cannot be proven.
