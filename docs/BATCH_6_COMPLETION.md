# Batch 6 — Player Journey, Spawn Village, Community and Property

**Source status:** COMPLETE for the Batch 6 player-facing source scope  
**Branch:** `feature/standalone-core`  
**Reviewed:** 2026-11-10  
**Release status:** Not verified / not release-ready

## Implemented source scope

- First-join onboarding, welcome guidance, Player Handbook and configurable spawn routing.
- Three event-driven starter quests, daily/weekly/monthly challenges, UTC period keys and profile-backed achievement milestones/points.
- Achievement title unlocks, persistent title selection/clearing and selected-title chat display on selection and subsequent join.
- Achievement cosmetic collection entitlements stored as canonical owned-content IDs (`platinum:cosmetic/<achievement-id>`). This records ownership; it does not claim that resource-pack visuals are implemented.
- Nether Star achievement and title-collection pages, including locked/unlocked/selected states and server-authoritative selection.
- Friends, parties, guild creation/invites/membership, owner/officer roles, guild progression and collective daily/weekly challenges.
- Mailbox, private player reports and separate least-privilege moderator permissions/workflows.
- Chunk property claims, trusted builders, guild-shared build access, homes, safe home/public-visit teleport checks, opt-in public visits and furniture placement/pickup.
- Property protection across block/entity interactions, buckets, hanging entities, explosions, fire, fluids and pistons.
- Configurable spawn-village blueprint/editor workflow: developer-only Edit Mode, save, unsaved-change tracking, undo/redo, discard, preview, confirmed air-only apply, versioned backups and restore. Spawn arrival and structure generation remain separate concerns.
- Spawn-village footprint is excluded from property claims; missing spawn protection data fails closed.

## Safety and product boundaries

- The guild bank is **deferred to the economy transaction extension**. The current economy API journals one account mutation at a time; implementing a bank by chaining a withdrawal and deposit would not be atomic and could strand funds after a crash. Do not expose a guild bank until a single durable two-account transfer transaction and its recovery tests exist.
- Cosmetic entitlements are persisted, but visual rendering/equipping is deferred to the later resource-pack/presentation batch. No resource-pack assets or custom-model assumptions are introduced here.
- Property, spawn editor, community and title GUI workflows have source handlers but have not passed live Paper acceptance. Their staging acceptance belongs to the verification/release batch.
- No merge, release, JAR installation, production configuration change, MineKeep mutation or player/world data migration is included.

## Evidence labels

| Area | Status |
|---|---|
| Source implementation | Complete for this batch's scoped systems |
| Focused unit tests | Added for guild progression, challenge periods and moderator capability separation; not executed in a verified build |
| Clean compile / test suite | Not verified |
| Paper startup / shutdown | Not verified |
| Spawn editor acceptance | Not verified |
| Property protection and teleport acceptance | Not verified |
| Java / Bedrock GUI acceptance | Not verified |
| Release readiness | Not ready |

## Required next verification

1. Run a clean Gradle build and the complete test suite on a working runner; do not treat runner allocation failures as source defects.
2. Boot a disposable Paper 26.1.2 server and exercise first join, spawn routing, quests, challenges, achievements, title select/clear/rejoin and cosmetic ownership persistence.
3. Exercise two-player friend/party/guild flows, officer permissions, mailbox, report review and moderator separation.
4. Exercise property claim limits, spawn overlap rejection, trust/untrust, guild access removal, home safety, public-visit opt-in, furniture pickup and all protection event paths.
5. Exercise spawn editor permission revocation, logout/world-change/inactivity/shutdown rollback, unsaved-change refusal, preview, confirmed apply, backup/restore and protected-footprint boundaries.
6. Record Java and Bedrock/Geyser differences and retain logs/screenshots/test results.
7. Keep the guild bank disabled until the atomic transfer extension is implemented and verified.

Batch 6 source completion does not authorise a private install or production deployment. The separate release gates and Owner approval remain mandatory.
