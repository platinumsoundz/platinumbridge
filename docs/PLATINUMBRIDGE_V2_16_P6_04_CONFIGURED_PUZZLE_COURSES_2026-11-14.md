# PlatinumBridge V2-16 P6-04 — Configured Puzzle Sequence Courses — 2026-11-14

**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending; feature disabled by default.

## Delivered

- Added `PuzzleCourseService`, an opt-in ordered block-interaction puzzle runner.
- Each configured course has one world and a sequence of 3–12 exact block coordinates.
- Players must right-click the configured blocks in the exact order using their main hand while in Survival or Adventure mode.
- Wrong sequence markers reset the attempt; repeating the first marker restarts it.
- Attempts clear on teleport, death and disconnect. No custom scripts or arbitrary commands are executed.
- Successful completion stores per-player attempts and completions in the existing profile and advances weekly Puzzle Solver (two solved courses) through the existing QuestService reward path.
- The service does not place, remove or change blocks; course puzzles are owner-built.

## Configuration

Add course definitions under `core.dungeons.puzzles.courses` and enable `core.dungeons.puzzles.enabled` only after disposable-server review.

```yaml
core:
  dungeons:
    puzzles:
      enabled: false
      courses:
        - id: rune_trial
          world: world
          sequence:
            - {x: 201, y: 65, z: 201}
            - {x: 205, y: 65, z: 201}
            - {x: 205, y: 65, z: 205}
```

Coordinates identify the exact blocks players must right-click. IDs must be unique lowercase letters/numbers/underscores/hyphens. The loader accepts at most 16 courses and 12 steps per course; duplicate markers within a course, duplicate IDs and marker overlap with another course in the same world are rejected.

## Boundaries

- This is an ordered marker puzzle, not a procedural puzzle generator, treasure chest reward system or global leaderboard.
- It does not grant items or currency; it only records the completion activity and existing weekly XP challenge.
- Course blocks and any redstone logic are owner-created. The plugin does not validate the intended puzzle solution beyond the configured click order.
- Attempts are session-scoped and reset on disconnect, death or teleport.

## Verification

Source only. No build, automated tests, CI confirmation, Paper runtime or user testing was performed. No merge, release, deployment or live MineKeep change was made.
