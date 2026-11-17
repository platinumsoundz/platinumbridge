# PlatinumBridge V2 — Founding, Setup, Test Mode and Bedrock-First Plan

**Date:** 2026-11-16  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Active branch:** `feature/standalone-core`  
**Status:** Owner-approved planning direction; documentation only  
**Implementation status:** Not implemented as a complete feature set  
**Initial operating model:** Solo owner  
**Primary gameplay client:** Minecraft Bedrock Edition  
**Current hosting constraint:** MineKeep-managed Paper backend and Bedrock proxy

## 1. Purpose and priority

This workstream turns the existing server-profile preview, guided setup, capability, configuration-preview and protected-transaction foundations into a coherent PlatinumBridge founding experience.

It must be designed for **Bedrock-first playability**, not merely Java feature parity with a Bedrock compatibility pass at the end. The first practical target is the user's MineKeep-hosted server and MineKeep-managed Bedrock connection. The primary user experience must be usable on Bedrock mobile/touch and controller clients, while preserving Java access.

This is an extension of V2, not a greenfield setup system. Reuse existing source and contracts. Do not duplicate the feature registry, capability service, setup transaction journal, profile preview, configuration engine, onboarding or spawn/world ownership foundations.

This document records a plan. It does not claim these features are implemented, tested on MineKeep, or Bedrock-certified.

## 2. Owner decisions — fixed for this plan

- **Future collaborative voting: MIXED.** Only categories explicitly designated by the owner as safe for binding votes may apply automatically. Sensitive, high-impact, destructive, security, staff and ownership changes require owner approval.
- **Onboarding interface: BOTH.** The same setup session, questionnaire, saved progress, review and proposal model must be accessible through server console and in-game interfaces. Neither interface may create a separate configuration authority.
- **Test Mode administrative visibility: SAFE.** Participants can inspect the administrative feature catalogue, explanations and safe previews. Credentials, secrets, private player data and sensitive security material remain hidden.
- **Initial setup: SOLO OWNER.** Collaborative founding, shared ownership, co-owner powers and group-binding votes remain disabled until explicitly enabled by the owner.
- **Initial Test Mode: enabled by the planned first-run default**, subject to explicit owner confirmation and clear mode indication.
- **Kingdom Hub:** planned guided starting/founding location. It becomes the normal spawn after initial setup is accepted.
- **Ender Chest:** basic player access, not a VIP-gated convenience feature. Preserve the future VIP framework without restricting this basic access.
- **Approval model:** read-only/preview by default; the owner approves each individual effective configuration change through the existing protected setup flow. No bulk implicit approval.

## 3. Unified first-start setup assistant

### 3.1 Interfaces

The same setup assistant must be available through:
1. **Console onboarding**, allowing the owner to begin before joining.
2. **In-game onboarding**, designed around Bedrock touch/controller usability and also usable by Java players.

Both interfaces must use one authoritative session and questionnaire model. Progress must be saved and resumable across interface changes and server restarts. The first player to join must never automatically become permanent owner.

The configured owner identity must be established through an explicit secure process. Console ownership bootstrap and in-game owner verification must not trust first-join order, player-provided names, or unverified Bedrock username prefixes.

### 3.2 Questionnaire scope

The questionnaire should cover:
- server type/profile (Survival/SMP, RPG, towns/kingdoms, factions, Hardcore/seasonal, Prison, Skyblock/OneBlock, Creative, minigames or Custom);
- intended audience and gameplay style;
- enabled gameplay systems and feature availability;
- economy, currencies, trading and market rules;
- world profiles, world ownership, regions and spawn;
- Kingdom Hub layout and starting journey;
- Test Mode and normal-mode unlock/progression rules;
- staff roles, capability boundaries and moderation;
- accessibility and Bedrock/Java client presentation;
- future collaboration preferences (recorded but disabled initially).

Answers use a single canonical schema, with validation, review, defaults and an explicit owner confirmation step. Questionnaire answers produce a proposal; they are not themselves permission grants or approvals.

### 3.3 Resume and recovery

- Save questionnaire progress durably.
- Allow console-to-game and game-to-console continuation.
- Resume safely after interruption or restart.
- Keep a clear distinction between draft, preview, approved, applying, applied, rolled back and recovery-required states.
- Do not silently reset player data or server state when rerunning the wizard.
- Re-running setup must be an explicit new proposal against the current configuration, not an automatic reset.

## 4. Safe administrative Control Catalogue

The catalogue is a **read-only discoverability and explanation layer**, not a permission bypass. It should expose useful descriptions of:

- player settings and personalisation;
- moderator tools and case workflows;
- administrator controls and economy administration;
- owner settings and server configuration;
- roles, capabilities, VIP and unlock rules;
- world, region, spawn and lifecycle management;
- diagnostics, readiness, health and performance.

Each entry should describe:
- purpose and expected effect;
- normal controlling role;
- whether it is implemented, enabled, disabled, unavailable, conditional or planned;
- dependencies and host/client limitations;
- reversibility and risk classification;
- whether a safe preview is supported;
- the approval and permission required for execution.

### 4.1 Separate access stages

Keep these stages distinct in both the model and UI:

1. **View** — inspect an explanation and safe status.
2. **Preview** — inspect a non-mutating proposed effect.
3. **Vote** — express a preference in a founding poll.
4. **Approve** — an authorised owner accepts an individual proposal.
5. **Execute** — the system performs a permitted, validated operation.

Test Mode may expose View and safe Preview. It does not grant moderation, administration, developer or owner capabilities. Voting does not grant approval. Approval does not bypass execution-time permission checks.

Do not display secrets, credentials, tokens, private player records, private reports/evidence or sensitive security details in the public catalogue. Use redacted descriptions and safe aggregate information where appropriate.

## 5. Isolated Test Mode

Test Mode must use a logically isolated test environment/data namespace. It must not temporarily overwrite or contaminate real player records.

Isolate at least:
- balances, currencies, bank/savings records and transaction journals;
- inventories, item ownership, item provenance and mailbox parcels;
- purchases, sales, auctions, trades, business stock and property/rent;
- levels, XP, abilities, achievements, unlocks and progression;
- claims, homes, world ownership and test-world changes;
- test rewards, receipts, statistics and analytics.

Test Mode can temporarily expose test gameplay and progression-locked/VIP-preview features to ordinary participants, but it must not grant admin or moderator powers. Administrative settings remain catalogue-only unless the viewer independently has the relevant permission.

