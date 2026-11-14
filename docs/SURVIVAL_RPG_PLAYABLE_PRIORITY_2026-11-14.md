# PlatinumBridge — Survival RPG Playable Priority

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Owner direction recorded; HUD source update implemented, verification pending.

## Owner direction

PlatinumBridge should prioritise its core **survival and RPG experience**. The immediate objective is a coherent, testable survival-RPG loop, not completion of every optional V2 activity before playtesting.

Minigames and dungeon expansion are **on hold**. Preserve their existing source, tests and roadmap records, but do not spend the next development batches extending tournaments, races, parkour, arenas, treasure activities or dungeon systems unless the Owner reactivates them or a selected playable loop directly depends on them. Do not delete or silently disable already-existing features.

## V1 HUD correction

- Keep Minecraft's native health and hunger indicators as the authoritative player HUD for those stats.
- Do not repeat Health or Hunger as sidebar rows.
- Keep Platinum's custom Thirst and Stamina indicators fixed at the top of the sidebar while those features are enabled.
- Render both as ten-segment visual bars, not raw numeric values.
- Use readable Minecraft-friendly glyphs: `♦` for thirst and `✦` for stamina. Avoid relying on emoji glyphs that may not exist in every Java/Bedrock font.
- Thirst uses aqua when healthy; stamina uses green. Both move to yellow at 50% or below and red at 20% or below. A red `!` appears at critical levels.
- Keep the rest of the sidebar for rotating player/RPG and survival details.
- Exact values can remain available through a future detailed status page or command, not the compact HUD.

## First playable survival-RPG loop

Build and connect existing foundations before adding broad new feature catalogues:

1. **Player foundation:** reliable UUID profile load/save, progression snapshot and safe reconnect/restart behaviour.
2. **Survival loop:** thirst, stamina, temperature, injuries/conditions, food illness, water/food use and treatment; expose only the parts that pass verification.
3. **RPG progression:** levels/XP, skills, professions and unlocks, with clear feedback and no duplicate reward ownership.
4. **Equipment and combat:** item identity, equipment stats/rarity and a small balanced combat/creature slice using shared stamina and progression rules.
5. **Objectives and rewards:** a small supported quest/challenge journey with profile-backed, exactly-once reward handling.
6. **Player interface:** Nether Star navigation, visual HUD, status/progression pages and clear disabled/Coming Soon states.
7. **Private playtest:** join, inspect status, survive, improve a skill, use equipment, complete an objective, receive its reward, reconnect and restart without losing or duplicating state.

The exact first slice must be narrowed using the source audit and verification evidence. Do not expose incomplete trade, Forge upgrades, advanced dungeons or tournament prizes merely because source or a menu entry exists.

## Delivery and verification boundaries

- Continue on `feature/standalone-core`; keep `master` untouched.
- Keep changes incremental and focused on shared foundations and the survival-RPG loop.
- Source implementation and authored tests are not proof of working gameplay.
- Build/test execution, disposable Paper acceptance, JAR release, merge, deployment and MineKeep/live-server changes remain separate approval gates.
- Minigames and dungeon expansions remain documented for later; they are not part of the immediate playable milestone.
