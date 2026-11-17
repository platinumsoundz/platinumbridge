# V2-07B11 — Explicit setup profile input validation

**Date:** 2026-11-13  
**Status:** Source validation and command guard implemented.

## Change

- Added `ServerSetupProfile.isRecognizedInput` to distinguish supported aliases from unknown text.
- Preserved the safe programmatic fallback to CUSTOM for callers that intentionally use tolerant parsing.
- The in-game setup preview command now rejects unknown profile names instead of silently presenting them as Custom.
- Added source tests for accepted aliases, explicit Custom, null/blank values and common typo rejection.

## Safety

This changes only input handling. Profiles remain descriptive and selecting one does not alter configuration or activate modules.

## Verification

Source tests were authored but not run. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance occurred. No merge, release or deployment occurred.
