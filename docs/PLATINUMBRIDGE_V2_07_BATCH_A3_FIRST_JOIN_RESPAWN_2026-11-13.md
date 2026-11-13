# V2-07A3 — First-join and opt-in respawn routing

**Date:** 2026-11-13  
**Status:** Source implemented; verification deferred to the Owner's consolidated final pass.

## Change

- New players are routed to the configured safe custom arrival point on their first join when `mode` is `CUSTOM` or `VILLAGE_HUB`.
- The first-join action is deferred until the next server task tick so other join handlers can finish. If the player has left or the configured destination is unavailable/unsafe, the handler leaves the player's existing spawn untouched.
- Added an independent `respawn-mode` policy:
  - `WORLD_DEFAULT` (default): preserve vanilla bed/anchor/world respawn selection.
  - `SERVER_SPAWN`: opt in to the configured custom Platinum arrival point when the main spawn mode is `CUSTOM` or `VILLAGE_HUB`.
- If the custom respawn destination is not configured, its world is unavailable, or safety validation fails, Bukkit's original respawn destination remains unchanged.
- The existing `/platinum` spawn teleport continues to use its interruptible countdown; first join and respawn use their respective native lifecycle events.

## Safety and compatibility

- Existing servers remain on `WORLD_SPAWN` and `WORLD_DEFAULT` unless an owner changes the configuration.
- Existing bed and respawn-anchor behaviour is not overridden by default.
- Custom destinations must pass the existing loaded-chunk, world-border, height, floor, clearance and hazard checks; validation never force-loads a chunk.
- No block placement, world generation, portal creation or player inventory changes are performed.
- This does not yet provide an interactive first-run wizard, tutorial, starter kit or information-point system.

## Verification

Added source tests for first-join mode selection and explicit respawn-policy parsing. No build, tests, CI runner, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run. No merge, release or deployment occurred.
