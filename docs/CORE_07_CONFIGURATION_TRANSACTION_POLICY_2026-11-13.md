# CORE-07 — Configuration Prepare, Apply, Rollback and Restart Policy

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source hardening and contract review complete; runtime/restart acceptance pending.

## Existing configuration contract

- `ConfigSchema` defines typed values, numeric bounds, safe in-memory defaults and a reload policy. Validation reports issues without rewriting the user's file.
- `FeatureTogglePolicy` enforces parent/child enablement so child gameplay cannot run when its required parent is disabled.
- `AtomicConfigStore` validates existing YAML before rotating a backup, bounds files to 8 MiB, copies/forces/validates the previous backup, writes and forces a temporary snapshot, validates the candidate and atomically replaces the primary.
- `ConfigSaveTransaction` applies an in-memory mutation, persists it, and restores the prior in-memory snapshot if either phase fails. It preserves both the original and rollback failures.
- `ConfigurationEngine.previewReload` and `previewChangeImpact` are read-only. They parse and validate the candidate, list changed paths and identify restart-required paths.
- General runtime reload refuses changed paths until the owning services have a safe prepare/apply/rollback lifecycle, except for explicitly LIVE values whose consumers read configuration dynamically. This avoids partially refreshing Bukkit config while services keep stale constructor-time snapshots.
- Protected server-setup reload is restricted to the exact setup allowlist, runs on the Paper primary thread, captures the exact persisted bytes, validates the transaction fingerprint and rechecks the active snapshot. The setup coordinator remains responsible for transaction rollback/recovery when the reload returns false.

## Source hardening completed in this pass

1. `AtomicConfigStore` no longer falls back to a non-atomic replacement when the filesystem does not support atomic moves. It throws and leaves the existing primary in place.
2. `ConfigurationEngine.saveConfigurations()` now routes through `AtomicConfigStore` instead of Bukkit's direct `saveConfig()`. Failure is logged and surfaced as an exception rather than silently treated as a successful save.
3. Existing configuration tests cover validated save/backup rotation, malformed YAML preservation, symlink rejection and size bounds. Additional transaction and policy tests already exist.

## Explicit live-reload exception added — 2026-11-14

- `core.community.diplomacy.war-damage-multiplier` is now explicitly declared `LIVE` because `CombatRulesListener` reads it on every hostile player-vs-player damage event; it is not captured in a constructor-time snapshot or scheduled task.
- `ConfigurationEngine.reloadValidated()` now reads one exact candidate byte sequence, validates it, and permits only changed paths whose schema policy is explicitly `LIVE`.
- Any unknown path, `SERVICE_RELOAD` path without an owner lifecycle, or `RESTART_REQUIRED` path blocks the whole reload.
- Candidate parse/validation failures leave active configuration unchanged. If exact-byte activation fails, the prior in-memory configuration is restored; rollback failure is logged as a recovery condition.
- Runtime reload is restricted to the Paper primary thread. This does not make any other configuration path live-reloadable.

## Required operational rules

- A changed setting defaults to restart-required unless its owner has a tested live reload lifecycle.
- Preview is not approval and does not write.
- A setup proposal must be bound to the current snapshot/fingerprint and receive its individual owner approval before apply.
- Apply must persist the original backup and durable transaction phase before mutating protected configuration.
- If save, reload, post-save verification or rollback is ambiguous, block another apply and require recovery review.
- Never use a broad `reloadConfig()` call to partially refresh constructor-owned service state.
- No configuration migration or live server write is authorised by this source work.

## Known limitation

`ConfigSaveTransaction` guarantees restoration of the in-memory state when possible; it cannot promise that an arbitrary storage provider which throws after a partial write left the on-disk file unchanged. The current first-party atomic store narrows that risk, but filesystem and process-crash behaviour still require disposable-server fault injection.

## CORE-07 exit status

**Source contract reviewed and hardened; restart-required fallback is explicit, with one narrowly scoped dynamic LIVE setting.** No configuration defaults, feature gates or live server settings were changed. Runtime apply/rollback and restart acceptance remain unverified. No tests/builds were run.


## 2026-11-15 follow-up — atomic file access hardening

AtomicConfigStore now delegates bounded snapshot reads, forced temporary writes and validated backup copies to SafeFileIO, which opens file channels with NOFOLLOW_LINKS and rejects unsafe path components, oversized payloads and same-file aliases. The same helper is now used by the first-party YAML stores listed in CORE-05's follow-up. This preserves the existing prepare/validate/atomic-replace contract; it does not make arbitrary Bukkit configuration reloads safe or change any LIVE/RESTART_REQUIRED policy. Build and test execution remain unverified because the GitHub Actions jobs fail before any steps or logs are available.
