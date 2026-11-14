# PlatinumBridge — Unified HUD, Nameplates and Event Displays

> **Owner HUD correction — 2026-11-14:** This current direction supersedes the older health-display notes below. The compact sidebar must show visual thirst/stamina bars and must not duplicate native Minecraft health or hunger. The custom below-name health objective is disabled by default. The source change is implemented but not build- or runtime-verified.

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

Current compact layout:

    PLATINUM SURVIVAL
    ♦ THIRST   ■■■■■■■□□□
    ✦ STAMINA  ■■■■■■■■□□
    ----------------
    PLAYER / SURVIVAL
    Level: 24
    XP: 1,240
    Cash: $2,450.00
    ----------------
    Event: Blood Moon

Thirst and stamina remain fixed at the top as ten-segment visual bars, not raw percentages. Thirst is aqua when healthy; stamina is green. Both change to yellow at 50% or below and red at 20% or below, with a red warning marker at critical levels. Use Minecraft-friendly glyphs such as `♦`, `✦`, `■` and `□`; do not depend on emoji glyphs unless their rendering is verified on each supported client.

Minecraft's native HUD remains responsible for health and hunger. Do not duplicate either as sidebar rows; the custom below-name health objective is disabled by default. Exact survival values may remain available in a detailed status page rather than the compact sidebar.

Configurable rotating panels may alternate between Player (level, XP, balance, rank), Survival (temperature, conditions), Progress (skills, specialisation, next unlock) and World (biome, region, event, objective). Rotation should be slow and configurable. Keep essential values such as cash and level fixed if desired. Avoid rapid animation and excessive updates.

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

## Player request — native experience bar and compass navigation — 2026-11-12

**Design direction:** The vanilla experience-bar area should become a configurable PlatinumBridge status display, with Platinum progression as the preferred mode, while preserving the actual vanilla XP system and all existing compass/player-location behaviour.

### Native XP-bar overlay

