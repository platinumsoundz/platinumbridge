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
