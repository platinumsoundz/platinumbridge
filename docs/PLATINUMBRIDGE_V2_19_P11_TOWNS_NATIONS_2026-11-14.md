# V2-19 P11 — Towns and nations

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source and Community Hub integration implemented; election helper tests authored but not run; runtime acceptance outstanding.

## Objective

Add town and nation ownership, membership and elected governance while reusing the shared owner/officer/member role policy.

## Delivered

- Added a dedicated schema-versioned settlement store at `community/settlements.yml`, with bounded, symlink-checked paths and atomic saves.
- Added town creation, member invitations, invitation acceptance, membership lookup and leave/succession.
- Added town officer promotion/demotion and five-minute mayor elections.
- Town election voting is one vote per current town member; only current members and candidates count at finalization. A tie or empty result preserves the current mayor. A successful change demotes the previous mayor to officer.
- Added nation creation by a town mayor, town-to-nation invitations and acceptance, nation membership, and town departure.
- Nations are composed of towns; a town mayor accepts or leaves on behalf of the town.
- Added five-minute nation leadership elections in which each member-town mayor casts one vote for a member town. Only current member towns' votes/candidates count; ties preserve the current nation leader's town.
- Town leadership succession updates nation ownership when the outgoing mayor was also the nation owner.
- Added Towns & Nations Community Hub screens for creation, invites, membership, voting and election finalization.
- Added a shared deterministic `CommunityElectionRules` helper and focused tests.

## Shared policy

- Reuses the existing owner/officer/member role normalization and invitation/rank policy.
- Towns and nations have their own durable records; faction and guild memberships remain separate.
- Nation membership is represented by town IDs, not duplicated individual-player nation membership rows.

## Remaining limitations

- Town/nation territory claims are not yet attached to the PropertyService territory model; faction territory is integrated in P10.
- Taxes, upkeep, treasuries, shared projects, alliances, diplomatic relations and wars are P12 work.
- Election duration is currently fixed at five minutes; configuration and richer nomination/appeal workflows remain future work.
- Town/nation service-specific integration tests and Paper runtime acceptance remain outstanding.

## Verification

- Source files committed individually to `feature/standalone-core` and fetched back for presence checks.
- Election helper tests authored but **not run**.
- No Gradle build, compilation, CI, JAR, Paper runtime, Java/Bedrock acceptance, live-server, deployment, merge or release operation was performed.

## Changed files

- `src/main/java/com/platinum/core/community/TownNationService.java`
- `src/main/java/com/platinum/core/community/CommunityElectionRules.java`
- `src/test/java/com/platinum/core/community/CommunityElectionRulesTest.java`
- `src/main/java/com/platinum/core/community/CommunityModule.java`
- `src/main/java/com/platinum/menu/PlatinumMenu.java`
