package com.platinum.core.profile;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.manager.RewardTransactionLedger;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Block;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.entity.Projectile;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.block.data.Ageable;
import org.bukkit.persistence.PersistentDataType;

import java.io.IOException;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

/**
 * Connects validated survival events to Platinum's own progression.
 *
 * Hostile mobs created by spawners are marked in persistent entity data and do
 * not grant XP. A persistent per-player cooldown further limits rapid kill
 * farming. Every kill event has a stable transaction ID in the reward ledger.
 */
public final class ProgressionGameplayModule implements PlatinumModule {

    private static final String KILLS_STATISTIC = "combat.hostile_mobs_killed";
    private static final String LAST_KILL_XP_AT_STATISTIC = "progression.mob_kill.last_award_at";
    private static final String LAST_FIGHTING_KILL_AT_STATISTIC = "skills.fighting.last_kill_award_at";
    private static final String MOVEMENT_MILESTONE_STATISTIC = "progression.movement.claimed_milestone";
    private static final long BREWING_OWNER_MAX_AGE_MILLIS = 10L * 60L * 1_000L;

    private record BrewingOwner(UUID playerId, long interactedAt) { }

    private final Platinum plugin;
    private final ProgressionService progression;
    private NamespacedKey spawnerMobKey;
    private NamespacedKey mobRankKey;
    private long mobKillXp;
    private long mobKillCooldownMillis;
    private long fightingKillCooldownMillis;
    private long movementXp;
    private double movementDistancePerMilestone;
    private long miningSkillXp;
    private long farmingSkillXp;
    private long fishingSkillXp;
    private long fightingSkillXp;
    private long foragingSkillXp;
    private long excavationSkillXp;
    private long archerySkillXp;
    private long archeryCooldownMillis;
    private long defenseSkillXp;
    private long alchemySkillXp;
    private long alchemyBrewCooldownMillis;
    private long alchemyThrowCooldownMillis;
    private long alchemyConsumeCooldownMillis;
    private long enchantingSkillXp;
    private long agilityMovementXp;
    private long defenseCooldownMillis;
    private final Map<String, BrewingOwner> brewingOwners = new java.util.LinkedHashMap<>();
    private boolean rewardLedgerUnavailableLogged;
    private boolean fightingRewardUnavailableLogged;
    private final Set<String> disabledSkillHooks = new HashSet<>();
    private final Set<String> ignoredSkillSources = new HashSet<>();
    private final Set<String> loggedSkillAwardFailures = new HashSet<>();

    public ProgressionGameplayModule(Platinum plugin, ProgressionService progression) {
        this.plugin = plugin;
        this.progression = progression;
    }

