# V2-19 P12 — Diplomacy, taxes, upkeep and wars

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation and Community Hub controls committed; focused calculation tests authored but not run; runtime acceptance outstanding.

## Objective

Connect guilds, factions, towns and nations through a shared diplomacy record and add bounded settlement tax/upkeep policies using the native economy's durable transaction receipts.

## Delivered

- Added shared diplomacy group references for guilds, factions, towns and nations.
- Added alliance proposal and target-leader acceptance flows.
- Added formal war declarations and peace actions; either group's current leader may make peace.
- Prevented alliance acceptance during active war and fail closed on invalid stored relation values.
- Added a Community Hub diplomacy UI for groups the player currently leads, with paginated group and target pickers.
- Added town and nation monthly tax rates, configurable by the current town mayor or nation leader.
- Added town and nation monthly upkeep amounts, configurable by the current town mayor or nation leader.
- Tax defaults to 0 basis points; upkeep defaults to 0.00. No tax/upkeep is charged until a leader configures a non-zero policy.
- Added treasury account IDs for towns and nations. Tax transfers credit those accounts; monthly upkeep transfers debit them to a dedicated system sink.
- Added an hourly settlement task. It assesses the current UTC month once per player/group and pays upkeep once per group/month. Deterministic `TransactionId` values plus the native economy's durable transfer receipts make retries and restarts idempotent.
- Tax is calculated as a bounded percentage of each current member's wallet balance, rounded down to two decimals, with a maximum configured rate of 20%.
- Added upkeep delinquency status and visible treasury/upkeep status in the Towns & Nations menu.
- Added a pure tax-calculation helper and focused tests.

## Safety and limits

- Scheduled tax/upkeep processing is skipped unless the active economy provider supports durable transfer receipts.
- A group leader must explicitly set a non-zero rate/amount; defaults remain zero.
- Failed transfers are retried safely using the same monthly transaction identity. Upkeep failures are recorded as delinquent.
- Wars and alliances are currently persisted diplomatic states. They do **not yet** alter PvP permission, territory capture, siege mechanics, or combat damage.
- Taxes/upkeep currently apply to towns and nations, not guilds or factions.
- Cross-server diplomacy and treasury synchronization remain deferred until V2-24 shared-state transport and transaction authority exist.

## Verification

- Source files committed individually to `feature/standalone-core` and fetched back from GitHub for presence checks.
- Tax calculation and election result tests authored but **not run**.
- No Gradle build, compilation, CI, JAR, Paper runtime, Java/Bedrock acceptance, live-server, deployment, merge or release operation was performed.

## Changed files

- `src/main/java/com/platinum/core/community/CommunityDiplomacyService.java`
- `src/main/java/com/platinum/core/community/CommunitySettlementEconomyRules.java`
- `src/test/java/com/platinum/core/community/CommunitySettlementEconomyRulesTest.java`
- `src/main/java/com/platinum/core/community/CommunityModule.java`
- `src/main/java/com/platinum/core/community/CommunityService.java`
- `src/main/java/com/platinum/core/community/FactionService.java`
- `src/main/java/com/platinum/core/community/TownNationService.java`
- `src/main/java/com/platinum/menu/PlatinumMenu.java`
