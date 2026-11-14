# V2-19 P9 — Shared guild item storage

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; policy tests authored but not run; Paper/runtime acceptance outstanding.

## Objective

Add shared guild item storage without confusing it with or duplicating the existing Guild Bank money treasury.

## Delivered

- Added a dedicated `GuildStorageService` and separate `community/guild-storage.yml` data file.
- Each guild receives a 54-slot shared inventory, keyed by the canonical guild UUID.
- Current owner, officer and member ranks may access storage; the service verifies current guild membership before opening.
- The inventory view is bound to the opening player and guild, and membership is rechecked during clicks and drags.
- Inventory contents are saved on close through `AtomicConfigStore`, with schema validation, bounded file size and symlink/path checks.
- Invalid or unreadable storage data fails closed rather than being overwritten as an empty inventory.
- If a save fails on close, remaining inventory items are returned to the player where possible.
- Added a Community Hub entry for guild members.
- Added a focused role-policy test for storage access.

## Safety and scope

- Existing Guild Bank and EconomyService remain the authority for money.
- Guild storage contains items only; no currency, permissions, or guild ownership data are stored there.
- No per-member withdrawal limits, item categories, shared cross-server storage, or remote synchronization are claimed.
- Cross-server shared storage remains dependent on V2-24 shared-state transport and transaction authority.

## Verification

- Source files committed individually to `feature/standalone-core`.
- Files fetched back from GitHub and checked for the expected service, module and menu wiring.
- Policy tests authored but **not run**.
- No Gradle build, compilation, CI, JAR, Paper runtime, Java/Bedrock acceptance, live-server, deployment, merge or release operation was performed.

## Changed files

- `src/main/java/com/platinum/core/community/GuildStorageService.java`
- `src/main/java/com/platinum/core/community/GuildRoleRules.java`
- `src/test/java/com/platinum/core/community/GuildRoleRulesTest.java`
- `src/main/java/com/platinum/core/community/CommunityModule.java`
- `src/main/java/com/platinum/menu/PlatinumMenu.java`
