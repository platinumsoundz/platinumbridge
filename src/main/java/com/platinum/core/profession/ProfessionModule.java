package com.platinum.core.profession;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.ModuleState;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileModule;
import com.platinum.core.profile.SkillProgressionModule;
import com.platinum.core.profile.SkillProgressionService;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Monster;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Native profession event bridge. Rewards are profile-backed, bounded and
 * anti-farm throttled; it never creates currency or consumes player items.
 */
public final class ProfessionModule implements PlatinumModule {
    private final Platinum plugin;
    private final PlayerProfileModule profiles;
    private final SkillProgressionModule skills;
    private ProfessionProgressionService service;
    private ModuleContext moduleContext;
    private final Map<String, Long> lastAward = new HashMap<>();
    private NamespacedKey spawnerMobKey;
    private long cooldownMillis = 2_000L;
    private long explorationCooldownMillis = 300_000L;

    public ProfessionModule(Platinum plugin, PlayerProfileModule profiles, SkillProgressionModule skills) {
        this.plugin = plugin;
        this.profiles = profiles;
        this.skills = skills;
    }

    @Override public String id() { return "professions"; }
    @Override public String displayName() { return "Gathering & Professions"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("profiles", "skills"); }
    @Override public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "professions.core", "core.professions.enabled", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "gathering.safe-vein-mining", "core.gathering.safe-vein-mining.enabled", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "gathering.tree-felling", "core.gathering.tree-felling.enabled", java.util.List.of(), true));
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Profession progression and gathering remain disabled in Test Mode until profiles, inventory, world resources and rewards are isolated.");
            return;
        }
        moduleContext = context;
        spawnerMobKey = new NamespacedKey(plugin, "profession_spawner_mob");
        var config = context.plugin().getConfig();
        cooldownMillis = Math.max(250L, Math.min(60_000L,
                config.getLong("core.professions.action-cooldown-ms", 2_000L)));
        explorationCooldownMillis = Math.max(30_000L, Math.min(3_600_000L,
                config.getLong("core.professions.exploration-cooldown-ms", 300_000L)));
        service = new ProfessionProgressionService(
                Math.max(1L, config.getLong("core.professions.base-xp-per-level", 100L)),
                Math.max(0L, config.getLong("core.professions.increment-per-level", 50L)),
                Math.max(1, Math.min(1000, config.getInt("core.professions.maximum-level", 100))),
                ProfessionProgressionService.DEFAULT_PROFESSIONS);
        if (context.isFeatureEnabled("professions.core")) {
            context.registerListener(new ProfessionListener());
        }
        if (context.isFeatureEnabled("gathering.safe-vein-mining")
                || context.isFeatureEnabled("gathering.tree-felling")) {
            context.registerListener(new GatheringChainService(context));
        }
    }

    public ProfessionProgressionService service() {
        if (service == null) throw new IllegalStateException("Profession module is not enabled.");
        return service;
    }

    public boolean enabled() { return moduleContext != null && moduleContext.isFeatureEnabled("professions.core"); }

    /** Called only after a marketplace transaction has completed successfully. */
    public void recordCommerce(org.bukkit.entity.Player player) {
        award(player, "merchant", reward("merchant", 1L), null);
    }

    /** Profession actions may add linked skill XP only when no native skill event owns that same action. */
    private void award(org.bukkit.entity.Player player, String profession, long amount, String linkedSkill) {
        award(player, profession, amount, linkedSkill, null);
    }

    private void award(org.bukkit.entity.Player player, String profession, long amount,
                       String linkedSkill, String linkedSkillSource) {
        if (!enabled()
                || player == null || !player.isOnline() || amount <= 0L) return;
        PlayerProfile profile = profiles.profiles().get(player.getUniqueId()).orElse(null);
        if (profile == null) return;
        long now = System.currentTimeMillis();
        String key = player.getUniqueId() + ":" + profession;
        long profileLastAward = Math.max(0L,
                profile.longStatistic("professions." + profession + ".last-award-at"));
        Long memoryLastAward = lastAward.get(key);
        long previousAwardAt = Math.max(profileLastAward, memoryLastAward == null ? 0L : memoryLastAward);
        long actionCooldown = switch (profession) {
            case "merchant" -> Math.max(cooldownMillis, 30_000L);
            case "explorer" -> explorationCooldownMillis;
            default -> cooldownMillis;
        };
        if (!ProfessionRewardPolicy.cooldownElapsed(previousAwardAt, now, actionCooldown)) return;
        if (lastAward.size() > 20_000) lastAward.clear();

        long previousProfessionXp = profile.longStatistic("professions." + profession + ".experience");
        long previousProfessionLevel = profile.longStatistic("professions." + profession + ".level");
        long previousSkillXp = linkedSkill == null ? 0L
                : profile.longStatistic("skills." + linkedSkill + ".experience");
        long previousSkillLevel = linkedSkill == null ? 0L
                : profile.longStatistic("skills." + linkedSkill + ".level");
        boolean experienceAwarded = false;
        try {
            ProfessionProgressionService.Change change = service.award(profile, profession, amount);
            if (linkedSkill != null && skills.service().contains(linkedSkill)
                    && skills.service().definition(linkedSkill).acceptsRewardSource(linkedSkillSource)) {
                skills.service().addExperience(profile, linkedSkill, amount);
            }
            profile.setLongStatistic("professions." + profession + ".last-award-at", now);
            lastAward.put(key, now);
            experienceAwarded = true;
            if (change.levelChanged()) {
                player.sendMessage("§6Profession level up! §e" + title(profession)
                        + " §7is now level §a" + change.after().level() + "§7.");
            }
        } catch (RuntimeException failure) {
            profile.setLongStatistic("professions." + profession + ".experience", previousProfessionXp);
            profile.setLongStatistic("professions." + profession + ".level", previousProfessionLevel);
            profile.setLongStatistic("professions." + profession + ".last-award-at", profileLastAward);
            if (memoryLastAward == null) lastAward.remove(key);
            else lastAward.put(key, memoryLastAward);
            if (linkedSkill != null) {
                profile.setLongStatistic("skills." + linkedSkill + ".experience", previousSkillXp);
                profile.setLongStatistic("skills." + linkedSkill + ".level", previousSkillLevel);
            }
            plugin.getLogger().warning("[Professions] Rolled back invalid reward for " + profession + ": "
                    + failure.getMessage());
        }
        if (experienceAwarded) payProfessionReward(player, profile, profession, now);
    }

    private void payProfessionReward(org.bukkit.entity.Player player, PlayerProfile profile, String profession, long now) {
        var modules = plugin.getModuleRegistry();
        if (modules == null || !isEconomyEnabled(modules.stateOf("economy"))) return;
        if (plugin.getConfig().getBoolean("core.professions.require-active-job", false)
                && !profession.equals(service.activeJob(profile))) return;

        BigDecimal configured = moneySetting("core.professions.money-payouts." + profession, "1.00");
        BigDecimal dailyCap = moneySetting("core.professions.money-daily-caps." + profession, "100.00");
        long payoutCooldown = Math.max(250L, Math.min(3_600_000L,
                plugin.getConfig().getLong("core.professions.money-cooldowns-ms." + profession, cooldownMillis)));
        if (configured.signum() <= 0 || dailyCap.signum() <= 0) return;

        String prefix = "professions." + profession + ".";
        long lastMoneyAt = Math.max(0L, profile.longStatistic(prefix + "money-last-award-at"));
        if (lastMoneyAt > 0L && now - lastMoneyAt < payoutCooldown) return;
        long today = LocalDate.now(ZoneOffset.UTC).toEpochDay();
        long recordedDay = profile.longStatistic(prefix + "money-day");
        long earnedCents = recordedDay == today
                ? Math.max(0L, profile.longStatistic(prefix + "money-earned-cents")) : 0L;
        long capCents = dailyCap.movePointRight(2).setScale(0, RoundingMode.DOWN).longValue();
        long remainingCents = Math.max(0L, capCents - earnedCents);
        if (remainingCents <= 0L) return;

        BigDecimal payout = configured.min(BigDecimal.valueOf(remainingCents, 2))
                .setScale(2, RoundingMode.HALF_UP);
        if (payout.signum() <= 0) return;
        String transactionId = "profession:" + player.getUniqueId() + ":" + profession + ":" + UUID.randomUUID();
        try {
            var result = plugin.getEconomyModule().service().deposit(player.getUniqueId(), payout,
                    transactionId, "Profession reward: " + profession);
            if (!result.successful()) {
                plugin.getLogger().warning("[Professions] Money payout failed for " + profession
                        + " and player " + player.getUniqueId() + ": " + result.message());
                return;
            }
            profile.setLongStatistic(prefix + "money-day", today);
            profile.setLongStatistic(prefix + "money-earned-cents",
                    Math.addExact(earnedCents, payout.movePointRight(2).longValueExact()));
            profile.setLongStatistic(prefix + "money-last-award-at", now);
            player.sendMessage("§a+" + payout.toPlainString() + " §7" + title(profession) + " reward");
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("[Professions] Could not pay " + profession + " reward: "
                    + failure.getMessage());
        }
    }

    static boolean isEconomyEnabled(ModuleState state) {
        return state == ModuleState.ENABLED;
    }

    private BigDecimal moneySetting(String path, String fallback) {
        try {
            BigDecimal value = new BigDecimal(plugin.getConfig().getString(path, fallback))
                    .setScale(2, RoundingMode.HALF_UP);
            if (value.signum() < 0 || value.compareTo(new BigDecimal("1000000.00")) > 0) {
                return new BigDecimal(fallback);
            }
            return value;
        } catch (RuntimeException invalid) {
            return new BigDecimal(fallback);
        }
    }

    private long reward(String profession, long fallback) {
        return Math.max(0L, Math.min(1000L, plugin.getConfig().getLong(
                "core.professions.rewards." + profession, fallback)));
    }

    private static String title(String id) {
        return id.substring(0, 1).toUpperCase(Locale.ROOT) + id.substring(1);
    }

    private static boolean matureCrop(Block block) {
        if (!(block.getBlockData() instanceof Ageable ageable)
                || ageable.getAge() < ageable.getMaximumAge()) return false;
        String name = block.getType().name();
        return name.contains("WHEAT") || name.contains("CARROT") || name.contains("POTATO")
                || name.contains("BEETROOT") || name.contains("NETHER_WART")
                || name.contains("COCOA") || name.contains("SWEET_BERRY");
    }

    private static boolean isOre(Material material) {
        String name = material.name();
        return name.endsWith("_ORE") || name.equals("ANCIENT_DEBRIS")
                || name.equals("RAW_IRON_BLOCK") || name.equals("RAW_GOLD_BLOCK")
                || name.equals("RAW_COPPER_BLOCK");
    }

    private static boolean isProfessionBlock(Block block) {
        Material type = block.getType();
        return isOre(type) || Tag.LOGS.isTagged(type) || Tag.LEAVES.isTagged(type)
                || type.name().endsWith("_LOG") || type.name().endsWith("_WOOD")
                || type.name().endsWith("_STEM") || type.name().endsWith("_HYPHAE")
                || block.getBlockData() instanceof Ageable;
    }

    private static boolean isFood(Material material) {
        return material.isEdible();
    }

    private static String craftProfession(ItemStack result) {
        Material type = result.getType();
        String name = type.name();
        if (name.endsWith("_SWORD") || name.endsWith("_PICKAXE") || name.endsWith("_AXE")
                || name.endsWith("_SHOVEL") || name.endsWith("_HOE") || name.endsWith("_HELMET")
                || name.endsWith("_CHESTPLATE") || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS")) {
            return "blacksmith";
        }
        if (name.contains("REDSTONE") || name.contains("PISTON") || name.contains("HOPPER")
                || name.contains("RAIL") || name.contains("DISPENSER") || name.contains("DROPPER")) {
            return "engineer";
        }
        if (name.contains("POTION") || name.contains("TIPPED_ARROW")) return "alchemist";
        if (isFood(type)) return "chef";
        return null;
    }

    private final class ProfessionListener implements Listener {
        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onSpawnerSpawn(CreatureSpawnEvent event) {
            if (com.platinum.core.world.MobSpawnRewardPolicy.suppressGameplayRewards(event.getSpawnReason().name())) {
                event.getEntity().getPersistentDataContainer()
                        .set(spawnerMobKey, PersistentDataType.BYTE, (byte) 1);
            }
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onBlockPlace(BlockPlaceEvent event) {
            if (isProfessionBlock(event.getBlockPlaced())) {
                plugin.getResourceBlockProvenanceService().mark(event.getBlockPlaced());
            }
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onBlockForm(BlockFormEvent event) {
            if (isOre(event.getNewState().getType())) {
                plugin.getResourceBlockProvenanceService().mark(event.getBlock());
            }
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onBlockBreak(BlockBreakEvent event) {
            var provenance = plugin.getResourceBlockProvenanceService();
            boolean wasMarkedNonNatural = provenance.isMarked(event.getBlock());
            boolean matureCrop = matureCrop(event.getBlock());
            if (!ProfessionRewardPolicy.shouldAwardBlockBreak(wasMarkedNonNatural, matureCrop)) {
                if (wasMarkedNonNatural) provenance.consumeNextTick(event.getBlock());
                return;
            }
            if (wasMarkedNonNatural) provenance.consumeNextTick(event.getBlock());
            Material type = event.getBlock().getType();
            if (isOre(type)) award(event.getPlayer(), "miner", reward("miner", 2L), null);
            else if (Tag.LOGS.isTagged(type) || type.name().endsWith("_LOG")
                    || type.name().endsWith("_WOOD") || type.name().endsWith("_STEM")
                    || type.name().endsWith("_HYPHAE")) {
                award(event.getPlayer(), "woodcutter", reward("woodcutter", 2L), null);
            } else if (Tag.LEAVES.isTagged(type)) {
                award(event.getPlayer(), "forager", reward("forager", 1L), null);
            } else if (matureCrop(event.getBlock())) {
                award(event.getPlayer(), "farmer", reward("farmer", 2L), null);
            }
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onFish(PlayerFishEvent event) {
            if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH) {
                award(event.getPlayer(), "fisher", reward("fisher", 3L), null);
            }
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onMobDeath(EntityDeathEvent event) {
            boolean monster = event.getEntity() instanceof Monster;
            boolean playerKill = event.getEntity().getKiller() != null;
            boolean spawnerSpawned = event.getEntity().getPersistentDataContainer()
                    .has(spawnerMobKey, PersistentDataType.BYTE);
            if (!ProfessionRewardPolicy.shouldAwardHostileKill(monster, playerKill, spawnerSpawned)) return;
            award(event.getEntity().getKiller(), "hunter", reward("hunter", 2L), null);
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onCraft(CraftItemEvent event) {
            if (!(event.getWhoClicked() instanceof org.bukkit.entity.Player player)) return;
            String profession = craftProfession(event.getRecipe().getResult());
            if (profession != null) award(player, profession, reward(profession, 2L), null);
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onRefinedItemCollected(FurnaceExtractEvent event) {
            Material result = event.getItemType();
            if (isFood(result)) {
                award(event.getPlayer(), "chef", reward("chef", 2L), null);
            } else if (result.name().endsWith("_INGOT") || result.name().endsWith("_NUGGET")) {
                award(event.getPlayer(), "blacksmith", reward("blacksmith", 2L), null);
            } else if (result == Material.QUARTZ || result == Material.GLASS
                    || result == Material.AMETHYST_SHARD) {
                award(event.getPlayer(), "engineer", reward("engineer", 2L), null);
            }
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onSpecialistStationUse(InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof org.bukkit.entity.Player player)
                    || event.getClickedInventory() != event.getView().getTopInventory()
                    || event.getCurrentItem() == null || event.getCurrentItem().getType().isAir()) return;
            InventoryType type = event.getView().getTopInventory().getType();
            if (type == InventoryType.ANVIL && event.getRawSlot() == 2) {
                award(player, "blacksmith", reward("blacksmith", 3L), null);
            } else if (type == InventoryType.SMITHING && event.getRawSlot() == 3) {
                award(player, "blacksmith", reward("blacksmith", 4L), null);
            }
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onEnchant(EnchantItemEvent event) {
            award(event.getEnchanter(), "enchanting", reward("enchanting", 3L), null);
        }

        private boolean isAlchemyPotion(ItemStack item) {
            if (item == null || !(item.getType() == Material.POTION
                    || item.getType() == Material.SPLASH_POTION
                    || item.getType() == Material.LINGERING_POTION)
                    || !(item.getItemMeta() instanceof PotionMeta meta)) return false;
            PotionType baseType = meta.getBasePotionType();
            boolean baseEffect = baseType != null && baseType != PotionType.WATER;
            return ProfessionRewardPolicy.shouldAwardAlchemyPotion(
                    true, true, baseEffect, !meta.getCustomEffects().isEmpty());
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onPotionConsume(PlayerItemConsumeEvent event) {
            if (isAlchemyPotion(event.getItem())) {
                award(event.getPlayer(), "alchemist", reward("alchemist", 2L), "alchemy", "potion.consume");
            }
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onPotionSplash(PotionSplashEvent event) {
            if (isAlchemyPotion(event.getPotion().getItem())
                    && event.getEntity().getShooter() instanceof org.bukkit.entity.Player player) {
                award(player, "alchemist", reward("alchemist", 2L), "alchemy", "potion.throw");
            }
        }

        @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
        public void onExplore(PlayerMoveEvent event) {
            if (event.getTo() == null || event.getFrom().getWorld() == null
                    || !event.getFrom().getWorld().equals(event.getTo().getWorld())) return;
            if (event.getFrom().getChunk().getX() == event.getTo().getChunk().getX()
                    && event.getFrom().getChunk().getZ() == event.getTo().getChunk().getZ()) return;
            // award() uses the profile-backed last-award timestamp, so relogging
            // or restarting cannot reset the exploration cooldown.
            award(event.getPlayer(), "explorer", reward("explorer", 2L), null);
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            UUID id = event.getPlayer().getUniqueId();
            lastAward.keySet().removeIf(key -> key.startsWith(id.toString() + ":"));
        }
    }
}
