# V2-05F — Player identity/profile/onboarding acceptance and closure

**Date:** 2026-11-12  
**Status:** Source implementation complete for this pass; runtime verification pending.

## Delivered in V2-05A–F

- Source audit of UUID identity, profile persistence, session lifecycle, recovery and profile UI.
- Profile schema 7 lifecycle timestamps and explicit NEW / PRIMARY / BACKUP / ALREADY_LOADED load outcomes.
- Profile schema 8 versioned, bounded, idempotent onboarding completion records.
- Profile schema 9 conservative privacy preferences: PRIVATE/PUBLIC visibility, online-status visibility and progression visibility.
- First-join welcome only for confirmed NEW profiles; backup recovery has a separate one-time notice; storage failure never becomes first join.
- Player-facing Profile & Privacy Settings page with save-before-success and rollback on persistence failure.
- Existing leaderboard-hidden behaviour remains separate and unchanged.
- No forced inventory slot use, forced menu opening, starter item, XP, currency or teleport reward.

## Acceptance coverage added to source tests

- New vs primary vs backup load-origin classification.
- Lifecycle timestamps round-trip, schema-6 defaults and invalid chronology.
- Onboarding version defaults, dotted step-ID round-trip, immutable reads and idempotent completion.
- Privacy defaults, public opt-in persistence, invalid visibility fail-closed behaviour and legacy leaderboard privacy preservation.

## Remaining acceptance gate

- [ ] Run the complete Gradle test suite and build after explicit build/test approval.
- [ ] Resolve any CI/compiler/test failures before marking the source verified.
- [ ] Test fresh join, returning join, backup recovery, corrupt profile and profile save failure on a disposable Paper server.
- [ ] Verify Java and Bedrock menu readability, item interaction and message wrapping.
- [ ] Confirm no starter items/rewards are granted by this batch.
- [ ] Confirm PRIVATE profile preferences are enforced before any future public profile endpoint is introduced.
- [ ] Confirm existing profile schemas 0–8 migrate without progression/content loss.
- [ ] Confirm autosave, quit-save and disable-save preserve lifecycle/onboarding/privacy data.

## Known boundaries

- One Platinum profile per Minecraft UUID remains the current identity model; multiple characters/profile slots are not introduced.
- PUBLIC visibility is a saved preference only. There is no public profile viewer/API in this batch.
- Returning players are not spammed with first-join messages; they retain their existing profile/menu access. A richer returning-player tutorial is a future content/UI decision.
- Starter kits, new-player protection, tutorials, first quest acceptance and reward policies remain outside this pass.
- No MineKeep deployment, world/data change, merge or release was performed.

## Post-commit verification note

The existing push-triggered GitHub Actions workflow ran for the V2-05 source commits and reported failure. The latest run (ID `43300688258`, commit `1b9ca7bfdd829df78f24e5b5acce9dc9979bc34c`) completed in approximately three seconds; GitHub exposed no step summaries or job log URL, and the log download returned a missing artifact. This does not establish whether the cause is workflow/runner setup or a source compile/test failure. Keep the result classified as **CI failed — cause unclassified**, not as a confirmed Java failure. A manual Gradle build/test remains a separate approval gate.
