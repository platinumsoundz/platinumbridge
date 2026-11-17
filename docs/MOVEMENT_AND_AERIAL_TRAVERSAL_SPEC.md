# PlatinumBridge — Movement, Mountaineering and Aerial Traversal

**Status:** Approved design; initial configuration and module boundaries are being established. Advanced mechanics are not yet implemented or runtime-tested.

## Principles
- All movement systems are independently toggleable globally, per world, and by ability family.
- Existing vanilla movement and Elytra behaviour remain the fallback.
- Costs, cooldowns, unlock levels and equipment requirements are configurable.
- Agility progression is the shared progression path; do not create a duplicate movement level.
- Server-authoritative checks only. Do not promise custom animations, keybinds or physics that require a client mod/resource pack.
- Enforce world/region restrictions, stamina, cooldowns, collision safety and anti-exploit limits.

## Freerunning
Wall runs, wall jumps, vaults, slides, rolls, tic-tac wall kicks, double jumps, air dashes, ledge grabs and pull-ups. Each ability has an independent toggle, stamina cost, cooldown, unlock threshold, allowed-world list and failure fallback. Flow/combos reward varied legitimate movement with diminishing returns for repetition.

## Mountaineering
Steep-surface climbing, ledge traversing, controlled descent, rope/chain/vine traversal and pickaxe-assisted climbing. Equipment may improve grip, stamina efficiency and safe descent. Do not permit climbing through protected blocks or unloaded chunks.

## Advanced traversal
Grappling hooks, ziplines, rope swinging, ceiling traversal/hanging, gliding and controlled dives. Grappling and ceiling traversal are higher-tier abilities with explicit equipment and world restrictions.

## Aquatic movement
Improved swimming, underwater dash, diving, currents, surfacing and breath-aware stamina. Vanilla swimming remains available when the Platinum system is disabled.

## Aerial and Elytra branch
Preserve vanilla Elytra as baseline. Add optional controlled glide, momentum, dive/pull-up, braking, emergency landing, parachutes, reusable hang gliders, charged launches, limited air boosts/dashes, boost capacitors, wind and thermal currents, mountain updrafts, storm handling, aerial rolls/spins/dodges, precision landing, flight courses and wall-to-glide transitions.

Equipment upgrades may include reinforced wings, aerodynamic frames, stabilising fins, thermal sails, brake flaps, boost capacitors, lightweight harnesses and emergency parachutes. All are future catalogue definitions, not currently obtainable items.

## Progression
Illustrative Agility unlock milestones: Lv 5 basic movement, 10 slide/roll, 20 wall movement, 30 acrobatics, 40 mountaineering, 50 advanced traversal, 60+ mastery. Final values require balancing. Avoid hardcoded class restrictions while specialisations remain undecided.

## Mob interaction
Mob movement profiles are separate from player abilities. Only designated archetypes receive bounded pursuit, leap, dodge, climb, aerial or aquatic behaviours. Preserve native mob identities and provide escape/counterplay.

## Initial configuration contract
`core.movement.enabled`, `core.movement.freerunning.*`, `core.movement.mountaineering.*`, `core.movement.traversal.*`, `core.movement.aquatic.*`, `core.flight.enabled`, `core.flight.elytra.*`, `core.flight.gliders.*`, `core.flight.weather.*`, and `core.mobs.*` are intended to be independently switchable. Defaults for unimplemented mechanics are false. The current implementation must never claim a toggle activates a feature that has not been coded.

## Build phases
1. Configuration, progression gates, shared stamina/cooldown service and Nether Star controls.
2. Freerunning primitives and safety tests.
3. Mountaineering and rope traversal.
4. Elytra/glide control and parachute/glider items.
5. Weather/aerial interactions and advanced manoeuvres.
6. Mob profile/rank/level data, difficulty presets and bounded AI.
7. Visual/HUD integration, balance and Java/Bedrock compatibility review.

