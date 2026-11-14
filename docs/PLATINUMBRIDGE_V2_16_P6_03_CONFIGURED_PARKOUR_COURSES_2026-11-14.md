# PlatinumBridge V2-16 P6-03 — Configured Parkour Courses — 2026-11-14

**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending; feature disabled by default.

## Delivered

- Added `ParkourCourseService`, an opt-in, configured course runner.
- Course definitions specify one world, an exact start marker coordinate, an ordered list of checkpoint coordinates and an exact finish marker coordinate.
- Players must be in Survival or Adventure mode, on foot, in the configured world, and physically cross the markers in order.
- Teleports, death, disconnect, flight, world changes, unusually large single-move jumps and attempts older than 30 minutes clear the active attempt.
- Successful finishes save per-player attempts, completions and personal-best milliseconds into the existing profile. Profile-save failure rolls those values back and suppresses the weekly challenge credit.
- Added weekly Trailblazer: three configured course completions for 150 Platinum XP, using the shared `complete_parkour` objective and existing Activity Board/reward path.
- The course service never generates terrain, edits marker blocks, force-loads chunks or changes world settings.

## Configuration

The feature is disabled by default. Add courses under `core.dungeons.parkour.courses` in `config.yml`, then enable `core.dungeons.parkour.enabled` only after the owner has checked the coordinates and tested on a disposable server.

```yaml
core:
  dungeons:
    parkour:
      enabled: false
      courses:
        - id: beginner
          world: world
          start: {x: 100, y: 64, z: 100}
          checkpoints:
            - {x: 110, y: 68, z: 105}
            - {x: 120, y: 72, z: 110}
          finish: {x: 130, y: 64, z: 120}
```

Coordinates refer to the marker block itself, directly beneath the player's feet when they touch the marker. IDs must be unique lowercase letters/numbers/underscores/hyphens. The loader accepts at most 16 courses and 20 checkpoints per course; invalid/duplicate definitions are ignored and logged.

## Boundaries

- This is a configured checkpoint course, not a tournament bracket or synchronized multiplayer race.
- No global leaderboard, course editor, terrain generator or automatic marker placement is included.
- The owner must provide valid marker coordinates; the plugin does not create or verify course terrain at startup.
- The current route is intentionally local to one loaded world and session. Disconnect, death or teleport resets the attempt; personal bests and completions are profile-backed.

## Verification

Source only. No build, automated tests, CI confirmation, Paper runtime or user testing was performed. No merge, release, deployment or live MineKeep change was made.
