# Batch 7 — World & Adventure Systems

**Source status:** First playable world/adventure vertical slice complete  
**Branch:** `feature/standalone-core`  
**Reviewed:** 2026-11-10  
**Release status:** Not verified / not release-ready

## Implemented in source

### Creature discovery and companions
- Added the native `adventure` module, dependent on the shared `profiles` module.
- Hostile creature kills are recorded in the player's persistent bestiary by species. First discoveries are counted separately and shown in the Nether Star Adventure page.
- Biome discovery is recorded once per player and persisted to the shared profile. A bounded cap prevents unlimited discovery keys.
- Vanilla tameable companions are registered with a persistent Platinum owner marker when tamed by a player.
- Companion ownership is checked on interaction. Sneak + interact toggles sit/follow for entities that implement Bukkit's `Sittable` interface.
- Companion capacity is configurable and bounded (1–10, default 3). Active companion counts are profile-backed, so unloaded chunks do not let players bypass the cap. Death decrements the active count; sneak + interact while holding shears releases a companion from the Platinum roster without changing its vanilla tame owner.
- Existing native mob rank/level/nameplate and movement-profile systems are reused; no second mob difficulty engine was introduced.

### World ecology and dynamic activities
- Added an opt-in rotating Wildlife Survey activity targeting a bounded catalogue of vanilla hostile species.
- Activity duration, interval, kill target and vanilla XP reward are configurable and clamped.
- Per-player progress and completion are saved under a unique activity token. Progress and completion counters roll back in memory if the profile save fails.
- Spawner-farmed monsters are excluded from both bestiary and Wildlife Survey progress. Activity tracking is independent of the bestiary switch; disabling bestiary does not silently disable wildlife activities.
- Biome exploration and timed wildlife hunts provide the first exploration/ecology loop without introducing uncontrolled natural spawning or block/world edits.

### Vehicle garage and checkpoint racing
- Added a native `vehicles` module using the shared profile/content ownership contract.
- Players can claim one profile-owned starter minecart through the Nether Star Garage.
- A vehicle can only deploy on an existing rail with clear space above it. No rails or track blocks are generated or replaced.
- Vehicle entities carry persistent canonical vehicle and owner markers. Non-owners cannot enter, damage or destroy a Platinum-owned cart through the protected vehicle events.
- The garage checks loaded worlds for an existing owned cart and recalls it rather than creating duplicates; a cart left in another world is removed before redeployment.
- Optional racing uses operator-placed markers: gold start, emerald checkpoint, diamond finish (all configurable). The race requires start → checkpoint → finish.
- Race completions and best time persist to the player profile. XP is awarded only after the result saves successfully.
- Pure checkpoint-order rules are covered by `RaceCourseRulesTest` (3 cases).

### Nether Star and staff controls
- Added an Adventure & Bestiary page to the main Nether Star menu, including creature discoveries, biome discoveries, companion count, current activity and garage access.
- Added an Adventure & Vehicle Controls page under Admin & Developer → RPG Systems → Weather & Scaling Sources.
- Master and individual switches are independently configurable for adventure, bestiary, pets, exploration, activities, vehicles, garage and racing.
- All new Batch 7 features default OFF until staging acceptance. Staff toggles save the config and restore the previous in-memory value if saving fails.

## Explicit scope boundaries

This is the first playable native vertical slice, not the full long-term creature/vehicle roadmap. The following remain planned:
- Authored custom mob models/animations, custom spawn tables, creature genetics/breeding, loyalty levels, tactical pet abilities and stable storage/recall.
- Full ecology simulation (migration, seasons, habitat populations and resource regeneration), invasions, meteor events, travelling merchants and multi-stage world bosses.
- Custom free-driving cars/boats/aircraft, physics, fuel/battery, durability, repair, passengers, cargo, upgrades, customisation and multiple vehicle classes. Current vehicle implementation is a rail-bound starter minecart.
- Multi-checkpoint course authoring/editor, race leaderboards, multiplayer heats and tournament brackets.
- Resource-pack visuals and Bedrock-specific presentation beyond the vanilla-compatible inventory/chat feedback.

These are not hidden behind working-looking controls; current pages identify their first-slice scope and the master feature-gap register retains the larger roadmap.

## Evidence labels

| Area | Status |
|---|---|
| Source implementation | Complete for the first vertical slice described above |
| Focused race-rule tests | Added (3 cases), not executed |
| Clean Gradle build / full test suite | Not verified |
| Paper 26.1.2 startup and event acceptance | Not verified |
| Pet ownership, companion limits and restart behaviour | Not runtime verified |
| Garage ownership, rail deployment and owner protection | Not runtime verified |
| Race marker course acceptance and reward recovery | Not runtime verified |
| Java / Bedrock acceptance | Not verified |
| Release readiness | Not ready |

## Required verification

1. Run clean Gradle build and full test suite; classify source failures separately from unavailable runner capacity.
2. Boot a disposable Paper 26.1.2 server and test module enable/disable and shutdown cleanup.
3. Test bestiary species counters, first-discovery behaviour, biome caps, profile save failures and restart persistence.
4. Test pet taming cap, ownership protection, sit/follow toggles, shears release, chunk unload/reload, death and owner logout.
5. Test starter vehicle claim/save rollback, rail-only deployment, clear-space validation, owner-only entry/damage/destruction, cross-world duplicate prevention and disconnect cleanup.
6. Build a disposable marker course and test start/checkpoint/finish ordering, false finishes, repeat starts, best-time persistence and save-failure reward behaviour.
7. Test all switches through the admin GUI and config reload/restart; verify disabled features remain inert.
8. Record Java and Bedrock/Geyser differences. Do not infer parity from the shared server-side logic alone.

## Safety and deployment boundary

- New Batch 7 systems are OFF by default.
- No player/world migration, natural spawn override, block placement, track construction, MineKeep file change, production config change, JAR installation, merge or deployment was performed.
- No clean build, runtime test, artifact or production readiness is claimed.
- Continue to use the existing feature branch. Release and live-server operations remain separate Owner-approved steps.