    @Override
    public String id() {
        return "progression-gameplay";
    }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("profiles", "skills");
    }

    @Override
    public String displayName() {
        return "Progression Gameplay";
    }

    @Override
    public void enable(ModuleContext context) {
        spawnerMobKey = new NamespacedKey(plugin, "progression_spawner_mob");
        mobRankKey = new NamespacedKey(plugin, "mob_rank");
        mobKillXp = Math.max(0L, plugin.getConfig().getLong(
                "core.progression.rewards.mob-kill-xp", 5L));
        long cooldownSeconds = Math.max(0L, plugin.getConfig().getLong(
                "core.progression.rewards.mob-kill-cooldown-seconds", 3L));
        mobKillCooldownMillis = Math.min(cooldownSeconds, 86_400L) * 1_000L;
        long fightingCooldownSeconds = Math.max(0L, plugin.getConfig().getLong(
                "core.skills.rewards.fighting-kill-cooldown-seconds", 3L));
        fightingKillCooldownMillis = Math.min(fightingCooldownSeconds, 86_400L) * 1_000L;
        movementXp = Math.max(0L, plugin.getConfig().getLong(
                "core.progression.rewards.movement-xp-per-milestone", 10L));
        movementDistancePerMilestone = plugin.getConfig().getDouble(
                "core.progression.rewards.movement-distance-per-milestone", 250.0D);
        miningSkillXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.mining-block-xp", 1L));
        farmingSkillXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.farming-harvest-xp", 2L));
        fishingSkillXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.fishing-catch-xp", 5L));
        fightingSkillXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.fighting-kill-xp", 3L));
        foragingSkillXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.foraging-block-xp", 1L));
        excavationSkillXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.excavation-block-xp", 1L));
        archerySkillXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.archery-hit-xp", 2L));
        archeryCooldownMillis = Math.max(0L, Math.min(300L,
                plugin.getConfig().getLong("core.skills.rewards.archery-cooldown-seconds", 1L))) * 1_000L;
        defenseSkillXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.defense-damage-xp", 1L));
        alchemySkillXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.alchemy-brew-xp", 5L));
        alchemyBrewCooldownMillis = Math.min(86_400L, Math.max(0L,
                plugin.getConfig().getLong("core.skills.rewards.alchemy-brew-cooldown-seconds", 30L))) * 1_000L;
        alchemyThrowCooldownMillis = Math.min(86_400L, Math.max(0L,
                plugin.getConfig().getLong("core.skills.rewards.alchemy-throw-cooldown-seconds", 5L))) * 1_000L;
        alchemyConsumeCooldownMillis = Math.min(86_400L, Math.max(0L,
                plugin.getConfig().getLong("core.skills.rewards.alchemy-consume-cooldown-seconds", 5L))) * 1_000L;
        enchantingSkillXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.enchanting-item-xp", 5L));
        agilityMovementXp = Math.max(0L, plugin.getConfig().getLong("core.skills.rewards.agility-movement-xp", 1L));
        defenseCooldownMillis = Math.max(0L, Math.min(300L,
                plugin.getConfig().getLong("core.skills.rewards.defense-cooldown-seconds", 5L))) * 1_000L;
        if (!Double.isFinite(movementDistancePerMilestone) || movementDistancePerMilestone <= 0.0D) {
            movementDistancePerMilestone = 0.0D;
            plugin.getLogger().warning("[Progression] Movement XP disabled: milestone distance must be positive.");
        }
        context.registerListener(new GameplayListener());
        plugin.getLogger().info("[Progression] Gameplay awards enabled: hostile mob XP="
                + mobKillXp + ", cooldown=" + cooldownSeconds + "s; movement XP="
                + movementXp + " per " + movementDistancePerMilestone + " grounded blocks.");
    }

    private final class GameplayListener implements Listener {

        @EventHandler
        public void onPlayerQuit(PlayerQuitEvent event) {
            brewingOwners.values().removeIf(owner -> owner.playerId().equals(event.getPlayer().getUniqueId()));
        }

        @EventHandler
        public void onPlayerJoin(PlayerJoinEvent event) {
            PlayerProfileService profiles = plugin.getPlayerProfileModule().profiles();
            PlayerProfile profile = profiles.get(event.getPlayer().getUniqueId()).orElse(null);
            if (profile == null) {
                return;
            }
            try {
                java.util.List<String> unlocked =
                        plugin.getProgressionUnlockService().reconcile(profile);
                if (!unlocked.isEmpty()) {
                    profiles.save(event.getPlayer().getUniqueId());
                    notifyUnlocks(event.getPlayer(), unlocked);
                }
            } catch (Exception failure) {
                plugin.getLogger().severe("[Progression] Could not reconcile ability unlocks for "
                        + event.getPlayer().getUniqueId() + ": " + failure.getMessage());
            }
        }

        @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
        public void onCreatureSpawn(CreatureSpawnEvent event) {
            if (com.platinum.core.world.MobSpawnRewardPolicy.suppressGameplayRewards(event.getSpawnReason().name())) {
                event.getEntity().getPersistentDataContainer()
                        .set(spawnerMobKey, PersistentDataType.BYTE, (byte) 1);
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onGroundedMovement(PlayerMoveEvent event) {
            if (movementXp <= 0L || movementDistancePerMilestone <= 0.0D
                    || event.getTo() == null || event instanceof PlayerTeleportEvent
                    || event.getFrom().getWorld() == null
                    || !event.getFrom().getWorld().equals(event.getTo().getWorld())
                    || event.getFrom().distanceSquared(event.getTo()) <= 0.0D
                    || event.getTo().getBlock().getRelative(BlockFace.DOWN).getType().isAir()) {
                return;
            }
            if (plugin.getMechanicsManager() == null
                    || plugin.getMechanicsManager().getStepCounterHandler() == null) {
                return;
            }

            Player player = event.getPlayer();
            PlayerProfile profile;
            try {
                profile = plugin.getPlayerProfileModule().profiles()
                        .get(player.getUniqueId()).orElse(null);
            } catch (RuntimeException unavailable) {
                return;
            }
            if (profile == null) {
                return;
            }

            double distance = profile.statistic("movement.distance");
            if (!Double.isFinite(distance) || distance < movementDistancePerMilestone) {
                return;
            }
            long milestone = (long) Math.floor(distance / movementDistancePerMilestone);
            long claimed = (long) profile.statistic(MOVEMENT_MILESTONE_STATISTIC);
            if (milestone <= claimed) {
                return;
            }

            String transactionId = "platinum:movement:" + player.getUniqueId() + ":" + milestone;
            RewardTransactionLedger ledger = rewardLedger();
            if (ledger == null) return;
            RewardTransactionLedger.BeginResult begin;
            try {
                begin = ledger.begin(transactionId);
            } catch (IllegalArgumentException invalidId) {
                plugin.getLogger().warning("[Progression] Rejected movement transaction ID: "
                        + invalidId.getMessage());
                return;
            }
            if (begin != RewardTransactionLedger.BeginResult.STARTED) {
                return;
            }

            long previousExperience = profile.experience();
            int previousLevel = profile.level();
            double previousClaimed = profile.statistic(MOVEMENT_MILESTONE_STATISTIC);
            long previousAgilityXp = profile.longStatistic("skills.agility.experience");
            long previousAgilityLevel = profile.longStatistic("skills.agility.level");
            java.util.List<String> newlyUnlocked = java.util.List.of();
            SkillProgressionService.SkillChange agilityChange = null;
            try {
                ProgressionService.ProgressionChange change =
                        progression.addExperience(profile, movementXp);
                if (agilityMovementXp > 0L && plugin.getModuleRegistry() != null
                        && plugin.getModuleRegistry().stateOf("skills")
                        == com.platinum.core.module.ModuleState.ENABLED) {
                    SkillProgressionService skillService = plugin.getSkillProgressionModule().service();
                    if (skillService.contains("agility")
                            && skillService.definition("agility").acceptsRewardSource("movement.milestone")) {
                        agilityChange = skillService.addExperience(profile, "agility", agilityMovementXp);
                    }
                }
                profile.setStatistic(MOVEMENT_MILESTONE_STATISTIC, milestone);
                newlyUnlocked = plugin.getProgressionUnlockService().reconcile(profile);
                plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
                if (!ledger.complete(transactionId)) {
                    rollbackMovement(profile, previousExperience, previousLevel, previousClaimed);
                    rollbackAgility(profile, previousAgilityXp, previousAgilityLevel);
                    newlyUnlocked.forEach(profile::removeAbilityUnlock);
                    try {
                        plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
                    } catch (IOException rollbackFailure) {
                        plugin.getLogger().severe("[Progression] Could not persist movement rollback for "
                                + player.getUniqueId() + ": " + rollbackFailure.getMessage());
                    }
                    plugin.getLogger().severe("[Progression] Could not complete movement transaction "
                            + transactionId + "; changes were rolled back where possible.");
                    return;
                }
                player.sendMessage(Component.text("+" + movementXp + " Platinum XP • Exploration milestone",
                        NamedTextColor.GREEN));
                notifyUnlocks(player, newlyUnlocked);
                if (agilityChange != null && agilityChange.levelChanged()) {
                    player.sendMessage(Component.text("Agility Level Up! ", NamedTextColor.GREEN)
                            .append(Component.text(agilityChange.before().level(), NamedTextColor.YELLOW))
                            .append(Component.text(" → ", NamedTextColor.GRAY))
                            .append(Component.text(agilityChange.after().level(), NamedTextColor.GREEN)));
                }
                if (change.levelChanged()) {
                    player.sendMessage(Component.text("Platinum Level Up! ", NamedTextColor.GOLD)
                            .append(Component.text(change.previousLevel(), NamedTextColor.YELLOW))
                            .append(Component.text(" → ", NamedTextColor.GRAY))
                            .append(Component.text(change.level(), NamedTextColor.GREEN)));
                }
            } catch (Exception failure) {
                rollbackMovement(profile, previousExperience, previousLevel, previousClaimed);
                rollbackAgility(profile, previousAgilityXp, previousAgilityLevel);
                newlyUnlocked.forEach(profile::removeAbilityUnlock);
                try {
                    plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
                } catch (IOException rollbackFailure) {
                    plugin.getLogger().severe("[Progression] Could not persist movement rollback for "
                            + player.getUniqueId() + ": " + rollbackFailure.getMessage());
                }
                ledger.fail(transactionId);
                plugin.getLogger().severe("[Progression] Movement progression failed for "
                        + player.getUniqueId() + ": " + failure.getMessage());
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onPlayerBlockPlace(BlockPlaceEvent event) {
            if (isSkillResourceBlock(event.getBlockPlaced())) {
                plugin.getResourceBlockProvenanceService().mark(event.getBlockPlaced());
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onBlockForm(BlockFormEvent event) {
            if (isMiningMaterial(event.getNewState().getType().name())) {
                plugin.getResourceBlockProvenanceService().mark(event.getBlock());
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onBlockBreak(BlockBreakEvent event) {
            var provenance = plugin.getResourceBlockProvenanceService();
            boolean markedNonNatural = provenance.isMarked(event.getBlock());
            String skill = skillForBrokenBlock(event.getBlock());
            if (markedNonNatural) {
                provenance.consumeNextTick(event.getBlock());
                // A mature planted crop is the intended farming loop, not a
                // renewable ore/wood/excavation resource exploit.
                if (!SkillRewardPolicy.shouldAwardResourceBreak(true, "farming".equals(skill))) return;
            }
            if (skill == null) return;
            long amount = switch (skill) {
                case "mining" -> miningSkillXp;
                case "farming" -> farmingSkillXp;
                case "foraging" -> foragingSkillXp;
                case "excavation" -> excavationSkillXp;
                default -> 0L;
            };
            String sourceId = switch (skill) {
                case "mining" -> "block-break.mining";
                case "farming" -> "block-break.farming";
                case "foraging" -> "block-break.foraging";
                case "excavation" -> "block-break.excavation";
                default -> "";
            };
            awardSkill(event.getPlayer(), skill, sourceId, amount);
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onFishCatch(PlayerFishEvent event) {
            if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH && event.getCaught() != null) {
                awardSkill(event.getPlayer(), "fishing", "fishing.catch", fishingSkillXp);
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onArcheryHit(EntityDamageByEntityEvent event) {
            if (!(event.getDamager() instanceof Arrow arrow)
                    || !(arrow.getShooter() instanceof Player archer)
                    || !(event.getEntity() instanceof org.bukkit.entity.LivingEntity)
                    || event.getFinalDamage() <= 0.0D || archerySkillXp <= 0L) return;
            PlayerProfile profile;
            try {
                profile = plugin.getPlayerProfileModule().profiles()
                        .get(archer.getUniqueId()).orElse(null);
            } catch (RuntimeException unavailable) {
                return;
            }
            if (profile == null) return;
            long now = System.currentTimeMillis();
            long previous = profile.longStatistic("skills.archery.last_award_at");
            if (!SkillRewardPolicy.cooldownElapsed(previous, now, archeryCooldownMillis)) return;
            if (awardSkill(archer, "archery", "projectile.hit", archerySkillXp)) {
                profile.setLongStatistic("skills.archery.last_award_at", now);
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onPlayerDefended(EntityDamageEvent event) {
            if (!(event.getEntity() instanceof Player player) || event.getFinalDamage() <= 0.0D
                    || defenseSkillXp <= 0L
                    || !(event instanceof EntityDamageByEntityEvent byEntity)
                    || !SkillRewardPolicy.shouldAwardDefendedDamage(
                            true, isEligibleDefenceAttacker(byEntity.getDamager()))) return;
            PlayerProfile profile;
            try {
                profile = plugin.getPlayerProfileModule().profiles()
                        .get(player.getUniqueId()).orElse(null);
            } catch (RuntimeException unavailable) {
                return;
            }
            if (profile == null) return;
            long now = System.currentTimeMillis();
            long previous = profile.longStatistic("skills.defense.last_award_at");
            if (!SkillRewardPolicy.cooldownElapsed(previous, now, defenseCooldownMillis)) return;
            if (awardSkill(player, "defense", "damage.defended", defenseSkillXp)) {
                profile.setLongStatistic("skills.defense.last_award_at", now);
            }
        }

        @EventHandler(ignoreCancelled = true)
        public void onBrewingStandUsed(PlayerInteractEvent event) {
            if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null
                    || event.getClickedBlock().getType() != Material.BREWING_STAND) return;
            long now = System.currentTimeMillis();
            brewingOwners.entrySet().removeIf(entry -> !SkillRewardPolicy.isAttributionFresh(
                    entry.getValue().interactedAt(), now, BREWING_OWNER_MAX_AGE_MILLIS));
            String key = blockKey(event.getClickedBlock());
            brewingOwners.remove(key);
            brewingOwners.put(key, new BrewingOwner(event.getPlayer().getUniqueId(), now));
            while (brewingOwners.size() > 1024) {
                brewingOwners.remove(brewingOwners.keySet().iterator().next());
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onEnchantItem(EnchantItemEvent event) {
            if (!event.getEnchantsToAdd().isEmpty()) {
                awardSkill(event.getEnchanter(), "enchanting", "item.enchant", enchantingSkillXp);
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onPotionBrew(BrewEvent event) {
            // Consume the interaction attribution before awarding: duplicate brew
            // callbacks for the same stand interaction cannot grant another reward.
            BrewingOwner owner = brewingOwners.remove(blockKey(event.getBlock()));
            long now = System.currentTimeMillis();
            if (owner == null || !SkillRewardPolicy.isAttributionFresh(
                    owner.interactedAt(), now, BREWING_OWNER_MAX_AGE_MILLIS)) return;
            Player brewer = plugin.getServer().getPlayer(owner.playerId());
            if (brewer != null && brewer.isOnline()) {
                awardAlchemyAction(brewer, "potion.brew", alchemySkillXp,
                        "skills.alchemy.last_brew_award_at", alchemyBrewCooldownMillis);
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onPotionThrow(PotionSplashEvent event) {
            if (!(event.getEntity().getShooter() instanceof Player thrower)
                    || !isEligibleAlchemyPotion(event.getEntity().getItem())
                    || event.getAffectedEntities().stream().noneMatch(target ->
                            target != thrower && target.isValid() && !target.isDead())) return;
            awardAlchemyAction(thrower, "potion.throw", alchemySkillXp,
                    "skills.alchemy.last_throw_award_at", alchemyThrowCooldownMillis);
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onPotionConsume(PlayerItemConsumeEvent event) {
            if (event.getItem().getType() != Material.POTION
                    || !isEligibleAlchemyPotion(event.getItem())) return;
            awardAlchemyAction(event.getPlayer(), "potion.consume", alchemySkillXp,
                    "skills.alchemy.last_consume_award_at", alchemyConsumeCooldownMillis);
        }

        private boolean isEligibleAlchemyPotion(org.bukkit.inventory.ItemStack item) {
            if (item == null
                    || !(item.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta meta)) return false;
            var baseType = meta.getBasePotionType();
            return SkillRewardPolicy.isEligibleAlchemyPotion(item.getType().name(),
                    baseType == null ? null : baseType.name(), meta.hasCustomEffects());
        }

        private void awardAlchemyAction(Player player, String sourceId, long amount,
                                        String lastAwardStatistic, long cooldownMillis) {
            if (amount <= 0L) return;
            PlayerProfile profile;
            try {
                profile = plugin.getPlayerProfileModule().profiles()
                        .get(player.getUniqueId()).orElse(null);
            } catch (RuntimeException unavailable) {
                return;
            }
            if (profile == null) return;
            long now = System.currentTimeMillis();
            long previous = profile.longStatistic(lastAwardStatistic);
            if (!SkillRewardPolicy.shouldAwardAlchemyAction(true, amount,
                    previous, now, cooldownMillis)) return;
            if (awardSkill(player, "alchemy", sourceId, amount)) {
                profile.setLongStatistic(lastAwardStatistic, now);
            }
        }

        private boolean isEligibleDefenceAttacker(org.bukkit.entity.Entity damager) {
            if (damager instanceof Player) return true;
            if (damager instanceof Projectile projectile
                    && projectile.getShooter() instanceof org.bukkit.entity.Entity shooter) {
                return isEligibleDefenceAttacker(shooter);
            }
            if (!(damager instanceof org.bukkit.entity.LivingEntity living)) return false;
            String rank = living.getPersistentDataContainer().get(mobRankKey, PersistentDataType.STRING);
            return DefenceRewardRules.isEligibleAttacker(
                    living instanceof Player, living instanceof Monster, living.getType(), rank);
        }

        private String blockKey(Block block) {
            return block.getWorld().getUID() + ":" + block.getX() + ":" + block.getY() + ":" + block.getZ();
        }

        private boolean isSkillResourceBlock(Block block) {
            if (skillForBrokenBlock(block) != null) return true;
            if (!(block.getBlockData() instanceof Ageable)) return false;
            String name = block.getType().name();
            return name.contains("WHEAT") || name.contains("CARROT") || name.contains("POTATO")
                    || name.contains("BEETROOT") || name.contains("NETHER_WART")
                    || name.contains("COCOA") || name.contains("SWEET_BERRY");
        }

        private String skillForBrokenBlock(Block block) {
            Material material = block.getType();
            String name = material.name();
            if (block.getBlockData() instanceof Ageable crop
                    && SkillRewardPolicy.isMatureFarmingCrop(name, crop.getAge(), crop.getMaximumAge())) {
                return "farming";
            }
            if (name.endsWith("_LOG") || name.endsWith("_WOOD") || name.endsWith("_STEM")
                    || name.endsWith("_HYPHAE") || name.endsWith("_LEAVES")
                    || name.equals("BAMBOO") || name.equals("BAMBOO_BLOCK")) return "foraging";
            if (name.equals("DIRT") || name.equals("GRASS_BLOCK") || name.equals("COARSE_DIRT")
                    || name.equals("ROOTED_DIRT") || name.equals("PODZOL") || name.equals("MYCELIUM")
                    || name.contains("SAND") || name.equals("GRAVEL") || name.equals("CLAY")
                    || name.equals("MUD") || name.equals("SOUL_SOIL") || name.equals("SOUL_SAND")
                    || name.equals("SNOW_BLOCK") || name.equals("TERRACOTTA")) return "excavation";
            if (isMiningMaterial(name)) return "mining";
            return null;
        }

        private boolean isMiningMaterial(String name) {
            return name.contains("ORE") || name.equals("STONE") || name.equals("DEEPSLATE")
                    || name.equals("COBBLED_DEEPSLATE") || name.equals("NETHERRACK")
                    || name.equals("ANCIENT_DEBRIS") || name.equals("BLACKSTONE")
                    || name.equals("BASALT") || name.equals("END_STONE") || name.equals("TUFF")
                    || name.equals("CALCITE") || name.equals("GRANITE") || name.equals("DIORITE")
                    || name.equals("ANDESITE") || name.equals("OBSIDIAN") || name.contains("PRISMARINE")
                    || name.contains("AMETHYST") || name.contains("DRIPSTONE");
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onHostileMobDeath(EntityDeathEvent event) {
            if (!(event.getEntity() instanceof Monster monster)
                    || !SkillRewardPolicy.shouldAwardOrdinaryHostileKill(true, isBossMonster(monster))) {
                return;
            }
            Player killer = monster.getKiller();
            if (killer == null) return;

            PlayerProfileService profiles;
            PlayerProfile profile;
            try {
                profiles = plugin.getPlayerProfileModule().profiles();
                profile = profiles.get(killer.getUniqueId()).orElse(null);
            } catch (RuntimeException unavailable) {
                plugin.getLogger().warning("[Progression] Could not access profile for "
                        + killer.getUniqueId() + ": " + unavailable.getMessage());
                return;
            }
            if (profile == null) return;

            boolean spawnerMob = monster.getPersistentDataContainer()
                    .has(spawnerMobKey, PersistentDataType.BYTE);
            long now = System.currentTimeMillis();
            long previousAwardAt = (long) profile.statistic(LAST_KILL_XP_AT_STATISTIC);
            long previousFightingAwardAt = profile.longStatistic(LAST_FIGHTING_KILL_AT_STATISTIC);
            boolean awardPlatinumXp = !spawnerMob && mobKillXp > 0L
                    && SkillRewardPolicy.cooldownElapsed(previousAwardAt, now, mobKillCooldownMillis);
            boolean fightingSourceAllowed = fightingSkillXp > 0L && fightingRewardAvailable();
            boolean awardFightingXp = SkillRewardPolicy.shouldAwardFightingKill(
                    !spawnerMob, fightingSkillXp, fightingSourceAllowed,
                    previousFightingAwardAt, now, fightingKillCooldownMillis);

            // Platinum XP and Fighting XP are separate reward channels. A disabled
            // Platinum XP reward or its cooldown must not silently disable Fighting.
            if (!awardPlatinumXp && !awardFightingXp) {
                profile.addStatistic(KILLS_STATISTIC, 1.0D);
                return;
            }

            String transactionId = "platinum:mob-kill:"
                    + killer.getUniqueId() + ":" + monster.getUniqueId();
            RewardTransactionLedger ledger = rewardLedger();
            if (ledger == null) return;
            RewardTransactionLedger.BeginResult begin;
            try {
                begin = ledger.begin(transactionId);
            } catch (IllegalArgumentException invalidId) {
                plugin.getLogger().warning("[Progression] Rejected mob-kill transaction ID: "
                        + invalidId.getMessage());
                return;
            }
            if (begin != RewardTransactionLedger.BeginResult.STARTED) return;

            long previousExperience = profile.experience();
            int previousLevel = profile.level();
            double previousKills = profile.statistic(KILLS_STATISTIC);
            long previousFightingXp = profile.longStatistic("skills.fighting.experience");
            long previousFightingLevel = profile.longStatistic("skills.fighting.level");
            java.util.List<String> newlyUnlocked = java.util.List.of();
            SkillProgressionService.SkillChange fightingChange = null;
            SkillProgressionService skillService = null;

            try {
                profile.addStatistic(KILLS_STATISTIC, 1.0D);
                if (awardFightingXp) {
                    skillService = plugin.getSkillProgressionModule().service();
                    fightingChange = skillService.addExperience(profile, "fighting", fightingSkillXp);
                    profile.setLongStatistic(LAST_FIGHTING_KILL_AT_STATISTIC, now);
                }

                ProgressionService.ProgressionChange change = null;
                if (awardPlatinumXp) {
                    change = progression.addExperience(profile, mobKillXp);
                    profile.setStatistic(LAST_KILL_XP_AT_STATISTIC, now);
                    newlyUnlocked = plugin.getProgressionUnlockService().reconcile(profile);
                }

                profiles.save(killer.getUniqueId());
                if (!ledger.complete(transactionId)) {
                    rollback(profile, previousExperience, previousLevel, previousKills, previousAwardAt);
                    rollbackSkill(profile, "fighting", previousFightingXp, previousFightingLevel);
                    profile.setLongStatistic(LAST_FIGHTING_KILL_AT_STATISTIC, previousFightingAwardAt);
                    newlyUnlocked.forEach(profile::removeAbilityUnlock);
                    try {
                        profiles.save(killer.getUniqueId());
                    } catch (IOException rollbackFailure) {
                        plugin.getLogger().severe("[Progression] Could not persist rollback for "
                                + killer.getUniqueId() + ": " + rollbackFailure.getMessage());
                    }
                    plugin.getLogger().severe("[Progression] Could not complete mob-kill transaction "
                            + transactionId + "; changes were rolled back where possible.");
                    return;
                }

                if (awardPlatinumXp && change != null) {
                    killer.sendMessage(Component.text("+" + mobKillXp + " Platinum XP • Hostile mob defeated",
                            NamedTextColor.GREEN));
                    notifyUnlocks(killer, newlyUnlocked);
                    if (change.levelChanged()) {
                        killer.sendMessage(Component.text("Platinum Level Up! ", NamedTextColor.GOLD)
                                .append(Component.text(change.previousLevel(), NamedTextColor.YELLOW))
                                .append(Component.text(" → ", NamedTextColor.GRAY))
                                .append(Component.text(change.level(), NamedTextColor.GREEN)));
                    }
                }
                if (awardFightingXp) {
                    killer.sendMessage(Component.text("+" + fightingSkillXp + " Fighting XP • Hostile mob defeated",
                            NamedTextColor.GREEN));
                    if (fightingChange != null && fightingChange.levelChanged()) {
                        killer.sendMessage(Component.text(skillService.definition("fighting").displayName()
                                + " Level Up! ", NamedTextColor.GOLD)
                                .append(Component.text(fightingChange.before().level(), NamedTextColor.YELLOW))
                                .append(Component.text(" → ", NamedTextColor.GRAY))
                                .append(Component.text(fightingChange.after().level(), NamedTextColor.GREEN)));
                    }
                }
            } catch (Exception failure) {
                rollback(profile, previousExperience, previousLevel, previousKills, previousAwardAt);
                rollbackSkill(profile, "fighting", previousFightingXp, previousFightingLevel);
                profile.setLongStatistic(LAST_FIGHTING_KILL_AT_STATISTIC, previousFightingAwardAt);
                newlyUnlocked.forEach(profile::removeAbilityUnlock);
                try {
                    profiles.save(killer.getUniqueId());
                } catch (IOException rollbackFailure) {
                    plugin.getLogger().severe("[Progression] Could not persist rollback for "
                            + killer.getUniqueId() + ": " + rollbackFailure.getMessage());
                }
                ledger.fail(transactionId);
                plugin.getLogger().severe("[Progression] Mob-kill progression failed for "
                        + killer.getUniqueId() + ": " + failure.getMessage());
            }
        }
    }

    private boolean fightingRewardAvailable() {
        var registry = plugin.getModuleRegistry();
        if (registry == null || registry.stateOf("skills") != com.platinum.core.module.ModuleState.ENABLED
                || plugin.getSkillProgressionModule() == null) return false;
        try {
            SkillProgressionService skills = plugin.getSkillProgressionModule().service();
            return skills.contains("fighting")
                    && skills.definition("fighting").acceptsRewardSource("mob-kill.hostile");
        } catch (RuntimeException unavailable) {
            if (!fightingRewardUnavailableLogged) {
                fightingRewardUnavailableLogged = true;
                plugin.getLogger().warning("[Skills] Fighting kill rewards are unavailable and remain disabled: "
                        + unavailable.getMessage());
            }
            return false;
        }
    }

    private boolean isBossMonster(Monster monster) {
        org.bukkit.entity.EntityType type = monster.getType();
        if (type == org.bukkit.entity.EntityType.ENDER_DRAGON
                || type == org.bukkit.entity.EntityType.WITHER
                || type == org.bukkit.entity.EntityType.WARDEN
                || type == org.bukkit.entity.EntityType.ELDER_GUARDIAN) return true;
        String rank = monster.getPersistentDataContainer().get(mobRankKey, PersistentDataType.STRING);
        return "boss".equalsIgnoreCase(rank);
    }

    /** Returns the optional bootstrap reward ledger without letting its startup failure break gameplay events. */
    private RewardTransactionLedger rewardLedger() {
        var rewards = plugin.getRewardsManager();
        if (rewards != null) return rewards.ledger();
        if (!rewardLedgerUnavailableLogged) {
            rewardLedgerUnavailableLogged = true;
            plugin.getLogger().severe("[Progression] Reward ledger is unavailable; movement and hostile-mob Platinum XP rewards are disabled.");
        }
        return null;
    }

    /**
     * Ordinary action XP is kept in the loaded profile and persisted by the
     * profile autosave/session-save path. Do not synchronously write a YAML
     * file for every mined block, arrow hit or defensive action.
     */
    private boolean awardSkill(Player player, String skillId, String sourceId, long amount) {
        if (amount <= 0L || plugin.getModuleRegistry() == null
                || plugin.getModuleRegistry().stateOf("skills") != com.platinum.core.module.ModuleState.ENABLED
                || plugin.getPlayerProfileModule() == null) return false;
        PlayerProfile profile;
        try {
            profile = plugin.getPlayerProfileModule().profiles()
                    .get(player.getUniqueId()).orElse(null);
        } catch (RuntimeException unavailable) {
            return false;
        }
        if (profile == null || disabledSkillHooks.contains(skillId)) return false;
        try {
            SkillProgressionModule skillModule = plugin.getSkillProgressionModule();
            if (skillModule == null) return false;
            SkillProgressionService service = skillModule.service();
            if (!service.contains(skillId)) {
                if (disabledSkillHooks.add(skillId)) {
                    plugin.getLogger().warning("[Skills] Disabled the " + skillId
                            + " reward hook because that skill is not in the active catalogue.");
                }
                return false;
            }
            if (!service.definition(skillId).acceptsRewardSource(sourceId)) {
                String key = skillId + ":" + sourceId;
                if (ignoredSkillSources.add(key)) {
                    plugin.getLogger().info("[Skills] " + skillId + " XP source " + sourceId
                            + " is not enabled by the active skill definition; this reward path is skipped.");
                }
                return false;
            }
            SkillProgressionService.SkillChange change = service.addExperience(profile, skillId, amount);
            if (change.levelChanged()) {
                player.sendMessage(Component.text(service.definition(skillId).displayName()
                        + " Level Up! ", NamedTextColor.GOLD)
                        .append(Component.text(change.before().level(), NamedTextColor.YELLOW))
                        .append(Component.text(" → ", NamedTextColor.GRAY))
                        .append(Component.text(change.after().level(), NamedTextColor.GREEN)));
            }
            return true;
        } catch (RuntimeException failure) {
            // A malformed/overflowing individual profile must not disable this
            // skill for every other player on the server.
            if (loggedSkillAwardFailures.add(skillId)) {
                plugin.getLogger().warning("[Skills] A " + skillId
                        + " reward failed for an individual player; the hook remains available to others: "
                        + failure.getMessage());
            }
            return false;
        }
    }

    private static void notifyUnlocks(Player player, java.util.List<String> abilityIds) {
        for (String abilityId : abilityIds) {
            player.sendMessage(Component.text("Ability unlocked: ", NamedTextColor.LIGHT_PURPLE)
                    .append(Component.text(abilityId, NamedTextColor.AQUA)));
        }
    }

    private static void rollbackMovement(PlayerProfile profile, long experience,
                                         int level, double claimedMilestone) {
        profile.setExperience(experience);
        profile.setLevel(level);
        profile.setStatistic(MOVEMENT_MILESTONE_STATISTIC, claimedMilestone);
    }

    private static void rollbackSkill(PlayerProfile profile, String skill, long experience, long level) {
        profile.setLongStatistic("skills." + skill + ".experience", experience);
        profile.setLongStatistic("skills." + skill + ".level", level);
    }

    private static void rollbackAgility(PlayerProfile profile, long experience, long level) {
        profile.setLongStatistic("skills.agility.experience", experience);
        profile.setLongStatistic("skills.agility.level", level);
    }

    private static void rollback(PlayerProfile profile, long experience, int level,
                                 double kills, double lastAwardAt) {
        profile.setExperience(experience);
        profile.setLevel(level);
        profile.setStatistic(KILLS_STATISTIC, kills);
        profile.setStatistic(LAST_KILL_XP_AT_STATISTIC, lastAwardAt);
    }
}
