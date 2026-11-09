# PlatinumBridge — Project Start Guide

This is the current handover document. Read this before changing code.

## What we are building

PlatinumBridge is one standalone Paper plugin JAR with modular internals. It will power Platinum Survival/RPG first and may later power a separate The 5 Sleeves server profile. It is not a standalone game or a bundle of separately deployed gameplay plugins.

## Current source of truth

1. [Release Readiness](RELEASE_READINESS.md) — current code inventory, confidence labels, blockers and private test-candidate gates.
2. Root [ROADMAP.md](../ROADMAP.md) — current delivery phases and priorities.
3. [Implementation Backlog](IMPLEMENTATION_BACKLOG.md) — dependency-ordered work.
4. [Decision Register](DECISION_REGISTER.md) — confirmed direction and unresolved decisions.
5. [Standalone Parity and Dependency Review](STANDALONE_PARITY_AND_DEPENDENCY_REVIEW.md) — feature comparison and dependency policy.
6. [UI Integration and Preservation](UI_INTEGRATION_AND_PRESERVATION.md) — preserve existing menus and centralise navigation.
7. [Configuration and Feature Map](CONFIG_AND_FEATURE_MAP.md) — existing configuration and feature notes.
8. [Core Foundation Implementation](CORE_FOUNDATION_IMPLEMENTATION.md) — historical implementation notes; some status/target details predate the current branch and are superseded by Release Readiness.

If older documents say implementation has not started, use the current branch evidence and Release Readiness instead. Historical audits are retained for traceability; they are not the current project status.

## Owner's operating rules

- Work on `feature/standalone-core` or a specifically approved follow-up feature branch.
- GitHub repository is the source of truth; do not require the Owner to clone the project locally.
- No SSH, shell access, local IDE setup or local clone is required from the Owner for normal code changes.
- Do not merge to the default branch, create a public release, deploy, install on MineKeep, change live settings, alter live data or remove existing plugins without explicit approval.
- The Owner will test on a separate server when a private test candidate is ready.
- Do not add third-party gameplay plugin dependencies. Paper API and the Java runtime are platform requirements.
- Do not copy or package old plugin JARs or upstream source unless exact provenance and licence rights are verified.
- Keep player actions accessible through the Nether Star GUI. Commands are optional shortcuts or staff/diagnostic tools.
- Preserve the existing menu designs and improve them in place; do not create competing menu systems.
- Show incomplete features as Coming soon or Disabled. Do not expose broken actions, empty screens or unfinished transactions.
- Keep the Platinum Sword and Sleeve prototype as the current test-equipment scope. No new melee catalogue without approval.
- The 5 Sleeves stays disabled by default and isolated to its own future profile.
- Ask before irreversible data/schema/content changes. Report exact commits, tests, limitations and rollback.
- Never claim a build, startup or feature test passed unless the relevant evidence exists.

## Current branch and verification

Active branch: `feature/standalone-core`.

The missing `TradeModule` construction before module registration was fixed. The latest Gradle workflow attempt completed as failed but exposed no job steps and its log artifact endpoint returned not found. Therefore it is not a compiler diagnosis, and no successful build, packaged release artifact or clean Paper boot has been verified.

See [Release Readiness](RELEASE_READINESS.md) for the status matrix and next actions.

## Development order

1. Restore reliable CI diagnostics and achieve a successful clean build.
2. Verify bootstrap, module lifecycle, config loading and clean Paper startup.
3. Audit every Nether Star menu click path; hide/disable unavailable features.
4. Harden profiles, progression, shop/economy, trade escrow, survival, combat and Forge.
5. Produce a private test candidate for the Owner's separate server.
6. Expand major systems after the foundation and current player journeys pass.
7. Prepare public release only after security, compatibility, backup/rollback and explicit approval.

## Definition of done

A feature is not done just because a class or button exists. It must have:
- validated configuration and module readiness;
- permission checks and safe failure behaviour;
- working player-facing GUI path;
- persistence/restart behaviour where state is involved;
- automated tests plus a documented manual acceptance path;
- no known duplication, exploit or transaction-loss path;
- clear status and rollback notes.

No production or public release action is implied by a development task.


## Latest first-test preparation

- Nether Star main-menu entries are now gated by module readiness; incomplete/disabled destinations show Unavailable or Coming Soon.
- The normal profile explicitly disables Sleeve development and Player Trading.
- The test archive is intended to be `PlatinumBridge-0.1.0-test.jar`; the internal plugin name remains `Platinum` to preserve its data folder.
- Follow [Private Test Server Checklist](PRIVATE_TEST_SERVER_CHECKLIST.md) only after a successful CI artifact is available.
- Latest build runner failure: job assigned no GitHub-hosted runner, executed zero steps and produced no log. This is not a confirmed source compilation result.


## Additional hardening completed

- Module dependencies are now checked before startup; missing/disabled prerequisites mark a module as BLOCKED and explain why in diagnostics.
- Added unit tests for dependency readiness and ID normalization.
- Auto-Sell Chest break protection is now registered, and the custom chest is protected against explosions, fire and piston movement.
- The normal config explicitly enables the implemented foundation modules and keeps Sleeves and Trading disabled.
- Latest workflow still fails before a runner is allocated; there is no successful JAR artifact yet.


- Nether Star interaction now accepts the marked access item in either hand; the main-hand-only restriction has been removed while the event still requires the actual tagged menu item.


### Documentation-led development update — 2026-11-09

- Upstream documentation review is recorded in [Third-Party Documentation Review](THIRD_PARTY_DOCUMENTATION_REVIEW.md).
- Jump and weapon-swing stamina costs have been added to the survival source alongside sprint drain. Config defaults are documented in `src/main/resources/config.yml`; helper tests are added but have not been run.
- Owner preference: continue meaningful source implementation while build infrastructure is unavailable; batch compile/test/fix work into a dedicated verification session. Never label untested code as verified or provide an unbuilt JAR.
