# V2-04E2 — Service-owned configuration reload lifecycle

**Date:** 2026-11-15  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added the `ConfigReloadParticipant` contract with side-effect-free preparation, apply, rollback and post-apply verification.
- `ConfigurationEngine` now distinguishes restart-required settings from service-owned settings during validated reload.
- A service-owned path is refused unless exactly one registered participant claims it. Duplicate owners and missing owners fail closed.
- All participants prepare before the active in-memory configuration is changed.
- If applying or verifying any participant fails, the engine rolls back attempted participants in reverse order and restores the previous in-memory configuration. Rollback failures are reported as requiring manual recovery.
- `HudModule` now owns `core.hud.update-interval-ticks`. It schedules the replacement refresh task before cancelling and releasing the previous task, and exposes a verification/rollback boundary.
- The HUD module registers its participant only after successful module enable. If the module is unavailable, service-owned reload of that path is refused rather than applied without an owner.
- Added source tests for the participant's prepare/apply/verify/rollback contract and for the HUD setting's service-reload policy.

## Safety boundaries

- Unknown settings remain restart-required.
- All settings other than the explicitly live and service-owned allowlists remain blocked from live reload.
- The protected setup-only reload path remains separate and unchanged.
- This changes only runtime reload behaviour when an administrator explicitly invokes the existing validated reload route. It does not edit an existing server config file or automatically reload anything.
- No other HUD settings were promoted to live/service reload. Scoreboard ownership, UI preferences and module/feature enablement retain their existing rules.

## Verification

Tests were authored but not run. No Gradle build, compilation, CI run, JAR, Paper runtime, MineKeep/live-server action, deployment, merge or release was performed.
