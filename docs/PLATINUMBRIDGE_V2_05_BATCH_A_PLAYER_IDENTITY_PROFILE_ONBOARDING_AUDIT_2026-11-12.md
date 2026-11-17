# V2-05A — Player identity, profile and onboarding source audit

**Date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Status:** Source inspection and design baseline; no runtime changes or profile migration in this sub-batch.

## Purpose

Establish a safe first-player-journey foundation before adding onboarding or changing persisted profile data. This audit distinguishes what exists from what still needs implementation.

## Confirmed source baseline

| Area | Confirmed implementation | Gap / consequence |
|---|---|---|
| Identity | `IdentityKey` provides typed PLAYER, CONTENT, ITEM, WORLD, SERVER and NETWORK_PLAYER identities. `PlayerProfile.identityKey()` is UUID-backed. | One Platinum profile currently represents one player identity. There is no confirmed multi-character/profile-slot system. |
| Profile model | `PlayerProfile` stores Platinum XP/level, abilities, statistics, owned content, instances and equipped Sleeve. | No explicit created-at, first-joined-at, last-joined-at, onboarding state/version, display preferences or profile visibility model was found in the inspected model. |
| Persistence | `PlayerProfileStore` uses per-player YAML, schema version 6, bounded files, path/symlink checks, atomic replacement and a last-known-good backup. | Any new lifecycle fields need a schema increment, defaults for schemas 0–6, round-trip tests and backup/migration tests. |
| Session | `PlayerProfileModule` loads online players on enable, loads on join, saves/unloads on quit and autosaves at a bounded interval. | No explicit first-join vs returning-player lifecycle event/state was found in this module. A failed load correctly prevents normal profile access, but join orchestration and retry/user feedback should be unified. |
| UI | Central Nether Star menu exists. The profile screen shows current level, XP, owned Sleeves/content and routes to character build, progression, skills and leaderboards. | No onboarding checklist, privacy/settings screen or explicit new/returning player route was confirmed in the inspected profile page. |
| Privacy | Leaderboard privacy is stored as an integer long-statistic and used by `LeaderboardService`. | This is a single-purpose preference, not a general profile privacy/settings contract. Avoid changing its existing meaning. |
| First join | No first-join marker was confirmed in `PlayerProfile` or its YAML serialization. | A robust implementation must distinguish a genuinely new profile from a returning player whose profile file was temporarily unavailable or recovered from backup. |

## Safety rules for the next implementation sub-batches

1. Never treat a profile-load failure as a first join. A failed/corrupt/unavailable save must not trigger starter rewards, duplicate grants or onboarding reset.
2. Detect first creation from authoritative persistence state, not from an empty XP value or an absent optional field.
3. Keep Minecraft UUID as the account/player identity. Do not use mutable player names as keys.
4. Do not introduce multiple characters or profile slots implicitly. The current identity contract is one current Platinum profile per UUID; multi-character support needs a separate decision and migration design.
5. Preserve all existing schema 0–6 reads and recovery behaviour. New lifecycle fields must have deterministic defaults for legacy profiles.
6. Store onboarding as versioned, idempotent progress. Replaying a completed step must not duplicate rewards or mutate unrelated profile data.
7. Keep preferences separate from progression/economy authority. Do not put balances, permissions or third-party skill data into `PlayerProfile`.
8. Privacy must default conservatively and must not expose location, inventory, online status or profile details to other players without a clear policy.
9. Disabled modules must produce a clean unavailable state; onboarding must not require a disabled feature.
10. Keep the Nether Star as the main access route while preserving commands and future NPC/sign access as alternatives.

## Proposed V2-05 sub-batches

### V2-05A — Source audit and lifecycle contract
This document. Establishes the source baseline and safety invariants.

### V2-05B — Profile lifecycle metadata
Add schema-backed creation/first-seen/last-seen metadata and a reliable load result that distinguishes newly created profiles from loaded/recovered profiles. Preserve compatibility with schemas 0–6. Do not grant items, XP or currency in this sub-batch.

### V2-05C — Onboarding progress state
Add versioned, idempotent onboarding state with explicit step IDs and completion timestamps. Keep presentation and reward actions separate; no automatic reward grants until separately specified and tested.

### V2-05D — Player-facing profile preferences
Define and persist conservative defaults for profile visibility and interface preferences. Migrate the existing leaderboard-hidden setting without changing its behaviour. Add clear controls and feedback.

### V2-05E — First-join and returning-player flow
Coordinate profile load outcome, onboarding state, welcome/help routes and returning-player guidance. Never treat storage failure as first join. Avoid forced inventory placement or overwriting player items.

### V2-05F — Recovery and acceptance
Test old-schema migration, first creation, normal return, backup recovery, corrupt profile failure, repeated join/quit, autosave and disabled-module feedback. Java and Bedrock presentation/accessibility review follows in V2-06.

## Acceptance checklist

- [ ] New player gets exactly one new profile and a clear first-join state.
- [ ] Returning player retains progression and completed onboarding.
- [ ] Storage failure never produces a new profile or starter reward.
- [ ] Schemas 0–6 load without losing existing progression/content.
- [ ] New metadata survives save/reload and backup recovery.
- [ ] Repeated join/reload cannot duplicate onboarding steps or rewards.
- [ ] Player preferences have explicit defaults and are private by default.
- [ ] Existing leaderboard privacy behaviour is unchanged.
- [ ] Missing/disabled modules show a clear unavailable state.
- [ ] No inventory item is forcibly replaced or inserted into an occupied slot.
- [ ] No paid service, external database, live server or world change is required.

## Verification status

Static source inspection only. No Gradle/Maven build, unit test, Paper runtime, Java/Bedrock client test or MineKeep deployment was run as part of V2-05A.
