# PlatinumSurvival Comparable-Server Benchmark and Feature Roadmap

## Purpose

This is a feature-gap reference for PlatinumBridge. It compares public feature descriptions from established survival/RPG-style servers and identifies systems worth implementing natively. These are design references, not instructions to install their plugins or copy their economies.

## Comparable server patterns observed

| Reference server | Publicly described features | Useful design lesson |
|---|---|---|
| OasisMC | Eleven use-based skills, Towny claims, twelve jobs, fixed-price server shop, auction house, player warp shops, scam-resistant trade window, daily and long-form quests, battle pass | Make the economy player-driven as well as server-backed; connect skills, jobs, claims, markets and quests |
| MCLastoria | Hand-built dungeons, custom bosses, dungeon currency, player-run shops, bidding auction house, monthly-reset mining world, towns and wars | Add repeatable PvE content with its own rewards and a market that supports player trading |
| MellowCraft | Jobs, over a thousand quests, custom fishing, custom brewing, auction house, chest shops, player warps, dungeons, King of the Hill and pets | Give players several different ways to earn and spend money; make fishing, brewing and events meaningful |
| BlockHaven | RPG skills, jobs, player market, auctions, land claims, rollback protection, graves, bosses, dungeons, airdrops, pets, voting rewards, leaderboards and a live map | Long-term survival needs protection, community systems, exploration rewards and regular events |
| TownifyMC | Persistent towns/nations, player-operated markets, jobs, AuraSkills progression, custom dungeons, bosses and quests | Town/community progression can become a long-term goal that ties the rest of the server together |

Reference pages:
- https://algorithmoasismc.com/
- https://mclastoria.com/
- https://minecraft.page/server/mellowcraft.org/
- https://blockhaven.net/
- https://modrinth.com/server/townifymc/

## Marketplace expansion now being built

The original Platinum Marketplace catalogue remains the manually configured source of truth for its existing products. The new catalogue fallback automatically adds missing player-obtainable vanilla items from the Paper Material registry, so a newly introduced vanilla item does not require a manually written YAML product before it can appear in the shop.

Rules:
- Explicit YAML products always win and preserve their individual bundle size and price.
- Missing vanilla items are added once, grouped into the existing eight category tabs.
- Every generated item receives a deterministic item-specific buy price and a sell-back price.
- Rare and endgame materials receive premium values; ordinary building materials and food remain cheaper.
- The default generated sell-back ratio is 20% of the buy price and can be changed in config.
- Admin/technical-only items such as command blocks, barriers, structure blocks, debug sticks and knowledge books are excluded. Unconfigured generic spawners are excluded because Platinum only sells the four typed, owner-aware spawner products.
- The catalogue cap is 3,000 products. The GUI retains the existing Platinum Marketplace layout and category pagination.
- Generated prices are a starter economy model, not final balance approval. They must be tested against actual money generation, jobs, drops, farming and player trading before the server goes live.

Configuration:
- `core.shop.catalogue.auto-include-vanilla-items`
- `core.shop.catalogue.default-sell-ratio`
- `core.shop.catalogue.maximum-generated-price`

## Existing PlatinumBridge foundations

Already present in the development branch:
- Native Platinum economy and configurable marketplace.
- Existing eight marketplace categories, buy/sell transactions and paginated GUI.
- Native Auto-Sell Chest with owner protection and scheduled sales.
- Native typed zombie, skeleton, spider and creeper spawners.
- Eleven use-based RPG skills and progression rewards.
- Survival systems including thirst, stamina, body temperature, injuries, infections, medical items, Acid Rain and Blood Moon.
- Existing Platinum Nether Star menu and a disabled Forge blueprint foundation.
- Standalone-plugin direction: no third-party gameplay plugin dependency.

## Nether Star menu-first player experience

The Platinum Nether Star is the primary in-game hub for ordinary player features. Players should be able to reach and use normal gameplay systems through graphical inventories without having to stop and type chat commands.

### Current menu destinations

