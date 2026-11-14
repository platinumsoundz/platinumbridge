# V2-01F — Administrative menu configuration audit

**Date:** 2026-11-14  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`  
**Starting commit:** `4bba35ea7ffa679d0554acec05b03d36a2489517`  
**Scope:** audit of privileged in-game configuration mutation routes  
**Status:** source hardening implemented; verification pending.

## Findings

The RPG/admin menu has multiple configuration controls for combat, mob scaling, HUD, survival, world events, adventure and vehicles. The page-opening and click-handler routes checked in this pass require the `admin.panel` capability.

Most toggle handlers already use `ConfigSaveTransaction`, which restores the previous in-memory values when persistence fails. Two direct-save paths bypassed that shared helper, and none of these menu-driven changes emitted a consistent success audit event.

## Changes

- Added one `recordConfigChange` helper that records actor UUID, setting path, success status and `admin-menu` source.
- Routed combat logout-policy and combat toggles through the shared transactional save helper.
- Added audit recording to the shared save helper, covering the other RPG/admin menu setting changes that already use it.
- Added the same success audit record to the Survival settings path after config persistence and any medical-recipe refresh complete successfully.
- Audit failure does not reverse a setting that has already been saved. Instead, it is logged for staff review.
- Existing save rollback and medical-recipe restoration behaviour is retained.

## Security review notes

- The reviewed RPG settings pages and their click handlers check `admin.panel`; hidden menu entries are not treated as authorization.
- Moderation menu actions are capability-filtered for presentation, and `CommunityService.beginModeration` independently rechecks the exact action capability, target eligibility and duration bounds.
- Report resolution independently checks `moderator.reports.review` or `admin.panel` in the service layer.
- Spawn-village page opening and mutation handlers both check `developer.spawn.edit`.
- Trade menu entry points check the Trade module's ENABLED state; Trade remains blocked by its separate escrow/recovery readiness gate.

## Remaining

This does not complete the full menu slot/action matrix. Player economy, shop, marketplace, property, companion, quest, teleport and other routes still need per-action service, transaction, ownership and audit review. Java/Bedrock menu parity remains a runtime acceptance item.

## Verification boundary

Source and documentation only. No tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations were performed. The source changes remain unverified.
