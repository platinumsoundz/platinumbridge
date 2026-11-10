# Batch 12 — Survival Depth and World-Event Director Progress

**Status:** SOURCE COMPLETE — verification remains open.  
**Branch:** `feature/standalone-core`  
**Completed:** 2026-11-10  
**Implementation checkpoint:** `6d4df3baacc99ee751ebebb14d3b23bdbdfdea19`  
**Completion record:** [BATCH_12_COMPLETION.md](BATCH_12_COMPLETION.md)

## Delivered source scope

### Shared Event Director
- Ten declared event kinds; bounded, non-overlapping world-space regions; preview, schedule, immediate start, pause, resume, cancel and warning/active/resolution/completed phases.
- Participation caps, per-action anti-AFK cooldowns, contribution history and one-time reward claims.
- Validated event-state export/restore and bounded YAML persistence with staged writes, file forcing, atomic replacement and backup recovery.
- Staff list/preview/schedule/start/pause/resume/cancel/type controls and Nether Star master toggle.
- Player nearby/status/claim commands; event XP claims use the shared atomic profile transaction.
- Regional owner-scoped boss-bar HUD showing event type, phase, remaining active time and player contribution.

### Runtime event adapters
Five adapters are wired: Zombie Horde, Blizzard, Heatwave, Toxic Fog and Supply Drop.
- **Zombie Horde:** region warnings, loaded-chunk-only capped waves, persistent mob tags, in-region kill contribution, region-limited targeting and cleanup including later chunk loads.
- **Blizzard:** regional temperature cooling, lit-campfire mitigation and campfire-use contribution.
- **Heatwave:** regional temperature/thirst pressure and water-bottle contribution.
- **Toxic Fog:** intensity-scaled infection pressure, roof mitigation and milk countermeasure/contribution.
- **Supply Drop:** at most three tagged items at the event-region centre, only if the target chunk is already loaded; region-restricted pickup contribution; ten-minute expiry; cleanup on pause/terminal/disabled state and stale chunk reload; no duplicate spawn after restart.

### Survival depth
- Profile-backed survival history for survival time, dehydration, temperature stress, infection, injury time, medical treatments, food-illness episodes, hydration restored and events survived.
- Shelter quality assesses roof coverage, enclosure, insulating materials, lit heat sources and nearby water. It scans loaded chunks only and reports through `/platinum survival shelter`.
- Natural water collection tags source water from swamp/jungle biomes as potentially contaminated. `/platinum survival water` identifies nearby source water without loading chunks. Contaminated water can cause food illness; a lit campfire boils it into safe water.
- Food illness and infection progression are connected to survival simulation. Activated Charcoal treats food poisoning.
- Owner-bound Medical Stations can be crafted/issued, placed and removed by their owner. Treatments take five seconds; leaving the station area, taking damage, logging out or removing the station cancels. The medical supply is only consumed after the profile treatment save succeeds.

### Focused test source
Committed tests cover Event Director lifecycle and persistence, contribution/reward idempotency, survival history, shelter scoring, Toxic Fog scaling, Supply Drop bounds/expiry and water-biome risk classification. These are test sources only; execution is not verified.

## Explicit safety boundaries
- Event Director and new event types default off.
- Drought, Flood and Meteor Shower remain unavailable and cannot be scheduled/enabled. They are deferred until a reversible world-change journal, protection/claim integration, loaded-chunk queue, strict per-tick edit budget, emergency restore and restart recovery exist and are tested. No terrain-changing event adapter is implemented or enabled.
- Supply Drop is a bounded item objective, not a terrain-changing parachute/landing animation. It does not force-load or retry an unloaded target chunk.
- Water risk classification is a gameplay heuristic based on biome, not a real-world water-quality measurement.

## Verification boundary
- Latest inspected Gradle run `42788430786` and Maven run `42788362663` failed before any job steps were exposed (empty step lists); no compiler/test diagnostics or artifacts were produced.
- No successful clean build, executed unit suite, verified JAR/checksum, Paper boot, restart drill, Java/Bedrock acceptance or MineKeep compatibility is claimed.
- No merge, release, deployment, live MineKeep change, production config change or player-data migration was performed.

**Batch 12 source scope is complete.** Verification remains a separate release gate. Next source package: **Batch 13 — Combat, mobs, crafting and encounter director**.
