# PlatinumBridge V2 — Minecraft Loop Reuse Register

**Version:** V2  
**Approved direction:** 2026-11-12  
**Purpose:** identify vanilla Minecraft activities that become dead ends after their first reward, then turn them into optional repeatable quests, events, collections, progression and community activities.

This is a design register. Vanilla mechanics and exact behaviour vary by Minecraft version; verify the target Paper/Minecraft version before implementation. Do not damage a server's existing world or override vanilla progression without explicit configuration.

## Design rules

- Preserve vanilla behaviour by default. Add PlatinumBridge progression around it rather than silently replacing it.
- Offer a vanilla-preserving mode and, where appropriate, a separate event/instance mode.
- Do not duplicate unique first-time rewards. Dragon egg, first-kill rewards and one-off discoveries need special handling.
- Use contribution-based rewards where many players participate; prevent AFK, tag-only and repeated low-effort farming.
- Use shared quest, encounter, party, economy, collection, event and reward services.
- Support solo, party, guild and server-wide participation.
- Allow each loop, reward and event to be disabled independently.
- Use earned in-game currency and item rewards as configurable sinks/incentives; do not assume real-money monetisation.
- Keep region, world, dimension, claim and permission checks.

## A. The Ender Dragon and End progression

Vanilla design facts to verify against the target version: the Ender Dragon can be resummoned using four End Crystals around the exit portal; the first kill gives the unique egg and a large XP reward, while later kills provide less XP; subsequent fights can generate End Gateways up to the vanilla limit. The dragon egg is not a repeatable drop in ordinary vanilla play.

PlatinumBridge opportunities:
- First dragon kill: server campaign milestone, first-kill quest, unique achievement/title and first-egg stewardship objective.
- Repeat dragon hunts: boss contracts, party challenges, scheduled public events and escalating difficulty tiers.
- Dragon egg: unique trophy, guild trophy, museum exhibit, relic quest item, server collection objective, portal/event key or optional crafting catalyst. Never duplicate the first egg by default.
- Dragon's Breath: advanced alchemy, crafting, potions, enchantments or rare trade material.
- End Crystals: controlled summoning resources, event tickets or special encounter requirements.
- End Gateways: exploration milestones and unlocks for outer-island destinations.
- End Cities and End Ships: repeatable expeditions, loot contracts, shulker collections, elytra flight challenges and treasure maps.
- Ender Warden / Dragon Warden NPC: event registration, schedule, party size, entry requirements, tickets, transport, spectator options and reward explanation.
- Public event arena: group health/phase objectives, crystal mechanics, support roles, contribution tracking, personal/guild rewards and leaderboards.
- Separate event instance or controlled arena option so public events do not interfere with the main End, dragon egg or gateway progression.
- Dragon loot tables: configurable repeat rewards, rare cosmetics, materials, trophies and quest items, with anti-farm limits and transparent reward rules.
- Repeat fights can repair/reset the vanilla crystal pillars only through vanilla-safe mechanics or a dedicated instance; do not surprise-reset the main world.

## B. Major bosses and hostile structures

| Vanilla activity | Repeatable PlatinumBridge loop |
|---|---|
| Wither | Repeat boss contracts, beacon progression, skull hunts, group arena, escalating challenge modifiers and contribution rewards. |
| Elder Guardians / Ocean Monument | Underwater raid chain, relics, conduit progression, treasure rooms, oxygen/survival challenges and ocean reputation. |
| Woodland Mansion | Repeatable mansion expedition, room objectives, evoker/illager bounty, rare collections and map contracts. |
| Pillager Outposts | Patrol missions, outpost assaults, supply recovery, invasion events and settlement threat reduction. |
| Village raids | Settlement defence, town reputation, guard contracts, raid difficulty tiers and community rewards. |
| Ancient Cities / Warden | Deep-dark expedition, stealth/noise challenges, relic recovery, warden survival and high-risk contracts. |
| Trial Chambers | Repeatable trial tiers, wave objectives, vault keys, challenge modifiers, party score and weekly rotations. |
| Ominous Vaults | Rare-key objectives, vault collection, risk/reward challenge and controlled loot tables. |
| Bastions | Piglin faction reputation, treasure contracts, route discovery, bartering objectives and Nether expeditions. |
| Nether Fortresses | Blaze hunts, fortress clear contracts, wither-skeleton hunts, brewing progression and fortress boss variants. |
| Strongholds | Stronghold discovery, portal repair/activation quests, library/relic collection and End access milestones. |
| End Cities | Expedition contracts, shulker hunts, rare loot, map completion and endgame collections. |
| End Ships | Elytra/dragon-head objectives, flight trials, treasure recovery and rare trophy collections. |
| Ocean monuments | Multi-stage underwater dungeon chain, guardian bounties, conduit projects and regional sea events. |
| Mineshafts | Mining expeditions, abandoned-cart recovery, cave-in events, rare ore/archaeology objectives and rescue missions. |
| Ruined portals | Ancient portal restoration, coordinate discovery, cross-dimension route unlocks and relic quests. |

