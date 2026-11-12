# Gameplay Feature Checklist Audit — 2026-11-12

**Purpose:** Compare the Owner's RPG feature checklist against the current PlatinumBridge source direction and avoid building duplicate systems.
**Branch reviewed:** `work/batch-14-and-source-backlog-2026-11-12`
**Evidence boundary:** Source and documentation review only. This is not build, runtime, balance or player acceptance evidence.

## Status meanings

- **Implemented in source:** a connected first-party source workflow exists; verification may still be open.
- **Partial:** a useful foundation exists, but the full requested player experience or recovery path is incomplete.
- **Missing / planned:** no complete connected implementation was confirmed in this audit.
- **Deferred / decision:** needs a product/balance decision or a later dependency-ready batch.

## 1. Core RPG systems

| Checklist item | Current position | Remaining work |
|---|---|---|
| STR/DEX/INT/VIT-style attributes | **Implemented in source (character build)** | Reconcile the current feature-gap register, review stat formulas and add player-facing explanations/balance acceptance. |
| Skill points on level-up | **Partial** | Character build has point allocation and derived stats; verify the exact earning/award journey and respec boundaries. |
| Mana pool | **Missing** | Add only as a shared resource service after ability costs/cooldowns are designed; no second stamina-like resource without clear purpose. |
| Stamina | **Implemented in survival; partial for RPG abilities** | Existing survival stamina drains/recovery are present. Ability/mount costs and cross-module spending are not unified. |
| Branching skill trees | **Partial** | Character build has a tree and specialisations; per-skill branching trees and node unlocks are not complete. |
| Super / ultimate abilities | **Missing** | Need per-class/skill design, telegraphs, cooldowns, costs, PvP/PvE limits and Bedrock-safe input. |
| Multiclassing | **Partial / decision** | Vanguard, Scout and Artisan specialisations exist; simultaneous class paths and switching rules need an explicit decision. |
| Custom HP beyond vanilla | **Not confirmed / planned** | Derived vitality/health effects need a single authoritative implementation and client display; do not stack competing max-health modifiers. |
| Respec | **Implemented in source** | Confirm current confirmation, cost policy and rollback behaviour; preserve non-destructive respec. |

## 2. Progression and content

| Checklist item | Current position | Remaining work |
|---|---|---|
| Leaderboards | **Partial** | Live-session rankings exist for XP, achievement points, skill and profession totals. Offline indexing and more categories remain. |
| Daily / weekly rewards | **Implemented in source (challenge claims)** | Daily/weekly/monthly challenge claims use atomic profile reward transactions; runtime reset/time-zone acceptance remains. |
| Achievements | **Implemented in source** | Profile records and reward unlocks exist; broaden milestone catalogue and test all claim paths. |
| Titles | **Implemented in source** | Profile title collection exists; richer display/equip journey and moderation policy can expand. |
| Gacha / loot tiers | **Missing** | Add a transparent weighted loot-table service with published odds, duplicate handling, pity/anti-abuse policy and idempotent claims. |
| RPG crafting recipes | **Partial** | Some first-party recipes/items exist (including medical supplies); no complete specialist recipe-discovery/station progression. |
| Gems / sockets | **Missing** | Needs item-instance schema, slot rules, extraction costs and anti-dupe transactions. |
| Custom enchantments | **Missing** | Needs a namespaced enchantment/effect registry and compatibility rules with vanilla enchants. |
| Death penalties / soulbound | **Missing / decision** | Decide whether death drops, XP loss or soulbound protection belong in the survival rules; avoid surprising players. |

## 3. Social and group play

| Checklist item | Current position | Remaining work |
|---|---|---|
| Parties | **Partial** | Existing party roster is used by cooperative dungeon/arena runs. Full invite/leader/roles, persistent recovery, shared XP/loot and chat workflow need a complete source audit. |
| Factions / guilds | **Partial** | Guild membership/roles and a native treasury exist. Shared storage, territory, guild progression and recovery remain. |
| NPC dialogue | **Partial** | A bounded branching dialogue graph and starter Village Guide exist; authored story/quest content and broader NPC service integration remain. |
| Player trading | **Partial / gated** | Item escrow exists, but general trading remains disabled pending complete restart/transaction acceptance. |
| Whispers / private chat | **Not confirmed / planned** | Check current command/menu routes before implementation; add block/privacy controls if absent. |
| Mail | **Partial** | Text mailbox and durable marketplace item parcels exist. General offline item/currency parcel workflows and retention controls remain. |

## 4. Economy

| Checklist item | Current position | Remaining work |
|---|---|---|
| Shops | **Partial** | Catalogue and native economy exist; complete purchase/sell UX, quantity/confirmation, stock/conditions and staff editing. |
| Auction house | **First source vertical slice** | Listings, escrow, search, buyer offers, buy-now, expiry, fees, receipts and delivery exist; full restart/concurrency acceptance remains. |
| Banking | **Partial** | Guild treasury/bank exists; personal bank/deposit/withdrawal UI is not confirmed. |
| Jobs income | **Partial** | Professions and skill XP hooks exist; action-based currency payouts with caps, anti-farm and receipts are not confirmed. |