The existing Platinum menu already provides graphical entry points for:
- Marketplace browsing, category pages, buying and selling.
- Skills and skill progress.
- Player profile and Sleeve collection/loadout.
- Platinum progression.
- Survival and health status.
- Platinum Forge blueprints and upgrade confirmation.
- Online-player browsing and secure item-trade requests.

The Nether Star remains the primary entry point. `/menu` is a convenience fallback if the access item is unavailable, not a requirement for normal play.

### Mandatory rule for every future player-facing feature

Every new player-facing module must include its menu screens and navigation as part of the same implementation slice. A feature is not considered player-ready merely because its service, command or backend exists.

Examples:
- Player shops and auction house: browse/search, listing creation, purchase, collection and transaction history screens.
- Jobs and professions: job selection, active job, progress, rewards and change/cooldown screens.
- Quests: quest board, details, accept/abandon, objectives, progress and reward collection.
- Claims and towns: map/overview, claim controls, member roles, trust and settings.
- Homes and warps: saved destinations, travel confirmation, cooldown and permission feedback.
- Dungeons, bosses and events: activity board, party/lobby, requirements, status and rewards.
- Pets, parties and guilds: collection/management, invitations, member lists and settings.
- Equipment and Sleeves: collection, equipped state, upgrade paths, item details and confirmation screens.
- Medical and survival items: condition overview, treatment guidance and available actions where safe.

### Interaction standards

- Keep ordinary player actions inside menus wherever practical; commands may remain as optional shortcuts and staff/developer tools.
- Never make a player type a command to accept a normal trade, collect a reward, buy/sell an item, manage a job, use a home or access a routine feature.
- Use confirmation screens for irreversible or costly actions, and show the exact cost and items before committing.
- Show useful live status, requirements, locked reasons, pagination and clear back navigation.
- Menus must not silently consume items or currency. Revalidate permissions, stock, prices, ownership and requirements on the server when the player confirms.
- Support mouse, keyboard, controller and touch-friendly interaction through standard inventory click handling; avoid relying on chat-only input.
- Keep staff administration and technical diagnostics separate from the normal player menu.
- If a feature is not ready for safe GUI use, keep it disabled rather than exposing a misleading or incomplete menu option.

A future feature's acceptance checklist must include: menu entry, complete player workflow, confirmation/cancellation, permission handling, persistence, and GUI interaction tests.

## Feature gaps worth adding

### Economy and trading
1. **Secure item trade window — first implementation committed:** online-player requests, expiring invitations, shared item escrow GUI, per-player confirmation, confirmation reset on offer changes, capacity checks and cancellation/disconnect refunds. Current version is item-only and memory-backed; durable escrow recovery and currency atomicity remain release blockers (see `docs/PLAYER_TRADING_SYSTEM.md`).
2. **Player-owned chest shops:** owners set item, quantity, buy price and sell price; protect stock and earnings; browse/search shops.
3. **Auction house:** fixed-price listings first, then optional timed bidding; listing fees, expiry, offline delivery and anti-duplication transaction records.
4. **Player payments and bank accounts:** pay another player, deposit/withdraw, optional bank storage and transaction history.
5. **Dynamic supply and demand:** controlled price movement based on server-wide buys/sells with minimum/maximum bounds and anti-manipulation controls.
6. **Economy sinks and taxation:** optional market fees, auction listing fees, claim upkeep, repairs and service costs to control inflation.
7. **Multiple currencies:** only introduce special currencies when tied to real gameplay loops (dungeon tokens, event tokens, seasonal rewards), not as redundant wallet clutter.

### Survival and world ownership
1. **Land claims and trust:** claim creation, resizing, member roles, container protection, explosions and configurable world rules.
2. **Block/container audit and rollback:** record who placed/broke blocks and accessed containers; staff can inspect and selectively roll back grief.
3. **Homes, warps and spawn navigation:** limits, cooldowns, warm-up cancellation on damage/movement and permissions.
4. **Death recovery/graves:** configurable grave or recovery marker with owner-only access and expiry; do not remove the normal risk of death without a clear rule.
5. **Resource-world lifecycle:** optional mining world resets, warning announcements, safe player evacuation and preserved main-world builds.
6. **Live world map integration:** expose a read-only map/status endpoint only if the hosting environment supports it without an unwanted paid dependency.

