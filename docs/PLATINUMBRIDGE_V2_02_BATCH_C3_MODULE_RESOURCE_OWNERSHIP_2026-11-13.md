# V2-02C3 — Module Resource Ownership Audit

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source audit complete for the 35 registered module entry points; two resource-scope escapes corrected. Deeper service-internal resource tracing and runtime fault injection remain open.

> **Correction — 2026-12-02 (V2-01B standalone-core reconciliation, branch `feature/standalone-core` head `15ab6d21`):** the branch now registers **38** module entry points, not 35. The `population` entry in the table below is confirmed present on this branch (registered in `Platinum.java`, 51 files in `core/population/`, context-owned listeners/tasks, gameplay enabled in config). The three entries this review does **not** cover are the newer `vitality`, `starter-kit` and `majority-sleep` modules — they need the same entry-point resource-ownership review. The ownership contract below is unchanged; only the inventory count is corrected. See [V2-01B standalone-core reconciliation](PLATINUMBRIDGE_V2_01B_STANDALONE_RECONCILIATION_2026-12-02.md).

## Ownership contract confirmed

- `ModuleRegistry` owns registration, dependency resolution, startup order, module states, partial-startup rollback and reverse-order shutdown.
- Each module receives one `ModuleContext`. Its listener, repeating-task, delayed-task and explicitly tracked `AutoCloseable` resources are closed in reverse registration order.
- Listener cleanup is registered before Bukkit listener registration, so partial registration failure still has a cleanup action.
- Module startup exceptions and linkage failures trigger rollback of the failed module without aborting independent modules.
- Intentional `markBlocked` startup outcomes also roll back resources created before the module declares itself blocked.
- Dependency declarations are normalised and checked; missing/unavailable dependencies block dependants. Startup order is dependency-resolved and shutdown uses the reverse of the actual lifecycle order.
- `ModuleContext` repeating tasks use a one-failure gate, record diagnostics and cancel after a task exception. One-shot tasks are also tracked for shutdown.

## 35 registered module entry points reviewed

| Module ID | Entry-point ownership observation |
|---|---|
| `profiles` | Context-owned player listener and periodic profile persistence task |
| `abilities` | Context-owned ability listener |
| `combat` | Context-owned listeners and encounter flush task; EncounterDirector explicitly tracked |
| `content` | No direct Bukkit listener/task registration in module entry point; content service is module-owned |
| `items` | No direct Bukkit listener/task registration in module entry point; item identity/factory services are module-owned |
| `equipment-mastery` | Context-owned mastery listener |
| `platform` | No direct listener/task registration in module entry point; platform services are module-owned |
| `ui` | Context-owned UI listener; UI service explicitly tracked |
| `mob-profiles` | Context-owned listener and delayed/repeating tasks |
| `mob-behaviours` | Context-owned repeating behaviour task |
| `audit` | Audit writer explicitly tracked and closed by module context |
| `economy` | No direct listener/task registration in module entry point; economy service lifecycle remains module-owned |
| `shop` | Context-owned listeners and repeating task; shop service explicitly tracked |
| `skills` | No direct listener/task registration in module entry point; progression service lifecycle remains module-owned |
| `character-build` | No direct listener/task registration in module entry point; build service lifecycle remains module-owned |
| `professions` | Context-owned profession listeners |
| `hud` | Context-owned listener and refresh task; join callback now uses tracked one-shot task |
| `admin` | No direct listener/task registration in module entry point; admin service lifecycle remains module-owned |
| `sleeves` | Prototype listener remains context-owned; player-facing route is separately disabled/removed |
| `placeholders` | No direct listener/task registration in module entry point; placeholder service lifecycle remains module-owned |
| `progression-gameplay` | Context-owned progression gameplay listener |
| `survival` | Context-owned listeners and periodic simulation tasks; medical treatment task now uses context ownership |
| `movement-abilities` | Context-owned movement listener |
| `aerial-traversal` | Context-owned traversal listener |
| `forge` | No direct listener/task registration in module entry point; Forge service lifecycle remains module-owned |
| `trade` | Context-owned listeners and repeating tasks; transaction service explicitly tracked |
| `spawn-village` | Context-owned listener and repeating task |
| `community` | Context-owned community listener |
| `properties` | Context-owned property listener |
| `quests` | Context-owned listeners and repeating task; quest service explicitly tracked |
| `marketplace` | Context-owned listener and repeating task |
| `adventure` | Context-owned listeners and repeating tasks |
| `population` | Context-owned population listeners and repeating tasks |
| `vehicles` | Context-owned vehicle listener |
| `explorer` | No direct listener/task registration in module entry point; discovery/Atlas services remain module-owned |

The inventory above describes module entry-point registration, not a claim that every nested service has been exhaustively fault-injected.

## Source defects corrected

1. **HUD join callback escape:** `HudModule.onJoin` previously called `Bukkit.getScheduler().runTask` directly. It now retains its owning `ModuleContext` and uses `runTaskLater(..., 0L)`, which is registered for shutdown cleanup.
2. **Survival medical treatment escape:** the per-player medical-station treatment task previously used `Bukkit.getScheduler().runTaskTimer` directly. It now uses `ModuleContext.runTaskTimer`, so module disable and partial-startup rollback cancel it along with the module's other tasks.

No module entry point in the reviewed set directly calls Bukkit's plugin manager to register a listener. The listener/task escape scan of these module files found no other direct scheduler or event-registration call after the two corrections.

## Retained ownership boundaries / limitations

- Some services own files, journals, caches or other AutoCloseable resources and are explicitly registered through `context.track`; a full nested-service graph, every file handle and every background executor still needs separate service-by-service inspection.
- Services constructed outside the module registry (legacy bootstrap managers, shared plugin-level APIs, and world-profile/ownership services) remain plugin/bootstrap-owned and must not be double-closed by modules.
- Bukkit's plugin-wide task cancellation on plugin disable remains a final platform safety net, not a substitute for module-level ownership.
- Existing feature-gated listeners/tasks still depend on their current module/feature checks; this batch does not claim all 35 modules have migrated every nested config toggle to FeatureRegistry.
- Runtime startup-failure injection, disable/re-enable checks, listener leak checks and task-count acceptance are not performed under the source-only restriction.

## Verification

Source inspection and source edits only. Existing tests were not run; no new runtime claim is made. No build, compilation, CI, JAR, Paper startup, MineKeep change, deployment or release was performed.

## Next

V2-02D — feature-level adoption: reconcile every feature definition and action route against independent gates, readiness reasons, dependency impact and registration behaviour.
