# V2-01O — Unique event and landmark progression consistency

**Date:** 2026-11-14  
**Branch:** feature/standalone-core  
**Status:** Source implemented; verification pending.

## Delivered

- Refactored QuestService progression into a quest-only advancement step and a separate challenge advancement step.
- Unique event participation receipts now commit with weekly event-challenge progress instead of saving the receipt and advancing the challenge in a separate write.
- Vanilla landmark receipts and weekly Landmark Explorer progress use the same shared unique-activity transaction.
- Event participation still advances the accepted Community Spirit quest; the quest-only path prevents the weekly challenge from being counted twice.
- Failed profile/reward writes restore the unique marker, total count and weekly challenge state.
- The event participation quest currently has a one-event completion target; its completion is committed before the unique event/challenge receipt, and retrying the same event cannot duplicate its completed reward.

## Safety

- Existing challenge objectives, targets and XP amounts are unchanged.
- Unique event and landmark receipts remain bounded and idempotent.
- The profile reward transaction remains the sole XP/achievement grant authority.
- No event, landmark, quest or challenge is granted twice by duplicate callbacks.

## Verification

No new runtime integration tests were added. Existing quest, objective and PostCommitAudit tests are authored but not run. No Gradle build, compilation, test execution, CI, JAR, Paper runtime, event participation, MineKeep/live-server, deployment, merge or release operation was performed.
