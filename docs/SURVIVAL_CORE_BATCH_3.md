# Survival Core Batch 3 — Gameplay Progression

## Implemented

### Hostile mob progression
- Player kills of hostile mobs can award Platinum XP.
- Mob kills created by spawners are marked in persistent entity data and do not award XP.
- A per-player cooldown is persisted in the player's profile to reduce rapid kill farming.
- Every XP-eligible kill uses a stable transaction ID in the existing durable reward ledger.
- XP, level, kill statistic and cooldown timestamp are saved together; failed persistence attempts restore the in-memory values and attempt to persist the rollback.
- Hostile mob kill statistics also count spawner and cooldown-limited kills. Those non-award increments are kept in the loaded profile and are saved through the normal profile lifecycle rather than forcing a disk write for every mob death.

### Grounded movement progression
- Reuses the existing grounded movement-distance statistic; no duplicate movement tracker is introduced.
- Awards a configurable XP milestone after each configured distance interval.
- Teleports, cross-world moves, cancelled moves and airborne movement do not advance the underlying distance statistic.
- Each milestone has a stable ledger transaction ID and a persisted claimed-milestone marker, preventing duplicate XP after reconnects or restarts.
- Defaults: 10 XP per 250 grounded blocks.

### Player progression display
- \`/platinum progress\` shows the player's current Platinum level, total XP, progress bar, XP earned in the current level and XP remaining.
- \`/platinum progress <online-player>\` is restricted to staff with \`platinum.admin\`.
- The display derives the level from cumulative XP, so it remains consistent with the progression curve.

### Profile statistic persistence fix
- Profile statistics are written as nested YAML paths when their IDs contain dots.
- The previous loader only read first-level statistic keys, which could silently drop values such as \`movement.distance\`.
- The loader now recursively restores nested statistic paths as their original dotted IDs.
- Added regression coverage for movement distance, hostile mob kills and nested progression timestamps.

## Configuration

Under \`core.progression.rewards\`:
- \`mob-kill-xp\`: default 5.
- \`mob-kill-cooldown-seconds\`: default 3.

Set mob-kill XP to 0 to disable hostile mob XP awards while retaining kill statistics. Set movement XP to 0 to disable movement milestone awards.

## Boundaries and verification
- This batch does not award XP for player kills, passive animals, spawner mobs or block breaking. Additional event sources need their own anti-farming rules and tests.
- AuraSkills remains independent and unchanged.
- The new JUnit tests have not been executed because GitHub Actions has not assigned a runner. A successful Gradle build remains unverified.
- No merge, deployment, MineKeep change, proxy change or player-data migration was performed.
