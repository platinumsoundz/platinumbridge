## V2-04G command authorization convergence — 2026-11-15

The central PlatinumCommand no longer calls Bukkit hasPermission(...) directly. Performance diagnostics, feedback-review suggestions and owner-tester reset now resolve through the named CapabilityService allowlist. This keeps the permission-node compatibility mapping in one place and preserves the current Bukkit permission strings.

The 43 command-root bindings, 38 declared permission-node mappings and module dependency comparison remain as previously recorded. This change does not complete the repository-wide action-level sweep: direct permission checks in other commands, listeners, services and menu actions still require source review. Tests were authored but not run; runtime permissions and console support remain unverified.

---

# Command, capability and lifecycle audit

Source-only audit checkpoint: 2026-11-15. This document records static repository findings; it is not a substitute for running the plugin or testing permissions on a live server.

## Command registration

The current `plugin.yml` declares **43 command roots**. The startup command stage binds **43 matching roots**: no descriptor command is missing a binding, no extra binding exists, and no duplicate binding was found.

- `/platinum` is the central command surface.
- `/menu`, economy, trade, progression, moderation, diagnostics and recovery roots are bound to `PlatinumCommand`.
- `/atlas` is handled by the separate `AtlasCommand`; it is player-only and checks the `explorer.atlas` capability.
- `/grave` and `/tombstones` share the same player-only recovery handler.
- `/grave review` and `/tombstones review` require the dedicated `admin.tombstones.review` capability.

Command roots declared in the descriptor:

```text
platinum, menu, population, grave, tombstones, atlas, feedback, vitals,
balance, pay, market, guildbank, trade, companions, progress, xp, level,
skills, abilities, ability, survival, event, moderate, admin, diagnostics,
health, modules, platform, config, setup, rewards, money, economy, plugins,
debug, performance, onboarding, profile, challenge, recovery,
dungeon-recovery, world, tester
```

## Permission mapping and tab completion

- The descriptor contains 38 individual permission nodes (excluding the composite `platinum.moderator` parent); every node is mapped by `CapabilityService`. The existing `CapabilityPermissionCoverageTest` checks this relationship.
- Unknown capability IDs fail closed.
- Moderation suggestions now match the individual warn, mute/unmute, kick and temp-ban/unban permissions. A reports-review-only permission no longer exposes unrelated player-moderation actions.
- Moderation tab completion includes online target names and bounded duration examples for mute and temporary bans. Handlers remain responsible for enforcing exact arguments and permissions.
- Atlas suggestions are available only to players with Atlas access. Waypoint removal and compass suggestions are drawn from that player's current world/profile waypoint list.

Tab completion is a convenience, not an access-control boundary. Direct command execution must continue to be validated by the handlers.

## Module dependency reconciliation

The startup registration stage declares **32 module IDs**. A source review of all 24 modules that override `dependencies()` found that every declared prerequisite ID exists in the startup registration list. The current graph includes dependencies such as:

| Module | Required modules |
|---|---|
| items | content |
| quests | profiles, combat, community, properties, spawn-village |
| economy | audit |
| shop | economy, items |
| community | profiles, audit, economy |
| properties | profiles, audit, community |
| marketplace | economy, community |
| forge | profiles, economy, items, audit, skills |
| combat | profiles, ui, community |
| survival | profiles, items, ui |
| movement-abilities | abilities, survival, profiles, ui |
| hud | profiles, economy, skills, ui |
| mob-profiles | ui, hud |
| professions | profiles, skills |
| character-build | profiles, skills |

The registry's existing dependency tests cover missing, disabled, registered-but-not-enabled, duplicate, invalid, ordering and cycle cases. This source comparison does not prove that every optional runtime integration is ready or that every module can start on a particular server.

## Scheduler and module lifecycle audit

A repository code search found scheduling references in 26 Java source files: 19 files contain repeating-task calls, seven contain delayed-task calls, and no direct asynchronous Bukkit scheduler call was found. Two files reference `BukkitRunnable`.

Most module-owned recurring and delayed work uses `ModuleContext`, whose tasks are isolated on failure and cancelled during module shutdown. One module-scoped exception was found in `GatheringChainService`: its falling-log visual timer used the global scheduler and did not remove the visuals if the profession module stopped mid-animation. It now uses the owning `ModuleContext`, registers visual cleanup with the module, and releases both task and cleanup registration when the animation finishes or fails.

