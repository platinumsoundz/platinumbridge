# PlatinumBridge — Product Blueprint & Future Development Plan

**Status:** Planning blueprint; implementation not started by this document  
**Prepared:** 2026-11-08  
**Repository:** `platinumsoundz/platinumbridge`  
**Current default branch:** `master`  
**Planning branch:** `docs/platinumbridge-blueprint-2026-11-08`

## Owner-approved direction update — 2026-11-08

The owner has selected **full independence** as the target: PlatinumBridge is to become one deployable JAR containing internally modular native gameplay and administration systems, rather than primarily an integration bridge that depends on third-party gameplay plugins. The detailed, current product direction is documented in [PLATINUMBRIDGE_INDEPENDENT_PLATFORM_SPEC.md](PLATINUMBRIDGE_INDEPENDENT_PLATFORM_SPEC.md).

The specification also establishes the in-game control panel as the primary owner/admin experience, with a separately permissioned Developer Mode for advanced configuration and audited player-state operations (including cash, XP, levels and skill values). YAML remains the inspectable source for server settings/content; persistent player balances and progression belong in the data layer.

**How to read this older blueprint:** preserve its useful reliability, security, migration, testing and release-safety principles. Where its integration-first product direction conflicts with the independent-platform specification, the newer owner-approved specification takes precedence. Third-party adapters are transitional compatibility/migration tools, not the long-term product identity.

## 1. Purpose and direction

PlatinumBridge is the Minecraft server-side integration and gameplay plugin in the Platinum ecosystem. The existing plugin was originally built with DeepSeek. This blueprint treats that code as the starting product and preserves useful working behaviour, design intent, configuration compatibility and attribution where appropriate. It does **not** assume that the existing implementation should be discarded or rewritten wholesale.

The long-term goal is a reliable, modular Paper plugin that connects supported Minecraft plugins and server gameplay systems, while remaining independently usable if external services such as The Guild or SmartHub are unavailable.

### Product principles

1. **Minecraft-first reliability:** core server startup and gameplay must not depend on Guild, SmartHub, or remote network availability.
2. **Modular integrations:** optional third-party plugins are detected and adapted independently; missing integrations disable only their own features.
3. **Preserve before replacing:** audit existing classes, commands, mechanics, configuration and data before refactoring. Retain proven functionality.
4. **Player data safety:** stable UUID identity, explicit schema versions, backups and tested migrations.
5. **Least privilege and privacy:** collect only the data required for a feature; secure credentials; never expose private server or player data.
6. **Observable operation:** clear startup diagnostics, health checks, compatibility reporting and actionable errors.
7. **Test in isolation first:** use a staging/test server and automated tests before any live-server release.
8. **Human-controlled releases:** changes are developed on branches and reviewed; no live server deployment or production setting changes without explicit approval.

## 2. Product boundaries and ecosystem relationships

### PlatinumBridge owns

- Minecraft-side plugin lifecycle and configuration.
- Supported integration adapters for installed server plugins.
- Server-side gameplay mechanics that are explicitly part of PlatinumBridge.
- Minecraft player identifiers and the plugin's own progression/profile data.
- Local diagnostics, compatibility checks and exportable health information.

### The Guild owns

- Player-facing server discovery and presentation.
- The Minecraft server listing/card, connection instructions and supported join actions.
- Optional account linking and player-facing cross-platform experiences.
- Any community-facing presentation of server status or player counts.

The Guild should list the relevant Minecraft server using verified connection details. PlatinumBridge may provide status or integration data through a documented, optional interface, but the Guild must still be usable if the plugin or its API is offline.

### SmartHub owns

- Repository coordination, roadmap tracking, CI/build reporting and release oversight.
- Development-agent coordination and review visibility.
- No direct authority to silently alter a live Minecraft server.

### Integration rule

Use a small, versioned and authenticated API/connector only when a real feature requires it. Do not make a database connection or remote HTTP call a requirement for normal Minecraft startup. Prefer an explicit adapter boundary over coupling the plugin to Guild or SmartHub internals.

