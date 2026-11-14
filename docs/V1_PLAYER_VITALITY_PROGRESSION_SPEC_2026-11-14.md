# PlatinumBridge V1 — Player Vitality Progression

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation and focused calculation tests authored; Paper build and gameplay acceptance still pending. Feature remains disabled by default.

## Owner-approved outcome

Introduce one profile-backed **Player Vitality** system that improves maximum health and hunger capacity as the player's main Platinum level increases.

- Starting values: 100 RPG HP and 100 RPG hunger points.
- Configurable progression increases both values as the main Platinum level rises.
- Default target at the configured vitality cap: 200 RPG HP and 200 RPG hunger points.
- Keep Minecraft's familiar native ten-heart and ten-drumstick indicators. Do not add duplicate health/hunger sidebar bars.
- Keep the existing Platinum thirst and stamina bars separate and unchanged.
- Preserve earned maximums across reconnects and death/respawn.
- No XP, cash or skill progression changes.

## Health representation

Use the Bukkit/Paper player health attribute for the actual combat health pool and the Player health-scale API for its client display.

- RPG health is represented at five RPG points per Bukkit health point.
- 100 RPG HP maps to 20 Bukkit health points; 200 RPG HP maps to 40.
- Keep the client health scale at the normal 20-point display so the same ten hearts represent the larger actual pool.
- Derive maximum health from the persisted main Platinum level and configuration; do not award health by repeatedly adding to the attribute on every level-up event.
- Clamp current health safely when the maximum changes. Never heal a player merely because they reconnect or because a repeated reconciliation runs.
- Reconcile on join, level change, and respawn. Respect creative/spectator handling and restore any plugin-owned display settings on disable where safe.
- Review compatibility with equipment, potion effects, beacons and other plugins that modify maximum health before enabling by default.

## Hunger representation

Minecraft has no matching native hunger-scale API. Implement a virtual hunger pool in the existing player profile and translate it to the native 0–20 food display.

- Persist current virtual hunger as a profile statistic; initialize legacy profiles from their current native food level so the rollout does not unexpectedly fill or empty anyone's bar.
- Map virtual hunger percentage to the native food-level display. Keep the vanilla drumstick icons as the only hunger HUD.
- Own exhaustion/depletion through a narrowly scoped adapter so the virtual pool drains more slowly at higher vitality levels.
- Translate vanilla food consumption into configured RPG nutrition points. Nutrition values remain fixed in RPG points while capacity grows, so a higher-level player needs more food overall to refill the larger pool.
- Preserve normal food-use animations, item consumption, food effects, food illness checks, and third-party event compatibility.
- Treat saturation as a separate technical concern: prevent vanilla saturation/exhaustion from double-applying hunger changes, and define a predictable mapping for saturation rather than silently discarding it.
- Keep hunger changes disabled in creative and spectator modes. Avoid overriding externally cancelled events.
- Save through the existing profile persistence path; use bounded, finite values and safe defaults. Do not write profile storage every tick.

## Progression formula and configuration

Use a deterministic, level-derived linear progression between the configured starting and cap values. The formula must handle a maximum level of one, invalid configuration, offline profiles and level decreases without division by zero or repeated stacking.

Initial proposed defaults (all configurable):
- `core.vitality.enabled: false` until implementation and acceptance tests pass.
- `core.vitality.start-level: 1`
- `core.vitality.cap-level: 100` (configurable; this is a vitality milestone, not a change to the overall RPG level cap)
- `core.vitality.health.start: 100`
- `core.vitality.health.maximum: 200`
- `core.vitality.hunger.start: 100`
- `core.vitality.hunger.maximum: 200`
- `core.vitality.hunger.base-depletion-multiplier: 1.0`
- `core.vitality.hunger.maximum-level-depletion-multiplier: 0.5`

The cap level is configurable and defaults to level 100; the overall RPG maximum remains owned by ProgressionService. Vanilla food nutrition and saturation values are translated into RPG points, with a conservative fallback for custom edible materials.

## Integration boundaries

- Main Platinum level only; skill levels do not independently stack vitality.
- Reuse PlayerProfile and the existing progression service; do not create a second XP or level system.
- Integrate with SurvivalModule's food-consumption and profile lifecycle paths, not a competing listener that races them.
- Preserve current water/thirst behaviour: clean water continues to restore thirst, not hunger.
- Keep the current HUD direction: native health/hunger icons remain authoritative; no duplicate sidebar rows.
- Do not change the existing XP/cash economy or starter-kit grant behaviour.

## Current source implementation

- Added `PlayerVitalityMath` for level scaling, 20-point HUD mapping, health conversion, nutrition, saturation and bounded exhaustion calculations.
- Added `PlayerVitalityModule`, registered after Survival and dependent on Profiles. It uses the existing profile statistics store; it does not create another XP/level system.
- Health uses the native max-health attribute and a fixed 20-point health scale. The module records the original attribute baseline, adds earned maximum health when a player was at full health, and reconciles on join, level progression heartbeat and respawn.
- Hunger uses profile-backed current hunger, saturation and exhaustion. The vanilla hunger display is a percentage view of the larger pool. Native exhaustion is translated into the virtual pool; saturation is consumed before hunger. Food nutrition stays at its vanilla value in RPG points, so a larger capacity requires more food.
- Event-driven external hunger changes are translated into the virtual pool. Native saturation/exhaustion are zeroed while the feature owns hunger to prevent double depletion.
- Legacy hunger and saturation are migrated from the player's current native values, preserving their current bar percentage on first enable.
- Default vitality cap is level 100; configuration is under `core.vitality`.
- The feature is intentionally `enabled: false` until the build and disposable Paper gameplay tests pass.

## Required implementation and acceptance slices

1. Pure progression math and configuration validation, with focused tests.
2. Health attribute/display reconciliation, level-change, join and respawn handling.
3. Virtual hunger store and native display mapping, including safe legacy initialization.
4. Exhaustion, food nutrition and saturation integration with existing food illness and vanilla item effects.
5. Persistence/reconnect/death tests and compatibility review.
6. Disposable Paper gameplay acceptance: level 1 and cap-level players, damage/healing, ordinary and special food, exhaustion over time, relog, death/respawn, and disabled feature behaviour.

## Safety and verification

- Feature remains disabled by default until the complete health and hunger path is integrated and accepted.
- Do not claim that the feature is implemented or runtime-tested based only on this design.
- Never silently reset, duplicate, or inflate virtual hunger during join/reload.
- Never let a repeated health reconciliation stack attribute modifiers.
- Focused math tests have been authored but have not been executed. GitHub Actions currently reports jobs as failed before a runner starts (runner ID 0, no steps), so this is not evidence of a Java compile/test failure or success.
- No disposable Paper/MineKeep gameplay acceptance has been run. Do not enable the feature or install a JAR until a real build and gameplay acceptance pass.
- No live JAR installation, deployment, merge or release.
