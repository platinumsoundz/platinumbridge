# PlatinumBridge — Project Start Guide

> **Current handover — 2026-11-18:** Platinum Core V1 is closed and frozen. V2 is the active universal-platform programme on `feature/standalone-core-v2`; `feature/standalone-core` is frozen as the historical V1/backup reference.  The Owner's local `clean test build` passed at `c7a3d679`; Paper runtime and release acceptance remain separate. Continue on `feature/standalone-core-v2`; preserve `feature/standalone-core` as the frozen V1/backup reference and `master` as the legacy/reference line.

## Start here

1. **[Current Project Status and V2 Roadmap](PLATINUMBRIDGE_PROJECT_STATUS_AND_V2_ROADMAP_2026-11-16.md)** — the current project position, V1 closeout, completed V2 source slices, remaining V2 work and recommended order.
2. **[V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md)** — detailed phase definitions, dependencies and batch acceptance requirements.
3. **[V2 Feature Register](PLATINUMBRIDGE_V2_FEATURE_REGISTER.md)** — feature-family source status and evidence links.
4. **[Active Work](ACTIVE_WORK.md)** — chronological development log and latest handover notes. Older entries are historical unless a newer status note supersedes them.
5. **[Release Readiness](RELEASE_READINESS.md)** — build, runtime, feature-acceptance and release evidence.
6. **[Agent and contributor instructions](../AGENTS.md)** — required working rules and change-control boundaries.
7. **[Development Operating System](DEVELOPMENT_OPERATING_SYSTEM.md)** — batch planning, review and handover process.
8. **[Decision Register](DECISION_REGISTER.md)** — approved direction and unresolved decisions.
9. **[Standalone Architecture](STANDALONE_ARCHITECTURE.md)** — module/service architecture.
10. **[Configuration and Feature Map](CONFIG_AND_FEATURE_MAP.md)** — configuration ownership and feature gates.
11. **[Cross-platform Bedrock Architecture](CROSS_PLATFORM_BEDROCK_ARCHITECTURE.md)** — Java/Bedrock presentation and capability strategy.
12. **[Content Definition Schema](CONTENT_DEFINITION_SCHEMA.md)** — canonical content IDs, definitions and pack references.

## Current project rules

- V1 is closed. Do not resume V1 feature batches unless the Owner explicitly reopens that phase.
- V2 is the only active product-development roadmap.
- Work directly on `feature/standalone-core-v2`; keep `feature/standalone-core` frozen as the historical V1/backup reference and `master` as legacy/reference. Do not create task branches or merge without explicit approval.
- Keep source implementation, local/CI build evidence, Paper runtime evidence, player acceptance and release approval separate.
- Keep unverified features disabled or marked Coming Soon.
- Do not change the live MineKeep server, player data, production configuration, deploy or release without explicit approval.
- Do not introduce unexpected paid services, licensing or payment systems.
- Preserve the 5 Sleeves prototype but keep that project on hold and outside the universal V2 scope.

## Latest local build checkpoint

The Owner reported a successful Termux run at source checkpoint `c7a3d6794e1be798d013b4ccafd7d865b48742a0`:

```bash
bash ./gradlew --no-daemon clean test build --console=plain
```

Gradle reported `BUILD SUCCESSFUL` in 57 seconds. This verifies the build/test tasks at that checkpoint; it does not prove Paper runtime behaviour, full gameplay acceptance, Java/Bedrock compatibility or release readiness.

## Historical V1 records

- [V1 Closeout and V2 Handover](V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md) — original V1/V2 boundary and branch transition.
- [Platinum Core V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md) — detailed historical V1 reliability/source work. It is not an active V1 backlog.
- [Overnight Source-Build Roadmap](OVERNIGHT_BUILD_ROADMAP_2026-11-14.md) — superseded V1 source-continuation plan; retained for traceability only.