## 3. Target architecture

The following is a proposed logical architecture. It is a design target, not a claim that these modules already exist.

- **Core / Bootstrap:** plugin entry point, dependency checks, lifecycle, service registry and shutdown.
- **Configuration:** validated defaults, typed settings, schema version and safe reload.
- **Integration Registry:** capability detection and registration of optional adapters.
- **Adapters:** one isolated adapter per supported plugin/API (for example Vault, PlaceholderAPI, AuraSkills or other integrations confirmed by repository audit).
- **Player Profiles:** UUID-keyed domain model and profile service.
- **Persistence:** repository interface with a safe local implementation first; optional database implementation only if justified.
- **Gameplay Modules:** progression, rewards, skills, movement/combat mechanics and menus, each independently configurable.
- **Commands & Permissions:** documented commands, permission nodes and administrative diagnostics.
- **Guild Connector (optional):** narrow, versioned integration for approved linking/status features.
- **Diagnostics:** structured logs, startup summary, health/compatibility report and safe debug mode.

### Dependency and lifecycle rules

- Core must start when optional plugins are absent.
- An adapter registers only after its dependency and compatible API have been detected.
- Adapter failure must be isolated and reported; it must not crash unrelated features.
- Services are constructed in dependency order and shut down in reverse order.
- Reload must not duplicate event listeners, tasks, commands or providers.
- All Bukkit/Paper API access must respect the server thread rules; expensive I/O must not block the main thread.
- External API calls must have timeouts, bounded retries and graceful offline behaviour.

## 4. Data and compatibility strategy

### Player identity and storage

- Use Minecraft UUID as the primary identity; usernames are display metadata, not primary keys.
- Define a versioned profile schema before implementing persistence.
- Separate profile domain objects from storage implementation.
- Make writes safe against partial failure and shutdown.
- Provide backup/export and restore procedures before any migration.
- Never silently reset or overwrite existing player data.
- Document retention and deletion behaviour for any data synced outside the server.

### Configuration and migration

- Preserve existing configuration keys where practical.
- Add explicit config versioning and migration notes.
- Validate configuration at startup and report invalid values with the exact key.
- Back up configuration and player data before migrations.
- Do not rename or remove public commands, permissions, config keys or stored fields without a compatibility plan.

### Supported server matrix

Before choosing a release target, inspect the actual build files and test the intended Paper/Minecraft versions. Publish a compatibility matrix covering:
- Minecraft/Paper versions.
- Java runtime version.
- Optional dependency names and tested versions.
- Features available with each dependency present or absent.

Avoid claiming broad compatibility based only on compilation.

## 5. Ten development batches

Batches are proposed delivery units. Each batch should have its own branch, scope, acceptance checklist and test evidence. The order can be adjusted after the code audit; avoid starting all batches at once.

### Batch 1 — Repository audit and reproducible build
- Map packages, entry points, commands, listeners, tasks, integrations, config files and data formats.
- Identify the authoritative build system; resolve Gradle/Maven duplication only after comparing what each currently builds.
- Inspect bundled/local JAR dependencies and licensing/redistribution constraints.
- Establish a clean build from a fresh checkout and record current warnings/failures.
- Document current behaviour before changing it.

**Acceptance:** clean checkout builds reproducibly; existing features and dependencies are inventoried; no production behaviour changed.

### Batch 2 — Bootstrap, lifecycle and startup reliability
- Verify construction/initialisation order and service registration.
- Ensure startup and shutdown are deterministic.
- Add safe handling for missing/disabled integrations.
- Prevent duplicate listeners/tasks/providers on reload.
- Add a concise startup summary and clear failure messages.

**Acceptance:** plugin starts and stops cleanly on the test server with optional integrations both present and absent.

### Batch 3 — Configuration, commands and permissions
- Validate and version configuration.
- Audit command registration, permission nodes and tab completion.
- Add administrative diagnostics (for example, a status/report command) with permission checks.
- Preserve existing public command/config compatibility where possible.