Requirements:
- owner-only global mode switching;
- clear, persistent Test Mode indicator in Bedrock-usable UI and chat;
- confirmation before switching modes;
- record who started/ended a test session, when, and what test data/actions occurred;
- survive restart and recover safely from interrupted mode transitions;
- retain test records separately for review;
- never merge test balances, items, purchases, permissions or progression into Normal Mode;
- Normal Mode restores the real saved state exactly as it was before testing;
- define test-world boundaries and prevent destructive test actions from reaching production worlds.

If full isolation cannot be proven for a subsystem, that subsystem must remain unavailable in Test Mode rather than falling back to real player data.

## 6. Future collaborative founding and voting

Collaborative founding is a future optional mode. It is disabled in the initial solo-owner setup.

### 6.1 Kingdom Hub journey

1. Invited participants arrive at the founding hall.
2. A guide explains the process and role boundaries.
3. The founder starts the questionnaire.
4. All participants see the same question and options.
5. Participants discuss and submit votes.
6. Results and participation are displayed on the founding summary board.
7. The owner reviews proposals and any binding-vote outcomes.
8. Required owner approvals are collected.
9. The protected setup transaction applies approved settings.
10. The founding board records the server identity and accepted founding decisions.
11. The hall transitions into the normal Kingdom Hub/spawn experience.

### 6.2 Shared voting contract

Questions use letter identifiers and options use numeric identifiers, for example `A 3`. Voting must be available through:
- chat input;
- commands;
- interactive menus/forms when supported by the actual Bedrock route.

All interfaces must use the same vote service and canonical ballot state.

Recommended defaults:
- configurable 30–60 second voting window;
- 10-second remaining-time reminder;
- vote changes allowed until close;
- abstention supported;
- no vote is not an implicit vote for the default;
- show counts and participation;
- ties trigger a revote or preserve the existing default;
- record question, options, eligibility, ballot changes, close result and resulting proposal.

### 6.3 Mixed authority model

The owner explicitly classifies which setting categories may use binding votes. All others are advisory or require owner approval.

- Low-risk presentation/preferences: may be binding if enabled by owner.
- Server profile and gameplay selection: binding only within owner-approved limits.
- Economy, progression, trading and player-impacting rules: owner approval unless specifically allowlisted for binding.
- Staff appointments, permissions, ownership, security and credentials: owner-controlled; never changed by ordinary binding vote.
- Destructive world operations, restore/delete/reset and production data operations: explicit owner approval plus safety checks; no ordinary player execution.

A group vote may recommend or select a configuration value; it does not create a co-owner, administrator or moderator.

### 6.4 Future roles

- Founder/Owner — final authority and approvals.
- Founding Participant — eligible to discuss and vote.
- Player — ordinary gameplay.
- Moderator — only explicitly granted moderation capabilities.
- Administrator — only explicitly granted administrative capabilities.

No role is granted merely because a player joined first, participated in founding, or won a vote.

## 7. Bedrock-first product and interface requirements

Bedrock usability is a first-order product constraint. The system must remain playable on supported Bedrock mobile and controller clients, not only Java desktop.

### 7.1 Interaction principles

- Prefer clear tap/click/select interactions, concise text and predictable navigation.
- Support touch and controller focus/navigation; avoid requiring mouse precision or keyboard-only operation.
- Keep chat and command alternatives for important actions, especially when an interactive Bedrock UI is unavailable.
- Use short menus, clear back/close actions, confirmation for risky operations and readable status indicators.
- Avoid making critical gameplay dependent on Java-only keybinds, off-hand assumptions, unsupported client-side mechanics or Java inventory behaviour that has not been tested on Bedrock.
- Keep server-authoritative gameplay and transactions on Paper; clients must not be trusted to decide balances, damage, permissions, rewards or ownership.
- Use vanilla-compatible items and interactions as the first choice. Custom Bedrock items, models, entities, sounds and resource packs are separate deliverables requiring matching assets, mappings and delivery support.
- Declare per-feature Java and Bedrock capability, fallback and acceptance status. Never label a feature Bedrock-compatible solely because Geyser permits connection.

### 7.2 UI renderer strategy

Use a server-authoritative UI model with platform-aware presentation adapters:
- common UI intent/state and action identifiers;
- Java inventory/menu renderer;
- Bedrock-friendly renderer/fallback;
- chat/command fallback;
- optional Bedrock forms only when the actual MineKeep-managed Geyser/Floodgate route exposes a supported way for the backend plugin to send them.

Do not hard-depend on Geyser/Floodgate classes in core. The existing platform resolver safely reports UNKNOWN until a supported provider can identify the client. UNKNOWN must degrade to conservative vanilla-compatible UI.

Do not assume that a Java chest GUI is equally usable on every Bedrock device. Prototype and test actual interactions on the primary Bedrock client before adopting a menu pattern as a required workflow.

### 7.3 Bedrock acceptance target

The existing Bedrock architecture document identifies Bedrock on the Samsung Galaxy S23+ as the primary test client. Retain that as the first mobile acceptance target unless the owner changes it.

Test at minimum:
- joining through the normal MineKeep Bedrock address/port;
- identity/platform detection and reconnect;
- touch and controller menu navigation;
- chat, command and text-entry alternatives;
- setup questionnaire and saved progress;
- Test Mode indicators and safe catalogue navigation;
- vote submission/change/abstain/result;
- inventory, trade, shop, auction, mailbox and receipt workflows;
- combat, movement, interaction, HUD and world transitions;
- resource-pack prompts and custom item appearance only when that delivery path is available.

Record device, Bedrock client version, server backend version, Geyser/Floodgate versions where obtainable, and pass/fail evidence. Java testing remains required but does not substitute for Bedrock acceptance.

## 8. MineKeep hosting constraints and assumptions

The current provider is MineKeep. The existing compatibility record says the MineKeep-managed Geyser/Floodgate proxy is global and should not be installed again as backend server plugin JARs. Do not assume backend SFTP/dashboard access grants proxy filesystem or configuration access.

Known repository context:
- MineKeep-managed Bedrock proxy with Geyser/Floodgate handled globally, according to the supplied startup-log evidence.
- The repository's configured build target is Paper API 26.1.2 build 74 / Java 25. This is a compile target, not proof of the exact live MineKeep backend version/runtime.
- MineKeep documents server/plugin management through its dashboard.
- Bedrock resource-pack delivery and Geyser custom mappings require a verified route; do not assume the backend can write proxy pack/mapping folders or install proxy extensions.
- MineKeep resource-pack URL whitelist and direct-download requirements must be checked before depending on custom packs.
- No automatic proxy edits, plugin installation, port changes, live configuration changes or deployment are authorised by this plan.

### 8.1 Practical implementation boundary

