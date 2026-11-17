# Survival Core Batch 1 — Persistence, Rewards and Safe Entry Points

**Branch:** `feature/cross-platform-bedrock-foundation`  
**Status:** Implemented in source; CI/runtime verification is still pending. The observed GitHub Actions job failed before runner assignment (runner ID 0, no runner name, no steps or logs), so compilation has not yet been demonstrated.  
**Purpose:** Move the existing survival plugin toward a reliable first playable vertical slice. This batch does not expand the Five Sleeves sandbox or introduce new player-facing lore/content.

## Delivered

### 1. Movement progression now uses player profiles

- The existing step-counter API is retained for compatibility with reward calculations and placeholders.
- Grounded movement distance is written to the UUID-keyed Platinum profile statistic `movement.distance`.
- Existing profile join/quit/shutdown lifecycle now provides persistence across reconnects and restarts.
- Teleport events, cross-world movement, cancelled movement and rotation-only movement are excluded.
- A transient fallback remains when the profile module is deliberately disabled or unavailable.
- The statistic name reflects what the old handler actually measured: grounded movement distance, not literal footstep count.

### 2. Reward events use durable idempotency keys

- AuraSkills level-up rewards now use a stable transaction ID derived from player UUID, skill identity and new level.
- Repeated delivery of the same level-up event is rejected by the existing persistent reward ledger.
- Mob-kill economy rewards now run through the same reward transaction pipeline instead of depositing directly from the death listener.
- Mob-kill transaction IDs use the killed entity UUID, preventing duplicate deposits if the event is repeated.
- Vault economy responses are checked; failed deposits are reported as failed transactions rather than silently treated as successful.
- The optional Vault economy service is checked before the integration registers its listener/provider.

**Important limitation:** the ledger is an at-most-once safety gate, not a distributed atomic transaction across Vault or other external providers. Failed/started transactions still require operator reconciliation as documented in the reward ledger design.

### 3. Bridge reload and shutdown clean-up

- BridgeManager now unregisters a bridge's Bukkit listeners after disable, including partially initialised bridges.
- RewardProvider instances are removed from RewardsManager when their bridge stops or reloads.
- This prevents stale listeners and old provider instances from remaining active after bridge reloads.

### 4. Safe player menu entry point

- `/menu` is now bound to the existing Platinum menu route.
- The old automatic Nether Star placement in hotbar slot 8 has been removed because it could overwrite player inventory.
- The menu command delegates to the existing `shop_menu` provider when that command is installed and gives a clear unavailable message otherwise.
- The obsolete menu item listener has been removed; the command does not modify player inventory.

### 5. Placeholder and legacy cache safety

- Offline PlaceholderAPI requests no longer dereference a null Bukkit Player for online-only power/rank/step values.
- UUID-backed legacy cache reads remain available for offline requests.
- The legacy DataCache maps now use concurrent maps for safe asynchronous placeholder reads.
- BridgeManager owns the PlatinumBridge PlaceholderAPI expansion lifecycle and unregisters it on bridge reload/shutdown.

### 6. Regression coverage

- Added a profile model test confirming movement distance is accumulated under the normalised `movement.distance` statistic key.

## Acceptance checks still required

1. GitHub Actions obtains a runner, then Gradle clean test build completes and produces a plugin JAR.
2. Server starts with optional Vault economy absent without a startup exception.
3. Player movement distance increases only while grounded and survives quit/rejoin and restart.
4. Teleports and cross-world movement do not inflate the distance statistic.
5. Repeated AuraSkills level-up delivery grants only once.
6. Repeated mob-death reward delivery grants only once.
7. Bridge reload leaves one active listener/provider per integration.
8. `/menu` opens the external menu when available and never overwrites inventory.
9. Existing Platinum Sword, Grappling Hook and legacy gameplay paths remain intact.

## Scope boundary

- No merge, deployment, MineKeep file change, proxy change or live data migration was performed.
- The Five Sleeves module remains disabled by default and developer-only.
- Java/Bedrock presentation work remains subordinate to completing the survival gameplay slice.
