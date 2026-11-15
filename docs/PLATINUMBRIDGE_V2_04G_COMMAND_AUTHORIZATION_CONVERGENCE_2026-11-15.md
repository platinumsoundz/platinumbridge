# V2-04G — Command authorization convergence

**Date:** 2026-11-15  
**Branch:** `feature/standalone-core`  
**Status:** Source slice implemented; broader service/listener/UI audit and verification remain open.

## Source changes

- Removed the final direct `CommandSender.hasPermission(...)` calls from `PlatinumCommand`.
- Performance diagnostics now use `performance.notify`, `admin.panel` and `developer.tools`.
- Feedback review suggestions use `feedback.review` plus the existing admin/developer capabilities.
- Owner tester reset uses the same named admin/developer capability checks.
- Added a capability catalogue regression test for these legacy permission-node mappings.

## Safety and compatibility

The capability catalogue maps these IDs to the existing Bukkit permission nodes. No permission names, defaults, operator grants, player roles or live server permissions were changed. Player-owned gameplay permissions remain separate from staff capabilities. Tab suggestions remain advisory; handlers continue to enforce authorization.

## Remaining

This closes the remaining direct permission checks in the central `PlatinumCommand` source file, not every action in every service, event listener, menu, optional integration or external plugin. The repository-wide action-to-capability matrix and runtime permission/console acceptance remain open.

Tests were authored but not run. No build, compile, CI, JAR, Paper runtime, MineKeep/live-server action, deployment, merge or release was performed.
