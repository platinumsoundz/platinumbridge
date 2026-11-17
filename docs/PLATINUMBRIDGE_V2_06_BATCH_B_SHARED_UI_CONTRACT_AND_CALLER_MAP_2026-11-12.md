# V2-06B — Shared UI channel contract and caller map

**Date:** 2026-11-12  
**Status:** Source inspection and design specification complete; documentation only. No runtime implementation or verification.

## 1. Purpose

Define the single ownership contract for Platinum-managed transient displays before migrating callers. Preserve the existing HUD and UIService APIs during migration, and do not take over another plugin's scoreboard, title, boss bar or action bar.

This batch does not implement new visual styles or remove either current owner.

## 2. Source-confirmed ownership today

### UIService / UIModule

- `UIModule` creates and tracks one `UIService` instance.
- `UIService` manages transient action-bar and title entries by channel and priority/expiry.
- Boss bars use owner-keyed requests, one selected visible Platinum boss bar per viewer, priority arbitration, expiry, explicit owner cancellation and resumption of the next valid request.
- `clearPlayer` removes the service's transient entries and its own boss-bar state.
- The service creates only its own Bukkit boss bars.

### HudModule

- Owns per-player Platinum scoreboard instances, sidebar objective, player nameplate teams and below-name health objective.
- Also has independent owner-keyed boss bars and a separate action-bar priority claim.
- Its boss-bar path creates a distinct Bukkit BossBar for each owner. These bars are not fed through UIService's single visible priority queue, so multiple HudModule-owned bars can coexist with the UIService bar.
- Its action-bar path writes directly to the player and uses a separate claim map. It therefore cannot arbitrate against UIService entries.
- Existing external-scoreboard protection must remain: do not replace a populated scoreboard or remove another plugin's objectives/teams.

## 3. Caller map confirmed during this pass

| Source | Current display path | Use / risk |
|---|---|---|
| `MovementAbilityModule` | `UIService.actionBar`; direct `Player.sendActionBar` in exhaustion/locked/failure paths | Movement cues use the service; several feedback messages bypass it |
| `MobBehaviourModule` | `UIService.actionBar` | Nearby mob-ability feedback |
| `SurvivalModule` | `UIService.bossBarOwned` / `clearBossBar`; direct action bars and titles | Event bars use UIService; survival warnings and event-state titles still bypass the shared coordinator |
| `MobProfileModule` | `HudModule.showOwnedBossBar` / removal methods; direct title for a target | Mob tracker uses the second boss-bar registry |
| `BossPhaseListener` | direct `Player.showTitle` | Boss encounter title bypasses UIService |
| `AerialTraversalModule` | direct `Player.sendActionBar` | Exhaustion feedback bypasses the coordinator |
| `UIModule` | constructs/tracks `UIService` | Lifecycle owner |
| `HudModule` | exposes owner-scoped action-bar and boss-bar APIs | Second transient-display owner |

`QuestService` was checked in this pass: quest/challenge/achievement feedback is chat-message based in the inspected paths, not a direct action-bar/title/boss-bar call.

**Coverage limit:** this is a source-confirmed caller map for the inspected paths, not a claim that every direct Bukkit display call in all 392 Java files has been exhaustively classified. A repository-wide remaining-call scan is an explicit V2-06C migration prerequisite. Do not remove a legacy method while any caller remains.

## 4. Canonical transient-channel contract

The target coordinator should own these channels per viewer:

1. **ACTION_BAR** — one visible Platinum message; requests are owner-scoped leases.
2. **TITLE** — title and subtitle are one atomic display request with timing and expiry.
3. **BOSS_BAR** — one visible Platinum bar selected from owner-scoped requests; lower-priority requests resume when the selected request expires or is cancelled.

Each request must contain:
- Stable, validated owner ID.
- Channel and payload.
- Priority within a documented bounded range.
- Monotonic expiry time; no unbounded transient request.
- Deterministic tie-break rule.
- Optional feature/audience context where required.

Required behaviour:
- Updating an owner replaces only that owner's request.
- Cancelling an owner never clears another owner's active request.
- Expiry removes the expired request, then renders the next eligible request.
- A lower-priority request cannot replace a higher-priority unexpired request.
- Equal-priority ordering must be deterministic and tested.
- A clear operation must be owner-scoped; avoid a global channel clear in normal feature code.
- The coordinator must enforce global feature gates and the relevant per-player visibility preference at the boundary.
- Calls must be server-thread safe and fail closed when the service is unavailable.
- Quit, module disable, feature disable and plugin disable must remove only Platinum-owned requests and Bukkit objects.
- Do not claim that Bukkit exposes ownership of another plugin's action bar/title packet. Platinum can guarantee arbitration only for calls routed through its coordinator; migrate all Platinum direct sends to achieve that guarantee.

## 5. Persistent display surfaces stay distinct

The following are persistent or independently managed surfaces and must not be folded into transient priority arbitration:

- Platinum sidebar / scoreboard objective.
- Player nameplate teams and below-name health.
- Mob nameplates.
- Tab-list formatting (future/optional).

