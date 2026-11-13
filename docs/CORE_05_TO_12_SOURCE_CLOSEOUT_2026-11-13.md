# CORE-05 to CORE-12 — Source Closeout Report

**Date:** 2026-11-13  
**Active branch:** `feature/standalone-core`  
**Release status:** **NOT READY — source/documentation work only.**

## Result

<badge>8 of 8 source slices closed</badge>

The CORE-05 through CORE-12 source/documentation pass is complete. This means the planned readiness reviews, source hardening and current contracts are recorded. It does **not** mean that the plugin has been compiled, tested, packaged, installed or accepted at runtime.

| Core | Source closeout | Remaining gate |
|---|---|---|
| CORE-05 | Cross-store persistence/recovery matrix; targeted atomic-write hardening | Restart, corruption and interrupted-transaction fault injection |
| CORE-06 | Command/menu/NPC/property capability cross-reference; descriptor coverage tests | Real Bukkit permission groups and protection-provider acceptance |
| CORE-07 | Config preview/apply/rollback and restart policy; atomic save/backup hardening | Disposable-server apply/rollback/restart drills |
| CORE-08 | UI/HUD ownership, inventory safety, reduced-motion profile and locale catalogue | Full legacy string translation and Java/Bedrock client acceptance |
| CORE-09 | Read-only setup preview, per-setting owner approvals and durable transaction recovery | First-run wizard/profile expansion and runtime apply/rollback acceptance |
| CORE-10 | Optional onboarding and same-UUID server-side profile export/import | Runtime profile recovery; direct client download and cross-account remapping are not supported |
| CORE-11 | API v1/events, legacy reward boundary and frozen content-definition contract | Separate API artifact and real third-party integration acceptance |
| CORE-12 | Paper/Java target and release/Java/Bedrock evidence matrix | Build, tests, package, server boot, data migration, client and performance acceptance |

## Source changes of note

- Profile, property and Living Population identity snapshots are forced before atomic replacement; selected profile/community/marketplace/shop/population stores now fail closed instead of using non-atomic replacement fallbacks.
- Profile backups are forced and validated before primary replacement. Profile export/import validates the exact UUID/schema, preserves the previous primary and refuses unsafe paths.
- Configuration backup is forced and validated; configuration saves use the atomic store.
- The permission descriptor is cross-checked against 67 named capabilities and its 47 declared permission nodes; all 29 built-in NPC action capabilities have source coverage tests.
- Added a bounded locale catalogue with English fallback and localized menu navigation; existing accessibility reduced-motion behaviour remains wired to the Accessibility profile.
- Added optional player onboarding and same-UUID profile transfer commands.
- Content YAML loading is bounded and rejects symlinks; content schemas are bounded to versions 1–2 and the registry freezes after startup loading.

## Explicitly retained limitations

- Guild Bank retry identity is not yet durable across reconnects; a delayed retry can become a new request after its time window.
- Forge compensation/refund is a new transaction and can fail independently.
- Audit events are queued and flushed every 20 ticks; the logger is not a synchronous write-through compliance ledger.
- Full UI translation coverage and a polished setup wizard remain future source work.
- Content YAML is the current extension route; there is no separate published API-only artifact.
- Bedrock platform identity remains `UNKNOWN` without an approved and tested provider. No Geyser/Floodgate adapter or client parity is claimed.
- No cross-store exactly-once guarantee is claimed for Bukkit inventory/world state plus persistent files/economy.

## Branch and verification boundary

- Continue source work on `feature/standalone-core`; do not create more branches.
- `master` remains the preserved legacy/reference branch. Its master-only changed files were reviewed and contain the separate tombstone foundation, progress note and tests; no other independent gameplay family was identified as missing.
- No merge, branch rename, deployment or live-server change was performed.
- No builds, tests, compilation, CI, JAR packaging, Paper startup, Java/Bedrock client checks or runtime fault injection were performed.
- The declared target is Paper API 26.1.2 / Java 25. Release remains **NOT READY** until a separate owner-authorised verification stage passes.

## Next stage

The source/documentation closeout is complete. The next stage is a separately authorised verification plan; it must not begin automatically under the current no-build/no-test/no-server instruction.
