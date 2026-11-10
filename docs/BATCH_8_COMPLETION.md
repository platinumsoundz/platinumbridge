# PlatinumBridge — Batch 8 Integration, Operations and Private Candidate

**Status:** source hardening and release-preparation scope complete; external verification gates remain open  
**Branch:** `feature/standalone-core`  
**Baseline:** Batch 7 source completion  
**Source change:** `5f557d2e682e43d98f9acbf1144c6af700b53c37` — isolate legacy mechanics and reward startup failures

## 1. What Batch 8 closes

Batch 8 is the foundation handover from feature construction to controlled verification. It does not mean the entire PlatinumSurvival vision is complete, and it does not authorise production deployment.

### Integration hardening completed

- Audited the standalone plugin entry point, module registration order, module dependency registry, configuration defaults, menu entry points, diagnostics, profile persistence, pack tooling and private test workflow.
- Moved legacy mechanics startup behind the isolated bootstrap-stage runner. A failure in a legacy movement/combat listener registration is now recorded as its own failed stage instead of aborting the native module registry and all later startup work.
- Isolated native reward-ledger construction. A reward-ledger constructor/runtime linkage failure is recorded and the independent native modules continue their startup sequence.
- Retained the existing module registry's independent construction/start/rollback boundaries and the runtime health monitor's module/configuration/storage checks.
- Confirmed the Paper plugin remains the server-authoritative gameplay layer. Platform detection is advisory; a backend plugin cannot assume visibility into a host-managed Geyser/Floodgate proxy.
- Confirmed Java and Bedrock resource-pack manifest/metadata and archive-building utilities are present. They package supplied assets; they do not create custom models, textures, mappings, or configure MineKeep pack delivery.

### Safety and operational defaults reviewed

- Batch 7 Adventure and Vehicle feature switches remain OFF by default.
- The 5 Sleeves module remains OFF on the normal Platinum profile.
- Player trade remains gated by both the module setting and the separate escrow-verification setting; escrow verification defaults false.
- Forge blueprints remain unavailable until their transaction safety gate is proven.
- Safe-zone coordinates remain empty until deliberately configured.
- Vein mining, tree felling, armour set bonuses, boss-rank generation and other unverified balance-changing mechanics remain disabled or neutral by default.
- No automatic cleanup/compaction of transaction history was introduced. Existing journal size limits fail closed rather than silently discarding recovery evidence.
- No world blocks are generated or edited by Batch 8.

## 2. Cross-platform readiness

The implementation remains Paper-first and server-authoritative. Java and Bedrock clients should share profile, progression, economy and gameplay state through the same backend services.

The following are prepared but not verified:
- Java client menu, inventory, HUD, nameplate, boss-bar and gameplay acceptance.
- Bedrock client join, touch interaction, menu/inventory parity, HUD readability and shared-world interaction.
- Actual Bedrock custom-pack delivery, because MineKeep's proxy-managed Geyser/Floodgate and pack-delivery configuration must be confirmed before any pack is deployed.
- Resource-pack output validity on real Java and Bedrock clients.

No Bedrock pack is enabled or published by this batch. The current pack builders are packaging utilities only.

## 3. Operations and recovery

### Existing source-level protections

- Player profiles use primary/backup recovery and schema validation.
- Economy and reward ledgers have bounded journals/backup-aware recovery behaviour described in the existing economy and persistence documentation.
- Trade escrow has durable state/recovery logic but remains disabled until the complete failure/restart acceptance gate passes.
- Diagnostics write reports and isolate independent bootstrap/module/listener failures.
- The private build workflow is configured to run clean Gradle test/build/package, inspect the JAR for `plugin.yml` and `com/platinum/Platinum.class`, calculate SHA-256 and retain build logs, test reports and artifacts.

### Operator backup/restore procedure