Prioritise features that work using the Paper backend and ordinary server-side APIs:
- vanilla items and blocks;
- server-side inventories and authoritative services;
- chat and commands;
- conservative menu patterns validated on Bedrock;
- standard Paper world/player APIs;
- server-local persistence and transactions.

Treat these as conditional until verified on MineKeep:
- Bedrock forms sent from the backend;
- Geyser API/platform identification from the backend;
- custom item/block mappings;
- custom Bedrock resource-pack delivery;
- custom entity presentation;
- proxy-level extensions, routing, shared state or configuration;
- multi-server transfer and global transactions.

If MineKeep does not expose a required proxy capability, choose a backend-compatible fallback or defer that feature. Do not design core gameplay around access the host may not provide.

### 8.2 MineKeep runtime evidence gate

Before a feature is declared supported, capture the actual MineKeep backend Paper version/build and Java runtime, Bedrock client version, and available proxy bridge versions/capabilities. Reconcile these with the Gradle compile target. Run on a disposable/test environment where possible. Do not infer runtime compatibility from the build file or old log alone.

## 9. Existing V2 foundations to extend

The source audit has confirmed these relevant foundations:
- `ServerSetupTransactionExecutor`: protected owner-only setup transaction, validation, backup, journal, audit and rollback/recovery states.
- `ServerSetupWizardSession` and `handleSetupWizard`: limited in-game owner-only draft for server profile, spawn and respawn.
- `ServerPresetPreviewBuilder`: read-only profile/module/dependency/feature/world/menu impact preview.
- `ConfigurationEngine`: configuration preview and narrow setup reload policy.
- `CapabilityService`: named capability/permission registry, including admin, moderator and developer capabilities.
- `PlayerProfileModule`: player onboarding/profile foundations.
- Existing feature registry, module readiness diagnostics, spawn/world ownership and HUD/UI foundations.
- `ClientPlatform` / `ClientPlatformService` abstractions and optional platform provider boundary.
- Bedrock pack manifest/archive utilities; these do not generate final textures/models/mappings, upload assets or configure MineKeep.

Extend these. Do not create duplicate setup transactions, permission authorities, profile registries, UI state systems or platform resolvers.

## 10. Gaps and planned work packages

| Work package | Scope | Status |
|---|---|---|
| FND-01 Unified setup session | Persistent questionnaire shared by console and in-game | Source implemented on `feature/standalone-core`; local build/test and runtime acceptance pending |
| FND-02 Full setup questionnaire | Server type, features, economy, world, roles, Test Mode and review | Initial canonical questionnaire source implemented; proposal-only; local build/test and runtime acceptance pending |
| FND-03 Safe Control Catalogue | Read-only descriptions, roles, state, risk and safe previews | Initial read-only catalogue source implemented from existing registries; local build/test and runtime acceptance pending |
| FND-04 Isolated Test Mode | Separate test data namespace and owner-only switching | Planned; no complete isolation verified |
| FND-05 Shared voting engine | Common ballot state for chat, command and interactive UI | Planned |
| FND-06 Mixed approval policy | Owner-configured binding categories and protected owner approvals | Planned |
| FND-07 Kingdom Hub founding journey | Guide, board, results and transition to normal spawn | Planned; spawn/hub foundations exist |
| FND-08 Bedrock-first UI acceptance | Touch/controller patterns, fallbacks and MineKeep test evidence | Ongoing cross-cutting requirement |

### 10.1 First implementation batch — source status

FND-01 and the initial FND-02 questionnaire slice have now been added to `feature/standalone-core`:

- One durable setup draft is shared by the configured owner in-game and server console.
- Drafts are stored under the plugin data directory with bounded, versioned binary records, atomic replacement, strict validation and fail-closed handling for malformed or linked files.
- Draft progress survives a server restart and can be resumed from either interface. Drafts expire after 30 days; the owner can cancel and explicitly start a fresh draft.
- The configured owner UUID remains the authority. The first player to join is never promoted. Console use requires `core.setup.owner-uuid` to be set to the intended owner's Minecraft UUID first.
- The initial questionnaire records audience, gameplay style, feature direction, economy, world layout, Kingdom Hub, Test Mode, staff model, client priority, collaboration and accessibility preferences.
- Answers are saved planning inputs and shown in the read-only preview; they are not yet mapped into module or gameplay configuration proposals. The existing per-setting approval and protected transaction path remains separate; questionnaire answers do not enable features, grant roles, change worlds or alter player data.
- Bedrock-facing interaction uses chat/commands as the dependable baseline. No Geyser/Floodgate forms or MineKeep proxy capability is assumed.
- FND-03 adds a paginated `/platinum setup catalogue` view with category filters and command suggestions. It combines registered capabilities, module states and feature states; it omits permission-node values, private player data, exception details and execution actions. No per-entry safe preview is claimed.

This is source implementation only. No Gradle build, tests, Paper runtime, Bedrock device acceptance, MineKeep operation, deployment, merge or release has been performed for these commits.


### 10.2 FND-04 — Test Mode isolation gate foundation

A fail-closed source contract has now been added:

- `TestModeIsolationRegistry` enumerates the persistence and authority boundaries that must be isolated or explicitly unavailable in Test Mode: player profiles, progression/unlocks, wallets/currencies, economy journals/receipts, inventory/item ownership, trades/escrow, marketplace/auctions/shops, mail/parcels, businesses/stock, property/claims/rent, world/spawn state, rewards/achievements, statistics/analytics, permissions/feature unlocks, and owner-tester profile/balance mutations.
- Every subsystem starts as `UNVERIFIED`. A completed assessment requires a non-empty evidence/reason string. A subsystem can instead be explicitly marked `DISABLED_IN_TEST` when a safe isolated adapter does not exist.
- The gate is ready only when every listed subsystem is either `ISOLATED` or `DISABLED_IN_TEST`. Resetting any subsystem to `UNVERIFIED` blocks readiness again. Snapshots are immutable. The registry also exposes an explicit `requireActivationReady()` assertion that throws with the unresolved subsystem list; callers must use this rather than interpreting partial results as permission to activate.
- This registry is a readiness contract only. It is not wired to a global mode switch, does not redirect any existing store, does not create isolated namespaces, and does not make current gameplay data safe. Test Mode remains unavailable.

**Important existing live-data hazard found during the audit:** `PlayerProfileModule` currently has an owner-tester path that can attach elevated tester permissions and mutate the owner's real saved profile progression and native economy balance when the configured owner joins (guarded by `core.tester.enabled`, whose code fallback is enabled). This was not an isolated Test Mode. The automatic join-time profile progression and native economy top-up mutations have now been removed from the owner join path. The owner permission attachment remains controlled by the existing owner identity and tester configuration, but joining no longer changes live progression, unlocks or balance. The legacy restore/reconciliation command remains available for older tester sessions. This reduces the immediate live-data hazard but does not create isolated test data or satisfy the Test Mode isolation assessment; the owner-tester subsystem remains unverified until all related state and permission boundaries are audited.

