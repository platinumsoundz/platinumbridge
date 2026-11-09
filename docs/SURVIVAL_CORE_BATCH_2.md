# Survival Core Batch 2 — Canonical Platinum Progression

## Scope
This batch establishes Platinum-owned cumulative XP and level progression. AuraSkills remains a separate third-party skill system; Platinum levels are not AuraSkills power levels.

## XP model
- XP is a cumulative total stored in the existing player profile.
- Level 1 starts at 0 XP.
- The next-level cost is `base-xp-per-level + (current-level - 1) * increment-per-level`.
- Defaults are 100 base XP and 50 additional XP per level step; maximum level defaults to 1,000,000.
- The curve is configurable under `core.progression`.
- XP awards and admin XP/level changes update XP and level together.
- XP arithmetic rejects negative values and detects long overflow.

## Admin commands
Existing `/platinum xp <online-player> <add|set> <amount>` and `/platinum level <online-player> set <level>` now use the same progression service, persist changes, and restore in-memory values if persistence fails.

## Boundaries
- No automatic survival-action XP awards are enabled in this batch. Their event sources and anti-farming rules need a separate, explicit implementation.
- AuraSkills remains untouched and continues to own its own skill levels.
- No merge, deployment, MineKeep configuration change, or player-data migration was performed.

## Verification
JUnit tests cover XP thresholds, exact level boundaries, XP grants, level synchronization, and invalid input. GitHub Actions has not assigned a runner on the current workflow run, so these tests have not yet been executed.
