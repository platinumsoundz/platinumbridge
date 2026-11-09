# PlatinumBridge — Unified HUD, Nameplates and Event Displays

**Status:** Initial native HUD and player-nameplate foundation added to source; not compiled or runtime-tested. Mob nameplates and boss-bar arbitration remain unimplemented.
**Date:** 2026-11-09
**Scope:** One coordinated native Paper display system.

## 1. Display goals

Provide a consistent, readable survival-RPG interface without allowing independent systems to overwrite one another. Every display must have one owner, defined priority, lifecycle cleanup and configurable visibility.

The system covers player nameplates with overall level and optional rank/title; mob nameplates with mob level and rank; event and boss bars; a compact sidebar information board with cash, level and rotating information; action-bar notifications and contextual survival alerts; optional tab-list formatting.

## 2. Player nameplates

Illustrative format: Ashley [Lv. 24]. Optional rank/title prefix and party/team colour must not hide the level.

Use the canonical player profile/progression service as the sole source of overall level. Refresh only when relevant data changes or on a modest scheduled interval. Respect vanish, staff visibility and permission rules. Keep names readable, avoid exposing private balance or health, and handle profile loading, reconnect, world changes and respawn.

## 3. Mob nameplates

Illustrative formats: Zombie [Lv. 8], Veteran Skeleton [Lv. 17], Elite Cave Stalker [Lv. 32].

Use the mob profile/rank/level service as source of truth. Preserve configured custom names. Show names only when useful: nearby, targeted, elite/boss, or operator-configured categories. Common mobs may be hidden by default. Clear metadata on death, despawn, chunk unload and disable. Nameplates must never affect XP or loot.

## 4. Boss-bar coordinator

The existing UI service has a basic native BossBar channel with priority and expiry. It is not yet a complete multi-source event/boss-bar queue.

One coordinator accepts typed requests for boss health, Blood Moon/Acid Rain/Horde state, supply-drop objectives and temporary warnings.

Priority proposal: (1) active boss encounter, (2) critical survival/world warning, (3) major world event, (4) timed objective/supply drop, (5) low-priority information.

Only one Platinum boss bar is visible per player at a time. Higher priority pre-empts lower priority; lower requests queue or expire. When a high-priority bar ends, resume the next valid request. Requests need owner IDs, lifetime, priority, progress provider, audience and cleanup callback. A source may update/cancel only its own request. Finished events must not leave stale bars. Do not remove vanilla or other-plugin bars.

## 5. Compact sidebar information board

Use one Platinum-owned sidebar objective per player. Keep it compact and update only when displayed values change.

Suggested layout:

    PLATINUM SURVIVAL
    Level: 24
    XP: 1,240 / 1,500
    Cash: $2,450.00
    ----------------
    Agility: 12
    Thirst: 78%
    Stamina: 91%
    ----------------
    Event: Blood Moon

Configurable rotating panels may alternate between Player (level, XP, balance, rank), Survival (thirst, stamina, temperature, conditions), Progress (skills, specialisation, next unlock) and World (biome, region, event, objective). Rotation should be slow and configurable. Keep essential values such as cash and level fixed if desired. Avoid rapid animation and excessive updates.

## 6. Shared ownership and coexistence

A single HudCoordinator owns Platinum's scoreboard, nameplate/team formatting, boss-bar arbitration and update cadence.

A single per-player scoreboard instance is shared by Platinum sidebar objectives and Platinum player-name teams. Sidebar, below-name health objective and nameplate teams have distinct explicitly configured slots/objectives.

Never replace the server main scoreboard blindly. Detect conflicts with other plugins. If another plugin owns the scoreboard/team formatting, Platinum can independently disable its sidebar or nameplate channel while retaining action bars and boss bars. Optional adapters may cooperate with external scoreboard plugins later; none is mandatory.

On quit, world changes, disable and reload, remove only Platinum-owned objectives, teams and boss bars. Never clear another plugin's display state. Each channel is independently configurable.

## 7. Native placeholders

Extend the native PlaceholderService as shared data source. Planned tokens include %platinum_name%, %platinum_level%, %platinum_xp%, %platinum_balance%, %platinum_rank%, %platinum_skill_agility%, %platinum_thirst%, %platinum_stamina%, %platinum_temperature%, %platinum_event_name%, %platinum_event_time_remaining%, plus entity-context %platinum_mob_level% and %platinum_mob_rank%.

Unknown placeholders should remain intact or use a configured fallback. Avoid repeated profile/economy lookups for every line; use snapshots/caches with invalidation.

## 8. Configuration proposal

