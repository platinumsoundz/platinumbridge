# V2-19 P15 — Durable settlement treasury history

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation and Community Hub integration complete; verification pending.

## Delivered

- Town/nation treasury deposits and withdrawals now persist a PREPARED intent before calling EconomyService.
- Every operation stores a stable transaction ID, group, actor, action, amount, sender, recipient and timestamp.
- After the economy call, the operation is marked COMMITTED, FAILED or REVIEW_REQUIRED. An ambiguous provider exception never becomes an assumed failure or triggers an automatic retry.
- If the final history update fails after the economy transfer, the PREPARED intent remains available for reconciliation.
- History normally trims to 500 entries per settlement; unresolved PREPARED/REVIEW_REQUIRED entries are retained even if that means the ledger temporarily exceeds 500 entries.
- Current settlement members can view the latest 20 movements, including exact durable transfer receipt evidence where supported.
- The Towns & Nations Community Hub now includes a Treasury History page across the player's town and nation.
- Receipt lookup distinguishes FOUND, NOT FOUND, UNSUPPORTED and LOOKUP FAILED.

## Safety boundary

- Existing EconomyService remains the only balance authority.
- No second treasury balance was introduced.
- History is a record of transaction intent and provider receipt, not proof of any unrelated inventory or world side effect.
- No automatic refund, replay, or journal completion is exposed.
- If the provider cannot prove a receipt or the final status save fails, staff must reconcile the PREPARED/REVIEW_REQUIRED record before a retry.

## Verification

Source and documentation only. No Gradle build, compilation, tests, CI, JAR, Paper runtime, Java/Bedrock client, MineKeep/live-server, deployment, merge or release operation was performed.
