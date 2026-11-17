# Creature & Transportation Roadmap

**Recorded:** 2026-11-12  
**Status:** Approved design direction; future implementation backlog  
**Project:** PlatinumBridge standalone Minecraft RPG plugin

This document preserves the Owner's requested creature, mount, monster and vehicle ideas. These are design requirements, not claims that the features already exist. Keep the current supported Batch 14 implementation separate from these future extensions.

## Product direction

Build one coherent Creature & Transportation system that uses the existing PlatinumBridge player profile, content-instance identity, stable, permissions, property protection, economy and Nether Star UI. Do not create a second ownership database or currency.

### 1. Companions and creatures

- Support ordinary tameable animals as registered companions, not merely arbitrary nearby Minecraft animals.
- Keep durable owner identity, roster records, stable/retrieval, rename, progression and configurable active limits.
- Extend the catalogue to selected hostile creatures through a custom taming/capture mechanic.
- Candidate hostile companions include zombies, skeletons, spiders and creepers. Each needs a specific balance and safety profile; some types may be excluded or restricted.
- Creature commands should include follow, sit/stay where supported, defend, guard, attack a valid hostile target and owner-authorised summon/recall.
- Optional loyalty, passive bonuses, active abilities, cooldowns, equipment and progression can be layered onto the shared identity system.
- Tamed hostile creatures must not automatically attack arbitrary players. Player targeting requires explicit PvP/event permissions, owner intent, protection checks and anti-grief controls.

### 2. Mounts and traversal

- Expand mount support beyond the current owner-bound horse-type companion path.
- Candidate land mounts: horses, donkeys, mules and pigs.
- Candidate flying mounts: purpose-built flying creatures, with dragons and selected flying monsters as possible fantasy/RPG variants.
- Flying mounts require a dedicated movement/flight controller, stamina or resource limits, world-border and region checks, safe landing/dismount handling, passenger ownership validation and bounded per-tick work.
- Do not treat every tameable creature as rideable. Mount capability is explicit per creature definition.
- Preserve safe loaded-ground dismount rules; never force-load chunks or teleport through protection boundaries.
- Provide Java-first controls and a separately accepted Bedrock-safe control path.

### 3. Vehicles and garage

- Keep the current starter minecart as the first supported registry entry.
- Plan a registry-backed garage for boats, cars/ground vehicles and aircraft, with optional future hover/fictional vehicles.
- Each definition must declare movement model, passenger capacity, storage/cargo capability, fuel or energy model, durability/repair rules, permissions and property restrictions.
- Add fuel/energy, durability, repair, upgrades and cargo only when profile/economy writes can be made safely and idempotently.
- Remote recall, cross-world transfer and teleporting vehicles are not assumed; each requires explicit safety and persistence design.
- Vehicle handling must be bounded, owner-protected and compatible with existing property claims.

### 4. Monster summoning and encounters

- Allow permitted players or staff/event systems to summon controlled creatures, such as a zombie to attack a designated target, for combat encounters or defensive abilities.
- Distinguish a registered owned companion from a temporary summoned/encounter mob.
- Temporary summons need owner/controller identity, lifetime limits, target validation, leash/range limits, cleanup on expiry/logout/restart and protection-aware spawn checks.
- Direct player-targeting must be disabled by default and only enabled in explicitly authorised PvP or event contexts.
- Never expose an unrestricted command that lets ordinary players spawn hostile mobs onto arbitrary players or protected locations.

### 5. User interface

- Integrate creature roster, stable, mount selection, summon controls and vehicle garage into the existing Adventure/Garage journeys.
- Use clear labels for owned, active, stabled, unavailable and coming-soon content.
- Player-facing controls belong in the Nether Star GUI; staff diagnostics and carefully permissioned shortcuts may remain commands.
- Keep the feature modular and independently configurable.

## Delivery order

1. Finish and verify the current supported Batch 14 companion/mount/vehicle slice.
2. Stabilise existing roster identity, persistence, safe mounting, vehicle deployment/storage and property checks on a disposable Paper server.
3. Add explicit creature definitions and expand ordinary land-mount types (donkey, mule, pig) with focused tests.
4. Add the controlled creature-command framework for registered companions.
5. Add custom taming/capture for selected hostile creatures, starting with a limited, non-player-targeting combat companion.
6. Add temporary monster summoning for staff/events, then consider player abilities under explicit permissions and PvP rules.
7. Design and test a dedicated flying-mount controller.
8. Expand the vehicle registry incrementally: boats, ground vehicles, then aircraft.
9. Add progression, abilities, fuel, durability, equipment and cargo only after their transaction and runtime acceptance gates pass.

## Acceptance and safety rules

- All new high-impact mechanics are disabled by default until accepted.
- Reuse profile-backed content instances and existing permission/property services.
- Persist state before success feedback; rollback in-memory state on save failure.
- No unrestricted hostile mob spawning, griefing, protection bypass, forced chunk loading or arbitrary player targeting.
- Bound active creatures, roster size, summon lifetime, entity scans, scheduled work and per-tick movement.
- Keep source, automated build/test, disposable runtime and player feature acceptance as separate evidence levels.
- Do not change the live MineKeep installation as part of this roadmap without separate approval.
