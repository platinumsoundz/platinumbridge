# Batch 15 — Source Completion Record

**Result:** SOURCE COMPLETE — scoped first-party activity engine and wave-challenge delivery  
**Verification:** OPEN — no verified build, executed test suite, JAR or Paper runtime acceptance  
**Branch:** `feature/standalone-core`  
**Date:** 2026-11-10  
**Latest source checkpoint:** `519591fb22500acb9b2d2b9368bab1e97f7ac6f8`  
**Roadmap decision:** Batch 14 remains ON HOLD; Batch 16 is next.

Batch 15 adds a shared activity layer rather than separate one-off progression systems:

1. Profile-backed quest objectives for kill, gather, craft, mail delivery, biome visit, sleeping, fishing, mining, villager interaction, archaeology, buried treasure, world events and dungeon completion.
2. A 13-quest starter catalogue, 10 rotating personal contracts and a server-enforced exploration → archaeology → treasure → dungeon prerequisite chain.
3. A bounded branching dialogue graph and starter Village Guide conversation.
4. Discovery-safe archaeology and vanilla buried-treasure tracking with no block or loot-table mutation.
5. Cooperative three-wave Forgotten Crypt and Arena Trial encounters using the shared Encounter Director, existing party roster, bounded session lifecycle and idempotent profile XP rewards.
6. A Nether Star Activity Board connecting quest/contract progress, active professions, unique world-event participation, guild-goal progression and dungeon/arena entry.
7. Independently validated dungeon and arena feature gates, both disabled by default until disposable staging acceptance.

## Safety and recovery

- Dungeon waves spawn only in already-loaded safe locations outside claims, configured safe zones and the protected spawn village. No chunk generation or terrain edits are performed.
- Party size, active runs, spawned mobs, run duration, discovery markers, dialogue sessions and quest progress are bounded.
- Non-participants cannot target, damage or claim dungeon mobs. Environmental/outsider kills fail the run without rewards.
- Death, leader disconnect, timeout, chunk unload, clean shutdown and restart all close the run without resumable reward state. Tagged orphan mobs are removed from loaded chunks and on subsequent chunk loads.
- Successful participant XP uses the existing idempotent profile reward transaction. Mail-delivery objectives advance only after the mailbox message has been saved.
- Dungeons and Arena are gated by `core.dungeons.enabled` and `core.dungeons.arena.enabled`; both default to `false`.

## Scope boundary

This is the source-complete initial Batch 15 engine/content slice. Dungeon sessions are wave challenges in safe already-loaded terrain, not copied/generated world instances. Competition-style progress is personal rotating-contract progress, not a ranked tournament system. The Guide dialogue is starter content for the reusable branching graph; full authored story chapters, custom dungeon room/map generation and custom treasure-map items remain future content expansion.

## Verification and release boundary

Focused regression tests have been authored for the pure objective, prerequisite, dialogue, run-lifecycle and config rules. They have **not** been executed in a verified build. The user asked to skip the repeatedly failing hosted workflow; it was not rerun.

No successful clean Gradle build, compiler result, full test result, verified JAR/checksum, Paper boot, Java/Bedrock acceptance or MineKeep compatibility is claimed.

**Not performed:** merge, release, deployment, MineKeep changes, live config changes, player-data migration or legacy-plugin removal.

**Next source batch:** Batch 16 — Social, land, services, administration and integration. Batch 12/13 verification remains a separate release-readiness gate.
