# V2-07B2 — Immutable setup change and plan preview model

**Date:** 2026-11-13  
**Status:** Source foundation implemented; configuration reading and interactive preview are not implemented.

## Change

- Added immutable `ServerSetupChange` values containing a setting path, current value, proposed value and human-readable reason.
- Effective differences are identified explicitly; unchanged values remain visible but do not count as changes and do not require approval.
- Added immutable `ServerSetupPlan` with a selected profile and a defensive copy of its proposed changes.
- Duplicate setting paths are rejected so one preview cannot present conflicting proposals for the same setting.
- The plan reports whether it contains effective changes, how many there are, and whether owner confirmation is required.
- The model is preview-only and has no Bukkit, plugin configuration or file-writing dependency. It has no apply/commit method.
- Added source tests for defensive copying, unchanged values, effective-change counts, duplicate paths and invalid input.

## Safety boundary

This batch does not read the live configuration, invent profile-to-module mappings, change settings, enable modules, move players, alter worlds or write files. A future preview builder must source current values from a read-only snapshot and must not turn a descriptive profile into an automatic permission to activate unfinished systems.

Owner approval must be explicit and tied to the exact preview being applied. A changed preview must require approval again. Cancellation must remain a no-op. Minimal-diff application, backup, rollback and audit history are still not implemented.

## Profile alias correction

The same continuation corrected profile input normalization so literal `mini-games`, `mini games`, `Town & Community` and `town-community` inputs resolve to their intended profiles. Tests now use the literal human inputs rather than pre-normalizing them.

## Next steps

1. Define a read-only snapshot boundary for the specific setup keys supported by the first wizard release.
2. Build previews only from known, validated current values; unknown keys must remain untouched.
3. Add a stable preview identity/fingerprint so approval is bound to the exact plan.
4. Add explicit owner approve/cancel workflow, then minimal-diff apply with backup, rollback and audit.
5. Only then add command/GUI entry points and first-run detection.

## Verification

Source and test files were committed. No Gradle build, test execution, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run, per the owner’s deferred-verification instruction. No merge, release or deployment occurred.
