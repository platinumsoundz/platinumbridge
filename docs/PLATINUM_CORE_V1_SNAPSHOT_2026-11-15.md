> **Historical snapshot notice — 2026-11-16:** Platinum Core V1 is closed and frozen. This file preserves the detailed 2026-11-15 reliability-development history and is not an instruction to resume V1 work. The Owner subsequently ran a successful local `clean test build` at `c7a3d679`. Remaining product expansion is tracked in [Current Project Status and V2 Roadmap](PLATINUMBRIDGE_PROJECT_STATUS_AND_V2_ROADMAP_2026-11-16.md); runtime and release gates remain separate.

---

## Owner-approved source-only continuation — 2026-11-15

The Owner has authorised one consolidated V1 source-development pass without mini-reports. Builds, test execution, JAR production, disposable-server acceptance, MineKeep/live-server changes, deployment, merge and release remain deferred. Tests may be authored and reviewed but must be reported as unexecuted.

Latest source checkpoint: `48e71fab3dcaba1c4da621bdc5e99b269a497bd8` on `feature/standalone-core`. The native economy provider's full transaction, transfer, receipt and recovery methods are retained alongside the latest storage hardening. Tombstone/economy snapshots now reject malformed UTF-8; known economy storage-path aliases are rejected before writes. Survival food-event ordering, QoL listener lifecycle, and Feedback Centre bounded no-follow storage have also been hardened. Focused regression tests have been authored only; no build or test execution has been performed.

Continue source-only through the remaining player progression/reward, command/menu, persistence and module-readiness work. Keep Player Vitality and Tombstone Recovery disabled until their later acceptance gates pass. The economy journal remains append-only; do not compact or rewrite existing history.

---

## Final V1 source continuation checkpoint — 2026-11-15

After the previous checkpoint, the active branch received two additional correctness fixes:

- Tombstone claim completion now commits the durable receipt independently of marker cleanup and messaging, preventing post-commit world-marker errors from incorrectly reverting the in-memory claim to pending.
- Category-menu icons now reflect the actual runtime feature gates for Tombstone Recovery, Kingdom Hub and Player Marketplace.

Commits: receipt boundary `7f8a1fafa0b249ef088aa64dbcb8a5d16cff0c04`; menu gate alignment `7ad1ee0494ee838fcd08c9909ffec7887f092e08`. Tests remain unexecuted. The latest observed Actions jobs (runs 43701201298 and 43701201263) had no steps and no logs; they failed before Gradle or the index script started. No build/test verification can be inferred for these later commits.

## Latest continuation — 2026-11-15

The V1 continuation added five negative tombstone-record recovery tests (source-item cap, malformed pending actor UUID, oversized pending payload, orphaned pending state and unsupported schema version), hardened tombstone record copies against normalized-path and hard-link aliases, and corrected the claim completion boundary so post-commit marker cleanup cannot roll a committed claim back into pending state.

Commits:
- Record validation tests: `e678a0351ce57133213230d17d3afc0a6cfc4a82`
- Copy alias guard: `b0c0317cac32e106680e746583cc275381cbce44`
- Copy alias tests: `439d8a8827edce1c5fb6eb5eec38c8fc025960bd`
- Claim receipt boundary: `7f8a1fafa0b249ef088aa64dbcb8a5d16cff0c04`

Tests are authored only; none of these commits has a verified execution result. The economy journal remains append-only; checkpoint/compaction is design-only and the existing 64 MiB guard remains. Tombstones remain disabled until build and disposable-Paper acceptance. No JAR install, MineKeep/live-server change, deployment, merge, release or player-data migration occurred.

---



## 42. Verification status and CI runner availability (2026-11-15)

