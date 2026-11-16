# V2-01P — Resource ownership and Explorer action authorization

**Date:** 2026-11-16  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added the named `explorer.scope` capability and routed the Scope listener through `CapabilityService` rather than a direct permission check.
- Routed Auto-Sell Chest and native spawner administrator bypasses through the existing `admin.shop.manage` capability. Both services now fail closed if the capability service is unavailable.
- Declared the existing `platinum.explorer.scope` permission with `default: op`, preserving the previous operator-only fallback rather than broadening default access.
- Hardened `ModuleContext` resource tracking with identity-based ownership. The same resource instance cannot be tracked twice, and untracking/removing a task cleanup handle removes the exact instance even if another resource compares equal.
- Added focused tests for permission isolation and identity-safe resource removal.

## Preserved

- No existing permission node was renamed or removed.
- No player, profile, economy, inventory or world data was changed.
- The 5 Sleeves prototype remains excluded from V2; no Sleeve gameplay was changed.
- Existing module start/stop order and event readiness contracts remain unchanged.

## Remaining permission-audit boundaries

The source review also checked the remaining direct permission calls surfaced by the repository search:

- Ability activation and shop product access use per-definition permission strings; they are dynamic content permissions rather than missing global staff capabilities.
- Community moderation reads target staff-role permissions to protect staff from moderation actions; those checks are target classification, not actor authorization.
- DeveloperSettingsService retains a legacy null-capability constructor fallback, while the production AdminModule supplies CapabilityService.
- The Sleeve prototype listener remains outside this approved batch and unchanged.

The repository-wide authorization audit is therefore improved but not declared complete.

## Verification

Tests were authored but not run. No Gradle build, Paper runtime, Java/Bedrock client, MineKeep, deployment, merge or release verification was performed.
