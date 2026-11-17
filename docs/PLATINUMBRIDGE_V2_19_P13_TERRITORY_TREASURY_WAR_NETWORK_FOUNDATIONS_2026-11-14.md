# V2-19 P13 — Territory, treasury, war and network foundations

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Starting checkpoint:** `55ee3de45deae101d278a5cfdc8da2ade05af9b8`  
**Status:** Source changes committed; verification not run.

## Delivered

### Town and nation territory
- Extended the existing PropertyService claim record to represent exactly one owner scope: personal/guild, faction, town or nation.
- Town and nation chunks use the same durable PropertyService store, chunk protection checks, safe-save path and claim lookup as existing properties.
- Town mayors can claim for their town; nation leaders can claim for their nation.
- Town members can build in town claims; members of any town belonging to a nation can build in nation claims.
- Town officers can unclaim town claims; nation claims can be unclaimed by the nation leader.
- Configurable per-settlement claim cap: `core.settlements.maximum-territory-claims`, bounded to 1–500 and defaulting to 50.
- Existing faction and personal/guild claim behaviour is retained.

### Treasury contribution and withdrawal
- Town and nation members can contribute wallet funds to their shared treasury.
- Only the town mayor or nation leader can withdraw.
- Each action is a native EconomyService atomic transfer with a fresh transaction ID and audit reason.
- Per-action amount is bounded to 100,000.00 and must have at most two decimal places.
- The Towns & Nations menu now exposes treasury balances, deposit prompts, leader-only withdrawal prompts, and territory claim controls.
- Existing tax and upkeep controls remain leader-only.
- No second balance store was introduced.

### War gameplay effect
- CommunityDiplomacyService now resolves a player's guild, faction, town and nation memberships and checks whether any represented group pair is formally at war.
- CombatRulesListener applies the configured war damage multiplier to hostile player-vs-player damage when the players' groups are at war.
- Default multiplier is 1.10 and is bounded to 1.00–2.00.
- Existing safe-zone protection runs at LOWEST and remains authoritative; missing/corrupt diplomacy data never grants the bonus.
- PropertyService now supports a persisted five-minute siege against group-owned claims. The attacker must return to the same chunk after the timer; online defenders in that chunk contest the attempt and restart the timer. A successful capture transfers the claim's group ownership in the same atomic property-store save, subject to the destination group's territory cap. Spawn-village protected chunks are excluded from siege capture.
- The Towns & Nations menu exposes siege start/progress/contest/capture feedback.
- CombatModule now depends on CommunityModule so the diplomacy service is available before combat rules are registered.

### Cross-server contracts
- Added a versioned, size-bounded `NetworkStateEnvelope` with a stable message ID, origin server, aggregate identity, revision, schema version and opaque payload.
- Added `NetworkStateTransport` contract for durable at-least-once delivery, receive and post-commit acknowledgement.
- Added `NetworkTransactionAuthority` contract to keep globally serialized economy operations separate from message transport.
- ServerIdentityProvider can optionally expose both adapters. NetworkIdentityService reports transport/transaction readiness only when the corresponding adapters explicitly report ready.
- The existing LocalServerIdentityProvider remains local-only and does not claim cross-server support.
- Added source tests for envelope validation and adapter readiness; not run.

## Explicitly not delivered

- No Velocity, BungeeCord or other proxy-specific adapter was selected or implemented.
- No shared database, distributed transaction authority implementation, profile replication, cross-server treasury settlement or live message consumer is active.
- No continuous attacker-presence tracking, siege weapons, war declaration cooldown, peace treaty cost or war exhaustion system is implemented. The siege timer persists between interactions; defender presence is checked when the capture attempt is made.
- No service-level or Paper integration tests were run.

## Safety and verification

- All changes are on `feature/standalone-core`; `master` remains untouched.
- No build, compilation, test execution, CI, JAR packaging, Paper runtime, Java/Bedrock client, live-server change, deployment, merge or release was performed.
- Source inspection and GitHub read-back are not build or runtime verification.
- Cross-server implementation remains gated on an Owner decision for proxy target and durable shared-state strategy. Any paid service requires separate approval.
