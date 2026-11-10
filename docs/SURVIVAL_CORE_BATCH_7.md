# Survival Core Sub-batch 7 — Elapsed-Time Simulation and Safe Player Treatment

> Historical naming note: this is item 7 in the Survival Core sub-series, completed within Master Roadmap Batch 3. It is separate from Master Roadmap Batch 7 (World & Adventure), documented in [BATCH_7_WORLD_ADVENTURE.md](BATCH_7_WORLD_ADVENTURE.md).

## Implemented in source

### Consistent simulation timing
- Survival simulation now runs on a configurable 5–300 second interval, with a 10-second default.
- Per-minute values are scaled by the configured elapsed interval instead of being applied once per scheduler run. This covers thirst drain, temperature movement, injury recovery, infection exposure time, food-poisoning recovery and dehydration damage.
- Infection periodic damage uses interval-boundary crossing rather than exact floating-point modulo, so changing the tick interval does not silently skip damage stages.
- Status-effect durations are derived from the simulation interval, preventing debuffs from expiring halfway between long simulation ticks.
- Bleeding damage has its own configurable interval (60 seconds by default) and a separate one-second scheduler, independent of the main survival simulation interval.
- Stamina continues to update once per second, using bounded elapsed-time arithmetic.

### Independent survival switches
Each major mechanic can be toggled separately under `core.survival.features`:
- `thirst`
- `stamina`
- `temperature`
- `injuries`
- `food-illness`
- `world-events`

Disabling one mechanic does not require disabling the complete survival module. The Nether Star survival page shows disabled states rather than misleading live values. HUD survival lines respect the enabled features. Admins can toggle the six feature switches, both event switches and medical recipes from the Nether Star Admin & Developer → Survival & Environment page; recipe changes are reconciled immediately. Existing event-specific switches for Blood Moon and Acid Rain remain available, as does the separate medical recipe switch.

### Treatment and event safety
- Medical treatment is restricted to the main-hand interaction to avoid duplicate off-hand processing.
- Cancelled food/drink/interact/spawn events are ignored.
- Treatment snapshots all affected conditions, persists the treated profile before consuming the medical item, and restores in-memory condition values if persistence fails.
- Survival storage, player-tick, injury, event-HUD and individual Acid Rain exposure failures are reported to diagnostics; player/world work is isolated where practical so one failure does not stop other players/worlds.
- Blood Moon and Acid Rain state and HUD contributions are cleared when their switches are disabled or the module shuts down.
- Registered medical recipes are removed when the module shuts down.
- Hot/cold biome classification now includes Nether heat and additional ice/taiga/cold-ocean categories.
- Body temperature is bounded before simulation to recover safely from out-of-range legacy profile values.

### Configuration validation
- Added typed range validation for survival tick cadence, thirst, stamina, temperature targets/thresholds/insulation, injury probabilities/damage/recovery, medical recipes and world-event timing/chances.
- Invalid known values are replaced in memory with safe documented defaults; validation does not silently rewrite the YAML file.
- The tick cadence is read when the module starts; changing `core.survival.tick-seconds` requires a plugin restart. The feature switches and most tuning values are read from the active configuration during runtime ticks.

### Tests added or extended
- 7 focused `SurvivalTickMathTest` cases cover elapsed-time scaling, temperature movement, recovery, stamina bounds, interval crossing, probability clamping and invalid inputs.
- 2 `ConfigSchemaTest` cases cover invalid survival values, safe fallback and valid independent switches.
- These 9 test cases are committed but have not been executed in a verified build.

## Preserved boundaries
- No external gameplay plugin is required.
- No player/world data migration was performed.
- No live MineKeep server, production config, branch merge or deployment was changed.
- This batch improves the existing survival foundation; it does not claim shelter-quality scoring, contamination/disease outbreaks, treatment stations, full weather ecology or all future events are implemented.
- No clean build, JAR, Paper boot or Java/Bedrock gameplay verification is claimed.
