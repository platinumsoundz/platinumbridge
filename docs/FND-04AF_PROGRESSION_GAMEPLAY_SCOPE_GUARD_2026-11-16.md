# FND-04AF — Progression gameplay bootstrap dependency guard — 2026-11-16

The Test Mode bootstrap already skipped construction of the global `ProgressionService` and `ProgressionUnlockService`, but the module-registration sequence still attempted to construct `ProgressionGameplayModule` with a null progression dependency.

The registration is now LIVE-only. Under TEST scope the module is not constructed or registered, and the bootstrap logs that profile and reward transaction isolation is incomplete. This avoids a misleading module-construction failure and prevents progression event listeners/reward writes from being introduced by a future Test Mode bootstrap.

The module registry's unconditional TEST activation barrier remains in place. This is future-facing defence in depth and does not enable Test Mode. No progression profile, XP, skill or reward data was changed.

Tests/build were not run; no runtime or server acceptance is claimed.