- Preferred display: show the player's Platinum level as the displayed level number and Platinum XP progress-to-next-level as the bar fill. The canonical values come from the existing player profile and progression service; never infer progress from vanilla XP.
- Use a client-display-only experience update where the supported Paper/Bukkit API permits it (for example, the player's fake experience display method), rather than changing the player's real vanilla experience points, level, or progress. Verify the exact API and client behaviour against the project's pinned Paper version before implementation.
- Never call real XP setters merely to draw the Platinum bar. Vanilla XP must continue to work for enchanting, anvils, mending, orb pickup, death drops and any other vanilla/plugin consumers.
- Reapply the display after server-driven vanilla experience updates where necessary, but avoid a high-frequency packet loop. Refresh on progression changes and relevant vanilla XP events, with a low-frequency reconciliation only if testing proves necessary.
- If the server/API/client combination cannot safely separate display from real XP, fall back to the existing sidebar/action-bar presentation. Do not sacrifice vanilla XP integrity.
- Per-player modes: Platinum progression bar; vanilla XP bar; hidden/vanilla-only; optionally an admin-configured default. The player may switch modes from HUD settings. A server may disable the overlay globally.
- Platinum XP, vanilla XP, skill XP and profession XP remain distinct currencies. The bar is a display, not a currency conversion.
- On disable, reload, disconnect, profile-load failure or overlay toggle-off, restore the player's normal vanilla XP display using their actual current vanilla state. Do not restore a stale snapshot that overwrites XP earned or spent while the overlay was active.
- If Platinum progression is disabled or the profile is unavailable, gracefully show vanilla XP rather than a false level or empty Platinum bar.

### Compass and navigation preservation

- Existing player-finding / player-tracking compass behaviour is a protected compatibility requirement. Do not replace, repurpose, or silently change its target selection, permissions, range, visibility, or item interactions while adding HUD features.
- The current bounded source-path audit found Atlas landmarks and player-owned Atlas waypoints, but did not yet identify a dedicated source file named for a player-tracking compass. Trace all compass item creation, compass-target writes, commands, menus and event listeners before implementation; absence from a filename search is not proof the behaviour is absent.
- Add optional Atlas landmark navigation: select a configured landmark or a player's saved waypoint, then show direction and distance in a compact action-bar/sidebar/navigation HUD. If using the physical compass needle, change its target only while the player explicitly activates a navigation destination, and restore the previous target safely when navigation ends.
- A single compass needle can point to only one selected destination at a time. Player tracking and landmark navigation therefore need explicit selectable target modes, not simultaneous competing writes.
- Never override a compass bound to a Lodestone or other player-owned destination without clear opt-in and a reversible saved target. Do not force-load chunks to calculate routes.
- Respect world/profile boundaries, permissions, hidden/vanished players, party/team rules, privacy settings, and cross-world restrictions. Do not expose a player's location merely because another player owns a compass.
- Landmark destinations may include spawn, villages, player-built public hubs, dungeons, portals, event locations, shops, transport stops, and admin-authored points. Private player waypoints remain private unless explicitly shared.
- Navigation should distinguish exact distance from approximate direction/range where privacy or world rules require it. Nether/Overworld coordinate scaling must not be presented as a direct safe route; End and custom dimensions need their own destination validation.

### Other useful XP-bar / HUD modes to evaluate

- Skill focus: temporarily show the selected skill's level and progress while training it, without changing the underlying Platinum overall XP.
- Ability charge/cooldown: a temporary bar for a selected ability, only when no higher-priority navigation or progression display is active.
- Vehicle state: fuel/energy or race progress while mounted, if that vehicle feature is enabled.
- Event/objective progress: a short-lived objective meter, coordinated with boss-bar/action-bar priority rather than competing for the same space.
- Reward feedback: brief earned-XP progress feedback after a reward, without making the bar permanently flash or animate.
- Survival resources such as stamina should remain in their existing dedicated HUD/sidebar channels; do not overload the XP bar with several values at once.

### HUD channel ownership and priority

The HUD coordinator should arbitrate the experience-bar overlay as its own channel, independent of sidebar, action bar, boss bar, nameplates and compass destination. Suggested priority: explicit player-selected navigation/ability mode; temporary event/objective feedback; normal Platinum progression; vanilla XP display. Exact priorities and user override rules require a final design decision. Every channel must have an owner, expiry or persistent mode, cleanup path and independent config/player preference.

### Required acceptance tests before release

- Platinum level/progress display updates correctly at exact level boundaries and after every reward source.
- Vanilla XP value, level and progress remain unchanged by displaying Platinum progression.
- Orb pickup, enchanting, anvil use, mending, death, respawn, reconnect and other XP consumers continue to behave normally with the overlay enabled.
- Switching between Platinum and vanilla display never grants, removes or duplicates either XP currency.
- Disable/reload/profile-unavailable paths restore the current real vanilla display.
- Existing player-tracking compass behaviour is regression-tested before and after the feature.
- Selecting a landmark points to the correct same-world destination; changing or ending navigation restores the prior compass target.
- Player tracking and landmark navigation cannot silently overwrite each other or a Lodestone binding.
- Permissions, vanish, privacy, world changes, death, disconnect and destination deletion clean up tracking safely.
- Java and Bedrock clients are tested separately, including server/client version differences.

### Source-audit status and caution

The current HudModule source reads Platinum profile level and XP for its sidebar and owns scoreboard/action-bar/boss-bar channels; the inspected implementation does not yet provide a native experience-bar overlay. The Atlas source already contains configured landmark records and player-owned waypoint models. This makes the feature a natural extension of the existing HUD/Atlas architecture, but it is still a design proposal, not an implementation or a claim that player-tracking compass source has been fully traced.

## Compass source audit follow-up — 2026-11-12

### Confirmed existing Atlas navigation

- `AtlasCommand` implements `/atlas waypoint <add|list|remove|compass> [name]`.
- `waypoint add` saves the player's current position, rotation, world and active world-profile scope.
- `waypoint list` shows only the calling player's waypoints in the current world/profile.
- `waypoint remove` deletes only the calling player's named waypoint in that scope.
- `waypoint compass` looks up that player's waypoint and directly calls `Player.setCompassTarget(...)` with its coordinates.
- `AtlasWaypoint` records are player-owned and scoped to world and profile. `AtlasWaypointStore` persists them with bounded storage and a maximum of 25 per player/world/profile scope.
- Configured `AtlasLandmark` records are world/profile-scoped and used by `AtlasLandmarkListener` to detect proximity and award discovery records/Atlas points. The inspected listener does not itself expose a command/menu to select a landmark as a compass destination.

### Confirmed limitations / design consequences

- Waypoint compass selection directly overwrites the player's current compass target. No shared target arbitration, target ownership token, prior-target restoration, or explicit navigation-stop flow is present in the inspected `AtlasCommand` path.
- The current command does not show distance, bearing, ETA, route safety, destination status, or arrival notification.
- The current waypoint is tied to the current world and profile. Cross-world waypoint routing is not implemented by this command.
- Landmark discovery is implemented, but landmark navigation selection is not established by the inspected Atlas files.
- A bounded filename scan and the inspected command/Atlas files did not identify the separate player-finding compass behaviour mentioned by the user. This is not enough to conclude it does not exist: it may be implemented under a generic item, menu, ability, or utility class, or supplied by another plugin. Search all compass material creation, inventory interactions, compass target assignments, and player tracking commands/listeners before changing navigation.

### Navigation architecture requirement

Introduce a central navigation-target coordinator rather than allowing each feature to call `setCompassTarget` independently. It should track target owner/type, destination, scope, priority, privacy/permission policy, activation time and cleanup/restore behaviour. Candidate target types: personal Atlas waypoint, public Atlas landmark, spawn, party member, explicitly permitted player-tracking target, dungeon/event objective, and Lodestone-bound target. Lodestone or externally managed targets must be treated as protected and not overwritten by default. A player explicitly chooses one active target; the compass needle cannot point to several destinations simultaneously. The navigation HUD can show a selected target's name, direction and distance while the physical needle remains owned by the selected target.

### Next source-audit tasks

1. Search all Java sources and plugin descriptors/configuration for `setCompassTarget`, compass item creation/material checks, `CompassMeta`, lodestone target methods, player-tracking commands, and menu actions.
2. Identify whether player tracking is native PlatinumBridge code, a third-party integration, or a separate server feature; record its permission, privacy, target lifecycle and existing user journey.
3. Inspect the pinned Paper API version and client compatibility for a display-only experience-bar update. Do not implement until the method's effect on real vanilla XP and Java/Bedrock client behaviour is verified.
4. Add Atlas landmark selection and waypoint selection to the future navigation UI, retaining `/atlas waypoint compass` as a backwards-compatible entry point that delegates to the coordinator.

**Status:** Source audit only. No compass, HUD, XP, gameplay or server code was changed; no build or runtime tests were run.


## V2-06A ownership reconciliation — 2026-11-12

The source audit has identified two independent transient-display registries: HudModule has its own action-bar claims and boss bars, while UIService owns action-bar/title entries and a separate priority-arbitrated boss-bar queue. These are not yet one shared owner, so future event/mob/ability integrations must not assume that a request submitted to one coordinator competes with requests submitted to the other. V2-06B must map callers and define migration/compatibility before consolidation.

The 61-page menu dispatcher is fully covered at enum-to-switch level; seven category pages share one branch. The updated `MENU_ACTION_MATRIX.md` records the current count. This does not replace client-side route and inventory safety testing.
