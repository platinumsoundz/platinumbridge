# Equipment Mastery and Gathering

## Equipment Mastery

Equipment Mastery tracks experience on each individual item using item metadata. Tools, weapons, bows/crossbows and armour progress independently, and the progress travels with the item when it is moved or traded.

### Experience and progression
- Pickaxes gain experience from supported stone, ore and mineral blocks.
- Axes gain experience from supported logs, wood and planks.
- Shovels gain experience from supported soil, sand, gravel, snow and clay.
- Hoes gain experience from supported leaves and crop blocks.
- Swords and axes gain experience from successful melee damage.
- Bows and crossbows gain experience when fired.
- Armour pieces gain experience when their wearer takes damage.

The default level cap is 20. Level thresholds start at 100 XP and rise by 50 XP per level.

Player-placed block markers are stored in the chunk's persistent data container, so the anti-farming check survives restarts. The marker is removed when that block is broken.

### Unlocks and bonuses
- Level 5 can unlock a compatible first enchantment.
- Level 10 can unlock Unbreaking I when compatible and non-conflicting.
- Pickaxe mastery increases eligible mining experience, capped at 20%.
- Sword/axe mastery increases melee damage, capped at 10%.
- Bow/crossbow mastery adds a bounded projectile damage bonus, capped at 10%.
- Armour mastery reduces incoming damage, capped at 2% per piece and 8% total.
- Higher mastery can occasionally prevent one durability point of damage, subject to the configured cap.

Existing enchantments are not removed or downgraded. Unlocks are applied only when the item accepts the enchantment and no conflict exists.

### Player menu

Open **Main Menu → Progression → Skills → Equipment Mastery** to inspect the held item, offhand item and armour slots. The page shows item category, level, total XP, progress to the next level, available bonuses and enchantments.

### Configuration

Settings are under `core.equipment.mastery` in `config.yml`. The module can be disabled independently through `core.modules.equipment-mastery.enabled`.

## Gathering

- Tree felling requires an axe and natural leaf evidence, and is bounded by configured block and radius limits.
- Vein mining requires a pickaxe and sneaking by default.
- Additional blocks are broken through the normal player block-break path so protection plugins can inspect and cancel each block.
- A bounded set of temporary, non-colliding BlockDisplay visuals gives felled logs a short falling effect; the visuals do not create duplicate blocks or drops.
- Supported overworld trees can be replanted with their matching sapling or propagule. Dark oak requires the normal 2×2 arrangement.
- Nether stems and giant mushroom blocks are not assigned invented saplings.
- Woodcutting contributes to the new Woodcutter profession, which has its own saved XP and level progression.

Tree-felling and vein-mining limits and behaviour are configurable under `core.gathering`.
