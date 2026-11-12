# PlatinumBridge V2-01 — Source-to-Feature Audit (Part 4: Persistence, Recovery and Integrations)

**Audit date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Source baseline:** `fb02d43b740dc8f588bd5e37e89976b6fa990445`  
**Status:** IN PROGRESS — store inventory and initial recovery comparison  
**Method:** Read-only source and test-file inventory. No build/tests or runtime checks were run.

## 1. Persistence inventory

The current main source contains at least 16 clearly named first-party persistence/store/ledger classes:

- `PlayerProfileStore`
- `CommunityStore`
- `ModerationStore`
- `EconomyJournal`
- `AtlasRewardLedger`
- `AtlasWaypointStore`
- `AtlasYamlPersistence`
- `DiscoveryStore`
- `MarketplaceLedger`
- `PropertyDataStore`
- `ShopLedgerPersistence`
- `ShopOrderLedger`
- `ShopSaleLedger`
- `EventDirectorStore`
- `RewardTransactionLedger`
- `AtomicConfigStore`

This is not an exhaustive list of every class that writes data; some services persist directly or own their own files. It is the named-store baseline for the next detailed pass.

## 2. Recovery and durability comparison

| Store / area | Source mechanisms observed | Initial assessment | Required follow-up |
|---|---|---|---|
| Player profiles | UUID paths, schema-version checks, legacy schema compatibility, bounded file size, safe-path/regular-file checks, temporary writes, backup recovery and atomic move support | **Strong source foundation** | Inspect save ordering, all profile fields, offline player handling, async policy, backup rotation and corrupt-file acceptance. |
| Native economy | Checksummed append-only journal, forced writes, transaction IDs, idempotency, tail repair/recovery, YAML snapshot reconciliation and receipts | **Strong source foundation** | Verify multi-account transfer crash boundaries, journal corruption cases, account migration and load-time limits. |
| Marketplace ledger | Durable ledger, transaction/state mutation, temporary files, backups, forced writes, safe paths and recovery methods | **Strong source foundation** | Exercise every listing/offer/escrow/parcel transition under interruption and concurrent requests. |
| Community and moderation stores | Safe paths, temporary/backup files, forced file writes and backup restore logic | **Source recovery foundation** | Verify schema/version compatibility, retention, backup rotation, corruption handling and moderation privacy. |
| Property store | Safe paths, temporary file and backup path support | **Partial recovery foundation** | Confirm actual write/move ordering, restore policy, data migration and claim rollback. |
| Shop persistence | Shared shop persistence helper with temporary/backup recovery; order and sale ledgers use bounded state transitions and persistence methods | **Partial-to-strong foundation** | Check crash recovery between item removal, currency settlement, delivery and sale-state markers; verify whether every ledger has a backup. |
| Event Director store | Explicit encoded/decoded state, versioned store format, bounded input, temporary file and forced-write support | **Source recovery foundation** | Verify active-event restart semantics, participant/reward replay and malformed event recovery. |
| Reward transaction ledger | Begin/complete/fail states, bounded records, temporary file, backup and recovery support | **Source recovery foundation** | Verify every reward source uses the ledger and that profile, item and currency grants share idempotent transaction identity. |
| Atlas waypoint / discovery | YAML persistence; waypoint persistence has atomic-move support; discovery store is simpler direct persistence | **Mixed / uneven** | Add consistent backup, corruption recovery, schema version and safe migration. |
| Atlas reward ledger | Separate reward/claim ledger with balance and claim methods; no backup/atomic/journal mechanism was identified in this pass | **Needs deeper review** | Determine whether these are a separate points currency or only discovery reward bookkeeping. If fungible currency, route through the central economy instead of maintaining a second wallet. |
| Atomic configuration store | Temporary write, forced file and backup mechanisms | **Source foundation confirmed** | Verify all configuration files use this store, save ordering, rollback and migration behaviour. |

**Key finding:** persistence quality is uneven. Economy, profiles and marketplace have comparatively mature source-level durability mechanisms, while smaller discovery/reward stores are simpler. A universal plugin should not have different reliability standards for different feature families.

## 3. Data ownership and currency consistency

