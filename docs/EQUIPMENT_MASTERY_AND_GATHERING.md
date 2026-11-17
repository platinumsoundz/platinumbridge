# Equipment Mastery and Gathering

## Equipment Mastery

Equipment Mastery tracks experience on each individual item using item metadata. Tools, weapons, bows/crossbows and armour progress independently, and the progress travels with the item when it is moved or traded.

### Experience and progression
- Pickaxes gain experience from supported stone, ore and mineral blocks.
- Axes gain experience from supported logs, wood and planks.
- Shovels gain experience from supported soil, sand, gravel, snow and clay.
- Hoes gain experience from supported leaves and crop blocks.
- Swords and axes gain experience from successful damage to hostile mobs. Each item can claim combat XP once per hostile entity; repeated hits cannot farm the same target.
- Bows and crossbows gain experience only when a fired projectile successfully damages a hostile mob. Missed shots do not grant XP.
- Armour pieces gain experience when their wearer takes damage from a hostile mob, with one claim per item and target.
- Combat XP scales by the mob's saved rank and level. Spawner, spawner-egg, dispenser-egg and trial-spawner mobs do not grant combat mastery XP.

The default level cap is 20. Level thresholds start at 100 XP and rise by 50 XP per level.

Player-placed block markers are stored in the chunk's persistent data container, so the anti-farming check survives restarts. The marker is removed when that block is broken.

### Unlocks and bonuses
- Level 5 and level 10 each unlock one permanent, player-selected enchantment reward.
- The Equipment Mastery menu shows only enchantments compatible with that exact item and excludes existing or conflicting enchantments.
- Legacy items that already received the former automatic level-5 or level-10 enchantment keep that reward and are not offered a duplicate choice.
- Pickaxe mastery increases eligible mining experience, capped at 20%.
- Sword/axe mastery increases melee damage, capped at 10%.
- Bow/crossbow mastery adds a bounded projectile damage bonus, capped at 10%.
- Armour mastery reduces incoming damage, capped at 2% per piece and 8% total.
- Higher mastery can occasionally prevent one durability point of damage, subject to the configured cap.

Existing enchantments are not removed or downgraded. A selected reward is applied only when the item accepts the enchantment and no conflict exists.

## Ranked mob equipment

- Only supported humanoid hostile archetypes with Veteran, Elite, Champion or Boss rank receive a generated loadout. Common and Hardened mobs receive no generated gear.
- Equipment tiers rise from chainmail/iron through diamond to netherite; weapon and shield choices follow the mob archetype.
- Enchanted gear is bounded by rank. Existing mob equipment is preserved and never overwritten.
- Item drop chances are deliberately low and can be scaled under `core.mobs.equipment.drop-chance-multiplier`.
- Non-humanoid boss entities such as the Ender Dragon, Wither and Warden do not receive wearable equipment; their boss mechanics and loot remain separate.

### Player menu

Open **Main Menu → Progression → Skills → Equipment Mastery** to inspect the held item, offhand item and armour slots. The page shows item category, level, total XP, progress to the next level, available bonuses and enchantments.

### Configuration

Settings are under `core.equipment.mastery` in `config.yml`. Ranked mob equipment is controlled by `core.mobs.equipment`. The mastery module can be disabled independently through `core.modules.equipment-mastery.enabled`.

## Gathering

- Tree felling requires an axe and natural leaf evidence, and is bounded by configured block and radius limits.
- Vein mining requires a pickaxe and sneaking by default.
- Additional blocks are broken through the normal player block-break path so protection plugins can inspect and cancel each block.
- A bounded set of temporary, non-colliding BlockDisplay visuals gives felled logs a short falling effect; the visuals do not create duplicate blocks or drops.
- Supported overworld trees can be replanted with their matching sapling or propagule. Dark oak requires the normal 2×2 arrangement.
- Nether stems and giant mushroom blocks are not assigned invented saplings.
- Woodcutting contributes to the new Woodcutter profession, which has its own saved XP and level progression.

Tree-felling and vein-mining limits and behaviour are configurable under `core.gathering`.