## 5. World and mobs

| Checklist item | Current position | Remaining work |
|---|---|---|
| Dynamic mob scaling | **Partial** | Distance/depth and rank foundations exist; compose player/biome/world/group/moon/event factors under strict caps. |
| Custom bosses | **Partial** | Boss/encounter and phase foundations exist; authored multi-phase bosses, telegraphs, enrage, arenas and unique reward tables remain. |
| Dungeons / instances | **Partial** | Cooperative three-wave Forgotten Crypt/Arena sessions exist in safe loaded terrain. Isolated cloned worlds/inventories, room progression and full crash-resume/recovery are not provided. |
| Pets / companions | **Partial, expanded in Batch 14** | Durable identity, roster, stable/retrieve, owner mount and rename source workflows exist. Loyalty/levels, passive bonuses, active abilities and missing-entity recovery remain. |
| Random world events | **Partial** | Blood Moon/Acid Rain and five bounded Event Director adapters exist; broader events and reversible terrain-changing events remain deferred. |
| Region-based difficulty | **Partial** | Region/event and distance/depth foundations exist; a single composable region difficulty policy remains. |

## 6. UI and presentation

| Checklist item | Current position | Remaining work |
|---|---|---|
| HUD / ActionBar | **Implemented in source** | Coordinator supports rotating player/survival panels, action-bar priority, boss bars and personal mob tracker; runtime/client acceptance remains. |
| Scoreboard | **Implemented in source** | Conservative sidebar ownership/cleanup exists; verify coexistence with current server plugins. |
| GUI menus | **Implemented in source; acceptance open** | 52 menu routes are mapped in the current Batch 18 audit. Complete click-through, empty states, permissions and Bedrock input acceptance. |
| Holograms | **Not confirmed / integration decision** | Prefer an optional adapter to a supported existing display provider rather than duplicating an external plugin without need. |
| Particles / sounds | **Partial** | Effects exist in individual mechanics; no unified VFX catalogue/quality settings or full accessibility policy. |

## 7. Quality of life

| Checklist item | Current position | Remaining work |
|---|---|---|
| Kits | **Not confirmed / planned** | Add only if wanted; require item identity, class eligibility, cooldown and anti-duplication. |
| AFK detection | **Partial** | Anti-AFK contribution/cooldown rules exist for events; a general AFK state/kick policy is not confirmed. |
| Public player profiles | **Partial** | Profile, achievements, titles, privacy and live leaderboards exist; richer inspect-player page and offline stats remain. |
| Visible cooldown tracking | **Partial** | Some cooldowns are enforced/persisted; a unified player-facing cooldown HUD/menu is not complete. |
| Passive regeneration | **Partial** | Survival recovery exists; configurable RPG health/mana regeneration is not a unified system. |
| Encumbrance / weight | **Missing / optional** | Polarising feature; defer unless gameplay feedback specifically asks for it. |

## 8. Technical and integration

| Checklist item | Current position | Remaining work |
|---|---|---|
| PlaceholderAPI | **Partial** | Internal Platinum placeholder resolver exists; an optional external PlaceholderAPI adapter is not confirmed. |
| MySQL / SQLite | **Missing / architecture decision** | Current player/community stores are file-backed. Do not migrate until storage interfaces, async boundaries, schema migrations and scale evidence are ready. |
| Folia compatibility | **Not supported / unverified** | Current scheduler/entity access is Paper-oriented. Do not claim Folia compatibility without a deliberate region-threading audit. |
| Public API | **Planned** | Stable versioned service contracts, events and extension points are still required. |

## Highest-value missing systems

1. **A complete party/social group service** — invites, leader/roles, shared objective/XP/loot policy, party chat and restart/disconnect recovery.
2. **A shared combat ability/resource layer** — mana only if needed, ability costs/cooldowns, ultimate moves, telegraphs and HUD feedback; integrate with existing stamina and character builds.
3. **A unified encounter and loot layer** — authored bosses, phase/telegraph definitions, weighted loot and idempotent reward claims.
4. **Deeper dungeon progression** — build on the existing wave-run service rather than replacing it; add room/objective progression and robust recovery before cloned-world instances.
5. **Equipment depth** — custom enchantments, sockets, specialist crafting and repair, all backed by canonical item identity and atomic transactions.
6. **Storage and extension contracts** — async repository interfaces, SQL adapter decision, public API and optional PlaceholderAPI/Geyser adapters after Paper source stabilisation.

## Delivery order

