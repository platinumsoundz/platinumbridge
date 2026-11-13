# V2-09 P3-01 — Combat and ability safety hardening

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added overflow-safe monotonic cooldown arithmetic for ability activation deadlines and remaining-time calculation.
- Ability definitions now reject cooldown durations that cannot be represented safely in nanoseconds.
- AbilityService uses the shared cooldown arithmetic, preserving existing activation gates, cancellation events and success events.
- CombatService now caches its immutable priority-sorted modifier order and rebuilds it only when a modifier is registered or removed, rather than allocating and sorting on every damage event.
- Added focused cooldown arithmetic tests; not run.

## Safety

- No damage formula, weapon balance, defence cap, PvP policy, safe-zone policy, ability cost or stamina cost was changed.
- Cooldowns remain session-scoped and are cleared on player quit as before; durable cooldown persistence is not claimed.
- Ability actions remain responsible for their own side-effect/recovery behaviour. The shared service does not claim rollback of partial action execution.
- CharacterStatProvider values are not yet consumed by combat; integration requires explicit balance caps and feature configuration.

## Verification

Tests were authored only. No build, compilation, tests, CI, JAR, Paper runtime, Java/Bedrock client, server, deployment, merge or release action was performed.
