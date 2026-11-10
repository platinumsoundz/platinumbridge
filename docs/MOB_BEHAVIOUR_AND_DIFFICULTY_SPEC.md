# PlatinumBridge — Mob Behaviour, Movement and Difficulty Specification

**Status:** Persistent mob rank/level metadata, three bounded movement behaviour slices and deterministic capped rank/level/preset composition have source implementations; build/runtime verification remains outstanding.  
**Date:** 2026-11-09  
**Scope:** Native Paper implementation. No third-party gameplay plugin dependency.

## 1. Design goals

Mobs should feel distinct, react to terrain and present readable challenges. Difficulty should come from a combination of behaviour, movement, encounter composition and carefully bounded attributes—not simply enormous health and damage multipliers.

The system must be:
- Configurable globally, per world, per mob type and per behaviour.
- Safe to disable feature-by-feature, with vanilla behaviour as the fallback.
- Compatible with the existing Platinum combat, survival, progression and event services.
- Conservative about server tick cost and pathfinding.
- Predictable and fair: telegraphed abilities, cooldowns, counterplay and sensible limits.
- Native to PlatinumBridge; no EliteMobs, MythicMobs or LevelledMobs runtime dependency.

## 2. Movement behaviour profiles

A mob receives a movement profile from its type/archetype. Profiles are capability sets, not a blanket AI replacement.

| Profile | Candidate behaviours | Suitable examples |
|---|---|---|
| Ground hunter | Sprint bursts, short leap, obstacle-aware pursuit | Zombies, wolves, hostile humanoids |
| Agile skirmisher | Side-step, dodge, vault, retreat at low health | Skeleton variants, specialist raiders |
| Climber | Climb eligible surfaces, pull up ledges, traverse short ledges | Spiders, cave specialists, selected elite mobs |
| Aerial hunter | Circle, dive, disengage, regain altitude | Phantoms and selected flying creatures |
| Aquatic hunter | Pursue underwater, ambush from water, return to water | Drowned and aquatic variants |
| Crawler | Navigate low spaces and ambush from cover | Selected cave creatures |
| Heavy/brute | Charge, knockback resistance, slow deliberate attacks | Brutes, armoured elites |
| Support/controller | Maintain distance, call allies, protect a leader | Rare specialist mobs |

No ordinary mob should automatically receive every capability. Keep vanilla identity where it is already distinctive (for example, spider climbing and phantom flight).

### Player traversal interaction

- Some enemies can climb, jump or vault after a player, but use shorter ranges and clear cooldowns.
- Only designated archetypes can traverse ceilings; this should be rare and clearly signalled.
- Flying enemies may pursue gliding players, but should not permanently prevent escape.
- Grappling, ziplines and player-built traversal routes should remain useful. Mobs need not use every player traversal mechanic.
- Terrain navigation must respect world borders, protected regions where supported, liquids, hazards and unloaded chunks.

## 3. Mob ranks and difficulty

Keep **mob rank**, **mob level** and **server difficulty preset** separate.

### Rank
- Common: ordinary baseline.
- Hardened: one modest behaviour or attribute improvement.
- Veteran: a defined movement/combat profile and a readable visual/name cue.
- Elite: multiple coordinated abilities, better loot and a clear encounter identity.
- Champion: rare, more complex encounter with stronger counterplay and rewards.
- Boss: authored encounter with phases, telegraphs and dedicated rewards.

### Level
A mob level is a bounded progression value. It may influence health, damage, resistance, ability selection and rewards, but use configurable curves and hard caps. Prefer gradual additive or gentle multiplicative curves; never allow unbounded exponential scaling.

Potential level sources:
- World/region profile.
- Distance from a configured origin or safe settlement.
- Vertical depth or altitude.
- Biome or dimension.
- Event state (Blood Moon, Horde, etc.).
- Explicit spawn-table level or staff override.

Player level or gear may be an optional **small** influence, not the sole source of difficulty. Avoid rubber-banding that makes every area scale indefinitely with the strongest player.

### Server difficulty presets
- Relaxed: vanilla-like attributes, rare special behaviours.
- Standard: modest scaling and occasional specialists.
- Challenging: more coordinated groups, more veteran/elite spawns and stronger environment interaction.
- Brutal: demanding but bounded attributes, more advanced archetypes and reduced recovery windows.
- Adaptive: uses configured world/region/biome/depth/event rules within explicit minimum and maximum levels.

Presets must not silently change the vanilla World difficulty setting. They are Platinum encounter rules and can be configured independently.

### Implemented difficulty composition slice (Batch 13)

The current native profile layer persists rank and level once on the mob. When `core.mobs.rank-scaling.enabled` is enabled, the first scaling pass now composes:
- Configured rank health and damage multipliers.
- A small per-level health/damage contribution, default 1% per level above level 1.
- The server preset multiplier: Relaxed 0.90, Standard/Adaptive 1.00, Challenging 1.10, Brutal 1.20.