Illustrative only; reconcile exact keys with current configuration before coding:

    core:
      hud:
        enabled: true
        update-interval-ticks: 20
        nameplates:
          players: true
          mobs: true
          common-mobs-only-when-targeted: true
          show-overall-level: true
          show-rank: true
        sidebar:
          enabled: true
          rotate-seconds: 8
          show-balance: true
          show-level: true
          show-survival: true
          show-event: true
        boss-bars:
          enabled: true
          arbitration: true
          show-events: true
          show-boss-health: true
        action-bar:
          enabled: true
        compatibility:
          respect-external-scoreboards: true

Every channel is independently switchable. Disabling the HUD must not affect gameplay.

## 9. Testing and acceptance

- Verify player level changes update nameplate and sidebar.
- Verify mob levels/ranks display correctly and vanish on death/despawn.
- Verify common mobs do not clutter the screen.
- Run Blood Moon, Acid Rain, Horde, supply drop and boss encounter simultaneously; verify priority, pre-emption and resumption.
- Verify one event ending does not clear another source's active bar.
- Verify sidebar rotation and static cash/level fields.
- Verify values update without flicker or excessive packets.
- Verify independent player HUD settings.
- Verify reconnect, respawn, world change, reload and shutdown cleanup.
- Test with another scoreboard/team plugin present and absent.
- Confirm Platinum cleanup never removes another plugin's objectives, teams or boss bars.
- Record Java and Bedrock behaviour separately.

## 10. Current source status

- Existing UIService manages action bar, title and a basic per-player boss bar with priority/expiry.
- Existing PlaceholderService resolves player profile, level, XP, balance, skills and survival tokens.
- Player profiles and overall progression exist.
- Current UI channel enum does not include sidebar, player/mob nameplates or event-specific HUD ownership.
- Initial `HudModule` creates a Platinum-owned sidebar and player-level nameplate teams when a player is still using the server main scoreboard. It skips players already assigned an external scoreboard and restores the main scoreboard on shutdown only when its own board remains active.
- Players can toggle their own sidebar and player nameplates through the Nether Star menu; preferences are stored in player persistent data.
- Admins have a separate Nether Star RPG Systems Controls page for global config gates, including mob nameplates and the planned boss-bar arbitration switch.
- The HUD attaches only when the player is using an empty server main scoreboard; it skips populated main scoreboards and player scoreboards already owned by other plugins.
- Sidebar currently displays level, XP, balance, Agility, thirst and stamina, refreshing on a configurable interval and skipping unchanged frames.
- MobProfileModule can show spawn-time hostile-mob level nameplates when the mob profile master switch and mob-nameplate switch are enabled and common-mob visibility is enabled. It preserves pre-existing custom names. Runtime updates/removal after config changes, elite rank formatting and chunk lifecycle cleanup remain incomplete.
- Entity-context placeholders and multi-source boss-bar arbitration remain unimplemented. The existing basic boss-bar service remains separate.
- This specification is not a claim that the complete HUD is implemented, build-verified or runtime-tested.

## Implementation update — 2026-11-09

- The existing `HudModule` provides a first sidebar with player level, XP, cash, Agility, thirst and stamina, and player nameplates with level prefixes. It respects non-empty main scoreboards rather than replacing them.
- Per-player sidebar and player-nameplate preferences are persisted in player persistent data and exposed through the Nether Star HUD settings page.
- Mob rank/nameplate output now receives its data from `MobProfileModule` when mob profiles are enabled.
- Aerial stamina feedback uses the existing action-bar channel.
- **Boss-bar arbitration now has a source foundation:** owner-scoped requests, priority selection, expiry, explicit owner clearing and restoration of the next valid request are implemented in `UIService`. Existing `bossBar(...)` calls remain compatible through a legacy owner ID.
- **Still outstanding:** wiring all boss/event systems to distinct owner IDs, event-specific boss-bar lifecycle, rotating sidebar panels, robust cross-plugin scoreboard ownership/teams, party/rank/title player-nameplate formatting, and player-side mob-nameplate preferences.
- HUD work is source-only and not build/runtime verified. External scoreboard conflicts are intentionally handled conservatively by skipping attachment.


## Health displays and combat feedback — 2026-11-09

- Player health is exposed as vanilla heart indicators beneath player names on Platinum-owned scoreboards, with a numeric current/max HP line in the Platinum sidebar.
- Mob nameplates include current/max HP alongside rank, entity type and level. The owned nameplate is refreshed every 10 ticks so damage and healing are reflected; non-Platinum custom names are not overwritten.
- Successful Ground Hunter, Agile Skirmisher and Climbing movement bursts send a short, nearby-player action-bar cue. The action bar is intentionally used instead of the boss bar: boss bars remain reserved for boss/event progress and keep their priority arbitration.
- Player health display is individually toggleable in the Nether Star HUD settings. Server-wide health lines and mob ability cues are independently configurable from the admin Health & Combat Feedback page.
- This tranche is source-only and not build/runtime verified. Scoreboard interoperability and visual clutter require separate Paper gameplay testing.
