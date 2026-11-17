# PlatinumBridge V1 — Player Quality-of-Life and Feedback Centre

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation committed; build and disposable Paper acceptance remain pending.

## Approved scope

Deliver six small player-facing improvements plus a persistent feedback centre:

1. Survival warnings for low health, hunger, thirst and stamina.
2. A notification when the main Platinum level increases, pointing players to their status.
3. Food-consumption feedback showing the actual native hunger and saturation change after the item is consumed.
4. A `/vitals` command showing health, hunger, thirst, stamina and main level.
5. A clearer level-up notification.
6. Safe-zone entry/exit notices, using the same configured region coordinates and feature toggle as combat protection.
7. Feedback Centre available from the Player menu and the `/feedback` command.

## Player commands

- `/vitals` — displays the player's current survival status.
- `/feedback` — opens an in-chat feedback prompt.
- `/feedback good <message>` — saves positive feedback.
- `/feedback bad <message>` — saves a problem report.
- `/feedback review` — staff-only recent feedback view (requires `platinum.feedback.review`, `platinum.admin` or `platinum.developer`).

The menu prompt accepts `good: <message>` or `bad: <message>`; `cancel` abandons the prompt.

## Feedback storage and safeguards

- Daily append-only log files are stored under the plugin data folder at `feedback/feedback-YYYY-MM-DD.log`.
- Each record contains UTC timestamp, type, player UUID, player name and a Base64-encoded UTF-8 message.
- Feedback text is limited to 500 characters; empty messages are rejected.
- A 30-second per-player submission cooldown applies.
- Daily storage is bounded to 2,000 records and 2 MB.
- Symlink and non-regular storage paths are rejected.
- Recent submissions are only visible through the staff-permission-gated review command.
- Files are retained; the feature does not silently delete feedback.

## Runtime behaviour

- Survival warnings trigger at or below 20% and are individually rate-limited to once per 45 seconds per player and warning type.
- Food feedback is emitted one tick after a non-cancelled consumption event and reports the actual native hunger/saturation delta.
- Level-up detection tracks the current session's observed profile level, avoiding a false level-up message on first observation.
- Safe-zone notices only run when the safe-zone configuration and registered feature are enabled; region matching follows configured world and cuboid bounds.
- Creative and spectator players are excluded from the periodic survival warnings and transition checks.
- `/vitals` reports virtual hunger capacity when Player Vitality has initialised it; otherwise it reports native hunger.

## Verification and rollout gates

1. Run Gradle compile and the full unit test suite.
2. Test feedback good/bad submissions, menu prompt, cancel, cooldown, limits, staff review and restart persistence on a disposable Paper server.
3. Test warning cooldowns, food feedback with cancelled and successful food events, level-up messaging, safe-zone boundaries and `/vitals`.
4. Verify no conflict with the existing HUD, Survival module, Player Vitality module or other plugins.
5. Keep the live MineKeep server and deployed JAR unchanged until the owner approves deployment.

## Related gate

Player Vitality remains separately disabled at `core.vitality.enabled: false`. Its build and disposable-server acceptance gate is still open; this quality-of-life batch does not switch it on or bypass that gate.