Other direct task owners reviewed:
- `UIService` and `AuditLogService` own their repeating tasks and cancel them in `close()`.
- `TeleportCountdownService` owns per-player countdowns and cancels them on quit, competing teleport, explicit cancellation and `cancelAll()`.
- `PlatinumMenu` and the plugin startup refresh use plugin-scoped tasks rather than module-scoped tasks; Bukkit cancels plugin tasks at plugin shutdown.
- `GatheringChainService` was the module-scoped task moved into the module lifecycle above.

The scan was based on literal scheduler API searches, not a full Java call graph. Reflection, third-party scheduling and indirect wrappers are outside its scope. The remaining direct plugin-scoped tasks should be reconsidered if those services ever gain independent unload/reload lifecycles.

## Player journey source reconciliation

The current menu enum has 83 pages and all 83 are covered by the central click dispatcher: 76 individual cases and seven shared category-hub routes. The action matrix includes the newer read-only Adventure status pages. Progression, skills, character-build and equipment-mastery data ownership has also been traced to profile statistics/counters and item metadata.

This is static route and ownership evidence only. It does not establish that every GUI click, inventory operation, denial message, Java/Bedrock rendering, reconnect or restart journey works in-game.

## Reconnect and restart source trace

The core recovery entry points are present in the current source:

- **Profiles:** player join loads the profile session; quit records the leave time and unloads/saves the profile. A bounded periodic autosave also calls `saveAll()`.
- **Economy:** the native provider loads and validates its balance snapshot and append-only journal during module startup. The journal remains the recovery authority for committed balance changes.
- **Shop:** player join invokes pending order and sale recovery. Paid deliveries are checked against the durable order state and marked inventory receipts.
- **Marketplace:** player join schedules mailbox recovery on the next server tick.
- **Trade:** player join recovers pending escrow deliveries; a repeating task also reconciles online players and orphaned sessions. Ambiguous marked-item conflicts remain pending for manual review rather than being replayed.
- **Tombstones:** the service loads records at construction/startup. Interrupted claims are retained in a recovery queue and are not automatically replayed.

This confirms the source entry points and ownership paths, not their runtime ordering under every plugin load sequence or the outcome of an actual reconnect/restart. Those still require disposable-server acceptance.

## Acceptance boundary

No Gradle task, test suite, compilation, JAR build, Paper runtime, Java/Bedrock client, MineKeep server or deployment was run during this source pass. All tests added or modified remain unexecuted. Feature-gated systems remain disabled pending separate build and disposable-server acceptance.

## Command argument and unavailable-service hardening

The `/grave` and `/tombstones` handler now rejects more than the documented two arguments and requires exactly one UUID for `open`. Staff review uses the shared null-safe capability helper. Tombstone ID tab completion now treats an uninitialised optional TombstoneService as unavailable and returns no suggestions instead of allowing an `IllegalStateException` to escape the tab-completion callback.

This is source-level argument and failure-boundary hardening. It does not replace a full audit of every command argument count, console support, permission enforcement and completion branch. Command runtime acceptance remains outstanding.

## Additional command argument findings

The static argument review found two more concrete issues in the shared command handler. `/skills` previously ignored extra tokens when they did not begin the `give` action; it now rejects excess arguments rather than silently displaying the sender profile. Marketplace staff `analytics` and `reconcile` actions now require exactly the documented action token, and `/platinum market` tab completion includes the supported player actions plus staff-only analytics/reconcile suggestions for senders with the management capability.

This is targeted source hardening, not completion of the full command matrix. All command paths still require runtime permission and console acceptance.

## Fixed-arity command argument checks — 2026-11-15

The fixed-arity read-only diagnostics routes now reject unexpected arguments instead of silently ignoring them: `/health`, `/platform`, `/plugins`, `/performance`, and their `/platinum <route>` equivalents. The player-only `/vitals` command also rejects extra tokens and prints its usage. The checks are applied to both shortcut roots and the central command route, before the underlying handler runs.

This is targeted argument validation. It does not claim the full 43-root command audit is complete; each remaining handler still needs its own exact-arity, permission and console-support review.

## Final source-only argument and test declaration closeout — 2026-11-15

The recovery queue now accepts only its documented optional single scope; surplus tokens are rejected rather than silently ignored. Reward diagnostics now accepts either the base report or exactly `inspect <transaction-id>`, rejecting malformed and overlong requests before reading or displaying the ledger. Existing capability checks and read-only behaviour are unchanged.

The trade escrow test file also had duplicate declarations of two recovery tests, which would prevent Java test sources from compiling. The duplicate copies were removed; the original test coverage remains intact. This is a source correction only, not a claim that the test suite has been compiled or executed.
