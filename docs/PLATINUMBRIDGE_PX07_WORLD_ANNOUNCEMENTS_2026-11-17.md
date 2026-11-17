# PX-07 — World announcements and event alerts

**Date:** 2026-11-17  
**Branch:** `feature/standalone-core`  
**Status:** Shared announcement gateway and first event integrations implemented; local verification pending.

## 1. Shared announcement policy

Added `WorldAnnouncementService` and the pure `AnnouncementRules` cooldown gate.

- Importance levels: LOW, NORMAL, HIGH and CRITICAL.
- Configurable global opt-in and minimum importance.
- Per-category enable flags and cooldowns.
- World-scoped or global audiences.
- Cooldown state is bounded to 256 keys, rejects invalid/backwards time and cannot grow without limit.
- Default global setting is `core.announcements.enabled: false`; this prevents unexpected chat broadcasts until the owner opts in.
- The service sends messages only; it does not change weather, worlds, inventory, rewards or economy state.

## 2. Connected event sources

| Event | Announcement category | Behaviour |
|---|---|---|
| Boss defeat | `boss-defeats` | HIGH; once the tracked encounter completes |
| Elite / Champion defeat | `elite-defeats` | NORMAL; ranked hostile death |
| Configured rare mob drop | `rare-drops` | HIGH; immediate, only for configured material names |
| Important drop left on ground | `important-drops` | HIGH; after a configurable delay if the newly spawned item entity remains valid |
| Blood Moon start/end | `world-events` | HIGH on start, NORMAL on end |
| Acid rain start/end | `weather` | HIGH on start, NORMAL on end |
| Blizzard / Heatwave / Toxic Fog | `weather` | Event Director status changes |
| Supply drop | `supply-drops` | Warning, active and terminal status messages |
| Thunderstorm start/end | `weather` | NORMAL on start, LOW on end |
| Community/tournament | `community` | Global gateway exposed through `CommunityModule.announceCommunityEvent`; no automatic tournament source exists yet |

### Important-drop safety

The watcher only considers drops from hostile Monsters, vanilla bosses or ranked bosses. It captures existing nearby item-entity IDs before the death drops spawn, then scans once on the next tick and tags only newly observed matching items. After the configured delay (15–600 seconds, default 90), it announces only if the tagged item entity is still present. It does not announce block drops, player-dropped items or items that have already been collected/despawned.

Both `rare-drops.materials` and `important-drops.materials` are empty by default. The owner must list exact Bukkit material names; no item-value assumptions are made. The two lists are independent, so an item can be announced immediately as rare and later as still unclaimed if configured in both.

## 3. Configuration

The new `core.announcements` block contains:
- global `enabled` (false by default);
- `minimum-importance`;
- category-level `enabled` and `cooldown-seconds`;
- explicit material lists for rare and important drops;
- `important-drops.delay-seconds`.

The global switch must be enabled before any of the new broadcasts are sent. Existing local event titles/messages remain available while the global switch is off.

## 4. Remaining announcement work

- No automatic tournament or community-event producer exists yet; the CommunityModule gateway is ready for future event services or staff commands.
- Natural rain start/end is not broadcast; thunderstorm transitions and Platinum severe-weather events are.
- Rare-drop announcements are material-configured, not automatically inferred from price/rarity.
- Important-drop detection is a next-tick nearby-item scan. It deliberately excludes pre-existing item entities to avoid false announcements; if a new drop merges into a pre-existing stack before the scan, that drop may not be tracked.
- Java/Bedrock chat rendering, cooldown behaviour, and delayed pickup/despawn handling still need runtime verification.

## 5. Verification boundary

Unit tests were added for cooldown policy and important-drop material/delay rules. They have not been run. No JAR build, Paper/MineKeep runtime test, live configuration edit, live world change, deployment, merge or release has been performed.