- **Now:** finish Batch 14 supported companion/mount/starter-vehicle workflows; close Batch 18/19 source audits and reconcile stale status documents. Keep unfinished UI hidden or Coming Soon.
- **Next verification phase:** Batch 17 build/JAR and disposable Paper acceptance, plus the paused Batch 18/19 GUI, persistence and recovery drills. These are gates, not feature batches.
- **Next feature batch after reconciliation:** party/social group service first, then the shared ability/resource + encounter/loot vertical slice. Final numbering must follow the canonical roadmap reconciliation; do not assume Batch 17 is the next feature batch.
- **Later:** full dungeon instances, equipment sockets/enchantments, broader event/world systems, SQL adapter, public API and Folia research.

## Owner gameplay feedback

Gameplay feedback from the Owner is pending and should be added as acceptance findings before final balance/default decisions. It must not be treated as permission to deploy or change live MineKeep settings.

## Owner gameplay feedback — 2026-11-12

The Owner supplied an in-game chat screenshot and menu/HUD usability feedback. Record these as player-observed acceptance findings; they are not permission to build, deploy, or change live server settings.

### Menu sizing and inventory interaction

- **Main Nether Star / Platinum menu:** use a 54-slot (6-row double-chest) layout rather than the current approximately 27-slot (3-row) layout. Preserve enough space for navigation, features and status.
- **Inventory-transfer menus:** use the smaller 27-slot layout with the player inventory visible only when the player must move items into or out of the menu. Examples: selling, creating/listing a marketplace offer, sending items, and retrieving items.
- Do not show the player inventory by default on ordinary navigation, settings, information or feature menus.
- Acceptance: verify every page's intended inventory interaction; no accidental item movement, loss, duplication or inaccessible controls on Java and Bedrock.

### Scoreboard priority and rotation

- Keep essential survival values such as **thirst and stamina** in fixed, always-visible scoreboard positions.
- Rotate lower-priority information through the remaining available lines.
- Define explicit priority tiers so essential survival values never disappear during rotation; avoid duplicating the same values across static and rotating sections.
- Acceptance: confirm fixed values update promptly, rotating values continue to cycle, line limits are respected, and the sidebar coexists safely with other plugins.

### Screenshot observations requiring investigation

- Repeated `Could not place/remove furniture. Check your property permissions, target block and inventory.` messages occurred after the player claimed a chunk. Investigate the exact failure reason (claim ownership/trust, target block/face, furniture item identity, inventory state, protection event and pickup path). Replace the generic message with a specific reason where safe. Do not assume the claim itself should automatically grant every furniture action.
- `The server spawn is not configured or is unsafe.` indicates the spawn destination failed the existing safety/configuration checks. Verify the configured world, location, solid floor, two-block clearance, liquids, world border and protected footprint. Do not weaken safety checks to silence the message.
- `The Forge blueprint is not enabled yet`, `That node cannot be unlocked yet: insufficient points`, `The Sleeve development module is disabled`, and `The vehicle garage is not enabled on this server profile` appear to be disabled-feature or progression feedback, not proven defects. Confirm whether these are expected server-profile settings and ensure the menu communicates disabled/locked reasons clearly rather than presenting unavailable actions as usable.
- Achievement/cosmetic unlocks, chunk claiming, property home save/return and sidebar enable/disable messages show those paths were exercised, but do not prove persistence or cross-session correctness.

### Work boundary

These findings are now part of the gameplay acceptance backlog. Source investigation and documentation may proceed under the existing hold, but do not run builds/tests, package a JAR, launch a disposable Paper runtime, install/restart/change MineKeep, alter live config/data, merge or release without explicit Owner approval.



## Gathering feature follow-up — 2026-11-12

| Feature | Current source position | Remaining work |
|---|---|---|
| TreeChopper-style tree felling | **Implemented (unverified), limited first version** | Axe-only activation, bounded connected log-family search, nearby leaf-evidence validation and individual player block-break events are wired. Physical falling-block animation, leaf cleanup, auto-replant, stronger structure classifier and staging protection tests remain. |
| VeinMiner-style connected ore mining | **Implemented (unverified)** | Pickaxe + sneak activation, bounded connected-ore search, normal/deepslate family matching and individual block-break events are wired. Custom whitelist/permissions UI and staging protection/durability/XP acceptance remain. |
| Woodcutter profession | **Implemented (unverified)** | Added to the native profession catalogue and Jobs page; harvested log/wood variants award Woodcutter XP. Menu and progression acceptance remain. |

The prior source audit described both gathering engines as missing because it predated the current bounded GatheringChainService implementation. The current code had the switches disabled by default and lacked natural-tree validation, which made the user-facing experience effectively unavailable. Both features now receive a one-time settings migration to enabled defaults on existing installations.

**Verification:** source-only. No test/build/runtime/feature verification is claimed. GitHub Actions checks for commits 6abe3f9 and d8caa76 failed before exposing job steps or logs; the cause is not established. The Owner's existing pause on build/JAR/Paper verification remains in force.
