# V2-01C — Capability-to-permission descriptor consistency

**Date:** 2026-11-14  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`  
**Starting commit:** `66387600579be5bed920bb7031a8cdc3058e78ad`  
**Scope:** source-only security audit and regression-test authoring  
**Status:** source review complete for the capability/descriptor mapping; test authored, not run.

## Findings

A static comparison of the active-branch `CapabilityService.standard()` registry and `src/main/resources/plugin.yml` found:

- 67 registered capability IDs.
- 46 distinct permission nodes referenced by those capabilities.
- All 46 referenced permission nodes are declared in the plugin descriptor.
- The descriptor contains 47 top-level `platinum.*` permission declarations. The additional `platinum.moderator` node is the intended parent role with explicit moderator child permissions; it is not a direct capability mapping.
- No capability maps to an undeclared permission node.
- Existing capability tests already cover unknown IDs failing closed, VIP/staff separation, moderator/admin separation, dedicated population permissions and tombstone review permissions.

## Change

Added a regression test to `CapabilityServiceTest` that reads the packaged `plugin.yml`, extracts declared top-level Platinum permission nodes, and checks every standard capability mapping against that descriptor.

The test deliberately checks the entire capability registry rather than a hand-maintained sample list. It is authored only and has **not** been executed.

## Boundaries and remaining V2-01 work

This slice does not prove that every command, menu slot, NPC action, sign, or future API route calls the correct capability and service-level ownership checks. The 64-page menu dispatch inventory is a route inventory, not a complete per-action authorization matrix. The 3,549-line command router still requires a handler-by-handler action mapping, including player/console policy, module/feature readiness, world ownership, target scope, confirmation, transaction idempotency and audit outcome.

The wider V2-01 static audit therefore remains **in progress**. Runtime/build verification remains separately gated.

## Verification boundary

- No tests were run.
- No Gradle build, compilation, CI, JAR packaging or release was run.
- No Paper or Java/Bedrock client was started.
- No MineKeep, live server, world, player data or production configuration was changed.
- No merge or deployment was performed.

## Next source batch

Continue the V2-01 action-route authorization matrix from command/NPC entry points and service owners. Do not mark a route secure based on menu visibility or a command's presentation layer alone.
