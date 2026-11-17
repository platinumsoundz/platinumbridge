# V2-16 P2 — Player-facing dungeon matchmaking and lobbies

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending; broader instance work remains open.

## Delivered

- Added public and private lobby creation without spawning entities or editing terrain.
- Added public lobby discovery, nearby-player joining, leader-only start and leader cancellation.
- Added nearby-player private invitations, invitation acceptance discovery and single-use invitation consumption.
- Added Activity Board lobby screens for public/private creation, public joining, private invitation acceptance, invitation selection, start and cancel.
- Bound invite-menu selections to stable player UUIDs rather than recalculating a sorted online-player list at click time.
- Revalidated online presence, same-world location and 32-block proximity when joining/inviting/starting.
- Kept the existing safe loaded-ground wave spawner and Encounter Director reward path.

## Safety and limits

- Lobbies expire through the existing bounded coordinator lifecycle.
- Private invitations are in-memory/session scoped and are not persisted across restart.
- No isolated instance worlds, world generation, block edits, forced chunk loads or teleportation were added.
- This is matchmaking/lobby wiring, not a completed dungeon-instance system.
- Existing direct `start(Player, dungeonId)` entry point remains for compatibility; the Activity Board now uses the lobby flow.
- The existing Crypt/Arena content remains three waves; bosses, objectives, checkpoints, revival and recovery are not delivered here.

## Tests and verification

- Added coordinator tests for private invitation discovery, consumption on join and expiry.
- Existing public/private admission tests remain in place.
- Tests were authored but **not run**. No build, Paper runtime, Java/Bedrock acceptance, deployment, merge or release was performed.

## Remaining V2-16 scope

Dedicated instances/rooms, objectives and boss encounters, checkpoints, failure/revival/restart/disconnect recovery, expanded wave/challenge types, tournaments, parkour, races, archery, fishing, treasure, puzzles, survival challenges, player-created challenge moderation, integration tests and acceptance remain open.
