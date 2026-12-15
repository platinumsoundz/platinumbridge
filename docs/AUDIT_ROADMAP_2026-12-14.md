# PlatinumBridge — Audit & Roadmap (2026-12-14, local only)

Standalone modular Minecraft Paper platform for Platinum Survival. **Not a 5 Sleeves product** — Sleeves excluded/on hold per README + V2 plan. No merge/publish without owner approval. Evidence levels per AGENTS.md: source completion ≠ build/runtime/feature verified.

## What it provides (source-level, unverified runtime)
- Core platform: module lifecycle, shared services, config, permissions, audit/diagnostics, circuit breakers, dependency validation.
- Player identity/progression: UUID profiles (schema 6), levels/skills/unlocks, autosave, backup recovery.
- Economy/commerce: native currency, catalogues, shops, selling, transactions, marketplace, trading escrow (in-memory, no crash recovery), forge upgrades (blueprints disabled).
- Survival: thirst/stamina/temperature/injuries/medical, world events (Event Director, new types disabled).
- Combat/equipment/mobs: foundations, canonical item identity, behaviour profiles, bosses.
- World/adventure: quests, exploration, dungeons, properties (persistence/protection checkpoints), tombstones foundation (records/journal/claim safety; death capture/UI/item transfer not wired).
- UI: Nether Star menu + shared GUI, diagnostics dashboard.
- Future: living population NPCs/companions (spec + feasibility only), creatures, vehicles, professions, Bedrock via Geyser/Floodgate.

## Finished (source)
- B1–B41 tracked sequence complete (41/41), V2-08 B21–B41 complete — per README 2026-11-13.
- Not release-ready: feature-row reconciliation (V2-01B), builds/tests, disposable Paper, Java/Bedrock acceptance open.

## Fixes prepared locally
1. JAR name: Gradle `archiveBaseName` platinum-core-v1 → `PlatinumBridge`, matching build.sh `PlatinumBridge-0.1.0-test.jar`.
2. build.sh branch check: accepts `master` (README/default) or `feature/standalone-core` (AGENTS.md) — contradiction flagged for owner to settle canonical branch; pull uses current branch.
3. Dual build: Gradle is canonical (README); recommend archiving pom.xml + maven-paper-build.yml (owner decision, not deleted here).

## Roadmap next (in order)
1. V2-01B feature-row/evidence reconciliation; settle canonical branch + build system. (Local prep 2026-12-15: evidence-row model, claim-downgrade rules, exit gate and 29-row seed catalogue implemented-unverified; the V2-01B doc claims 30 families but tables 29 — discrepancy flagged, sub-feature tracing still open. See docs/LOCAL_SLICES_2026-12-15.md.)
2. Prove build: Java 25 + Paper 26.1.2, `./gradlew clean test build` green in CI; fix Paper API availability if needed.
3. Disposable Paper runtime: enable/disable/restart, Nether Star journeys, persistence recovery.
4. Wire tombstone death capture → journalled item transfer → physical marker/UI; trading escrow crash recovery. (Local progress 2026-12-14: recovery-mailbox receipt/journal stores + coordinator journal wiring implemented-unverified. 2026-12-15: death-capture planning + journalled transfer rules and full trade-escrow model/journal/codec/reconciliation implemented-unverified in pure Java; Paper adapters, death listener/UI, trade GUI wiring and crash drills remain.)
5. Living Population LP-01 feasibility → NPC/companions batches. (Local prep 2026-12-15: LP-01 evidence gate, NPC identity/lifecycle rules and recoverable companions implemented-unverified; disposable-Paper Mannequin prototype remains the decisive proof.)
6. V2-02C2 preset preview; server-style presets (Survival/SMP/RPG/towns/factions/etc).
7. Bedrock presentation pass; release gates, tag + JAR SHA, staging → production with rollback JAR.

## Risks
- Java 25 host compatibility unconfirmed; Paper build availability; escrow/tombstone crash safety; 197 docs vs source drift; draft PRs #15–#19 triage.