The gate tests cover default blocking, explicit isolation/disable assessments, reset-to-unverified behaviour, required evidence and immutable snapshots; an explicit `requireActivationReady()` assertion throws with unresolved boundaries. They have been added but not executed. The owner join path no longer tops up or rewrites live profile progression. No build or runtime acceptance is claimed.


### 10.3 FND-04B — first persistence-path audit

The first source-path audit confirms that current persistence is distributed across existing live stores; there is no shared Test Mode namespace or universal store-routing abstraction today. These paths are evidence of current live storage, not proof of isolation:

| Existing source area | Confirmed live persistence boundary | Test Mode status |
|---|---|---|
| Native economy | `economy/balances.yml` plus `economy/transactions.log` and backup/recovery files | Unverified; both balances and idempotency journal need a separate test store |
| Player profiles | `profiles/<player-uuid>.yml`, backups and `profile-exports` | Unverified; load/save/export must use a separate test profile, not the live profile cache |
| Owner tester | `owner-tester-state.yml`, profile export/restore point, live profile service and native economy service | Unverified and a live-data mutation hazard; tester permissions/progression/balance top-up are not a test namespace |
| Community | `community/community.yml` (social relationships, guilds, parties, mail and related records) and separate moderation persistence | Unverified; private reports/moderation evidence must not be exposed to ordinary Test Mode participants |
| Guild storage/banking | Guild storage file and `guild-bank/requests.yml` journal | Unverified; must isolate both item payloads and request/transaction evidence |
| Properties | `properties/properties.yml` | Unverified; claims/homes and world references need isolated test ownership and a test-world boundary |
| Player trading | `trade/escrow.yml` | Unverified; escrow item payloads and recovery state require separate storage |
| Marketplace | `marketplace/marketplace.yml` | Unverified; listings, offers, receipts, escrow and item delivery cannot touch live data |
| Native shop | `shop/purchases.yml` and `shop/sales.yml` | Unverified; purchase/sale journals and inventory mutations require isolation |
| Tombstones | Dedicated tombstone directory with per-record files and backups | Unverified; death inventories and retrieval actions must remain separate |
| Dungeon runs/instances | `dungeons/runs.yml` and `dungeons/instances.yml` plus world provider/lease state | Unverified; test instances must not point at or mutate production worlds |

This is a first-pass source audit, not a complete inventory of every persistence owner. Other stores, including rewards, achievements, skills, gathering, quests, event state, world data, population/NPC state, companion state and external plugin-owned data, still require exact path and transaction tracing. A directory name alone is not an isolation boundary: every reader, writer, cache, recovery routine, scheduled task, cross-service transaction and restart path must share the same selected scope.

The current implementation must not attempt a partial mode switch by changing only the economy or profile path. A mode transition is unsafe until every active subsystem has a tested scope-aware adapter, or is explicitly disabled in Test Mode, and world/external-plugin boundaries are proven.


### 10.4 FND-04C — expanded persistent-gameplay boundary inventory

The source inventory was expanded beyond the initial economy/community/marketplace pass. Additional persistent owners include:

| Source area | Confirmed persistence location or ownership | Test Mode status |
|---|---|---|
| Companion purchases | `adventure/companion-purchases.yml` | Unverified; purchase journal, companion roster and any item/currency effects must be scoped together |
| Atlas exploration | `atlas/rewards.yml`, `atlas/waypoints.yml`, `atlas/discoveries.yml` | Unverified; discovery, waypoint and reward state must not leak between modes |
| Population/NPC state | `population/` repositories for NPC records, inventories and life states | Unverified; NPC state, held items, extracted resources and generated entities need test-world ownership |
| World events | `events/director.yml` | Unverified; scheduled/active events and reward claims need isolated state |
| Forge compensation | Dedicated forge compensation journal (path supplied by its owning service) | Unverified; item compensation and replay protection need a separate journal |
| Boss/endgame stewardship | Per-boss stewardship ledger under the plugin data directory | Unverified; boss lifecycle and reward/claim state need isolation |
| Moderation/audit | Separate audit storage and moderation store | Unverified; sensitive staff evidence must remain private and should generally be disabled in ordinary player Test Mode |
| Tombstone transactions | Tombstone records plus a separate tombstone transaction journal | Unverified; item recovery, claim and transaction records must be scoped together |
| Dungeon instances | Run, lease and return stores plus the world provider | Unverified; test instances must never use production worlds or production player inventories |

The isolation registry now explicitly includes companion purchases/rosters, forge compensation, exploration/discovery, population/NPC state, world events, boss stewardship/endgame state, audit/moderation, death recovery/tombstones, dungeon instances/world lifecycle, skills/gathering/quests/loadouts, and external plugin/generated-world state. All new entries begin `UNVERIFIED` and block readiness.

This is still an inventory of source-owned boundaries, not a claim that every path or side effect has been traced. Service constructors, caches, delayed tasks, item metadata/PDC, Bukkit world files, vanilla player inventories/ender chests, external economy providers, other plugins, and recovery/reconciliation paths need an explicit end-to-end scope decision. The test-mode implementation must not infer isolation merely because a YAML file lives in a separate directory.

## 11. Recommended implementation order

1. Finish and document existing V2-07 setup/spawn foundations; retain owner-only protected approval.
2. Build the unified persistent questionnaire/session across console and in-game.
3. Build the safe administrative catalogue from the existing capability and feature registries.
4. Complete FND-04 by auditing every live store and transaction path, implementing genuinely separate test namespaces/adapters or disabling each unsupported subsystem, and only then connect an owner-confirmed mode switch. The current readiness registry alone is not sufficient to activate Test Mode.
5. Connect reviewed proposals to the existing protected setup transaction.
6. Implement the shared voting service, initially disabled and advisory by default.
7. Add owner-configured mixed binding categories and audit trails.
8. Build the Kingdom Hub founding presentation and post-setup transition.
9. Complete MineKeep Bedrock mobile/controller acceptance for each vertical before calling it playable.
10. Only then consider enabling collaborative founding on a server where the owner explicitly chooses it.

## 12. Acceptance and release gates

