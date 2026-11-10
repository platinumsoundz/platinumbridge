# Batch 12 — Survival Depth and World-Event Director

<badge>Source scope complete</badge>

**Completed:** 2026-11-10  
**Branch:** `feature/standalone-core`  
**Source implementation checkpoint:** `e570c69d69b424c0182245d34608b66842394492`  
**Verification:** OPEN — no successful clean build, executed test suite, verified JAR or runtime acceptance is claimed.

## Delivered source scope

### Event Director and event adapters
- Shared Event Director supports ten declared kinds, bounded/non-overlapping regions, preview, schedule, immediate start, pause, resume, cancel, warning/active/resolution phases, capped participation, anti-AFK contribution rules and one-time reward claims.
- Event state is validated, persisted to a bounded YAML store with staged/forced writes, atomic replacement and backup recovery.
- Staff command workflow supports list, preview, schedule, start, pause, resume, cancel and type toggles. The Nether Star staff Survival page includes the master Event Director toggle.
- Player commands expose nearby events, event status and reward claims. Claims use the atomic profile reward transaction.
- Five event adapters are wired: Zombie Horde, Blizzard, Heatwave, Toxic Fog and Supply Drop.
- Zombie Horde uses loaded-chunk-only capped waves, persistent event tags, region-limited targeting, in-region kill contribution and stale-entity cleanup.
- Blizzard applies regional cooling and campfire counterplay; Heatwave applies temperature/thirst pressure and water-bottle objectives; Toxic Fog applies roof-mitigated infection pressure with a milk countermeasure.
- Supply Drop creates at most three tagged items in the event region, only if the centre chunk is already loaded. Pickups are region-restricted and contribute to the event. Items expire after ten minutes and are cleaned on pause, cancellation, resolution, completion, disabled state and stale chunk reload. Restored events do not duplicate a drop.
- Regional boss-bar HUD shows event type, phase, remaining active time and player contribution; it is cleared when the player leaves the region or the event is no longer visible.

### Survival depth
- Profile-backed survival history records survival time, dehydration, temperature stress, infection, injury time, medical treatments, food-illness episodes, hydration restored and events survived.
- Shelter assessment now scores roof coverage, enclosure, insulation, heat sources and nearby water. It checks loaded chunks only and is available through `/platinum survival shelter`.
- Natural water collection distinguishes lower-risk sources from potentially contaminated sources using biome classification. Unfiltered water can cause food illness; contaminated water can be boiled at a lit campfire. `/platinum survival water` identifies nearby source water in already-loaded chunks.
- Food illness and infection progression remain connected to the survival simulation; Activated Charcoal treats food poisoning.
- Owner-bound Medical Stations can be crafted/issued, placed and removed by their owner. Treatment takes five seconds, requires the player to remain nearby, and cancels on movement, damage, logout or station removal. Supplies are only consumed after the profile treatment is saved; cancelled or failed treatment leaves the supply intact.

### Focused test source
Added/extended test source covers Event Director lifecycle and persistence, contribution/reward idempotency, survival history, shelter scoring, Toxic Fog scaling, Supply Drop bounds/expiry and natural water risk classification.

## Explicit safety boundaries and deferred work
- Event Director and all new event types remain disabled by default.
- Drought, Flood and Meteor Shower remain declared but cannot be enabled or scheduled. They are deferred until a separate reversible world-change journal, protection/claim integration, loaded-chunk queue, strict per-tick edit budget, emergency restore and restart recovery are implemented and tested. No terrain-changing event code is enabled by this batch.
- Supply Drop is a bounded item objective, not a terrain-changing parachute/landing sequence. If its target chunk is not loaded at activation, it does not force-load or retry-spawn.
- Biome-based water risk is a gameplay heuristic, not a claim of real-world water-quality measurement.
- Java/Bedrock display, Paper runtime behaviour, restart recovery and player acceptance still require hands-on testing.

## Verification and release gate
- Latest inspected Gradle run `42787511077` and Maven run `42787511206` failed before any job steps were exposed (empty step lists); no compiler/test diagnostics or artifacts were produced.
- Focused tests are committed as source but have not been executed in a verified build.
- No verified clean build, JAR/checksum, Paper boot, event runtime drill, Java/Bedrock acceptance or MineKeep compatibility is claimed.
- No merge, release, deployment, live MineKeep change, production configuration change or player-data migration was performed.

**Batch 12 source scope is complete.** Build, tests, JAR and runtime acceptance remain separate release gates. Next source package: **Batch 13 — Combat, mobs, crafting and encounter director**.
