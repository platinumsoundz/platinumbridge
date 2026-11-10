# Batch 13 — Combat, Mobs, Crafting and Encounter Director

**Status:** IN PROGRESS — first source slice committed; verification open.  
**Branch:** `feature/standalone-core`  
**Started:** 2026-11-10

## Scope and order

1. Deterministic bounded mob difficulty composition and spawn identity.
2. World/biome/depth/event/party/player scaling with explicit caps and safe fallback.
3. Mob archetypes, elite templates, pack behaviour, ability cooldowns and spawn-pressure budgets.
4. Shared Encounter Director for bosses, mini-bosses, hordes, dungeons, arenas and waves; contribution, telegraphs, cleanup and duplicate-safe rewards.
5. Combat damage ordering, tags/safe-zone interactions, equipment identity and Platinum Sword progression audit.
6. Crafting/refining/repair/enchanting/profession interactions using the existing Forge and economy transactions; no unapproved melee weapon catalogue.

## Delivered first slice — deterministic mob difficulty

- Added pure `MobDifficultyRules` to compose configured rank multipliers, a small per-level contribution and the server difficulty preset.
- Replaced overflow-prone distance/depth level arithmetic with a pure bounded calculator. Configured mob levels are capped at 100; large distances/depths cannot overflow the level sum or exceed the configured maximum.
- Presets are deterministic: Relaxed 0.90, Standard/Adaptive 1.00, Challenging 1.10 and Brutal 1.20.
- Level contribution defaults to 1% per level above level 1 and is capped at 1.25. Final multipliers are capped at 8.0 health and 5.0 damage.
- Unknown rank/preset values and non-finite configuration numbers fall back safely.
- Integrated composition into the existing one-time persistent mob scaling path. The existing scaled marker prevents repeated stacking on chunk reload.
- Added configuration values under `core.mobs.rank-scaling`; mob profiles and rank scaling remain disabled by default.
- Added `MobDifficultyRulesTest` for composition, caps, fallback, level-one compatibility and overflow-prone distance/depth inputs. These tests are source only and have not been executed.

## Remaining

- Extend deterministic scaling to world, biome, depth, event, player progression and party size without rubber-banding; add per-world and per-mob overrides.
- Reconcile spawn reasons and preserve named/custom plugin entities; define migration for existing persistent rank/level metadata.
- Complete archetype and elite-template definitions, ability budgets/cooldowns, pack behaviours and bounded spawn pressure.
- Build the shared Encounter Director and route existing boss phases, horde events and future dungeons/arenas/waves through it.
- Add persistent contribution/participant records, telegraph counterplay, cleanup/restart recovery and idempotent encounter reward claims.
- Audit combat damage ordering, projectile attribution, safe-zone restrictions, combat logout/reconnect, canonical item identity, Forge crash recovery and Platinum Sword progression.
- Add crafting/refining/repair/enchanting interactions only through existing transaction services and approved item paths.
- Add tests for all new rules and runtime acceptance on the disposable Paper test server, including Java/Bedrock UI.

## Verification boundary

Latest inspected Maven run `42792032842` and Gradle run `42792032961` failed before any job steps were exposed (empty step lists); no compiler/test diagnostics or artifacts are available. No successful clean build, executed tests, verified JAR/checksum, Paper runtime acceptance or MineKeep compatibility is claimed. The Batch 12 verification gate remains open. No merge, release, deployment, production setting change or live MineKeep modification was performed.