- Console and in-game interfaces resume the same durable questionnaire.
- First join cannot claim owner identity.
- Catalogue visibility never grants action permissions.
- Test data cannot leak into Normal Mode; interrupted transitions recover safely.
- Normal player data remains byte-for-byte/logically unchanged by test activity, as appropriate to the store.
- Votes are auditable; no-vote and abstain are distinct; changes close at the deadline.
- Binding votes cannot exceed owner-approved categories.
- Destructive and privileged actions retain explicit permission and owner-approval checks.
- Critical flows are usable with Bedrock touch/controller and have chat/command fallbacks.
- MineKeep's actual backend and proxy capabilities are recorded, not assumed.
- Custom packs/mappings/forms are enabled only after their actual MineKeep delivery/API route is proven.
- Paper runtime, Bedrock client, Java client, restart/recovery and player acceptance evidence are recorded separately.

## 13. Non-authorisations and safeguards

This plan does not authorise source changes, server deployment, MineKeep dashboard/SFTP changes, proxy changes, Geyser/Floodgate installation, resource-pack publication, world edits, data migrations, paid services, release, merge or production configuration changes.

The owner retains individual approval over each effective configuration change. The initial deployment remains solo-owner with collaborative founding disabled.

---
**Decision record:** Mixed future voting; console + in-game onboarding; SAFE administrative visibility; solo-owner initial setup; Bedrock-first playability; MineKeep as the current hosting constraint.


### FND-04F — Native and cross-cutting boundary expansion (2026-11-16)

The source audit has expanded beyond plugin-owned YAML/ledger stores. The isolation registry now includes explicit blockers for native Minecraft player data/ender chests, world chunks/generated world files, server configuration/setup approvals, resource-pack/client delivery, scheduled tasks/caches/in-memory state, and external economy/network provider state.

Additional store owners reviewed include companion purchases, audit JSONL, Atlas reward/waypoint/discovery, Forge compensation, population extraction/NPC repositories, boss stewardship, guild storage/bank requests, moderation, property cache/recovery, setup approval/audit/transaction/config backup, shop order/sale ledgers, and spawn-village blueprints. See [FND-04F Native and Cross-Cutting Test Mode Boundary Audit](FND-04F_NATIVE_AND_CROSS_CUTTING_TEST_MODE_BOUNDARY_AUDIT_2026-11-16.md) for the source-owner table and remaining implementation gates.

These are blockers, not proof of isolation. All entries remain unverified; no subsystem has been marked isolated or disabled, and Test Mode remains unavailable. The next step is to complete the writer/reader/cache/task/recovery/compensation map and define immutable per-operation scope before implementing any storage routing. Native player/world state and external providers require a separate disposable environment or must be disabled in Test Mode.


### FND-04H — immutable operation scope (2026-11-16)

Added `TestModeStorageScope`: a LIVE scope has no test-session identity; a TEST scope requires a unique session UUID and a separate namespace segment. Invalid combinations are rejected. The intended architecture is to capture this scope once at operation start and pass it through stores, caches, delayed tasks, journals, compensation and recovery.

This is a contract-only foundation. No current store or service consumes it, no directory/router is created, and it does not prove isolation. All Test Mode boundaries remain unverified and activation remains blocked. Focused tests were added but have not been run.


### FND-04I — first scope-aware store adapters (2026-11-16)

Added `TestModeStoragePaths` and scope-aware constructor overloads to `DiscoveryStore`, `AtlasWaypointStore` and `AtlasRewardLedger`. Existing constructors preserve LIVE paths. Explicit TEST scopes resolve under a unique session directory; tests cover traversal rejection and isolation between live and multiple test sessions.

The Explorer module still uses the LIVE-default constructors. No module-wide scope provider, mode switch or activation path exists. Atlas therefore has a tested-in-source adapter design slice, not a completed or active Test Mode subsystem. Its registry entry remains unverified. The tests have not been executed.


### FND-04J — module-wide scope propagation (2026-11-16)

`ModuleRegistry` can now be constructed with one immutable `TestModeStorageScope`; it passes the same scope to every `ModuleContext`. Existing constructors preserve LIVE as the default. `ExplorerModule` uses the captured context scope for its three Atlas stores. The normal Platinum bootstrap still constructs the registry with the LIVE default, so the current server remains LIVE-only and has no Test Mode activation path. A focused MockBukkit test was added but not run.

This is the first module-level propagation seam. It does not yet prove isolation for other modules, their player/world mutations, tasks, shared profiles, external providers or recovery.


### FND-04K — companion and population journal scope adapters (2026-11-16)

Added TEST-session path support to the companion purchase and population extraction journals and passed the captured module scope into their constructors. Added tests for separation across LIVE and TEST sessions. The Adventure and Population modules now refuse to enable when given a TEST scope because the journals alone do not isolate player profiles, entity/inventory state, NPC repositories, world mutations or recovery. Their gameplay is therefore fail-closed under TEST scope until those complete boundaries are addressed. No tests/build/runtime acceptance was performed.

### FND-04L — Forge compensation scope adapter (2026-11-16)

Forge compensation storage now supports the captured operation scope and ForgeModule disables the entire Forge gameplay module in TEST scope until profile, wallet, inventory, item identity and recovery state can all be isolated. Focused source tests cover journal separation. The compensation journal alone does not make Forge safe; no isolation claim or runtime acceptance is made.

### FND-04M — world-store path scoping and module guards (2026-11-16)

Spawn-village blueprint/backup storage and property claim storage now resolve through the captured scope. Both corresponding modules fail closed under TEST scope because their world mutations and related entity/player state are not isolated. A property-store separation test was added. This does not make either world subsystem safe to activate in Test Mode.

### FND-04N — global Test Mode activation barrier (2026-11-16)

ModuleRegistry rejects TEST scope until every required boundary has a durable evidence-backed assessment and the activation gate is integrated. Existing constructors remain LIVE by default. This prevents any module graph from starting in TEST while unscoped modules or external state could still mutate LIVE data. A focused rejection test was added but not run.

### FND-04O — shop ledger scope adapter (2026-11-16)

Shop order and sale ledgers now use the captured module scope. ShopModule disables all shop functionality in TEST scope because wallet, inventory, item delivery, auto-sell and recovery paths remain unisolated. Added a store-separation test; not executed.

### FND-04P — player profile storage scope (2026-11-16)

Player profile records, backups, temporary writes and exports now use the captured storage scope. Focused tests cover separation across LIVE and multiple TEST sessions. PlayerProfileModule remains fail-closed under TEST because owner identity, tester permissions, import/export/reconciliation and lifecycle side effects have not been isolated.

### FND-04Q — native economy storage scope (2026-11-16)

Native balances, transaction journal and recovery files now support per-session storage scope. EconomyModule disables itself in TEST scope until audit, profile-linked transfers, risk monitoring and external-provider state are isolated. Focused source tests cover balance and receipt separation; they have not been run.

### FND-04R — audit log storage scope (2026-11-16)