## C. Villages, settlements and factions

- Village protection and rebuilding contracts.
- Villager profession reputation, supply contracts and regional merchant demand.
- Wandering Trader rotating stock, rare collector requests and travel-route sightings.
- Pillager patrols, outpost control, faction hostility and settlement defence.
- Town/nation projects: beacon, roads, walls, farms, markets, transport and public services.
- Village reputation based on trade, defence, rescue and hostile actions.
- Optional NPC schedules, guards, patrols, trading routes and population simulation.
- Settlement state can change temporarily during raids, invasions, festivals and world events.

## D. Nether activities and economy

- Piglin bartering contracts, regional Nether markets and resource exchange.
- Blaze rod/powder and fortress expeditions.
- Bastion treasure recovery and piglin faction standing.
- Nether biome discovery and dangerous destination unlocks.
- Ancient debris/netherite progression quests with anti-farm controls.
- Ruined portal repair and cross-dimensional travel milestones.
- Optional heat, fire, lava and survival hazard modifiers.

## E. Gathering, crafting and survival loops

| Vanilla activity | Repeatable PlatinumBridge loop |
|---|---|
| Mining | Resource contracts, geological surveys, rare node discovery, living resource regions, timed mining events and tool mastery. |
| Woodcutting | Forestry contracts, replanting, tree species collections, sustainable harvest bonuses and regional depletion/recovery. |
| Farming | Crop quality, seasonal orders, food supply contracts, community harvests and animal husbandry. |
| Fishing | Species bestiary, bait/rod progression, tournaments, treasure catches, daily requests and regional fish populations. |
| Hunting | Bounties, tracking, rare variants, trophies, ecological reputation and population balance. |
| Archaeology | Relic collections, museum donations, pottery-shard sets, excavation sites and expedition quests. |
| Sniffer | Ancient plant cultivation, seed discovery, botanical collections and rare crop recipes. |
| Villager trading | Merchant reputation, supply/demand, trade route contracts, regional prices and rotating demand. |
| Piglin bartering | Nether exchange contracts, rare barter collections and risk-adjusted regional economy. |
| Brewing | Potion commissions, ingredient discovery, specialist recipes and alchemy mastery. |
| Enchanting | Enchantment research, scroll/relic collections, crafting contracts and optional research progression. |
| Anvil/smithing | Repair commissions, upgrade contracts, trim collections, crafting mastery and salvage loops. |

## F. Collectibles, trophies and cultural loops

- Mob heads: bounty trophies, museum exhibits, guild halls and collection rewards.
- Music discs: collector requests, music events, museum sets and jukebox challenges.
- Armour trims: exploration/crafting collections, style showcases and cosmetic milestones.
- Banner patterns: guild identity, town flags, faction collections and design contests.
- Pottery sherds: archaeology collections, museum completion and decorative rewards.
- Goat horns: sound collections, music challenges and community performances.
- Maps: cartography, treasure routes, exploration journals and shared expeditions.
- Fossils/rare structures: archaeology, museum exhibits and discovery achievements.
- Dragon egg, dragon head, trophies and rare relics: unique ownership rules, display rights and non-duplicating collection progress.

## G. Travel and movement loops

