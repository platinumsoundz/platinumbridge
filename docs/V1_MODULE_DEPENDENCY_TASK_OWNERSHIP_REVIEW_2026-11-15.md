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

## 2. Registered module dependency inventory

The bootstrap in `Platinum.java` registers **38 first-party modules**. Their declared required-module dependencies are:

| Module | Required modules |
|---|---|
| profiles | none |
| abilities | none |
| combat | profiles, ui, community |
| content | none |
| items | content |
| equipment-mastery | profiles, items |
| platform | none |
| ui | none |
| mob-profiles | ui, hud |
| mob-behaviours | ui |
| audit | none |
| economy | audit |
| shop | economy, items |
| skills | none |
| character-build | profiles, skills |
| professions | profiles, skills |
| hud | profiles, economy, skills, ui |
| admin | audit |
| sleeves | profiles |
| placeholders | none |
| progression-gameplay | profiles, skills |
| survival | profiles, items, ui |
| vitality | profiles |
| starter-kit | none |
| majority-sleep | none |
| movement-abilities | abilities, survival, profiles, ui |
| aerial-traversal | survival, profiles, ui |
| forge | profiles, economy, items, audit, skills |
| trade | none |
| spawn-village | profiles, audit |
| community | profiles, audit, economy |
| properties | profiles, audit, community |
| quests | profiles, combat, community, properties, spawn-village |
| marketplace | economy, community |
| adventure | profiles |
| population | none |
| vehicles | profiles |
| explorer | none |

This table records the declared graph, not a proof that every runtime access is correctly declared. The next pass must compare every constructor-injected reference and every direct `Platinum.get*Module()` call against this graph, including whether the use is mandatory or optional. Feature-level dependencies remain a separate graph.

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

**Conclusion:** The declared dependency inventory covers all 38 registered modules. The framework provides dependency-resolved startup and context-owned cleanup. One direct scheduler bypass in the gated Trade service was corrected. Runtime service-access cross-checking and a repository-wide scheduler scan remain open.


## 6. Follow-up scheduler scan of all 38 registered module classes

A follow-up scan inspected the scheduler call sites in all 38 registered module entry classes. Every scheduler call found in those classes routes through the owning `ModuleContext` (`runTaskTimer` or `runTaskLater`). No direct `Bukkit.getScheduler()` call was found in the 38 module entry classes.

The earlier `PlayerTradeService` direct scheduler bypass was in a service class rather than the module entry class and has already been corrected to use the injected `ModuleContext`. This scan does **not** prove that no direct scheduler call exists anywhere in the 446-file Java source tree; service/helper classes outside the module entry classes still require a repository-wide scan. The report therefore closes the module-entry scheduler scan only, not the entire repository scheduler audit.

## 7. Runtime service-access cross-check notes

The source review compared the declared module dependencies with direct module lookups in the inspected module entry classes. Observed lookups outside the declared dependency set are optional integrations and are guarded by null checks, feature/config checks, or exception handling that fails closed or leaves the optional enhancement neutral. Examples include:

- Survival's Quest/Combat encounter integration is best-effort and exception-guarded.
- Mob Profiles' Survival, Profiles, Skills and Community scaling enhancements are optional and exception-guarded; UI/HUD services used for required feedback are declared.
- Adventure's Spawn Village and Property protection integrations fail closed when configured protection is unavailable; Economy/Audit enhancements are checked before use.
- Vehicle's Property deployment protection fails closed when unavailable; Quest race progress is best-effort.
- Population's Spawn Village and Property integrations are checked for availability before use.
- HUD's Survival indicators are optional; its Profiles/Economy/Skills/UI dependencies are declared.
- Profession payout's Economy integration is a best-effort reward and catches service unavailability.
- Player Profiles' owner-only tester helpers use Skills/Abilities/Economy, but those are optional administrative helpers rather than startup prerequisites for normal profile operation.

