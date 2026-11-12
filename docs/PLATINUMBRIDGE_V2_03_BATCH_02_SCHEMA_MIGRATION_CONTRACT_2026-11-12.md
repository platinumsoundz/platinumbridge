# V2-03B — Shared YAML Schema Migration Contract

**Date:** 2026-11-12  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Work package:** Phase 1 / V2-03 Shared Data, Identity and Migration / sub-batch B  
**Status:** Implemented as a reusable contract; full CI verification pending

## Existing storage findings

- `PlayerProfile` currently declares schema version 6. `PlayerProfileStore` accepts older profile schemas through backward-compatible loading and rejects negative or newer-than-supported versions.
- Economy journal records have their own versioned record format (version 1 single-account operations and version 2 multi-account transfers).
- Several other stores (Atlas, community, property, shop and marketplace) rely on bounded YAML, atomic replacement, backup/recovery and validation, but do not all expose one common schema-version/migration contract.
- A per-file backup/atomic-write strategy does not by itself make multi-store updates atomic.

## Implemented contract

Added:
- `SchemaMigration`: one explicit transformation from schema N to N+1.
- `YamlSchemaMigrationChain`: validates a contiguous migration sequence and applies it to an in-memory `YamlConfiguration`.
- `YamlSchemaMigrationChain.Result`: reports original/current versions and each applied source version.
- `MigrationException`: identifies the store and failing/unsupported schema.

The chain:
- supports a configurable version marker path (default usage is `schema-version`);
- rejects malformed, negative, future and below-minimum versions;
- rejects duplicate, missing and non-sequential migration steps;
- advances the in-memory version marker only after each step succeeds;
- performs no file I/O.

## Important safety contract

The migration chain does not save files. A store must:
1. load and validate its primary/backup using its existing safe-path and size rules;
2. apply the complete migration chain to an in-memory document;
3. discard the entire in-memory document if any step fails;
4. write the completed document using its own validated temporary/backup/atomic-replace procedure;
5. only then expose the migrated state as current.

Do not call the migration chain and then save a partially transformed document after an exception. Do not retrofit existing stores or change persisted formats without a store-by-store compatibility plan and fixtures.

## Current adoption boundary

This commit establishes the reusable contract and tests only. It does not replace PlayerProfileStore's existing version-6 compatibility reader, rewrite the economy journal format, or change Atlas/community/property/shop/marketplace files. Adoption is a separate migration batch after existing formats and rollback fixtures have been mapped.

## Tests and acceptance

- [x] Sequential migration order and version advancement.
- [x] Current-version no-op.
- [x] Reject future, negative and malformed versions.
- [x] Reject missing, duplicate and non-sequential migration steps.
- [x] Migration failure is surfaced with store/version context.
- [ ] Full Java 25 / Paper 26.1.2 CI compile, JUnit and JAR verification.
- [ ] Store-by-store adoption with old-version fixtures, backup recovery and crash-point tests.
- [ ] Cross-store transaction/recovery matrix in V2-03C.

No persisted data or live server was modified.
