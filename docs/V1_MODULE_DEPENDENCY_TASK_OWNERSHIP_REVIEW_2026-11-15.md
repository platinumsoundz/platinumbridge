# Platinum Core V1 — Focused Module Dependency and Task Ownership Review

**Date:** 2026-11-15  
**Branch:** `feature/standalone-core`  
**Scope:** Focused source review of module declarations, bootstrap registration, scheduler ownership and selected cross-module service access.  
**Status:** One source defect corrected; broader module-by-module dependency inventory remains in progress. No build or runtime verification.

## 1. Lifecycle contract observed

- `PlatinumModule.dependencies()` declares required module IDs; its default is an empty list.
- `ModuleRegistry` normalises dependency declarations, resolves a stable startup order, blocks modules with unavailable required dependencies, rolls back failed startup and closes modules in reverse resolved order.
- Each enabled module receives one `ModuleContext`.
- `ModuleContext.registerListener`, `runTaskTimer`, `runTaskLater` and `track` register cleanup resources; shutdown closes them in reverse registration order.
- Repeating tasks are guarded against task exceptions and cancelled after their first failure. One-shot task exceptions are recorded by the context.
- Feature dependencies are distinct from module dependencies: a module can be enabled while an individual feature is disabled or blocked.

## 2. Confirmed dependency declarations in the inspected source

| Module | Declared required modules |
|---|---|
| profiles | none |
| economy | audit |
| shop | economy, items |
| community | profiles, audit, economy |
| marketplace | economy, community |
| properties | profiles, audit, community |
| quests | profiles, combat, community, properties, spawn-village |
| spawn-village | profiles, audit |
| survival | profiles, items, ui |
| adventure | profiles |
| mob-profiles | ui, hud |
| vehicles | profiles |
| population | none |
| trade | none |

This is a focused crosswalk, not yet a complete inventory of all registered modules. The module registry currently registers a wider set of modules in `Platinum.java`; each remaining module still needs its declaration and actual service access compared.

## 3. Task ownership observations

The following inspected modules schedule recurring or delayed work through `ModuleContext`:

- profiles — bounded profile autosave and owner/tester access follow-up.
- survival — player simulation, bleeding, stamina, event director and delayed recovery work.
- community — monthly settlement policy.
- adventure — activity/pet recovery and delayed companion work.
- population — bounded extraction recovery, roaming and respawn work.
- mob-profiles — loaded-entity refresh and health-nameplate refresh.
- shop — auto-sell chest processing.
- marketplace — periodic service maintenance.
- vehicles — delayed follow-up work.

### Defect found and corrected

`PlayerTradeService.cancelSession` retried a failed durable escrow cancellation using `Bukkit.getScheduler().runTaskLater` directly. That task was not registered with the owning module context and therefore was outside the standard task cleanup/diagnostic boundary.

Correction:
- `PlayerTradeService` now receives its owning `ModuleContext`.
- Cancellation retries now use `moduleContext.runTaskLater`.
- `TradeModule` passes its context when constructing the service.
- Existing bounded retry count, durable escrow ordering, and shutdown guard remain unchanged.
- The service is still tracked by `TradeModule`; its feature remains blocked by the existing default-off acceptance gate.

Commits:
- `e0f6bf466da52b814d96e44182c9cec06ba24715` — task ownership fix.
- `01b63f11403b46392693df529ec6269d17118290` — module-context injection.

No trade feature gate, owner policy, permission or escrow data format was changed.

## 4. Dependency interpretation and remaining review

- Required dependencies should represent services a module cannot safely operate without. Optional integrations must be guarded and should not block unrelated module startup.
- `TradeModule` currently has no declared dependency. Its audit integration is explicitly conditional and therefore optional; the inspected service does not directly call the economy/profile modules. Its feature remains default-off and intentionally blocked pending acceptance.
- `PopulationModule` declares no module dependency and exposes its own feature gates default-off; this review did not establish a need to add a dependency.
- The registry dependency graph and the feature registry graph must be reviewed separately. A feature dependency must not be mistaken for a required module dependency.
- Further review is required for all remaining registered modules, constructor-injected module references, direct `Platinum.get*Module()` calls, optional adapters, and any scheduler calls outside `ModuleContext`.

## 5. Verification and next actions

- Source review only; no Gradle build or tests were run.
- No runtime task behaviour was verified.
- Continue the inventory for all remaining registered modules and inspect module constructors/service access against declarations.
- Add a focused lifecycle regression test if the existing test harness can exercise context-owned delayed task cancellation without introducing a new server-mocking dependency.
- Keep all existing gated features disabled until their separate acceptance requirements pass.

**Conclusion:** The inspected module framework already provides dependency-resolved startup and context-owned cleanup. One direct scheduler bypass in the gated Trade service was corrected. This does not certify the entire module graph; the remaining modules still need a complete source crosswalk.
