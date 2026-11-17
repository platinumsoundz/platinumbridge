# P0 Atlas Persistence Recovery — 2026-11-12

The three Atlas YAML stores previously rejected malformed files without a backup recovery path, even though their writes were atomic and bounded. They now share `AtlasYamlPersistence`:

- Discovery history (8 MiB cap).
- Personal waypoints (16 MiB cap).
- Atlas reward claims (16 MiB cap).

The shared persistence helper:
- Strictly parses and validates YAML before returning it.
- Loads the last-known-good `.bak` if the primary is missing, malformed or oversized.
- Fails closed if both primary and backup are invalid; neither is overwritten.
- Archives a damaged primary before saving recovered data.
- Never rotates a damaged primary over a known-good backup.
- Validates the new temporary snapshot before replacing the primary.
- Retains atomic replacement where the filesystem supports it.

Added `AtlasYamlPersistenceTest` for missing-primary recovery, malformed-primary recovery, backup preservation, normal backup rotation, fail-closed handling and size-limit recovery.

**Evidence boundary:** all source and test changes are committed but tests have not been executed. No build/JAR/runtime verification is claimed. The recovery helper does not change Atlas record formats or reward semantics. No live server files were changed.
