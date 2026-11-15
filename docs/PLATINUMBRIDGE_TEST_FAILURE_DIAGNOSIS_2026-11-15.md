# PlatinumBridge Termux test-failure diagnosis — 2026-11-15

## User-reported verification

The user's Termux run against `8ec79f904397a361a5df5d8de7faa3daa4c52a59` completed production compilation, test compilation and test execution. Gradle reported:

- 1,374 tests completed
- 88 failed
- 8 skipped
- Production and test source compilation succeeded
- The build stopped at the test task

This report records diagnosis from the failure XML shared by the user and source-only corrections made afterwards. It does not claim that the corrections have been built or tested.

## Confirmed causes and corrections

1. **MockBukkit global lifecycle collision**
   - Many test failures had the same `IllegalStateException: Already mocking` from `MockBukkit.mock()` in manually managed `@BeforeEach` methods.
   - `junit-platform.properties` enabled global JUnit extension auto-detection. The repository's MockBukkit extension starts a shared server when none exists, while a number of tests also start and stop their own server.
   - Disabled global extension auto-detection. Tests that need the extension continue to opt in with `@ExtendWith(MockBukkitExtension.class)`; manually managed tests can own their MockBukkit lifecycle.

2. **Character build defaults reject their own stamina bonus**
   - `CharacterBuildCatalog` limited every attribute to 10, but the built-in Scout specialisation declares stamina 15.
   - Raised the common validated attribute ceiling to 100, retaining finite/non-negative checks and the known attribute allowlist.

3. **Native economy transactions were not serialized at the provider boundary**
   - The reflection contract expected `balance`, `hasProcessedTransaction` and `transact` to share the provider monitor, but they were not synchronized.
   - Synchronized those methods. The single-account transaction now reads, appends to the journal and updates the snapshot under the same monitor, preventing parallel transactions from using the same stale before-balance.

4. **Economy recovery did not compare current snapshot balances with final journal checkpoints**
   - Recovery validated transaction metadata but could accept a snapshot whose live balance had been altered while the transaction metadata remained unchanged.
   - Added an immutable final-balance checkpoint view to `EconomyJournal` and compare the resulting snapshot balances after replaying any missing journal tail. A mismatch now fails closed with `IOException`.

5. **Oversized tombstone copies left an empty destination**
   - The copy helper created the destination before checking the source size limit.
   - It now checks source size before unlinking/creating the destination, and verifies the source size has not changed before copying.

## Remaining failures requiring targeted work

The supplied XML still identifies these unresolved areas:

- ConfigSchemaTest and ModuleConfigurationTest: multiple defaults/feature-gate validation expectations.
- CompanionRosterTest and ProfileCompanionAcquisitionVerifierTest: stable snapshot metadata and rescue proof verification.
- TombstoneAccessRulesTest: protection-window clock edge cases.
- TombstoneRepositoryTest: test fixture uses a three-byte item payload that is not a valid Bukkit serialized item payload; the repository correctly rejects it during semantic validation. Correct the fixture to use a valid serialized item payload rather than relaxing record validation.
- TombstoneDirectoryTest: first save encounters an invalid existing index with no valid backup; inspect the directory/repository initialization contract and preserve corrupt bytes.
- AtlasYamlPersistence, MarketplaceLedger, PlayerProfileStore, PropertyDataStore and SpawnVillageBlueprintStorage: symlink-related recovery and preflight expectations need per-store review. Do not follow symlinks or weaken no-follow checks. A safe backup may be used only while preserving an unsafe primary and maintaining safe temporary paths.
- PlayerTradeConfigTest: native player trading default does not match the release-verification requirement.
- Other failure classes from the full report should be rechecked after the MockBukkit lifecycle correction, because shared-server setup failures may have masked later assertions.

## Source commits

- `95dbec39431cc69256289825b2c6305626811de9` — disable global JUnit extension auto-detection.
- `47c28bf861f4fdd122a7f4dba58e1334b418ae0f` — allow intended character-build stamina values.
- `79c673621583ee15d0d4fc8e073c6508d6d4aafa` — correct synchronized economy method declarations.
- `dbb5abb23e8bd07b85554c6730b24eaed2431a48` — expose immutable economy journal balance checkpoints.
- `de75e60b3de0389a320fe5886fa6c352f3576c10` — reject snapshot/final-journal balance conflicts.
- `2b6938e1a82f55aef4103c8b4dea27c62916614f` — reject oversized tombstone copies before destination creation.
- `e769b47dd74ce7ddceeda36cd0ed316024ea0c9c` — update ACTIVE_WORK.

## Verification boundary

All work above is source-only. No Gradle build, test execution, CI run, JAR packaging, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. The user should rerun:

```bash
bash ./gradlew --no-daemon clean test build --console=plain
```

The next pass should use the new XML output to address only remaining failures, grouping shared causes and preserving the existing fail-closed persistence guarantees.
