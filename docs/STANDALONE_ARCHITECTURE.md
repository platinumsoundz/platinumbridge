# Standalone Platinum architecture

## Product decision

Platinum is being redesigned as one self-contained Paper plugin JAR. A clean test server must not need AuraSkills, Vault, PlaceholderAPI, DeluxeMenus, EconomyShopGUI, EliteMobs, Skript, or any other third-party gameplay plugin.

Paper itself remains the server platform/API. MineKeep's managed Java/Bedrock proxy remains an infrastructure service, not a gameplay-plugin dependency.

## Core rules

- First-party code owns progression, player profiles, economy, items, combat, abilities, menus, permissions-facing administration, audit records, and persistence.
- No hard or soft plugin dependencies are declared in `plugin.yml`.
- No gameplay feature may silently depend on another plugin being installed.
- Data is stored under Platinum's own plugin data folder with schema versions and safe writes.
- Java and Bedrock clients share authoritative server-side gameplay. Client-specific UI/resource-pack presentation is handled by Platinum's platform layer.
- Existing DeluxeMenus designs are references to preserve and reimplement natively; DeluxeMenus itself is not required at runtime.
- The legacy Grappling Hook identity remains recognised for compatibility, but it is not a new test item.
- The only approved development test items remain the Platinum Sword and Sleeve prototype.
- The Sleeve sandbox remains developer-only and disabled by default. No new Five Sleeves lore or player-facing progression is invented.

## Native replacement roadmap

| Existing external role | Platinum-owned replacement |
|---|---|
| AuraSkills | Native skill/progression trees, XP, unlocks, stats and profile persistence |
| Vault / economy provider | Native economy accounts, balances, transaction ledger, shop pricing and audit |
| PlaceholderAPI | Internal placeholder/token resolver used by Platinum menus and text |
| DeluxeMenus | Native menu framework, preserving the supplied Platinum hub/shop layouts and navigation |
| EconomyShopGUI | Native shop catalogue, categories, buy/sell flows, confirmations and transaction receipts |
| EliteMobs / AuraMobs / LevelledMobs | Native configurable mob modifiers, rewards and encounter rules |
| Essentials utilities | Native server utility commands only where already in project scope |
| External combat/skill plugins | Native combat, abilities and skill systems; no duplicate external listeners |

This table is a migration target, not a claim that every replacement is complete.

## Current standalone changes

1. Plugin metadata no longer declares third-party hard or soft dependencies.
2. Bootstrap no longer starts third-party bridge adapters or registers external placeholder/sell-GUI commands.
3. Third-party bridge implementations, the AuraSkills event listener, PlaceholderAPI expansions, Vault provider and external bridge commands have been removed from the active source tree.
4. Legacy `LevelAPI` and `SkillsAPI` facades now read Platinum-owned profile data rather than calling AuraSkills.
5. The economy module selects a Platinum-owned YAML balance provider. Balances are written atomically to `plugins/Platinum/economy/balances.yml`, with in-memory rollback if persistence fails.
6. `/platinum balance` and admin-only `/platinum money <player> <add|take> <amount>` expose the first native economy controls.
7. The main menu's shop button opens a native Platinum shop screen; the catalogue and buy/sell transaction UI are still under development.
8. The old external JARs in `libs/` are reference-only assets. They are not included on either build classpath or in the plugin JAR.

## Remaining standalone work

- Replace the legacy server feature set with native modules: skills/tree progression, shop catalogue and buy/sell, mob systems, utility commands, combat mechanics, scoreboards/holograms and internal placeholders.
- Recreate the supplied DeluxeMenus hub and shop layouts in the native menu framework without requiring DeluxeMenus.
- Add player-facing balance/history commands and shop sales/refund administration.
- Remove or migrate legacy files that still reference old plugin concepts after their native replacements are complete.
- Add automated tests for the native economy, shop, menu routing and profile migrations.
- Achieve a successful Java 25 / Paper 26.1.2 CI build before packaging a clean-server test JAR.

## Migration and testing policy

- Work on the dedicated `feature/standalone-core` branch.
- Do not merge into the previous cross-platform foundation PR until the standalone transition is reviewed.
- Do not install this development JAR on the existing PlatinumSurvival server.
- First complete native systems, remove external API compile dependencies and obsolete adapters, then run CI.
- The user will test on a separate clean server only when the standalone build is ready.
- No deployment, live-server modification, or data migration without explicit approval.


## Native shop configuration

Add entries beneath `core.shop.products` in `config.yml`:

