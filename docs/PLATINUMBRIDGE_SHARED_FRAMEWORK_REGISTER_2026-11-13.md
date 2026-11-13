# PlatinumBridge Shared Framework Register

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Purpose:** One reusable foundation for future PlatinumBridge systems.  
**Delivery rule:** Frameworks are cross-cutting workstreams mapped into existing V2 feature batches. They are not 12 extra delivery batches.

## Framework completion contract

Every framework must provide, where relevant:

- Stable IDs and versioned data contracts.
- Explicit dependencies and feature gates.
- Permission and ownership checks at the service boundary.
- Bounded configuration, input sizes, storage and per-tick work.
- Persist-before-publish writes for durable state.
- Recovery behaviour for interrupted operations; ambiguous transfers fail closed.
- Events/API hooks for other systems without direct private-state access.
- UI/command integration that calls the same service layer.
- Read-only diagnostics and acceptance criteria.
- No paid dependency or live-server mutation without explicit approval.

## The 12 shared frameworks

| ID | Framework | Shared contract | Current reusable foundations | V2 mapping | Remaining completion work |
|---|---|---|---|---|---|
| FW-01 | Module and feature lifecycle | Registration, dependency ordering, independent switches, readiness, shutdown and rollback | `PlatinumModule`, `ModuleContext`, `ModuleRegistry`, feature gates | V2-02 architecture/foundations | Complete cross-module dependency audit, lifecycle acceptance and feature ownership mapping |
| FW-02 | Identity and profiles | Stable player/NPC/content identities, ownership, progression and references | `PlayerProfile`, `ContentInstance`, identity keys, population NPC identity, companion roster | V2-02 identity/profile and V2-03 player journey | Unify NPC/companion identity contracts, migrations, owner transfer and account/project boundary rules |
| FW-03 | Data, transactions and recovery | Versioned repositories, bounded snapshots, backups, journals, idempotency and manual review | Profile storage, economy journal, setup transaction journal, population repositories, tombstone repository/journal | V2-04 foundations and V2-08 operations | Common repository conventions, cross-system recovery registry, durable transaction tests and retention policy |
| FW-04 | Permissions and registered actions | Actor-bound requests, exact permissions, role/owner checks, safe-zone/protection checks, no console impersonation | Capability service, permission system, `PopulationActionRegistry`, setup owner/approval flow | V2-08 admin/security and V2-06 interactions | Common action contract across NPCs, menus, admin tools and extension modules |
| FW-05 | Configuration and feature gates | Typed validation, safe defaults, independent switches, immutable runtime limits and approved reload | `ConfigurationEngine`, schema, setup transactions, `PopulationFeatureFlags`, `PopulationRuntimeLimits` | V2-02 architecture and V2-08 setup | Complete config ownership map, safe module-aware reload and cross-module validation |
| FW-06 | Items and economy | Item identity, ownership, currency transactions, escrow, rewards and inventory persistence | Economy service/provider/journal, content instances, marketplace, NPC inventory snapshots/deposits | V2-05 RPG/equipment and V2-07 economy/community | Shared item transfer receipts, NPC loot/extraction transaction, companion marketplace purchase/refund flow |
| FW-07 | Entity and behaviour | Entity identity, role/faction, schedules, patrols, combat policy, population limits and AI budgets | Mob profiles/behaviour, faction relations, NPC schedules/patrols, life states, Mannequin adapter/steering | V2-05 survival/creatures and V2-06 NPC/world content | Movement route coordinator, entity spawn reconciliation, combat runtime, gathering and population acceptance |
| FW-08 | Objectives and dialogue | Objective IDs, quest chains, dialogue nodes, triggers, prerequisites and rewards | Quest/dungeon/event modules and population action contracts | V2-06 quests/exploration/dungeons | Shared objective state, NPC dialogue service, idempotent reward claims and editor/API hooks |
| FW-09 | World and location | World ownership, regions, safe travel, loaded-chunk rules, instances, spawn and protection | World profiles/ownership, property claims, spawn safety, teleport services, roaming/respawn planners | V2-04 foundations, V2-06 world content and V2-07 world operations | Common region/protection adapter, instance lifecycle and route/respawn integration |
| FW-10 | Interface and interaction | Menus, commands, HUD, ownership-scoped actions, confirmation, accessibility and navigation | Platinum menu, UI service/coordinator, command framework, companion catalogue/roster menu | V2-03 player journey and V2-06 UI | Common menu state/navigation contract, mobile/controller layouts and full action/confirmation coverage |
| FW-11 | Social and shared ownership | Parties, guilds, claims, shared properties, invitations, roles and ownership transfer | Community, party/guild, property and mailbox services | V2-07 economy/ownership/community | Cross-system ownership/invitation contract and permission inheritance rules |
| FW-12 | Extension and operations | Public API, content packs, adapters, diagnostics, metrics, budgets and compatibility | Platinum API, integration registry, diagnostics, runtime health, population tick budget | V2-08 administration/developer/release | Versioned extension API, content-pack validation, metrics aggregation and release compatibility matrix |

## Current source status

- **Reusable and established:** module lifecycle, player profiles/content instances, economy transactions, configuration schema, world profiles/claims, UI coordinator, community services and public API.
- **Partially extended in V1:** population identity/behaviour/life/inventory repositories; companion acquisition/management; safe NPC action registry; population feature gates, limits, permissions and diagnostics.
- **Not yet complete as universal cross-system contracts:** unified recovery/receipt protocol, NPC movement/respawn orchestration, item extraction/loot transfer, objective/dialogue framework, common region adapter, extension content-pack contract and aggregate diagnostics.

## Delivery and batch-count rule

The 12 framework IDs are **not 12 additional batches**. Each framework is completed inside its existing V2 parent/sub-batches. A new sub-batch is added only when the feature register proves that a substantial independent implementation cannot fit safely inside the existing package.

Current V2 baseline remains **28 main batches (V2-00–V2-27) plus 12 dependency-specific sub-batches = 40 planned packages**. The framework register does not change that count. Detailed feature-by-feature reconciliation may still split broad packages where the V2 feature register requires it.

The separately approved V1 scope remains 10 Living Population/Companion packages plus 1 Emergency Respawn/Permanent Tombstones package. V1/V2 overlap is implemented once through shared frameworks rather than counted as duplicate work.

## Safety and verification

- Source-only work is permitted.
- Do not run builds, tests, compilation, CI, server operations or deployment under the current owner instruction.
- Test source may be authored but must be labelled unexecuted.
- No framework is runtime-certified until the owner separately authorises verification.
- Keep live changes read-only until the owner approves each individual change.
