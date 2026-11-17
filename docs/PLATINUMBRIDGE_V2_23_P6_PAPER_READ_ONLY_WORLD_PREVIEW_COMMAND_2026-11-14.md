# V2-23 P6 — Paper read-only world lifecycle preview command

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source command integration complete; runtime verification pending.

## Delivered

- Added `/platinum world preview <create|import|export|reset|delete> <world>`.
- The route requires the existing `admin.panel` capability and is available to console or authorised staff.
- The command resolves the world path under Paper's world container and uses the managed-path and lifecycle preview services.
- It reports path validation, target existence, lifecycle blockers and the Owner-confirmation requirement for RESET/DELETE.
- It records a read-only audit event; it performs no world or filesystem mutation.
- Added a conservative PropertyService world-claim count for safety previews.
- Added a Paper snapshot provider for loaded state, online players, claim count and active Event Director events.

## Deliberately blocked operations

- The current code has no complete world-scoped transaction/recovery index, so the provider reports an unresolved-transaction sentinel. Export/reset/delete cannot pass this gate.
- No verified world-backup integration exists, so reset/delete cannot pass the backup gate.
- The primary world and configured `core.world-lifecycle.protected-worlds` entries are protected.
- Import is blocked until a dedicated source-world resolver proves the import source is inside the approved managed root and readable.
- These are intentional fail-closed outcomes, not missing success messages.

## Not included

No world creation, import, export, copy, unload, reset, delete, backup, restore, border change, structure placement or asynchronous executor was added. No default destructive policy was enabled. Those require a complete recovery/backup design, disposable Paper acceptance and explicit Owner approval before destructive execution.

## Verification

Tests are authored but not run. No build, compilation, CI, JAR, Paper runtime, world operation, MineKeep/live-server, deployment, merge or release operation was performed.