**Acceptance:** documented commands and permissions work; invalid configuration fails safely with actionable diagnostics.

### Batch 4 — Player profile and persistence foundation
- Define UUID-based profile model and schema version.
- Introduce repository/service interfaces.
- Select the first storage implementation based on actual project needs and server scale.
- Add backup/export, restore and migration tests.
- Keep storage I/O asynchronous where safe.

**Acceptance:** profile data survives restart; migration and restore are tested; no silent data loss.

### Batch 5 — Progression, rewards and skills
- Audit existing progression and reward behaviour.
- Define clear provider contracts and null-safe feature availability.
- Separate reward calculation from optional integration handlers.
- Add configurable reward rules, bounds and anti-duplication safeguards.
- Preserve existing player progression where possible.

**Acceptance:** progression/reward tests pass with integrations enabled and disabled; duplicate reward paths are prevented.

### Batch 6 — Gameplay mechanics and player experience
- Inventory current movement, combat, interaction, menu and event mechanics.
- Group mechanics into independently configurable modules.
- Add permission/config gates and safe defaults.
- Test event cancellation, performance and interaction with other plugins.
- Restore or improve mechanics only after documenting current behaviour.

**Acceptance:** each module can be enabled/disabled independently; no known main-thread blocking or event duplication.

### Batch 7 — Integration adapter framework
- Formalise the integration registry and adapter contract.
- Implement and test adapters individually for dependencies confirmed in the repository and target server.
- Use capability checks and version-aware API access.
- Add compatibility diagnostics and graceful degradation.
- Keep third-party APIs out of the core domain model.

**Acceptance:** missing or incompatible optional plugins do not prevent core startup; each adapter reports its own status.

### Batch 8 — The Guild connector and server discovery
- Define the exact Guild use cases before designing the API: server status, supported join information, optional account linking and approved player statistics.
- Keep the server listing and connection details in Guild as the player-facing source of discovery.
- Design a minimal, versioned and authenticated connector only for required live data.
- Add timeouts, rate limits, caching and offline behaviour.
- Never expose credentials, private player data or admin controls to public Guild clients.

**Acceptance:** Guild can display the verified Minecraft server listing; connector outage does not affect Minecraft gameplay or Guild navigation.

### Batch 9 — SmartHub observability and release workflow
- Publish build metadata, plugin version, supported server matrix and test outcomes.
- Produce a safe health/compatibility report for SmartHub.
- Add CI checks for build, tests, formatting/linting where appropriate and dependency review.
- Document branch, review, release and rollback steps.
- Keep deployment and live-server operations approval-gated.

**Acceptance:** SmartHub can read reliable build/health information; failed checks block release; no unattended live deployment.

### Batch 10 — Hardening, performance and stable release
- Test startup, shutdown, reload, reconnects, missing dependencies and corrupted configuration.
- Profile tick-time impact and memory use under representative load.
- Review permissions, secrets, network endpoints, logging and data retention.
- Test backup/restore and rollback.
- Publish release notes, compatibility matrix and operator guide.

**Acceptance:** release candidate passes the agreed test matrix; rollback and recovery are documented; live release requires explicit approval.

## 6. Test strategy

Use a dedicated staging Paper server, never the live server as the first test target.

Required test layers:
- Unit tests for profile, reward and configuration logic.
- Build/compile checks on a clean checkout.
- Integration tests for each optional adapter.
- Server smoke tests for enable/disable, startup/shutdown and commands.
- Compatibility tests with dependencies installed, absent and deliberately incompatible.
- Persistence tests across restart, migration, backup and restore.
- Performance checks for main-thread work, task scheduling and memory.
- Security checks for permissions, secrets, network calls and data exposure.

Every batch should record: commit/branch, files changed, tests run, results, known limitations and rollback notes.

## 7. Security, privacy and operational safeguards

