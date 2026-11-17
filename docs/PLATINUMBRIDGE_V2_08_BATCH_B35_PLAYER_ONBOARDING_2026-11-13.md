# PlatinumBridge V2-08 B35 — player onboarding and arrival guide (2026-11-13)

Working branch: `work/batch-14-and-source-backlog-2026-11-12`

## Welcome to PlatinumBridge

PlatinumBridge adds player profiles, a central in-game menu and optional server arrival routing to a Minecraft server. What you can use depends on which features the server owner has enabled and which permissions your account has.

This is a player guide. It does not describe owner setup, configuration approvals or administrative controls.

## Your first visit

When PlatinumBridge successfully creates a new player profile, it sends a one-time welcome message. The message points you to the main menu:

- Enter `/platinum` in chat to open the Platinum player menu.
- If the server has supplied you with a Platinum menu item, you can use that instead.
- The menu is the main place to discover available player-facing features. Follow the descriptions shown in each menu rather than assuming every feature is enabled.

The welcome message does not automatically open a menu, move your character, start a tutorial or give you starter items, XP, currency or a kit. You keep control of your inventory and where you go.

## Returning players

If your existing profile loads normally, you keep using that profile. The first-visit welcome is not meant to repeat every time you join.

PlatinumBridge also records profile session information and saves profiles on normal session shutdown/quit and through a periodic autosave. If the server reports a profile problem, do not assume that recent progress was saved; contact the server staff before trying workarounds.

## Where you arrive

Your arrival point is controlled by the server, not by this player guide:

- **Normal world arrival:** the default mode preserves the world's normal spawn behaviour.
- **Platinum custom arrival or hub:** a server owner can choose an explicitly configured Platinum arrival point. The destination must pass safety checks before it is used.

The first-join route only applies when the server has selected a custom/hub mode and the destination is available and safe. If the destination cannot be used, PlatinumBridge leaves the existing spawn location alone.

Respawning is a separate choice. The default preserves Minecraft's normal bed, respawn-anchor and world respawn behaviour. A server owner can explicitly opt into the configured Platinum server spawn; if that destination is unavailable or unsafe, the normal respawn destination is left unchanged.

A custom arrival point is not a promise that every player will always be teleported there. Server configuration, destination availability and safety checks matter.

## If you see a profile message

### “Your Platinum profile could not be loaded”

Your saved profile was not loaded successfully. PlatinumBridge does not treat this as a new player and does not create a replacement profile or issue starter rewards as a workaround.

Please contact server staff. Avoid repeatedly reconnecting to try to force a new profile, deleting files, or accepting offers to reset your progress unless staff have explained the recovery plan.

### “Your Platinum profile was restored from a recovery backup”

The server recovered your profile from its backup copy. Some of your latest changes may need staff review. Contact staff if progression, settings or owned content looks different from what you remember.

### The Platinum menu is unavailable

The menu service may not have started correctly. You can try `/platinum` again later; if it remains unavailable, tell staff what happened and include any displayed message. Do not use administrative or developer commands to work around it.

## What is and is not part of onboarding

The current first-join experience is intentionally small:

- one welcome message after a genuinely new profile is created;
- a pointer to `/platinum` and the optional menu item;
- a separate notice when a profile is recovered from backup;
- a clear message if profile loading fails.

There is currently no automatic tutorial, starter kit, starter reward, forced menu, automatic quest acceptance or guaranteed hub teleport as part of this onboarding flow. Server features may still be disabled, unavailable or permission-restricted.

## Looking after your account and progress

- Use the same Minecraft account/UUID when returning to the same player profile.
- Do not share account access with someone else.
- Ask staff before requesting a profile reset or deletion.
- Report missing progress or unexpected profile notices promptly.
- Do not assume that a menu entry is available just because it appears in a general feature list; the server may have disabled it or your permissions may not include it.

## B35 outcome

- Added a player-facing explanation of the real first-join welcome, returning-player behaviour, profile recovery and load-failure messages.
- Explained the current spawn and respawn defaults, including the conditions under which custom arrival routing may be used.
- Clearly separated implemented onboarding from future tutorial/reward ideas; no unsupported feature or persistence guarantee is promised.
- Kept owner-only setup, approval and administrative controls out of the player guide.
- Documentation only. No production source, permissions, configuration, player data or live server changed.
- No tests/build/Gradle/CI/Paper runtime/Java or Bedrock client tests, merge, release, deployment or live-server action was performed.

## Next

B36 — permissions and player-experience polish: review the player-facing feature access and unavailable/disabled feedback without weakening permission boundaries.