For the first candidate, use a disposable test server only:
1. Stop the test server cleanly.
2. Copy the complete test server directory, including worlds, `plugins/Platinum`, configuration and server properties, to a dated backup location outside the live test directory.
3. Record the candidate commit SHA, JAR filename and SHA-256 beside that backup.
4. Test restoration by moving the failed test directory aside and restoring the complete backup as a separate test instance.
5. Start the restored copy and confirm world, profile and economy state before resuming tests.
6. Never restore a test snapshot over MineKeep production or mix test player data into production.

This is a documented operator procedure, not a newly implemented one-click global backup manager. Automated whole-server backup orchestration and rollback remain hosting/operator responsibilities.

## 4. Private candidate acceptance gates

A private candidate is not installable until all applicable gates have evidence.

### Gate A — Build and package
- [ ] Successful clean Gradle build using Java 25 and the declared Paper API baseline.
- [ ] Full JUnit suite passes; retain XML/HTML reports.
- [ ] JAR contains plugin descriptor and entry-point class.
- [ ] JAR checksum matches the retained artifact.
- [ ] No unintended third-party gameplay-plugin JARs are bundled.

### Gate B — Paper lifecycle
- [ ] Fresh disposable Paper server starts with PlatinumBridge as the only gameplay plugin.
- [ ] Enable, disable and restart complete without uncaught exceptions or linkage errors.
- [ ] Every module reports a clear enabled/disabled/blocked/failed state and reason.
- [ ] Injected failure in one independent bootstrap stage does not suppress later stages.
- [ ] Profiles, progression and economy survive restart without loss or duplication.

### Gate C — Menu, permissions and gameplay
- [ ] Every enabled Nether Star destination opens, works and returns correctly.
- [ ] Disabled or incomplete destinations clearly show Coming Soon/Unavailable and have a working Back action.
- [ ] Permissions are checked both when opening and when clicking staff actions.
- [ ] Nether Star cannot be moved, duplicated, dropped or lost through death/relog/full-inventory cases.
- [ ] Shop, Auto-Sell Chest, spawner, survival, combat, profession, spawn editor, claims, quests, community and moderation paths pass their feature-specific acceptance lists.
- [ ] Trade and Forge remain disabled unless their separate transaction acceptance gates pass.

### Gate D — Cross-platform
- [ ] Java baseline acceptance on the exact tested Paper build.
- [ ] Bedrock join and touch-control acceptance on the agreed client/device.
- [ ] Shared profile, inventory, menu and world behaviour matches across clients.
- [ ] HUD/menu content remains legible and actionable on Bedrock.
- [ ] Any custom resource pack is tested and delivered through a confirmed host-supported route.

### Gate E — Handover
- [ ] Complete test-server backup and proven restore.
- [ ] Known limitations and test results recorded.
- [ ] Exact commit, JAR, checksum and build reports retained.
- [ ] Owner reviews the evidence and explicitly approves the private test handover.

## 5. Explicitly not completed by Batch 8

These are not to be described as working or release-ready:
- Successful verified clean build and full test execution.
- Disposable Paper runtime boot and full gameplay acceptance.
- Real Java and Bedrock device acceptance.
- Confirmed MineKeep backend/proxy versions and Bedrock pack-delivery route.
- Automated whole-server backup/restore orchestration.
- Centralized visual rendering/equipping of cosmetic entitlements.
- Guild bank, pending durable atomic two-account transfer and recovery.
- Player-facing trade activation and Forge activation.
- Any custom Bedrock models, textures, item mappings or authored Java/Bedrock asset packs.
- Public release, merge to `master`, JAR installation or MineKeep production changes.

These items remain release/expansion gates, not reasons to stop source development.

## 6. Completion decision

**Batch 8 source hardening and documentation deliverables are complete. The private release candidate is prepared as a gated process, not verified or approved for installation.**

The next stage is evidence collection and defect correction on a disposable Paper environment. Continue to skip runner-infrastructure failures that provide no build steps; they are neither compiler success nor compiler failure. Do not bypass the need for an actual successful build artifact before installation.

No merge, release, public publication, production configuration change, data migration or MineKeep deployment was performed or authorised.