- Store no API keys or passwords in source control, logs or public Guild responses.
- Use least-privilege credentials and authenticated server-to-service requests.
- Validate all inbound connector payloads and rate-limit public endpoints.
- Restrict diagnostics and administrative commands by permission.
- Avoid collecting personal information that is not needed for a stated feature.
- Keep player data on the server unless a documented, approved feature requires sync.
- Back up data before schema changes and test restoration.
- Do not make live server, hosting, DNS, database or production configuration changes without explicit owner approval.

## 8. Brainstorm backlog (not committed scope)

Potential future directions, subject to feasibility and user approval:

- **Server health panel:** online/offline, player count, version and last successful heartbeat.
- **Cross-server identity:** optional linked profile across multiple Platinum Minecraft servers.
- **Unified progression:** carefully scoped progression sharing, with per-server controls and anti-exploit safeguards.
- **Achievement and quest framework:** configurable achievements, milestones and server events.
- **Economy bridges:** carefully permissioned integration with supported economy plugins; avoid becoming a competing economy by default.
- **Guild community features:** server announcements, event notices and opt-in player status.
- **Admin toolkit:** dependency health, config validation, diagnostics export and safe maintenance commands.
- **Developer API:** stable public service interfaces and documented extension points for future Platinum plugins.
- **Multi-server support:** proxy-aware identity and server registry only when there is a real multi-server deployment to support.
- **Optional analytics:** aggregate operational metrics with privacy controls; never silently track individual player behaviour.

These ideas are exploratory. They are not commitments, and should not delay fixing core reliability.

## 9. Decisions to make before implementation

1. Confirm the real target: Paper only, or Paper plus a proxy/network architecture later?
2. Confirm the exact Minecraft/Paper and Java versions the server will run.
3. Inventory which integrations are actually installed and required.
4. Decide whether player profiles should initially use local storage or an existing approved database.
5. Define the first Guild connector use case; do not build a broad API without one.
6. Confirm which existing commands, mechanics, configuration keys and player data must remain compatible.
7. Identify a staging server and a safe test-data set.

## 10. Immediate next actions

1. Read this blueprint alongside the existing ecosystem planning documents.
2. Perform a source-level audit of the current `master` branch and verify every issue described in earlier reviews against the current code.
3. Produce an inventory of existing features, commands, permissions, dependencies, configuration and persisted data.
4. Convert Batch 1 into a small, reviewable implementation plan.
5. Do not start a rewrite, migrate player data, merge to `master` or deploy to the live server until the audit and test plan are reviewed.

---

**Planning note:** Earlier repository review identified possible concerns around service initialisation order, optional dependency declarations, duplicate build configuration, profile persistence and lifecycle cleanup. Treat these as audit hypotheses until re-verified against the current source. This blueprint intentionally records them as investigation targets rather than asserting that every issue is still present.


## Owner-approved planning expansion — unified HUD and UI coexistence

The independent-platform specification now contains a full **Unified HUD, UI and Screen-Space Coexistence Plan** in Section 15. This is a foundational architecture requirement, not a cosmetic feature to add after gameplay modules.

### Problem being solved

The existing MineKeep plugin set contains multiple potential writers to the same limited client display channels. The supplied startup log confirms SimpleScore 4.2.0, AuraSkills, EliteMobs, CelestCombat-Pro, DeluxeMenus, EconomyShopGUI, DecentHolograms, PlaceholderAPI, EssentialsChat and deluxechat are installed. It confirms seven DeluxeMenus menus loaded and zero DecentHolograms displays at startup. The log does not reveal the active scoreboard layout, AuraSkills action-bar switches, live boss bars, chat formatter ownership, tab list, resource pack or actual client screenshots. Those must be inspected before any handoff.

### Required design decision

PlatinumBridge will have one UI/HUD Coordinator that owns managed screen channels:
- Sidebar scoreboard.
- Action bar.
- Boss bars.
- Titles/subtitles.
- Tab-list header/footer.
- Below-name and nametag/team display.
- Chat formatting and notifications.
- Holograms/world-space labels.
- Inventory menu sessions.
- Item/cooldown overlays.
- Sounds and visual feedback.

