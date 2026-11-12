# Equipment Mastery and Gathering

## Equipment Mastery

Equipment Mastery is a native PlatinumBridge module. It stores mastery experience and level directly in the item metadata, so each individual tool or armour piece progresses independently and keeps its progress when moved between inventories or players.

### Experience sources

- Pickaxes gain 1 XP for supported stone, ore and mineral blocks.
- Axes gain 1 XP for supported logs, wood and planks.
- Shovels gain 1 XP for supported soil, sand, gravel, snow and clay.
- Hoes gain 1 XP for supported leaves and crop blocks.
- Swords and axes gain 2 XP for successful melee damage.
- Bows and crossbows gain 2 XP when fired. XP is awarded at the shot, so switching items before the arrow lands does not lose the reward.
- Worn armour pieces gain 1 XP when their wearer takes damage.

Experience thresholds start at 100 XP for level 2 and increase by 50 XP for each following level. The default maximum is level 20. Blocks placed by players during the current server session do not grant tool mastery XP when broken, reducing simple place-and-break farming. This placement ledger is currently in memory and resets on server restart; persistent placed-block tracking remains a hardening task.

### Unlocks and bonuses

- Level 5: Efficiency I for mining tools, Sharpness I for swords, Power I for bows, Quick Charge I for crossbows, or Protection I for compatible armour.
- Level 10: Unbreaking I, when compatible and not already present.
- Pickaxe mastery increases experience dropped by eligible mined blocks by 1% per level, capped at 20%. Player-placed blocks do not receive this bonus.
- Weapon mastery increases melee damage by 0.5% per level, capped at 10%.
- Bow and crossbow mastery snapshot a bounded projectile damage bonus when fired, so switching weapons before impact does not change the shot's earned bonus. This is 0.5% per level above the starting rank, capped at 10%.
- Armour mastery reduces incoming damage by 0.1% per level per equipped piece, capped at 2% per piece and 8% total.
- Mastered equipment has a chance to prevent one durability point of damage, increasing by 2 percentage points per level. At the default level-20 cap this reaches 40%; the configurable hard cap is 50%.

Enchantments are only added when the item can accept them and no conflicting enchantment is present. Existing enchantments are not removed or downgraded. The mastery system does not bypass an enchantment's normal maximum level.

### Player menu

Open **Main Menu → Progression • Skills → Equipment Mastery** to inspect the held item, offhand item and each armour slot. The page reports item category, level, total mastery XP, a progress bar, XP remaining to the next level, and the active mastery bonuses and enchantments.

### Configuration

The settings live under `core.equipment.mastery` in `config.yml`. The feature is enabled by default and can be switched off independently. XP thresholds, level cap, damage bonuses and durability-save chance are configurable.

## Gathering behaviour

- Tree felling is axe-based and bounded by the configured block/radius limits.
- Connected logs are broken through the normal player block-break path so protection plugins can inspect and cancel each block.
- A bounded set of non-colliding BlockDisplay visuals briefly falls from the removed trunk. These visuals are removed at ground contact and do not create duplicate drops or blocks.
- Natural, non-persistent leaves are used as tree evidence. Once their supporting logs are removed, vanilla leaf decay handles cleanup; player-placed persistent leaves are not treated as proof of a natural tree.
- Supported overworld trees are replanted with their matching sapling/propagule. Dark oak requires the normal 2×2 arrangement. Minecraft random ticks control eventual growth.
- Nether stems and giant mushroom blocks are not given invented saplings.
- Vein mining requires a pickaxe and sneaking by default. Connected blocks are bounded and broken through the player block-break path.

The visual fall is a simple falling-log effect rather than a full sideways tree-topple animation. Natural leaf decay is intentionally used instead of forcibly deleting leaf blocks and bypassing protection or drop rules.


## Future Lite and Pro editions

**Planning only:** the current repository remains a single-edition development build. No feature locks, payment checks or licence enforcement have been introduced.

The recommended direction is to ship two artifacts from one maintained codebase:

- **Lite (free):** a complete and useful survival-RPG plugin with the dependable core, essential progression, professions, gathering, basic equipment mastery, player menus and essential administration.
- **Pro (paid):** optional advanced gameplay systems, deeper customisation, expanded mastery paths, advanced management tools and premium integrations.

The technical design should use a shared core plus separately packaged Pro modules. Lite should not contain Pro implementation classes that can be enabled by editing a configuration file. Both editions should use compatible player-data formats so moving between editions does not erase profiles, inventories or progression. Pro-only data should remain safely stored but inactive when a server runs Lite.

A future licence should be server-verified using signed licence data, with the signing private key kept outside the plugin and repository. If online checks are introduced, a documented offline grace period should protect servers during temporary network outages. Payment processing and recurring billing remain out of scope until the commercial model is explicitly approved.

Candidate feature boundaries are still undecided. Existing functionality must not be moved behind a paywall without separate approval. Both editions will need independent build/startup tests, upgrade/downgrade data tests, and clear feature matrices before release.
