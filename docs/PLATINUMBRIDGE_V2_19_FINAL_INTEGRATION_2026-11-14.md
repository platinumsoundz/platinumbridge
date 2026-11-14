# V2-19 Final Integration — P8–P13

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** P8–P13 source slices and integration wiring committed; verification and the listed gameplay gaps remain open.

## Integrated architecture

- **Guild progression:** the existing guild XP, cumulative level and shared challenge systems remain canonical. P8 adds post-save level-up feedback rather than a duplicate progression service.
- **Guild storage:** item storage is separate from the existing Guild Bank money treasury and uses a dedicated atomic store.
- **Factions:** membership, owner/officer/member roles and faction leadership are stored independently from guild membership.
- **Territory:** faction, town and nation chunks are recorded in the existing PropertyService claim store and protected by its existing claim pipeline. No second chunk-claim engine was introduced.
- **Towns and nations:** towns own their membership and mayor elections; nations are made up of towns and use member-town mayor votes for nation leadership.
- **Diplomacy:** one typed group reference covers guilds, factions, towns and nations. Alliance proposals, accepted alliances, wars and peace use one relation store.
- **Permissions:** the existing owner/officer/member normalization and rank rules are reused for guild, faction and town membership. Nation actions are limited to the current nation leader or member-town mayor as appropriate.
- **Economy:** town/nation taxes, upkeep, member contributions and leader-only withdrawals use the existing native EconomyService and durable transfer receipts. No second balance provider was added.
- **War gameplay:** formal war relations now apply a bounded PvP damage multiplier between members of groups at war; group-owned claims can be captured through a persisted five-minute siege, with online defenders contesting the final capture attempt. Safe zones remain authoritative.

## Persistence boundaries

- Existing CommunityService data remains authoritative for guilds and parties.
- Guild item storage uses `community/guild-storage.yml`.
- Factions use `community/factions.yml`.
- Towns and nations use `community/settlements.yml`.
- Alliances, wars, tax rates, upkeep and delinquency use `community/diplomacy.yml`.
- PropertyService remains authoritative for chunk claims and protection.
- Native EconomyService remains authoritative for player and settlement treasury balances.

## Cross-server dependency

V2-24 now includes adapter-neutral contracts for durable at-least-once state transport and globally serialized transaction authority, plus stricter readiness reporting. The local provider remains local-only. No proxy-specific adapter, shared database or transaction authority implementation is active, so all records and treasuries remain server-local. Cross-server membership, chat, diplomacy, storage and treasury consistency remain unavailable until a proxy target and durable shared-state strategy are selected and implemented.

## Remaining source/gameplay work

- Add richer siege objectives/recapture rules. P14 now proves uninterrupted attacker presence for the five-minute capture objective; broader siege mechanics remain open.
- Add broader treasury governance, contribution history/receipts, spending categories and more detailed tax/upkeep policy controls.
- Add service-level and Paper integration tests for faction/town/nation persistence, leadership changes, all territory access paths, war combat, treasury transfers and monthly settlement recovery.
- Select the first proxy target and durable shared-state strategy; implement and verify concrete transport and transaction-authority adapters before enabling cross-server state.

## Verification and release status

- Source files were committed individually to `feature/standalone-core` and fetched back from GitHub for presence checks.
- Authored test coverage includes guild progression milestones, shared guild-role rules, deterministic election results, tax calculation, network envelope validation and adapter readiness. These tests are **not run**.
- V2-19 P13 adds town/nation territory, treasury contribution/withdrawal workflows, war PvP damage effects and contested five-minute siege capture. See [P13](PLATINUMBRIDGE_V2_19_P13_TERRITORY_TREASURY_WAR_NETWORK_FOUNDATIONS_2026-11-14.md).
- V2-19 P14 requires the same attacker to remain in the target chunk for the full siege duration; chunk exit, world change, disconnect or server restart cancels the objective. See [P14](PLATINUMBRIDGE_V2_19_P14_CONTINUOUS_SIEGE_PRESENCE_2026-11-14.md).
- No Gradle build, compilation, CI, JAR, Paper runtime, Java/Bedrock acceptance, live-server, deployment, merge or release verification has been performed.
- `master` remains untouched.
- This checkpoint is source implementation evidence, not a runtime-ready or release-ready claim.
