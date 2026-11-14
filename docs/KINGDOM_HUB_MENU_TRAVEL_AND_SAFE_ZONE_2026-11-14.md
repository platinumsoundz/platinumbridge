# Kingdom Hub menu travel and safe-zone setup

Date: 2026-11-14  
Project: PlatinumBridge  
Branch: `feature/standalone-core`

## Implemented in source

- The World & Adventure menu labels slot 28 as **Kingdom Hub**.
- Kingdom Hub travel reads the configured `core.spawn-village.spawn-location` directly and uses the existing safe teleport countdown.
- This menu trip is independent of first-join and respawn routing. The default `WORLD_SPAWN` and `WORLD_DEFAULT` behaviour remains unchanged.
- The World & Adventure menu adds **Return Home** at slot 32. It uses the existing saved property-home service, including its safe-location and combat-tag checks.
- The configured spawn-village region is also the hub protection footprint:
  - hostile monsters cannot spawn inside it;
  - hostile monsters cannot target players inside it;
  - players inside it cannot take damage;
  - players inside it cannot damage other entities or players with melee or projectiles.
- Existing block, fluid, fire, piston and explosion protections for the configured spawn-village region remain in place.
- Availability checks and tests cover the new Return Home menu entry.

## Important behaviour

The menu does not generate or select a destination automatically. The hub arrival location and protection region must be configured in-game by an authorised Platinum developer. Until a valid spawn location is configured, Kingdom Hub travel fails safely and tells the player that the arrival point is not ready.

The hub menu option does not change normal first-join, bed/anchor respawn, or server-spawn settings. Players choose when to visit the Kingdom Hub.

## Owner setup sequence

1. Keep the existing world and plugin data. Do not delete the world folder or PlatinumBridge data.
2. Choose a suitable, preferably open area in the existing world for the hub.
3. Open the Platinum Menu → Developer Centre → Spawn Village Builder.
4. Use the region selection wand to select a cuboid at least 40 blocks wide, 40 blocks long and 8 blocks high. Keep the selected area clear enough for the air-only blueprint placement.
5. Save the region selection.
6. Choose **Generate Starter Village** to create a blueprint. This does not change the world.
7. Preview the blueprint, then use the separate apply confirmation. The builder only fills air blocks and skips occupied blocks.
8. Stand on the intended safe arrival block, with a solid floor and two clear blocks above, then choose **Set Server Spawn Here**.
9. Reopen the player menu → World & Adventure → Kingdom Hub. Confirm that it arrives at the configured village.
10. Use World & Adventure → Return Home to return to the saved property home.

The region's X/Z footprint defines the safe zone at all heights in that world. Choose its horizontal boundary carefully; damage protection applies to players within that footprint, including environmental damage and PvP.

## Preserved data

This feature does not reset or delete:
- world terrain or player builds;
- player inventories;
- property claims and saved property homes;
- player progression;
- spawn-village blueprint history or NPC records.

## Verification status

Source changes and read-back checks are complete. Automated Gradle tests, a server runtime test, NPC menu interaction, the actual world destination, and MineKeep installation have not yet been verified. No live server deployment or plugin installation has been performed.
