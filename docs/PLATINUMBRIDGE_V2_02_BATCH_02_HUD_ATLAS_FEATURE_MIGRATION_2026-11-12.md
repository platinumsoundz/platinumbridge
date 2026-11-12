# V2-02B — Migrate HUD and Atlas Feature Gates

**Date:** 2026-11-12  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Work package:** Phase 1 / V2-02 Module and Feature Architecture / sub-batch B  
**Status:** Implemented in source; full CI verification pending

## Purpose

Prove that the shared FeatureRegistry can replace selected scattered boolean checks without changing existing configuration names, defaults, player preferences, world ownership or protected navigation behaviour.

## Migrated feature declarations

### Unified HUD

The `hud` module now declares seven features:

- `hud.core` — `core.hud.enabled`
- `hud.sidebar` — `core.hud.sidebar.enabled`
- `hud.nameplates` — `core.hud.nameplates.players`
- `hud.player-health` — `core.hud.health.players-below-name`
- `hud.mob-tracker` — `core.hud.mob-tracker.enabled`
- `hud.boss-bars` — `core.hud.boss-bars.enabled`
- `hud.action-bars` — `core.hud.action-bars.enabled`

Existing defaults remain unchanged. Player-specific persistent preferences remain an additional user-level choice and cannot switch on a globally disabled feature. When `hud.core` is disabled, the module registers neither its shared listener nor its refresh task. Individual HUD channels are gated independently; the shared HUD listener/refresh task remains while another enabled channel still needs it.

### Atlas and Explorer

The `explorer` module now declares:

- `atlas.landmark-discovery` — `core.atlas.landmarks.enabled`, default off.
- `explorer.scope` — `core.explorer.scope.enabled`, default off.

Landmark proximity and Explorer Scope listeners use the feature-gated registration helper. When either feature is disabled, its dedicated listener is not registered. Atlas waypoint storage and the existing personal waypoint commands remain available as before.

## Protected behaviour and unchanged scope

- Existing configuration paths and defaults are retained; no migration or config rename is introduced.
- World/profile ownership checks for Atlas discovery remain in place.
- The user's existing player-finding/player-tracking compass behaviour has not been located fully and remains protected. No compass target writes or player tracking behaviour were changed.
- No native XP bar overlay was implemented.
- No existing reward, economy, player data or world behaviour was changed.

## Acceptance and remaining work

- [x] HUD core and independent display-channel feature declarations.
- [x] HUD runtime checks use resolved feature state while retaining player preferences.
- [x] Core HUD off prevents listener and refresh-task registration.
- [x] Atlas landmark and Explorer Scope declarations retain opt-in defaults.
- [x] Atlas/Scope listeners use feature-gated registration.
- [x] Unit tests added for HUD and Atlas feature declarations.
- [ ] Full Java 25 / Paper 26.1.2 CI compile, JUnit and JAR verification.
- [ ] Disposable Paper acceptance: toggle each feature independently and verify no unwanted listener/task/output.
- [ ] Add operator-facing feature status and dependency-impact preview in V2-02C.

## Safety

No MineKeep/live-server changes, world edits, player-data migrations, merges or releases were performed.
