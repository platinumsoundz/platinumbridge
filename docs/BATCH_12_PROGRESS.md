# Batch 12 — Survival Depth and World-Event Director Progress

**Status:** IN PROGRESS — first source slices committed; no build, test execution, JAR or runtime acceptance is claimed.  
**Branch:** `feature/standalone-core`  
**Updated:** 2026-11-10

## Delivered source slices

### Shared Event Director foundation
- Added event kinds for Blood Moon, Acid Rain, Zombie Horde, Supply Drop, Blizzard, Heatwave, Toxic Fog, Drought, Flood and Meteor Shower.
- Added validated plans and bounded world-space regions (maximum 65,536 blocks, maximum 512 × 128 × 512 dimensions and Minecraft coordinate bounds).
- Added non-overlapping region reservations, preview validation, bounded schedule capacity, warning/active/resolution phases, immediate start, pause/resume and cancel.
- Added participation contribution tracking with per-action anti-AFK cooldowns, per-player caps, participant limits and one-time reward-claim markers.
- Added event-state export/restore validation. Runtime event service does not edit blocks, load chunks, spawn entities or award rewards.

### Event persistence and staff controls
- Added `plugins/Platinum/events/director.yml` persistence with 4 MiB size bound, staged writes, file forcing, atomic replacement and a backup.
- Invalid primary state falls back to the previous backup; a corrupt primary is not allowed to overwrite a known-good backup on the next save.
- Survival module restores event state at startup, saves periodically and on shutdown, and exposes the shared director service.
- Added staff `/platinum event` commands for list, preview, schedule, start, pause, resume, cancel and enabling/disabling the supported event types.
- Added a Nether Star staff toggle for the Event Director. Parent World Events cannot be disabled while non-terminal event reservations remain.
- Event Director and new event types default off. The service is non-destructive; no terrain-editing event adapter is enabled.

### Survival depth foundations
- Added profile-backed survival history counters for total survival time, dehydration, temperature stress, infection, injury time, medical treatments, food-illness episodes and hydration restored.
- Exposed the history through `/platinum survival status`.
- Added shelter quality scoring from roof coverage and enclosure. Acid Rain exposure now recognises a solid roof directly above the player; it checks only already-loaded nearby chunks and treats unavailable neighbouring chunk data conservatively.

### Focused test source added
- Event lifecycle, region overlap/preview, phase transitions, pause/resume, contribution cooldown, duplicate reward claims and unsafe bounds.
- Event persistence round-trip, paused-state recovery, invalid-primary backup fallback and empty-store handling.
- Survival history counters and bounds.
- Shelter quality scoring and bounds.
- Event Director config fail-closed defaults and limits.

**Important:** These are committed test sources, not executed test results.

## Remaining Batch 12 work

1. Integrate player participation actions into real event objectives and connect the reward-claim marker to the shared atomic profile reward transaction.
2. Implement warning/approach/active/resolution effects and bounded entity/spawn budgets for Horde, Supply Drop, Blizzard, Heatwave and Toxic Fog.
3. Add food and water contamination, disease stages, treatment and safe-water identification; current food-poisoning handling remains limited.
4. Complete shelter material/heat/water scoring and player feedback; current shelter scoring is an initial roof/enclosure measure.
5. Add medical stations with ownership, treatment timing, cancellation and safe item refund.
6. Implement drought/flood/meteor only after a world-change journal, protection/claim checks, chunk-safe queue, emergency restore and restart recovery exist. Until then these remain non-destructive placeholders and must not edit terrain.
7. Add event schedule/history UI and clearer player warning/status presentation; staff commands are currently the control path.
8. Add runtime acceptance for event lifecycle, pause/restart recovery, reward idempotency, Java/Bedrock HUD and chunk/region safety.

## Verification boundary

- Latest inspected Gradle run `42781615102` and Maven run `42781614814` failed before job steps or logs were available; no compiler or test result was produced.
- No clean build, executed unit suite, JAR/checksum, Paper boot, event runtime test, Java/Bedrock acceptance or MineKeep compatibility is claimed.
- Batch 12 is not complete. Batch count remains 12/24 completed source batches (50.0%); Batch 12 is in progress and is not counted as complete.
- No merge, release, deployment, live MineKeep change, production config change or player-data migration was performed.

## Next implementation slice

Connect the event lifecycle to real, non-destructive player-facing event objectives and the shared atomic reward claim service. Keep all new event types disabled by default until their runtime effects and cleanup pass acceptance.
