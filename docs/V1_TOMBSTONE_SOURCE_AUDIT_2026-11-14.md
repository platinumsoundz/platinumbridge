# V1 Emergency Respawn and Tombstones — Source Audit

**Audit date:** 2026-11-14  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`  
**Inspected commit:** `3e693714751b1874c596427815b0071e40427291`  
**Status:** Existing source implementation found and reviewed; build/runtime acceptance and service-level test coverage remain outstanding.

## Scope and files reviewed

- `src/main/java/com/platinum/core/death/TombstoneService.java`
- `src/main/java/com/platinum/core/death/TombstoneAccessRules.java`
- `src/test/java/com/platinum/core/death/TombstoneAccessRulesTest.java`
- `src/main/java/com/platinum/menu/PlatinumMenu.java`
- `src/main/java/com/platinum/Platinum.java`
- `src/main/java/com/platinum/command/PlatinumCommand.java`
- `src/main/java/com/platinum/core/security/CapabilityService.java`
- `src/main/resources/config.yml`
- `src/main/resources/plugin.yml`
- `docs/V1_EMERGENCY_RESPAWN_TOMBSTONES_SPEC_2026-11-13.md`
- `docs/CORE_06_PERMISSION_CAPABILITY_MATRIX_2026-11-13.md`

## Confirmed source behaviour

1. **Emergency Respawn UI:** The Player menu contains an Emergency Respawn entry and a separate confirmation screen. Confirming calls the tombstone service and sets the player's health to zero, using the normal death/respawn path. Cancel/back does not trigger death.
2. **Feature gates:** Death recovery, Emergency Respawn and tombstone capture all default to disabled in `config.yml`. The menu and service both check readiness before allowing the action.
3. **Death capture:** The death listener copies eligible non-air drops, excluding the protected menu item, and saves the tombstone record before clearing vanilla drops. If persistence fails, the vanilla drops are left intact. Empty drops, more than 45 stacks, or the 2,000-record cap also leave vanilla drops untouched.
4. **Ownership window:** UUID identity is authoritative. The owner can always access their record; other players are denied until exactly ten minutes after creation. At the boundary, public access is allowed. The access policy has focused tests for the boundary, invalid identity, clock rollback and permanent retention.
5. **No automatic expiry:** Records are retained after their contents are claimed. There is no age-based cleanup.
6. **Durable storage:** Records use bounded YAML files, schema version 1, atomic replacement, a previous-file backup, symlink/path checks, a 2 MiB per-record limit, a 2,000-record limit and a 32 MiB aggregate storage limit. Startup validates records and attempts backup fallback without deleting damaged files.
7. **Claim flow:** The virtual recovery inventory blocks direct item movement and supports single-stack and claim-all actions. Inventory capacity is checked first. A pending claim is persisted before source items are removed; the source update is persisted before inventory delivery; a final receipt is then saved. Ambiguous interrupted claims are locked for manual review and are never automatically replayed.
8. **Physical markers:** A tagged chest/sign marker is placed only in an already-loaded chunk, on a safe candidate block, within the bounded search area. The YAML record remains the sole item authority. If no safe marker is found, the record remains available through `/grave`.
9. **Marker protection:** Source handlers protect marked blocks from ordinary breaking, burning, fluid flow, explosions and piston movement, and prevent hopper inventory movement/pickup.
10. **Commands and permissions:** `/grave` and `/tombstones` expose owner listing, public listing, opening by UUID and read-only interrupted-claim review. Review is mapped through the dedicated `platinum.tombstone.admin` permission and `admin.tombstones.review` capability; it does not bypass the owner-only window.

## Gaps and risks to close

- **No service-level tombstone tests were found.** The only death-package test found is `TombstoneAccessRulesTest`. The persistence, backup fallback, death-drop preservation, claim journal, inventory delivery, marker placement/protection, commands and restart paths do not currently have focused service/integration tests in this package.
- **External claim/protection integration is not present.** Marker placement checks Platinum's own PropertyModule claims and fails closed if that service is unavailable. It does not consult third-party protection plugins. Do not claim compatibility with WorldGuard or other external claim providers.
- **Synchronous storage work:** YAML and filesystem operations occur in the death/claim event path. This preserves the important save-before-clear ordering, but tick impact needs measurement in a disposable server. Do not move this work asynchronously without redesigning the event transaction so vanilla drops cannot be lost or duplicated.
- **Bounded capacity behaviour:** Once the record or aggregate storage cap is reached, new tombstone capture fails closed and vanilla drops remain untouched. This is safe against silent item deletion but means tombstone recovery will not be available until storage capacity is deliberately managed. No automatic deletion should be added.
- **Manual reconciliation is intentional:** A crash or failed save during claim may leave a locked pending record. The current staff review is read-only; it does not determine whether items reached the actor's inventory and does not replay or refund them. Any future resolution workflow must require evidence and explicit staff action.
- **Malformed pending records:** Startup rejects records whose pending-claim state has no valid pending payload, preserving the files for inspection rather than exposing them as claimable. Recovery visibility for malformed records should be considered in the later storage-hardening work.
- **Physical marker limitations:** Markers are only attempted in already-loaded chunks and may be unavailable in unsafe, protected or unsupported locations. UUID-based virtual recovery remains the fallback. Real block/chunk persistence and all environmental edge cases remain runtime acceptance items.

## Recommended next work

- Treat **Batch 1.1 as source-implemented and source-audited, but unverified**. Do not enable the feature or describe it as runtime-ready.
- Continue with **Batch 1.2 — Tombstone interaction and recovery safety**. Add focused service/storage/claim tests where practical, cover failure injection and restart cases, and review the marker/claim boundary before any build gate.
- Keep all three configuration gates disabled until the consolidated build and disposable Paper acceptance pass.
- Do not install a JAR, modify MineKeep, change live data, merge, release or deploy as part of this audit.

## Verification record

This was a read-only source inspection. No source code or server data was changed by the audit. No Gradle build, test execution, CI rerun, JAR packaging, Paper runtime test, Java/Bedrock client test, MineKeep operation, deployment, merge or release was performed.


## Post-merge reliability addendum — 2026-11-15

The original audit above records the source state inspected on 2026-11-14. The following tombstone hardening was subsequently merged into `feature/standalone-core` at `807329afc82a640aad16f29045f2f2d519f61917`:

- Missing/zero creation timestamps now fail closed for public access.
- The loader attempts validated backup recovery when the primary file is missing, oversized, unreadable or semantically invalid.
- Malformed item rows are rejected rather than silently skipped.
- Pending claims require valid pending actor and item data.
- A regression test was added for the zero-timestamp access-control case.

This does **not** close the broader audit. Service/storage/claim/restart tests remain outstanding; synchronous I/O impact and external claim-provider compatibility remain unverified. The feature gates remain disabled. The merged code has not yet passed a confirmed Gradle build/test run or disposable-Paper acceptance. See [Platinum Core V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md) for the authoritative remaining queue.


## No-follow recovery read hardening — 2026-11-15

Tombstone record reads now capture a bounded byte snapshot through a `FileChannel` opened with `NOFOLLOW_LINKS`, then parse that snapshot with `YamlConfiguration.loadFromString`. This avoids reopening a path through `YamlConfiguration.load(File)` after the path has already been checked, and rejects a final-component symlink, non-regular file, oversized record or size change during the read.

- Helper/import commit: `dd9d1e9b7aa76c38178bd7ec1af2b0c4c73453bc`
- Service integration commit: `0068611e4617d8624d17de4ae302fcd0e01e9526`
- Tests added: `33dd40dbbf4b6e7a886ffa27c045e4be4687fd72`
- Test fixture correction: `fa80223b7d2b4c77f1187fc6d8a748826cbc7e0a`

Tests are authored but not executed. This narrows the final-path symlink race; it does not eliminate parent-directory replacement races, prove claim/restart safety, or replace disposable-Paper acceptance. All three death-recovery feature gates remain unchanged and disabled by default.
