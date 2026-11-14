# V2-19 Final Integration — P8–P12

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** P8–P12 source slices and integration wiring committed; verification and the listed gameplay gaps remain open.

## Integrated architecture

- **Guild progression:** the existing guild XP, cumulative level and shared challenge systems remain canonical. P8 adds post-save level-up feedback rather than a duplicate progression service.
- **Guild storage:** item storage is separate from the existing Guild Bank money treasury and uses a dedicated atomic store.
- **Factions:** membership, owner/officer/member roles and faction leadership are stored independently from guild membership.
- **Territory:** faction chunks are recorded in the existing PropertyService claim store and protected by its existing claim pipeline. No second chunk-claim engine was introduced.
- **Towns and nations:** towns own their membership and mayor elections; nations are made up of towns and use member-town mayor votes for nation leadership.
- **Diplomacy:** one typed group reference covers guilds, factions, towns and nations. Alliance proposals, accepted alliances, wars and peace use one relation store.
- **Permissions:** the existing owner/officer/member normalization and rank rules are reused for guild, faction and town membership. Nation actions are limited to the current nation leader or member-town mayor as appropriate.
- **Economy:** town/nation taxes and upkeep use the existing native EconomyService and durable transfer receipts. No second balance provider was added.

## Persistence boundaries

- Existing CommunityService data remains authoritative for guilds and parties.
- Guild item storage uses `community/guild-storage.yml`.
- Factions use `community/factions.yml`.
- Towns and nations use `community/settlements.yml`.
- Alliances, wars, tax rates, upkeep and delinquency use `community/diplomacy.yml`.
- PropertyService remains authoritative for chunk claims and protection.
- Native EconomyService remains authoritative for player and settlement treasury balances.

## Cross-server dependency

V2-24 has the server identity context and standalone fallback, but proxy transport, shared state storage and cross-server transaction authority remain unimplemented. Therefore these new records and treasuries are currently server-local. Cross-server membership, chat, diplomacy, storage and treasury consistency must wait for V2-24 shared-state transport; no network behavior is claimed.

## Remaining source/gameplay work

- Add faction/town/nation territory ownership through the existing PropertyService pipeline; P10 currently connects faction territory only.
- Connect war state to actual PvP, siege, territory contest and capture rules. Current wars are recorded diplomatic states; they do not change combat damage or PvP permissions.
- Add richer treasury contribution/withdrawal workflows and tax/upkeep policy configuration beyond the current menu presets.
- Add service-level and Paper integration tests for faction/town/nation persistence, leadership changes, territory access, alliance/war transitions and monthly settlement recovery.
- Add cross-server adapters only after V2-24 shared-state and transaction authority are implemented.

## Verification and release status

- Source files were committed individually to `feature/standalone-core` and fetched back from GitHub for presence checks.
- Authored test coverage includes guild progression milestones, shared guild-role rules, deterministic election results and tax calculation. These tests are **not run**.
- No Gradle build, compilation, CI, JAR, Paper runtime, Java/Bedrock acceptance, live-server, deployment, merge or release verification has been performed.
- `master` remains untouched.
- This checkpoint is source implementation evidence, not a runtime-ready or release-ready claim.
