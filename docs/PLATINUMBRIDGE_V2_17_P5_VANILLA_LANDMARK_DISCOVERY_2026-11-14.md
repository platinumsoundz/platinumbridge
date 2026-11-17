# V2-17 P5 — Repeatable vanilla landmark discovery

**Date:** 2026-11-14  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** feature/standalone-core  
**Status:** source implemented; focused rule tests authored; service/runtime verification pending.

## Delivered

Added a small, allowlisted vanilla advancement adapter to the existing QuestService:
- Nether Fortress discovery (minecraft:nether/find_fortress);
- Bastion Remnant loot discovery (minecraft:nether/loot_bastion);
- End City elytra discovery (minecraft:end/elytra);
- End Gateway discovery (minecraft:end/enter_end_gateway).

Each player receives one durable profile marker per recognised landmark. Repeated advancement notifications cannot count the same landmark twice. Progress is capped at 64 distinct landmark IDs. The landmark marker, weekly challenge period/progress and challenge completion are saved together; when the challenge completes, the existing profile reward transaction commits the XP with the same profile snapshot. A failed save/reward commit restores all changed in-memory fields before returning.

Added a separate weekly Landmark Explorer challenge using the new discover_landmark objective. Existing buried-treasure quest/challenge identity and progress remain unchanged.

Unknown, malformed and third-party advancement keys are ignored. The implementation reuses the existing profile store, quest progression and challenge reward transaction; it creates no second discovery database and no new currency/reward authority.

## Vanilla-preservation boundary

This is observational progression based on completed vanilla advancements. It does not change structure generation, chest loot, mob drops, boss drops, advancement criteria, terrain or vanilla item behaviour.

## Files changed

- src/main/java/com/platinum/core/quest/VanillaStructureDiscoveryRules.java
- src/main/java/com/platinum/core/quest/QuestObjectiveRules.java
- src/main/java/com/platinum/core/quest/QuestService.java
- src/test/java/com/platinum/core/quest/VanillaStructureDiscoveryRulesTest.java
- src/test/java/com/platinum/core/quest/QuestObjectiveRulesTest.java

## Verification boundary

Focused rule tests are authored but have not been executed. No Gradle build, compilation, CI pass, JAR packaging, Paper runtime, Java/Bedrock acceptance, MineKeep action, deployment, merge or release was performed. Service-level advancement event and profile restart acceptance remain pending.

## Remaining V2-17 work

This adds a repeatable discovery slice, not the complete vanilla journey catalogue. More structure types, raid/ancient-city/trial-chamber activities, dimension-specific contracts, player-facing route presentation and balance review remain open. New reward-bearing activities must reuse existing profile/economy transaction authorities and preserve vanilla behaviour by default.
