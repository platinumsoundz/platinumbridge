# V2-19 P10 — Factions and territory foundations

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Membership, player menu and property-territory source implemented; faction-specific tests and runtime acceptance remain outstanding.

## Objective

Add faction membership and territory ownership while reusing the existing community role policy and property protection system.

## Delivered

- Added a dedicated, schema-versioned faction store at `community/factions.yml`, saved with atomic replacement and bounded file/path checks.
- Added faction creation, invitations, acceptance, membership lookup, officer promotion/demotion, leadership transfer and leave/succession.
- Reused the existing owner/officer/member role policy rather than creating a second rank hierarchy.
- Added faction access to the Community Hub through Groups & Territory.
- Added faction creation chat prompt, online-player invitation picker, invitation acceptance and confirmed leave flow.
- Integrated faction territory into the existing PropertyService chunk-claim data and protection pipeline:
  - faction territory is stored in the existing property claim record using a faction UUID;
  - current faction members can build inside faction territory;
  - only faction owner/officers can claim or unclaim faction territory;
  - existing player and guild property claims retain their prior behaviour;
  - faction claims are protected by the existing spawn-village and property checks;
  - a faction cannot lose its final member while territory remains.
- Added a configurable territory count bound through `core.factions.maximum-territory-claims` (default 20, clamped to 1–1000).

## Dependencies and limitations

- Faction territory deliberately reuses PropertyService; it does not create a second chunk-claim or block-protection engine.
- Factions remain separate from guild membership. Joining a faction does not alter guild membership.
- Wars, alliances, diplomacy, faction reputation, territory income and cross-server synchronization are not part of this foundation.
- Faction-specific automated tests have not yet been authored; existing GuildRoleRules policy tests cover the shared rank rules but do not prove the new store or territory integration.

## Verification

- Source files committed individually to `feature/standalone-core` and fetched back from GitHub for presence checks.
- No tests run, build, compilation, CI, JAR, Paper runtime, Java/Bedrock acceptance, live-server, deployment, merge or release operation was performed.

## Changed files

- `src/main/java/com/platinum/core/community/FactionService.java`
- `src/main/java/com/platinum/core/community/CommunityModule.java`
- `src/main/java/com/platinum/core/property/PropertyService.java`
- `src/main/java/com/platinum/menu/PlatinumMenu.java`
