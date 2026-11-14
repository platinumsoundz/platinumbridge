# V2-19 P7 — Guild leadership transfer

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; tests authored but not run.

## Objective

Allow the current guild owner to transfer ownership to an existing guild member without losing guild membership or changing unrelated member ranks.

## Delivered

- Added `CommunityService.transferGuildLeadership(Player owner, UUID target)`.
- The operation requires a non-null owner and target, rejects self-transfer, and resolves the caller's current guild.
- Ownership is verified against the guild's persisted `owner` UUID; non-owners cannot transfer leadership.
- The target must already be in the same guild's persisted member list.
- All member roles are recalculated in one copied CommunityStore snapshot:
  - the selected target becomes `owner`;
  - the previous owner becomes `officer`;
  - every other member retains their normalized existing role.
- The guild's canonical `.owner` field is updated in the same save as the role changes.
- The existing CommunityService save/audit path records `community.guild.leadership.transfer` only after the save succeeds.
- Added a pure `GuildRoleRules.roleAfterLeadershipTransfer` policy helper and focused tests for promotion, former-owner demotion, preservation of existing officers, invalid role normalization and missing identity fail-closed behaviour.

## Safety and compatibility

- No membership list is reordered or changed.
- No invitation, treasury, guild XP, challenge, chat or other guild state is changed.
- No new configuration or data migration is required; the existing `guilds.<uuid>.owner` and `guilds.<uuid>.roles.<player>` fields remain authoritative.
- The transfer is one synchronized CommunityService operation and one persisted YAML snapshot.
- The Community Hub now exposes an owner-only transfer action and an online guild-member picker; only the persisted guild owner sees the control.

## Verification

- Source changes committed individually to `feature/standalone-core`.
- Tests authored but **not run**, as instructed.
- No Gradle build, compilation, CI, JAR, Paper runtime, Java/Bedrock acceptance, MineKeep/live-server change, deployment, merge or release operation was performed.

## Changed files

- `src/main/java/com/platinum/core/community/CommunityService.java`
- `src/main/java/com/platinum/menu/PlatinumMenu.java`
- `src/main/java/com/platinum/core/community/GuildRoleRules.java`
- `src/test/java/com/platinum/core/community/GuildRoleRulesTest.java`
- `docs/PLATINUMBRIDGE_V2_19_P7_GUILD_LEADERSHIP_TRANSFER_2026-11-14.md`
- `docs/PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md`
- `docs/ACTIVE_WORK.md`
