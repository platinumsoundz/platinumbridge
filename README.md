# PlatinumBridge

**A standalone, modular Paper gameplay plugin delivered as one JAR.**

PlatinumBridge is being built as the shared foundation for Platinum Survival/RPG and, later, a separately isolated **The 5 Sleeves** server profile. It should own the gameplay systems deliberately brought into scope, with one consistent player experience and a Nether Star control centre.

> **Current state (2026-11-09):** active implementation on `feature/standalone-core`. Several native systems are present in source, but the build has not yet been verified successfully and no clean Paper boot or player-facing acceptance test has been recorded. This is not yet a publishable release.

## Start here

1. [Current Release Readiness](docs/RELEASE_READINESS.md) — authoritative snapshot of what exists, what is safe to expose, and the release gates.
2. [Master Roadmap](ROADMAP.md) — current phases and priorities.
3. [Start Guide](docs/START_HERE.md) — project rules and development handover.
4. [Implementation Backlog](docs/IMPLEMENTATION_BACKLOG.md) — ordered work packages.
5. [Decision Register](docs/DECISION_REGISTER.md) — confirmed decisions and unresolved technical choices.
6. [Standalone Parity and Dependency Review](docs/STANDALONE_PARITY_AND_DEPENDENCY_REVIEW.md) — reference feature comparison and dependency policy.
7. [Third-Party Documentation Review](docs/THIRD_PARTY_DOCUMENTATION_REVIEW.md) — upstream feature documentation, design clues, integration boundaries and licence cautions.
7. [UI Integration and Preservation](docs/UI_INTEGRATION_AND_PRESERVATION.md) — preserve existing menu designs and route player actions through shared navigation.
8. [Core Foundation Implementation](docs/CORE_FOUNDATION_IMPLEMENTATION.md) — earlier foundation work and its limitations.
9. [Configuration and Feature Map](docs/CONFIG_AND_FEATURE_MAP.md) — configuration and feature inventory.

## Confirmed direction

- One Paper plugin JAR, internally modular. Paper API and the Java runtime are platform requirements, not bundled gameplay plugins.
- Reimplement desired gameplay behaviour natively; do not embed or copy third-party plugin JARs/source without verified licence rights.
- Keep routine player actions in the Nether Star GUI. Commands remain optional shortcuts and staff/diagnostic tools.
- Preserve the existing designed menus and upgrade them; do not replace them with disconnected menu systems.
- Implemented features should be usable; incomplete features should be visibly marked **Coming soon** or **Disabled** and must not lead into broken flows.
- Feature modules must use shared profiles, item identities, economy/transaction services, permissions, audit and UI navigation.
- The Platinum Sword and Sleeve prototype remain the limited custom-equipment test scope. No expanded melee catalogue until separately approved.
- The 5 Sleeves remains disabled by default and isolated to its own future server profile.
- Work on a feature branch. No merge, public release, live server edit, plugin retirement or deployment without explicit Owner approval.

## Current engineering snapshot

Native source currently includes player profiles and progression, an 11-skill catalogue, internal placeholders, movement/ability and combat foundations, Platinum Sword identity/modifier, native economy and shop catalogue, Auto-Sell Chest, whitelisted spawner items, survival needs/conditions/medical items, Blood Moon and Acid Rain events, Forge upgrade foundations, and player trading with a Nether Star GUI.

This list describes source coverage, **not verified release readiness**. Important gaps remain: successful build and runtime boot, full menu/action verification, durable trade escrow recovery, complete economy/shop transaction safety, and feature-specific gameplay tests. See the [release-readiness report](docs/RELEASE_READINESS.md) for the exact evidence labels.

## Build and release

The intended delivery is one plugin JAR. The current CI target is Java 25 with Paper API 26.1.2 build 74, but the latest GitHub Actions run failed without exposing job steps or logs. No successful build or clean server boot has been confirmed. Do not install this branch yet.

A first test release should be a clearly labelled **private test candidate**, not a public stable release. It may expose only features that pass build, startup, permission, GUI, persistence and gameplay checks. Everything else should be visibly disabled or marked Coming soon. Public release and production migration require separate Owner approval.

## Branch

Active work: `feature/standalone-core`

Do not merge into the default branch or alter the live MineKeep server without explicit approval.

### Private test handover

The separate-server installation and acceptance checklist is [docs/PRIVATE_TEST_SERVER_CHECKLIST.md](docs/PRIVATE_TEST_SERVER_CHECKLIST.md). The intended archive name is `PlatinumBridge-0.1.0-test.jar`; the plugin descriptor name remains `Platinum` deliberately so the existing `plugins/Platinum` data folder is not silently renamed.


### Current first-test blocker

A source audit has added module dependency tests and hardened Auto-Sell Chest protections. The current GitHub Actions job is still failing before any runner is assigned (`runner_id=0`, zero steps); this is not a Java compile result. No installable JAR is available until CI actually executes and passes.


## First cross-play test target — Samsung Galaxy S23+

Paper is the selected baseline for the first private test candidate. The immediate goal is to validate server-authoritative Platinum gameplay from the S23+ Bedrock client through MineKeep's managed Geyser/Floodgate route. This does not require two gameplay plugins: the core gameplay remains on the Paper server, with Bedrock-specific presentation and mappings added only where needed.

The S23+ test plan is [docs/S23_BEDROCK_TEST_PLAN.md](docs/S23_BEDROCK_TEST_PLAN.md). Purpur remains a later Paper-derived compatibility option; it is not the first target. The configured build baseline is Java 25 / Paper API 26.1.2 build 74, but MineKeep's actual server/runtime must be confirmed before installation.

The first test should use vanilla-compatible item representations and validate joining, the Nether Star menu, progression, survival, events and shared world behaviour. Custom Bedrock pack delivery/mappings are a separate gate. No live MineKeep changes or JAR installation are authorised by this plan.


### First-test diagnostic command

Administrators can use `/platinum platform` on the test server to record the backend version, Java runtime, registered client-platform providers and backend-visible Geyser/Floodgate plugins. Proxy-managed services may not appear in the backend plugin list. The command is read-only and does not change configuration or pack delivery.