The pure `MobDifficultyRules` helper validates unknown rank/preset values and clamps all outputs. Level contribution is capped at 1.25 by default; final health and damage multipliers are capped at 8.0 and 5.0 respectively. The existing persistent scaled marker prevents repeated application after chunk reload. Both the overall mob system and rank scaling remain disabled by default.

This is the first deterministic composition slice, not the full adaptive model. World/biome/event/party/player progression modifiers, per-world overrides, archetype templates, pack behaviour and Encounter Director integration remain future Batch 13 work. Unit test source exists but has not been executed in a verified build.

## 4. Configuration and operator control

Proposed config shape (illustrative; not yet a committed runtime schema):

    core:
      mobs:
        enabled: false
        difficulty-preset: standard
        default-level: 1
        max-level: 30
        ranks:
          hardened: true
          veteran: true
          elite: true
          champion: false
          boss: false
        movement:
          enabled: false
          ground-hunter: true
          agile-skirmisher: true
          climbing: false
          aerial-hunter: true
          aquatic-hunter: true
          crawler: false
          ceiling-traversal: false
        scaling:
          by-world: true
          by-biome: false
          by-depth: true
          by-distance: false
          by-events: true
          by-player-progression: false
        limits:
          max-special-mobs-near-player: 4
          max-active-abilities-per-mob: 1
          path-recheck-ticks: 20
          ability-cooldown-min-ticks: 60

Actual key names and defaults must be reconciled with existing config conventions before implementation. The whole mob system should default off until its first test pass. Operators need independent toggles for each movement family, rank, scaling source, world and mob type. A future staff GUI may expose safe settings, but config remains the authoritative first implementation.

## 5. Ability design rules

Every special mob ability needs:
- Eligibility and world/region checks.
- Cooldown and per-mob activation limit.
- Range, target and line-of-sight rules.
- Clear warning/telegraph where the player can reasonably react.
- A counterplay route (block, dodge, break line of sight, terrain, equipment or retreat).
- Safe fallback when pathfinding or movement fails.
- Cleanup on death, despawn, chunk unload and plugin disable.
- Attribution and anti-farm rules for XP and loot.

Do not teleport mobs through walls or let them bypass protected terrain. Avoid arbitrary velocity changes that cause fall-through, suffocation or repeated knockback loops. Use supported Paper APIs and avoid NMS unless a later compatibility review explicitly justifies it.

## 6. Performance and safety

- No per-entity unbounded repeating tasks.
- Prefer a central, budgeted scheduler with nearby-player and loaded-chunk checks.
- Cache configuration/profile resolution and invalidate on reload.
- Use cooldowns and distance checks before expensive pathfinding.
- Cap the number of enhanced mobs and active abilities per player/area.
- Never force-load chunks for pursuit.
- Stop special behaviour when the target is invalid, offline, in another world or outside configured limits.
- Keep metrics/debug logging optional and rate-limited.

## 7. Progression and rewards

Mob ranks and levels may provide:
- XP scaled by actual challenge, with diminishing returns for repeated kills.
- Loot table tiers and rare materials.
- Skill XP with anti-farm controls.
- Event contribution/rewards.
- Bestiary entries and discovery records.

Movement abilities should not directly multiply every reward. Rewards should use a single shared reward calculation and unique spawn/encounter identifiers to prevent duplicate payout.

## 8. Reference-plugin lessons

- **MythicMobs:** custom mob attributes, scripted skills, threat tables, factions, spawn conditions and mob levels are useful architectural references. Platinum should build a smaller typed ability catalogue rather than copy its scripting surface. See https://hangar.papermc.io/Lumine/MythicMobs and https://wiki.mythiccraft.io/mythicmobs/Mobs/Levels.
- **EliteMobs:** combines custom bosses, powers, events, progression and encounter content. Its current project is GPL-3.0-only; use behavioural ideas only and do not copy source into Platinum. See https://github.com/MagmaGuy/EliteMobs and https://modrinth.com/plugin/elitemobs/version/j9rot3f0.
- **LevelledMobs:** configurable level strategies such as distance, Y-coordinate, random/weighted and player variables are useful references for operator control. See https://hangar.papermc.io/ArcanePlugins/LevelledMobs/ and https://www.spigotmc.org/resources/levelledmobs.74304/.

These are research references, not dependencies or proof of parity.

## 9. Suggested implementation order

1. Mob profile/rank/level data model, config validation and safe disabled defaults.
2. Spawn classification, persistent identity and despawn/chunk lifecycle handling.
3. Bounded attribute scaling and configurable difficulty presets.
4. Basic ground hunter and agile-skirmisher abilities.
5. Climbing and aerial pursuit profiles.
6. Aquatic/crawler profiles and specialist encounter roles.
7. Elite/champion/boss templates, telegraphs, loot and rewards.
8. Nether Star bestiary/player information and staff configuration controls.
9. Performance profiling, anti-farm and Paper runtime acceptance.

