# PlatinumBridge V2-16 P7-02 — Weekly Dungeon Delver Challenge — 2026-11-14

## Change

Added a weekly **Dungeon Delver** rotating challenge: complete two cooperative dungeon expeditions during the weekly period for 180 Platinum XP.

The challenge reuses the existing `complete_dungeon` objective and the existing DungeonChallengeService reward path. It does not introduce a second dungeon counter or bypass dungeon objective completion. The current dungeon completion path records the activity only for an online participant after that participant's run reward is successfully committed.

The Activity Board challenge display now includes an additional slot for the new challenge. Existing challenge slots and the overview/dungeon/achievement controls remain in place.

## Boundaries

- This does not add new dungeon maps or isolated instances.
- The current Crypt/Arena encounters still use safe, already-loaded shared-world ground.
- A run interrupted by restart is not resumed and does not count as a completion.
- No extra rewards are issued by the challenge itself beyond the existing QuestService challenge reward path.
- Offline participants do not receive a completion event through this existing online-only reward flow.

## Verification

Source changes only. No Gradle build, automated test execution, CI confirmation or Paper runtime test has been performed. Verify Activity Board layout and the weekly challenge reward path in a disposable Paper server before release.
