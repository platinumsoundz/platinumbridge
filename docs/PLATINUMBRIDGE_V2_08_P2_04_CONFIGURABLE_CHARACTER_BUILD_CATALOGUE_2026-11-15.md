# V2-08 P2-04 — Configurable character-build catalogue

**Date:** 2026-11-15  
**Branch:** feature/standalone-core  
**Status:** Source implemented; verification pending.

## Delivered

- Added a validated character-build catalogue loaded from core.progression.build.
- Existing six built-in node IDs and their profile statistic keys remain present. Configuration can override their costs, prerequisites and attribute bonuses, and add nodes.
- Added cycle and missing-prerequisite checks, strict ID validation, an allowlist of derived attributes, finite bounded bonus values and catalogue size limits. Unknown definition keys, non-integer costs, wrong section types and malformed prerequisite values are rejected rather than silently ignored.
- Existing specialisation IDs and their persisted numeric codes (Vanguard 1, Scout 2, Artisan 3) are preserved. Existing bonuses can be configured, and up to three additional specialisations can be added using deterministic stable codes with collision rejection.
- The current menu now displays up to 12 sorted build nodes and up to six sorted specialisations; node and specialisation selection is driven by the configured catalogue rather than fixed button IDs.
- Added source defaults for the shipped node and specialisation definitions.
- Added catalogue tests for additive compatibility, stable custom codes, prerequisite cycles, invalid attributes and menu capacity, plus service-level tests proving configured definitions affect the derived-stat snapshot.

## Compatibility

- Existing build statistic keys are unchanged.
- Built-in specialisation storage codes remain unchanged.
- Definitions are additive: built-in IDs are retained, so existing unlock records do not disappear when the configuration adds custom entries.
- Derived attributes remain read-only projections; no combat, health, stamina, mining or gathering consumer is activated by this batch.
- XP overflow, repeatable prestige, class/multiclass policy and actual gameplay consumer integration remain open for later V2 batches.

## Verification

Tests were authored but not run. No build, compile, CI, JAR, Paper runtime, MineKeep/live-server action, deployment, merge or release was performed.