## 10. Current implementation status

- Existing source has combat and movement-ability foundations, and the survival module has Blood Moon hostile-mob buffs.
- The current roadmap already identifies mob levels, elites and bosses as incomplete.
- Initial `MobProfileModule` assigns persistent baseline `common` rank and configured default level to hostile monsters when `core.mobs.enabled` is true. The master toggle defaults false. It can add a spawn-time level nameplate when HUD mob nameplates and common-mob visibility are enabled, preserving pre-existing custom names. It does not change attributes, AI, XP or loot.
- Mob rank tiers, difficulty presets, bounded scaling, movement archetypes, AI abilities and reward balancing remain unimplemented.

## Implementation update — 2026-11-09

### Source implemented (not yet build/runtime verified)
- `MobProfileModule` now persists mob level and rank on hostile entities using entity persistent data.
- Optional level scaling derives a bounded level from distance from world spawn and depth below sea level. It is disabled by default and has configurable level cap and distance/depth steps.
- Optional rank rolls support Common, Hardened, Veteran, Elite and Champion. Individual rank switches and configurable weighted chances are present; all non-common ranks default off.
- Optional rank stat scaling applies bounded maximum-health and attack-damage multipliers once per entity, guarded by a persistent marker to prevent repeated multiplication.
- Mob nameplates can display rank, mob type and level, while Common mobs remain hidden by default. Admin changes refresh already-loaded mobs and clear only names owned by Platinum, preserving unrelated custom names.
- Nether Star admin controls now separate mob profile/rank/scaling settings from reserved special-AI switches.

### AI movement behaviour slices (source only; unverified)
- Added a budgeted central scheduler for a small designated ground-hunter set (zombies, husks, drowned, piglins, zombified piglins, vindicators and pillagers).
- When mob profiles, special movement and the Ground Hunter switch are all enabled, targeted mobs with line of sight can perform a short pursuit velocity burst at 5–24 blocks. Each entity has a persistent cooldown marker; per-player and global per-pulse update caps bound the work.
- Agile skirmisher: skeletons and strays can make a short lateral dodge at configurable medium range, only while grounded and not in water. A per-entity cooldown and shared scan/update budgets apply.
- Climbing: spiders and cave spiders can receive a brief upward velocity assist while already climbing and when their target is above them. This supplements vanilla spider climbing; it does not create a new wall-climbing capability for other mobs.
- All three behaviours share one 10-tick scheduler, independent config switches, persistent cooldowns, a per-player cap and global scan/update budgets. No per-mob repeating tasks or pathfinding are created.

### Not implemented yet
- Ground hunter, agile skirmisher and spider climbing now have bounded source implementations, all disabled by default. Aerial and aquatic hunter behaviours and crawler scamper now have source implementations behind independent disabled-by-default switches. Ceiling traversal remains a reserved configuration gate and is not implemented.
- Difficulty presets, per-world overrides, spawn caps, active ability budgets, telegraphs, counterplay, rewards and anti-farm tuning remain outstanding.
- Rank probabilities and stat multipliers are initial defaults, not balanced values. Keep all rank and scaling switches off until the first test build and controlled balance session.


## Aerial and aquatic hunter behaviours — 2026-11-09

- Aerial Hunter supports Phantoms and Vexes. It applies a short, fully three-dimensional pursuit impulse toward a visible player, with configurable range, force and persistent per-mob cooldown.
- Aquatic Hunter supports Drowned, Guardians and Elder Guardians. It only activates when both the mob and target player are in water, then applies a bounded three-dimensional surge with independent range, force and cooldown.
- Both behaviours use the existing central 10-tick mob scheduler, global scan/update budgets, per-player cap and nearby action-bar notification system. They do not replace vanilla targeting or create per-entity tasks.
- Their independent switches already appear on the Nether Star admin advanced mob behaviour page and remain disabled by default.
- Source implementation only; compile/runtime and gameplay tuning are outstanding.


## Crawler archetype — 2026-11-09

- Crawler movement supports Silverfish and Endermites.
- While grounded, dry and actively targeting a visible player, a crawler can perform a short horizontal scamper burst. Range, force and cooldown are independently configurable.
- The burst is bounded and uses the shared mob scheduler, global update/scan budgets and action-bar cue. It does not implement ceiling walking or replace vanilla pathfinding.
- The Crawler switch is exposed on the existing Nether Star advanced mob behaviour page and remains disabled by default.
- Source-only; build and gameplay verification remain outstanding.


## Crawler archetype — 2026-11-09

- Crawler movement supports Silverfish, Endermites and Cave Spiders. While grounded, dry and targeting a visible player, each can perform a short horizontal scamper burst.
- Range, force and cooldown are independently configurable. The behaviour shares the central scheduler, global scan/update budgets and nearby action-bar notifications.
- This is a movement burst, not ceiling walking or replacement pathfinding. Ceiling traversal remains unimplemented.
- Source-only; compile/runtime verification outstanding.
