# MineKeep Minecraft Server — Termalin Access Notes

**Last checked:** 2026-11-09 (historical snapshot; re-check before any future operation)  
**Project:** PlatinumBridge  
**Status:** SFTP connection reported by owner; ChatGPT-side Termalin host access not yet verified.

## Owner-reported setup

The owner reports that Termalin is connected to the MineKeep Minecraft server via SFTP. This is recorded as the intended file-transfer route for future server administration.

## Verification performed from ChatGPT

- Queried the Termalin connected-host inventory.
- Termalin returned an empty host list (`hosts: []`).
- The Termalin response explains that only machines running the Termalin Connector appear in this inventory and that saved SFTP/host details in the Termalin app are not exposed to these tools.
- Therefore, no server ID, host policy, login user, or accessible server directory could be verified.
- No SSH commands, SFTP directory listings, file reads, uploads, edits, installs, restarts, or other server changes were performed.

## Important distinction

A configured SFTP connection in the Termalin app is not necessarily the same as a machine registered as a Termalin Connector host for ChatGPT command access. The current tool integration requires a visible Connector host before it can run its SSH or SFTP operations.

## Next steps to enable inspection

1. In Termalin, check whether the MineKeep connection is exposed as a Connector host available to ChatGPT, rather than only as a saved SFTP profile.
2. If it is not listed, follow Termalin's current account/Connector setup instructions at https://termal.in/account#connector. Install a Connector only where MineKeep's hosting environment and permissions allow it; managed hosting may not permit installation on the game server itself.
3. Once a host appears in the Termalin host inventory, record its name, online status, access policy, owner note, and available SFTP paths.
4. Begin with read-only directory listings and configuration reads. Do not upload, overwrite, delete, install, restart, or change permissions without the owner's explicit approval for each change.

## Security and change-control rules

- Never place passwords, private keys, tokens, or other credentials in this documentation.
- Keep the initial investigation read-only.
- Treat production server files and player/world data as sensitive operational data.
- Read a file before proposing an edit; preserve a backup before any approved configuration write.
- Validate changes before any reload/restart, and only reload/restart when explicitly approved.
- Do not assume a directory layout, plugin path, server version, or permissions until verified from the live host.

## Current inventory record

> This is a historical access note, not confirmation that the connection is currently available. Continue to treat the server as read-only unless the Owner approves a specific change.

| Item | Verified value |
|---|---|
| Hosting provider | MineKeep (owner-reported) |
| Access method configured by owner | SFTP via Termalin (owner-reported) |
| Termalin Connector host visible to ChatGPT | No |
| Termalin host ID / name | Not available |
| Host online state / policy | Not available |
| Server directory structure | Not inspected |
| Server files or plugin inventory | Not inspected |
| Changes made | None |
