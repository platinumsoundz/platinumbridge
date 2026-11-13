# V2-07B10 — Read-only in-game setup preview command

**Date:** 2026-11-13  
**Status:** Read-only command entry point implemented; approval interaction and config application are not implemented.

## Command

`/platinum setup preview <profile> [spawn-mode] [respawn-mode]`

- Uses the existing `admin.config` capability gate.
- Captures the supported current settings through `ServerSetupSnapshotReader`.
- Accepts a descriptive profile and optional explicit spawn/respawn mode proposals.
- Displays current and proposed values, reasons, preview and snapshot fingerprints, and spawn validation results.
- Unchanged values are distinguished from effective changes.
- Clearly states that every effective setting needs separate owner approval.
- Does not create approval records, save configuration, reload modules, teleport players or change worlds.

## Deliberate limitation

Profiles remain descriptive; no automatic profile-to-module or profile-to-setting mapping is applied. The command only proposes spawn/respawn values when the administrator supplies them explicitly. This is a read-only preview surface, not a complete setup wizard.

## Verification

Source changes and metadata were committed. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run. No merge, release or deployment occurred.
