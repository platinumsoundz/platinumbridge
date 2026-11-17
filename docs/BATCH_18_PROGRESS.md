# Batch 18 — Player/staff journeys and UI acceptance

**Status:** SOURCE REVIEW COMPLETE for the supported current scope; GUI/runtime acceptance remains open and paused.  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Start date:** 2026-11-10

## Objective

Make the existing PlatinumSurvival player and staff journeys reliable and consistent. This batch fixes defects discovered while auditing existing flows; it does not add unrelated gameplay systems. Batch 17's JAR/runtime gates remain open and must not be treated as passed.

## Source work completed

### Rollback-safe staff configuration changes

Added `com.platinum.config.ConfigSaveTransaction` and focused tests.

- Applies a configuration mutation and persists it as one guarded operation.
- Persists through Bukkit's configuration object directly and wraps checked file-write failures so the transaction can actually detect them (the convenience `JavaPlugin.saveConfig()` method can log an I/O failure without propagating it).
- If the mutation or save throws, attempts to restore the previous in-memory values.
- Distinguishes a successful save, a failed save with successful rollback, and a failed rollback.
- Preserves the original failure and attaches a rollback failure as a suppressed exception.
- Explicitly does not claim that a storage provider which fails after a partial disk write has left the file unchanged.

Updated the Admin/RPG settings GUI to use this transaction for:
- General RPG feature switches.
- HUD switches.
- Mob rank/behaviour switches.
- Advanced movement/flight/mob switches.
- Difficulty preset selection.
- Weather/scaling switches.
- Adventure/vehicle parent and child switches, including restoration of all child values if saving fails.

On failure, the GUI reports that the previous in-memory values were restored; if rollback itself fails, the server log records that higher-risk condition. Existing combat and survival settings already had local rollback handling and were left intact in this slice.

## Tests added

`ConfigSaveTransactionTest` covers:
1. Successful mutation and persistence.
2. Persistence failure and previous-value restoration.
3. Rollback failure while preserving the original failure.
4. Mutation failure, rollback attempt and no persistence call.

**Execution status:** tests have been committed but have not been run on the current branch head. No compile or test pass is claimed.

## Remaining journey audit

- The current static enum-to-dispatch comparison covers **60/60** menu pages; see [Batch 18 Source Audit](BATCH_18_SOURCE_AUDIT.md) and [Menu Action Matrix](MENU_ACTION_MATRIX.md). The matrix still needs player click-through acceptance.
- Check page sizes, slot bounds, pagination, back/close paths and stale payload handling.
- Test access-star protection against drop, shift-click, cursor swaps, offhand swaps, container movement and death.
- Recheck every action's permission at click/action time, not only when the page opens.
- Exercise normal player, VIP, moderator, administrator and developer capability boundaries.
- Verify moderator peer/higher-staff protection and report privacy.
- Verify guild owner/officer/member permissions, treasury and non-zero final departure guard.
- Verify mail, teleport requests, property claims/visits/furniture, quests, marketplace, shop, survival and staff diagnostics.
- Reconcile any mismatch between menu labels, module readiness, feature gates and actual service readiness.

## Verification boundary

| Gate | Result |
|---|---|
| Source changes | Committed |
| Focused tests | Added; not executed on current head |
| Full Gradle clean build/test | Not run on current head |
| 60-page static dispatch audit | 60/60 source dispatch cases recorded; runtime click-through remains open |
| Live Java client journey | Not run |
| Bedrock journey | Batch 20 |
| MineKeep changes | None; no deployment or restart |

## Source-scope disposition

The current source review is complete for the supported menu and permission scope. The remaining items are acceptance tasks (click-through, role matrix, Bedrock input) or explicit future scope (interactive Bestiary/Exploration, advanced mount/vehicle controls, and any semantics-sensitive rollback refactor). Marketplace and guild-bank source review is recorded in Batch 19. Batch 14's supported source slice is complete.

No build, test execution, GUI session or live server operation was performed. See [Batch 18 Source Audit](BATCH_18_SOURCE_AUDIT.md).

## Current source-audit update — 2026-11-12

- All 60 declared menu pages have central dispatch cases; the exact page/route inventory is in `MENU_ACTION_MATRIX.md`.
- The Nether Star access item remains permission-free for ordinary players. Staff destinations and staff actions recheck their own capabilities.
- Added/recorded access-star protections for death, respawn, drop, drag, inventory movement, hopper pickup and cursor/hotbar/offhand swap paths; `/menu` remains the full-inventory fallback.
- Nested feature-toggle checks resolve parent ancestry recursively; disabling a parent clears descendants.
- Added `AtomicConfigStore` and focused tests for validated current config, safe backup rotation and atomic replacement. Tests are unexecuted.
- The detailed action-boundary review is in `BATCH_18_SOURCE_AUDIT.md`. Bestiary and exploration remain honest read-only summaries; advanced actions must stay disabled/Coming Soon until implemented.
- Build, tests, GUI click-through, Paper runtime, Java/Bedrock and MineKeep acceptance remain paused.