- Elytra races, timed flight routes, ring courses and aerial delivery missions.
- Horse/mount endurance, obstacle courses, stable progression and breeding collections.
- Minecart/rail delivery, passenger routes, station contracts and transport networks.
- Boat races, river/ocean exploration, fishing expeditions and rescue missions.
- Nether route discovery, safe corridor building and portal network projects.
- Biome discovery → Wayfinder unlock → currency-paid return travel.
- Party/group expeditions, guild travel hubs and event transport.
- Rewards must account for route completion, not merely starting/teleporting.

## H. Community and server-wide loops

- Public dragon, Wither, raid, monument and trial-chamber events.
- Community resource drives and settlement-building projects.
- Regional boss alerts and rotating high-risk zones.
- Seasonal festivals, fishing tournaments, build contests and collection exhibitions.
- Server-wide progress bars, contribution rankings and milestone rewards.
- Spectator modes and safe event transport.
- Event cancellation/restart recovery and duplicate-safe rewards.

## I. Reward and anti-exploit framework

Every reusable loop should define:
- First-time reward versus repeat reward.
- Unique item ownership and duplicate policy.
- Solo, party, guild and server-wide reward distribution.
- Contribution formula and AFK/low-effort exclusion.
- Daily/weekly/seasonal limits and diminishing returns.
- Currency/item sinks and regional economic impact.
- Quest, achievement, collection and leaderboard updates.
- Death, disconnect, restart, cancellation and rollback behaviour.
- World reset or resource regeneration behaviour.
- Permission, claim, world and dimension checks.

## J. Priority for first reusable content

1. Dragon first-kill and repeat-event framework.
2. Wither and raid/settlement defence contracts.
3. Trial Chambers and Ancient City expeditions.
4. Ocean Monument and Nether fortress/bastion chains.
5. End City/End Ship exploration and collections.
6. Fishing, archaeology, farming and villager-trade contracts.
7. Elytra/mount/boat/minecart races and delivery missions.
8. Museum, trophy hall and long-term collections.

The order is provisional and depends on the shared quest, encounter, party, event, reward and economy foundations being ready.


---

## V2-01 source audit overlay — 2026-11-12

This section distinguishes the planned vanilla-loop catalogue above from what current source evidence establishes. It does not remove or downgrade the approved design opportunities.

### Shared source foundations confirmed

- Event Director: scheduled/manual event lifecycle, validation, contribution and reward-claim methods; event kinds include Blood Moon, Acid Rain, Zombie Horde, Supply Drop, Blizzard, Heatwave, Toxic Fog, Drought, Flood and Meteor Shower.
- Encounter Director: persistent generic BOSS, MINI_BOSS, HORDE, DUNGEON, ARENA and WAVE records; active encounters are marked interrupted on restart rather than silently replayed.
- Boss phase rules: four health phases and capped damage-contribution XP calculation.
- Quest service: activity hooks include block breaking, fishing, mob death, movement, villager interaction, crafting, joining/leaving and bed-leave.
- Discovery service: idempotent first-discovery records.
- Spawn village: bounded starter blueprint editing, safe-region controls and NPC interaction foundations.

### Important limitations

- Event Director domain kinds do not prove their runtime adapters are active; its domain service deliberately does not spawn entities, edit blocks, load chunks or award items.
- Generic boss phases do not prove an Ender Dragon-specific encounter.
- No complete Dragon first-kill, unique egg stewardship, repeat event, Dragon's Breath economy, gateway progression or public Dragon event was confirmed in the focused source audit.
- Generic discovery does not provide the paid Wayfinder return-travel journey.
- Generic quests do not prove authored contracts for every structure, boss, dimension or collectible.
- The current Encounter Director interrupts active encounters on restart; each event/instance needs a deliberate resume, cancel/refund or staff-recovery policy.

Detailed source comparison: [V2-01 Part 6 — Vanilla Loop Audit](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_6_VANILLA_LOOPS_2026-11-12.md).

### Required source-status rule

Use “partial generic foundation” when shared services exist but a named vanilla loop is not connected. Only mark a loop implemented when its trigger, objective, reward, unique-item policy, permissions, persistence/recovery and player-facing journey are all traceable.