AuditLogService and AuditModule now route append-only audit files through the captured storage scope. A focused test covers separation between LIVE and independent TEST sessions. Setup approval, moderation, owner/security and external audit boundaries remain separately unverified.

### FND-04S — community storage scope (2026-11-16)

The main community and moderation documents now resolve using the captured scope, with a focused document-separation test. CommunityModule remains disabled in TEST because the wider guild, party, mail, moderation, settlement, banking, treasury and delayed-task graph is not isolated.

## FND-04T — trade, marketplace, guild-bank and tombstone transaction storage scope — 2026-11-16

Added captured-scope path resolution for the player trade escrow ledger, marketplace ledger and Guild Bank request journal. `PlayerTradeService` now uses the scope carried by its `ModuleContext`; `GuildBankService` receives the same immutable scope from `MarketplaceModule`. Existing LIVE paths remain unchanged.

`TradeModule` and `MarketplaceModule` explicitly refuse TEST startup. This is required because the transaction paths still touch server-managed player inventories and item PersistentDataContainer markers, `Player#saveData`, marketplace mail/parcels, economy settlement, guild treasury state, delayed settlement and restart recovery. A scoped YAML journal alone is not enough to isolate those effects.

`TombstoneRepository` and `TombstoneTransactionJournal` now provide explicit scope-aware constructors while preserving LIVE-default constructors. Added `TombstoneScopedStorageTest` for record and transaction-journal separation between LIVE and a distinct TEST session. This is storage-adapter support only: there is no integrated tombstone gameplay module or proof that player inventory, world marker/block state, delivery and recovery are isolated.

No subsystem is marked ISOLATED by this batch. The global `ModuleRegistry` TEST-scope barrier remains unconditional. Tests were added but not executed; no build, runtime, Bedrock or MineKeep verification was performed.


## FND-04U — dungeon history, return anchors and challenge moderation scope — 2026-11-16

Added explicit scope-aware constructors for `DungeonRunStore`, `DungeonInstanceReturnStore` and `PlayerChallengeGovernance`. Their primary, backup and temporary files now resolve beneath the captured TEST session namespace while preserving the historical LIVE paths. `QuestModule` passes its immutable `ModuleContext` scope to these stores and refuses to start quests, dungeons, arenas and endgame in TEST scope. The guard runs before challenge-store loading, dungeon recovery and orphan-entity cleanup.

Added `DungeonScopedStorageTest` covering separation of run history, instance return anchors and player-created challenge governance between LIVE and two independent TEST sessions.

This does not isolate the actual Bukkit world, player inventories, entity/PDC state, profile/quest rewards, NPCs, scheduled callbacks or external instance/world providers. The dungeon wave activity uses loaded server terrain and shared player/profile state; no isolated disposable dungeon world is available from this work. The quest/dungeon module remains disabled in TEST and no isolation status is promoted. The global `ModuleRegistry` TEST barrier remains unconditional. Tests were authored but not run; no build or runtime verification was performed.


## FND-04V — event director and boss stewardship scope; survival module guard — 2026-11-16

Added scope-aware storage to `EventDirectorStore` for event schedules, participation and reward claims. `SurvivalModule` passes its captured context scope to the store and now blocks TEST startup before loading event history, initialising player survival state, registering recipes/listeners or scheduling world/event tasks. This is necessary because survival effects, medical stations, event mobs/drops, player state and event rewards are not isolated.

Added scope-aware constructors through `BossStewardshipLedger`, the Dragon/Wither ledger facades and their endgame services; `QuestModule` passes the captured scope to those services. The wider QuestModule remains fail-closed in TEST as recorded in FND-04U, so this does not enable boss progression or world interaction in Test Mode.

Added `EventDirectorScopedStorageTest` for separation of event schedule/reward-claim storage between LIVE and independent TEST sessions. No boss or event subsystem is marked ISOLATED: actual world state, player state, spawned entities, item drops, event reward/profile effects and scheduled work still require end-to-end isolation and acceptance. The global `ModuleRegistry` TEST barrier remains unconditional. Tests were authored but not run; no build/runtime verification was performed.


## FND-04W — bootstrap-owned gameplay and task lifecycle boundary — 2026-11-16

A second bootstrap audit found important gameplay services that sit outside the registered module graph. `TombstoneService` is created in the global events bootstrap and directly captures vanilla death drops, writes durable tombstone records, places protected world markers and restores items into vanilla player inventories. It now receives the exact immutable `ModuleRegistry.storageScope()` value and rejects TEST scope until vanilla player data, world marker state and claim/restart recovery can be isolated. A focused pure guard test covers LIVE acceptance and TEST rejection.

`TeleportCountdownService` also receives the registry scope. It refuses to begin player/world teleport operations in TEST scope; a focused guard test covers both scope outcomes. This prevents shared-world movement from silently crossing the Test Mode boundary.

The plugin now constructs `ModuleRegistry` immediately after configuration loading, before legacy mechanics, rewards, progression bootstrap and dungeon recovery. Its immutable scope is then passed to the dungeon instance bootstrap, which explicitly skips loading the LIVE lease registry or creating a world provider under TEST scope. This closes an ordering hole where live gameplay bootstrap could run before the registry's global TEST barrier had a chance to reject activation. `ModuleRegistry.storageScope()` is now the single scope accessor for bootstrap-owned services as well as registered modules.

**Remaining bootstrap gap:** the two-argument `ModuleRegistry` constructor still defaults to LIVE, and no owner-controlled Test Mode selector or durable activation workflow exists. Legacy `MechanicsManager`, `RewardsManager`, progression services, menus, player quality-of-life and several global command/event services still need explicit scope-aware review before a future TEST scope can be selected. The unconditional registry TEST barrier remains in place; this batch does not enable Test Mode.

**Task ownership audit:** module-owned timers/delayed work should use `ModuleContext` so partial startup rollback and module shutdown cancel them. The source scan also found older direct scheduler paths in legacy mechanics, menus, quest dialogue, spawn/community callbacks and mob-profile callbacks. Marketplace join recovery and player-trade retry recovery were rechecked in the current source and already use their owning `ModuleContext`; they are not counted as outstanding escapes. Some global services have their own `AutoCloseable` shutdown owners (UI, audit and runtime health); the remaining direct callbacks still need explicit task handles, failure handling and cancellation. This list is a follow-up audit inventory, not a claim that every callback has been migrated. Tests were authored but not run; no build, runtime, Bedrock or MineKeep verification was performed.



## FND-04AC — scheduler ownership source recheck — 2026-11-16

A follow-up source read corrected the outstanding-task inventory above. The following paths already use their owning `ModuleContext` and should not be counted as unowned scheduler escapes:

