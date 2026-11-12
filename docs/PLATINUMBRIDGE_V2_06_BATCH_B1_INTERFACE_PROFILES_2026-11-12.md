# V2-06B1 — Persistent interface profiles and HUD defaults

**Date:** 2026-11-12  
**Status:** Source implemented; build, tests and runtime acceptance deliberately deferred to the Owner's final verification pass.

## Scope delivered

- Added saved CLASSIC, COMPACT, RPG, MINIMAL and ACCESSIBILITY interface profiles.
- Increased the player profile schema from 9 to 10. Existing profiles remain readable; profiles without the new key default to CLASSIC.
- Invalid stored profile names safely fall back to CLASSIC with a warning.
- Added a profile-setting control to the existing Profile & Privacy menu. Changes save immediately and roll back in memory if persistence fails.
- Connected the selected profile to the four existing HUD preference defaults: sidebar, player health, player nameplates and mob tracker.
- Existing explicit per-player HUD toggles remain authoritative over profile defaults. Server feature/config gates remain authoritative too.
- CLASSIC preserves previous HUD defaults. COMPACT and ACCESSIBILITY reduce optional nameplate/mob-tracker clutter. MINIMAL hides the four optional HUD surfaces by default. RPG retains the full HUD.

## Compatibility and boundaries

- No existing player preference is overwritten when a profile changes; explicit HUD overrides continue to win.
- Legacy profiles are not rewritten merely by loading them. The CLASSIC default is applied in memory and persisted on the next normal save.
- Profile privacy, leaderboard privacy, progression, economy and gameplay state are unchanged.
- This batch does not claim localization, font scaling, Bedrock-specific menu adaptation, reduced particle/sound effects or Java/Bedrock acceptance. Those remain later work.
- No tests, Gradle build, CI runner, Paper runtime, client test, merge, release or live-server action was run.

## Owner verification notes

- New enum and profile schema migration should be covered by PlayerProfileTest and PlayerProfileStoreTest.
- In-game acceptance should switch through all five profiles, confirm the four HUD defaults, then explicitly toggle each channel and confirm the explicit choice survives profile switching and reconnect.
- Confirm CLASSIC matches the previous default experience before accepting the migration.
