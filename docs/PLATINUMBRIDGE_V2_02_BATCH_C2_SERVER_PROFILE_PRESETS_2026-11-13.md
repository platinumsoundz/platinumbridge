# V2-02C2 — Server Profile Presets and Read-Only Preview

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation complete; tests authored, not run; runtime acceptance pending.

## Delivered

- Extended `ServerSetupProfile` with nine explicit archetypes: Survival/SMP, RPG, Town & Community, Minigames, Hardcore, Prison, Skyblock/OneBlock, Creative and Custom.
- Added stable aliases including `SMP`, `mini-games`, `one-block` and `town & community`; unknown input continues to fall back safely to Custom while remaining distinguishable through `isRecognizedInput`.
- Added immutable `ServerPresetCatalog` definitions for every profile. Each definition includes recommended existing module IDs, explanatory feature notes, world-ownership assumptions, expected menu effects, unsupported capabilities and safe defaults.
- Added immutable `ServerPresetPreview` and `ServerPresetPreviewBuilder`. Preview output records current configured module state, recommendation, runtime readiness, dependencies, unavailable dependencies, dependent modules, current feature states/reasons, world fallback/assignment count and a deterministic SHA-256 preview fingerprint.
- Integrated the recommendation report into the existing `/platinum setup preview` path.
- Explicitly excluded the held 5 Sleeves prototype, Trade and Vehicles from automatic preset enablement. The profile catalogue does not change per-feature flags or world ownership.
- Added source tests for catalogue completeness/immutability, registered module IDs, excluded module families, custom no-op behaviour, dependency visibility, feature-state visibility, deterministic fingerprint shape and apply-boundary separation.
- Added SMP alias coverage to the setup-profile parser tests.

## Safety boundary

This remains a read-only recommendation. It does not call a configuration writer, change module or feature switches, create or reassign worlds, migrate player/economy data, or add module/world paths to the setup apply allowlist. Applying a chosen preset remains a separate future V2-07 owner-approved transaction.

## Known limitations

- Recommended module sets are archetype guidance, not complete server editions. Several named experiences (e.g. island lifecycle, prison mines/ranks, matchmaking/arena reset, settlement government and creative plot lifecycle) remain unsupported or partial and are listed in each preset's unsupported section.
- Current module/feature state is captured at preview time. No persistent approval, config revision binding, or apply transaction is introduced here.
- Runtime menu presentation, all profile combinations and Java/Bedrock client acceptance remain unverified.

## Verification

Tests were authored but **not run**. No build, compilation, CI, JAR, Paper startup, server configuration change, deployment or release was performed.

## Next

V2-02C3 — audit and close module resource ownership, including listener/task cleanup and global resource escape paths.