A future `HudCoordinator` may coordinate these adapters, but the first safe migration is to make `UIService` the sole transient-channel owner while `HudModule` retains its scoreboard adapter. HudModule's boss/action-bar maps should delegate to UIService during a compatibility window, then be removed only after all callers and tests migrate.

Scoreboard coexistence policy:
- Never replace a populated external main scoreboard.
- Never remove objectives, teams or entries not created by Platinum.
- If an external scoreboard prevents attachment, report the unavailable Platinum sidebar/nameplate surfaces without disabling independent transient channels.
- Optional external scoreboard integrations remain optional; no mandatory dependency.

## 6. Interface preference model — proposal, not an approved visual redesign

Retain the existing individual controls as the underlying settings. Add a saved profile preset only as a convenience layer:

- **CLASSIC:** current familiar Platinum sidebar and standard feedback.
- **COMPACT:** fewer optional lines and shorter transient messages.
- **RPG:** prioritise progression, skill and objective information.
- **MINIMAL:** keep only critical warnings and explicitly requested displays.
- **ACCESSIBILITY:** reduced decorative animation/flicker, longer readable notification timing where safe, and avoid relying on colour alone.

The profile must not silently override a player's explicit per-channel choices. Recommended precedence:

1. Global server feature gate / permission and privacy rules.
2. Explicit per-player channel toggle.
3. Selected profile defaults for settings the player has not explicitly customised.
4. Conservative platform fallback.

Store profile and explicit overrides separately so changing profile does not erase individual choices. Keep language/localisation and Java/Bedrock layout capability as separate settings/adapters; do not assume a text-size API exists. All new defaults must preserve today's behaviour unless the owner approves a different default.

This model is a proposal only. No profile enum, persistence schema or menu changes are made in V2-06B.

## 7. Migration order

1. Complete repository-wide direct display call scan and classify every call as transient, persistent or intentionally external.
2. Add owner-scoped action-bar and title requests to UIService with tests for priority, replacement, expiry, cancellation and cleanup.
3. Keep existing UIService public methods as compatibility wrappers with stable legacy owner IDs.
4. Make HudModule action-bar and boss-bar methods delegate to UIService; preserve their current method signatures until every caller is migrated.
5. Migrate direct Platinum `sendActionBar`, `showTitle` and `clearTitle` paths to the coordinator. Do not wrap third-party API calls.
6. Add lifecycle cleanup and feature-toggle tests, including one owner ending while another request is active.
7. Only after tests and caller scan are complete, remove duplicate registries and obsolete cleanup paths.
8. Design and implement saved interface profiles separately from transient-channel consolidation.

## 8. Acceptance checks for V2-06B

- Existing channel semantics and public compatibility paths are documented.
- Current known caller paths and unclassified coverage limits are recorded.
- Priority, ownership, expiry and cleanup rules are unambiguous.
- Scoreboard/nameplate ownership remains separate and conflict-aware.
- Profile presets are explicitly proposals and do not alter current defaults.
- No source code, config, player data or live server behaviour was changed.

## 9. Next batch

**V2-06C:** finish the repository-wide display call-site inventory, add the shared transient-channel coordinator contract/tests, and migrate duplicate HudModule transient registries in small reversible steps. Keep the player profile/preset implementation behind the later UI preference sub-batch. Build and tests must be run and reported; Paper/Java/Bedrock visual acceptance remains a separate gate.


## Implementation update — V2-06C1 (2026-11-12)

The first coordinator migration slice is now source implemented:

- Added `UIRequestRules` with deterministic priority/recency selection and four focused unit tests.
- UIService now stores owner-scoped action-bar and title requests, bounds each transient channel to 32 owners, caps transient leases at 12,000 ticks and supports per-owner cancellation for one viewer or all viewers.
- Added the `hud.titles` feature gate; action-bar, title and boss-bar paths enforce their respective HUD feature gates.
- HudModule's compatibility action-bar and boss-bar methods now delegate to UIService; its separate transient registries have been removed. Scoreboard/sidebar/nameplate state remains in HudModule.
- Migrated known direct transient feedback paths in MovementAbilityModule, MobBehaviourModule, SurvivalModule, MobProfileModule, BossPhaseListener, AerialTraversalModule and TeleportCountdownService.

This is a partial caller migration, not a claim that all direct display calls across the repository have been found. V2-06C2 must complete the remaining scan and add service-level tests before this batch can be accepted. No build/test or runtime verification has passed.

The latest push workflow run `43307988921` failed before a runner was allocated (`runner_id: 0`, empty steps). This does not identify a Java compile failure and does not establish a green build.


## Implementation update — V2-06C2 (2026-11-12)

The transient ACTION_BAR/TITLE request maps now use an owner-indexed registry. Updating one owner replaces only that owner's request; cancelling an owner leaves other owners intact. Capacity and expiry pruning are enforced by the registry, and tests cover replacement, isolated owner cleanup, bounded capacity and restoration of the next live request.