```yaml
core:
  modules:
    shop:
      enabled: true
  shop:
    products:
      torch_bundle:
        material: TORCH
        amount: 16
        price: '25.00'
        name: Torch Bundle
```

Product IDs must be unique lowercase identifiers. Materials must be valid Bukkit item materials, amounts must fit one stack, and prices must be positive with at most two decimal places. After editing the file, an admin can run `/platinum shop reload`. The example is illustrative only; the shipped catalogue is empty until the server owner chooses prices.


## Native skills progression

Platinum now owns an independent skill progression service. The default catalogue is archery, fighting, defense, farming, foraging, mining, fishing, excavation, agility, alchemy and enchanting. Each skill stores its own cumulative XP and level in the player's profile under `statistics.skills.<id>`; it does not read AuraSkills data.

Initial gameplay rewards are deliberately simple and configurable:
- Mining: XP for breaking supported mining blocks and ores.
- Farming: XP for harvesting mature ageable crops.
- Fishing: XP when a fish is caught.
- Fighting: XP for defeating hostile monsters.

Use `/platinum skills` to view your skills. Admins can use `/platinum skills <online-player>` to inspect another online player and `/platinum skills give <online-player> <skill> <xp>` to award test XP. XP rewards are configured beneath `core.skills.rewards`; the skill catalogue and level curve are configured beneath `core.skills`.

Player profiles autosave every five minutes by default (`core.profiles.autosave-seconds`) and are also saved on logout and plugin shutdown. This reduces the risk of losing native progression earned during a session.


### Additional native skill activities

The skill event layer now also awards:
- Foraging XP for harvesting logs, wood, stems, hyphae, leaves and mangrove roots.
- Excavation XP for digging sand, red sand, gravel, clay, soul sand/soil, dirt variants and mud.
- Archery XP when a player-fired arrow successfully damages a target.
- Defense XP when a player takes qualifying combat damage, limited by a configurable per-player cooldown.
- Alchemy XP when a player consumes a potion or lands a player-fired splash potion.
- Enchanting XP when a player enchants an item.

These rewards are configurable beneath `core.skills.rewards`. Defense cooldown defaults to five seconds to reduce damage-farming. Brewing-stand completion itself is not rewarded because the Bukkit event does not reliably identify the player responsible for taking the finished potion.

### Native combat pipeline

The combat module now registers a Platinum Sword modifier in the ordered first-party damage pipeline. It uses the stable Platinum item ID, retains legacy display-name recognition for migration, and applies the configured sword multiplier plus a small fighting-skill scaling factor. The old attack listener retains its legacy knockback and sound feedback only; damage is no longer multiplied twice.


### Native shop interface and transaction safety

The player-facing native shop uses a 54-slot inventory, matching the original Platinum shop's chest-sized layout rather than compressing it into the 27-slot hub. It displays 28 products per page and reserves the bottom row for previous-page, back and next-page navigation. Product data remains in `core.shop.products`, and administrators can reload it with `/platinum shop reload`.

Purchases are server-thread-only. The service simulates inventory capacity before debiting the player's Platinum balance. If Bukkit nevertheless reports a partial insertion, the service restores the player's exact pre-purchase storage contents before issuing the compensating refund; this prevents a partial stack being retained after a full refund. Invalid product IDs return an unavailable result rather than escaping as an exception. The economy transaction and refund remain separately identified and logged.


### Agility progression

Grounded exploration milestones now also award configurable Agility skill XP. The Agility award is part of the same reward transaction as the existing Platinum movement milestone: both are saved together, and both are rolled back if the reward ledger cannot complete or profile persistence fails. The default is one Agility XP per movement milestone, configurable at `core.skills.rewards.agility-movement-xp`. The existing movement distance threshold and anti-duplicate milestone ledger remain authoritative.


### Transactional skill rewards

Fighting XP is now applied inside the existing hostile-mob reward transaction. It is saved with the kill count and Platinum XP, and its prior XP/level are restored if the reward ledger or profile persistence fails. Skill level-up messages are sent only after the reward transaction completes. Agility XP follows the same transactional pattern for movement milestones.


### Platinum Sword combat balance

The native Platinum Sword modifier now applies the configured base multiplier plus a small Fighting-level contribution, bounded by `mechanics.attack.max-sword-multiplier` (default 2.5). Invalid or contradictory multiplier settings disable the extra modifier rather than allowing unbounded damage. The base multiplier remains `mechanics.attack.sword-multiplier` (default 1.5).
