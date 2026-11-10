# Verification Addendum\n\n> **Verification update — 2026-11-10:** The current branch baseline `457b0f4` has now passed the user's clean Gradle build and full automated test task. This supersedes the older statements below that tests/build had not been executed. Paper runtime, JAR inspection/checksum and gameplay acceptance remain open; see [Checkpoint Snapshot](CHECKPOINT_SNAPSHOT_2026-11-10.md).\n\n---\n\n# Batch 13 — Combat, Mobs, Crafting and Encounter Director

**Status:** SOURCE COMPLETE — build, test and runtime verification remain open.  
**Branch:** `feature/standalone-core`  
**Completed source:** 2026-11-10

## Delivered

### Mob identity and difficulty

- Deterministic, bounded rank/level difficulty composition with safe fallbacks and hard health/damage caps.
- Optional world, biome, depth, active regional event, nearest-player progression, party-size and per-mob-type multipliers. Each factor is independently gated; the defaults remain neutral/off.
- Stable hostile archetypes and UUID-derived elite templates.
- Optional elite telegraph messages, cooldown-limited status-effect abilities, bounded pack assignment/target sharing and natural-spawn pressure limits.
- Existing custom-named entities owned by other plugins are left untouched by the Platinum profile/nameplate pass.
- Scaling is applied once per entity using persistent metadata; chunk reload does not compound attributes.

### Shared Encounter Director

- Added a persistent, bounded encounter ledger for boss, mini-boss, horde, dungeon, arena and wave encounter types.
- Boss and mini-boss phases, target telegraphs and damage contribution tracking now use the shared ledger.
- Existing zombie-horde event mobs join one shared encounter ID; kills add contribution and event shutdown completes/cancels the shared encounter.
- Contributions are capped per hit and per participant count. The ledger has bounded history/file size, atomic replacement, backup preservation and fail-closed recovery.
- Active encounters are marked interrupted on clean shutdown or recovery after an unclean restart. A persisted zombie-horde encounter may resume only when its Event Director event is still active; boss/mini-boss fights are not resumed.
- Boss Fighting XP claims use the durable reward transaction ledger and can load/save offline participants. Repeated death/reward callbacks cannot pay the same participant twice.
- Dungeon, arena and wave encounter types are available through the shared API; their gameplay adapters are future content, not claimed as delivered here.

### Combat safety and progression

- Entity-attack and environmental damage both pass through the ordered combat modifier pipeline (entity attacks are processed only once). Output is normalized after every stage and capped at 2,048 damage; invalid modifier output falls back to the previous valid value.
- Configured safe zones block entity-originated damage to players inside them, including hostile-mob attacks, and block player attacks initiated from inside a safe zone.
- PvP combat tags restore across reconnects, are persisted with throttled disk writes, and are cleared/persisted on death or the configured logout policy.
- Recovered combat-tag timestamps are clamped to the configured maximum duration, preventing corrupt profile data from creating permanent tags.
- Existing ordered Platinum Sword, armour-set and elemental modifier paths remain in place.

### Crafting, refining, repair, enchanting and professions

- Existing Forge blueprint upgrades remain routed through the native transaction service: item identity, skill/XP/material/currency preflight, inventory snapshot, audit and rollback/refund handling.
- Existing profession progression covers gathering, mining, farming, fishing, mob hunting, crafting, furnace refining, anvil repair, smithing, potion/alchemy actions, commerce and exploration.
- Added successful enchanting actions to the Enchanting profession and linked Enchanting skill, with the configured anti-farm cooldown and a bounded default reward.
- No unapproved melee-weapon catalogue or automatic legacy-plugin replacement was introduced.

## Focused test source added or extended

- Mob difficulty composition, contextual factors, per-mob overrides and caps.
- Mob archetype/template selection and natural-spawn/wave budget rules.
- Encounter damage, participant-cap and telegraph-cooldown rules.
- Combat damage normalization and safe combat-tag expiry/recovery.
- Existing boss phase/contribution and safe-zone rule tests remain in the suite.

**Tests are authored but have not been executed in a verified build.**

## Verification and release boundary

- No successful clean Gradle/Maven build, compiler result, full test result, verified JAR/checksum or Paper startup is claimed.
- Hosted build attempts previously failed before exposing usable job steps/logs. The user asked to skip the repeatedly failing hosted test; no further test reruns are being used as a development dependency.
- Java/Bedrock device acceptance, performance/load testing, restart/backup restoration drills and disposable Paper integration testing remain open.
- No merge, release, deployment, MineKeep server change, production config change, player-data migration or legacy-plugin removal was performed.

## Next

Batch 15 is now source-complete; Batch 16 is next. Batch 14 — companions and vehicles — remains ON HOLD. Batch 13 can be treated as source-complete, but not runtime-verified or release-ready.


**Source status:** complete. **Verification remains open:** no successful build, executed test suite, JAR, or Paper runtime acceptance is claimed. No deployment, merge, or MineKeep change was made.