- `QuestService` dialogue continuations and quest task scheduling.
- `SpawnVillageService` delayed work and repeating block-application jobs.
- `CommunityService` chat and social callback scheduling.
- `MobProfileModule` entity refresh and nameplate scheduling.
- Marketplace join recovery and player-trade retry recovery, as already noted above.

The current source pass then added explicit task ownership/close handling for the outstanding global UI paths:

- `PlayerQualityOfLife`: the repeating task and both one-shot join/food feedback tasks are cancelled on disable.
- `PlatinumMenu`: all six scheduler call sites route through one tracked task owner; `close()` cancels outstanding tasks, clears pending chat state and unregisters listeners. `Platinum.onDisable()` invokes it.
- `FeedbackCentre`: the asynchronous chat handoff is tracked; `close()` cancels it, clears pending state and unregisters listeners. `Platinum.onDisable()` invokes it.

The remaining known legacy boundary is `MechanicsManager` listener registration and its handler lifecycle (no direct scheduler call was found in the eight handler files during this pass). Its bootstrap remains LIVE-only. Other global services still need a repository-wide callback/API scan before the task inventory can be called complete.

This correction supersedes the older wording that described Quest, SpawnVillage, Community and MobProfile callbacks as outstanding direct scheduler paths. It does not claim every asynchronous callback across the plugin has been audited. Tests/build remain unexecuted; no runtime verification was performed.


## FND-04X through FND-04AH — consolidated follow-up — 2026-11-16

Since FND-04W, the following source-only safeguards have been added:

- **Command control plane:** `TestModeCommandPolicy` permits only owner setup-session actions (`start`, `resume`, `status`, `answer`, `preview`, `cancel`, `catalogue`) and the safe setup catalogue. Separate diagnostics roots are deliberately blocked because their existing output is not redacted for Test Mode. `PlatinumCommand` applies this before dispatching any command route. Focused policy tests were added but not run.
- **Global bootstrap:** TEST scope skips legacy mechanics/reward manager startup, legacy progression services, global event/death/teleport listeners, Feedback Centre, player quality-of-life and the inventory menu. Progression gameplay module registration is also LIVE-only. Each skip emits a reason.
- **LIVE-only rewards:** `RewardsManager` now accepts an explicit storage scope and rejects TEST scope before constructing its reward ledger/provider pipeline. Platinum passes the registry's immutable scope.
- **Listener/task ownership:** `MechanicsManager` listener registration is tracked and rolled back transactionally on partial failure; shutdown unregisters all owned listeners. `PlayerQualityOfLife`, `PlatinumMenu`, `FeedbackCentre` and `AdaptivePerformanceService` now track their one-shot/delayed tasks and expose cleanup paths called by `Platinum.onDisable()`. The global plugin-inventory refresh task is also explicitly cancelled at shutdown.
- **Audit correction:** current source confirms QuestService, SpawnVillageService, CommunityService and MobProfileModule already use their owning `ModuleContext` for the previously flagged callback paths. Those are no longer counted as unowned direct scheduler escapes. Marketplace join recovery and player-trade retry recovery also remain ModuleContext-owned.

**Important:** these are defence-in-depth boundaries only. `ModuleRegistry` still rejects every TEST storage scope before a TEST runtime can start. No owner-controlled Test Mode switch, durable mode transition, full data isolation proof, or subsystem activation has been added. The normal plugin bootstrap remains LIVE-only.

All new tests remain authored but unexecuted. No Gradle build, CI, JAR, Paper runtime, Bedrock acceptance, MineKeep operation, deployment, merge or release was performed.

## FND-04AM — diagnostic separation and scope capture — 2026-11-16

The bootstrap now captures one immutable LIVE storage scope before creating `DiagnosticService`, then passes the same scope into `ModuleRegistry`. Diagnostic report output is session-aware: TEST scope would write only under its own `test-<session-uuid>` namespace, with symlink checks and atomic replacement. Runtime health monitoring remains LIVE-only because it inspects shared configuration and the root plugin data folder; it is skipped and explicitly rejected for TEST. The new focused test is authored but not run. Server logs, shared configuration, setup recovery and third-party diagnostics remain outside this boundary. The `ModuleRegistry` TEST barrier remains unconditional; Test Mode is not enabled.

## FND-04AN — isolated setup wizard draft — 2026-11-16

The owner-only setup wizard remains available as a safe Test Mode control-plane surface, but its durable draft is now session-scoped. Console and in-game interfaces continue to share one store per scope. LIVE retains its old file path; TEST drafts are stored under their own session UUID and cannot overwrite LIVE or another TEST session. Approval/apply/config mutation remain blocked by the Test Mode command policy. Focused test added but not run; the global TEST activation barrier remains.

## FND-04AO — shared scope invariant

The module registry and diagnostic collector must share the same immutable storage scope. The registry now rejects a mismatch before module registration, preventing gameplay stores and diagnostics from silently splitting across LIVE/TEST namespaces. TEST remains unconditionally rejected; the main bootstrap passes one shared LIVE scope. Focused test added, not run.

## FND-04AP — safe setup command grammar

The Test Mode command policy now follows the actual nested wizard grammar. It permits the read-only catalogue and the supported `/setup wizard` questionnaire actions (start, resume, status, profile, spawn, respawn, answer, preview and cancel) with exact argument counts. It denies wizard help, setup apply/reconcile/journal, extra arguments and separate diagnostic commands. Both console/in-game command forms are covered by tests, which are authored but not run.

## FND-04AQ — safe tab-completion surface

The Test Mode command policy now controls suggestions as well as command execution. Only the setup root, safe catalogue and static owner wizard/questionnaire choices are suggested. Live player names, recovery identifiers, moderation targets, diagnostic details and other command roots are not queried or exposed. Tests added but not run.

## FND-04AR — expanded isolation checklist

The central Test Mode register now separately tracks diagnostics/health, setup wizard drafts, command/tab-completion exposure, external API/direct plugin callers, and server logs/external diagnostics. All remain UNVERIFIED and block activation. Disabling the Bukkit service-provider API is not treated as proof against direct plugin-instance access. Focused tests added but not run.

## FND-04AS — shared configuration and setup transaction boundary — 2026-11-16

A future TEST bootstrap may not create or mutate the server-wide `config.yml`, nor inspect LIVE setup recovery records as test data. `ConfigurationEngine` now receives the shared scope, requires an existing regular config under TEST, validates without writing defaults, and blocks config preview/reload/save operations. Startup recovery skips the LIVE setup journal and backup inspection under TEST. The protected setup transaction executor refuses TEST before opening LIVE approval/backup/audit/journal stores. Shared config remains a LIVE read-only dependency, not an isolated TEST copy; the central boundary remains UNVERIFIED. Tests added but not run; Test Mode stays blocked.

