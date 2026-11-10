# PlatinumBridge — Progress Snapshot

**Snapshot date:** 2026-11-10  
**Repository:** `platinumsoundz/platinumbridge`  
**Branch:** `feature/standalone-core`  
**Snapshot base commit:** `0468c262edba94da184a3a3f20796a2899f897d7` — Batch 12 latest source checkpoint at this snapshot  
**Working rule:** Continue on this branch only. No merge, release, live MineKeep changes, deployment, data migration or legacy-plugin removal without explicit approval.

## Overall progress

- **Completed source batches:** 12 of 24 = **50.0%** by batch count (Batches 0–11).
- **Phase 1 — Foundation:** 9 of 9 source scopes complete = **100%**; verification gates remain open.
- **Phase 2 — PlatinumSurvival:** 3 of 8 source batches complete (Batches 9, 10 and 11); Batch 12 is in progress and is not counted as complete.
- **Phase 3 — The 5 Sleeves:** 0 of 4 batches complete; planned and kept isolated.
- **Phase 4 — Scale and public release:** 0 of 3 batches complete; planned.
- **Batch 10:** source implementation complete; build, tests, JAR, runtime and Java/Bedrock acceptance remain unverified.
- **Batch 11:** economy, guild treasury, player payments and player marketplace source implementation complete; build, tests, JAR, runtime and Java/Bedrock acceptance remain unverified.  
- **Batch 12:** Event Director lifecycle/persistence, staff controls, capped Zombie Horde, Blizzard, Heatwave and Toxic Fog adapters, atomic profile XP claims, survival history and initial shelter scoring have source slices committed; Supply Drop, contamination/disease, medical stations and terrain recovery remain.

The 50.0% figure counts completed source batches only. It does not mean the plugin is 50.0% built, tested or ready to install.

## Batch 10 delivered source

1. Character build tree, point/prerequisite rules, three specialisations, derived attributes, confirmed respec, prestige idempotency, Nether Star UI and save-failure rollback.
2. Profile-backed active profession selection, matching-action XP bonus, confirmed reset, persisted cooldown timestamps and linked skill/profession rollback.
3. Static audit of all eleven skill event paths and all eleven profession award paths.
4. Atomic quest/challenge reward claims: one profile save commits the claim marker, Platinum XP/level and staged achievement/cosmetic unlock; duplicate claims are rejected and failures roll back for retry.
5. Profile achievement/title/cosmetic collection journey plus live-session leaderboards for overall XP, achievement points, combined skill levels and combined profession levels; profile-backed privacy opt-out. Current leaderboard standings include loaded profiles only.
6. Rotating Player/Survival sidebar, conservative scoreboard ownership/cleanup, owner-scoped boss bars, priority-arbitrated action bars and per-player nearest-hostile Mob Tracker Bar preference.
7. Startup restoration of persisted mob rank/level nameplates for already-loaded entities.
8. Static menu audit: 48 declared pages, all 48 covered by central click dispatch.
9. New tests for leaderboard ranking/privacy, atomic reward claim/duplicate/rollback/overflow and cooldown/privacy profile persistence, in addition to the earlier build/profession tests.

## Batch 11 delivered source

1. Native economy atomic transfers across sender, recipient and optional fee account; marketplace fees can be burned in the same checksummed journal transaction.
2. Journal replay validates transaction metadata and reconciles committed transfers after interrupted balance-snapshot writes without rejecting historical transactions whose balances later changed.
3. Per-account immutable receipt history, /platinum pay, staff economy analytics and advisory suspicious-transaction monitoring.
4. Deterministic guild treasury accounts; atomic deposits/withdrawals; owner/officer withdrawal permissions; guild disband blocked when treasury funds remain or cannot be verified.
5. Durable fixed-price player listings, category/search, buy-now, buyer offers, seller accept/decline/cancel, expiry and atomic sale settlement.
6. Persistent mailbox parcels and buyer/seller receipts; item escrow removal and mailbox delivery are saved before durable records are closed.
7. Nether Star marketplace browse/confirmation; command workflows for listings/offers/mailbox/receipts; permission-gated sales analytics and settlement reconciliation.
8. Ledger validation, rollback-safe forced writes, atomic replacement, verified backup recovery and file/record bounds. Focused tests cover settlement, offers, duplicate/concurrent reservation, recovery, delivery, journal fees and receipt history.

**Batch 11 scope boundaries:** physical in-world stalls, a separate reserved-funds global buy-order book and seasonal/supply-demand pricing remain deferred. Buyer offers do not reserve funds; balance is rechecked when accepted. General item trading remains separately gated. See [Batch 11 Completion](BATCH_11_COMPLETION.md).

## Batch 12 delivered source slices (in progress)

1. Event Director supports ten event kinds, bounded regions, overlap checks, preview/schedule/start/pause/resume/cancel and warning/active/resolution phases.
2. Participation has per-action anti-AFK cooldowns, capped contribution/participants and one-time reward-claim markers. Actual objective adapters and atomic reward payout are not connected yet.
3. Event state export/restore validates saved plans, participants, action history and reward claims. YAML persistence uses staged writes, file forcing, atomic replacement, 4 MiB bounds and a backup; startup recovery falls back to the backup.
4. Staff `/platinum event` commands and a Nether Star Event Director master toggle are present. New event types and the Event Director default off.
5. Profile-backed survival counters record survival time, dehydration, temperature stress, infection, injury time, medical treatments, food illness and hydration restored. `/platinum survival status` displays the history.
6. Initial shelter quality scoring covers roof/enclosure; Acid Rain shelter checks use already-loaded neighbouring chunks only.
7. Toxic Fog adapter applies bounded infection pressure; solid-roof shelter mitigates exposure, and milk reduces infection/earns contribution. Staff scheduling is enabled only for the four implemented event adapters.
8. Focused test source added for event lifecycle, contribution/claims, persistence/backup, survival statistics, shelter quality, Toxic Fog exposure scaling and config bounds. Tests are not verified as executed.

**Remaining:** richer event objectives/HUD; Supply Drop; water/food contamination and disease; medical stations; complete shelter feedback; terrain journal/protection/rollback before any drought/flood/meteor world edits.

## Verification and release boundary

- Focused tests are committed but **not verified as executed**.
- Latest source-triggered Gradle run `42784671942` and Maven run `42784671936` were queued at the last check; earlier runs failed before any job steps or logs were exposed. No compiler/test result or artifact is verified. Treat this as runner/setup failure, not evidence of a source failure.
- No successful clean build, verified JAR or checksum is available.
- No disposable Paper startup/enable-disable/restart acceptance is recorded.
- No interactive Java/Bedrock acceptance or MineKeep compatibility is claimed.
- Leaderboards currently include loaded profiles only; offline profile indexing remains a later scale improvement.
- The personal Mob Tracker Bar is viewer-specific. Bukkit entity custom-name visibility remains world-visible.
- Do not install or provide an unverified JAR as test-ready.
- Keep all production and migration changes gated behind explicit approval.

## Resume instructions

1. Read this snapshot, `docs/ACTIVE_WORK.md`, `docs/BATCH_11_COMPLETION.md`, `docs/PHASED_BUILD_ROADMAP.md`, `docs/MASTER_FEATURE_GAP_REGISTER.md` and `ROADMAP.md`.
2. Confirm the current head of `feature/standalone-core` before editing.
3. Start Batch 12 source work; keep build/test/runtime verification as a separate gate.
4. Keep source implementation, executed tests, verified build, JAR, runtime acceptance and live deployment as separate evidence states.