Modules publish data and display requests with priority, context, expiry and a contribution manifest. They do not send directly to managed channels. One renderer composes each channel; no last-writer-wins behaviour.

### Initial layout

Keep the HUD compact: a 7–10 line sidebar with identity/rank, level/class, wallet and one useful objective/group field; a context-sensitive single action-bar line; one primary boss bar; titles reserved for major events; a restrained tab list; deliberate holograms only at points of interest; one chat formatter; and a shared menu design/navigation system.

### Migration rules

- SimpleScore remains the sidebar owner until its actual configuration is inspected and a native replacement is tested.
- AuraSkills action-bar output is preserved until a tested Action Bar Composer handoff.
- EliteMobs boss/overhead output is not duplicated.
- CelestCombat-Pro output is not assumed; inspect exact installed version/config.
- DeluxeMenus and EconomyShopGUI remain operational until every used menu, price, permission and flow is mapped and migrated.
- EssentialsChat/deluxechat are audited to establish one effective chat formatter.
- PlaceholderAPI remains a compatibility surface while expansions and consumers are migrated.
- No current plugin is disabled or removed as part of this documentation work.

### Development gates

1. Audit actual configs, menu files, permissions, plugin versions and representative Java/Bedrock screenshots.
2. Build channel ownership matrix and collision report.
3. Implement coordinator, priority queue, menu router and diagnostics without changing current visible behaviour.
4. Prototype and test sidebar, action bar, boss bars, titles, chat and menu handoffs one channel at a time.
5. Add player presets/accessibility controls and Java/Bedrock fallbacks.
6. Retire legacy output only after feature parity, staging evidence, rollback plan and explicit owner approval.

**Planning status:** documentation updated only. No source implementation, live configuration change, plugin removal, merge to master or deployment has been performed or authorised.


---

## Owner-approved planning expansion — platform foundations and The 5 Sleeves server profile

PlatinumBridge is being designed as a reusable Paper platform, not a server-specific plugin. The same compatible JAR is intended to run on the normal Platinum survival/RPG server and on a separate future The 5 Sleeves server.

### Core architecture decision

- Shared core owns reusable engines and APIs: lifecycle, modules, configuration, profiles, persistence, permissions, audit, economy, rewards, progression, items, combat, entities, quests, world/region rules, UI/HUD, events and diagnostics.
- Server profiles select the server identity, enabled modules, content packs, UI theme, world rules and balance settings.
- Content packs provide setting-specific content and definitions, not duplicate gameplay engines.
- Each server has separate data, configuration, secrets, backups, player progression and economy by default. Cross-server sharing is opt-in future work, never implicit.

### The 5 Sleeves optional content pack

Create a namespaced `the_5_sleeves` content pack, disabled by default. On the normal server, it must contribute no player-facing menus, HUD, commands, mobs, items, quests, recipes, lore, announcements or world content. The dedicated 5 Sleeves server can enable it through its own server profile.

The pack can define canon-approved factions/tribes, lore, classes/disciplines, weapons, relics, ancient technology, creatures, bosses, exploration, archaeology, story campaigns, NPC dialogue, crafting, loot, collections, sounds and UI theme. These definitions must use shared core services and stable namespaced IDs. Existing canon must be sourced from approved material; do not invent or silently change it.

Activation is Owner-only, previewed, confirmed and normally restart-gated. Developer Mode can expose pack status and validation, but Developer permission alone does not authorise production activation. Disabling stops pack-owned tasks/listeners/commands and hides its content without deleting saved player data. Pack removal is a separate backed-up migration decision. No content or data crosses servers by default.

### Foundation dependency order

1. Bootstrap, Paper compatibility and deterministic lifecycle.
2. Configuration schemas, validation and settings registry.
3. Module/service registry, dependency resolution and capability reporting.
4. Scheduler/threading rules and internal event bus.
5. UUID player profile and persistence/migration contracts.
6. Permissions, security policy and audit.
7. Economy ledger and atomic transaction service.
8. Item/content registry and namespaced IDs.
9. Reward, progression, attributes, cooldown and idempotency services.
10. Unified UI/HUD coordinator, menu/session router and localisation.
11. World/region/location/protection contracts.
12. Content-pack loader, server profiles and validation.
13. Gameplay vertical slices and expansion modules.