UIService now checks global and per-channel feature/config gates during both rendering and expiry cleanup. Quit and plugin shutdown clear only channels with active Platinum-owned requests, rather than unconditionally clearing action bars and titles. Boss-bar owner requests are capped at 32 per viewer.

### Additional caller scan results

Further inspected command/menu, combat, ability, quest, community, adventure, shop, forge, trade, profession, spawn, vehicle, explorer, profile and legacy mechanics paths. No additional direct transient-channel calls were found in those inspected files. Chat sendMessage calls are intentionally not migrated because they are chat feedback, not transient display-channel sends.

**Coverage limit:** this scan is still not a mechanically exhaustive scan of all 262 main Java files. Do not treat the current inventory as complete. The remaining source paths must be searched before V2-06C is accepted.

**Verification:** tests are authored but not run. No Java 25 build, Paper runtime, Java/Bedrock UX test or MineKeep change has occurred.


## V2-06C2 continuation — complete main-source scan and registry edge case (2026-11-12)

- Completed a line-level scan of all **262 Java files under src/main/java** on the active branch for direct transient display APIs and related coordinator calls.
- No additional Platinum-owned raw action-bar/title/boss-bar send sites were found outside the existing UIService coordinator and the migrated wrapper/delegation paths. The remaining matches are expected calls through UIService/HudModule ownership methods, not separate raw display implementations. Ordinary chat sendMessage feedback is intentionally outside this transient-channel migration.
- The scan also reconfirmed the known migrated paths in movement, aerial traversal, mob behaviour/profile, survival, boss phase and teleport countdown code. Scoreboard/sidebar/nameplate and vanilla XP surfaces remain separate and untouched.
- Fixed a boss-bar registry edge case: owner IDs longer than 64 characters are now rejected before a per-player request map is allocated; expired boss-bar requests are pruned before checking the 32-owner capacity, so stale requests cannot temporarily block a new owner.
- Added a ninth pure registry test proving expired owners release capacity for new requests. The suite now covers replacement, owner-isolated removal, capacity, expiry/fallback, priority, recency and deterministic tie-break behaviour.
- **Not yet complete:** service-level tests against MockBukkit, Java 25 Gradle build/test, Paper runtime, Java/Bedrock UX and live server acceptance. No merge, release or MineKeep changes.
- **Exact next step:** add service lifecycle tests for action-bar/title/boss-bar owner cleanup, feature toggles, expiry rendering and compatibility wrappers; then run `./gradlew --no-daemon clean test build` on a Java 25 runner.


## V2-06C2 service-test coverage added (2026-11-12)

Added six MockBukkit-backed UIService tests covering per-viewer owner isolation, cross-viewer owner cleanup, action-bar feature-toggle cleanup, boss-bar owner removal, the legacy compatibility owner and service shutdown/rejection after close. Together with the nine pure UIRequestRules tests, 15 focused UI tests are now authored. They have not yet been executed; a Java 25 Gradle build/test result is still required before acceptance.


## V2-06C2 test expansion (2026-11-12)

Expanded `UIServiceTest` to eight MockBukkit-backed tests. The added cases cover title owner isolation and real service expiry after the one-tick lease elapses and the coordinator's five-tick pass runs. Combined with nine pure `UIRequestRulesTest` cases, **17 focused UI tests are authored**. They remain unexecuted because the latest GitHub Actions job failed before allocating a runner (zero steps; no job log was available). Do not report a passing build.


## V2-06C2 boss-bar arbitration edge case (2026-11-12)

Corrected the no-arbitration path so it clears previous boss-bar owners before applying the 32-owner capacity check. This ensures the configured single-owner replacement behaviour still works when the registry had previously reached its limit. Added a MockBukkit test that fills the registry to capacity, disables arbitration, and confirms a replacement owner is accepted. **18 focused UI tests are now authored** (nine pure registry tests and nine UIService tests); none has been executed yet.


## V2-06C2 latest checkpoint and verification blocker (2026-11-12 22:26 UTC)

- Main-source audit is complete: all 262 `src/main/java/**/*.java` files were scanned for transient action-bar/title/boss-bar APIs and related ownership calls. No additional raw Platinum-owned transient send sites were identified beyond the central coordinator and already-migrated compatibility/delegation paths.
- Added registry edge-case coverage and corrected boss-bar no-arbitration replacement ordering.
- Current focused tests authored: **9 UIRequestRules tests + 9 UIService MockBukkit tests = 18**.
- Latest source commit: `3643db5be48bb81f5558542e3da2193f7467ad9f`.
- Latest CI run `43319877404` failed almost immediately. GitHub reports a completed failed job with no step list; the workflow never produced a Gradle log or artifacts. The preceding runs show the same pre-runner failure pattern. This is still an infrastructure/runner blocker, not a source compile/test result.
- V2-06C2 remains **source implemented, verification pending**. No successful Java 25 Gradle run, Paper runtime, Java/Bedrock client acceptance, merge, release or MineKeep change.
- **Exact resume:** run `./gradlew --no-daemon clean test build` in an available Java 25 environment; resolve any actual compile/test failures; then verify the Paper runtime before accepting V2-06C2.