No new required dependency edge was added in this review. The inventory remains source-level evidence; runtime startup and feature interaction still require build and disposable-server verification.


## 8. Additional service-level scheduler ownership repairs

The broader selected-service scan found direct Bukkit scheduler calls in five module-owned services. Those callbacks are now registered through their owning `ModuleContext`:

| Service | Work moved under module context |
|---|---|
| `DungeonChallengeService` | Deferred dungeon instance-return cleanup after respawn |
| `MarketplaceService` | Player-join settlement/mail recovery |
| `CommunityService` | Async chat moderation, guild/party chat, mail and report callbacks |
| `QuestService` | Dialogue expiry and async dialogue response callbacks |
| `SpawnVillageService` | First-join routing, blueprint apply ticks and block-edit recording callbacks |

Source commits:
- Dungeon: `2666328d8404342ee1e9822c38b72122f4ff051d`, `feb20d2966c49b606c224966cc4efc2d2fa6dd28`, `1b837521457f08a9f0701879a952d2b7e95c715c`.
- Marketplace: `165ee92c610db6dcdf3874bb06a8127788a8b3a9`, `b57e155e6c2db98489d0930361a49382c15709ce`.
- Community: `5788d5c914bf0349f40babd9a1928abefa0f8c65`, `a101e77182e5ac57bc3a074e4923ef47cc1e565d`.
- Quests: `4e9b672ba28c00675c46be30f14ee6505b53734f`, `9180b1f7d28725617b9552276c3aa2ffc1768cdb`.
- Spawn Village: `f060858ddfde68120e596cbd06641a89639766b4`, `78d8f112452d6add8e170d93824a73118be624aa`.

The scheduler calls remaining in the selected source review belong to explicitly self-managed services with their own shutdown path: `UIService` is tracked as an `AutoCloseable` by the UI module; `TeleportCountdownService` exposes `cancelAll` and is cancelled by plugin shutdown; `RuntimeHealthMonitor` and `AdaptivePerformanceService` are closed by plugin shutdown; `PlayerQualityOfLife` is disabled by plugin shutdown. These were not converted because their lifecycle is already explicitly owned outside a feature module.

This is a targeted source scan, not a claim that every one of the 446 Java files has been exhaustively searched. All five identified module-owned service bypasses are corrected. No build or test execution was possible because GitHub runners were not assigned to the workflow jobs.


## 9. Early cancellation now releases repeating-task registrations

A second lifecycle issue remained after moving the services to `ModuleContext`: repeating task handles stayed in the module resource deque when a service deliberately cancelled a task before module shutdown. This affected short-lived work such as spawn blueprint apply jobs and medical-station treatment.

`ModuleContext` now keeps an identity map from returned `BukkitTask` handles to their cleanup registrations and exposes `cancelTask(BukkitTask)`. Cancelling a task through this method cancels the Bukkit task and immediately releases its module resource registration. Repeating-task failure isolation also uses this path. One-shot task completion continues to remove its registration automatically. A post-registration failure-gate check closes the short-delay scheduling race.

Updated callers:
- Spawn Village blueprint apply completion/cancellation.
- Survival medical-station treatment completion/cancellation.

Added MockBukkit tests for manual repeating-task cancellation and automatic cleanup after a repeating task throws.

Commits:
- `ModuleContext` lifecycle map/cancel method: `9ba0c89ab4b8ee40401edccdc8e84a2710dcfc61`.
- Spawn Village cancellation: `2d5816c7ee4b332aac3947df4f0a8458e7e1e197`, `bce90930030b8e0b7e83226bc333283601460997`.
- Survival treatment cancellation: `94125617de8e3c4f37691a7fe1373c15bbc177e9`.
- Lifecycle tests: `695293899cdf97cfcb545ab05fe172bd8c6e0871`.
- Scheduling race guard: `044cce69873a95d1b844c175fcb036f318e900c0`.

Tests authored only; not executed. GitHub Actions runner assignment remains unavailable.