These are small foundations delivered in tested increments, not giant all-at-once milestones. Feature modules consume service contracts and must not directly access another module's private storage.

### Missing design requirements added

- Player lifecycle: first join, returning, reconnect, death, respawn, world transfer and profile recovery.
- Transaction state machines, escrow, idempotency and restart-safe payouts for shops, rewards, trading and auctions.
- Server-authoritative anti-exploit checks, bounded queues, rate limits and suspicious-action review.
- Per-world and per-region rules, safe zones, difficulty and content eligibility.
- Content schema versions, namespaced IDs, dependency validation, templates, preview, import/export and rollback.
- Localisation, accessibility, Java/Bedrock UI fallbacks and optional resource-pack strategy.
- Structured diagnostics, performance budgets, module health, restore-tested backups and a published Paper/Minecraft/Java test matrix.
- Stable public extension APIs and optional adapter isolation.

### Delivery gates

**Foundation:** clean source/build audit, lifecycle, configuration, module registry, diagnostics, profile/persistence, permissions and audit.

**Vertical slice 1:** profile → progression action → reward → item → UI feedback → persistence/restart → audit.

**Vertical slice 2:** earn → balance → purchase → ledger → item delivery → duplicate/retry protection → restart recovery.

**Vertical slice 3:** encounter → combat → loot → XP → quest progress → UI feedback → audit.

**Expansion:** gathering, skills, equipment, crafting, quests, bosses, pets, guilds and marketplace added individually against shared contracts.

**5 Sleeves:** prove the optional pack loader using a harmless test pack; test disabled-by-default isolation on the normal server; then build and validate the separate 5 Sleeves staging profile and add only canon-approved content.

Every batch requires defined dependencies, acceptance tests, data/migration impact, permissions, UI/HUD contribution, performance review and rollback notes.

**Planning only:** this addition authorises no code changes, content activation, live server changes, plugin retirement, merge or deployment.


---

## Project handover and start-pack index

The project has a dedicated handover set on the planning branch:

- Root `README.md`: overview and document navigation.
- Root `ROADMAP.md`: master phase roadmap and evidence-based status.
- `docs/START_HERE.md`: exact resumption instructions and Phase 0 work package.
- `docs/IMPLEMENTATION_BACKLOG.md`: dependency-ordered work packages and acceptance tests.
- `docs/DECISION_REGISTER.md`: confirmed direction, open technical decisions and change control.
- `docs/PLATINUMBRIDGE_INDEPENDENT_PLATFORM_SPEC.md`: full product/architecture specification, including Section 17 repository readiness observations.

### Current readiness assessment

The product direction and intended architecture are documented. The repository is **ready to resume with a read-only Phase 0 audit**, not ready for a production release or an unreviewed code rewrite.

A targeted inspection confirmed important unresolved baseline issues: Gradle and Maven coexist; Gradle currently targets Paper 1.20.1 / Java 21; MineKeep's supplied log reported Paper 26.1.2 / Java 25; Forge-era properties remain; plugin.yml hard-depends on AuraSkills and PlaceholderAPI; the hourly roadmap workflow is Node-oriented rather than a Gradle/Paper verification pipeline; and tracked `server/` plus `libs/` contents need provenance/licence/source-control review. The entry point initialises bridge providers before constructing RewardsManager, matching the previously observed startup null-service failure. These are Phase 0 audit/fix candidates, not permission for immediate edits.

### First action when resuming

Open `docs/START_HERE.md`, execute only the read-only Phase 0 inventory and produce the report defined there. Do not begin Batch 1 implementation until the Owner reviews and explicitly approves its scope.

No live-server changes, plugin retirement, player-data migration, default-branch merge or deployment are authorised by this documentation update.
