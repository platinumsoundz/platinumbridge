# V2-08 P2-03 — Configurable skill definition catalogue

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added immutable `SkillDefinition` metadata for each skill: stable ID, display name, category, per-skill XP curve, maximum level, linked character attributes and supported reward-source IDs.
- Added `SkillDefinitionCatalog`, loading the existing `core.skills.catalogue` without changing IDs or profile counter keys.
- Existing shared XP settings remain the fallback for every skill. Optional `core.skills.definitions.<id>` entries may override display name, category, base XP, increment, maximum level, linked attributes and reward-source metadata.
- Invalid IDs, duplicate entries, orphan definitions, unknown categories, unsupported attribute links, unsupported reward-source IDs and invalid per-skill XP curves are rejected.
- The current player skill menu supports 12 entries; the catalogue fails closed above that limit instead of silently hiding skills. Menu pagination is a prerequisite to expanding beyond 12.
- `SkillProgressionService` now calculates each skill using its own definition while retaining the old shared-curve constructor and helper methods for source compatibility.
- Player skill lists/details now use configured display names, categories, per-skill curve and linked-attribute metadata.
- Corrected the skill-menu click-slot mapping so the final displayed skill is selectable.
- Added focused source tests for default IDs, per-skill overrides, curve calculations and invalid configuration; tests were authored only and not run.

## Compatibility and safety

- Existing skill IDs and persisted `skills.<id>.experience/level` counters are unchanged.
- Existing installations without the optional definitions section inherit the prior shared XP curve and built-in metadata.
- Reward source metadata is descriptive and restricted to known source identifiers; it does not register new event handlers or grant XP by itself.
- No XP rewards, levels, player data, combat or world state were changed.

## Remaining

- Add pagination before raising the current 12-skill menu ceiling.
- Connect class/build tree authoring and actual gameplay stat consumers in their dependent V2 batches.
- Resolve prestige and XP-overflow policy before implementing a repeatable reset/currency loop.
- No build, tests, CI, runtime, deployment, merge or release operation was performed.