### RPG, professions and content
1. **Jobs/professions:** miner, lumberjack, farmer, hunter, fisherman, builder, crafter, brewer and enchanter; reward actual actions with anti-farm checks.
2. **Skill abilities and specialisations:** meaningful unlocks, passive effects and active abilities for the existing eleven skills.
3. **Custom fishing:** fish tiers, locations, weather/time modifiers, collection book, sell values and competitions.
4. **Native brewing/alchemy:** recipes, ingredients, fermentation or quality stages and effects that do not conflict with vanilla potion rules.
5. **Quest framework:** story, daily, weekly, repeatable, collection, exploration and profession quests; objectives and rewards must be server-authoritative.
6. **Dungeons and bosses:** designed encounters, boss phases, telegraphed attacks, party scaling, unique drops and dungeon currency.
7. **Elite mobs and world events:** configurable elite modifiers, Blood Moon variants, invasions, treasure hunts and timed airdrops.
8. **Custom enchantments and equipment effects:** only after the item identity, Forge and equipment transaction systems are reliable.
9. **Pets and companions:** cosmetic followers first, then optional progression-linked abilities with strict balance controls.

### Community and long-term engagement
1. **Parties and group rewards:** shared dungeon/quest participation with anti-leech rules.
2. **Guilds, towns and nations:** shared storage, roles, territory, upgrades, upkeep and cooperative objectives.
3. **Leaderboards:** skills, wealth, jobs, dungeons, fishing, events and guild achievements.
4. **Voting and daily rewards:** streaks, reward pools and configurable limits; avoid making voting the only viable income source.
5. **Seasonal progression:** events, cosmetic collections and optional battle-pass-style tracks with a fair free path.
6. **Bounties and arenas:** opt-in PvP zones, clear rules and anti-boosting safeguards.
7. **Player warps and shop discovery:** players can advertise and visit their own shops without staff manually teleporting customers.

### Administration and reliability
1. Durable economy ledger, reconciliation and backup/restore.
2. Full transaction journal and crash recovery for purchases, trades, auctions and Forge.
3. Permission/role hierarchy and staff action audit.
4. Config validation, module health status, diagnostics and safe reloads.
5. Performance metrics, profiling hooks and scheduled backups.
6. Cross-platform/Bedrock UX testing, account linking and consistent GUI interaction.

## Recommended implementation order

1. Finish and validate the complete catalogue and economy price model.
2. Harden item trading with durable escrow, restart recovery and automated tests.
3. Add player-owned shops, searchable shop directory and auction house.
4. Add jobs and controlled economy sinks.
5. Add claims, trust, audit and rollback before expanding the player count.
6. Add homes, warps and death recovery.
7. Add quests, custom fishing and brewing.
8. Add dungeons, bosses, elite encounters and event rewards.
9. Expand Forge, equipment specialisations and custom enchantments.
10. Add parties, guilds, leaderboards, pets and seasonal progression.
11. Finish admin diagnostics, backups, migration and release hardening.

## Design rules

- Build each feature as a native PlatinumBridge module.
- Reuse the native profile, economy, item identity, audit and menu foundations.
- Keep the main PlatinumSurvival experience coherent; do not turn the server into a disconnected minigame collection.
- Do not add an item or feature to a shop until its actual behaviour, ownership and resale policy are defined.
- Preserve vanilla progression where it matters. Endgame items may be listed at premium prices or marked as player-market-only if direct server-shop availability would trivialise exploration.
- Avoid pay-to-win mechanics and avoid economy loops that let players create money by buying and selling the same stock.
- Keep features configurable and disabled until their transactions, permissions, persistence and GUI are ready.
- Do not merge or deploy the development branch without the owner's explicit approval.