The latest observed Platinum Core V1 GitHub Actions run, [43693040904](https://github.com/platinumsoundz/platinumbridge/actions/runs/43693040904), ended before any job steps started. Its job had no assigned runner name and no step results. This is an infrastructure/runner-start failure and must not be interpreted as a Java compilation or test failure. The subsequent persistence-hardening commits were marked `[skip ci]` to avoid repeatedly queueing work while runner allocation was unavailable. These changes remain uncompiled and untested in CI until a real runner completes the workflow.


## 41. Moderation recovery candidate verification (2026-11-15)

`ModerationStore` now copies the known-good backup to the restore temp, forces the copy, and parses it before archiving an existing damaged primary. The archive operation is now part of the restore helper and only occurs after candidate verification. The candidate is then atomically promoted; the verified backup is left unchanged and the temporary file is removed on every exit path.

Regression coverage asserts that the restored primary and backup remain byte-for-byte identical after recovery.

Commits: source `16db1ca53d604170a48ec1e147c843944a296c79`; test `1aba040c25b047deda367a8db626ded8169cdcc7`. Tests authored only; execution pending.


## 40. Dungeon return-point recovery candidate verification (2026-11-15)

`DungeonInstanceReturnStore` now stages a backup recovery into its dedicated temporary file, forces the copied candidate, and decodes/validates it before archiving an existing damaged primary. Only after successful validation does it atomically promote the candidate and force the resulting primary. The verified backup remains unchanged, and the temporary candidate is cleaned on every exit path.

Regression coverage now checks that the repaired primary exactly matches the verified backup bytes and that the backup itself remains unchanged.

Commits: source `7c0d5bb206370eaf0ca89b1a700ad60dde2a7f24`; test `7a5a2187aba0c17390a2b6dd6fd47989a525e96e`. Tests authored only; execution pending.


## 39. Marketplace and Community recovery candidate verification (2026-11-15)

### MarketplaceLedger

Backup restoration now copies the validated backup to the dedicated restore temp file, forces the candidate, parses and validates it independently, and only then archives a damaged regular primary and atomically promotes the candidate. The backup is never used as the write target. The restore temp is cleaned on all paths. Regression coverage now asserts the restored primary matches the known-good backup byte-for-byte and that the backup remains unchanged.

Commits: source `f8daf072d762a03bbbbd9e6119f053c706b7e7e3`; test `f7ba2796028b459ba43b6cd0dd5a0bde4b5e59e7`.

### CommunityStore

Community backup restoration now forces and parses the copied restore candidate before moving aside an existing primary. Damaged-primary archival occurs inside the restore operation only after candidate verification, so a failed copy or validation no longer moves the primary away prematurely. The known-good backup remains unchanged, and the restore temp is removed in a finally block. Regression coverage verifies byte-for-byte primary/backup equality after recovery.

Commits: source `8f51ac06ff04c26b778f1005e757d361edf22d88`; test `e7afb2e8afd8725884c1eefa77bf600a8c2dcbf4`.

Tests authored only; execution remains pending.


## 61. Dungeon corrupt-primary save recovery guard (2026-11-15)

DungeonRunStore and DungeonInstanceLeaseStore now require the validated backup to have been loaded through their load methods before a save may replace a corrupt primary. Merely finding a valid backup is no longer sufficient: a fresh store with an empty/partial in-memory list cannot archive the damaged primary and replace it with incomplete state. After load() successfully recovers the backup, save() may archive the corrupt primary and promote the recovered state while preserving the backup.

Added regression tests for both stores proving that a save attempted before recovery leaves the corrupt primary and known-good backup byte-for-byte unchanged.

Commits: run store `80d7e8f7858971639be241b76db4b6cf8ffd6d11`, lease store `38b6d5270e8f0ac82d874e26ca4e3a9caefc4f79`; tests `ed2396e35430e325e4676a41de0c8fdaf292a11c`, `0d42fabd551087cad356dacf4805070f2e5fee4d`. Tests not run.


## 60. Dungeon return-point backup-only save guard (2026-11-15)

DungeonInstanceReturnStore now fails closed if save is attempted while the primary is missing and a backup exists. Its load() path already validates and atomically repairs the primary from the backup; save is permitted only after that recovery has happened. This prevents a newly constructed store with an empty in-memory map from replacing backup-only player return anchors.

Return-point temporary snapshots are now written through a forced NOFOLLOW_LINKS FileChannel, and storage paths are rechecked after parent-directory creation.

Added regression coverage for backup-only save refusal, primary repair during load, subsequent record insertion and restart persistence.

Commits: source `1923b46fde657e681ec28a30a084d39daad99c8d`; test `af55c0e3c82f44768916c399bdd2f8cdf4961969`. Tests not run.


## 59. Dungeon instance backup-only save guard (2026-11-15)

DungeonInstanceLeaseStore now records whether load() recovered the registry from a validated backup. If the primary is missing while a backup exists, save() fails closed until that recovery has happened. After recovery, saving preserves the validated backup and writes the current orphaned-lease state as the new primary. This prevents a fresh store from replacing recoverable lease history with an incomplete list.

Dungeon instance temporary snapshots are written through a forced NOFOLLOW_LINKS FileChannel, and paths are rechecked after parent-directory creation.

Added regression coverage for backup-only save refusal, successful validated recovery, ORPHANED lease preservation, and backup retention.

Commits: source `7cae07c44ee9e4ae7acb049e6a4d1a238359473f`; test `dedcdecfa12738b7727cf9456c04177ce8d97d46`. Tests not run.


## 58. Dungeon run backup-only save guard (2026-11-15)

DungeonRunStore now tracks whether load() successfully recovered a validated backup. If the primary is missing but a backup exists, save() fails closed until that load has occurred, preventing a newly constructed store with incomplete in-memory state from replacing recoverable run history. Successful recovery permits save while preserving the verified backup.

Dungeon run temp snapshots are now written through a forced FileChannel opened with NOFOLLOW_LINKS, and storage paths are rechecked after parent-directory creation.

Added a regression test covering backup-only save refusal, validated load, subsequent save and backup preservation.

Commits: source `43b1f4a3ae9a4d1352c214e200d237b8a1ea7cf4`; test `2363a95194e9e08ffdc95890979fb23c09b430dd`. Tests not run.


## 57. Atomic config no-follow temporary writes (2026-11-15)

AtomicConfigStore now writes serialized config bytes directly through a FileChannel opened with NOFOLLOW_LINKS, forces the complete candidate, and strictly parses it before atomic promotion. The force helper also opens without following symlinks. This removes the prior FileConfiguration.save(File) temp-write path, which could follow a symlink if a temp path changed between the safety check and file open.

Source commit: `11a219eaafb9cd6703e87569c24137b4d0f6ae13`. Tests not run.


## 56. Property store backup-only save protection (2026-11-15)

PropertyDataStore now validates the recovery backup immediately before committing a recovered snapshot and writes/forces/parses the replacement temp before archiving a damaged primary. A save attempted by a fresh store instance when the primary is missing but a backup exists now fails closed until load() has validated and loaded the recovery data. This prevents an uninitialised store from replacing recoverable property history with a partial snapshot.

Added a regression test asserting that backup-only property data remains byte-for-byte unchanged and no new primary is created when save is attempted before load.

Commits: source `a5240b521cf76a6347795ee4ce46241209c937f4`; test `1032c156824036db8d1b8b71be31aad2b615f63c`. Tests not run.


## 55. Population and shop validation follow-ups (2026-11-15)

PopulationNpcRepository now refuses to archive a directory or special filesystem object as a damaged primary. Only a regular file or symbolic link can be moved to a corrupt archive, and a semantically valid backup is required before an unsafe primary can be replaced.

ShopSaleLedger schema and runtime readers now reject fractional slot/quantity values as well as duplicate or out-of-range slots, preventing truncating numeric conversions from silently changing inventory restoration instructions. ShopOrderLedger and ShopSaleLedger schema validators are package-visible to the shared persistence adapter so the callback contract compiles across the ledger classes.

Added regression coverage for fractional and duplicate sale inventory rows.

Commits: identity guard `75977345f2d19f018de5d22f8cd4f677b6303a91`; shop validator access `caa8b896f8e9573d03bb424949a41291d2cb10d3`, `d845d8ea84cd3bb3a155ce6add5113e44578e947`; integer validation `c1e08de2dce3f25423c519ff0b1f60b8966d909f`, `dd41c7c95fdd315c8ca8feb05aa07a86b945152c`; tests `0c597fb1dc65844713193b18218daea6bef567e7`, `ad20f1b87d8debb3dc9c350ce6601dfdc28ad8b6`. Tests not run.


## 54. Atomic config backup rotation (2026-11-15)

AtomicConfigStore no longer copies the current config directly over the recovery backup. It copies to a dedicated .bak.tmp candidate, forces the file, strictly parses/validates it, and atomically promotes it to .bak. All primary, backup, normal temp and backup-temp paths are rechecked after parent-directory creation. Both temp files are removed in a finally block.

Added a regression test for a symlinked backup-temp path, verifying the save fails before changing the previous primary or the outside symlink target. The existing rotation test now also asserts backup-temp cleanup.

Commits: source `5202a4e2e3cd568a9fe85e643e07ef4eeffc9e7d`; test `b89aac3c5b665e69daabf7d5af00603fb6d650d3`. Tests not run.


## 53. Population persistence validation follow-up (2026-11-15)

The unsafe-primary save paths across the Living Population identity, life-state, inventory and behaviour repositories now require the backup to pass full semantic validation before archiving a symbolic-link or other non-regular primary. A merely regular backup file is no longer sufficient evidence for replacing an unsafe primary.

PopulationSchedule now implements value-based equals/hashCode over its default action and immutable window list. This is required because behaviour snapshot validation reparses the temporary YAML and compares it with the in-memory snapshot; without value equality, every reloaded schedule instance compared unequal despite identical data. Added a regression test for equal reloaded schedule values and matching hash codes.

Commits: population guards `66ecb3c657afcf0bd36c858fadb190b05e582656`, `af0702bb4ea2fc8a352068e143c35bc4088d62e4`, `bcafd21c283d6591fcf2da4db4fc2bfb66b50c38`, `5d33f152da603864cca4111b2880bb73ed0c0b26`; schedule equality `8f81a73a4e4fc214da8988992ff1d023d4884fb5`; test `d20336845a9058aa26159ec4768220e10f1c3452`. Tests not run.


## 52. NPC behaviour persistence hardening (2026-11-15)

PopulationBehaviourRepository now tracks successful backup recovery and damaged-primary state. Saves force and semantically validate temporary schedule/patrol snapshots, rotate backups through a forced/validated .bak.tmp candidate and atomic promotion, and atomically archive damaged primaries before recovered writes. The recovery backup is revalidated before save and is never overwritten by damaged primary data.

A missing primary with an existing backup now requires load() recovery before saving. Added regression tests for exact corrupt-primary archive preservation and backup-only save refusal.

Commits: source `d6e7e2784a0ddc3ba8682b50d68cfb0705b756ec`; tests `ee246b56e0d9914fa530be0947d0beefca1f282d`. Tests not run.


## 51. NPC inventory persistence hardening (2026-11-15)

PopulationNpcInventoryRepository now tracks validated backup recovery and damaged-primary state. Save operations force and validate the new inventory snapshot, rotate backups through a forced/validated .bak.tmp candidate and atomic promotion, and atomically archive damaged primaries before recovered writes. The recovery backup is revalidated immediately before save and is never overwritten by the damaged primary.

A missing primary with an existing backup now requires loadAll() recovery before saving, preventing a fresh store instance from overwriting backup-only inventory history. Added tests for exact corrupt-primary archive preservation and backup-only save refusal.

Commits: source `7d7f284dbd716ce7a134fe948017e0f68c1a1424`; tests `57a6306c73219af5a8150f5fe954f9b9ad0654da`. Tests not run.


## 50. NPC life-state persistence hardening (2026-11-15)

PopulationNpcLifeRepository now tracks successful backup recovery and whether the primary was damaged. Save operations force and validate the new snapshot, rotate a validated primary through a forced/validated .bak.tmp candidate and atomic backup promotion, and atomically archive damaged primaries before promoting recovered state. The verified recovery backup is revalidated before save and is not overwritten by the damaged primary.

A missing primary with an existing backup now requires a successful loadAll recovery before save. Added tests for exact damaged-primary archive preservation and backup-only save refusal.

Commits: source `0e2c5d62f4ac226d9605694de005c1cc0ddff6da`; tests `df68782b35354ae1b4822f70a547d4baf99c48a6`, `fcbef1189e5d391d6a134614a492e98631ddc33e`. Tests not run.


## 49. Living Population identity persistence hardening (2026-11-15)

PopulationNpcRepository now tracks when its load operation recovered from a backup and whether the primary was damaged. Saves force and semantically validate the new temp snapshot, rotate a valid primary through a forced/validated .bak.tmp candidate and atomic backup promotion, and atomically archive a damaged regular primary before promoting recovered state. The verified backup is revalidated immediately before recovery save and is never overwritten by the damaged primary.

A missing primary with an existing backup now fails closed if save is attempted before loadAll() has validated recovery. This prevents a fresh, uninitialised repository instance from replacing backup-only identity history with partial data.

Added tests for exact damaged-primary archive preservation and backup-only save refusal.

Commits: source `9c412cc1f670c0a8279746c2bd5b705c88fa753c`, follow-up `707ed1a1cdca609e03f449a7abfc289dfbb70c72`; tests `9cd58a68d78139dbcef764c9aef3d2bda517c0d1`. Tests not run.


## 48. Atlas backup-only save guard (2026-11-15)

The shared Atlas persistence layer now refuses to save if the primary is missing while a backup exists and the caller has not first loaded and validated that backup. This prevents a newly constructed store that skipped its required load step from writing an empty or partial primary over a recoverable backup-only history. The guard is cleared only by a successful validated recovery load.

Added a regression test that creates a primary/backup pair, removes the primary, attempts to add through an uninitialised store, and verifies the backup remains byte-for-byte unchanged with no new primary created.

Commits: guard `3dedfbe7a72da4bf16ea75f75ab256d0b2a43a75`; test `31805d54edc2ff93d0126bf8ef80f77a7ad36d65`. Tests not run.


## 47. Atlas semantic persistence recovery (2026-11-15)

`AtlasYamlPersistence` now accepts a domain validator and uses it when loading primary/backup snapshots and before promoting replacement or backup candidates. This closes the gap where syntactically valid YAML containing malformed domain records could be returned as a successful load and block fallback to a valid backup.

`AtlasWaypointStore` now validates the entire waypoint map (including section shape, maximum count, coordinates, identity and duplicate waypoint keys) before accepting a primary or backup. `DiscoveryStore` similarly validates section shape, configured count, player UUIDs, timestamps and duplicate record keys before accepting a snapshot. Both stores validate their outgoing domain snapshots before persistence. A semantically corrupt primary can recover only from a semantically valid backup; the damaged primary is archived atomically on the next save, while the known-good backup remains intact.

Added integration tests for semantic corruption in both stores, backup recovery, subsequent save and exact damaged-byte archive preservation.

Commits: persistence `20f8167f48fd8962289af896e27fee93a31965a5`; waypoint `345237bfdb48f529197c380d2ef1634c90618ba2`, `f758251fc122391d00b0ae2fcb2a811522658bc4`; discovery `702dd744bc5f6e64981b3dc65d0500fb51a4bf16`, `ec10af50c3cd3a4425db7e1e0e860ffd06039b60`; tests `5050889a5d2824e1cc6ba738c63cd96a0c6c6e27`, `57360b4c59f84dda7518b262b96ffd6ed3aac847`. Tests not run.


## 46. Shop semantic recovery integration tests (2026-11-15)

Added end-to-end purchase and sale ledger tests that first create and advance a valid transaction, then replace the primary with syntactically valid YAML containing an invalid owner UUID. The ledgers must reject the primary semantically, recover the earlier valid backup, allow a valid follow-up state transition, and atomically archive the exact damaged primary bytes. This exercises the schema-validator callback through the real ledger constructors and persistence transitions, not only the generic persistence helper.

Test commit: `45bcdee149b219fd6f02371a5a33cebd9752ccc5`. Tests not run.


## 45. Shop order/sale ledger semantic recovery (2026-11-15)

`ShopLedgerPersistence` now accepts a schema validator and applies it to the primary, backup, temporary replacement, backup candidate and recovery backup immediately before commit. This closes the gap where syntactically valid YAML with an invalid ledger schema could be accepted as the primary or rotated over a known-good backup. If the primary is semantically invalid, recovery requires a semantically valid backup; otherwise the operation fails closed and both files remain untouched.

Shop saves now force the replacement and backup temporary files, validate candidates before atomic promotion, archive damaged primaries using atomic moves, and recheck storage paths after directory creation. Shop order and sale ledgers supply their own schema validators. Sale validation additionally enforces nonblank transaction IDs, positive amounts with at most two decimal places, unique in-range inventory slots, valid transfer quantities, and no unexpected root fields. Purchase ledgers also reject unexpected root fields.

Added regression coverage for semantic backup recovery, semantically invalid backup rejection, invalid replacement preservation, and exact damaged-primary archive bytes.

Commits: persistence `36b6ad2332db13d0799121974c1062904450501f`; order validator `942a19e53c4d9490623247c8a653f5cb5774ebeb`; sale validation `9474af54f36ab688ce894c4d2cd371fd17a5e4a1`, `c248edbe033c72bee1fa11f1e880aba279b4d41c`, `6968d912ab14d559a0ebbd8437488eae0f0fe260`; root validation `b606a1edc024cef1cf7c386e0678c4b7bffadfe4`, `bf3237e4aed22697d2ef9c7460b627c331fe23e3`; tests `b3646008c4a8782931c631b260dbcfb13ed2c402`, `f3e30b79e14b6726270573f62e5af164e762b4f6`. Tests not run.


## 44. Atlas discovery malformed-entry validation (2026-11-15)

`DiscoveryStore.load` previously continued past an entry whose YAML value was not a configuration section. That could silently discard malformed discovery history when a later save rewrote the file. The loader now fails closed with an explicit error and leaves the original file untouched.

Added a regression test for a scalar entry under the discovery root, verifying load rejection and exact source preservation.

Commits: source `c63f86fb620c90fdd332b26958efc125a6f2a382`; test `61b9bfb4a75399e363f459b8e4f8320b59749039`. Tests not run.


## 43. Atlas waypoint overflow safety (2026-11-15)

`AtlasWaypointStore.load` previously logged a warning and stopped after the first 100,000 records. A later save could then overwrite the original file with only the loaded subset, silently dropping the remaining waypoints. Loading now checks the section size up front and fails closed if it exceeds the configured limit. The source file is left untouched and the in-memory waypoint map is not partially populated.

Added a regression test using 100,001 entries that checks the exception, byte-for-byte source preservation, and absence of partial in-memory records.

Commits: source `f64c59d6e1a40dea04fabccc2a4da8ea386ae99c`; test `40e464f6e07b4474d3eb6f02bcbde1e8924dbd59`. Tests not run.


## 42. Marketplace ledger recovery archive hardening (2026-11-15)

Marketplace ledger startup now rechecks the primary, backup, normal temp, backup temp and restore temp paths after creating the storage directory. Backup recovery now atomically moves a damaged regular primary to a unique `.corrupt-UUID` archive before restoring the validated backup. The backup itself remains untouched, and recovery fails closed if atomic archival is unavailable. This replaces a plain copy that could leave an incomplete forensic archive.

The existing recovery regression test already checks that the archived damaged bytes match the original primary exactly.

Source commit: `e1e04c3219102f8bcacdbee172ec77a79d5a6792`. Tests not run.


## 41. Community store backup rotation hardening (2026-11-15)

`CommunityStore.rotateBackup` no longer writes directly over the recovery backup with `Files.copy`. It validates the current primary, copies it to a dedicated `.bak.tmp` file, forces the candidate, parses it back as YAML, and atomically promotes it to `.bak`. The temporary candidate is deleted in a finally block. The storage parent is rechecked after directory creation.

Added a regression test verifying that the current valid primary becomes the backup, the primary remains unchanged, and no backup temporary file remains.

Commits: source `d01c93c238d8bdace271ecef477957f2a702baeb`; test `7746ba0fed75306728e9602b761f7d40a0455df2`. Tests not run.


## 40. Tombstone backup-only record accounting (2026-11-15)

The tombstone creation limit now counts distinct record IDs across primary `.yml` and backup `.yml.bak` files. A primary and its backup count once; a backup-only record still counts toward the 2,000-record ceiling. This closes a gap where a store with many backup-only records could accept additional tombstones and later exceed the loader's unique-record limit.

Extracted the ID accounting into a package-private helper and added tests for primary/backup deduplication, backup-only records, and exclusion of temporary/corrupt archive files.

Commits: implementation `fa3573425c10d646fa5599aa5fb7af242b775142`, helper `f9da3c77d0648bfdc2c5ade6284a4c0882fb4e0c`, tests `e21e4cada4f0a7a56c47331f2b926fbbea61bd7b`. Tests not run.


## 39. Configuration backup source-race validation (2026-11-15)

The direct-file configuration backup path now opens with `NOFOLLOW_LINKS` and reads source attributes before and after the byte capture. It rejects a source that changes file type, size, modification time, or file identity (when the filesystem exposes a file key) during the read. This complements the existing capture-object overload, which validates the captured file identity and metadata before backing up the exact captured bytes.

Source commit: `16af6acb7c22c41b650203f3a2a3ad09c8ca97ad`. Tests not run.


## 50. No-follow durability-channel opens (2026-11-15)

Added `NOFOLLOW_LINKS` to the FileChannel opens used to force temporary snapshot/backup files in NativeEconomyProvider, PlayerProfileStore, ModerationStore, RewardTransactionLedger, SpawnVillageBlueprintStorage, DungeonRunStore, DungeonInstanceLeaseStore, DungeonInstanceReturnStore and EventDirectorStore. This complements the earlier no-follow temp creation/write operations and narrows the window where a swapped symbolic link could be followed during the durability step.

Commits: Economy `f92ec45a5ce03822e64e5e7430754cb8170a1d1c`; Profile `a60865552ac7c5dd50133287963264f83bb0df72`; Moderation `cfd69f0563313b5dd58d744ac24db7a40414c606`; Reward `843f6a57619c99ae82fa1602bb7fcae0f41b36c6`; Spawn Village `e88484369807aab8c24c16e814089a8d1a8cc58b`; Dungeon run `4dc98e01ab1dd80fc4f68952d1207b8512e65af7`; Dungeon lease `d0bf1e153e08db864190c21c1d91229dce26d5b1`; Dungeon return `65eeeb51c3dfc376237c5d97d5885dd2df5fdcb5`; Event Director `5fd6dffee0b5b33c828c9309a34be293073ae462`.

No build/test execution was performed.


## 49. No-follow temporary snapshot writes (2026-11-15)

Added `NOFOLLOW_LINKS` to final temporary-file write channels in NativeEconomyProvider, PlayerProfileStore, PropertyDataStore, CommunityStore and SpawnVillageBlueprintStorage. TombstoneService now serializes its YAML snapshot to a bounded byte array, rejects oversize output before opening the temp, writes through a no-follow FileChannel, forces once and reads the candidate back through the full record decoder before backup rotation or primary replacement.

Commits: Spawn Village `5a0953802c0b361d629e8585f604d5d6aff1f0dc`; Economy `29adc6b38e7f8bdbfa9b683127f3940325ea214e`; Profile `2081a128f38f24dc905138596a8d8d03bbd16f54`; Property `01b48d2bd1da465737324ba57a7cc5a78f74fd62`; Community `2cc3121cd8d7cbdd06b68fc6a55986c7a24a69e1`; Tombstone `d8451c7567a04a3cb902f6fc1a742d11ab969a59`, `64ba22dcd9a2d5d893c1d3ae7eae09ee3b4ed2cf`, `c3cc1522c85200ba8a3551f0c0489bb53b1ebcce`.

No build/test execution was performed.


## 48. Economy journal no-follow path hardening (2026-11-15)

`EconomyJournal` now rechecks the complete path after creating its parent directory and uses `NOFOLLOW_LINKS` when opening append and torn-tail truncation channels. This narrows the symlink race between path validation and file open. Added tests proving that symlinked parent directories and symlinked journal files are rejected without creating or modifying their external targets.

Commits: source `acf4fad62f0fb0a2149032e877c39df430acd3f7`; tests `cfb5e408cc6a464742dcc7589e1148148ce1d096`. Tests authored only; not executed.


## 47. Spawn Village backup-temp path test (2026-11-15)

Added a regression proving that a symlinked blueprint backup-temporary path is rejected before the primary file is created and without modifying the external symlink target.

Test commit: `865fa50a336611555ff32ffe5d99f05d479c3ef8`. Not executed.


## 46. Native economy unsafe backup-temp preflight test (2026-11-15)

Added a regression proving that a symlinked backup-temporary path is rejected during provider startup preflight, before a corrupt primary can be archived or restored. The test asserts that the corrupt primary and external symlink target remain byte-for-byte unchanged.

Test commit: `26eb573b4503e1a80c954d35467e9b29985da7ea`. Not executed.


## 45. Spawn Village non-directory ancestor test (2026-11-15)

Added a storage-path regression proving that a regular file used as an ancestor is rejected before the blueprint storage directory is created.

Test commit: `e204bab7ddb11452b702077f7e57a7a3a175d668`. Not executed.


## 44. Tombstone non-directory ancestor test (2026-11-15)

Added a path-safety regression proving that a regular file used as a parent component is rejected as a non-directory ancestor before a tombstone child directory can be created.

Test commit: `fd41416b7ce895396d77836db31e84c51e804845`. Not executed.


## 43. Event Director archive path guard (2026-11-15)

Corrupt-primary archival now accepts only an existing regular file or symbolic link. Directories and other non-regular objects are rejected; a symlink itself may be moved to the archive without following or modifying its target.

Source commit: `454e7f6ba6f6c0a74451658642f963820817e5ab`. No new test added.


## 42. Economy journal legacy opening-balance compatibility test (2026-11-15)

Added a regression test confirming that the first observed journal transition for an account may have a non-zero opening balance, because an earlier snapshot may predate the append-only journal. Subsequent transitions must still be contiguous. This protects upgrade compatibility without weakening gap detection within the journal history.

Test commit: `97fbaffade6e5783244d264124ef531b64f8968e`. Not executed.


## 41. Native economy fail-closed recovery tests (2026-11-15)

Added two integration tests:

- A corrupt primary with no backup must fail provider startup while leaving the original primary bytes untouched and creating no corrupt archive.
- When both primary and backup snapshots are invalid, startup must fail while leaving both files byte-for-byte unchanged and creating no archive.

These tests verify that corrupt-primary archival occurs only after a backup has been independently validated.

Commits: `0ca1c54a3c6c5f1860e87659bb84c882ba63fb6f`, `f8ef92982cb56bdf5ed675a145ec77525e5e0ee5`. Tests authored only; not executed.


## 40. Player profile candidate read-back validation (2026-11-15)

`PlayerProfileStore` now validates the complete temporary profile against the expected player UUID after writing/forcing it and before atomic primary replacement. This applies to both normal profile saves and profile imports. Invalid candidates are rejected before replacing the current primary; the previous primary/backup remain available.

Source commit: `8f20532dbd84e88d079280e9fcb7a89fa4622fd7`. No new test added in this follow-up.


## 39. Tombstone candidate read-back validation (2026-11-15)

Before backup rotation or primary replacement, a newly serialized tombstone temp file is now forced and read back through the complete tombstone decoder. This validates YAML, schema, serialized item contents and the filename/record-ID relationship. Invalid candidates are deleted and rejected before durable records are changed.

Source commit: `0eba75696633dc4eba82969c120a90ad20bcf1dc`. No new test added in this follow-up.


## 38. Event Director corrupt-primary preservation (2026-11-15)

When `EventDirectorStore` has loaded state from a validated backup because the primary is corrupt, the next save now atomically moves the damaged regular primary to a unique `.corrupt-UUID` archive before promoting the recovered state. The verified backup remains untouched. If atomic archival is unavailable, the save fails closed.

Added an assertion to the invalid-primary recovery test that the damaged primary archive exists after the recovered state is saved.

Commits: source `87a37422bff54b04abc71c079b498d2db3e91f64`; test `05611599c69aaff6cd8025e14447e0a23236a176`. Tests authored only; not executed.


## 37. Tombstone corrupt-archive storage accounting (2026-11-15)

Tombstone storage enumeration now includes unique `.yml.corrupt-UUID` archives in total byte and file-count limits. Repeated recovery archives can no longer bypass the configured storage ceiling. The file-count allowance now accounts for primary, backup, temp, backup-temp and archived files per record.

Source commit: `b3089c77aac1b952f5a564d6bf67eb99c2db516e`. No new test added in this step.


## 36. Tombstone missing-primary recovery correction (2026-11-15)

The tombstone save path now distinguishes a missing primary from a corrupt existing primary when a verified backup is available. A corrupt existing primary is atomically archived before replacement; a missing primary is recreated directly from the validated backup-backed record without attempting to move a nonexistent path.

Source commit: `ef349b3d5e4a33d3f9257b01fced47d88a644163`. No new test was added in this follow-up.


## 35. Spawn Village blueprint metadata validation (2026-11-15)

The validated blueprint loader now rejects a non-integer `latest-version` and rejects non-empty version history when no valid latest-version index exists. This prevents malformed metadata from being interpreted as version zero/empty data and then saved over the original file. Added tests for both invalid cases; each asserts the primary remains present after fail-closed loading.

Commits: source `db847fa623f4ceb418d361de97f8562d278be92b`; tests `8225c1d26391f0c6e1c7b404020aa4ebc7714e8f`. Tests authored only; not run.


## 34. Native economy backup candidate validation (2026-11-15)

Backup rotation now forces the backup temporary file, validates its path and size, parses it as YAML, validates every stored balance, and only then atomically promotes it to the backup. The temporary backup is removed in a finally block on both success and failure. Startup now validates the primary, backup, snapshot temporary and backup temporary paths before any recovery operation, preventing an unsafe temp path from being discovered only after a corrupt primary has already been archived.

Commits: `79fd4f04281c4561fa574685c1d2fac1d508a4cc`, `17600ec43060678248e6113523eda462b8f74adb`, `80c21c8b253bb255a8c3ccba01c6731823905389`. No new tests were added in this follow-up; verification remains pending.


## 33. Native economy damaged-primary preservation (2026-11-15)

Native economy recovery now verifies the backup snapshot (including YAML and balance validation) before moving a corrupt primary to a unique `.corrupt-UUID` archive. If no verified backup exists, the original primary is left in place and startup fails closed. Runtime snapshot writes apply the same rule: a corrupt primary is only archived when a verified backup exists, and the backup remains untouched. This avoids unbounded copying of oversized corrupt files and prevents a failed recovery from silently discarding the only primary copy.

Before atomic promotion, newly serialized snapshot candidates are forced, checked against the size/path limits, parsed back as YAML and balance-validated. Added an integration-test assertion that a damaged primary is archived during verified backup recovery.

Commits: source `befcf907178468cf1cb1f10d47507dfc7d25afcc`, follow-up `667f9fa41d8c619e30728afe0bb4fc073ddc56b6`; test `339e049ad8c38a07049670eb57583f843d705e7a`. Tests authored only; not executed.


## 32. Property and profile store backup durability (2026-11-15)

### PropertyDataStore

Damaged regular primary snapshots are now moved atomically to unique `.corrupt-UUID` archives rather than copied. Replacement YAML is parsed and validated from the forced temporary file before atomic promotion, and the parent path is rechecked after directory creation. The existing recovery test now asserts that the archived damaged bytes are preserved exactly.

Commits: source `04b181acffe27cb93dee57d1a16d1cd38ba2d650`; test `79d6243d87f5492d67931e7680129d8b733f75e8`.

### PlayerProfileStore

Profile backup rotation now uses a dedicated `.yml.bak.tmp` candidate for normal saves and imports. The candidate is forced, validated against the expected player UUID, and atomically promoted to the backup. Corrupt regular primaries are archived using a unique UUID name and atomic move before a recovered profile is written. The backup temp path is included in safety checks during load, save and import.

Commits: source `dcf330fcbd3016de28b3738ddab266cb3d32fd0b`; import backup update `52d380d7bd7b0d26ae01937b75c2056fdee00874`.

Existing tests remain unexecuted due GitHub runner allocation failure.


## 31. Dungeon persistence corrupt-primary archival (2026-11-15)

Added atomic archival of damaged primary files before backup-based recovery writes in three durable dungeon stores:

- `DungeonRunStore`: when save is repairing a corrupt regular primary from a validated backup, the damaged primary is moved to a unique `.corrupt-UUID` archive before the new run snapshot is promoted.
- `DungeonInstanceLeaseStore`: save can now repair a corrupt primary from a validated backup instead of failing after load has already returned the backup; the damaged primary is archived first.
- `DungeonInstanceReturnStore`: backup-based primary repair now archives the damaged primary before copying/validating/promoting the backup.

In all three cases, the verified backup remains untouched. Atomic archival failure aborts recovery rather than falling back to a non-atomic overwrite. Added archive assertions to the existing backup recovery tests.

Commits: Run source `276867e0661a2d3fb2fde813313b20b10f07cfb5`, test `fc734df2c854a95e0ae54b76c9fb9c63e05f08b9`; Lease source `fefe030a49b1b7d1e2827f22cca54104960dd3cd`, test `7f053dd1b842597f3584bc68eceef77f0234b483`; Return-point source `323991c5431dc76fb261012d151bf90090073880`, test `bd47acb148768fba3442f2a4e99c8936a0feafad`.

Tests authored only; not executed due GitHub runner allocation failure.


## 30. Community and moderation corrupt-primary preservation (2026-11-15)

`CommunityStore` and `ModerationStore` now atomically move a corrupt regular primary to a unique `.corrupt-UUID` archive before restoring the validated backup. If the primary is a symbolic link, the link itself is moved to the archive; the link target is never opened or modified. If atomic preservation is unavailable, recovery fails closed and the backup remains untouched.

Added regression assertions that corrupt primary archives are created during backup recovery, plus a ModerationStore test proving that a symlinked primary can be recovered from a valid backup without touching its external target.

Commits: Community source `4b9b8561f7fb82e078f55be5f1aa30b1453438cc`, test `e335b4a4ba67d05a44b5e6e1975bc90421697f76`, symlink-safe archive `f597c6632b97eccceb789087ed7031554b8c5e2c`; Moderation source `3234c5e07339b18a75e9f455c676df0877515613`, symlink-safe archive `12e596ab80412f2dbadac09f5e5bc9fcff0bc336`, tests `4b275715ef10b8b6ab2779fa3daa93dac9ed9a24`, `068d4e1de286cbc64e74fb381e68b8809cce6da0`.

Tests authored only; not executed due runner allocation failure.


## 29. Tombstone damaged-primary archival (2026-11-15)

Tombstone save now validates the existing primary using the full record decoder and filename/ID identity check before rotating it. If the primary is invalid but the backup is valid, the primary is moved atomically to a unique `.corrupt-UUID` archive before the new primary is promoted. The verified backup is not overwritten in this recovery path. If atomic archival is unavailable, the save fails closed and leaves the backup untouched.

Source commit: `a84b4dde56ba4cf1fe5bb8d58e090a9e66205cbb`. No new test was added in this step; the source remains unverified until CI can start.


## 28. Tombstone backup rotation durability (2026-11-15)

Tombstone save previously copied a valid primary directly over the backup file. It now copies the primary to a dedicated `.yml.bak.tmp`, forces the candidate, validates its decoded tombstone identity/content, and atomically promotes it to `.yml.bak`. The backup temporary path is checked for symlinks/non-regular files and included in aggregate storage accounting. When the primary is corrupt, replacement now requires the backup to decode and match the record filename; a merely regular but corrupt backup is not accepted.

Source commit: `0c04d7da0e3a9c7ec6780bfda11c5473e1083461`. No new tests were added in this step; existing tombstone storage path tests remain unexecuted.


## 27. Reward ledger damaged-primary preservation (2026-11-15)

When `RewardTransactionLedger` has a corrupt regular primary and a verified backup, the next successful persistence now atomically moves the damaged primary to a unique `.corrupt-UUID` archive before promoting the new snapshot. This avoids overwriting the only copy of the damaged primary and avoids making an unbounded duplicate of an oversized corrupt file. If atomic preservation is unavailable, persistence fails closed and the verified backup remains untouched.

Extended the existing backup-recovery test to assert that the damaged primary archive is present after recovery.

Commits: source `3ff8bb887cfa4653dd9edb72b25978cff4c8b89a`; test `e5367c762512f913314a806d68873bcdb67272e6`. Test authored only; not executed.


## 26. Moderation and reward ledger atomic persistence (2026-11-15)

### ModerationStore

Removed non-atomic fallbacks from primary save and backup restore. The current primary is validated before backup rotation; the backup is copied to a dedicated .bak.tmp, forced, validated, and atomically promoted. Primary and restore candidates are forced and validated before atomic replacement. Path checks include the backup temporary file and are repeated after directory creation. Added a test that a symlinked backup-temp path is rejected without modifying its external target.

Commits: source `dcaf8ad12db009d9758345816b8238adcf97d255`, `8f11465a438020c63de4bac1629142e9fadf2ab0`; test `03b2fb946a8f101b1d72e726b1d7545575330d4a`.

### RewardTransactionLedger

Removed the non-atomic primary replacement fallback. The candidate ledger is now forced and parsed before promotion; a valid primary is copied to a separate backup temp, forced, validated, and atomically promoted. Backup-temp path safety is checked during load and save. Added a regression test for symlinked backup-temp rejection and external target preservation.

Commits: source `93fbfb9c190aeb505ccfad38c8db558f9a244e6e`; test `f6572ef9a7b3cfca49a890d81539c4d38df5848c`.

Tests authored only; not executed due GitHub runner allocation failure.


## 25. Atlas YAML persistence durability hardening (2026-11-15)

`AtlasYamlPersistence` previously fell back to a non-atomic replacement when the filesystem did not support `ATOMIC_MOVE`. It now fails closed instead. Snapshot temporary files are forced before validation and promotion; backup temporary files are forced before atomic rotation. The parent path is rechecked after directory creation. A damaged primary recovered from backup is archived with a unique name using an atomic move rather than copied, avoiding an unbounded duplicate of a potentially oversized corrupt file. Atomic replacement of a symlinked primary replaces the link itself and does not follow it; symlinked backups and temp files remain rejected.

Existing Atlas persistence tests already cover symlinked primary recovery, symlinked backup rejection, symlinked parent directories, missing-primary backup recovery, corrupt-primary backup recovery, backup preservation, and oversized primary recovery. No new tests were added in this batch; existing tests remain unexecuted due GitHub runner allocation failure.

Commits: `5848ff411b570f4bea766123677de722ab42f72f`, `c37aa46f295b86f0c224b91605ed4d90400a0ac4`.


## 24. Spawn Village blueprint persistence and backup recovery (2026-11-15)

Added `SpawnVillageBlueprintStorage` and routed the service's load, save, backup and restore operations through it. The storage layer now:

- Rejects symbolic links and non-directory ancestors before creating storage paths; rejects non-regular primary, backup and temporary files.
- Bounds YAML files to 16 MiB and validates the latest version and block rows before accepting a document.
- Loads the verified backup when the primary is missing or invalid, preserving the damaged primary under a unique recovery filename before restoration.
- Fails closed when primary and backup are both invalid rather than silently returning an empty configuration.
- Forces temporary writes and requires atomic replacement; it no longer falls back to a non-atomic move.
- Validates the current primary before rotating it into the backup, preventing a corrupt primary from overwriting the last known-good backup.
- Preserves the current primary under a unique pre-restore name when an owner explicitly restores a backup.

The service now loads/reconciles the blueprint before creating a new backup in save/generate/backup flows. This allows a missing primary to recover from a valid backup and prevents an invalid primary from replacing that backup.

Added tests for empty/missing storage, validated save/load, corrupt-primary backup recovery, backup preservation, both-invalid fail-closed behaviour, explicit restore preservation and symlinked ancestors.

Commits: storage helper `173d00c7726b2af276d29238ffee0ac9f258bce7`; service integration `9103138120b73fc83e9b0c560d63fa19bf378e01`; preserve behavior `2984363d71c20f50d6685e70caaf17fa4aa40693`; backup order `f1e35df5e479c600443f19960eb691d93146db90`; error handling `d886b1bb874a5f604846d009c3e03048c168d144`; import cleanup `2f008a4b6383be47b6295bc0d818e5d58cac0bcd`; tests `5913bec4f517a4c0605812fbb75450fc84fd523a`.

Tests authored only; not executed because GitHub Actions jobs fail before runner assignment.


## 23. Tombstone storage path ancestor validation (2026-11-15)

Added `TombstoneStoragePaths` and applied it to tombstone loading, record reads and saves. The helper rejects symbolic links anywhere in the normalized directory ancestry, non-directory path components, symlinked record/backup/temp paths, and existing non-regular files. Directory ancestry is checked before and after directory creation so a symlinked plugin-data ancestor is rejected before creating the tombstone child directory.

Added path tests for safe missing directories, symlinked directory ancestors, symlinked record ancestors/files and directory paths where a regular record file is expected.

Commits: helper `61bc9756fce7bb2e341c0272f191ed5aeebf6299`; service integration `87200d40a7819ea468d9ac48639022b6f39b916a`; tests `f090cb2c83f67e48fb07153efac041083a37f0fb`. Tests authored only; not executed.


## 22. Native economy storage ancestor validation (2026-11-15)

The provider previously checked whether the final economy directory or file path itself was a symbolic link, but did not reject a symbolic link in an ancestor directory. It now validates the complete normalized directory ancestry before creating the economy directory, repeats the check after creation, and validates parent directories for snapshot, backup and temporary paths. Snapshot checks use no-follow regular-file validation.

Added a regression test that supplies an economy directory beneath a symbolic-link parent and confirms startup rejects the path before creating the child directory in the link target.

Source commit: `cc679565f93fbc1fd15f939a470d01e2395c9d73`. Test commit: `07a220b2ad14b51a0e69d2a90093f716148851a4`. Test authored only; not executed.


## 21. Economy journal append-time chain enforcement (2026-11-15)

The journal now maintains the latest durable balance for each account. Before appending a new record, it verifies that each account's `balanceBefore` equals the latest journaled `balanceAfter`; a non-contiguous transition is rejected before any journal bytes are written. Atomic transfer records validate every participating account. During startup, the complete loaded history is checked for continuity before an incomplete final line is repaired, ensuring malformed history cannot be silently truncated past.

Added regression tests for append-time rejection with byte-for-byte file preservation and recovery failure for individually checksummed but non-contiguous records.

Source commit: `e6bbe55a42f356b2814080c7ff2f3b8c59474a43`. Test commit: `d72e6fcaf594a4e9b603e9206095a4089b8503bf`. Tests authored only; no build/test execution due GitHub runner assignment failure.


## 20. Economy transition-chain and concurrent mutation verification groundwork (2026-11-15)

Added `EconomyJournalReconciliation.validateTransitionChain`. Before applying or skipping any journal entry during startup, the provider now validates that each account's next `balanceBefore` equals its previous journaled `balanceAfter`. Transfer entries validate every participant account. This detects non-contiguous histories that could otherwise be hidden by a snapshot containing matching transaction metadata and a matching final balance.

Added tests for rejecting two different transactions that both claim the same before-balance, and accepting a contiguous single-account/atomic-transfer sequence. Added a 16-worker concurrent-deposit integration test that verifies all transactions apply, the final balance and journal count are correct, and a newly constructed provider recovers the same state.

Commits: helper `d8234b96af549ef63dac888a92e2d6ec40a38066`; provider integration `50a4eab08260476082324faa482e3a8ccaaf02c2`; reconciliation tests `bec7acb3943cfde08faf8134f88ab992a3cd1e4f`; concurrency tests `965e93c6f6fc318e9d83d63aac62273a93b00681`, `e26aa21f9d3f92eff4c282b89745f5f9cd40b4d4`.

All new tests remain unexecuted because GitHub Actions jobs fail before runner assignment. No live economy data was accessed or changed.


## 19. Native economy provider recovery integration coverage (2026-11-15)

Added a package-private constructor accepting an isolated storage directory so provider startup/recovery can be tested without using the plugin's live data folder. The public constructor continues to use the plugin's configured economy directory.

Added MockBukkit integration tests covering:

- Replaying a durable journal transaction into a missing snapshot and persisting the recovered balance.
- Rejecting a snapshot whose balance field conflicts with a transaction already recorded in the snapshot metadata and append-only journal.
- Restoring the verified backup after primary snapshot corruption, then replaying the missing journal tail to recover the latest balance.

Source commit: `3beb30be5e2d4f0ae43f22e2ef01d3d33429f869`. Test commit: `df3739e0d617f5d287d07a19e565bd945c0a6631`. These tests are authored only; no build/test execution has been possible because the GitHub runner is not assigned to the jobs.


## 18. Repeating task early-cancellation cleanup (2026-11-15)

Extended the module task lifecycle fix beyond one-shot tasks. `ModuleContext` now maps returned `BukkitTask` handles to their cleanup registrations and provides `cancelTask(BukkitTask)`. Early cancellation immediately releases the corresponding resource handle; repeating-task failure isolation uses the same path. A post-registration failure-gate check handles a short-delay task that fails before its cleanup registration is installed.

Spawn Village blueprint apply jobs and Survival medical-station treatments now use `moduleContext.cancelTask` when they complete or are cancelled. MockBukkit regression tests cover manual repeating-task cancellation and automatic cleanup after a repeating task fails.

Audit update commit: `e58c41e1c9e9850d68aa79d2a10a44146a4a20e4`. Tests authored only; no build/test execution due GitHub runner allocation failure.


## 17. Module-owned service scheduler repairs (2026-11-15)

A targeted source scan found direct Bukkit scheduler calls in five services owned by registered modules. The callbacks have been moved to each service's injected `ModuleContext`:

- Dungeon Challenge: deferred instance-return cleanup after respawn.
- Marketplace: player-join recovery.
- Community: asynchronous chat moderation, guild/party chat, mail and report callbacks.
- Quests: dialogue expiry and asynchronous dialogue responses.
- Spawn Village: first-join routing, blueprint apply ticks and block-edit recording.

The source and module-constructor commits are recorded in `docs/V1_MODULE_DEPENDENCY_TASK_OWNERSHIP_REVIEW_2026-11-15.md`, audit commit `5a3e59ccda89ef166cc21f3e307daaf200764ecb`.

The remaining direct scheduler calls observed in the targeted review are in explicitly self-managed lifecycle services (UIService, TeleportCountdownService, RuntimeHealthMonitor, AdaptivePerformanceService and PlayerQualityOfLife), each with a shutdown/close/cancel path. This is not a complete search of all 446 Java files. No build/test execution has occurred because GitHub Actions jobs are failing before runner assignment.


## 16. Module audit and CI runner status (2026-11-15)

The module audit now includes a scheduler-call-site scan across all 38 registered module entry classes. Every scheduler call found in those entry classes uses the owning `ModuleContext`; no direct Bukkit scheduler call was found there. The previously identified `PlayerTradeService` bypass was in a service class and has been corrected. This is not a full scan of all 446 Java source files; service/helper classes outside module entry classes remain to be checked. The cross-module lookup review found optional integrations guarded or fail-closed and did not identify a new mandatory dependency edge. Audit commit: `4fc5723e8fde23254519d79acddac38bb3d3a881`.

Recent GitHub Actions Gradle and project-index runs terminate before any job step begins. The jobs report `runner_id: 0`, empty step lists and no downloadable logs. This indicates the workflow runner did not start; it does not tell us whether the source compiles or tests pass. Build/test verification remains outstanding. Example runs: [Gradle](https://github.com/platinumsoundz/PlatinumBridge/actions/runs/43666710100), [project index](https://github.com/platinumsoundz/PlatinumBridge/actions/runs/43666710181).


## 15. Module one-shot task cleanup lifecycle (2026-11-15)

A source review found that `ModuleContext.runTaskLater` added every delayed task's cancellation handle to the module resource deque, but never removed it after the task completed. A long-lived module scheduling frequent one-shot work could therefore retain completed Bukkit task handles until shutdown.

The method now registers a cleanup handle, removes it in a `finally` path after execution (including task failure or a shutdown-suppressed callback), and rechecks completion after handle registration to cover a zero-delay scheduling race. Pending tasks remain tracked and are cancelled during context shutdown.

Added MockBukkit tests for successful execution, exception execution and pending-task cancellation during shutdown.

- Source commit: `fd62db8ab66b9931ecdc8bc546754b995829543d`.
- Test commits: `044dfff37e0b8991da94d569211bb40f6d518a70`, `4e9d7bcdd868a03231691806f7c53233d4871fe6`.
- Tests authored only; not executed. No build or runtime test was performed.


## 14. Reliability batch — tombstone capacity and economy reconciliation (2026-11-15)

### Tombstone inventory-fit simulation

Extracted the pre-claim inventory capacity calculation from `TombstoneService` into package-private `TombstoneInventoryCapacity`. The service delegates to the helper using only player storage contents. Tests cover partial stack filling, use of empty slots, unlike items, multiple incoming stacks considered together, insufficient space, invalid entries and the guarantee that simulation does not mutate existing inventory or incoming stacks.

Commits: `10bdea1fb3cda7c64c6377347c5dd231e6e016cb`, `19738899a85818606906c4dfa8a6f19e51a17b61`, `b59098836e9cd8e15b15719131759ff109ce0018`, `00fd21fafb2b63a2fb8afc24c9c997618c083437`.

### Native economy serialization

Made `balance`, `hasProcessedTransaction` and `transact` synchronized on the provider instance, matching the existing synchronization boundary used by transfers. This prevents concurrent single-account transactions from reading the same before-balance and appending conflicting sequential journal transitions. Added a reflection contract test to prevent accidental removal of the synchronization modifiers.

Commits: `cb76d107fda9129b91a7a7f80aaebdd00a23b582`, `abafcb4bef5f4475cb75e5d238a348bb13398241`.

### Final snapshot/journal balance verification

Added `EconomyJournalReconciliation` to derive the last journaled balance for each touched account and compare it with the persisted snapshot after journal replay. Startup now fails closed if transaction metadata is present but the actual stored balance is stale or inconsistent. Added tests for repeated account transitions, multi-account transfers, missing/stale balances and empty journals.

Commits: `9ed12aece0bae45807a97ad12d677bfca4f44cd5`, `599d05f2973e7f2d47a91c719f3048dd631acbe3`, `773b4221a0aaedccd0665e2fb04b67b804da504b`.

All tests are authored but unexecuted. No build, live economy data, MineKeep operation or deployment was performed. Provider-level restart/failure-injection tests and full tombstone service integration remain outstanding.
# PlatinumBridge — Consolidated V1 Reliability and Overnight Handover Snapshot

**Snapshot date:** 2026-11-15  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Authoritative development branch:** `feature/standalone-core`  
**Source merge baseline:** `807329afc82a640aad16f29045f2f2d519f61917`  
**Documentation consolidation checkpoint before final snapshot refresh:** `9df0eb6a17087ce3009e446c04fe3d394b3effe5`  
**Status:** Reliability repairs merged; build and test verification outstanding; overnight source-work preparation updated.

## 1. Current source baseline

The reliability repair batch was merged into `feature/standalone-core` through PR #12. The merge commit is `807329afc82a640aad16f29045f2f2d519f61917`.

The merged batch changed 13 files and includes:

- Tombstone access rules fail closed for missing/zero creation timestamps.
- Tombstone loading validates backup recovery when the primary is missing, oversized, unreadable or semantically invalid.
- Malformed tombstone item rows and invalid pending-claim state are rejected rather than silently discarded.
- Native economy snapshots have a 64 MiB limit, symbolic-link/path checks, forced temporary writes and fail-closed atomic replacement.
- Community, Adventure, Mob Profile, Vehicle and Player Profile follow-up tasks are owned by their module contexts.
- Mob nameplate refresh work is coalesced per entity.
- Diagnostic report writes use symlink checks, forced temporary writes and atomic replacement; runtime reports refresh periodically.
- Focused regression tests were added for zero timestamps and native economy snapshot storage safeguards.

**Important:** These changes are merged source, not proven runtime behaviour. The tests authored in this batch have not been confirmed as executed successfully.

## 2. Owner and operating decisions

- Preserve the existing owner-discovery behaviour: the first logged-in/saved player may become the owner under the current discovery process.
- The owner can later set or change the explicit owner UUID in configuration.
- Do not change owner selection, tester-mode defaults, permissions or owner bootstrap as part of this reliability batch.
- Do not create extra development branches. Work directly on `feature/standalone-core`.
- Keep `master` as the legacy/reference branch; do not develop there.
- Continue with incremental Platinum Core V1 reliability work. Keep larger V2 implementation deferred unless a current approved plan explicitly brings it into scope.
- No live MineKeep/server configuration, world, player data, inventories, economy balances or installed plugins may be changed without explicit approval.
- Do not deploy, publish, release or install a JAR without explicit approval.

## 3. Verification status

GitHub Actions attempted the following workflows on merge commit `807329afc82a640aad16f29045f2f2d519f61917`:

- Platinum Core V1 build and tests — failed.
- Project navigation index — failed.

The observed runs are `43659212100` (Platinum Core V1 build/tests) and `43659212187` (project navigation index). GitHub exposes a failed job for each but no job steps or logs. These results do not establish a Java compilation or test failure unless Gradle actually ran. They also do not establish a successful build. The exact build/test result remains **UNVERIFIED**. The project index should be regenerated and checked after this documentation consolidation; the failed index workflow is not evidence that the refreshed index is current.

The next verification step is to inspect the workflow run details/logs and, when the Owner authorises the build gate, run:

```bash
clear
git fetch origin
git checkout feature/standalone-core
git pull --ff-only origin feature/standalone-core
bash ./gradlew --no-daemon clean test build --console=plain
```

Do not copy a new JAR to MineKeep or install it until the build result and a separate disposable-server acceptance plan are reviewed.

## 4. Remaining V1 reliability work

Priority order:

1. Add service/storage/claim-level tombstone tests: primary and backup recovery, malformed data, save interruption, restart and interrupted claims.
2. Add native economy provider integration tests: snapshot restore, journal replay, duplicate transaction behaviour, corrupt/oversized snapshot handling and backup recovery.
3. Review economy journal growth and design a safe checkpoint/compaction protocol. Do not truncate or rotate the journal without a tested recovery protocol.
4. Complete the module dependency and task-ownership inventory across all registered modules; distinguish required from optional dependencies.
5. Review persistence consistency across Community, Property, Marketplace, Shop and Trade.
6. Expand command, menu and cross-system transaction tests.
7. Continue the remaining system-by-system source audit, prioritising Survival, Population, Adventure, Quests, Combat, Spawn Village, Vehicles, HUD, Feedback and Starter Kit.
8. Simplify large classes gradually through behaviour-preserving extractions.
9. Reconcile plugin release metadata and review the deprecated sleep API only after confirming the supported Paper replacement.

Keep Tombstones, Trade, Vehicles, Player Vitality and other previously gated features disabled until their own build and acceptance gates pass. Do not turn a successful startup into a feature-readiness claim.

## 5. Overnight autonomous source-work protocol

The overnight session should:

- Start from the latest fetched `feature/standalone-core` head and confirm the working tree/branch before editing.
- Read this snapshot, `AGENTS.md`, `docs/ACTIVE_WORK.md`, `docs/OVERNIGHT_BUILD_ROADMAP_2026-11-14.md` and `docs/RELEASE_READINESS.md`.
- Work through ready, approved, dependency-ordered V1 reliability batches without routine mini-reports.
- Make small, coherent commits directly on `feature/standalone-core`; never create a branch per task.
- Keep an internal session ledger with start/end SHAs, changed files, findings, tests authored, tests actually run, blockers and next actions.
- Update the relevant specification, backlog, active-work handover and this snapshot at meaningful checkpoints.
- Continue independent safe work if one item is blocked by an unresolved decision.
- Stop before destructive changes, schema/data migrations, owner-policy changes, paid services, external infrastructure, live-server operations, deployment, release or any other unapproved action.
- Do not claim tests were executed unless they were actually run. Do not claim build/runtime/feature verification without the corresponding evidence.
- Finish with one consolidated report rather than a stream of per-batch updates.

The current overnight permission includes source, test and documentation work plus a clean Java 25 Gradle build/test attempt when a usable runner is available. Live MineKeep changes, JAR installation, deployment, release and player-data changes remain prohibited without separate approval.

## 6. Documentation refresh completed

The current authoritative handover documents were refreshed to point at this snapshot and the merged source baseline: `README.md`, `AGENTS.md`, `ROADMAP.md`, `docs/ACTIVE_WORK.md`, `docs/START_HERE.md`, `docs/RELEASE_READINESS.md`, `docs/OVERNIGHT_BUILD_ROADMAP_2026-11-14.md`, `docs/DEVELOPMENT_OPERATING_SYSTEM.md`, `docs/DECISION_REGISTER.md`, `docs/IMPLEMENTATION_BACKLOG.md`, and the tombstone source audit. The older autonomous workflow and temporary repair progress note are explicitly marked as superseded. The repository contains many dated historical batch/specification documents; those are intentionally preserved rather than rewritten as if they described today's state.

The generated project navigation index remains pending a successful regeneration/check. Do not claim it is current until the index workflow or the repository-native index command succeeds.

## 7. Historical documentation policy

Historical batch reports and dated audits are retained for traceability. They are not all rewritten to match the current state. When an older document conflicts with this snapshot, the current source, this snapshot, `docs/ACTIVE_WORK.md` and `docs/RELEASE_READINESS.md` take precedence. Update the current authoritative documents and any directly affected feature specification; do not mass-edit historical evidence in a way that changes what was true at the time.

## 8. Exact resume instruction

“Continue PlatinumBridge overnight autonomous source work from the latest `feature/standalone-core` commit and the 2026-11-15 snapshot. Stay on that one branch, work through every ready V1 reliability task in order without mini-reports, commit coherent checkpoints, update the active documentation, do not run builds or deploy unless I reopen those gates, and give me one consolidated report.”


## 9. Autonomous source session checkpoint — 2026-11-15

- Session start head: `56d84914ecdc23aac17c4e11003b62ddd4f474d1`.
- Latest recorded checkpoint at this update: `8d9d0e7d41e0e58d919cc9703eac9a8e3fc5db7b`.
- Source/test commits:
  - `c9f95b2de85047939f76b0eb9139e96acb2069c9` — added tombstone access regression coverage for extreme clock values and indefinite public access after the protection window.
  - `255a023b9441a9379d9f1cd6ac56fa9a157f7fe7` — added economy journal recovery tests for identical duplicate replay and conflicting transaction-ID reuse.
- Documentation checkpoint:
  - `8d9d0e7d41e0e58d919cc9703eac9a8e3fc5db7b` — updated active-work handover.
- Tests were authored, not executed. No Gradle, CI, JAR, Paper runtime, MineKeep, deployment, release or live-data operation was performed.
- The service-level tombstone storage/claim/restart harness remains outstanding. These focused policy/journal tests do not close Batch 1.2.
- Next source priorities remain tombstone storage/claim failure coverage, native economy provider recovery, safe journal checkpoint/compaction design, then module/persistence audits.


## 10. Economy journal corruption-preservation regression — 2026-11-15

Added `completeCorruptionPreventsTornTailRepairAndPreservesOriginalBytes` to `EconomyJournalTest`. It constructs a journal containing a checksum-corrupt complete record followed by an incomplete tail, asserts recovery fails closed, and asserts the original bytes remain unchanged. This protects the rule that tail repair is not allowed to mutate a journal after earlier complete corruption has been detected.

- Commit: `4fe581065dd05b6a96754625b6e5cdfbfd4fde60`.
- Test authored only; not executed.
- No production economy data or journal was accessed or modified.
- Native provider integration/restart tests and safe compaction remain outstanding.


## 11. Economy journal strict text decoding — 2026-11-15

The journal previously used Java's default UTF-8 string constructor for Base64-decoded transaction IDs and transfer-change payloads. That decoder replaces malformed byte sequences. The journal now uses a strict UTF-8 decoder configured to report malformed/unmappable input and rejects it as invalid journal data.

- Source commit: `9c840f6fa754f0ea1c7e4a50bb3da1e8c9ec287d`.
- Regression test commit: `05e85a8711b184638d1e6e01e879f0eaa63d6e05`.
- Test constructs a checksum-valid record containing malformed UTF-8, expects recovery to fail closed, and confirms the file remains byte-for-byte unchanged.
- Tests were authored only; no build or test execution was performed.
- This hardening does not alter journal format, transaction semantics, replay rules or compaction. Safe checkpoint/compaction remains a separate design task.


## 12. Safe economy journal checkpoint/compaction design

Added [V1 Economy Journal Checkpoint and Compaction Design](V1_ECONOMY_JOURNAL_CHECKPOINT_COMPACTION_DESIGN_2026-11-15.md), commit `7c832671d7bd4ba27ec2cba0e5273c14608325ee`.

The design documents why the existing journal must not be truncated or rotated: it is the recovery source, duplicate-transaction guard and receipt history. It proposes a future generation/sequence format, checkpoint manifest with digests, preserved idempotency index, crash-safe publication order, recovery matrix and required copy-only tests.

**No compaction implementation was added.** The current 64 MiB fail-closed guard remains in force. No balances, live data, journal files or production configuration were touched.


## 13. Focused module dependency/task ownership review

Added `docs/V1_MODULE_DEPENDENCY_TASK_OWNERSHIP_REVIEW_2026-11-15.md`, commit `614374a9079f3efac66542b12a1d52d8ce8c29ce`.

The completed declaration crosswalk records required-module dependencies for all 38 modules registered in `Platinum.java` and confirms context-owned scheduled work in Profiles, Survival, Community, Adventure, Population, Mob Profiles, Shop, Marketplace and Vehicles. It identified one direct scheduler bypass in Trade's bounded escrow-cancellation retry. `PlayerTradeService` now receives its owning `ModuleContext` and routes the retry through `runTaskLater`.

- Source commits: `e0f6bf466da52b814d96e44182c9cec06ba24715`, `01b63f11403b46392693df529ec6269d17118290`.
- Trade remains default-off and blocked behind its existing acceptance gate.
- The declared dependency inventory is complete for all registered modules; runtime service-access cross-checking and a repository-wide scheduler scan remain open.
- No build/test execution or runtime verification was performed.


### Dependency inventory completion note

The module review was expanded to cover all 38 modules registered by the current bootstrap. Updated audit commit: `f975b203dd7249040a0ec0af454295d0dad84de0`. This completes the declared dependency table, but does not yet prove that every direct service lookup is declared correctly or that no other scheduler bypass exists.


## 13. Reward transaction ledger no-follow temp-write hardening — 2026-11-15

A focused persistence audit found that RewardTransactionLedger checked its temporary path for symlinks before writing, but then used `Files.writeString`, which could follow a symlink substituted between the check and the write. The snapshot temp is now opened with `FileChannel` and `NOFOLLOW_LINKS`; serialized bytes are fully written and forced before the existing semantic read-back and atomic promotion steps.

- Source commit: `dd3859f4eb53d6718c919e3de913d9fdbc5ff2e7`.
- Regression test commit: `b710b25459ef974c08a47735cd0bbff831982a6d`.
- Test verifies that a symlinked primary temp is rejected and the external target remains unchanged.
- Tests authored only; no build/test execution has been confirmed.
- No live economy data, player data, MineKeep state, deployment or release was touched.

Next: continue the remaining persistence-path audit and economy provider failure/restart coverage. Keep journal compaction design-only until its generation/checkpoint protocol has dedicated copy-only recovery tests.


## 43. Profile persistence no-follow read and copy hardening (2026-11-15)

PlayerProfileStore now reads profile primary, backup, export and import snapshots through bounded FileChannel reads opened with NOFOLLOW_LINKS. The bytes that pass validation are the same bytes parsed by the caller; reads reject unsafe/non-regular paths, oversized content and file-size changes during the read. Profile backup rotation now copies through a bounded no-follow source/destination channel and forces the candidate before semantic validation and atomic promotion.

Legacy profile compatibility is preserved: historical profiles without an embedded player-uuid remain valid when the file path identifies the expected UUID. Import/export snapshots still require an exact UUID match.

Regression coverage was added for symlinked import sources, symlinked backup temporary paths and legacy profiles without embedded UUID metadata. Tests are authored only; execution remains pending.

## 44. Tombstone interrupted-claim validation coverage (2026-11-15)

Extracted the persisted claim-intent invariants into TombstoneClaimState, used by the tombstone record decoder. Added tests for complete/incomplete pending intents, orphaned payloads, null payloads and the exact 45-item boundary. TombstoneService.decodeItems is now package-visible for focused tests, with coverage for valid serialized stacks, malformed rows, air and non-positive item amounts. TombstoneService.readRecord and its package-level record model now have focused restart-decoding coverage for validated backup snapshots, preserved pending-claim actor/payload, malformed YAML and filename-identity mismatch.

This verifies record decoding and the bounded no-follow read path, but does not replace full service startup/loadAll tests or claim-transfer failure injection at each persistence boundary. Tombstone feature gates remain disabled. Tests are authored only; not executed.

## 45. Menu and command discoverability corrections (2026-11-15)

- Disabled Forge upgrades now appear as labelled, non-interactive blueprint entries instead of empty slots. The existing disabled state remains enforced by the click handler.
- Adventure, companion and vehicle status cards now use explicit future/disabled markers rather than disappearing because the generic button helper intentionally omits grey glass.
- /pay <player> tab completion now routes through the same second-argument suggestion branch as other /platinum commands; a previously unreachable completion branch was removed.
- Natural dropped-item despawn notices remain disabled by default; queued optional notices now stop if the performance service has shut down.

These are source-level UX corrections. Menu click behaviour and command completion still require Paper acceptance.

## 46. Economy journal maintenance policy reaffirmed (2026-11-15)

The current v1 journal remains append-only. The existing 64 MiB safety limit and read-only journal summary remain in place. No compaction command or in-place compaction implementation is exposed: the current v1 journal format does not yet have the generation/sequence/checkpoint manifest needed to prove that balance snapshots, transaction IDs and receipt history remain recoverable across a rewrite. See V1_ECONOMY_JOURNAL_CHECKPOINT_COMPACTION_DESIGN_2026-11-15.md. Do not compact or truncate the current journal.

## 47. Build gate and runner status (2026-11-15)

The Owner has now authorised the V1 source/test/documentation closeout and a clean Java 25 Gradle clean test build when a usable runner is available. This does not authorise a MineKeep install, live-server change, JAR deployment, release or player-data migration.

The latest GitHub Actions runs for the current branch continue to fail before any job steps are exposed. The build and index jobs have no step summaries or downloadable job logs; the build has therefore not been shown to reach Gradle. The source and newly authored tests remain UNVERIFIED. Continue source-level work, then retry the clean build/test workflow when runner allocation becomes available. Never report a test as passed unless its report is available.


## 48. Shared no-follow persistence operations and writer audit (2026-11-15)

Added SafeFileIO as a shared bounded persistence primitive for regular-file reads, forced writes and backup copies. It opens file channels with NOFOLLOW_LINKS, rejects unsafe path components and non-regular targets, enforces byte limits, verifies the source size did not change during a read/copy, and rejects source/destination aliases including hard links.

Migrated the shared operations across AtomicConfigStore; CommunityStore and ModerationStore; MarketplaceLedger; PropertyDataStore; ShopLedgerPersistence; AtlasYamlPersistence; SpawnVillageBlueprintStorage; PopulationExtractionJournal and the NPC inventory/life/identity repositories; DungeonInstanceLeaseStore, DungeonInstanceReturnStore and DungeonRunStore; GuildBankRequestJournal and ForgeCompensationJournal; RewardTransactionLedger; and the setup approval/audit/config-backup readers. AuditLogStorage append/rollback/repair channels now also use NOFOLLOW_LINKS. The profile store was separately migrated in section 43.

Added SafeFileIO tests for bounded reads, forced writes, symlinked sources/destinations, oversized payloads, same-file aliases and hard-link aliases. Existing per-store recovery tests remain in place. This is source-level hardening; the tests have not been executed, and the remaining non-store persistence paths plus full transaction failure-injection still need review.

## 49. Latest verification attempt (2026-11-15)

The current source/test head eb7b0d8349fc8b7c8f2a3c705886ee1246372fd2 triggered GitHub Actions run 43701201298 (Platinum Core V1 build and tests, attempt 2) and run 43701201263 (project index). Both jobs ended before any workflow steps were exposed; the build job has no logs or step summaries and therefore does not establish that Gradle started. The source and tests remain UNVERIFIED. Continue using the branch and do not treat this infrastructure failure as a compiler or test result.



## Platinum Core V1 consolidated source continuation — 2026-11-15

Latest branch head for this checkpoint: `493c223725bc37f4b60d9c01a45f2bba0e1a38d9`.

The Owner's instruction remains source-only: continue through approved V1 reliability and player-journey work without mini-reports. Do not run Gradle, tests, CI reruns, JAR packaging, disposable-Paper acceptance, MineKeep/live-server operations, deployment, merge or release. All tests below are authored/updated only and remain unexecuted.

### Source changes in this continuation

- **Companion recovery:** stable/retrieve now persist a bounded health/equipment/horse-inventory snapshot with the roster record before removing or respawning the entity. Retrieval restores the saved snapshot before committing the new active entity identity; failed profile persistence removes the temporary spawn and restores the stable record. Added roster-state and snapshot-metadata regression coverage. Companion feature gates remain disabled.
- **Companion identity and interaction:** pending companion recovery now validates the exact saved entity identity before adoption; interaction handlers use explicit priority/cancellation semantics. Async dialogue/menu chat work is routed through module-owned scheduling and guarded against shutdown.
- **Quest input and rewards:** objective handlers that award progress now run after final uncancelled events. Dialogue replies are consumed while a dialogue session is active; invalid choices preserve the session and re-render the prompt instead of leaking input into public chat. Added a pure bounded dialogue-choice parser and tests. Profile reward claims reject malformed/unbounded keys and any pre-existing non-zero claim marker.
- **Economy capability contract:** atomic multi-account transfer and durable transfer receipt support are explicit provider capabilities. EconomyService now refuses to advertise/query durable transfer receipts unless both capabilities are present. Added a native-provider restart test covering fee-account balances, exact receipt matching, duplicate replay and transaction-ID detail mismatch.
- **Tombstone recovery:** extracted primary/backup selection into a non-mutating helper and added coverage for valid-primary preference, corrupt-primary backup fallback, missing-primary backup fallback and preserving both files when neither copy is valid. Extracted the durable claim sequence (intent → source removal → delivery → final receipt) into a small testable flow and added failure-stage tests. Ambiguous or partial delivery remains manual-review only; tombstones remain disabled pending acceptance.
- **Persistence hardening:** EventDirectorStore now uses bounded NOFOLLOW_LINKS reads, strict UTF-8 decoding, CREATE_NEW forced temporary writes, and copy-to-new-file backup rotation. CompanionPurchaseJournal now uses bounded no-follow reads, strict UTF-8, forced CREATE_NEW temp writes, validated atomic backup rotation and semantic read-back. Added symlink/hard-link, malformed-byte and backup-recovery regression coverage.

### Commits

- `38b8d750f46f1c8e8b33064f77803a4dbc6e92a4` — durable companion death recovery and survivor reconciliation.
- `1c8edfd128f28e5c30787a315f3b1caef4ed6fe2` — verify companion entity identity before recovery adoption.
- `83d61278e25e58b3b393e21f8f64c21e2fd4fcd5` — preserve companion health/equipment/horse inventory through stable retrieval.
- `a79759e9088ee5bb7286f2129710d40fb0cc9602` — fail closed on malformed/pre-existing profile reward claim markers.
- `575cdd3da18a224be18baf4bad4ed6ba2dbfbda0` — award quest/exploration progress only after final uncancelled events.
- `a1239bb9aa0472c413316f509110fe72019e5b69` — companion interaction and dialogue shutdown handling.
- `a620452a7d720e20bd8a70ff3e237366f96ab81f` — menu async chat cancellation/shutdown handling.
- `c697b6f1b32bdb1436b0a0c279718614e9f428cc` — dialogue choice handling, companion metadata validation and economy capability checks.
- `9d04afea056808c698e8eacc16676ed44e0afa47` — testable tombstone primary/backup recovery selection.
- `6d490dfef32e0b49f8ed2a3f88187d681e61e9e5` — backup-only tombstone recovery coverage.
- `c495c37849ed6dc28be0ed68cf199e46ba6e2739` — native economy transfer receipt/restart integration coverage.
- `c1b2b6f72d278b3e40396e2d9a65b81a40e06a32` — EventDirectorStore no-follow snapshot and backup I/O.
- `5f2a609a2b8241d82d394067d0c5c7bb6feedf45` — CompanionPurchaseJournal no-follow snapshot and backup I/O.
- `ef47a3fdade2fb4da1d94f8ba248df39fc27e2fb` — persistence temporary cleanup and post-directory path rechecks.
- `493c223725bc37f4b60d9c01a45f2bba0e1a38d9` — testable tombstone claim transaction ordering.

### Remaining V1 work and verification truth

- Tombstone Batch 1.2 has improved focused storage/claim-flow coverage, but a full service-level death/claim/restart harness, real inventory-transfer failure injection, synchronous storage-impact measurement and third-party protection compatibility remain open.
- Economy journal compaction remains design-only. The current journal is append-only and must not be truncated or rotated.
- Module dependency declarations are inventoried; the remaining repository-wide service/scheduler audit and selected Community/Property/Marketplace/Shop/Trade transaction review remain open.
- The selected player journey still needs the full menu-route reconciliation, progression/equipment integration review and reconnect/restart source trace.
- Player Vitality, Tombstones, Trade, Vehicles and other gated features remain disabled until their separate build and disposable-server acceptance gates pass.
- No build, test execution, compilation, CI result, JAR, Paper runtime, player/client acceptance or live-server result is claimed.

**Next source priority:** continue Batch 1.2 with safe service-level tombstone failure/restart seams, then finish the remaining persistence and menu/player-journey source audits. Keep the exact verification boundary above.



## Shared persistence strict UTF-8 closeout — 2026-11-15

The shared `SafeFileIO` layer now exposes a strict UTF-8 decoder that rejects malformed or unmappable byte sequences instead of silently replacing them. The decoder is used by PopulationExtractionJournal, AtlasYamlPersistence (covering Atlas reward/discovery/waypoint stores), ShopLedgerPersistence (covering shop order/sale ledgers), and PlayerProfileStore, including its embedded onboarding-step identifiers and profile snapshot validation.

Regression tests were added for the shared decoder, malformed extraction-journal bytes, malformed Atlas and shop-ledger snapshots, and malformed player-profile snapshots. Tests remain authored only and have not been run.

Source commits:
- `faf7b772ec78e5804f6e128fc4215270774c5779` — strict UTF-8 across shared persistence readers.
- `7c3ffce7c75eec2268b81d27689e62d35704ab8b` — strict PlayerProfileStore decoding and shared decoder test.
- `5e7559d3064f1ea97844ffcb7cccae3d0125c49a` — malformed-byte store regression tests.
- `e46c134d9212f084b6650aca4ec275fd33c1f560` — extraction journal test import correction.
- `84a8e9fd1cd99a6e7ae6fb515f763887a2ff6d8a` — PlayerProfileStore malformed-byte preservation test.

The source change does not alter YAML schemas or existing profile/journal formats. No player data, live files, or server state was accessed or modified.



## Strict UTF-8 persistence coverage extended across remaining stores — 2026-11-15

Extended the shared strict UTF-8 decoder to the remaining SafeFileIO-backed durable readers: CommunityStore, ModerationStore, DungeonInstanceLeaseStore, DungeonInstanceReturnStore, DungeonRunStore, MarketplaceLedger, PopulationNpcInventoryRepository, PopulationNpcLifeRepository, PopulationNpcRepository, PropertyDataStore, SpawnVillageBlueprintStorage and RewardTransactionLedger. Reward transaction keys decoded from Base64 now also reject malformed UTF-8. This complements the previous migration of PlayerProfileStore, PopulationExtractionJournal, AtlasYamlPersistence and ShopLedgerPersistence.

Source commits:
- `c9c347d1ed2e85ac9dd5f95f190155122b5e14ee` — Community, Dungeon and Marketplace readers.
- `48e71fab3dcaba1c4da621bdc5e99b269a497bd8` — Population, Property, Spawn Village and reward readers.

The shared strict decoder and representative malformed-byte preservation tests remain unexecuted. No Gradle, test, CI, packaging or runtime verification has been performed.