## FND-04AT — direct configuration mutation surfaces

Added defensive Test Mode guards to the direct config writers found in `AdminModule` and `SpawnVillageService`. The menu and command direct writers are currently excluded by existing Test Mode bootstrap and command/listener guards. This is a targeted scan only: direct calls through the public plugin instance/getConfig API remain unresolved, so server configuration remains UNVERIFIED and the global activation barrier stays closed.

## FND-04AU — detached shared config snapshot

The plugin now exposes a detached in-memory config snapshot in TEST scope and blocks the ordinary JavaPlugin save, reload, default-copy and root config-resource replacement methods. Initial read requires an existing regular non-symlink LIVE config. This prevents ordinary plugin callers from changing the cached LIVE config through `getConfig()` or saving/reloading it through JavaPlugin, but it is not a hostile-plugin filesystem sandbox. The direct caller and shared configuration boundaries remain UNVERIFIED.

## FND-04AV — scoped content packs and delivery boundary

External content definitions and content packs now load from the selected storage namespace. LIVE retains its existing directories; TEST uses its own session-specific directories. Built-in definitions remain code-owned. Source review found no first-party player resource-pack delivery path—only local manifest and archive builders—so no Test Mode pack delivery is enabled or assumed. Bedrock/Geyser pack delivery remains unverified and the isolation register entry stays open.

## FND-04AW — module activation safety inventory

Future TEST startup now has explicit module-level blocks for player/world-facing systems that lack complete isolation. Existing gates now correctly mark modules BLOCKED in the registry; new guards cover UI/HUD, items/equipment, combat, sleeves/abilities, progression/builds/skills/professions, mobs, movement, vehicles, vitality, starter kits, sleep/world-time, Explorer and placeholders. Platform detection remains read-only; Content and Audit are scoped. No module is automatically approved for TEST, and the global activation barrier remains.

## FND-04AX — diagnostics, logs and startup migration

Test-session diagnostics remain in the session report and no longer emit detailed failure/recovery messages into the shared server logger. Startup captures scope before data-directory preparation and skips the LIVE legacy data migration in TEST. External plugin inventory/adapter scanning is also skipped. This reduces first-party cross-session leakage but does not sandbox Bukkit/Paper/Geyser/third-party/host logs or arbitrary direct logger/file calls. Those boundaries remain UNVERIFIED; Test Mode is not enabled.

## FND-04AY — content and module-readiness assessment gates

Added explicit fail-closed assessment entries for external content/custom packs and module-registry/feature-readiness state. Added regression coverage for blocked module state and resource rollback. Both assessment entries remain UNVERIFIED; no Test Mode activation or status promotion.

## FND-04AZ — diagnostics and content-log isolation

Scoped modules no longer fall back to a LIVE diagnostic collector when a collector was omitted: `ModuleContext` creates one with its captured scope and rejects mismatches. `AuditLogService` applies the same scope consistency check and avoids direct shared-log fallback messages in TEST. Content loader messages and validation details are sent to the session diagnostic report rather than the shared server logger. Focused context tests were added but not run. External host and third-party logging remains unverified.

## FND-04BA — no unscoped JavaPlugin resource copies

`Platinum.saveResource()` now blocks every resource copy under TEST, not just `config.yml`, because Bukkit's inherited API always targets the shared plugin data directory. The guard fails closed before scope capture and preserves LIVE behavior. A future TEST resource must use a dedicated session-scoped path-safe copy helper. Focused tests were added but not run.

## FND-04BB — diagnostic scope is preserved across core constructors

`ConfigurationEngine`, `ModuleRegistry` and `ModuleContext` now ensure fallback diagnostics inherit the same immutable storage scope as their owner and reject mismatched collectors. The global Test Mode activation barrier remains closed. This is defensive hardening only; constructor-specific tests were not added or run.

## FND-04BC — Test Mode shutdown does not attempt LIVE config save

The shutdown path now skips the shared config save entirely under TEST and records an informational scoped diagnostic. The LIVE config remains unchanged; the lower-level mutation guards remain active.

## FND-04BD — explicit gameplay subsystem gates

The Test Mode isolation registry now separately tracks UI/HUD preferences, item identity/PDC, combat/encounters, player abilities/movement, mob AI/entity metadata, health/attributes, world time/weather/sleep, vehicles, starter-kit join delivery, placeholder exposure and plugin migration/shutdown writers. All remain UNVERIFIED blockers; no subsystem was approved by this expansion.

## FND-04BE — detached config snapshot verification

Added a regression test for the detached in-memory config copy: changing the TEST snapshot must not alter the loaded LIVE configuration object, and inherited defaults remain readable. Test authored but not run; external filesystem and plugin-caller boundaries remain open.

## FND-04BF — scoped setup draft errors

Setup wizard storage failures in TEST now go to the session-scoped diagnostic report rather than the shared server log. The owner receives a generic storage-unavailable message; LIVE logging remains unchanged. No runtime verification performed.

## FND-04BG — diagnostic report write errors

Test-session diagnostic report write failures now remain in the session-scoped diagnostic collector rather than sending stack traces to the shared server log. LIVE logging remains unchanged.

## FND-04BH — Test Mode status in the safe catalogue

The read-only catalogue now tells administrators that Test Mode remains BLOCKED and shows the count of unverified isolation boundaries. It also makes clear that the source inventory is not yet a durable owner-reviewed workflow and that no mode switch is exposed. This is visibility only; no activation authority is added.

## FND-04BI — default constructors inherit captured scope

Convenience constructors for the core registry, configuration engine, audit log, reward manager and tombstone service now inherit the immutable scope from the Platinum plugin instance instead of defaulting to LIVE. MechanicsManager rejects TEST at construction. This closes an internal convenience-constructor bypass only; it does not sandbox third-party code or path-only stores.

## FND-04BJ — direct player/API construction is blocked in TEST

The default public API facade, Atlas command, Feedback Centre, Platinum Menu and player quality-of-life listener now refuse direct construction under TEST scope. This prevents known bootstrap-skip bypasses but does not sandbox third-party code or arbitrary Bukkit/filesystem access.

## FND-04BK — scope inheritance and detached defaults

Plugin-bound service convenience constructors and ModuleContext now inherit the Platinum instance's immutable storage scope instead of silently choosing LIVE. The Test Mode config snapshot also clones the defaults tree. This reduces accidental first-party LIVE writes if a scoped service is constructed through a convenience overload, but does not isolate low-level path-only constructors or hostile external filesystem/API access. The global Test Mode activation barrier remains closed.