## Implementation update — 2026-11-09

### Source implemented (not yet build/runtime verified)
- Registered the first `MovementAbilityModule` after the survival stamina service.
- Added server-side activation for double jump, air dash, combat roll, floor slide and wall jump. Each has an independent configuration gate, stamina cost, cooldown and Agility requirement. Existing Platinum-level unlock rules remain in force.
- Added a Nether Star Movement & Freerunning page showing Platinum level, Agility level, per-ability unlock thresholds and current availability.
- Added a first `AerialTraversalModule`: when both `core.flight.enabled` and `core.flight.elytra.enhanced-control` are enabled, vanilla Elytra gliding consumes configurable stamina at a bounded interval. Vanilla glide physics are otherwise left unchanged; exhaustion ends the enhanced glide.
- Added admin menu gates for the main movement families, individual first-phase movement abilities, aerial system, enhanced Elytra, dive/pull-up, braking, emergency landing, parachutes and hang gliders. Not-yet-implemented toggles are configuration controls only and do not activate missing mechanics.

### Safety and known gaps
- Double-jump flight permission is tracked separately so the module can restore vanilla flight permission when its own feature is disabled; staff/creative flight is not intentionally claimed by the feature.
- Advanced wall-running, vaulting, ledge grabs, climbing, ropes, grappling, zip-lines, aquatic currents, parachutes, hang-gliders, thermal lift and aerial manoeuvres remain planned.
- Aerial stamina upkeep and movement input handling have not been compiled or tested on Paper. Do not enable enhanced Elytra on a live server before a test build.


## Player traversal indicators — 2026-11-09

- The action bar displays short activation cues for implemented double jump, air dash, combat roll, floor slide and wall jump abilities.
- A transition-based traversal status indicator appears when a player begins climbing, gliding or swimming. It only announces state entry, not every movement tick, and clears its internal state when the player leaves that mode.
- Both feedback families have independent admin switches under Health & Combat Feedback: `core.hud.combat-feedback.movement-abilities` and `core.hud.combat-feedback.traversal-state`.
- The UI coordinator's action-bar priority system is used so lower-priority traversal status does not replace more important notifications.
- Wall-running itself is not yet implemented; its indicator should be added with the actual wall-run mechanic rather than implying that it is already available.
- Source-only; not compiled or runtime-tested.


## Wall-running — 2026-11-09

- Added a first server-authoritative wall-run mechanic for survival players.
- Hold sprint while airborne beside a horizontal wall and face generally along the wall to engage. The mechanic projects the player's facing direction onto the wall plane, applies a capped horizontal run velocity, and limits vertical fall speed while active.
- Wall-running consumes configurable stamina at a bounded interval. Exhaustion ends the run; leaving the wall, landing, swimming, gliding, climbing, entering a vehicle, or disabling the feature clears its active state.
- The traversal action bar now includes a transition-only WALL RUNNING status.
- The mechanic has an independent config switch and an admin toggle in Flight & Mob Behaviours. It remains disabled by default.
- This is not a full parkour system: wall vaulting, corner transitions, wall cling and ledge grabs remain unimplemented. Source-only; physics and collision behaviour need Paper gameplay tuning.


## Wall-running — 2026-11-09

- Added a first server-authoritative wall-run mechanic for survival players. Hold sprint while airborne beside a horizontal wall and face generally along the wall to engage.
- The movement direction is projected onto the wall plane, with capped horizontal speed and a limited fall rate. The mechanic consumes configurable stamina at a bounded interval.
- Landing, leaving the wall, entering water, gliding, climbing, entering a vehicle, exhaustion or disabling the feature ends the active state. A transition-only WALL RUNNING action-bar indicator is included.
- Independent config switch and Nether Star admin toggle; disabled by default. Wall vaulting, corner transitions, wall cling and ledge grabs remain unimplemented. Source-only; collision and physics need Paper gameplay tuning.
