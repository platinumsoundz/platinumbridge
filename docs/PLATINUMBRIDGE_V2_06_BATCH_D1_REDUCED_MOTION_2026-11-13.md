# V2-06D1 — Reduced-motion title presentation

**Date:** 2026-11-13  
**Status:** Source implemented; build, tests and runtime acceptance deferred to the Owner's final verification pass.

## Behaviour

- Added a reduced-motion default to InterfaceProfile.
- ACCESSIBILITY enables reduced motion. CLASSIC, COMPACT, RPG and MINIMAL retain the current title transitions.
- UIService checks the viewer's saved interface profile when rendering a title.
- ACCESSIBILITY titles use zero fade-in and fade-out while retaining the existing 1.5-second display/hold time.
- If the profile service is unavailable, UIService safely retains the existing title timing.

## Boundaries

This is a focused accessibility improvement, not full accessibility completion. Particle and sound reduction, font scaling, localization, Bedrock-specific menu adaptation and a full contrast/visibility review remain open.

## Verification

Added a regression test asserting reduced-motion defaults for all five profiles. No test or build was run. Paper and Java/Bedrock client acceptance remain pending. No merge, release, deployment or live-server action occurred.
