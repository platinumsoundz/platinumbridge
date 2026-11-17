# V2-07B14 — Configured setup owner identity

**Date:** 2026-11-13  
**Status:** Source implementation committed; verification deferred.

## Change

- Added `core.setup.owner-uuid` to the default configuration. It is blank by default and must be set manually to the server owner's Minecraft UUID.
- Added `ServerSetupOwnerIdentity`, which accepts only a Bukkit-authenticated online player whose UUID exactly matches the configured UUID.
- Added the read-only command `/platinum setup owner` to report whether the current in-game account matches the configured owner.
- Blank, malformed or mismatched owner identifiers fail closed.
- Added pure source tests for exact matches, mismatches, missing/malformed configuration and null identity input.

## Important boundaries

- Existing `admin.config` permission is still required to access the setup command, but that permission alone does not establish owner identity.
- Display names, OP status and console sender names are not treated as owner identity.
- This batch does not add approval commands or approval persistence, and it does not authorize or apply configuration changes.
- The owner UUID must be provisioned manually in `config.yml`; this command cannot set or change it.
- Server administrators must protect the config file and backups because the configured UUID is the trust anchor for future setup approval work.

## Verification

Source files and tests were committed. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run. No merge, release or deployment occurred.