- Player profiles use UUID identity and versioned profile data.
- The native economy has a central provider/service and journalled transactions.
- Guild bank services and shop/marketplace flows have their own supporting ledgers and should be checked to ensure they call the same economy transaction gateway.
- Atlas has a separate reward ledger with a balance concept. Confirm whether that is a non-fungible discovery score or a second spendable currency. Avoid accidental wallet fragmentation.
- Reward transaction ledger exists outside the core module registry in the legacy manager package; confirm all reward paths use it and that its lifecycle is properly owned.
- The current source does not establish one universal backup/restore coordinator for every store.
- The current inventory does not establish an SQL/database adapter or a complete external storage abstraction. Existing source appears predominantly file/YAML/journal based.

## 4. Performance and thread-safety concerns to audit

- `EconomyService` explicitly requires the primary thread for its public transaction operations.
- Multiple stores use synchronized methods and/or file writes in gameplay service flows. The next pass must trace whether any large serialization, file force or recovery work can block the Paper main thread.
- A future persistence contract should distinguish synchronous small state changes, queued writes, asynchronous reads and shutdown flushes.
- Define file-size limits, retention/compaction, journal growth limits, backup rotation and recovery budgets for every store.
- Ensure database/network adapters never block the main server thread.
- Do not claim high-population readiness based only on atomic file replacement or synchronized methods.

## 5. Integration and external dependency inventory

### First-party integration/platform source

- `PluginInventoryService`, plugin metadata and Bukkit plugin lookup inspect what is installed.
- `LegacyIntegrationRegistry` and `LegacyPluginAdapter` provide a legacy adapter/observation foundation.
- `ViaVersionAdapter` is a small integration observation adapter.
- `ClientPlatformService` and `PlatformIdentityProvider` provide client/platform identity abstractions.
- Java pack metadata, Bedrock pack manifest writers and resource-pack archive builder provide pack metadata/archive foundations.

### Important limits

- Plugin inventory/observation is not the same as a working integration adapter.
- The ViaVersion adapter does not itself prove Bedrock support.
- Bedrock manifest generation does not prove Geyser/Floodgate translation, client acceptance, UI parity or equivalent gameplay input.
- No complete proxy/network service, cross-server persistence, remote messaging or transfer recovery was confirmed in this source inventory.
- No complete Vault, LuckPerms, WorldGuard/CoreProtect, Citizens, PlaceholderAPI, Discord or metrics adapter suite was confirmed. These should remain optional adapters and be assessed one provider at a time.
- The build/dependency audit describes Paper API as compile-time only and JUnit as test-only; tracked JARs in `libs/` are reference material, not proof of runtime integration or safe redistribution. Reconfirm against the active branch's Gradle file before any dependency change.

## 6. Test coverage inventory

The active repository contains 120 JUnit test classes. Direct test files exist for:
- Profile store and profile schema.
- Economy journal, receipt history, reconciliation and risk monitor.
- Marketplace ledger.
- Community and moderation stores.
- Property data store.
- Shop ledger persistence.
- Reward transaction ledger.
- Atlas reward/waypoint/discovery persistence.
- Event Director persistence.
- Configuration atomic store and save transactions.
- Content registry/definition loader.
- Platform identity and Java/Bedrock pack manifest/archive helpers.

This is evidence of test-file presence only. No test execution occurred. The audit must still determine whether tests cover corrupt files, truncated writes, process interruption, duplicate replay, cross-store partial success, backup restore, concurrent calls, schema migration and large datasets.

## 7. V2 requirements arising from this pass

1. Define one shared persistence contract and a common recovery checklist for all stores.
2. Add a store inventory with schema version, owner module, write/read thread, file format, size limit, backup strategy, recovery strategy, migration and test evidence.
3. Standardise transaction IDs across profile rewards, economy, items, marketplace, shop, guild bank, mail and event rewards.
4. Add an economy ownership policy: one primary wallet service; any other points must be explicitly non-fungible or be backed by the same provider.
5. Add a backup coordinator with retention, integrity check and restore preview; keep backups off-server where practical.
6. Add a migration/export/import tool with dry-run and rollback.
7. Define async I/O and main-thread performance budgets.
8. Provide an optional database adapter only after the file-store contract and single-server recovery are stable.
9. Keep all third-party integrations optional and behind capability-tested adapters.
10. Complete Java/Bedrock client acceptance independently of metadata generation.

**Conclusion:** the project has meaningful durable storage and transaction foundations, especially in player profiles, economy and marketplace. The largest persistence gap is consistency across all smaller stores and multi-step cross-domain rewards. The integration layer currently looks more like discovery/observation and early platform abstractions than a complete ecosystem of specialist adapters.
