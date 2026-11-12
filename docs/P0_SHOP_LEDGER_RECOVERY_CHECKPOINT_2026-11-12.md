# P0 Shop Transaction Ledger Recovery — 2026-11-12

The paid shop-order and inventory-sale ledgers previously rejected malformed YAML but had no last-known-good backup path. These files contain transaction states and item snapshots, so losing them can make recovery from interrupted purchases or sales difficult.

## Source changes

Added `ShopLedgerPersistence` and connected both `ShopOrderLedger` and `ShopSaleLedger`.

- Both ledgers now use a bounded 32 MiB YAML store with primary/backup recovery.
- Missing, malformed or oversized primary data can recover from a validated `.bak` file.
- Both-invalid states fail closed and preserve both files.
- Saving recovered state archives a malformed primary and never rotates it over the known-good backup.
- Normal saves rotate a validated primary to backup and validate the temporary snapshot before atomic replacement.
- Shop order loading now validates order IDs, owner UUIDs, transaction IDs, positive prices, serialized item snapshots and state transitions before accepting the ledger.

Added `ShopLedgerPersistenceTest` for missing-primary recovery, malformed-primary recovery, corrupt-file preservation, backup rotation and fail-closed behaviour.

## Evidence boundary

Source and tests are committed but not executed. No build, JAR, runtime acceptance or live server operation is claimed. ItemStack round-trip and crash recovery still require later disposable Paper acceptance. No shop prices, live orders or player balances were changed.
