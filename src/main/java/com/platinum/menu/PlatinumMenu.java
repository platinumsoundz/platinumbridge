package com.platinum.menu;

import com.platinum.Platinum;
import com.platinum.core.content.ContentId;
import com.platinum.config.ConfigSaveTransaction;
import com.platinum.config.FeatureTogglePolicy;
import com.platinum.core.module.ModuleState;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileService;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Platinum's central player menu. The Nether Star is an access key, not a
 * reserved hotbar slot. Menu actions are server-authoritative and profile
 * changes are persisted before success is reported.
 */
public final class PlatinumMenu implements Listener, AutoCloseable {

    private static final int MENU_SIZE = 54;
    private static final int SHOP_SLOT = 10;
    private static final int SKILLS_SLOT = 11;
    private static final int PROFILE_SLOT = 12;
    private static final int PROGRESS_SLOT = 14;
    private static final int SURVIVAL_SLOT = 15;
    private static final int FORGE_SLOT = 5;
    private static final int TRADE_SLOT = 6;
    private static final int SWORD_SLOT = 7;
    private static final int CATEGORY_BACK_SLOT = MenuNavigationLayout.bottomCenterSlot(MENU_SIZE);
    private static final int BOTTOM_BACK_SLOT = MenuNavigationLayout.bottomCenterSlot(MENU_SIZE);
    private static final int SMALL_BOTTOM_BACK_SLOT = MenuNavigationLayout.bottomCenterSlot(27);
    private static final int MEDIUM_BOTTOM_BACK_SLOT = MenuNavigationLayout.bottomCenterSlot(36);
    private static final int[] CATEGORY_TAB_SLOTS = {0, 1, 2, 3, 5, 6, 7};
    private static final int SELL_FIRST_SLOT = 9;
    private static final int SELL_LAST_SLOT = 44;
    private static final int SELL_BACK_SLOT = 45;
    private static final int SELL_CONFIRM_SLOT = 49;
    private static final int SELL_CANCEL_SLOT = 53;

    private final Platinum plugin;
    private final Object taskLock = new Object();
    private final Set<BukkitTask> scheduledTasks = new HashSet<>();
    private volatile boolean closed;
    private final NamespacedKey menuItemKey;
    private final NamespacedKey menuItemValue;
    private final java.util.Set<UUID> pendingShopSearch = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final java.util.Set<UUID> pendingFactionCreate = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final java.util.concurrent.ConcurrentHashMap<UUID, String> pendingSettlementName = new java.util.concurrent.ConcurrentHashMap<>();
    private record PendingSettlementTreasury(com.platinum.core.community.CommunityDiplomacyService.GroupRef group, boolean withdrawal) { }
    private final java.util.concurrent.ConcurrentHashMap<UUID, PendingSettlementTreasury> pendingSettlementTreasury = new java.util.concurrent.ConcurrentHashMap<>();

    public PlatinumMenu(Platinum plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        if (this.plugin.storageScope().isTest()) {
            throw new IllegalStateException("The player inventory menu is unavailable in Test Mode.");
        }
        this.menuItemKey = com.platinum.core.persistence.PersistentDataKeys.key("menu_item");
        this.menuItemValue = com.platinum.core.persistence.PersistentDataKeys.key("menu_item_type");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onShopSearchChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!pendingShopSearch.remove(player.getUniqueId())) return;
        event.setCancelled(true);
        String query = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        scheduleAsyncChatAction(player, () -> {
            if (!player.isOnline()) return;
            if (query.isBlank() || query.equalsIgnoreCase("cancel")) {
                openShop(player);
            } else {
                openShopSearchResults(player, query, 0);
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFactionNameChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!pendingFactionCreate.remove(player.getUniqueId())) return;
        event.setCancelled(true);
        String name = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        scheduleAsyncChatAction(player, () -> {
            if (!player.isOnline()) return;
            if (name.equalsIgnoreCase("cancel")) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "Faction creation cancelled.");
            } else if (plugin.getCommunityModule().factions().create(player, name)) {
                player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Faction created.");
            } else {
                player.sendMessage(legacy(NamedTextColor.RED, "") + "Faction could not be created. Check the name and make sure you are not already in a faction.");
            }
            openCommunityGroups(player);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSettlementNameChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        String kind = pendingSettlementName.remove(player.getUniqueId());
        if (kind == null) return;
        event.setCancelled(true);
        String name = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        scheduleAsyncChatAction(player, () -> {
            if (!player.isOnline()) return;
            if (name.equalsIgnoreCase("cancel")) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "Creation cancelled.");
            } else {
                var service = plugin.getCommunityModule().settlements();
                boolean created = "town".equals(kind)
                        ? service.createTown(player, name) : service.createNation(player, name);
                player.sendMessage(created ? legacy(NamedTextColor.GREEN, "") + ( "town".equals(kind) ? "Town" : "Nation") + " created."
                        : legacy(NamedTextColor.RED, "") + "Could not create that " + kind + ". Check the name and your current membership.");
            }
            openTownNationHub(player);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSettlementTreasuryChat(AsyncChatEvent event) {
        Player player=event.getPlayer();
        PendingSettlementTreasury pending=pendingSettlementTreasury.remove(player.getUniqueId());
        if(pending==null)return;
        event.setCancelled(true);
        String raw=PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        scheduleAsyncChatAction(player,()->{
            if(!player.isOnline())return;
            if(raw.equalsIgnoreCase("cancel")){
                player.sendMessage(legacy(NamedTextColor.YELLOW,"")+"Treasury action cancelled.");
                openTownNationHub(player);return;
            }
            try{
                java.math.BigDecimal amount=new java.math.BigDecimal(raw);
                var diplomacy=plugin.getCommunityModule().diplomacy();
                var result=pending.withdrawal()
                        ?diplomacy.withdrawTreasury(player,pending.group(),amount)
                        :diplomacy.depositTreasury(player,pending.group(),amount);
                if(result==null){
                    player.sendMessage(legacy(NamedTextColor.RED,"")+"You do not have permission, or the amount is outside the allowed range.");
                }else if(result.successful()){
                    player.sendMessage(legacy(NamedTextColor.GREEN,"")+"Treasury "+(pending.withdrawal()?"withdrawal":"deposit")+" completed: "+result.amount().toPlainString()+".");
                }else{
                    player.sendMessage(legacy(NamedTextColor.RED,"")+"Treasury transfer failed: "+result.message());
                }
            }catch(NumberFormatException invalid){
                player.sendMessage(legacy(NamedTextColor.RED,"")+"Enter a valid amount, for example 25.00.");
            }catch(RuntimeException failure){
                player.sendMessage(legacy(NamedTextColor.RED,"")+"Treasury service is unavailable.");
            }
            openTownNationHub(player);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        clearPendingChatState(event.getPlayer().getUniqueId());
    }

    private void clearPendingChatState(UUID playerId) {
        pendingShopSearch.remove(playerId);
        pendingFactionCreate.remove(playerId);
        pendingSettlementName.remove(playerId);
        pendingSettlementTreasury.remove(playerId);
    }

    private void scheduleAsyncChatAction(Player player, Runnable action) {
        UUID playerId = player.getUniqueId();
        try {
            if (!plugin.isEnabled()) {
                clearPendingChatState(playerId);
                return;
            }
            if (!scheduleTask(() -> {
                if (player.isOnline()) action.run();
            }, 0L)) clearPendingChatState(playerId);
        } catch (org.bukkit.plugin.IllegalPluginAccessException shuttingDown) {
            clearPendingChatState(playerId);
        }
    }

    private boolean scheduleTask(Runnable action, long delayTicks) {
        synchronized (taskLock) {
            if (closed || !plugin.isEnabled()) return false;
            final BukkitTask[] scheduled = new BukkitTask[1];
            try {
                Runnable guarded = () -> {
                    synchronized (taskLock) {
                        if (scheduled[0] != null) scheduledTasks.remove(scheduled[0]);
                    }
                    if (!closed && plugin.isEnabled()) action.run();
                };
                scheduled[0] = delayTicks <= 0L
                        ? Bukkit.getScheduler().runTask(plugin, guarded)
                        : Bukkit.getScheduler().runTaskLater(plugin, guarded, delayTicks);
                if (closed) scheduled[0].cancel();
                else scheduledTasks.add(scheduled[0]);
                return !closed;
            } catch (org.bukkit.plugin.IllegalPluginAccessException shuttingDown) {
                if (scheduled[0] != null) scheduled[0].cancel();
                return false;
            }
        }
    }

    @Override
    public void close() {
        synchronized (taskLock) {
            closed = true;
            for (BukkitTask task : Set.copyOf(scheduledTasks)) task.cancel();
            scheduledTasks.clear();
        }
        pendingShopSearch.clear();
        pendingFactionCreate.clear();
        pendingSettlementName.clear();
        pendingSettlementTreasury.clear();
        org.bukkit.event.HandlerList.unregisterAll(this);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        clearPendingChatState(event.getPlayer().getUniqueId());
        upgradeLegacyMenuItems(event.getPlayer());
        giveAccessItem(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::isMenuItem);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        scheduleTask(() -> giveAccessItem(event.getPlayer()), 0L);
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack held = event.getHand() == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();
        if (!isMenuItem(held) && isMenuItem(event.getItem())) held = event.getItem();
        if (!isMenuItem(held)) return;

        // PlayerInteractEvent may fire once for each hand. Prefer the main-hand
        // copy when both hands contain a menu key to avoid opening twice.
        if (event.getHand() == EquipmentSlot.OFF_HAND
                && isMenuItem(player.getInventory().getItemInMainHand())) return;

        event.setCancelled(true);
        // Route the Nether Star through the same simple command players can type.
        scheduleTask(() -> {
            if (player.isOnline()) openPlayerMenu(player);
        }, 0L);
    }

    @EventHandler
    public void onMenuDrag(InventoryDragEvent event) {
        if (isMenuItem(event.getOldCursor())) {
            event.setCancelled(true);
            return;
        }
        if (event.getView().getTopInventory().getHolder()
                instanceof com.platinum.core.community.GuildStorageService.Holder storageHolder) {
            if (event.getWhoClicked() instanceof Player player
                    && !plugin.getCommunityModule().storage().canUse(player, storageHolder)) {
                event.setCancelled(true);
            }
            return;
        }
        if (event.getView().getTopInventory().getHolder() instanceof MenuHolder holder) {
            if (holder.page == MenuPage.SELL_INVENTORY) {
                event.setCancelled(true);
                if (event.getRawSlots().stream().allMatch(slot ->
                        slot >= SELL_FIRST_SLOT && slot <= SELL_LAST_SLOT)
                        && event.getWhoClicked() instanceof Player player) {
                    ItemStack dragged = event.getOldCursor();
                    if (dragged != null && !dragged.getType().isAir()) {
                        previewIntoSellArea(event.getView().getTopInventory(), player,
                                dragged, dragged.getAmount(), true);
                        restoreCursorToInventory(player, dragged);
                        event.getView().setCursor(null);
                    }
                    scheduleSellRefresh(player, event.getView().getTopInventory());
                }
                return;
            }
            int topSize = event.getView().getTopInventory().getSize();
            if (event.getRawSlots().stream().anyMatch(slot -> slot < topSize)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onMenuClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (event.getInventory().getHolder() instanceof com.platinum.core.community.GuildStorageService.Holder) {
            try {
                if (!plugin.getCommunityModule().storage().saveOnClose(player, event.getInventory())) {
                    throw new IllegalStateException("Guild storage view could not be verified.");
                }
            } catch (RuntimeException failure) {
                for (ItemStack item : event.getInventory().getContents()) {
                    if (item == null || item.getType().isAir()) continue;
                    Map<Integer, ItemStack> overflow = player.getInventory().addItem(item.clone());
                    overflow.values().forEach(leftover ->
                            player.getWorld().dropItemNaturally(player.getLocation(), leftover));
                }
                player.sendMessage(legacy(NamedTextColor.RED, "")
                        + "Guild storage could not be saved. Its items were returned to you where possible.");
            }
            return;
        }
        if (!(event.getInventory().getHolder() instanceof MenuHolder holder)
                || holder.page != MenuPage.SELL_INVENTORY) return;
        clearSellPreview(event.getInventory());
        restoreCursorToInventory(player, event.getView().getCursor());
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (isMenuItem(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(legacy(NamedTextColor.GRAY, "") + "Your Platinum Menu key cannot be dropped.");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryMove(InventoryMoveItemEvent event) {
        if (isMenuItem(event.getItem())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryPickup(InventoryPickupItemEvent event) {
        if (isMenuItem(event.getItem().getItemStack())) event.setCancelled(true);
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (!MenuItemSafetyRules.blocksHandSwap(
                isMenuItem(event.getMainHandItem()), isMenuItem(event.getOffHandItem()))) {
            return;
        }
        event.setCancelled(true);
        event.getPlayer().sendMessage(legacy(NamedTextColor.GRAY, "")
                + "Your Platinum Menu key stays in your inventory and cannot be moved between hands.");
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        // The access star is bound to the player, not a container. Prevent
        // shift-click, cursor swaps and creative clicks from storing it away.
        if (isMenuItem(event.getCurrentItem()) || isMenuItem(event.getCursor())) {
            event.setCancelled(true);
            return;
        }
        if (event.getWhoClicked() instanceof Player clickingPlayer) {
            int hotbarButton = event.getHotbarButton();
            if (hotbarButton >= 0
                    && isMenuItem(clickingPlayer.getInventory().getItem(hotbarButton))) {
                event.setCancelled(true);
                return;
            }
            if (event.getClick() == ClickType.SWAP_OFFHAND
                    && isMenuItem(clickingPlayer.getInventory().getItemInOffHand())) {
                event.setCancelled(true);
                return;
            }
        }
        if (event.getView().getTopInventory().getHolder()
                instanceof com.platinum.core.community.GuildStorageService.Holder storageHolder) {
            if (event.getWhoClicked() instanceof Player player
                    && !plugin.getCommunityModule().storage().canUse(player, storageHolder)) {
                event.setCancelled(true);
                player.closeInventory();
                player.sendMessage(legacy(NamedTextColor.RED, "") + "You are no longer a member of this guild.");
            }
            return;
        }
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder holder)) {
            return;
        }
        if (event.getClickedInventory() == null) {
            return;
        }
        if (event.getWhoClicked() instanceof Player player
                && holder.page == MenuPage.SELL_INVENTORY) {
            handleSellInventoryClick(event, player);
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()
                || !(event.getWhoClicked() instanceof Player player)
                || (!event.getClick().isLeftClick() && !event.getClick().isRightClick())) {
            return;
        }
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || clickedItem.getType().isAir()
                || clickedItem.getType() == Material.GRAY_STAINED_GLASS_PANE) {
            return;
        }

        int slot = event.getRawSlot();
        switch (holder.page) {
            case MAIN -> handleMainClick(player, slot);
            case PLAYER_HUB, PROGRESSION_HUB, WORLD_HUB, COMMUNITY_HUB, ECONOMY_HUB, UTILITIES_HUB, DEVELOPER_HUB -> handleCategoryClick(player, holder.page, slot);
            case ATLAS -> handleAtlasClick(player, slot);
            case ADVENTURE -> handleAdventureClick(player, slot);
            case BESTIARY -> { if (slot == 49) openAdventure(player); }
            case EXPLORATION -> { if (slot == 49) openAdventure(player); }
            case ACTIVITIES -> { if (slot == 49) openAdventure(player); }
            case VEHICLE_RACING -> { if (slot == 49) openAdventure(player); }
            case COMPANIONS -> {
                if (slot == 49) openAdventure(player);
                else openCompanions(player, holder.pageIndex);
            }
            case ADVENTURE_SETTINGS -> handleAdventureSettingsClick(player, slot);
            case HUD_SETTINGS -> handleHudSettingsClick(player, slot);
            case MOVEMENT -> { if (slot == 26) openWorldCategory(player); }
            case RPG_SYSTEMS -> handleRpgSystemsClick(player, slot);
            case RPG_SYSTEMS_COMBAT -> handleRpgCombatSettingsClick(player, slot);
            case HANDBOOK -> { if(slot==26)openUtilitiesCategory(player); }
            case QUESTS -> handleQuestClick(player, slot);
            case DUNGEON_LOBBIES -> handleDungeonLobbiesClick(player, holder.payload, slot);
            case ACHIEVEMENTS -> { if(slot==22)openTitles(player); else if(slot==26)openQuestBoard(player); }
            case TITLES -> handleTitlesClick(player,slot);
            case COMMUNITY -> handleCommunityClick(player, slot);
            case PARTY_TRAVEL -> handlePartyTravelClick(player, slot);
            case COMMUNITY_PLAYERS -> handleCommunityPlayersClick(player, holder.payload, slot);
            case COMMUNITY_MAIL -> handleCommunityMailClick(player, holder.pageIndex, slot);
            case PROPERTY -> handlePropertyClick(player, holder.pageIndex, slot);
            case PROPERTY_FURNITURE -> handlePropertyFurnitureClick(player, slot);
            case DEVELOPER_CENTRE -> handleDeveloperCentreClick(player, slot);
            case REPORTS -> handleReportsClick(player, holder.pageIndex, holder.payload, slot);
            case MODERATION_HISTORY -> handleModerationHistoryClick(player, holder.pageIndex, slot);
            case BLOCK_HISTORY -> handleBlockHistoryClick(player, holder.pageIndex, slot);
            case GUILD_CHALLENGES -> { if(slot==49)openCommunity(player); }
            case COMMUNITY_GROUPS -> handleCommunityGroupsClick(player, slot);
            case FACTION_LEAVE_CONFIRM -> handleFactionLeaveConfirm(player, slot);
            case TOWN_NATION_HUB -> handleTownNationHubClick(player, slot);
            case TREASURY_HISTORY -> { if (slot == MEDIUM_BOTTOM_BACK_SLOT) openTownNationHub(player); }
            case SETTLEMENT_LEAVE_CONFIRM -> handleSettlementLeaveConfirm(player, holder.payload, slot);
            case DIPLOMACY_HUB -> handleDiplomacyHubClick(player, holder.pageIndex, holder.payload, slot);
            case DIPLOMACY_ACTIONS -> handleDiplomacyActionsClick(player, holder.payload, slot);
            case DIPLOMACY_TARGETS -> handleDiplomacyTargetsClick(player, holder.pageIndex, holder.payload, slot);
            case GUILD_BANK -> handleGuildBankClick(player, slot);
            case GUILD_TRANSFER_CONFIRM -> handleGuildLeadershipTransferConfirmClick(player, holder.payload, slot);
            case GUILD_BANK_CONFIRM -> handleGuildBankConfirmClick(player, holder.payload, slot);
            case GUILD_BANK_RECEIPT -> handleGuildBankReceiptClick(player, holder.payload, slot);
            case MODERATION_ACTIONS -> handleModerationActionsClick(player,holder.payload,slot);
            case SPAWN_VILLAGE -> handleSpawnVillageClick(player, holder.pageIndex, slot);
            case RPG_SYSTEMS_MOBS -> handleRpgMobSettingsClick(player, slot);
            case RPG_SYSTEMS_ADVANCED -> handleRpgAdvancedSettingsClick(player, slot);
            case RPG_SYSTEMS_WORLD -> handleRpgWorldSettingsClick(player, slot);
            case RPG_SYSTEMS_HUD -> handleRpgHudSettingsClick(player, slot);
            case RPG_SYSTEMS_SURVIVAL -> handleRpgSurvivalSettingsClick(player, slot);
            case TRADE_PLAYERS -> handleTradePlayerClick(player, holder.pageIndex, slot);
            case TRADE_REQUESTS -> handleTradeRequestClick(player, holder.pageIndex, slot);
            case TRADE_SENT_REQUESTS -> handleSentTradeRequestClick(player, holder.pageIndex, slot);
            case TRADE_REQUEST_DECISION -> handleTradeRequestDecision(player, holder.payload, slot);
            case DIAGNOSTICS -> handleDiagnosticsClick(player, holder.pageIndex, holder.payload, slot);
            case DIAGNOSTIC_DETAIL -> handleDiagnosticDetailClick(player, holder.pageIndex, holder.payload, slot);
            case PROFILE -> {
                if (slot == 26) openProfileSettings(player);
                else if (slot == BOTTOM_BACK_SLOT) openPlayerCategory(player);
            }
            case PROFILE_SETTINGS -> handleProfileSettingsClick(player, slot);
            case LEADERBOARDS -> handleLeaderboardsClick(player, holder.pageIndex, slot);
            case PROGRESSION -> {
                if (slot == BOTTOM_BACK_SLOT) { if (holder.pageIndex == 1) openProfile(player); else openProgressionCategory(player); }
            }
            case SURVIVAL -> {
                if (slot == BOTTOM_BACK_SLOT) openPlayerCategory(player);
            }
            case EMERGENCY_RESPAWN_CONFIRM -> handleEmergencyRespawnConfirmClick(player, slot);
            case TOMBSTONES -> handleTombstonesClick(player, holder.pageIndex, holder.payload, slot);
            case SKILLS -> handleSkillsClick(player, holder.pageIndex, slot);
            case PROFESSIONS -> handleProfessionsClick(player, holder.pageIndex, slot);
            case PROFESSION_JOB_CONFIRM -> handleProfessionJobConfirmClick(player, holder.pageIndex, slot);
            case EQUIPMENT_MASTERY -> handleEquipmentMasteryClick(player, holder.pageIndex, slot);
            case EQUIPMENT_MASTERY_REWARDS -> handleEquipmentMasteryRewardClick(
                    player, holder.pageIndex, holder.payload, slot);
            case SKILL_DETAIL -> {
                if (slot == BOTTOM_BACK_SLOT) openSkills(player, holder.pageIndex);
            }
            case CHARACTER_BUILD -> handleCharacterBuildClick(player, slot);
            case CHARACTER_BUILD_RESPEC_CONFIRM -> handleCharacterBuildRespecClick(player, slot);
            case FORGE -> handleForgeClick(player, slot);
            case FORGE_CONFIRM -> handleForgeConfirmationClick(player, holder.pageIndex, slot);
            case MARKETPLACE -> handleMarketplaceClick(player, holder.pageIndex, slot);
            case MARKETPLACE_CONFIRM -> handleMarketplaceConfirm(player, holder.payload, slot);
            case SHOP -> handleShopCategoryClick(player, slot);
            case SHOP_CATEGORY -> handleShopProductClick(player, holder.pageIndex, slot, event.getClick().isRightClick());
            case SHOP_SEARCH_RESULTS -> handleShopSearchClick(player, holder.pageIndex, holder.payload, slot, event.getClick().isRightClick());
            case SELL_INVENTORY -> { /* handled before the normal menu click lock */ }
        }
    }

    private void handleMainClick(Player player, int slot) {
        switch (slot) {
            case 10 -> openPlayerCategory(player);
            case 12 -> openProgressionCategory(player);
            case 14 -> openProfessions(player);
            case 16 -> openWorldCategory(player);
            case 28 -> openCommunityCategory(player);
            case 30 -> openEconomyCategory(player);
            case 32 -> openUtilitiesCategory(player);
            case 40 -> {
                if (plugin.getCapabilityService().allows(player, "developer.tools")
                        || plugin.getCapabilityService().allows(player, "admin.panel")) openDeveloperCategory(player);
            }
            default -> { }
        }
    }

    public void showDiagnostics(Player player, int page, String query) {
        openDiagnostics(player, page, query);
    }

    private void openDiagnostics(Player player, int page, String query) {
        if (!plugin.getCapabilityService().allows(player, "developer.diagnostics")) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Developer Mode requires platinum.developer.");
            return;
        }
        var diagnostics = plugin.getDiagnosticService();
        if (diagnostics == null) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Diagnostic service is unavailable.");
            return;
        }
        String safeQuery = query == null ? "" : query.trim();
        int total = diagnostics.searchCount(safeQuery, null);
        int pageCount = Math.max(1, (total + 35) / 36);
        int safePage = Math.max(0, Math.min(page, pageCount - 1));
        Inventory inventory = createInventory(MenuPage.DIAGNOSTICS, safePage,
                legacy(NamedTextColor.DARK_RED, "") + "System Diagnostics • " + (safePage + 1) + "/" + pageCount,
                54, safeQuery);
        inventory.setItem(4, button(Material.REDSTONE, legacy(NamedTextColor.GOLD, "") + "Diagnostic overview",
                "Conditions: " + total,
                "Warnings: " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.WARNING),
                "Errors: " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.ERROR),
                "Critical: " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.CRITICAL),
                "Search: " + (safeQuery.isBlank() ? "all conditions" : safeQuery),
                "Use /platinum diagnostics search <words> to filter."));
        var moduleRegistry = plugin.getModuleRegistry();
        List<String> moduleLore = new ArrayList<>();
        if (moduleRegistry == null) {
            moduleLore.add("Module registry unavailable.");
        } else {
            List<com.platinum.core.module.ModuleRegistry.ModuleSnapshot> modules = moduleRegistry.snapshots();
            moduleLore.add("Enabled: " + modules.stream().filter(m -> m.state() == ModuleState.ENABLED).count()
                    + " • Degraded: " + modules.stream().filter(m -> m.state() == ModuleState.DEGRADED).count());
            moduleLore.add("Failed: " + modules.stream().filter(m -> m.state() == ModuleState.FAILED).count()
                    + " • Blocked: " + modules.stream().filter(m -> m.state() == ModuleState.BLOCKED).count());
            moduleLore.add("Disabled: " + modules.stream().filter(m -> m.state() == ModuleState.DISABLED).count()
                    + " • Registered: " + modules.stream().filter(m -> m.state() == ModuleState.REGISTERED).count());
            for (var module : modules.stream().limit(12).toList()) {
                moduleLore.add(module.id() + " • " + module.state());
            }
            if (modules.size() > 12) moduleLore.add("+" + (modules.size() - 12) + " more modules");
        }
        inventory.setItem(2, button(Material.COMPASS, legacy(NamedTextColor.AQUA, "") + "Module readiness",
                moduleLore.toArray(new String[0])));
        inventory.setItem(6, button(Material.REDSTONE_TORCH, legacy(NamedTextColor.LIGHT_PURPLE, "") + "Gameplay feature gates",
                "Adventure module: " + readinessState("adventure"),
                "Adventure gameplay: " + onOff("core.adventure.enabled"),
                "Bestiary / Pets: " + onOff("core.adventure.bestiary.enabled") + " / " + onOff("core.adventure.pets.enabled"),
                "Exploration / Activities: " + onOff("core.adventure.exploration.enabled") + " / " + onOff("core.adventure.activities.enabled"),
                "Vehicle module: " + readinessState("vehicles"),
                "Vehicle gameplay: " + onOff("core.vehicles.enabled"),
                "Garage / Racing: " + onOff("core.vehicles.garage.enabled") + " / " + onOff("core.vehicles.racing.enabled"),
                "Module loaded and gameplay enabled are separate states."));
        List<com.platinum.core.diagnostics.DiagnosticEntry> entries =
                diagnostics.search(safeQuery, null, safePage * 36, 36);
        for (int index = 0; index < entries.size(); index++) {
            var entry = entries.get(index);
            Material material = switch (entry.severity()) {
                case INFO -> Material.PAPER;
                case WARNING -> Material.YELLOW_STAINED_GLASS_PANE;
                case ERROR -> Material.REDSTONE;
                case CRITICAL -> Material.REDSTONE_BLOCK;
            };
            String message = entry.message().length() > 90
                    ? entry.message().substring(0, 87) + "..." : entry.message();
            inventory.setItem(index + 9, button(material, legacy(NamedTextColor.WHITE, "") + entry.id(),
                    legacy(NamedTextColor.GRAY, "").toString() + entry.severity() + " • " + entry.system(),
                    "Phase: " + entry.phase(), "Occurrences: " + entry.occurrences(),
                    message, entry.recovered() ? legacy(NamedTextColor.GREEN, "") + "Recovery recorded"
                            : legacy(NamedTextColor.YELLOW, "") + "Click for details"));
        }
        if (entries.isEmpty()) inventory.setItem(22, button(Material.LIME_DYE,
                legacy(NamedTextColor.GREEN, "") + "No matching diagnostics", "No conditions match this search."));
        if (safePage > 0) inventory.setItem(45, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous page"));
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back to Developer & Admin"));
        if (safePage + 1 < pageCount) inventory.setItem(53, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Next page"));
        player.openInventory(inventory);
    }

    private String readinessState(String moduleId) {
        var registry = plugin.getModuleRegistry();
        ModuleState state = registry == null ? null : registry.stateOf(moduleId);
        return state == null ? "NOT REGISTERED" : state.name();
    }

    private String onOff(String path) {
        return plugin.getConfig().getBoolean(path, false) ? "ON" : "OFF";
    }

    private void handleDiagnosticsClick(Player player, int page, String query, int slot) {
        if (!plugin.getCapabilityService().allows(player, "developer.diagnostics")) {
            player.closeInventory();
            return;
        }
        var diagnostics = plugin.getDiagnosticService();
        if (diagnostics == null) {
            player.closeInventory();
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Diagnostic service is unavailable.");
            return;
        }
        if (slot == 49) { openDeveloperCategory(player); return; }
        int total = diagnostics.searchCount(query, null);
        int pages = Math.max(1, (total + 35) / 36);
        if (slot == 45 && page > 0) { openDiagnostics(player, page - 1, query); return; }
        if (slot == 53 && page + 1 < pages) { openDiagnostics(player, page + 1, query); return; }
        if (slot < 9 || slot > 44) return;
        List<com.platinum.core.diagnostics.DiagnosticEntry> entries =
                diagnostics.search(query, null, page * 36, 36);
        int index = slot - 9;
        if (index < entries.size()) openDiagnosticDetail(player, page, query, entries.get(index).id());
    }

    private void openDiagnosticDetail(Player player, int page, String query, String id) {
        if (!plugin.getCapabilityService().allows(player, "developer.diagnostics")) {
            player.closeInventory();
            return;
        }
        var diagnostics = plugin.getDiagnosticService();
        if (diagnostics == null) {
            player.closeInventory();
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Diagnostic service is unavailable.");
            return;
        }
        var entry = diagnostics.find(id);
        if (entry == null) { openDiagnostics(player, page, query); return; }
        Inventory inventory = createInventory(MenuPage.DIAGNOSTIC_DETAIL, page,
                legacy(NamedTextColor.DARK_RED, "") + "Diagnostic • " + entry.id(), 54, id + "\n" + (query == null ? "" : query));
        inventory.setItem(4, button(entry.severity() == com.platinum.core.diagnostics.DiagnosticSeverity.CRITICAL
                        ? Material.REDSTONE_BLOCK : Material.REDSTONE,
                legacy(NamedTextColor.RED, "").toString() + entry.severity() + " • " + entry.id(),
                "System: " + entry.system(), "Phase: " + entry.phase(),
                "Occurrences: " + entry.occurrences()));
        inventory.setItem(20, button(Material.BOOK, legacy(NamedTextColor.WHITE, "") + "Failure details",
                entry.message(), "Exception: " + (entry.exceptionType().isBlank() ? "none" : entry.exceptionType())));
        inventory.setItem(22, button(Material.CLOCK, legacy(NamedTextColor.YELLOW, "") + "Timeline",
                "First seen: " + entry.firstSeen(), "Last seen: " + entry.lastSeen()));
        inventory.setItem(24, button(entry.recovered() ? Material.LIME_DYE : Material.GRAY_DYE,
                entry.recovered() ? legacy(NamedTextColor.GREEN, "") + "Recovery recorded" : legacy(NamedTextColor.YELLOW, "") + "Not marked recovered",
                entry.recovered() ? entry.recoveryMessage() : "Resolve the cause, then record recovery."));
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back to diagnostics"));
        player.openInventory(inventory);
    }

    private void handleDiagnosticDetailClick(Player player, int page, String payload, int slot) {
        if (!plugin.getCapabilityService().allows(player, "developer.diagnostics")) {
            player.closeInventory();
            return;
        }
        if (slot != 49) return;
        String[] parts = payload == null ? new String[0] : payload.split("\\n", 2);
        String query = parts.length > 1 ? parts[1] : "";
        openDiagnostics(player, page, query);
    }

    private void giveAccessItem(Player player) {
        if (!player.isOnline() || hasMenuItem(player)) return;
        if (player.getInventory().firstEmpty() < 0) {
            player.sendMessage(legacy(NamedTextColor.LIGHT_PURPLE, "")
                    + "Your Platinum Menu is ready. Use /platinum to open it (your inventory was full).");
            return;
        }
        player.getInventory().addItem(createMenuItem());
    }

    private boolean hasMenuItem(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isMenuItem(item)) return true;
        }
        return isMenuItem(player.getInventory().getItemInOffHand());
    }

    private ItemStack createMenuItem() {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        tagMenuItem(item);
        return item;
    }

    private boolean isMenuItem(ItemStack item) {
        if (item == null || item.getType() != Material.NETHER_STAR || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        Byte marker = meta.getPersistentDataContainer().get(menuItemKey, PersistentDataType.BYTE);
        String type = meta.getPersistentDataContainer().get(menuItemValue, PersistentDataType.STRING);
        if (marker != null && marker == (byte) 1 && "main".equals(type)) return true;
        // Also recognise older menu stars by their visible name if their item tag was lost.
        Component customName = meta.customName();
        if (customName != null && plainText(customName).equalsIgnoreCase("Platinum Menu")) return true;
        List<Component> lore = meta.lore();
        return lore != null && lore.stream().anyMatch(line ->
                plainText(line).contains("platinum_menu_item"));
    }

    private void upgradeLegacyMenuItems(Player player) {
        var inventory = player.getInventory();
        boolean retained = false;
        ItemStack[] storage = inventory.getStorageContents();
        for (int slot = 0; slot < storage.length; slot++) {
            ItemStack item = storage[slot];
            if (!isMenuItem(item)) continue;
            if (!retained) {
                tagMenuItem(item);
                item.setAmount(1);
                inventory.setItem(slot, item);
                retained = true;
            } else {
                inventory.setItem(slot, null);
            }
        }

        ItemStack offhand = inventory.getItemInOffHand();
        if (isMenuItem(offhand)) {
            if (!retained) {
                tagMenuItem(offhand);
                offhand.setAmount(1);
                inventory.setItemInOffHand(offhand);
            } else {
                inventory.setItemInOffHand(null);
            }
        }
    }

    private void tagMenuItem(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(menuItemKey, PersistentDataType.BYTE, (byte) 1);
        meta.getPersistentDataContainer().set(menuItemValue, PersistentDataType.STRING, "main");
        meta.customName(component(legacy(NamedTextColor.LIGHT_PURPLE, "") + "Platinum Menu"));
        meta.lore(List.of(
                component(legacy(NamedTextColor.GRAY, "") + "Right-click to open PlatinumBridge."),
                component(legacy(NamedTextColor.DARK_GRAY, "") + "Menu access item")
        ));
        item.setItemMeta(meta);
    }

    /** Opens the standard player-facing menu; available to every player. */
    public void openPlayerMenu(Player player) {
        if (player == null || !player.isOnline()) return;
        pendingShopSearch.remove(player.getUniqueId());
        try {
            openMain(player);
        } catch (RuntimeException | LinkageError failure) {
            var diagnostics = plugin.getDiagnosticService();
            if (diagnostics != null) {
                diagnostics.record(com.platinum.core.diagnostics.DiagnosticSeverity.ERROR,
                        "menus", com.platinum.core.diagnostics.DiagnosticPhase.RUNTIME,
                        "Could not open the player menu for UUID " + player.getUniqueId() + ".", failure);
            } else {
                plugin.getLogger().log(java.util.logging.Level.SEVERE,
                        "Could not open the Platinum player menu.", failure);
            }
            player.sendMessage(legacy(NamedTextColor.RED, "")
                    + "The Platinum menu could not open. The error has been recorded for staff diagnostics.");
        }
    }

    /**
     * The player menu opens on the Player tab. Category tabs stay in the same
     * inventory layout so players can move between sections without returning
     * to a separate root screen.
     */
    private void openMain(Player player) {
        openPlayerCategory(player);
    }

    private void openCategoryMenu(Player player, MenuPage page, String title, CategoryEntry... entries) {
        Inventory inventory = createInventory(page, 0,
                legacy(NamedTextColor.DARK_PURPLE, "") + "Platinum • " + title, 54);
        addCategoryTabs(player, inventory, page);
        for (CategoryEntry entry : entries) {
            if (entry.icon() == null || entry.icon() == Material.GRAY_STAINED_GLASS_PANE) continue;
            inventory.setItem(entry.slot(), button(entry.icon(), entry.title(), entry.description()));
        }
        inventory.setItem(CATEGORY_BACK_SLOT, button(Material.ARROW,
                legacy(NamedTextColor.YELLOW, "") + localizedText(player, "menu.close.title"),
                localizedText(player, "menu.close.description")));
        player.openInventory(inventory);
    }

    private String localizedText(Player player, String key) {
        try {
            if (plugin.getUiModule() != null) return plugin.getUiModule().messages().text(player, key);
        } catch (RuntimeException unavailable) {
            // Keep the menu usable with its built-in English labels if UI localization is unavailable.
        }
        return switch (key) {
            case "menu.tabs.player" -> "Player";
            case "menu.tabs.progression" -> "Progress";
            case "menu.tabs.world" -> "World";
            case "menu.tabs.community" -> "Community";
            case "menu.tabs.economy" -> "Economy";
            case "menu.tabs.settings" -> "Settings";
            case "menu.tabs.admin" -> "Admin";
            case "menu.category.current" -> "Current category";
            case "menu.category.switch_to" -> "Switch to {category}";
            case "menu.close.title" -> "Close Menu";
            case "menu.close.description" -> "Close the Platinum menu.";
            default -> key;
        };
    }

    private String localizedText(Player player, String key, java.util.Map<String, String> placeholders) {
        String template = localizedText(player, key);
        for (java.util.Map.Entry<String, String> entry : placeholders.entrySet()) {
            template = template.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return template;
    }

    private void addCategoryTabs(Player player, Inventory inventory, MenuPage selected) {
        boolean developer = plugin.getCapabilityService().allows(player, "developer.tools")
                || plugin.getCapabilityService().allows(player, "admin.panel");
        MenuPage[] pages = {
                MenuPage.PLAYER_HUB, MenuPage.PROGRESSION_HUB, MenuPage.WORLD_HUB,
                MenuPage.COMMUNITY_HUB, MenuPage.ECONOMY_HUB, MenuPage.UTILITIES_HUB,
                MenuPage.DEVELOPER_HUB
        };
        Material[] icons = {
                Material.PLAYER_HEAD, Material.ENCHANTED_BOOK, Material.COMPASS,
                Material.CAMPFIRE, Material.EMERALD, Material.BOOK, Material.REPEATER
        };
        String[] labels = {
                localizedText(player, "menu.tabs.player"),
                localizedText(player, "menu.tabs.progression"),
                localizedText(player, "menu.tabs.world"),
                localizedText(player, "menu.tabs.community"),
                localizedText(player, "menu.tabs.economy"),
                localizedText(player, "menu.tabs.settings"),
                localizedText(player, "menu.tabs.admin")
        };
        for (int i = 0; i < pages.length; i++) {
            if (pages[i] == MenuPage.DEVELOPER_HUB && !developer) continue;
            String colour = pages[i] == selected
                    ? legacy(NamedTextColor.GREEN, "") : legacy(NamedTextColor.YELLOW, "");
            inventory.setItem(CATEGORY_TAB_SLOTS[i], button(icons[i], colour + labels[i],
                    pages[i] == selected ? localizedText(player, "menu.category.current")
                            : localizedText(player, "menu.category.switch_to", java.util.Map.of("category", labels[i]))));
        }
    }

    private void openCategoryTab(Player player, int slot) {
        switch (slot) {
            case 0 -> openPlayerCategory(player);
            case 1 -> openProgressionCategory(player);
            case 2 -> openWorldCategory(player);
            case 3 -> openCommunityCategory(player);
            case 5 -> openEconomyCategory(player);
            case 6 -> openUtilitiesCategory(player);
            case 7 -> {
                if (plugin.getCapabilityService().allows(player, "developer.tools")
                        || plugin.getCapabilityService().allows(player, "admin.panel")) {
                    openDeveloperCategory(player);
                }
            }
            default -> { }
        }
    }

    private void openPlayerCategory(Player player) {
        openCategoryMenu(player, MenuPage.PLAYER_HUB, "Player & Profile",
                new CategoryEntry(10, Material.PLAYER_HEAD, "My Profile", "Your profile, loadout and personal rankings."),
                new CategoryEntry(12, moduleEnabled("character-build") ? Material.NETHER_STAR : Material.GRAY_STAINED_GLASS_PANE,
                        "Character", "Your level, skills, professions, attributes and build choices."),
                new CategoryEntry(16, moduleEnabled("survival") ? Material.POTION : Material.GRAY_STAINED_GLASS_PANE,
                        "Survival & Health", "Hydration, stamina, injuries and conditions."),
                new CategoryEntry(20, Material.WRITABLE_BOOK, "Feedback Centre", "Send a positive review or report a problem to the Platinum team."),
                new CategoryEntry(45, plugin.getConfig().getBoolean("core.death-recovery.enabled", false)
                        && plugin.getConfig().getBoolean("core.death-recovery.emergency-respawn.enabled", false)
                        && plugin.getConfig().getBoolean("core.death-recovery.tombstones.enabled", false)
                        ? Material.TOTEM_OF_UNDYING : Material.GRAY_STAINED_GLASS_PANE,
                        "Emergency Respawn", "Confirm a real death and secure eligible carried items in a permanent tombstone."),
                new CategoryEntry(22, tombstoneFeatureEnabled() ? Material.CHEST : null, "Tombstone Recovery",
                        "View your permanent death records and tombstones opened to public access."));
    }


    private boolean tombstoneFeatureEnabled() {
        return plugin.getConfig().getBoolean("core.death-recovery.enabled", false)
                && plugin.getConfig().getBoolean("core.death-recovery.tombstones.enabled", false);
    }

    private void openTombstones(Player player, int page, boolean publicList) {
        if (!tombstoneFeatureEnabled()) {
            unavailable(player, "Permanent tombstone recovery is currently disabled.");
            return;
        }
        final com.platinum.core.death.TombstoneService service;
        final List<com.platinum.core.death.TombstoneService.Summary> entries;
        final int total;
        int safePage = Math.max(0, page);
        try {
            service = plugin.getTombstoneService();
            entries = publicList ? service.publicList(safePage)
                    : service.list(player.getUniqueId(), false, safePage);
            total = publicList ? service.publicCount() : service.ownedCount(player.getUniqueId());
        } catch (RuntimeException unavailableService) {
            unavailable(player, "Tombstone recovery is unavailable; no recovery action was taken.");
            return;
        }
        int pages = Math.max(1, (total + 19) / 20);
        Inventory inventory = createInventory(MenuPage.TOMBSTONES, safePage,
                legacy(NamedTextColor.DARK_RED, "") + "Tombstone Recovery • "
                        + (publicList ? "Public" : "My Records") + " • "
                        + (safePage + 1) + "/" + pages, 54, publicList ? "public" : "owned");
        inventory.setItem(4, button(Material.CHEST,
                legacy(NamedTextColor.GOLD, "") + (publicList ? "Public Tombstones" : "Your Tombstones"),
                "Permanent recovery records never expire automatically.",
                "Your records are owner-only for the first 10 minutes.",
                "Public records can be opened after that protection window.",
                "Ambiguous interrupted claims stay locked for staff review.",
                "Records: " + total));
        if (entries.isEmpty()) {
            inventory.setItem(22, button(Material.PAPER,
                    legacy(NamedTextColor.GRAY, "") + "No tombstones on this page",
                    publicList ? "No public tombstones are available yet."
                            : "You do not have any saved tombstone records."));
        }
        for (int index = 0; index < entries.size(); index++) {
            var entry = entries.get(index);
            Material icon = entry.claimPending() ? Material.BARRIER
                    : publicList ? Material.ENDER_CHEST : Material.CHEST;
            String created = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                    .withZone(java.time.ZoneId.systemDefault())
                    .format(java.time.Instant.ofEpochMilli(entry.createdAt()));
            inventory.setItem(10 + index, button(icon,
                    legacy(entry.claimPending() ? NamedTextColor.RED : NamedTextColor.YELLOW, "")
                            + "Tombstone • " + entry.id().toString().substring(0, 8),
                    "Owner: " + entry.owner().toString().substring(0, 8),
                    "Cause: " + entry.cause(),
                    "World: " + entry.worldName(),
                    "Location: " + entry.x() + ", " + entry.y() + ", " + entry.z(),
                    "Item stacks: " + entry.itemStacks(),
                    "Created: " + created,
                    entry.claimPending() ? "Locked for manual recovery review."
                            : "Click to open and retrieve available items."));
        }
        inventory.setItem(45, button(Material.ARROW,
                legacy(NamedTextColor.YELLOW, "") + "Previous Page"));
        inventory.setItem(48, button(Material.BARRIER,
                legacy(NamedTextColor.GRAY, "") + "Back to Player & Profile"));
        inventory.setItem(49, button(publicList ? Material.CHEST : Material.ENDER_CHEST,
                legacy(NamedTextColor.AQUA, "") + (publicList ? "My Records" : "Public Records"),
                "Switch between your records and public tombstones."));
        inventory.setItem(53, button(Material.ARROW,
                legacy(NamedTextColor.YELLOW, "") + "Next Page"));
        player.openInventory(inventory);
    }

    private void handleTombstonesClick(Player player, int page, String payload, int slot) {
        boolean publicList = "public".equalsIgnoreCase(payload);
        if (slot == 48) {
            openPlayerCategory(player);
            return;
        }
        final com.platinum.core.death.TombstoneService service;
        try {
            service = plugin.getTombstoneService();
        } catch (RuntimeException unavailableService) {
            unavailable(player, "Tombstone recovery is unavailable; no recovery action was taken.");
            return;
        }
        if (slot == 49) {
            openTombstones(player, 0, !publicList);
            return;
        }
        if (slot == 45) {
            if (page > 0) openTombstones(player, page - 1, publicList);
            return;
        }
        if (slot == 53) {
            int total = publicList ? service.publicCount() : service.ownedCount(player.getUniqueId());
            if ((page + 1) * 20 < total) openTombstones(player, page + 1, publicList);
            return;
        }
        if (slot < 10 || slot >= 30) return;
        int index = slot - 10;
        List<com.platinum.core.death.TombstoneService.Summary> entries = publicList
                ? service.publicList(page) : service.list(player.getUniqueId(), false, page);
        if (index >= entries.size()) return;
        var selected = entries.get(index);
        if (selected.claimPending()) {
            player.sendMessage(legacy(NamedTextColor.RED, "")
                    + "This tombstone has an interrupted claim and is locked for manual staff review.");
            return;
        }
        service.open(player, selected.id());
    }

    private void openEmergencyRespawnConfirm(Player player) {
        boolean ready = plugin.getConfig().getBoolean("core.death-recovery.enabled", false)
                && plugin.getConfig().getBoolean("core.death-recovery.emergency-respawn.enabled", false)
                && plugin.getConfig().getBoolean("core.death-recovery.tombstones.enabled", false);
        if (!ready) {
            unavailable(player, "Emergency Respawn is disabled until tombstone recovery is enabled.");
            return;
        }
        try { plugin.getTombstoneService(); }
        catch (IllegalStateException unavailableService) {
            unavailable(player, "The tombstone recovery service did not initialise.");
            return;
        }
        Inventory inventory = createInventory(MenuPage.EMERGENCY_RESPAWN_CONFIRM,
                legacy(NamedTextColor.DARK_RED, "") + "Emergency Respawn");
        inventory.setItem(4, button(Material.TOTEM_OF_UNDYING,
                legacy(NamedTextColor.GOLD, "") + "Emergency Respawn",
                "This action causes a genuine player death.",
                "Eligible carried items, armour and offhand drops will be secured in a tombstone.",
                "Normal bed, anchor and server respawn rules remain in control.",
                "Cancel to leave your inventory and health unchanged."));
        inventory.setItem(20, button(Material.RED_CONCRETE,
                legacy(NamedTextColor.RED, "") + "Confirm Emergency Respawn",
                "This cannot be undone once confirmed."));
        inventory.setItem(24, button(Material.BARRIER,
                legacy(NamedTextColor.GREEN, "") + "Cancel",
                "Return without dying or changing your inventory."));
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW,
                legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleEmergencyRespawnConfirmClick(Player player, int slot) {
        if (slot == 20) {
            player.closeInventory();
            try { plugin.getTombstoneService().emergencyRespawn(player); }
            catch (IllegalStateException unavailableService) {
                player.sendMessage(legacy(NamedTextColor.RED, "")
                        + "Emergency Respawn is unavailable because tombstone recovery did not initialise.");
            }
        } else if (slot == 24 || slot == BOTTOM_BACK_SLOT) {
            openPlayerCategory(player);
        }
    }

    private void openProgressionCategory(Player player) {
        openCategoryMenu(player, MenuPage.PROGRESSION_HUB, "Skills & Progression",
                new CategoryEntry(10, moduleEnabled("skills") ? Material.ENCHANTED_BOOK : Material.GRAY_STAINED_GLASS_PANE,
                        "Skills", "View each skill and its individual progression."),
                new CategoryEntry(12, moduleEnabled("profiles") ? Material.EXPERIENCE_BOTTLE : Material.GRAY_STAINED_GLASS_PANE,
                        "Platinum Progress", "Your overall level, total XP and next level."),
                new CategoryEntry(14, moduleEnabled("profiles") ? Material.GOLD_INGOT : null,
                        "Leaderboards", "Shared rankings for progression and achievements."),
                new CategoryEntry(16, moduleEnabled("professions") && moduleEnabled("profiles")
                        ? Material.ANVIL : null,
                        "Jobs & Professions", "Choose an active job and view profession levels and rewards."));
    }

    private void openWorldCategory(Player player) {
        openCategoryMenu(player, MenuPage.WORLD_HUB, "World & Adventure",
                new CategoryEntry(10, moduleEnabled("adventure") ? Material.COMPASS : Material.GRAY_STAINED_GLASS_PANE,
                        "Adventure", "Bestiary, exploration, companions and vehicle garage."),
                new CategoryEntry(12, moduleEnabled("quests") ? Material.WRITABLE_BOOK : Material.GRAY_STAINED_GLASS_PANE,
                        "Quest Board", "Starter quests, objectives and rewards."),
                new CategoryEntry(14, moduleEnabled("explorer") ? Material.FILLED_MAP : Material.GRAY_STAINED_GLASS_PANE,
                        "World Atlas", "Discoveries and personal waypoints."),
                new CategoryEntry(16, moduleEnabled("properties") ? Material.OAK_DOOR : Material.GRAY_STAINED_GLASS_PANE,
                        "My Property", "Claims, home and trusted visitors."),
                new CategoryEntry(28, moduleEnabled("spawn-village") && plugin.getConfig().getBoolean("core.spawn-village.enabled", true) ? Material.LODESTONE : Material.GRAY_STAINED_GLASS_PANE,
                        "Kingdom Hub", "Visit the safe village hub and its services."),
                new CategoryEntry(30, moduleEnabled("movement-abilities") ? Material.FEATHER : Material.GRAY_STAINED_GLASS_PANE,
                        "Movement", "Agility-gated movement abilities and unlock levels."),
                new CategoryEntry(32, moduleEnabled("properties") ? Material.RED_BED : Material.GRAY_STAINED_GLASS_PANE,
                        "Return Home", "Teleport to your saved property home."));
    }

    private void openCommunityCategory(Player player) {
        openCategoryMenu(player, MenuPage.COMMUNITY_HUB, "Community",
                new CategoryEntry(10, moduleEnabled("community") ? Material.PLAYER_HEAD : Material.GRAY_STAINED_GLASS_PANE,
                        "Friends", "View friends and manage requests."),
                new CategoryEntry(12, moduleEnabled("community") ? Material.SHIELD : Material.GRAY_STAINED_GLASS_PANE,
                        "Groups & Guilds", "Open your party, guild, faction and settlement controls."),
                new CategoryEntry(14, moduleEnabled("community") ? Material.WRITABLE_BOOK : Material.GRAY_STAINED_GLASS_PANE,
                        "Mailbox", "Read community mail and notifications."),
                new CategoryEntry(16, tradingEnabled() ? Material.EMERALD : Material.GRAY_STAINED_GLASS_PANE,
                        "Player Trading", "Browse online players and send secure trade requests."),
                new CategoryEntry(28, tradingEnabled() ? Material.WRITABLE_BOOK : Material.GRAY_STAINED_GLASS_PANE,
                        "Trade Requests", "Review incoming player trade invitations."),
                new CategoryEntry(30, moduleEnabled("community") ? Material.BARRIER : Material.GRAY_STAINED_GLASS_PANE,
                        "Community Tools", "Blocks, teleport requests and community settings."));
    }

    private boolean companionCatalogueAvailable() {
        var adventure = plugin.getAdventureModule();
        return moduleEnabled("adventure") && adventure != null && adventure.companionCatalogueAvailable();
    }

    private void openEconomyCategory(Player player) {
        openCategoryMenu(player, MenuPage.ECONOMY_HUB, "Economy & Trading",
                new CategoryEntry(10, moduleEnabled("shop") && moduleEnabled("economy") ? Material.EMERALD : Material.GRAY_STAINED_GLASS_PANE,
                        "Server Shop", "Browse Platinum's native shop."),
                new CategoryEntry(12, moduleEnabled("marketplace") && moduleEnabled("economy") ? Material.CHEST : Material.GRAY_STAINED_GLASS_PANE,
                        "Player Marketplace", "Browse player listings and buy through escrow."),
                new CategoryEntry(14, moduleEnabled("forge") ? Material.SMITHING_TABLE : Material.GRAY_STAINED_GLASS_PANE,
                        "Platinum Forge", "Equipment upgrade paths and requirements."),
                new CategoryEntry(16, moduleEnabled("shop") && moduleEnabled("economy") ? Material.GOLD_INGOT : Material.GRAY_STAINED_GLASS_PANE,
                        "Sell Items", "Place items in the sell inventory, review the value and confirm."),
                new CategoryEntry(18, companionCatalogueAvailable() ? Material.WOLF_SPAWN_EGG : Material.GRAY_STAINED_GLASS_PANE,
                        "Companions & Stable", "Browse supported companions, acquisition routes and purchase history."));
    }

    private void openUtilitiesCategory(Player player) {
        openCategoryMenu(player, MenuPage.UTILITIES_HUB, "Settings & Help",
                new CategoryEntry(10, moduleEnabled("hud") ? Material.COMPARATOR : Material.GRAY_STAINED_GLASS_PANE,
                        "HUD & Display", "Personal sidebar and player nameplate settings."),
                new CategoryEntry(12, Material.BOOK, "Player Handbook", "Getting started and system explanations."),
                new CategoryEntry(14, plugin.getCapabilityService().allows(player, "vip.ender-chest")
                        && plugin.getConfig().getBoolean("core.vip.ender-chest.enabled", true)
                        ? Material.ENDER_CHEST : Material.GRAY_STAINED_GLASS_PANE,
                        "VIP Ender Chest", "Personal Ender Chest convenience feature; requires platinum.vip."));
    }

    private void openDeveloperCategory(Player player) {
        openCategoryMenu(player, MenuPage.DEVELOPER_HUB, "Developer & Admin",
                new CategoryEntry(10, Material.COMPARATOR, "Developer Centre", "Spawn Village editor and administration tools."),
                new CategoryEntry(12, Material.REPEATER, "System Diagnostics", "Collected errors, warnings and recovery status."),
                new CategoryEntry(14, Material.DIAMOND_SWORD, "Platinum Sword Test", "Developer-only test item."));
    }

    /**
     * Rechecks the live availability of greyed category entries at click time.
     * Menu appearance is only a snapshot; module/configuration state can change
     * while the inventory is open. Keep the player on the category page when an
     * entry is unavailable, and retain destination-level checks as defence in depth.
     */
    private String categoryEntryUnavailableReason(Player player, MenuPage page, int slot) {
        CategoryMenuAvailability.Category category = switch (page) {
            case PLAYER_HUB -> CategoryMenuAvailability.Category.PLAYER;
            case PROGRESSION_HUB -> CategoryMenuAvailability.Category.PROGRESSION;
            case WORLD_HUB -> CategoryMenuAvailability.Category.WORLD;
            case COMMUNITY_HUB -> CategoryMenuAvailability.Category.COMMUNITY;
            case ECONOMY_HUB -> CategoryMenuAvailability.Category.ECONOMY;
            case UTILITIES_HUB -> CategoryMenuAvailability.Category.UTILITIES;
            case DEVELOPER_HUB -> CategoryMenuAvailability.Category.DEVELOPER;
            default -> null;
        };
        if (category == null) return null;

        var capabilities = plugin.getCapabilityService();
        CategoryMenuAvailability.State state = new CategoryMenuAvailability.State(
                id -> "adventure.pets".equals(id) ? companionCatalogueAvailable() : moduleEnabled(id),
                plugin.getConfig().getBoolean("core.spawn-village.enabled", true),
                tradingUnavailableReason(),
                plugin.getCapabilityService().allows(player, "vip.ender-chest"),
                plugin.getConfig().getBoolean("core.vip.ender-chest.enabled", true),
                capabilities.allows(player, "developer.tools")
                        || capabilities.allows(player, "admin.panel"),
                capabilities.allows(player, "developer.diagnostics"));
        return CategoryMenuAvailability.unavailableReason(category, slot, state);
    }

    private void handleCategoryClick(Player player, MenuPage page, int slot) {
        if (java.util.Arrays.stream(CATEGORY_TAB_SLOTS).anyMatch(tab -> tab == slot)) {
            openCategoryTab(player, slot);
            return;
        }
        if (slot == CATEGORY_BACK_SLOT) { player.closeInventory(); return; }
        String unavailableReason = categoryEntryUnavailableReason(player, page, slot);
        if (unavailableReason != null) {
            player.sendMessage(legacy(NamedTextColor.YELLOW, "") + unavailableReason);
            return;
        }
        switch (page) {
            case PLAYER_HUB -> {
                if (slot == 10) openProfile(player);
                else if (slot == 12) openCharacterBuild(player);
                else if (slot == 20) {
                    if (plugin.getFeedbackCentre() != null) plugin.getFeedbackCentre().begin(player);
                    else unavailable(player, "The Feedback Centre is unavailable right now.");
                }
                else if (slot == 16) openSurvival(player);
                else if (slot == 45) openEmergencyRespawnConfirm(player);
                else if (slot == 22) openTombstones(player, 0, false);
            }
            case PROGRESSION_HUB -> {
                if (slot == 10) openSkills(player);
                else if (slot == 12) openProgress(player);
                else if (slot == 14) openLeaderboards(player, 0);
                else if (slot == 16) openProfessions(player);
            }
            case WORLD_HUB -> {
                if (slot == 10) openAdventure(player);
                else if (slot == 12) openQuestBoard(player);
                else if (slot == 14) openAtlasJournal(player);
                else if (slot == 16) openProperty(player, 0);
                else if (slot == 28) {
                    if (!moduleEnabled("spawn-village") || !plugin.getConfig().getBoolean("core.spawn-village.enabled", true)) {
                        unavailable(player, "The Kingdom Hub is unavailable.");
                    } else if (!plugin.getSpawnVillageModule().service().teleportToHub(player))
                        player.sendMessage(legacy(NamedTextColor.RED, "") + "The Kingdom Hub has no configured safe arrival point yet, or the teleport could not start.");
                } else if (slot == 30) openMovement(player);
                else if (slot == 32) {
                    if (!moduleEnabled("properties")) unavailable(player, "Property services are currently unavailable.");
                    else if (!plugin.getPropertyModule().service().teleportHome(player))
                        player.sendMessage(legacy(NamedTextColor.RED, "") + "No safe saved property home is available, or you are combat tagged.");
                }
            }
            case COMMUNITY_HUB -> {
                if (slot == 10) openCommunityPlayers(player, "friends");
                else if (slot == 12) openCommunityGroups(player);
                else if (slot == 14) openCommunityMail(player);
                else if (slot == 16) {
                    if (tradingEnabled()) openTradePlayers(player, 0);
                    else unavailable(player, tradingUnavailableReason());
                } else if (slot == 28) {
                    if (tradingEnabled()) openTradeRequests(player, 0);
                    else unavailable(player, tradingUnavailableReason());
                } else if (slot == 30) openCommunity(player);
            }
            case ECONOMY_HUB -> {
                if (slot == 10) { if (moduleEnabled("shop") && moduleEnabled("economy")) openShop(player); else unavailable(player, "The shop is not ready yet."); }
                else if (slot == 12) { if (moduleEnabled("marketplace") && moduleEnabled("economy")) openMarketplace(player, 0); else unavailable(player, "The marketplace is unavailable."); }
                else if (slot == 14) { if (moduleEnabled("forge")) openForge(player); else unavailable(player, "The Forge module is unavailable."); }
                else if (slot == 16) { if (moduleEnabled("shop") && moduleEnabled("economy")) openSellInventory(player); else unavailable(player, "The sell service is unavailable."); }
                else if (slot == 18) openCompanions(player);
            }
            case UTILITIES_HUB -> {
                if (slot == 10) { if (moduleEnabled("hud")) openHudSettings(player); else unavailable(player, "HUD settings are unavailable."); }
                else if (slot == 12) openHandbook(player);
                else if (slot == 14) openVipEnderChest(player);
            }
            case DEVELOPER_HUB -> {
                if (slot == 10) openDeveloperCentre(player);
                else if (slot == 12) openDiagnostics(player, 0, "");
                else if (slot == 14) givePlatinumSword(player);
            }
            default -> { }
        }
    }

    private void openAdventure(Player player) {
        Inventory inventory = createInventory(MenuPage.ADVENTURE, legacy(NamedTextColor.DARK_GREEN, "") + "Adventure & Bestiary");
        boolean ready = moduleEnabled("adventure") && plugin.getConfig().getBoolean("core.adventure.enabled", false);
        var adventure = plugin.getAdventureModule();
        List<String> bestiaryLore = adventure.bestiarySummary(player);
        if (bestiaryLore.isEmpty()) bestiaryLore = List.of("No creature discoveries yet.");
        boolean bestiaryReady = ready && plugin.getConfig().getBoolean("core.adventure.bestiary.enabled", false);
        inventory.setItem(10, featureStatusButton(bestiaryReady, Material.WRITABLE_BOOK,
                bestiaryReady ? legacy(NamedTextColor.LIGHT_PURPLE, "") + "Bestiary • " + adventure.bestiaryDiscoveries(player)
                        : legacy(NamedTextColor.GRAY, "") + "Bestiary • Disabled",
                appendLore(bestiaryLore, "Open the detailed creature discovery journal and saved encounter notes.")));
        List<String> biomeLore = adventure.explorationSummary(player);
        if (biomeLore.isEmpty()) biomeLore = List.of("No biomes discovered yet.");
        boolean explorationReady = ready && plugin.getConfig().getBoolean("core.adventure.exploration.enabled", false);
        inventory.setItem(12, featureStatusButton(explorationReady, Material.FILLED_MAP,
                explorationReady ? legacy(NamedTextColor.AQUA, "") + "Exploration • " + adventure.biomeDiscoveries(player)
                        : legacy(NamedTextColor.GRAY, "") + "Exploration • Disabled",
                appendLore(biomeLore, "Open the detailed biome discovery journal and saved exploration records.")));
        boolean petsReady = ready && plugin.getConfig().getBoolean("core.adventure.pets.enabled", false);
        inventory.setItem(14, featureStatusButton(petsReady, Material.BONE,
                petsReady ? legacy(NamedTextColor.GREEN, "") + "Companions" : legacy(NamedTextColor.GRAY, "") + "Companions • Disabled",
                petsReady ? "Registered companions: " + adventure.ownedPetCount(player)
                        : "Tameable companion support is independently configurable.",
                "Sneak and interact to toggle sit/follow.",
                "Open the saved roster; use a lead while sneaking to stable a companion.",
                "Rename a companion with a name tag renamed in an anvil, while sneaking."));
        boolean activitiesReady = ready && plugin.getConfig().getBoolean("core.adventure.activities.enabled", false);
        inventory.setItem(16, featureStatusButton(activitiesReady, Material.CLOCK,
                activitiesReady ? legacy(NamedTextColor.GOLD, "") + "World Activities" : legacy(NamedTextColor.GRAY, "") + "World Activities • Disabled",
                activitiesReady ? adventure.activeActivity() : "Rotating wildlife activities are independently configurable.",
                "View your active rotating activity and its current progress."));
        boolean racingReady = moduleEnabled("vehicles")
                && plugin.getConfig().getBoolean("core.vehicles.enabled", false)
                && plugin.getConfig().getBoolean("core.vehicles.racing.enabled", false);
        inventory.setItem(20, featureStatusButton(racingReady, Material.RAIL,
                racingReady ? legacy(NamedTextColor.GOLD, "") + "Checkpoint Racing"
                        : legacy(NamedTextColor.GRAY, "") + "Checkpoint Racing • Disabled",
                racingReady ? "View your saved race record and course instructions."
                        : "Operator-configured checkpoint racing is independently configurable."));
        boolean garageReady = moduleEnabled("vehicles")
                && plugin.getConfig().getBoolean("core.vehicles.enabled", false)
                && plugin.getConfig().getBoolean("core.vehicles.garage.enabled", false);
        inventory.setItem(22, featureStatusButton(garageReady, Material.MINECART,
                garageReady ? legacy(NamedTextColor.GOLD, "") + "Vehicle Garage" : legacy(NamedTextColor.GRAY, "") + "Vehicle Garage • Coming Soon",
                garageReady ? "Claim or deploy your profile-owned starter minecart."
                        : "Vehicle deployment remains disabled until staging acceptance.",
                "Vehicles deploy only on existing clear rails."));
        inventory.setItem(24, featureStatusButton(garageReady, Material.CHEST_MINECART,
                garageReady ? legacy(NamedTextColor.AQUA, "") + "Store Nearby Minecart"
                        : legacy(NamedTextColor.GRAY, "") + "Vehicle Storage • Coming Soon",
                garageReady ? "Store your own empty starter cart when you are within 8 blocks."
                        : "Vehicle storage is unavailable while the garage is disabled.",
                "The cart must be in the same loaded world.",
                "No teleporting or chunk loading is performed."));
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to World & Adventure."));
        player.openInventory(inventory);
    }

    private void openBestiary(Player player) {
        var adventure = plugin.getAdventureModule();
        if (adventure == null || !moduleEnabled("adventure")
                || !plugin.getConfig().getBoolean("core.adventure.enabled", false)
                || !plugin.getConfig().getBoolean("core.adventure.bestiary.enabled", false)) {
            unavailable(player, "The Bestiary is disabled on this server profile.");
            return;
        }
        Inventory inventory = createInventory(MenuPage.BESTIARY, 0,
                legacy(NamedTextColor.DARK_GREEN, "") + "Bestiary Journal", 54);
        List<String> entries = adventure.bestiarySummary(player);
        inventory.setItem(4, button(Material.WRITABLE_BOOK,
                legacy(NamedTextColor.AQUA, "") + "Creature Discoveries",
                "Recorded discoveries: " + adventure.bestiaryDiscoveries(player),
                "Counts are saved to your player profile."));
        if (entries.isEmpty()) {
            inventory.setItem(22, button(Material.BOOK,
                    legacy(NamedTextColor.GRAY, "") + "No discoveries yet",
                    "Defeat creatures to begin filling your Bestiary."));
        } else {
            for (int index = 0; index < Math.min(36, entries.size()); index++) {
                inventory.setItem(9 + index, button(Material.ZOMBIE_HEAD,
                        legacy(NamedTextColor.GREEN, "") + entries.get(index),
                        "Recorded creature activity"));
            }
        }
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void openExploration(Player player) {
        var adventure = plugin.getAdventureModule();
        if (adventure == null || !moduleEnabled("adventure")
                || !plugin.getConfig().getBoolean("core.adventure.enabled", false)
                || !plugin.getConfig().getBoolean("core.adventure.exploration.enabled", false)) {
            unavailable(player, "Exploration discovery tracking is disabled on this server profile.");
            return;
        }
        Inventory inventory = createInventory(MenuPage.EXPLORATION, 0,
                legacy(NamedTextColor.DARK_GREEN, "") + "Exploration Journal", 54);
        List<String> entries = adventure.explorationSummary(player);
        inventory.setItem(4, button(Material.FILLED_MAP,
                legacy(NamedTextColor.AQUA, "") + "Biome Discoveries",
                "Recorded biomes: " + adventure.biomeDiscoveries(player),
                "First discoveries are saved to your player profile."));
        if (entries.isEmpty()) {
            inventory.setItem(22, button(Material.MAP,
                    legacy(NamedTextColor.GRAY, "") + "No biomes discovered yet",
                    "Explore new biomes to add them to your journal."));
        } else {
            for (int index = 0; index < Math.min(36, entries.size()); index++) {
                inventory.setItem(9 + index, button(Material.GRASS_BLOCK,
                        legacy(NamedTextColor.GREEN, "") + entries.get(index),
                        "Discovered biome"));
            }
        }
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void openVehicleRacing(Player player) {
        var vehicles = plugin.getVehicleModule();
        if (vehicles == null || !moduleEnabled("vehicles")
                || !plugin.getConfig().getBoolean("core.vehicles.enabled", false)
                || !plugin.getConfig().getBoolean("core.vehicles.racing.enabled", false)) {
            unavailable(player, "Checkpoint racing is disabled on this server profile.");
            return;
        }
        Inventory inventory = createInventory(MenuPage.VEHICLE_RACING, 0,
                legacy(NamedTextColor.DARK_GREEN, "") + "Checkpoint Racing", 54);
        List<String> summary = vehicles.racingSummary(player);
        inventory.setItem(4, button(Material.RAIL,
                legacy(NamedTextColor.GOLD, "") + "Your Race Record",
                "Your saved Platinum checkpoint-racing statistics."));
        for (int index = 0; index < Math.min(5, summary.size()); index++) {
            inventory.setItem(20 + index, button(index == 0 ? Material.GOLD_INGOT : Material.PAPER,
                    legacy(NamedTextColor.AQUA, "") + summary.get(index)));
        }
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void openActivities(Player player) {
        var adventure = plugin.getAdventureModule();
        if (adventure == null || !moduleEnabled("adventure")
                || !plugin.getConfig().getBoolean("core.adventure.enabled", false)
                || !plugin.getConfig().getBoolean("core.adventure.activities.enabled", false)) {
            unavailable(player, "World activities are disabled on this server profile.");
            return;
        }
        Inventory inventory = createInventory(MenuPage.ACTIVITIES, 0,
                legacy(NamedTextColor.DARK_GREEN, "") + "Wildlife Survey", 54);
        List<String> summary = adventure.activitySummary(player);
        inventory.setItem(4, button(Material.CLOCK,
                legacy(NamedTextColor.GOLD, "") + adventure.activeActivity(),
                "Current rotating server challenge."));
        for (int index = 0; index < Math.min(5, summary.size()); index++) {
            inventory.setItem(20 + index, button(index == 0 ? Material.COMPASS : Material.PAPER,
                    legacy(NamedTextColor.AQUA, "") + summary.get(index)));
        }
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void openCompanions(Player player) { openCompanions(player, 0); }

    /**
     * Route the Nether Star companion entry into the full owner-scoped companion
     * manager. The older summary-only roster duplicated a second, limited UI and
     * hid acquisition, stance, release and purchase-history actions from players.
     * The catalogue menu owns its own pagination and rechecks service permissions
     * for every action.
     */
    private void openCompanions(Player player, int page) {
        if (!moduleEnabled("adventure") || !plugin.getConfig().getBoolean("core.adventure.enabled", false)
                || !plugin.getConfig().getBoolean("core.adventure.pets.enabled", false)) {
            unavailable(player, "Companion services are disabled on this server profile.");
            return;
        }
        var adventure = plugin.getAdventureModule();
        if (adventure == null) {
            unavailable(player, "Companion services are not available right now.");
            return;
        }
        adventure.openCompanionCatalogue(player);
    }

    private static String[] appendLore(List<String> lines, String note) {
        List<String> result = new ArrayList<>(lines);
        result.add(note);
        return result.toArray(String[]::new);
    }

    private void handleAdventureClick(Player player, int slot) {
        if (slot == 26) { openWorldCategory(player); return; }
        boolean adventureReady = moduleEnabled("adventure")
                && plugin.getConfig().getBoolean("core.adventure.enabled", false);
        if (slot == 10) {
            if (!adventureReady || !plugin.getConfig().getBoolean("core.adventure.bestiary.enabled", false)) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "The Bestiary is disabled on this server profile.");
            } else {
                openBestiary(player);
            }
            return;
        }
        if (slot == 12) {
            if (!adventureReady || !plugin.getConfig().getBoolean("core.adventure.exploration.enabled", false)) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "Exploration discovery tracking is disabled on this server profile.");
            } else {
                openExploration(player);
            }
            return;
        }
        if (slot == 14) {
            openCompanions(player);
            return;
        }
        if (slot == 16) {
            if (!adventureReady || !plugin.getConfig().getBoolean("core.adventure.activities.enabled", false)) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "World activities are disabled on this server profile.");
            } else {
                openActivities(player);
            }
            return;
        }
        if (slot == 20) {
            if (!moduleEnabled("vehicles")
                    || !plugin.getConfig().getBoolean("core.vehicles.enabled", false)
                    || !plugin.getConfig().getBoolean("core.vehicles.racing.enabled", false)) {
                unavailable(player, "Checkpoint racing is not enabled on this server profile.");
                return;
            }
            openVehicleRacing(player);
            return;
        }
        if (slot == 24) {
            if (!moduleEnabled("vehicles")
                    || !plugin.getConfig().getBoolean("core.vehicles.enabled", false)
                    || !plugin.getConfig().getBoolean("core.vehicles.garage.enabled", false)) {
                unavailable(player, "The vehicle garage is not enabled on this server profile.");
                return;
            }
            plugin.getVehicleModule().recallStarterVehicle(player);
            openAdventure(player);
            return;
        }
        if (slot != 22) return;
        if (!moduleEnabled("vehicles")
                || !plugin.getConfig().getBoolean("core.vehicles.enabled", false)
                || !plugin.getConfig().getBoolean("core.vehicles.garage.enabled", false)) {
            unavailable(player, "The vehicle garage is not enabled on this server profile.");
            return;
        }
        var vehicles = plugin.getVehicleModule();
        if (vehicles.claimStarterVehicle(player)) vehicles.spawnStarterVehicle(player);
        openAdventure(player);
    }

    private void openHandbook(Player player){
        Inventory inventory=createInventory(MenuPage.HANDBOOK,legacy(NamedTextColor.DARK_AQUA, "")+"Platinum Player Handbook");
        inventory.setItem(10,button(Material.COMPASS,legacy(NamedTextColor.GREEN, "")+"Getting Started",
                "Use Return to Spawn to reach the hub.",
                "Open the Quest Board and accept a starter task.",
                "When village service NPCs are installed, right-click them to open their menus."));
        inventory.setItem(12,button(Material.WRITABLE_BOOK,legacy(NamedTextColor.GOLD, "")+"Quests & Achievements",
                "Gather five logs, defeat three hostile monsters or catch two fish.",
                "Accepted objectives progress from normal gameplay events.",
                "Completed quests award Platinum XP."));
        inventory.setItem(14,button(Material.EXPERIENCE_BOTTLE,legacy(NamedTextColor.AQUA, "")+"Skills & Professions",
                "Skills and professions progress through gameplay.",
                "Open Skills to inspect your levels and profession progress."));
        inventory.setItem(16,button(Material.PLAYER_HEAD,legacy(NamedTextColor.LIGHT_PURPLE, "")+"Friends & Guilds",
                "Send friend requests, create a party or guild, invite players and use mail.",
                "Mail recipient is selected in the menu; the message itself is typed in chat."));
        inventory.setItem(20,button(Material.OAK_DOOR,legacy(NamedTextColor.YELLOW, "")+"Property & Housing",
                "Claim the chunk you stand in (one by default).",
                "Set a home, trust builders, place furniture and use vanilla storage/farming.",
                "Unclaiming removes protection, not the blocks."));
        inventory.setItem(22,button(Material.VILLAGER_SPAWN_EGG,legacy(NamedTextColor.GREEN, "")+"Village Services",
                "The Guide opens quests, Market opens the Shop, Blacksmith opens Forge.",
                "The Stable Keeper opens your saved Companion Roster.",
                "Sneak-interact with a companion while holding a lead to store it safely.",
                "The Vehicle Garage is in Adventure & Bestiary and currently supports the starter minecart."));
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));player.openInventory(inventory);
    }

    public void openQuestBoard(Player player) {
        if (!moduleEnabled("quests") || !plugin.getConfig().getBoolean("core.quests.enabled", true)) {
            unavailable(player, "The quest board is unavailable.");
            return;
        }
        Inventory inventory = createInventory(MenuPage.QUESTS, 0,
                legacy(NamedTextColor.GOLD, "") + "Activity Board • Quests & Challenges", 54);
        var service = plugin.getQuestModule().service();
        long activeQuests = 0L;
        long completedQuests = 0L;
        long activeChallenges = 0L;
        try {
            var states = service.states(player);
            activeQuests = states.stream().filter(state -> state.accepted() && !state.completed()).count();
            completedQuests = states.stream().filter(state -> state.completed()).count();
            int[] slots = {10, 11, 12, 13, 14, 15, 16, 17, 19, 20, 21, 22, 23};
            for (int i = 0; i < states.size() && i < slots.length; i++) {
                var state = states.get(i);
                var quest = state.quest();
                String status = state.completed() ? legacy(NamedTextColor.GREEN, "") + "COMPLETED"
                        : state.accepted() ? legacy(NamedTextColor.YELLOW, "") + "IN PROGRESS"
                        : state.available() ? legacy(NamedTextColor.GRAY, "") + "NOT ACCEPTED"
                        : legacy(NamedTextColor.RED, "") + "LOCKED • PREREQUISITE";
                inventory.setItem(slots[i], button(state.completed() ? Material.LIME_DYE : quest.icon(),
                        legacy(NamedTextColor.GOLD, "") + quest.title(), quest.description(),
                        "Progress: " + state.progress() + "/" + quest.target(),
                        "Reward: " + quest.rewardXp() + " Platinum XP", status,
                        state.completed() ? "Already completed"
                                : state.accepted() ? "Click to abandon"
                                : state.available() ? "Click to accept"
                                : "Complete first: " + service.prerequisites(quest.id()).stream()
                                        .map(com.platinum.core.quest.QuestPrerequisiteRules::displayName)
                                        .collect(java.util.stream.Collectors.joining(", "))));
            }
        } catch (RuntimeException failure) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Your quest data could not be loaded.");
        }
        try {
            var challenges = service.challengeStates(player);
            activeChallenges = challenges.stream().filter(state -> !state.completed()).count();
            int[] challengeSlots = {24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 44, 45, 46, 47, 48, 50, 51, 52, 53};
            for (int i = 0; i < challenges.size() && i < challengeSlots.length; i++) {
                var state = challenges.get(i);
                var challenge = state.challenge();
                inventory.setItem(challengeSlots[i], button(state.completed() ? Material.LIME_DYE : challenge.icon(),
                        legacy(NamedTextColor.AQUA, "") + challenge.title(), challenge.description(),
                        "Progress: " + state.progress() + "/" + challenge.target(),
                        "Reward: " + challenge.rewardXp() + " Platinum XP",
                        state.completed() ? "COMPLETED" : "ACTIVE"));
            }
        } catch (RuntimeException failure) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Challenge data could not be loaded.");
        }
        int activeDungeonRuns = plugin.getQuestModule().dungeonRuns().activeCount();
        String activeProfession = "No active job selected";
        try {
            var profile = plugin.getPlayerProfileModule().profiles().getOrLoad(player.getUniqueId());
            String job = plugin.getProfessionModule().service().activeJob(profile);
            if (!job.isBlank()) {
                var profession = plugin.getProfessionModule().service().snapshot(profile, job);
                activeProfession = com.platinum.core.profession.ProfessionProgressionLabels.displayName(job)
                        + " • Level " + profession.level();
            }
        } catch (Exception ignored) { }
        inventory.setItem(40, button(Material.COMPASS, legacy(NamedTextColor.LIGHT_PURPLE, "") + "Activity Overview",
                "Active job: " + activeProfession,
                "Active quests: " + activeQuests, "Completed quests: " + completedQuests,
                "Active rotating challenges: " + activeChallenges,
                "Dungeon lobbies/runs: " + activeDungeonRuns,
                "World-event contributions advance your Community Spirit quest.",
                "Guild goals share progress from the same objective events; view Community Hub for guild details.",
                "Crypt and arena wave challenges are available below.",
                "Runs use safe loaded ground only; no dungeon map is generated or blocks changed."));
        boolean cryptEnabled = plugin.getConfig().getBoolean("core.dungeons.enabled", false);
        boolean arenaEnabled = cryptEnabled && plugin.getConfig().getBoolean("core.dungeons.arena.enabled", false);
        inventory.setItem(41, button(cryptEnabled ? Material.COBWEB : Material.GRAY_STAINED_GLASS_PANE,
                (cryptEnabled ? legacy(NamedTextColor.GOLD, "") : legacy(NamedTextColor.GRAY, "")) + "Expedition • Forgotten Crypt",
                cryptEnabled ? "Three cooperative enemy waves." : "Disabled until disposable staging acceptance.",
                "Create a public lobby or invite nearby players to a private lobby.",
                "Uses already-loaded safe ground; no blocks or terrain are changed."));
        inventory.setItem(42, button(arenaEnabled ? Material.IRON_SWORD : Material.GRAY_STAINED_GLASS_PANE,
                (arenaEnabled ? legacy(NamedTextColor.RED, "") : legacy(NamedTextColor.GRAY, "")) + "Arena Trial",
                arenaEnabled ? "Three cooperative enemy waves with an alternate enemy mix."
                        : "Disabled until its parent dungeon feature and arena gate are enabled.",
                "Create a public lobby or invite nearby players to a private lobby.",
                "Uses already-loaded safe ground; no blocks or terrain are changed."));
        inventory.setItem(43, button(Material.NETHER_STAR, legacy(NamedTextColor.LIGHT_PURPLE, "") + "Achievements",
                "View your unlocked milestones."));
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleQuestClick(Player player, int slot) {
        if (slot == 49) { openWorldCategory(player); return; }
        if (slot == 43) { openAchievements(player); return; }
        if (slot == 41 || slot == 42) {
            boolean cryptEnabled = plugin.getConfig().getBoolean("core.dungeons.enabled", false);
            boolean arenaEnabled = cryptEnabled && plugin.getConfig().getBoolean("core.dungeons.arena.enabled", false);
            if (!cryptEnabled || (slot == 42 && !arenaEnabled)) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "That dungeon activity is currently disabled.");
                return;
            }
            try { openDungeonLobbies(player, slot == 41 ? "crypt" : "arena"); }
            catch (IllegalStateException unavailable) {
                player.sendMessage(legacy(NamedTextColor.RED, "") + "Dungeon activities are unavailable because their safe run storage could not be loaded.");
            }
            return;
        }
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 17, 19, 20, 21, 22, 23};
        var states = plugin.getQuestModule().service().states(player);
        for (int i = 0; i < slots.length && i < states.size(); i++) {
            if (slot != slots[i]) continue;
            var state = states.get(i);
            if (state.completed()) return;
            if (!state.available()) {
                player.sendMessage(legacy(NamedTextColor.RED, "") + "Complete these first: "
                        + String.join(", ", plugin.getQuestModule().service().prerequisites(state.quest().id())));
                return;
            }
            if (state.accepted()) plugin.getQuestModule().service().abandon(player, state.quest().id());
            else plugin.getQuestModule().service().accept(player, state.quest().id());
            openQuestBoard(player);
            return;
        }
    }

    private void openDungeonLobbies(Player player, String dungeonId) {
        var service = plugin.getQuestModule().dungeonService();
        Inventory inventory = createInventory(MenuPage.DUNGEON_LOBBIES, 0,
                legacy(NamedTextColor.GOLD, "") + "Dungeon Matchmaking • " + dungeonId, 54, dungeonId);
        inventory.setItem(4, button(Material.COMPASS, legacy(NamedTextColor.GOLD, "") + "Dungeon Lobby",
                "Create a public lobby for nearby players to join.",
                "Create a private lobby and invite nearby players.",
                "Maximum 5 players • 15-minute lobby timeout.",
                "Runs use loaded safe ground only; no terrain is changed."));
        inventory.setItem(10, button(Material.LIME_DYE, legacy(NamedTextColor.GREEN, "") + "Create Public Lobby",
                "Anyone nearby can join before the leader starts."));
        inventory.setItem(12, button(Material.ENDER_EYE, legacy(NamedTextColor.LIGHT_PURPLE, "") + "Create Private Lobby",
                "Choose nearby players to invite."));
        var own = service == null ? null : plugin.getQuestModule().dungeonRuns().activeRuns().stream()
                .filter(run -> run.state() == com.platinum.core.dungeon.DungeonRunCoordinator.State.LOBBY
                        && run.leader().equals(player.getUniqueId()) && run.dungeonId().equals(dungeonId))
                .findFirst().orElse(null);
        if (own != null) {
            inventory.setItem(14, button(Material.IRON_SWORD, legacy(NamedTextColor.GOLD, "") + "Start Your Lobby",
                    "Players: " + own.participants().size() + "/5", "Starts the dungeon waves."));
            inventory.setItem(16, button(Material.BARRIER, legacy(NamedTextColor.RED, "") + "Cancel Your Lobby"));
            if (own.access() == com.platinum.core.dungeon.DungeonRunCoordinator.Access.PRIVATE) {
                inventory.setItem(18, button(Material.PLAYER_HEAD, legacy(NamedTextColor.AQUA, "") + "Invite More Players",
                        "Choose nearby online players to invite."));
            }
        }
        List<com.platinum.core.dungeon.DungeonRunCoordinator.Snapshot> publicLobbies =
                service.availableLobbies().stream().filter(run -> run.dungeonId().equals(dungeonId))
                        .filter(run -> !run.leader().equals(player.getUniqueId())).limit(7).toList();
        for (int i = 0; i < publicLobbies.size(); i++) {
            var run = publicLobbies.get(i);
            inventory.setItem(19 + i, button(Material.CHEST,
                    legacy(NamedTextColor.AQUA, "") + "Join Public Lobby",
                    "Leader: " + Optional.ofNullable(Bukkit.getOfflinePlayer(run.leader()).getName()).orElse("Unknown"),
                    "Players: " + run.participants().size() + "/5",
                    "Click to join"));
        }
        List<com.platinum.core.dungeon.DungeonRunCoordinator.Snapshot> invited =
                plugin.getQuestModule().dungeonRuns().invitedRuns(player.getUniqueId()).stream()
                        .filter(run -> run.dungeonId().equals(dungeonId)).limit(7).toList();
        for (int i = 0; i < invited.size(); i++) {
            var run = invited.get(i);
            inventory.setItem(28 + i, button(Material.ENDER_PEARL,
                    legacy(NamedTextColor.LIGHT_PURPLE, "") + "Accept Private Invitation",
                    "Leader: " + Optional.ofNullable(Bukkit.getOfflinePlayer(run.leader()).getName()).orElse("Unknown"),
                    "Click to join the private lobby"));
        }
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void openDungeonInvitePlayers(Player player, String runId) {
        List<Player> online = Bukkit.getOnlinePlayers().stream()
                .map(target -> (Player) target)
                .filter(target -> !target.getUniqueId().equals(player.getUniqueId()))
                .filter(target -> target.getWorld().equals(player.getWorld()))
                .filter(target -> target.getLocation().distanceSquared(player.getLocation()) <= 32.0D * 32.0D)
                .sorted(java.util.Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .limit(28).toList();
        String invitees = online.stream().map(target -> target.getUniqueId().toString())
                .collect(java.util.stream.Collectors.joining(","));
        Inventory inventory = createInventory(MenuPage.DUNGEON_LOBBIES, 0,
                legacy(NamedTextColor.LIGHT_PURPLE, "") + "Invite Players • Dungeon", 54,
                "invite|" + runId + "|" + invitees);
        inventory.setItem(4, button(Material.BOOK, legacy(NamedTextColor.GOLD, "") + "Choose invitees",
                "Only nearby online players are listed.",
                "Invitations expire when the lobby starts or times out."));
        for (int i = 0; i < online.size(); i++) {
            Player target = online.get(i);
            inventory.setItem(10 + i, button(Material.PLAYER_HEAD,
                    legacy(NamedTextColor.AQUA, "") + target.getName(), "Click to send a private dungeon invitation."));
        }
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleDungeonLobbiesClick(Player player, String payload, int slot) {
        var service = plugin.getQuestModule().dungeonService();
        if (payload != null && payload.startsWith("invite|")) {
            String[] parts = payload.split("\\|", 3);
            String runId = parts.length > 1 ? parts[1] : "";
            if (slot == 49) { openDungeonLobbies(player,
                    java.util.Optional.ofNullable(plugin.getQuestModule().dungeonRuns().snapshot(runId))
                            .map(com.platinum.core.dungeon.DungeonRunCoordinator.Snapshot::dungeonId).orElse("crypt")); return; }
            String[] invitees = parts.length > 2 && !parts[2].isBlank() ? parts[2].split(",") : new String[0];
            int index = slot - 10;
            if (index >= 0 && index < invitees.length) {
                try {
                    Player target = Bukkit.getPlayer(UUID.fromString(invitees[index]));
                    if (target != null && target.isOnline()
                            && target.getWorld().equals(player.getWorld())
                            && target.getLocation().distanceSquared(player.getLocation()) <= 32.0D * 32.0D) {
                        service.inviteLobby(player, runId, target);
                    } else player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "That player is no longer nearby.");
                } catch (IllegalArgumentException invalidId) {
                    player.sendMessage(legacy(NamedTextColor.RED, "") + "That invitation target is invalid.");
                }
                openDungeonInvitePlayers(player, runId);
            }
            return;
        }
        String dungeonId = payload == null ? "crypt" : payload;
        if (slot == 49) { openQuestBoard(player); return; }
        if (slot == 10 || slot == 12) {
            var access = slot == 10 ? com.platinum.core.dungeon.DungeonRunCoordinator.Access.PUBLIC
                    : com.platinum.core.dungeon.DungeonRunCoordinator.Access.PRIVATE;
            var lobby = service.createLobby(player, dungeonId, access);
            if (lobby != null && access == com.platinum.core.dungeon.DungeonRunCoordinator.Access.PRIVATE) {
                openDungeonInvitePlayers(player, lobby.id());
            } else openDungeonLobbies(player, dungeonId);
            return;
        }
        var own = plugin.getQuestModule().dungeonRuns().activeRuns().stream()
                .filter(run -> run.state() == com.platinum.core.dungeon.DungeonRunCoordinator.State.LOBBY
                        && run.leader().equals(player.getUniqueId()) && run.dungeonId().equals(dungeonId))
                .findFirst().orElse(null);
        if (slot == 14 && own != null) {
            service.startLobby(player, own.id());
            openQuestBoard(player);
            return;
        }
        if (slot == 18 && own != null) {
            openDungeonInvitePlayers(player, own.id());
            return;
        }
        if (slot == 16 && own != null) {
            service.cancelLobby(player, own.id());
            openDungeonLobbies(player, dungeonId);
            return;
        }
        List<com.platinum.core.dungeon.DungeonRunCoordinator.Snapshot> publicLobbies =
                service.availableLobbies().stream().filter(run -> run.dungeonId().equals(dungeonId))
                        .filter(run -> !run.leader().equals(player.getUniqueId())).limit(7).toList();
        int publicIndex = slot - 19;
        if (publicIndex >= 0 && publicIndex < publicLobbies.size()) {
            service.joinLobby(player, publicLobbies.get(publicIndex).id());
            openDungeonLobbies(player, dungeonId);
            return;
        }
        List<com.platinum.core.dungeon.DungeonRunCoordinator.Snapshot> invited =
                plugin.getQuestModule().dungeonRuns().invitedRuns(player.getUniqueId()).stream()
                        .filter(run -> run.dungeonId().equals(dungeonId)).limit(7).toList();
        int invitedIndex = slot - 28;
        if (invitedIndex >= 0 && invitedIndex < invited.size()) {
            service.joinLobby(player, invited.get(invitedIndex).id());
            openDungeonLobbies(player, dungeonId);
        }
    }

    private void openAchievements(Player player){
        Inventory inventory=createInventory(MenuPage.ACHIEVEMENTS,legacy(NamedTextColor.DARK_PURPLE, "")+"Achievements");
        var questService=plugin.getQuestModule().service();var states=questService.achievements(player);int[] slots={10,11,12,13,14,15,16};
        inventory.setItem(4,button(Material.NETHER_STAR,legacy(NamedTextColor.GOLD, "")+"Achievement Points: "+questService.achievementPoints(player),
                "Each unlocked achievement awards 10 points.","Unlocks are saved to your Platinum profile."));
        for(int i=0;i<states.size()&&i<slots.length;i++){
            var state=states.get(i);var a=state.achievement();
            inventory.setItem(slots[i],button(state.unlocked()?Material.LIME_DYE:a.icon(),
                    (state.unlocked()?legacy(NamedTextColor.GREEN, ""):legacy(NamedTextColor.GRAY, ""))+a.title(),a.description(),
                    state.unlocked()?"UNLOCKED":"LOCKED",
                    state.unlocked()?"Reward: title and cosmetic collection emblem":"Reward: title and cosmetic collection emblem"));
        }
        inventory.setItem(22,button(Material.NAME_TAG,legacy(NamedTextColor.AQUA, "")+"Title Collection","Choose an achievement title you have unlocked."));
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));player.openInventory(inventory);
    }

    private void openTitles(Player player){
        Inventory inventory=createInventory(MenuPage.TITLES,legacy(NamedTextColor.DARK_AQUA, "")+"Title Collection");
        var service=plugin.getQuestModule().service();var states=service.titleStates(player);
        int[] slots={10,11,12,13,14,15,16};
        inventory.setItem(4,button(Material.NAME_TAG,legacy(NamedTextColor.GOLD, "")+"Unlocked Cosmetics: "+service.unlockedCosmetics(player).size(),
                "Achievement emblems are stored in your profile collection.",
                "Visual cosmetic rendering will be connected to the resource-pack layer."));
        for(int i=0;i<states.size()&&i<slots.length;i++){
            var state=states.get(i);
            inventory.setItem(slots[i],button(state.selected()?Material.ENCHANTED_BOOK:state.unlocked()?Material.WRITABLE_BOOK:Material.GRAY_DYE,
                    (state.selected()?legacy(NamedTextColor.GOLD, ""):state.unlocked()?legacy(NamedTextColor.GREEN, ""):legacy(NamedTextColor.GRAY, ""))+state.name(),
                    state.unlocked()?(state.selected()?"Currently selected":"Click to select this title"):"Unlock by completing its achievement.",
                    state.selected()?"SELECTED":state.unlocked()?"UNLOCKED":"LOCKED"));
        }
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));
        player.openInventory(inventory);
    }

    private void handleTitlesClick(Player player,int slot){
        if(slot==26){openAchievements(player);return;}
        int[] slots={10,11,12,13,14,15,16};var states=plugin.getQuestModule().service().titleStates(player);
        for(int i=0;i<slots.length&&i<states.size();i++)if(slot==slots[i]){
            var state=states.get(i);
            if(state.unlocked())plugin.getQuestModule().service().selectTitle(player,state.id());
            else player.sendMessage(legacy(NamedTextColor.RED, "")+"Complete the matching achievement to unlock this title.");
            openTitles(player);return;
        }
    }

    public void openCommunity(Player player){
        if(!moduleEnabled("community")||!plugin.getConfig().getBoolean("core.community.enabled",true)){unavailable(player,"Community services are unavailable.");return;}
        var service=plugin.getCommunityModule().service();
        Inventory inventory=createInventory(MenuPage.COMMUNITY,legacy(NamedTextColor.DARK_AQUA, "")+"Community Hub");
        var leader=service.partyLeader(player.getUniqueId());var guild=service.guildId(player.getUniqueId());
        List<UUID> teleportRequests=service.pendingTeleportRequests(player.getUniqueId());
        if(leader!=null)inventory.setItem(4,button(
                service.partyChatEnabled(player.getUniqueId())?Material.LIME_DYE:Material.PAPER,
                legacy(service.partyChatEnabled(player.getUniqueId())?NamedTextColor.GREEN:NamedTextColor.AQUA, "")
                        +"Party Chat: "+(service.partyChatEnabled(player.getUniqueId())?"ON":"OFF"),
                "Toggle private messages for your current party only."));
        inventory.setItem(6,button(Material.BARRIER,legacy(NamedTextColor.RED, "")+"Block Online Player",
                "Prevent friend requests, mail, teleport and new party/guild invites.",
                "Shared party/guild membership is not automatically removed."));
        inventory.setItem(7,button(Material.SHIELD,legacy(NamedTextColor.YELLOW, "")+"Manage Blocks",
                "Review and unblock players you have blocked."));
        inventory.setItem(9,button(Material.ENDER_PEARL,legacy(NamedTextColor.GREEN, "")+"Request Teleport","Choose an online player and request permission to teleport to them."));
        if(!teleportRequests.isEmpty()){
            String firstName=Bukkit.getOfflinePlayer(teleportRequests.get(0)).getName();
            inventory.setItem(11,button(Material.LIME_DYE,legacy(NamedTextColor.GREEN, "")+"Accept Teleport Request",
                    "From: "+(firstName==null?teleportRequests.get(0):firstName),
                    "Pending requests: "+teleportRequests.size(),
                    "Accepts the oldest unexpired request."));
            inventory.setItem(13,button(Material.RED_DYE,legacy(NamedTextColor.RED, "")+"Decline Teleport Request",
                    "From: "+(firstName==null?teleportRequests.get(0):firstName),
                    "Declines the oldest unexpired request."));
        }
        inventory.setItem(10,button(Material.PLAYER_HEAD,legacy(NamedTextColor.AQUA, "")+"Friends • "+service.friends(player.getUniqueId()).size(),
                "Pending requests: "+service.pendingFriendRequests(player.getUniqueId()).size(),
                "Click to accept the first request or browse online players."));
        if(leader!=null&&leader.equals(player.getUniqueId()))
            inventory.setItem(2,button(Material.GOLDEN_HELMET,legacy(NamedTextColor.GOLD, "")+"Transfer Party Leadership",
                    "Choose an online party member to become the new owner.",
                    "You will become an Officer."));
        if(leader!=null&&leader.equals(player.getUniqueId()))
            inventory.setItem(5,button(Material.GOLDEN_HELMET,legacy(NamedTextColor.GOLD, "")+"Manage Party Ranks",
                    "Choose an online party member to promote/demote as Officer."));
        inventory.setItem(12,button(Material.SHIELD,legacy(NamedTextColor.GREEN, "")+"Party",
                leader==null?"Not in a party":"Party leader: "+Bukkit.getOfflinePlayer(leader).getName(),
                "Members: "+service.partySize(player.getUniqueId()),
                "Pending invites: "+service.pendingPartyInvites(player.getUniqueId()).size(),
                "Click to create/leave; use the player list to invite."));
        var guildInfo=service.guildInfo(player.getUniqueId());
        inventory.setItem(0,button(Material.CHEST,
                legacy(NamedTextColor.GOLD, "")+"Groups & Territory",
                "Open guild storage, faction membership and territory controls."));
        if(guildInfo!=null&&"owner".equals(guildInfo.role()))inventory.setItem(1,button(
                Material.GOLDEN_HELMET,legacy(NamedTextColor.GOLD, "")+"Transfer Guild Leadership",
                "Choose an online guild member to become the new owner.",
                "You will become an Officer."));
        if(guildInfo!=null)inventory.setItem(3,button(
                service.guildChatEnabled(player.getUniqueId())?Material.LIME_DYE:Material.WRITABLE_BOOK,
                legacy(service.guildChatEnabled(player.getUniqueId())?NamedTextColor.GREEN:NamedTextColor.GOLD, "")
                        +"Guild Chat: "+(service.guildChatEnabled(player.getUniqueId())?"ON":"OFF"),
                "Toggle private messages for your current guild only."));
        inventory.setItem(14,button(Material.WHITE_BANNER,legacy(NamedTextColor.GOLD, "")+"Guild",
                guildInfo==null?"Not in a guild":"Guild: "+guildInfo.name()+" • Level "+guildInfo.level(),
                guildInfo==null?"Pending invites: "+service.pendingGuildInvites(player.getUniqueId()).size():
                        "Rank: "+guildInfo.role()+" • Guild XP: "+guildInfo.xp()+"/"+guildInfo.nextLevelXp(),
                "Click to create, join or leave a guild."));
        if(guildInfo!=null&&"owner".equals(guildInfo.role()))inventory.setItem(23,button(Material.GOLDEN_HELMET,legacy(NamedTextColor.GOLD, "")+"Manage Guild Ranks","Choose an online guild member to promote/demote as Officer."));
        if(guildInfo!=null)inventory.setItem(8,button(Material.GOLD_INGOT,legacy(NamedTextColor.GOLD, "")+"Guild Bank","Shared guild treasury.",
                "Deposit funds as any guild member.",
                "Withdraw funds as owner or officer."));
        int unread=(int)service.inbox(player.getUniqueId()).stream().filter(m->!m.read()).count();
        inventory.setItem(16,button(Material.WRITABLE_BOOK,legacy(NamedTextColor.YELLOW, "")+"Mailbox • "+unread+" unread",
                "Open your private mailbox."));
        if(guildInfo!=null)inventory.setItem(17,button(Material.NETHER_STAR,legacy(NamedTextColor.GOLD, "")+"Guild Challenges","Shared daily and weekly goals. All members contribute and receive Guild XP on completion."));
        inventory.setItem(19,button(Material.SUNFLOWER,legacy(NamedTextColor.GREEN, "")+"Find Friends","Send a request to an online player."));
        inventory.setItem(20,button(Material.IRON_SWORD,legacy(NamedTextColor.GREEN, "")+"Invite to Party","Invite an online player (party leader or officer)."));
        if(guildInfo!=null&&com.platinum.core.community.GuildRoleRules.canInvite(guildInfo.role()))
            inventory.setItem(21,button(Material.GOLDEN_HELMET,legacy(NamedTextColor.GREEN, "")+"Invite to Guild","Invite an online player (guild owner or officer)."));
        inventory.setItem(22,button(Material.WRITABLE_BOOK,legacy(NamedTextColor.YELLOW, "")+"Send Mail","Choose an online player, then type a short message in chat."));
        if(plugin.getConfig().getBoolean("core.community.reports.enabled",true))inventory.setItem(24,button(Material.PAPER,legacy(NamedTextColor.RED, "")+"Report a Player","Choose a player and submit a private report for staff review."));
        if(canReviewReports(player))inventory.setItem(25,button(Material.WRITABLE_BOOK,legacy(NamedTextColor.DARK_RED, "")+"Moderator • Review Reports","Private report inbox. This does not grant admin or developer access."));
        if(canUseModerationActions(player))inventory.setItem(15,button(Material.IRON_SWORD,legacy(NamedTextColor.RED, "")+"Moderator Actions","Warn, mute, kick or temporarily ban an online player. Reasons are entered privately."));
        if(canViewModerationHistory(player))inventory.setItem(18,button(Material.IRON_INGOT,legacy(NamedTextColor.GOLD, "")+"Staff Activity History","Recent warnings, mutes, kicks, temporary bans and reversals."));
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));player.openInventory(inventory);
    }
    private void openCommunityGroups(Player player) {
        var community = plugin.getCommunityModule().service();
        var guild = community.guildInfo(player.getUniqueId());
        var factions = plugin.getCommunityModule().factions();
        var faction = factions.factionInfo(player.getUniqueId());
        var invites = factions.pendingInvites(player.getUniqueId());
        Inventory inventory = createInventory(MenuPage.COMMUNITY_GROUPS, 0,
                legacy(NamedTextColor.DARK_AQUA, "") + "Guilds, Factions & Territory", 27);
        inventory.setItem(4, button(Material.BOOK,
                legacy(NamedTextColor.GOLD, "") + "Community Groups",
                guild == null ? "Guild: not joined" : "Guild: " + guild.name() + " • Level " + guild.level(),
                faction == null ? "Faction: not joined" : "Faction: " + faction.name() + " • " + faction.role(),
                "Guilds, factions and territory use separate membership records."));
        inventory.setItem(8, button(Material.ENDER_PEARL,
                legacy(NamedTextColor.GREEN, "") + "Party Travel",
                "Party leader: invite online party members to your location.",
                "Members: accept or decline travel invitations."));
        inventory.setItem(10, button(guild == null ? Material.GRAY_STAINED_GLASS_PANE : Material.CHEST,
                legacy(guild == null ? NamedTextColor.GRAY : NamedTextColor.GOLD, "") + "Guild Storage",
                guild == null ? "Join a guild to access its shared item storage."
                        : "Shared 54-slot storage for all guild members."));
        inventory.setItem(12, button(faction == null ? Material.WHITE_BANNER : Material.SHIELD,
                legacy(NamedTextColor.AQUA, "") + (faction == null
                        ? (invites.isEmpty() ? "Create a Faction" : "Accept Faction Invite")
                        : "Faction: " + faction.name()),
                faction == null ? (invites.isEmpty() ? "Create a new faction." : "Pending invitations: " + invites.size())
                        : "Leader: " + Bukkit.getOfflinePlayer(faction.owner()).getName(),
                faction == null ? "A player can belong to one faction."
                        : "Members: " + faction.memberCount() + " • Rank: " + faction.role()));
        if (faction != null) {
            inventory.setItem(14, button(Material.MAP,
                    legacy(NamedTextColor.GREEN, "") + "Faction Territory",
                    "Claim the current unclaimed chunk for your faction.",
                    "Owner/officer can unclaim faction territory.",
                    "Uses existing property protection."));
            inventory.setItem(16, button(Material.PLAYER_HEAD,
                    legacy(NamedTextColor.YELLOW, "") + "Invite to Faction",
                    "Invite an online player who is not already in a faction.",
                    "Faction owner/officers can invite."));
            inventory.setItem(18, button(Material.BARRIER,
                    legacy(NamedTextColor.RED, "") + "Leave Faction",
                    "Leadership passes to an officer or member.",
                    "A faction with territory cannot be disbanded."));
        }
        inventory.setItem(20, button(Material.OAK_SIGN,
                legacy(NamedTextColor.GREEN, "") + "Towns & Nations",
                "Create and join towns, form nations and take part in elections."));
        inventory.setItem(24, button(Material.WHITE_BANNER,
                legacy(NamedTextColor.LIGHT_PURPLE, "") + "Diplomacy",
                "Propose alliances, declare wars and make peace for groups you lead."));
        inventory.setItem(SMALL_BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void openPartyTravel(Player player) {
        var service=plugin.getCommunityModule().service();
        UUID leader=service.partyLeader(player.getUniqueId());
        List<UUID> requests=service.pendingPartyTravelRequests(player.getUniqueId());
        Inventory inventory=createInventory(MenuPage.PARTY_TRAVEL,0,
                legacy(NamedTextColor.DARK_AQUA, "")+"Party Travel",27);
        inventory.setItem(4,button(Material.ENDER_PEARL,legacy(NamedTextColor.GOLD, "")+"Consent-based Party Travel",
                leader==null?"You are not currently in a party.":"Party leader: "+Bukkit.getOfflinePlayer(leader).getName(),
                "Each member chooses whether to travel.",
                "A five-second countdown can be cancelled by movement or damage.",
                "Combat and destination safety are checked again before arrival."));
        if(leader!=null&&leader.equals(player.getUniqueId()))
            inventory.setItem(11,button(Material.ENDER_EYE,legacy(NamedTextColor.GREEN, "")+"Invite Party Online",
                    "Send a 60-second travel invitation to each eligible online party member.",
                    "Your current safe location is the destination."));
        if(!requests.isEmpty()){
            UUID requester=requests.get(0);
            String name=Bukkit.getOfflinePlayer(requester).getName();
            inventory.setItem(20,button(Material.LIME_DYE,legacy(NamedTextColor.GREEN, "")+"Accept Party Travel",
                    "From: "+(name==null?requester:name),
                    "Pending invitations: "+requests.size(),
                    "Starts the shared five-second teleport countdown."));
            inventory.setItem(21,button(Material.RED_DYE,legacy(NamedTextColor.RED, "")+"Decline Invitation",
                    "From: "+(name==null?requester:name),
                    "Declines the oldest valid invitation."));
        }
        inventory.setItem(24,button(Material.SUNFLOWER,legacy(NamedTextColor.YELLOW, "")+"Refresh"));
        inventory.setItem(SMALL_BOTTOM_BACK_SLOT,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));
        player.openInventory(inventory);
    }

    private void handlePartyTravelClick(Player player,int slot) {
        var service=plugin.getCommunityModule().service();
        if(slot==SMALL_BOTTOM_BACK_SLOT){openCommunityGroups(player);return;}
        if(slot==11){
            int sent=service.requestPartyTravel(player);
            if(sent==0)player.sendMessage(legacy(NamedTextColor.RED, "")+"No invitations were sent. Check party leadership, feature settings, combat status and online members.");
            openPartyTravel(player);return;
        }
        if(slot==20||slot==21){
            List<UUID> requests=service.pendingPartyTravelRequests(player.getUniqueId());
            if(requests.isEmpty()){player.sendMessage(legacy(NamedTextColor.GRAY, "")+"No party travel invitations are waiting.");}
            else {
                UUID leader=requests.get(0);
                boolean changed=slot==20?service.acceptPartyTravel(player,leader):service.declinePartyTravel(player,leader);
                player.sendMessage(changed?legacy(NamedTextColor.GREEN, "")+(slot==20?"Party travel accepted. Stay still during the countdown.":"Invitation declined.")
                        :legacy(NamedTextColor.RED, "")+"That invitation expired or is no longer valid.");
                if(slot==20&&changed)return; // Do not reopen an inventory: the shared countdown treats that as an interruption.
            }
            openPartyTravel(player);return;
        }
        if(slot==24)openPartyTravel(player);
    }

    private void handleCommunityGroupsClick(Player player, int slot) {
        if (slot == SMALL_BOTTOM_BACK_SLOT) { openCommunity(player); return; }
        if (slot == 20) { openTownNationHub(player); return; }
        if (slot == 24) { openDiplomacyHub(player); return; }
        if (slot == 10) {
            if (plugin.getCommunityModule().service().guildInfo(player.getUniqueId()) != null) openGuildStorage(player);
            else player.sendMessage(legacy(NamedTextColor.GRAY, "") + "You must join a guild first.");
            return;
        }
        var factions = plugin.getCommunityModule().factions();
        var faction = factions.factionInfo(player.getUniqueId());
        if (slot == 12) {
            if (faction != null) {
                openFactionLeaveConfirm(player);
            } else {
                var invites = factions.pendingInvites(player.getUniqueId());
                if (!invites.isEmpty()) {
                    boolean joined = factions.acceptInvite(player, invites.get(0));
                    player.sendMessage(joined ? legacy(NamedTextColor.GREEN, "") + "You joined the faction."
                            : legacy(NamedTextColor.RED, "") + "That faction invitation could not be accepted.");
                    openCommunityGroups(player);
                } else {
                    pendingFactionCreate.add(player.getUniqueId());
                    player.closeInventory();
                    player.sendMessage(legacy(NamedTextColor.YELLOW, "")
                            + "Type a faction name (1–24 characters), or type cancel.");
                }
            }
            return;
        }
        if (faction == null) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Join or create a faction first.");
            return;
        }
        if (slot == 14) {
            var property = plugin.getPropertyModule().service();
            var claim = property.current(player);
            boolean changed;
            if (claim == null) changed = property.claimFactionTerritory(player);
            else if (faction.id().equals(claim.factionId())) changed = property.unclaim(player);
            else changed = false;
            player.sendMessage(changed ? legacy(NamedTextColor.GREEN, "") + "Faction territory updated."
                    : legacy(NamedTextColor.RED, "") + "This chunk cannot be claimed or unclaimed by your faction.");
            openCommunityGroups(player);
            return;
        }
        if (slot == 16) {
            if (com.platinum.core.community.GuildRoleRules.canInvite(faction.role()))
                openCommunityPlayers(player, "faction-invite");
            else player.sendMessage(legacy(NamedTextColor.RED, "") + "Only faction owners and officers can invite members.");
            return;
        }
        if (slot == 18) openFactionLeaveConfirm(player);
    }

    private void openFactionLeaveConfirm(Player player) {
        var faction = plugin.getCommunityModule().factions().factionInfo(player.getUniqueId());
        if (faction == null) { openCommunityGroups(player); return; }
        Inventory inventory = createInventory(MenuPage.FACTION_LEAVE_CONFIRM, 0,
                legacy(NamedTextColor.RED, "") + "Leave " + faction.name() + "?", 27);
        inventory.setItem(4, button(Material.BARRIER, legacy(NamedTextColor.GOLD, "") + "Confirm leaving",
                "Leadership will pass to an officer or another member.",
                "The final member cannot leave while faction territory remains."));
        inventory.setItem(20, button(Material.RED_CONCRETE, legacy(NamedTextColor.RED, "") + "Confirm Leave"));
        inventory.setItem(24, button(Material.LIME_CONCRETE, legacy(NamedTextColor.GREEN, "") + "Cancel"));
        inventory.setItem(SMALL_BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleFactionLeaveConfirm(Player player, int slot) {
        if (slot == 20) {
            boolean left = plugin.getCommunityModule().factions().leave(player);
            player.sendMessage(left ? legacy(NamedTextColor.YELLOW, "") + "You left the faction."
                    : legacy(NamedTextColor.RED, "") + "You could not leave. Remove faction territory first if you are the final member.");
        }
        if (slot == 20 || slot == 24 || slot == SMALL_BOTTOM_BACK_SLOT) openCommunityGroups(player);
    }

    private void openTownNationHub(Player player) {
        var service = plugin.getCommunityModule().settlements();
        var town = service.townInfo(player.getUniqueId());
        var nation = service.nationInfo(player.getUniqueId());
        var townInvites = service.pendingTownInvites(player.getUniqueId());
        var nationInvites = service.pendingNationInvites(player.getUniqueId());
        long townElection = service.townElectionEndsAt(player.getUniqueId());
        long nationElection = service.nationElectionEndsAt(player.getUniqueId());
        Inventory inventory = createInventory(MenuPage.TOWN_NATION_HUB, 0,
                legacy(NamedTextColor.DARK_GREEN, "") + "Towns & Nations", 27);
        inventory.setItem(4, button(Material.MAP,
                legacy(NamedTextColor.GOLD, "") + "Settlement Overview",
                town == null ? "Town: not joined" : "Town: " + town.name() + " • " + town.role(),
                nation == null ? "Nation: not joined" : "Nation: " + nation.name() + " • " + nation.townCount() + " towns"));
        var diplomacy = plugin.getCommunityModule().diplomacy();
        if (town != null || nation != null) inventory.setItem(17, button(Material.WRITABLE_BOOK,
                legacy(NamedTextColor.AQUA, "") + "Treasury History",
                "View recent town and nation deposits/withdrawals.",
                "Includes exact payment receipt evidence where supported."));
        if (town != null) {
            var townRef = new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    com.platinum.core.community.CommunityDiplomacyService.GroupType.TOWN, town.id());
            var treasury = diplomacy.treasuryBalance(townRef);
            inventory.setItem(3, button(Material.CHEST,
                    legacy(NamedTextColor.GOLD, "") + "Town Treasury: " + (treasury == null ? "Unavailable" : treasury.toPlainString()),
                    "Click to deposit funds into your town treasury.",
                    town.mayor().equals(player.getUniqueId()) ? "Use the withdrawal control to take funds out." : "Only the mayor can withdraw funds."));
            if(town.mayor().equals(player.getUniqueId()))inventory.setItem(11,button(Material.GOLD_INGOT,
                    legacy(NamedTextColor.YELLOW, "")+"Withdraw from Town Treasury","Enter an amount in chat.","Maximum per transfer: 100,000.00."));
            if(town.mayor().equals(player.getUniqueId())){
                int tax = diplomacy.taxRateBasisPoints(townRef);
                var upkeep = diplomacy.monthlyUpkeep(townRef);
                inventory.setItem(6, button(Material.GOLD_INGOT,
                        legacy(NamedTextColor.YELLOW, "") + "Town Tax: " + (tax / 100.0) + "%",
                        "Cycle the monthly tax rate on member wallet balances.",
                        "A zero rate disables town tax."));
                inventory.setItem(8, button(Material.CLOCK,
                        legacy(NamedTextColor.YELLOW, "") + "Town Upkeep: " + upkeep.toPlainString(),
                        "Cycle the monthly amount paid from the town treasury.",
                        "A zero amount disables town upkeep.",
                        diplomacy.upkeepDelinquent(townRef) ? "Status: upkeep overdue" : "Status: up to date"));
            }
        }
        if (nation != null) {
            var nationRef = new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    com.platinum.core.community.CommunityDiplomacyService.GroupType.NATION, nation.id());
            var treasury = diplomacy.treasuryBalance(nationRef);
            inventory.setItem(5, button(Material.CHEST,
                    legacy(NamedTextColor.LIGHT_PURPLE, "") + "Nation Treasury: " + (treasury == null ? "Unavailable" : treasury.toPlainString()),
                    "Click to deposit funds into your nation treasury.",
                    nation.leader() ? "Use the withdrawal control to take funds out." : "Only the nation leader can withdraw funds."));
            if(nation.leader())inventory.setItem(13,button(Material.GOLD_INGOT,
                    legacy(NamedTextColor.LIGHT_PURPLE, "")+"Withdraw from Nation Treasury","Enter an amount in chat.","Maximum per transfer: 100,000.00."));
            if(nation.leader()){
                int tax = diplomacy.taxRateBasisPoints(nationRef);
                var upkeep = diplomacy.monthlyUpkeep(nationRef);
                inventory.setItem(0, button(Material.GOLD_INGOT,
                        legacy(NamedTextColor.LIGHT_PURPLE, "") + "Nation Tax: " + (tax / 100.0) + "%",
                        "Cycle the monthly tax rate on member wallet balances.",
                        "A zero rate disables nation tax."));
                inventory.setItem(2, button(Material.CLOCK,
                        legacy(NamedTextColor.LIGHT_PURPLE, "") + "Nation Upkeep: " + upkeep.toPlainString(),
                        "Cycle the monthly amount paid from the nation treasury.",
                        "A zero amount disables nation upkeep.",
                        diplomacy.upkeepDelinquent(nationRef) ? "Status: upkeep overdue" : "Status: up to date"));
            }
        }
        if(town!=null&&town.mayor().equals(player.getUniqueId()))inventory.setItem(7,button(Material.MAP,
                legacy(NamedTextColor.GREEN, "")+"Claim Town Territory","Claim the current unclaimed chunk for your town.","Uses the existing protected property claim system."));
        if(nation!=null&&nation.leader())inventory.setItem(1,button(Material.FILLED_MAP,
                legacy(NamedTextColor.LIGHT_PURPLE, "")+"Claim Nation Territory","Claim the current unclaimed chunk for your nation.","Uses the existing protected property claim system."));
        if(plugin.getPropertyModule().service().canSiegeCurrentTerritory(player))
            inventory.setItem(15,button(Material.IRON_SWORD,legacy(NamedTextColor.RED, "")+"Siege Enemy Territory",
                    "Start a five-minute siege or complete it when the timer ends.",
                    "Online defenders in the chunk contest the capture."));
        inventory.setItem(10, button(town == null ? Material.OAK_SIGN : Material.BARRIER,
                legacy(NamedTextColor.AQUA, "") + (town == null
                        ? (townInvites.isEmpty() ? "Create a Town" : "Accept Town Invite") : "Leave Town"),
                town == null ? (townInvites.isEmpty() ? "Start a new settlement." : "Pending invitations: " + townInvites.size())
                        : "Leadership passes to an officer or another member."));
        if (town != null && com.platinum.core.community.GuildRoleRules.canInvite(town.role()))
            inventory.setItem(12, button(Material.PLAYER_HEAD,
                    legacy(NamedTextColor.YELLOW, "") + "Invite Town Members",
                    "Invite an online player who is not already in a town."));
        inventory.setItem(14, button(Material.WRITABLE_BOOK,
                legacy(NamedTextColor.GOLD, "") + (townElection == 0L ? "Start Town Election"
                        : townElection > System.currentTimeMillis() ? "Town Election Active" : "Finalize Town Election"),
                town == null ? "Join a town first." : "Mayor elections last five minutes.",
                townElection > System.currentTimeMillis() ? "Voting closes at " + townElection : "One vote per town member."));
        if (town != null && townElection > 0L)
            inventory.setItem(16, button(Material.BOOK,
                    legacy(NamedTextColor.AQUA, "") + "Vote for Town Mayor",
                    "Choose an online town member."));
        if (town != null && (nation == null ? town.mayor().equals(player.getUniqueId())
                : town.mayor().equals(player.getUniqueId()))) {
            inventory.setItem(18, button(nation == null ? Material.BEACON : Material.BARRIER,
                    legacy(NamedTextColor.LIGHT_PURPLE, "") + (nation == null ? "Create a Nation" : "Leave Nation"),
                    nation == null ? "A town mayor can found a nation." : "Your town will leave its current nation."));
        }
        if (town != null && nation != null && nation.leader())
            inventory.setItem(20, button(Material.WHITE_BANNER,
                    legacy(NamedTextColor.YELLOW, "") + "Invite a Town to Nation",
                    "Invite the mayor of an independent town."));
        else if (town != null && town.mayor().equals(player.getUniqueId()) && !nationInvites.isEmpty())
            inventory.setItem(20, button(Material.LIME_DYE,
                    legacy(NamedTextColor.GREEN, "") + "Accept Nation Invite",
                    "Pending invitations: " + nationInvites.size()));
        if (nation != null) {
            inventory.setItem(23, button(Material.WRITABLE_BOOK,
                    legacy(NamedTextColor.GOLD, "") + (nationElection == 0L ? "Start Nation Election"
                            : nationElection > System.currentTimeMillis() ? "Nation Election Active" : "Finalize Nation Election"),
                    "Nation leadership is elected by member-town mayors."));
            if (nationElection > 0L && town != null && town.mayor().equals(player.getUniqueId()))
                inventory.setItem(24, button(Material.BOOK,
                        legacy(NamedTextColor.AQUA, "") + "Vote for Nation Leader",
                        "Choose an online mayor of a member town."));
        }
        inventory.setItem(SMALL_BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void openSettlementTreasuryHistory(Player player) {
        var settlements = plugin.getCommunityModule().settlements();
        var diplomacy = plugin.getCommunityModule().diplomacy();
        var town = settlements.townInfo(player.getUniqueId());
        var nation = settlements.nationInfo(player.getUniqueId());
        List<com.platinum.core.community.CommunityDiplomacyService.TreasuryHistoryEntry> entries = new ArrayList<>();
        if (town != null) {
            var group = new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    com.platinum.core.community.CommunityDiplomacyService.GroupType.TOWN, town.id());
            entries.addAll(diplomacy.treasuryHistory(player.getUniqueId(), group));
        }
        if (nation != null) {
            var group = new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    com.platinum.core.community.CommunityDiplomacyService.GroupType.NATION, nation.id());
            entries.addAll(diplomacy.treasuryHistory(player.getUniqueId(), group));
        }
        entries.sort(java.util.Comparator.comparingLong(
                com.platinum.core.community.CommunityDiplomacyService.TreasuryHistoryEntry::createdAt).reversed());
        Inventory inventory = createInventory(MenuPage.TREASURY_HISTORY, 0,
                legacy(NamedTextColor.DARK_GREEN, "") + "Settlement Treasury History", 36);
        inventory.setItem(4, button(Material.BOOK,
                legacy(NamedTextColor.GOLD, "") + "Recent Treasury Activity",
                "Showing up to 17 recent entries across your town and nation.",
                "A payment receipt confirms the economy transfer only."));
        int slot = 9;
        for (var entry : entries.stream().limit(17).toList()) {
            String receipt = !entry.receiptLookupSupported() ? "Receipt: unsupported"
                    : !entry.receiptLookupCompleted() ? "Receipt: lookup failed"
                    : entry.receiptFound() ? "Receipt: FOUND" : "Receipt: not found";
            String groupName = entry.group().type().name() + " " + entry.group().id().toString().substring(0, 8);
            inventory.setItem(slot++, button(Material.GOLD_NUGGET,
                    legacy(NamedTextColor.YELLOW, "") + entry.action() + " " + entry.amount().toPlainString(),
                    groupName + " • " + entry.status(),
                    receipt,
                    "Transaction: " + entry.transactionId()));
        }
        if (entries.isEmpty()) inventory.setItem(13, button(Material.PAPER,
                legacy(NamedTextColor.GRAY, "") + "No treasury activity yet",
                "Deposits and withdrawals will appear here."));
        inventory.setItem(MEDIUM_BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleTownNationHubClick(Player player, int slot) {
        var service = plugin.getCommunityModule().settlements();
        var town = service.townInfo(player.getUniqueId());
        var nation = service.nationInfo(player.getUniqueId());
        if (slot == SMALL_BOTTOM_BACK_SLOT) { openCommunityGroups(player); return; }
        if (slot == 17 && (town != null || nation != null)) { openSettlementTreasuryHistory(player); return; }
        var diplomacy = plugin.getCommunityModule().diplomacy();
        if(slot==3&&town!=null){
            var ref=new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    com.platinum.core.community.CommunityDiplomacyService.GroupType.TOWN,town.id());
            pendingSettlementTreasury.put(player.getUniqueId(),new PendingSettlementTreasury(ref,false));
            player.closeInventory();player.sendMessage(legacy(NamedTextColor.YELLOW,"")+"Enter the amount to deposit into your town treasury (max 100,000.00), or type cancel.");return;
        }
        if(slot==5&&nation!=null){
            var ref=new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    com.platinum.core.community.CommunityDiplomacyService.GroupType.NATION,nation.id());
            pendingSettlementTreasury.put(player.getUniqueId(),new PendingSettlementTreasury(ref,false));
            player.closeInventory();player.sendMessage(legacy(NamedTextColor.YELLOW,"")+"Enter the amount to deposit into your nation treasury (max 100,000.00), or type cancel.");return;
        }
        if(slot==11&&town!=null&&town.mayor().equals(player.getUniqueId())){
            var ref=new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    com.platinum.core.community.CommunityDiplomacyService.GroupType.TOWN,town.id());
            pendingSettlementTreasury.put(player.getUniqueId(),new PendingSettlementTreasury(ref,true));
            player.closeInventory();player.sendMessage(legacy(NamedTextColor.YELLOW,"")+"Enter the amount to withdraw from your town treasury (max 100,000.00), or type cancel.");return;
        }
        if(slot==13&&nation!=null&&nation.leader()){
            var ref=new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    com.platinum.core.community.CommunityDiplomacyService.GroupType.NATION,nation.id());
            pendingSettlementTreasury.put(player.getUniqueId(),new PendingSettlementTreasury(ref,true));
            player.closeInventory();player.sendMessage(legacy(NamedTextColor.YELLOW,"")+"Enter the amount to withdraw from your nation treasury (max 100,000.00), or type cancel.");return;
        }
        if(slot==7&&town!=null&&town.mayor().equals(player.getUniqueId())){
            boolean claimed=plugin.getPropertyModule().service().claimSettlementTerritory(player,false);
            player.sendMessage(claimed?legacy(NamedTextColor.GREEN,"")+"Town territory claimed.":legacy(NamedTextColor.RED,"")+"Could not claim this chunk. It may already be claimed, protected or over the territory limit.");openTownNationHub(player);return;
        }
        if(slot==1&&nation!=null&&nation.leader()){
            boolean claimed=plugin.getPropertyModule().service().claimSettlementTerritory(player,true);
            player.sendMessage(claimed?legacy(NamedTextColor.GREEN,"")+"Nation territory claimed.":legacy(NamedTextColor.RED,"")+"Could not claim this chunk. It may already be claimed, protected or over the territory limit.");openTownNationHub(player);return;
        }
        if(slot==15){
            var result=plugin.getPropertyModule().service().siegeCurrentTerritory(player);
            switch(result.status()){
                case STARTED -> player.sendMessage(legacy(NamedTextColor.YELLOW,"")+"Siege started. Return to this chunk after five minutes to attempt capture.");
                case IN_PROGRESS -> player.sendMessage(legacy(NamedTextColor.YELLOW,"")+"Siege in progress. Capture attempt available at "+java.time.Instant.ofEpochMilli(result.endsAt())+".");
                case CONTESTED -> player.sendMessage(legacy(NamedTextColor.RED,"")+"Defenders are present. The five-minute siege timer has restarted.");
                case CAPTURED -> player.sendMessage(legacy(NamedTextColor.GREEN,"")+"Territory captured for your group.");
                case NOT_AT_WAR -> player.sendMessage(legacy(NamedTextColor.RED,"")+"Your group must be formally at war with this territory's group.");
                case INVALID -> player.sendMessage(legacy(NamedTextColor.RED,"")+"This territory cannot be sieged right now.");
            }
            openTownNationHub(player);return;
        }
        if (town != null && town.mayor().equals(player.getUniqueId()) && (slot == 6 || slot == 8)) {
            var townRef = new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    com.platinum.core.community.CommunityDiplomacyService.GroupType.TOWN, town.id());
            boolean changed;
            if (slot == 6) {
                int[] rates = {0, 200, 500, 1000, 2000};
                int current = diplomacy.taxRateBasisPoints(townRef), next = rates[0];
                for (int i = 0; i < rates.length; i++) if (rates[i] == current) next = rates[(i + 1) % rates.length];
                changed = diplomacy.setTaxRate(player, townRef, next);
            } else {
                java.math.BigDecimal[] values = {new java.math.BigDecimal("0.00"), new java.math.BigDecimal("10.00"),
                        new java.math.BigDecimal("25.00"), new java.math.BigDecimal("50.00"), new java.math.BigDecimal("100.00")};
                java.math.BigDecimal current = diplomacy.monthlyUpkeep(townRef), next = values[0];
                for (int i = 0; i < values.length; i++) if (values[i].compareTo(current) == 0) next = values[(i + 1) % values.length];
                changed = diplomacy.setMonthlyUpkeep(player, townRef, next);
            }
            player.sendMessage(changed ? legacy(NamedTextColor.GREEN, "") + "Town economy policy updated."
                    : legacy(NamedTextColor.RED, "") + "Town economy policy could not be saved.");
            openTownNationHub(player);return;
        }
        if (nation != null && nation.leader() && (slot == 0 || slot == 2)) {
            var nationRef = new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    com.platinum.core.community.CommunityDiplomacyService.GroupType.NATION, nation.id());
            boolean changed;
            if (slot == 0) {
                int[] rates = {0, 200, 500, 1000, 2000};
                int current = diplomacy.taxRateBasisPoints(nationRef), next = rates[0];
                for (int i = 0; i < rates.length; i++) if (rates[i] == current) next = rates[(i + 1) % rates.length];
                changed = diplomacy.setTaxRate(player, nationRef, next);
            } else {
                java.math.BigDecimal[] values = {new java.math.BigDecimal("0.00"), new java.math.BigDecimal("10.00"),
                        new java.math.BigDecimal("25.00"), new java.math.BigDecimal("50.00"), new java.math.BigDecimal("100.00")};
                java.math.BigDecimal current = diplomacy.monthlyUpkeep(nationRef), next = values[0];
                for (int i = 0; i < values.length; i++) if (values[i].compareTo(current) == 0) next = values[(i + 1) % values.length];
                changed = diplomacy.setMonthlyUpkeep(player, nationRef, next);
            }
            player.sendMessage(changed ? legacy(NamedTextColor.GREEN, "") + "Nation economy policy updated."
                    : legacy(NamedTextColor.RED, "") + "Nation economy policy could not be saved.");
            openTownNationHub(player);return;
        }
        if (slot == 10) {
            if (town != null) openSettlementLeaveConfirm(player, "town");
            else {
                var invites = service.pendingTownInvites(player.getUniqueId());
                if (!invites.isEmpty()) {
                    boolean joined = service.acceptTownInvite(player, invites.get(0));
                    player.sendMessage(joined ? legacy(NamedTextColor.GREEN, "") + "You joined the town."
                            : legacy(NamedTextColor.RED, "") + "Town invitation could not be accepted.");
                    openTownNationHub(player);
                } else {
                    pendingSettlementName.put(player.getUniqueId(), "town");
                    player.closeInventory();
                    player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "Type a town name (1–24 characters), or type cancel.");
                }
            }
            return;
        }
        if (slot == 12 && town != null) { openCommunityPlayers(player, "town-invite"); return; }
        if (slot == 14 && town != null) {
            long ends = service.townElectionEndsAt(player.getUniqueId());
            boolean changed = ends == 0L ? service.startTownElection(player)
                    : ends <= System.currentTimeMillis() && service.finalizeTownElection(player);
            player.sendMessage(changed ? legacy(NamedTextColor.GREEN, "") + "Town election state updated."
                    : legacy(NamedTextColor.YELLOW, "") + "Only the mayor can start an election; finalization is available after voting closes.");
            openTownNationHub(player);return;
        }
        if (slot == 16 && town != null) { openCommunityPlayers(player, "town-vote"); return; }
        if (slot == 18 && town != null && town.mayor().equals(player.getUniqueId())) {
            if (nation != null) openSettlementLeaveConfirm(player, "nation");
            else {
                pendingSettlementName.put(player.getUniqueId(), "nation");
                player.closeInventory();
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "Type a nation name (1–24 characters), or type cancel.");
            }
            return;
        }
        if (slot == 20 && town != null) {
            if (nation != null && nation.leader()) openCommunityPlayers(player, "nation-invite-town");
            else if (town.mayor().equals(player.getUniqueId())) {
                var invites = service.pendingNationInvites(player.getUniqueId());
                if (!invites.isEmpty()) {
                    boolean joined = service.acceptNationInvite(player, invites.get(0));
                    player.sendMessage(joined ? legacy(NamedTextColor.GREEN, "") + "Your town joined the nation."
                            : legacy(NamedTextColor.RED, "") + "Nation invitation could not be accepted.");
                    openTownNationHub(player);
                }
            }
            return;
        }
        if (slot == 23 && nation != null) {
            long ends = service.nationElectionEndsAt(player.getUniqueId());
            boolean changed = ends == 0L ? service.startNationElection(player)
                    : ends <= System.currentTimeMillis() && service.finalizeNationElection(player);
            player.sendMessage(changed ? legacy(NamedTextColor.GREEN, "") + "Nation election state updated."
                    : legacy(NamedTextColor.YELLOW, "") + "Only the nation leader can start an election; finalization is available after voting closes.");
            openTownNationHub(player);return;
        }
        if (slot == 24 && town != null && town.mayor().equals(player.getUniqueId()) && nation != null) {
            openCommunityPlayers(player, "nation-vote"); return;
        }
    }

    private void openSettlementLeaveConfirm(Player player, String type) {
        Inventory inventory = createInventory(MenuPage.SETTLEMENT_LEAVE_CONFIRM, 0,
                legacy(NamedTextColor.RED, "") + "Leave " + type + "?", 27, type);
        inventory.setItem(4, button(Material.BARRIER,
                legacy(NamedTextColor.GOLD, "") + "Confirm leaving",
                "Town/nation membership and leadership will be updated safely."));
        inventory.setItem(20, button(Material.RED_CONCRETE, legacy(NamedTextColor.RED, "") + "Confirm Leave"));
        inventory.setItem(24, button(Material.LIME_CONCRETE, legacy(NamedTextColor.GREEN, "") + "Cancel"));
        inventory.setItem(SMALL_BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleSettlementLeaveConfirm(Player player, String type, int slot) {
        if (slot == 20) {
            boolean left = "town".equals(type)
                    ? plugin.getCommunityModule().settlements().leaveTown(player)
                    : plugin.getCommunityModule().settlements().leaveNation(player);
            player.sendMessage(left ? legacy(NamedTextColor.YELLOW, "") + "You left the " + type + "."
                    : legacy(NamedTextColor.RED, "") + "You could not leave the " + type + ".");
        }
        if (slot == 20 || slot == 24 || slot == SMALL_BOTTOM_BACK_SLOT) openTownNationHub(player);
    }

    private void openDiplomacyHub(Player player) { openDiplomacyHub(player, 0); }

    private void openDiplomacyHub(Player player, int page) {
        var diplomacy = plugin.getCommunityModule().diplomacy();
        List<com.platinum.core.community.CommunityDiplomacyService.GroupRef> groups =
                diplomacy.ledGroups(player.getUniqueId());
        String payload = String.join(",", groups.stream().map(com.platinum.core.community.CommunityDiplomacyService.GroupRef::key).toList());
        Inventory inventory = createInventory(MenuPage.DIPLOMACY_HUB, page,
                legacy(NamedTextColor.LIGHT_PURPLE, "") + "Diplomacy • Your Groups", 54, payload);
        inventory.setItem(4, button(Material.WHITE_BANNER,
                legacy(NamedTextColor.GOLD, "") + "Choose a group you lead",
                "Diplomacy actions are only available to that group's current leader."));
        int start = Math.max(0, page) * 36;
        for (int i = start; i < groups.size() && i < start + 36; i++) {
            var group = groups.get(i);
            inventory.setItem(9 + i - start, button(Material.SHIELD,
                    legacy(NamedTextColor.AQUA, "") + diplomacy.groupName(group),
                    "Type: " + group.type(), "Open alliance and war controls."));
        }
        if (groups.isEmpty()) inventory.setItem(22, button(Material.GRAY_STAINED_GLASS_PANE,
                legacy(NamedTextColor.GRAY, "") + "No groups to manage",
                "You must lead a guild, faction, town or nation."));
        if (page > 0) inventory.setItem(45, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous"));
        if (start + 36 < groups.size()) inventory.setItem(53, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Next"));
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleDiplomacyHubClick(Player player, int page, String payload, int slot) {
        if (slot == 49) { openCommunityGroups(player); return; }
        if (slot == 45 && page > 0) { openDiplomacyHub(player, page - 1); return; }
        if (slot == 53) { openDiplomacyHub(player, page + 1); return; }
        if (slot < 9 || slot >= 45 || payload == null || payload.isBlank()) return;
        List<String> ids = List.of(payload.split(","));
        int index = page * 36 + slot - 9;
        if (index >= ids.size()) return;
        var group = parseDiplomacyGroup(ids.get(index));
        if (group == null) { openDiplomacyHub(player, page); return; }
        openDiplomacyActions(player, group);
    }

    private void openDiplomacyActions(Player player,
            com.platinum.core.community.CommunityDiplomacyService.GroupRef group) {
        var diplomacy = plugin.getCommunityModule().diplomacy();
        if (!diplomacy.ledGroups(player.getUniqueId()).contains(group)) { openDiplomacyHub(player); return; }
        Inventory inventory = createInventory(MenuPage.DIPLOMACY_ACTIONS, 0,
                legacy(NamedTextColor.LIGHT_PURPLE, "") + "Diplomacy • " + diplomacy.groupName(group),
                27, group.key());
        inventory.setItem(4, button(Material.SHIELD,
                legacy(NamedTextColor.GOLD, "") + group.type() + " • " + diplomacy.groupName(group),
                "Current group relations are shared across PlatinumBridge."));
        inventory.setItem(10, button(Material.LIME_BANNER,
                legacy(NamedTextColor.GREEN, "") + "Propose Alliance",
                "Send an alliance proposal to another group."));
        inventory.setItem(12, button(Material.IRON_SWORD,
                legacy(NamedTextColor.RED, "") + "Declare War",
                "Declare a formal war with another group."));
        inventory.setItem(14, button(Material.WHITE_BANNER,
                legacy(NamedTextColor.YELLOW, "") + "Make Peace",
                "End an active war."));
        inventory.setItem(16, button(Material.WRITABLE_BOOK,
                legacy(NamedTextColor.AQUA, "") + "Accept Alliance Proposals",
                "Review proposals sent to this group."));
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleDiplomacyActionsClick(Player player, String payload, int slot) {
        if (slot == 26) { openDiplomacyHub(player); return; }
        var source = parseDiplomacyGroup(payload);
        if (source == null) { openDiplomacyHub(player); return; }
        String action = switch (slot) {
            case 10 -> "propose";
            case 12 -> "war";
            case 14 -> "peace";
            case 16 -> "accept";
            default -> null;
        };
        if (action != null) openDiplomacyTargets(player, source, action);
    }

    private void openDiplomacyTargets(Player player,
            com.platinum.core.community.CommunityDiplomacyService.GroupRef source, String action) {
        openDiplomacyTargets(player, source, action, 0);
    }

    private void openDiplomacyTargets(Player player,
            com.platinum.core.community.CommunityDiplomacyService.GroupRef source, String action, int page) {
        var diplomacy = plugin.getCommunityModule().diplomacy();
        List<com.platinum.core.community.CommunityDiplomacyService.GroupRef> targets =
                "accept".equals(action) ? diplomacy.pendingAllianceProposals(source)
                        : diplomacy.allGroups().stream().filter(group -> !group.equals(source))
                        .filter(group -> {
                            var relation = diplomacy.relation(source, group);
                            return switch (action) {
                                case "propose", "war" -> relation != com.platinum.core.community.CommunityDiplomacyService.Relation.ALLIANCE
                                        && relation != com.platinum.core.community.CommunityDiplomacyService.Relation.WAR;
                                case "peace" -> relation == com.platinum.core.community.CommunityDiplomacyService.Relation.WAR;
                                default -> false;
                            };
                        }).toList();
        List<String> targetKeys = targets.stream()
                .map(com.platinum.core.community.CommunityDiplomacyService.GroupRef::key).toList();
        String payload = action + "|" + source.key() + "|" + String.join(",", targetKeys);
        Inventory inventory = createInventory(MenuPage.DIPLOMACY_TARGETS, page,
                legacy(NamedTextColor.LIGHT_PURPLE, "") + "Choose a Group • " + action, 54, payload);
        inventory.setItem(4, button(Material.BOOK,
                legacy(NamedTextColor.GOLD, "") + "Select target",
                "Only valid groups for this action are listed."));
        int start = Math.max(0, page) * 36;
        for (int i = start; i < targets.size() && i < start + 36; i++) {
            var target = targets.get(i);
            var relation = diplomacy.relation(source, target);
            inventory.setItem(9 + i - start, button(Material.SHIELD,
                    legacy(NamedTextColor.AQUA, "") + diplomacy.groupName(target),
                    "Type: " + target.type(), "Current relation: " + relation));
        }
        if (targets.isEmpty()) inventory.setItem(22, button(Material.GRAY_STAINED_GLASS_PANE,
                legacy(NamedTextColor.GRAY, "") + "No eligible groups",
                "There are no groups available for this action."));
        if (page > 0) inventory.setItem(45, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous"));
        if (start + 36 < targets.size()) inventory.setItem(53, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Next"));
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleDiplomacyTargetsClick(Player player, int page, String payload, int slot) {
        String[] parts = payload == null ? new String[0] : payload.split("\\|", 3);
        if (slot == 49) {
            if (parts.length >= 2) openDiplomacyActions(player, parseDiplomacyGroup(parts[1]));
            else openDiplomacyHub(player);
            return;
        }
        if (slot == 45 && page > 0 && parts.length >= 3) {
            var source = parseDiplomacyGroup(parts[1]);
            if (source != null) openDiplomacyTargets(player, source, parts[0], page - 1);
            return;
        }
        if (slot == 53 && parts.length >= 3) {
            var source = parseDiplomacyGroup(parts[1]);
            if (source != null) openDiplomacyTargets(player, source, parts[0], page + 1);
            return;
        }
        if (slot < 9 || slot >= 45 || parts.length < 3 || parts[2].isBlank()) return;
        List<String> targets = List.of(parts[2].split(","));
        int index = page * 36 + slot - 9;
        if (index >= targets.size()) return;
        var source = parseDiplomacyGroup(parts[1]);
        var target = parseDiplomacyGroup(targets.get(index));
        if (source == null || target == null) { openDiplomacyHub(player); return; }
        var service = plugin.getCommunityModule().diplomacy();
        boolean changed = switch (parts[0]) {
            case "propose" -> service.proposeAlliance(player, source, target);
            case "accept" -> service.acceptAlliance(player, source, target);
            case "war" -> service.declareWar(player, source, target);
            case "peace" -> service.makePeace(player, source, target);
            default -> false;
        };
        player.sendMessage(changed ? legacy(NamedTextColor.GREEN, "") + "Diplomacy action saved."
                : legacy(NamedTextColor.RED, "") + "That diplomacy action could not be completed.");
        openDiplomacyActions(player, source);
    }

    private static com.platinum.core.community.CommunityDiplomacyService.GroupRef parseDiplomacyGroup(String key) {
        if (key == null) return null;
        int separator = key.indexOf('_');
        if (separator <= 0 || separator == key.length() - 1) return null;
        try {
            var type = com.platinum.core.community.CommunityDiplomacyService.GroupType.valueOf(
                    key.substring(0, separator).toUpperCase(java.util.Locale.ROOT));
            return new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                    type, UUID.fromString(key.substring(separator + 1)));
        } catch (IllegalArgumentException invalid) { return null; }
    }

    private void openGuildStorage(Player player) {
        if(!moduleEnabled("community")||!plugin.getConfig().getBoolean("core.community.enabled",true)){
            unavailable(player,"Guild storage is unavailable.");return;
        }
        try {
            player.openInventory(plugin.getCommunityModule().storage().open(player));
        } catch (RuntimeException failure) {
            player.sendMessage(legacy(NamedTextColor.RED, "")
                    + "Guild storage is unavailable; no stored items were changed.");
            plugin.getLogger().warning("Guild storage could not be opened: "+failure.getMessage());
        }
    }

    private void openGuildBank(Player player) {
        if(!moduleEnabled("community")||!moduleEnabled("economy")||!moduleEnabled("marketplace")){unavailable(player,"Guild banking is unavailable.");return;}
        var community=plugin.getCommunityModule().service();
        var guild=community.guildInfo(player.getUniqueId());
        if(guild==null){openCommunity(player);return;}
        var bank=plugin.getMarketplaceModule().guildBank();
        if(!bank.journalAvailable()){unavailable(player,"Guild Bank request storage is unavailable; transfers are disabled.");return;}
        var request=bank.reconcileCurrentRequest(player.getUniqueId(),guild.id());
        if(request!=null){
            if(request.status()==com.platinum.core.community.GuildBankRequestJournal.Status.PREPARED
                    ||request.status()==com.platinum.core.community.GuildBankRequestJournal.Status.PROCESSING){
                openGuildBankConfirm(player,request);return;
            }
            openGuildBankReceipt(player,request);return;
        }
        java.math.BigDecimal balance=bank.balance(player.getUniqueId());
        Inventory inventory=createInventory(MenuPage.GUILD_BANK,0,legacy(NamedTextColor.GOLD, "")+"Guild Bank",54);
        inventory.setItem(4,button(Material.GOLD_BLOCK,legacy(NamedTextColor.GOLD, "")+guild.name()+" Treasury",
                "Available balance: "+(balance==null?"Unavailable":balance.toPlainString()+" Platinum"),
                "Your guild rank: "+guild.role(),
                "Deposits are available to all guild members.",
                "Withdrawals are restricted to owner and officers.",
                "Each transfer has a saved confirmation receipt."));
        String[] amounts={"10.00","100.00","500.00"};
        int[] depositSlots={20,22,24},withdrawSlots={29,31,33};
        for(int i=0;i<amounts.length;i++){
            String amount=amounts[i];
            inventory.setItem(depositSlots[i],button(Material.LIME_DYE,legacy(NamedTextColor.GREEN, "")+"Deposit "+amount,
                    "Prepare a transfer from your wallet to the guild treasury."));
            if(com.platinum.core.community.GuildRoleRules.canWithdraw(guild.role()))
                inventory.setItem(withdrawSlots[i],button(Material.GOLD_NUGGET,legacy(NamedTextColor.YELLOW, "")+"Withdraw "+amount,
                        "Prepare a transfer from the guild treasury to your wallet."));
        }
        inventory.setItem(49,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));
        player.openInventory(inventory);
    }

    private void openGuildBankConfirm(Player player, com.platinum.core.community.GuildBankRequestJournal.Request request) {
        boolean deposit="deposit".equals(request.action());
        boolean retry=request.status()==com.platinum.core.community.GuildBankRequestJournal.Status.PROCESSING;
        Inventory inventory=createInventory(MenuPage.GUILD_BANK_CONFIRM,0,
                legacy(NamedTextColor.GOLD, "")+"Confirm Guild Bank Transfer",27,request.requestId().toString());
        inventory.setItem(4,button(Material.GOLD_BLOCK,legacy(NamedTextColor.GOLD, "")+"Transfer details",
                (deposit?"Deposit ":"Withdraw ")+request.amount().toPlainString()+" Platinum",
                "Request: "+request.requestId(),
                "State: "+request.status(),
                retry?"The server is checking the same saved request ID.":"No money moves until you confirm."));
        inventory.setItem(20,button(Material.LIME_DYE,
                legacy(NamedTextColor.GREEN, "")+(retry?"Check / Retry Same Request":"Confirm Transfer"),
                "Uses the saved request ID; reconnects cannot create a second transfer."));
        if(!retry)inventory.setItem(22,button(Material.BARRIER,
                legacy(NamedTextColor.RED, "")+"Cancel Request","Cancel before any transfer is attempted."));
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));
        player.openInventory(inventory);
    }

    private void openGuildBankReceipt(Player player, com.platinum.core.community.GuildBankRequestJournal.Request request) {
        Inventory inventory=createInventory(MenuPage.GUILD_BANK_RECEIPT,0,
                legacy(NamedTextColor.GOLD, "")+"Guild Bank Receipt",27,request.requestId().toString());
        String status=request.status().name();
        inventory.setItem(4,button(request.status()==com.platinum.core.community.GuildBankRequestJournal.Status.COMMITTED
                        ?Material.LIME_DYE:Material.YELLOW_DYE,
                legacy(NamedTextColor.GOLD, "")+"Saved transfer receipt",
                request.action()+" • "+request.amount().toPlainString()+" Platinum",
                "Request: "+request.requestId(),
                "State: "+status,
                request.status()==com.platinum.core.community.GuildBankRequestJournal.Status.MANUAL_REVIEW
                        ?"Staff reconciliation is required. No retry or new transfer is allowed."
                        :"This receipt remains until you explicitly prepare another transfer."));
        if(request.status()!=com.platinum.core.community.GuildBankRequestJournal.Status.MANUAL_REVIEW)
            inventory.setItem(22,button(Material.WRITABLE_BOOK,
                    legacy(NamedTextColor.GREEN, "")+"New Transfer",
                    "Close this receipt and prepare a separate new transfer."));
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));
        player.openInventory(inventory);
    }

    private void handleGuildBankClick(Player player,int slot) {
        if(!moduleEnabled("community")||!moduleEnabled("economy")||!moduleEnabled("marketplace")){
            unavailable(player,"Guild banking is unavailable.");return;
        }
        if(slot==49){openCommunity(player);return;}
        int[] depositSlots={20,22,24},withdrawSlots={29,31,33};
        String[] amounts={"10.00","100.00","500.00"};
        boolean deposit=false;int index=-1;
        for(int i=0;i<depositSlots.length;i++)if(slot==depositSlots[i]){deposit=true;index=i;break;}
        if(index<0)for(int i=0;i<withdrawSlots.length;i++)if(slot==withdrawSlots[i]){index=i;break;}
        if(index<0)return;
        var community=plugin.getCommunityModule().service();
        var guild=community.guildInfo(player.getUniqueId());
        if(guild==null){player.sendMessage(legacy(NamedTextColor.RED, "")+"You must belong to a guild.");openCommunity(player);return;}
        var bank=plugin.getMarketplaceModule().guildBank();
        if(!bank.journalAvailable()){unavailable(player,"Guild Bank request storage is unavailable; no transfer was started.");return;}
        if(bank.currentRequest(player.getUniqueId(),guild.id())!=null){openGuildBank(player);return;}
        java.math.BigDecimal amount=new java.math.BigDecimal(amounts[index]);
        var request=bank.prepareRequest(player.getUniqueId(),guild.id(),deposit?"deposit":"withdraw",amount);
        if(request==null){player.sendMessage(legacy(NamedTextColor.RED, "")+"A Guild Bank request could not be prepared safely.");return;}
        openGuildBank(player);
    }

    private void handleGuildBankConfirmClick(Player player,String payload,int slot) {
        if(!moduleEnabled("community")||!moduleEnabled("economy")||!moduleEnabled("marketplace")){
            unavailable(player,"Guild banking is unavailable.");return;
        }
        if(slot==26){openCommunity(player);return;}
        if(payload==null)return;
        com.platinum.core.transaction.TransactionId requestId;
        try{requestId=com.platinum.core.transaction.TransactionId.parse(payload);}
        catch(IllegalArgumentException invalid){openCommunity(player);return;}
        var community=plugin.getCommunityModule().service();
        var guild=community.guildInfo(player.getUniqueId());
        if(guild==null){openCommunity(player);return;}
        var bank=plugin.getMarketplaceModule().guildBank();
        var request=bank.currentRequest(player.getUniqueId(),guild.id());
        if(request==null||!request.requestId().equals(requestId)){openGuildBank(player);return;}
        if(slot==22){
            if(bank.cancelRequest(player.getUniqueId(),guild.id(),requestId))
                player.sendMessage(legacy(NamedTextColor.YELLOW, "")+"Guild Bank request cancelled; no transfer was attempted.");
            openGuildBank(player);return;
        }
        if(slot!=20)return;
        var result=bank.executeRequest(player.getUniqueId(),requestId);
        if(result.successful())
            player.sendMessage(legacy(NamedTextColor.GREEN, "")+"Guild Bank transfer completed: "+request.amount().toPlainString()+" Platinum.");
        else if(result.status()==com.platinum.core.economy.EconomyTransferResult.Status.DUPLICATE_TRANSACTION)
            player.sendMessage(legacy(NamedTextColor.GREEN, "")+"This exact request was already processed. No second transfer was made.");
        else
            player.sendMessage(legacy(NamedTextColor.RED, "")+"Guild Bank transfer: "+result.message());
        openGuildBank(player);
    }

    private void handleGuildBankReceiptClick(Player player,String payload,int slot) {
        if(!moduleEnabled("community")||!moduleEnabled("economy")||!moduleEnabled("marketplace")){
            unavailable(player,"Guild banking is unavailable.");return;
        }
        if(slot==26){openCommunity(player);return;}
        if(slot!=22||payload==null)return;
        var community=plugin.getCommunityModule().service();
        var guild=community.guildInfo(player.getUniqueId());
        if(guild==null){openCommunity(player);return;}
        var bank=plugin.getMarketplaceModule().guildBank();
        com.platinum.core.transaction.TransactionId requestId;
        try{requestId=com.platinum.core.transaction.TransactionId.parse(payload);}
        catch(IllegalArgumentException invalid){openGuildBank(player);return;}
        var current=bank.currentRequest(player.getUniqueId(),guild.id());
        if(current==null||!current.requestId().equals(requestId)){openGuildBank(player);return;}
        if(bank.clearTerminalRequest(player.getUniqueId(),guild.id()))openGuildBank(player);
        else player.sendMessage(legacy(NamedTextColor.RED, "")+"This request cannot be cleared while its outcome is unresolved.");
    }

    private void openGuildChallenges(Player player){
        var service=plugin.getCommunityModule().service();var guild=service.guildInfo(player.getUniqueId());
        if(guild==null){openCommunity(player);return;}
        Inventory inventory=createInventory(MenuPage.GUILD_CHALLENGES,0,legacy(NamedTextColor.DARK_PURPLE, "")+"Guild Challenges",54);
        inventory.setItem(4,button(Material.WHITE_BANNER,legacy(NamedTextColor.GOLD, "")+guild.name()+" • Level "+guild.level(),
                "Shared Guild XP: "+guild.xp()+"/"+guild.nextLevelXp()));
        var states=service.guildChallengeStates(player);
        int[] slots={20,24};
        for(int i=0;i<states.size()&&i<slots.length;i++){
            var state=states.get(i);var challenge=state.challenge();
            inventory.setItem(slots[i],button(state.completed()?Material.LIME_DYE:Material.NETHER_STAR,
                    legacy(NamedTextColor.AQUA, "")+challenge.title(),challenge.description(),
                    "Shared progress: "+state.progress()+"/"+challenge.target(),
                    "Completion reward: "+challenge.rewardXp()+" Guild XP",
                    state.completed()?"COMPLETED":"ACTIVE"));
        }
        inventory.setItem(49,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));player.openInventory(inventory);
    }

    private void handleCommunityClick(Player player,int slot){
        var service=plugin.getCommunityModule().service();
        if(slot==26){openCommunityCategory(player);return;}
        if(slot==0){openCommunityGroups(player);return;}
        if(slot==1){var guildInfo=service.guildInfo(player.getUniqueId());if(guildInfo!=null&&"owner".equals(guildInfo.role()))openCommunityPlayers(player,"guild-transfer");return;}
        if(slot==3){service.toggleGuildChat(player);openCommunity(player);return;}
        if(slot==4){service.togglePartyChat(player);openCommunity(player);return;}
        if(slot==2){UUID partyOwner=service.partyLeader(player.getUniqueId());if(partyOwner!=null&&partyOwner.equals(player.getUniqueId()))openCommunityPlayers(player,"party-transfer");return;}
        if(slot==5){UUID partyOwner=service.partyLeader(player.getUniqueId());if(partyOwner!=null&&partyOwner.equals(player.getUniqueId()))openCommunityPlayers(player,"party-officer");return;}
        if(slot==6){openCommunityPlayers(player,"block");return;}
        if(slot==7){openCommunityPlayers(player,"unblock");return;}
        if(slot==8){if(service.guildInfo(player.getUniqueId())!=null)openGuildBank(player);return;}
        if(slot==9){openCommunityPlayers(player,"teleport");return;}
        if(slot==11||slot==13){
            var requests=service.pendingTeleportRequests(player.getUniqueId());
            if(requests.isEmpty()){player.sendMessage(legacy(NamedTextColor.GRAY, "")+"No teleport requests are waiting.");}
            else {
                UUID requester=requests.get(0);
                boolean changed=slot==11?service.acceptTeleport(player,requester):service.declineTeleport(player,requester);
                player.sendMessage(changed?legacy(NamedTextColor.GREEN, "")+(slot==11?"Teleport accepted.":"Teleport request declined."):
                        legacy(NamedTextColor.RED, "")+"That request expired or the destination is not currently safe.");
            }
            openCommunity(player);return;
        }
        if(slot==10){
            var requests=service.pendingFriendRequests(player.getUniqueId());
            if(!requests.isEmpty()){if(service.acceptFriend(player,requests.get(0)))player.sendMessage(legacy(NamedTextColor.GREEN, "")+"Friend request accepted.");openCommunity(player);}
            else openCommunityPlayers(player,"friends");
            return;
        }
        if(slot==12){var invites=service.pendingPartyInvites(player.getUniqueId());if(!invites.isEmpty()){if(service.acceptPartyInvite(player,invites.get(0)))player.sendMessage(legacy(NamedTextColor.GREEN, "")+"Joined the party.");}else if(service.partyLeader(player.getUniqueId())==null)service.createParty(player);else service.leaveParty(player);openCommunity(player);return;}
        if(slot==14){var invites=service.pendingGuildInvites(player.getUniqueId());if(!invites.isEmpty()){if(service.acceptGuildInvite(player,invites.get(0)))player.sendMessage(legacy(NamedTextColor.GREEN, "")+"Joined the guild.");}else if(service.guildId(player.getUniqueId())==null)service.createGuild(player,player.getName()+" Guild");else service.leaveGuild(player);openCommunity(player);return;}
        if(slot==16){openCommunityMail(player);return;}
        if(slot==17){openGuildChallenges(player);return;}
        if(slot==19){openCommunityPlayers(player,"friend");return;}
        if(slot==20){if(service.partyLeader(player.getUniqueId())==null)service.createParty(player);openCommunityPlayers(player,"party");return;}
        if(slot==21){if(service.guildId(player.getUniqueId())==null)service.createGuild(player,player.getName()+" Guild");else if(com.platinum.core.community.GuildRoleRules.canInvite(service.guildInfo(player.getUniqueId()).role()))openCommunityPlayers(player,"guild");return;}
        if(slot==22){openCommunityPlayers(player,"mail");return;}
        if(slot==24&&plugin.getConfig().getBoolean("core.community.reports.enabled",true)){openCommunityPlayers(player,"report");return;}
        if(slot==25&&canReviewReports(player)){openReports(player);return;}
        if(slot==18&&canViewModerationHistory(player)){openModerationHistory(player);return;}
        if(slot==15&&canUseModerationActions(player)){openCommunityPlayers(player,"moderate");return;}
        if(slot==23){if(service.guildInfo(player.getUniqueId())!=null&&"owner".equals(service.guildInfo(player.getUniqueId()).role()))openCommunityPlayers(player,"officer");return;}
    }
    private void openGuildLeadershipTransferConfirm(Player owner, UUID targetId) {
        var service = plugin.getCommunityModule().service();
        var ownerGuild = service.guildInfo(owner.getUniqueId());
        Player target = Bukkit.getPlayer(targetId);
        if (ownerGuild == null || !"owner".equals(ownerGuild.role())
                || target == null || !service.guildMembers(owner.getUniqueId()).contains(targetId)) {
            owner.sendMessage(legacy(NamedTextColor.RED, "") 
                    + "Guild leadership cannot be transferred: ownership or membership has changed.");
            openCommunity(owner);
            return;
        }
        Inventory inventory = createInventory(MenuPage.GUILD_TRANSFER_CONFIRM, 0,
                legacy(NamedTextColor.DARK_RED, "") + "Confirm Guild Transfer", 27, targetId.toString());
        inventory.setItem(4, button(Material.GOLDEN_HELMET,
                legacy(NamedTextColor.GOLD, "") + "Transfer Guild Ownership?",
                "Guild: " + ownerGuild.name(),
                "New owner: " + target.getName(),
                "You will become an Officer.",
                "All other guild ranks will stay unchanged."));
        inventory.setItem(11, button(Material.LIME_CONCRETE,
                legacy(NamedTextColor.GREEN, "") + "Confirm Transfer",
                "Make " + target.getName() + " the guild owner."));
        inventory.setItem(15, button(Material.RED_CONCRETE,
                legacy(NamedTextColor.RED, "") + "Cancel",
                "Return to the Community Hub without making changes."));
        owner.openInventory(inventory);
    }

    private void handleGuildLeadershipTransferConfirmClick(Player owner, String payload, int slot) {
        if (slot == 15 || slot == 26) {
            openCommunity(owner);
            return;
        }
        if (slot != 11 || payload == null) return;
        final UUID targetId;
        try {
            targetId = UUID.fromString(payload);
        } catch (IllegalArgumentException invalid) {
            owner.sendMessage(legacy(NamedTextColor.RED, "") + "That transfer selection is invalid.");
            openCommunity(owner);
            return;
        }
        var service = plugin.getCommunityModule().service();
        var ownerGuild = service.guildInfo(owner.getUniqueId());
        Player target = Bukkit.getPlayer(targetId);
        if (ownerGuild == null || !"owner".equals(ownerGuild.role())
                || target == null || !service.guildMembers(owner.getUniqueId()).contains(targetId)) {
            owner.sendMessage(legacy(NamedTextColor.RED, "")
                    + "Transfer cancelled: you must still own the guild and the selected player must still be a member online.");
            openCommunity(owner);
            return;
        }
        boolean transferred = service.transferGuildLeadership(owner, targetId);
        if (transferred) {
            owner.sendMessage(legacy(NamedTextColor.GREEN, "")
                    + "Guild leadership transferred to " + target.getName() + ". You are now an Officer.");
            target.sendMessage(legacy(NamedTextColor.GOLD, "")
                    + "You are now the owner of " + ownerGuild.name() + ".");
        } else {
            owner.sendMessage(legacy(NamedTextColor.RED, "")
                    + "Guild leadership could not be transferred. No change was made.");
        }
        openCommunity(owner);
    }

    private void openBlockHistory(Player player, int page) {
        if (!moduleEnabled("community")) { openCommunity(player); return; }
        var service = plugin.getCommunityModule().service();
        int total = service.blockHistoryCount(player.getUniqueId());
        int pageCount = Math.max(1, (total + 35) / 36);
        int safePage = Math.max(0, Math.min(page, pageCount - 1));
        var entries = service.blockHistory(player.getUniqueId(), safePage * 36, 36);
        Inventory inventory = createInventory(MenuPage.BLOCK_HISTORY, safePage,
                legacy(NamedTextColor.DARK_AQUA, "") + "Your Block History • " + (safePage + 1) + "/" + pageCount, 54);
        for (int index = 0; index < entries.size(); index++) {
            var entry = entries.get(index);
            inventory.setItem(9 + index, button(
                    "BLOCK".equals(entry.action()) ? Material.BARRIER : Material.SHIELD,
                    legacy("BLOCK".equals(entry.action()) ? NamedTextColor.RED : NamedTextColor.GREEN, "")
                            + entry.action() + " • " + offlineName(entry.target().toString()),
                    "Recorded: " + java.time.Instant.ofEpochMilli(entry.createdAt()),
                    "This history is visible only to your account."));
        }
        if (entries.isEmpty()) inventory.setItem(22, button(Material.BOOK,
                legacy(NamedTextColor.GRAY, "") + "No Block History Yet"));
        if (safePage > 0) inventory.setItem(48, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous Page"));
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        if (safePage + 1 < pageCount) inventory.setItem(50, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Next Page"));
        player.openInventory(inventory);
    }

    private void handleBlockHistoryClick(Player player, int page, int slot) {
        if (slot == 49) { openCommunityPlayers(player, "unblock"); return; }
        if (slot == 48) { openBlockHistory(player, page - 1); return; }
        if (slot == 50) { openBlockHistory(player, page + 1); }
    }

    private void openCommunityPlayers(Player player,String action){
        List<UUID> choices=new ArrayList<>();
        if("friends".equals(action))choices.addAll(plugin.getCommunityModule().service().friends(player.getUniqueId()));
        else if("unblock".equals(action))choices.addAll(plugin.getCommunityModule().service().blockedUsers(player.getUniqueId()));
        else if("block".equals(action)){
            var service=plugin.getCommunityModule().service();
            java.util.Set<UUID> blocked=new java.util.HashSet<>(service.blockedUsers(player.getUniqueId()));
            for(Player online:Bukkit.getOnlinePlayers())
                if(!online.getUniqueId().equals(player.getUniqueId())&&!blocked.contains(online.getUniqueId()))
                    choices.add(online.getUniqueId());
        }
        else if("untrust".equals(action))choices.addAll(plugin.getPropertyModule().service().trusted(player));
        else if("officer".equals(action)){choices.addAll(plugin.getCommunityModule().service().guildMembers(player.getUniqueId()));choices.remove(player.getUniqueId());choices.removeIf(id->Bukkit.getPlayer(id)==null);}
        else if("party-officer".equals(action)||"party-transfer".equals(action)){choices.addAll(plugin.getCommunityModule().service().partyMembers(player.getUniqueId()));choices.remove(player.getUniqueId());choices.removeIf(id->Bukkit.getPlayer(id)==null);}
        else if("guild-transfer".equals(action)){choices.addAll(plugin.getCommunityModule().service().guildMembers(player.getUniqueId()));choices.remove(player.getUniqueId());choices.removeIf(id->Bukkit.getPlayer(id)==null);}
        else if("faction-invite".equals(action)){for(Player online:Bukkit.getOnlinePlayers())
            if(!online.getUniqueId().equals(player.getUniqueId())
                    &&plugin.getCommunityModule().factions().factionInfo(online.getUniqueId())==null)choices.add(online.getUniqueId());}
        else if("town-invite".equals(action)){for(Player online:Bukkit.getOnlinePlayers())
            if(!online.getUniqueId().equals(player.getUniqueId())
                    &&plugin.getCommunityModule().settlements().townInfo(online.getUniqueId())==null)choices.add(online.getUniqueId());}
        else if("town-vote".equals(action))choices.addAll(plugin.getCommunityModule().settlements().townMembers(player.getUniqueId()));
        else if("nation-vote".equals(action))choices.addAll(plugin.getCommunityModule().settlements().nationTownMayors(player.getUniqueId()));
        else if("nation-invite-town".equals(action)){for(Player online:Bukkit.getOnlinePlayers()){
            var targetTown=plugin.getCommunityModule().settlements().townInfo(online.getUniqueId());
            if(!online.getUniqueId().equals(player.getUniqueId())&&targetTown!=null
                    &&targetTown.mayor().equals(online.getUniqueId())&&targetTown.nationId()==null)choices.add(online.getUniqueId());
        }}
        else if("visit".equals(action)){for(Player online:Bukkit.getOnlinePlayers())if(!online.getUniqueId().equals(player.getUniqueId())&&plugin.getPropertyModule().service().hasPublicHome(online.getUniqueId()))choices.add(online.getUniqueId());}
        else if("moderate".equals(action)){var service=plugin.getCommunityModule().service();for(Player online:Bukkit.getOnlinePlayers())if(service.eligibleModerationTarget(player,online))choices.add(online.getUniqueId());}
        else if("teleport".equals(action)){for(Player online:Bukkit.getOnlinePlayers())if(!online.getUniqueId().equals(player.getUniqueId()))choices.add(online.getUniqueId());}
        else{
            List<Player> online=new ArrayList<>(Bukkit.getOnlinePlayers());online.removeIf(p->p.getUniqueId().equals(player.getUniqueId()));
            online.sort(java.util.Comparator.comparing(Player::getName,String.CASE_INSENSITIVE_ORDER));
            for(Player target:online)choices.add(target.getUniqueId());
        }
        String payload=action+"|"+String.join(",",choices.stream().map(UUID::toString).toList());
        Inventory inventory=createInventory(MenuPage.COMMUNITY_PLAYERS,0,
                "block".equals(action)?legacy(NamedTextColor.RED, "")+"Block an Online Player":
                        "unblock".equals(action)?legacy(NamedTextColor.YELLOW, "")+"Blocked Players":
                        "friends".equals(action)?legacy(NamedTextColor.DARK_AQUA, "")+"Your Friends":
                        "untrust".equals(action)?legacy(NamedTextColor.DARK_AQUA, "")+"Trusted Builders":
                        "officer".equals(action)?legacy(NamedTextColor.GOLD, "")+"Guild Members • Officer Ranks":
                        "party-officer".equals(action)?legacy(NamedTextColor.GOLD, "")+"Party Members • Officer Ranks":
                        "party-transfer".equals(action)?legacy(NamedTextColor.GOLD, "")+"Choose New Party Owner":
                        "guild-transfer".equals(action)?legacy(NamedTextColor.GOLD, "")+"Choose New Guild Owner":
                        "faction-invite".equals(action)?legacy(NamedTextColor.GOLD, "")+"Invite to Faction":
                        "town-invite".equals(action)?legacy(NamedTextColor.GOLD, "")+"Invite to Town":
                        "town-vote".equals(action)?legacy(NamedTextColor.GOLD, "")+"Vote for Town Mayor":
                        "nation-vote".equals(action)?legacy(NamedTextColor.GOLD, "")+"Vote for Nation Leader":
                        "nation-invite-town".equals(action)?legacy(NamedTextColor.GOLD, "")+"Invite Town to Nation":
                        "visit".equals(action)?legacy(NamedTextColor.GREEN, "")+"Public Properties":
                        "moderate".equals(action)?legacy(NamedTextColor.DARK_RED, "")+"Choose Player to Moderate":
                        "teleport".equals(action)?legacy(NamedTextColor.GREEN, "")+"Request a Teleport":legacy(NamedTextColor.DARK_AQUA, "")+"Choose an Online Player",54,payload);
        if ("unblock".equals(action)) {
            int historyCount = plugin.getCommunityModule().service().blockHistoryCount(player.getUniqueId());
            inventory.setItem(4, button(Material.BOOK, legacy(NamedTextColor.AQUA, "") + "Block History • " + historyCount,
                    "Review your recent block and unblock actions.",
                    "History is private to your account."));
        }
        for(int i=0;i<Math.min(36,choices.size());i++){
            UUID id=choices.get(i);String name=Bukkit.getOfflinePlayer(id).getName();
            inventory.setItem(9+i,button(("block".equals(action)||"unblock".equals(action))?Material.BARRIER:
                            "friends".equals(action)?Material.PLAYER_HEAD:
                            "untrust".equals(action)?Material.BARRIER:("officer".equals(action)||"party-officer".equals(action)||"party-transfer".equals(action)||"guild-transfer".equals(action))?Material.GOLDEN_HELMET:"visit".equals(action)?Material.COMPASS:"moderate".equals(action)?Material.IRON_SWORD:"teleport".equals(action)?Material.ENDER_PEARL:Material.PLAYER_HEAD,
                    ("untrust".equals(action)?legacy(NamedTextColor.RED, ""):("officer".equals(action)||"party-officer".equals(action)||"party-transfer".equals(action)||"guild-transfer".equals(action))?legacy(NamedTextColor.GOLD, ""):"visit".equals(action)?legacy(NamedTextColor.GREEN, ""):"moderate".equals(action)?legacy(NamedTextColor.RED, ""):"teleport".equals(action)?legacy(NamedTextColor.GREEN, ""):legacy(NamedTextColor.AQUA, ""))+(name==null?id.toString():name),
                    "block".equals(action)?"Click to block this player from direct social contact.":
                            "unblock".equals(action)?"Click to remove this block.":
                            "friends".equals(action)?"Click to remove this friend.":
                            "untrust".equals(action)?"Click to revoke property build access.":"officer".equals(action)?"Promote/demote this guild member as Officer.":"party-officer".equals(action)?"Promote/demote this party member as Officer.":"party-transfer".equals(action)?"Transfer party ownership to this member; you become an Officer.":"guild-transfer".equals(action)?"Transfer guild ownership to this member; you become an Officer.":
                            "visit".equals(action)?"Teleport to their public home as a visitor (no build access).":
                            "moderate".equals(action)?"Choose a reasoned staff action for this player.":
                            "teleport".equals(action)?"Request consent to teleport to this player.":"Click to "+action+" with this player."));
        }
        if(choices.isEmpty())inventory.setItem(22,button(Material.BARRIER,legacy(NamedTextColor.GRAY, "")+
                ("unblock".equals(action)?"No Blocked Players":"block".equals(action)?"No Eligible Online Players":
                        "visit".equals(action)?"No Public Homes Available":"No Matching Players Online"),
                "There are no eligible online players for this list right now."));
        inventory.setItem(49,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));player.openInventory(inventory);
    }
    private void handleCommunityPlayersClick(Player player,String payload,int slot){
        String[] parts=payload==null?new String[0]:payload.split("\\|",2);
        if(parts.length==0)return;String action=parts[0];
        if(slot==49){if("trust".equals(action)||"untrust".equals(action)||"visit".equals(action))openProperty(player,0);else openCommunity(player);return;}
        if ("unblock".equals(action) && slot == 4) { openBlockHistory(player, 0); return; }
        int index=slot-9;if(index<0||index>=36||parts.length<2)return;
        List<UUID> choices=new ArrayList<>();
        if(!parts[1].isBlank())for(String value:parts[1].split(","))try{choices.add(UUID.fromString(value));}catch(IllegalArgumentException ignored){}
        if(index>=choices.size())return;UUID targetId=choices.get(index);
        if("unblock".equals(action)){
            boolean changed=plugin.getCommunityModule().service().unblockUser(player,targetId);
            player.sendMessage(changed?legacy(NamedTextColor.GREEN, "")+"Player unblocked.":legacy(NamedTextColor.RED, "")+"Could not remove that block.");
            openCommunityPlayers(player,"unblock");return;
        }
        if("friends".equals(action)){
            boolean removed=plugin.getCommunityModule().service().removeFriend(player,targetId);
            player.sendMessage(removed?legacy(NamedTextColor.YELLOW, "")+"Friend removed.":legacy(NamedTextColor.RED, "")+"Friend could not be removed.");
            openCommunityPlayers(player,"friends");return;
        }
        if("untrust".equals(action)){
            boolean removed=plugin.getPropertyModule().service().untrust(player,targetId);
            player.sendMessage(removed?legacy(NamedTextColor.YELLOW, "")+"Property access revoked.":legacy(NamedTextColor.RED, "")+"Could not revoke property access.");
            openProperty(player,0);return;
        }
        Player target=Bukkit.getPlayer(targetId);
        if(target==null){player.sendMessage(legacy(NamedTextColor.RED, "")+"That player is no longer online. Refresh the list and try again.");if("visit".equals(action))openProperty(player,0);else openCommunity(player);return;}
        if("moderate".equals(action)){openModerationActions(player,target);return;}
        if("guild-transfer".equals(action)){openGuildLeadershipTransferConfirm(player,targetId);return;}
        if("faction-invite".equals(action)){
            boolean invited=plugin.getCommunityModule().factions().invite(player,targetId);
            player.sendMessage(invited?legacy(NamedTextColor.GREEN, "")+"Faction invitation sent."
                    :legacy(NamedTextColor.RED, "")+"Faction invitation could not be sent.");
            openCommunityGroups(player);return;
        }
        if("town-invite".equals(action)){
            boolean invited=plugin.getCommunityModule().settlements().inviteTownMember(player,targetId);
            player.sendMessage(invited?legacy(NamedTextColor.GREEN, "")+"Town invitation sent."
                    :legacy(NamedTextColor.RED, "")+"Town invitation could not be sent.");
            openTownNationHub(player);return;
        }
        if("town-vote".equals(action)){
            boolean voted=plugin.getCommunityModule().settlements().voteTownMayor(player,targetId);
            player.sendMessage(voted?legacy(NamedTextColor.GREEN, "")+"Town vote recorded."
                    :legacy(NamedTextColor.RED, "")+"Town vote could not be recorded.");
            openTownNationHub(player);return;
        }
        if("nation-vote".equals(action)){
            var candidateTown=plugin.getCommunityModule().settlements().townInfo(targetId);
            boolean voted=candidateTown!=null&&plugin.getCommunityModule().settlements().voteNationLeader(player,candidateTown.id());
            player.sendMessage(voted?legacy(NamedTextColor.GREEN, "")+"Nation vote recorded."
                    :legacy(NamedTextColor.RED, "")+"Nation vote could not be recorded.");
            openTownNationHub(player);return;
        }
        if("nation-invite-town".equals(action)){
            var targetTown=plugin.getCommunityModule().settlements().townInfo(targetId);
            boolean invited=targetTown!=null&&plugin.getCommunityModule().settlements().inviteTownToNation(player,targetTown.id());
            player.sendMessage(invited?legacy(NamedTextColor.GREEN, "")+"Nation invitation sent to that town."
                    :legacy(NamedTextColor.RED, "")+"Nation invitation could not be sent.");
            openTownNationHub(player);return;
        }
        boolean success=switch(action){
            case "friend"->plugin.getCommunityModule().service().requestFriend(player,targetId);
            case "block"->plugin.getCommunityModule().service().blockUser(player,targetId);
            case "party"->plugin.getCommunityModule().service().inviteParty(player,targetId);
            case "guild"->plugin.getCommunityModule().service().inviteGuild(player,targetId);
            case "trust"->plugin.getPropertyModule().service().trust(player,targetId);
            case "mail"->plugin.getCommunityModule().service().beginMail(player,targetId);
            case "report"->{plugin.getCommunityModule().service().beginReport(player,targetId);yield true;}
            case "officer"->plugin.getCommunityModule().service().toggleGuildOfficer(player,targetId);
            case "party-officer"->plugin.getCommunityModule().service().togglePartyOfficer(player,targetId);
            case "party-transfer"->plugin.getCommunityModule().service().transferPartyLeadership(player,targetId);
            case "visit"->plugin.getPropertyModule().service().visitPublicProperty(player,targetId);
            case "teleport"->plugin.getCommunityModule().service().requestTeleport(player,target);
            default->false;
        };
        if("visit".equals(action)){if(success)player.closeInventory();else player.sendMessage(legacy(NamedTextColor.RED, "")+"That visit is unavailable: the home may be unsafe or you may be combat tagged.");return;}
        if("teleport".equals(action)){
            if(!success)player.sendMessage(legacy(NamedTextColor.RED, "")+"Teleport request unavailable: check combat status, cooldown and pending-request limits.");
            openCommunity(player);return;
        }
        if("block".equals(action)){
            player.sendMessage(success?legacy(NamedTextColor.GREEN, "")+"Blocked "+target.getName()+". Direct social contact is now restricted."
                    :legacy(NamedTextColor.RED, "")+"That player could not be blocked.");
            openCommunityPlayers(player,"block");return;
        }
                player.sendMessage(success?legacy(NamedTextColor.GREEN, "")+"Request saved for "+target.getName()+".":legacy(NamedTextColor.RED, "")+"That action is unavailable (check ownership, membership and limits).");
        if(success&&!action.equals("mail")&&!action.equals("report")&&!action.equals("visit")
                &&!action.equals("block")&&!action.equals("unblock"))target.sendMessage(legacy(NamedTextColor.YELLOW, "")+player.getName()+" sent you a "+(action.equals("friend")?"friend request":action.equals("party")?"party invitation":action.equals("guild")?"guild invitation":action.equals("officer")?"guild rank update":action.equals("party-officer")?"party rank update":action.equals("party-transfer")?"party leadership transfer":action.equals("guild-transfer")?"guild leadership transfer":"property access update")+".");
        if("trust".equals(action))openProperty(player,0);
        else if("block".equals(action))openCommunityPlayers(player,"block");
        else if("unblock".equals(action))openCommunityPlayers(player,"unblock");
        else openCommunity(player);
    }

    private void openCommunityMail(Player player){openCommunityMail(player,0);}
    private void openCommunityMail(Player player,int page){
        var messages=plugin.getCommunityModule().service().inbox(player.getUniqueId());
        int pageCount=com.platinum.core.community.MailboxPageRules.pageCount(messages.size());
        int safePage=com.platinum.core.community.MailboxPageRules.clampPage(page,messages.size());
        Inventory inventory=createInventory(MenuPage.COMMUNITY_MAIL,safePage,legacy(NamedTextColor.DARK_AQUA, "")+"Mailbox",54);
        for(int i=0;i<36;i++){
            int messageIndex=com.platinum.core.community.MailboxPageRules.messageIndex(safePage,i,messages.size());
            if(messageIndex<0)break;
            var mail=messages.get(messageIndex);
            String sender=mail.from();
            try { String cachedName=Bukkit.getOfflinePlayer(java.util.UUID.fromString(mail.from())).getName();if(cachedName!=null)sender=cachedName; }
            catch(IllegalArgumentException ignored) { }
            inventory.setItem(9+i,button(mail.read()?Material.BOOK:Material.WRITABLE_BOOK,
                    legacy(NamedTextColor.YELLOW, "")+mail.subject(),"From: "+sender,mail.body(),"Click to mark read."));
        }
        if(safePage>0)inventory.setItem(48,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Newer messages"));
        inventory.setItem(49,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));
        if(safePage+1<pageCount)inventory.setItem(50,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Older messages"));
        inventory.setItem(4,button(Material.PAPER,legacy(NamedTextColor.AQUA, "")+"Page "+(safePage+1)+"/"+pageCount,
                messages.size()+" messages in your mailbox."));
        player.openInventory(inventory);
    }
    private void handleCommunityMailClick(Player player,int page,int slot){
        if(slot==49){openCommunity(player);return;}
        if(slot==48){openCommunityMail(player,page-1);return;}
        if(slot==50){openCommunityMail(player,page+1);return;}
        int visibleIndex=slot-9;
        var messages=plugin.getCommunityModule().service().inbox(player.getUniqueId());
        int messageIndex=com.platinum.core.community.MailboxPageRules.messageIndex(page,visibleIndex,messages.size());
        if(messageIndex<0)return;
        String messageId=messages.get(messageIndex).id();
        plugin.getCommunityModule().service().markMailRead(player,messageId);openCommunityMail(player,page);
    }

    public void openProperty(Player player,int confirm){
        if(!moduleEnabled("properties")||!plugin.getConfig().getBoolean("core.properties.enabled",true)){unavailable(player,"Property services are unavailable.");return;}
        final com.platinum.core.property.PropertyService service;
        final com.platinum.core.property.PropertyService.Claim claim;
        try {
            service=plugin.getPropertyModule().service();
            claim=service.current(player);
        } catch (RuntimeException storageFailure) {
            player.sendMessage(legacy(NamedTextColor.RED, "")
                    +"Property data is currently unavailable. Your existing claims have been protected; please contact staff.");
            return;
        }
        if(claim!=null&&claim.unavailable()){
            player.sendMessage(legacy(NamedTextColor.RED, "")
                    +"This property's saved details are damaged. The area remains protected; please contact staff.");
            return;
        }
        Inventory inventory=createInventory(MenuPage.PROPERTY,confirm,legacy(NamedTextColor.DARK_GREEN, "")+"My Property");
        if(claim==null)inventory.setItem(4,button(Material.MAP,legacy(NamedTextColor.YELLOW, "")+"No claimed property",
                "Claim the chunk you are standing in. One claim per player by default."));
        else inventory.setItem(4,button(Material.FILLED_MAP,legacy(NamedTextColor.GREEN, "")+claim.name(),
                "Owner: "+Bukkit.getOfflinePlayer(claim.owner()).getName(),
                "Trusted builders: "+claim.members().size(),
                "Public visits: "+(service.publicVisits(claim)?"ON":"OFF"),
                "Guild property: "+(claim.guildId()==null?"No":(moduleEnabled("community")?plugin.getCommunityModule().service().guildNameById(claim.guildId()):"Linked guild")),
                "Chunk: "+claim.chunkX()+", "+claim.chunkZ()));
        inventory.setItem(11,button(Material.GRASS_BLOCK,legacy(NamedTextColor.GREEN, "")+"Claim This Chunk","Claim the 16×16 chunk you are standing in."));
        inventory.setItem(13,button(Material.RED_BED,legacy(NamedTextColor.AQUA, "")+"Set Property Home","Save your current location inside your property."));
        inventory.setItem(15,button(Material.ENDER_PEARL,legacy(NamedTextColor.AQUA, "")+"Go Home","Teleport to your saved property home."));
        inventory.setItem(17,button(Material.PLAYER_HEAD,legacy(NamedTextColor.GREEN, "")+"Trust an Online Player","Give a visitor build permissions on your property."));
        inventory.setItem(18,button(Material.BARRIER,legacy(NamedTextColor.RED, "")+"Remove Trusted Builder","Choose a current trusted builder to revoke access."));
        inventory.setItem(19,button(Material.OAK_STAIRS,legacy(NamedTextColor.GOLD, "")+"Furniture Catalogue","Place decorative furniture using matching items from your inventory."));
        if(claim!=null&&claim.owner().equals(player.getUniqueId())){
            inventory.setItem(20,button(service.publicVisits(claim)?Material.LIME_DYE:Material.GRAY_DYE,
                    legacy(NamedTextColor.AQUA, "")+"Public Visits: "+(service.publicVisits(claim)?"ON":"OFF"),
                    "Allow or prevent visitors from teleporting to your saved property home."));
        }
        inventory.setItem(21,button(Material.COMPASS,legacy(NamedTextColor.GREEN, "")+"Visit Public Properties","Browse online players who have opted in to public visits."));
        inventory.setItem(22,button(confirm==1?Material.RED_CONCRETE:Material.BARRIER,
                confirm==1?legacy(NamedTextColor.RED, "")+"Confirm Unclaim":legacy(NamedTextColor.RED, "")+"Unclaim Property",
                "This removes the claim protection; it does not delete blocks.",
                "Remove all furniture first to avoid leaving unprotected displays.",
                confirm==1?"Click again to confirm.":"Click once to review, then confirm."));
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));player.openInventory(inventory);
    }
    private void openPropertyFurniture(Player player){
        Inventory inventory=createInventory(MenuPage.PROPERTY_FURNITURE,legacy(NamedTextColor.DARK_GREEN, "")+"Property Furniture");
        inventory.setItem(10,button(Material.OAK_STAIRS,legacy(NamedTextColor.GREEN, "")+"Wooden Chair","Consumes one Oak Stairs item.","Select this, close the menu, then right-click a block inside your property."));
        inventory.setItem(12,button(Material.OAK_SLAB,legacy(NamedTextColor.GREEN, "")+"Wooden Table","Consumes one Oak Slab item.","Select this, close the menu, then right-click a block inside your property."));
        inventory.setItem(14,button(Material.LANTERN,legacy(NamedTextColor.GREEN, "")+"Lantern","Consumes one Lantern item.","Select this, close the menu, then right-click a block inside your property."));
        inventory.setItem(16,button(Material.BARRIER,legacy(NamedTextColor.RED, "")+"Remove Nearby Furniture","Sneak close to a piece of Platinum furniture and click."));
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));player.openInventory(inventory);
    }
    private void handlePropertyFurnitureClick(Player player, int slot) {
        if (slot == 26) { openProperty(player, 0); return; }
        try {
            var service = plugin.getPropertyModule().service();
            String style = switch (slot) {
                case 10 -> "chair";
                case 12 -> "table";
                case 14 -> "lamp";
                default -> null;
            };
            if (style != null) {
                Material required = switch (style) {
                    case "chair" -> Material.OAK_STAIRS;
                    case "table" -> Material.OAK_SLAB;
                    case "lamp" -> Material.LANTERN;
                    default -> throw new IllegalStateException("Unsupported furniture style.");
                };
                if (player.getInventory().first(required) < 0) {
                    player.sendMessage(legacy(NamedTextColor.YELLOW, "")
                            + "Carry at least one " + required.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ')
                            + " before selecting this furniture.");
                    openPropertyFurniture(player);
                    return;
                }
                if (service.beginFurniturePlacement(player, style)) {
                    player.closeInventory();
                    player.sendMessage(legacy(NamedTextColor.GREEN, "")
                            + "Furniture selected. Right-click an empty block inside a property where you have build permission.");
                    return;
                }
                player.sendMessage(legacy(NamedTextColor.RED, "")
                        + "Furniture selection could not start. Check that the matching item is still in your inventory.");
                openPropertyFurniture(player);
                return;
            }
            if (slot == 16) {
                if (!player.isSneaking()) {
                    player.sendMessage(legacy(NamedTextColor.YELLOW, "")
                            + "Sneak while close to furniture inside a property where you have build permission, then select Remove Nearby Furniture.");
                } else if (!service.removeNearestFurniture(player)) {
                    player.sendMessage(legacy(NamedTextColor.RED, "")
                            + "No removable Platinum furniture was found within reach, or you do not have build permission there.");
                } else {
                    player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Property furniture collected.");
                }
                openPropertyFurniture(player);
            }
        } catch (RuntimeException storageFailure) {
            player.sendMessage(legacy(NamedTextColor.RED, "")
                    + "Property data is unavailable. No furniture change was made; the area remains protected.");
            openProperty(player, 0);
        }
    }

    private void handlePropertyClick(Player player,int confirm,int slot){
        try{
            var service=plugin.getPropertyModule().service();
            if(slot==26){openWorldCategory(player);return;}
            if(slot==11){boolean ok=service.claim(player);player.sendMessage(ok?legacy(NamedTextColor.GREEN, "")+"Chunk claimed.":legacy(NamedTextColor.RED, "")+"Cannot claim this chunk (already claimed or claim limit reached).");openProperty(player,0);return;}
            if(slot==13){boolean ok=service.setHome(player);player.sendMessage(ok?legacy(NamedTextColor.GREEN, "")+"Property home saved.":legacy(NamedTextColor.RED, "")+"Stand inside your property to set its home.");openProperty(player,0);return;}
            if(slot==15){player.sendMessage(service.teleportHome(player)?legacy(NamedTextColor.GREEN, "")+"Welcome home.":legacy(NamedTextColor.RED, "")+"No safe property home is available, or you are combat tagged.");return;}
            if(slot==17){openCommunityPlayers(player,"trust");return;}
            if(slot==18){openCommunityPlayers(player,"untrust");return;}
            if(slot==19){openPropertyFurniture(player);return;}
            if(slot==20){boolean ok=service.togglePublicVisits(player);player.sendMessage(ok?legacy(NamedTextColor.GREEN, "")+"Public visit setting updated.":legacy(NamedTextColor.RED, "")+"Only the property owner can change public visits.");openProperty(player,0);return;}
            if(slot==21){openCommunityPlayers(player,"visit");return;}
            if(slot==22){
                if(confirm==0){openProperty(player,1);return;}
                boolean ok=service.unclaim(player);player.sendMessage(ok?legacy(NamedTextColor.YELLOW, "")+"Property unclaimed.":legacy(NamedTextColor.RED, "")+"Only the owner can unclaim this property.");openProperty(player,0);
            }
        }catch(RuntimeException storageFailure){
            player.sendMessage(legacy(NamedTextColor.RED, "")
                    +"Property data is unavailable. No property change was made; existing claims remain protected.");
            openProperty(player,0);
        }
    }

    public void openVillageNpc(Player player,String role){
        if(player==null||role==null)return;
        switch(role){
            case "quest_board" -> openQuestBoard(player);
            case "market" -> {if(moduleEnabled("shop")&&moduleEnabled("economy"))openShop(player);else player.sendMessage(legacy(NamedTextColor.YELLOW, "")+"The village market is not available yet.");}
            case "blacksmith" -> {if(moduleEnabled("forge"))openForge(player);else player.sendMessage(legacy(NamedTextColor.YELLOW, "")+"The blacksmith is not available yet.");}
            case "adventurers_guild" -> openCommunity(player);
            case "stable" -> openCompanions(player);
            default -> player.sendMessage(legacy(NamedTextColor.GRAY, "")+"This village character has no service assigned.");
        }
    }

    private void openDeveloperCentre(Player player){
        if(!plugin.getCapabilityService().allows(player,"developer.tools")
                && !plugin.getCapabilityService().allows(player,"admin.panel")){player.sendMessage(legacy(NamedTextColor.RED, "")+"Developer permission required.");return;}
        Inventory inventory=createInventory(MenuPage.DEVELOPER_CENTRE,legacy(NamedTextColor.DARK_PURPLE, "")+"Developer Centre");
        if(plugin.getCapabilityService().allows(player,"developer.spawn.edit")&&moduleEnabled("spawn-village")
                &&plugin.getConfig().getBoolean("core.spawn-village.enabled",true))
            inventory.setItem(10,button(Material.VILLAGER_SPAWN_EGG,legacy(NamedTextColor.LIGHT_PURPLE, "")+"Spawn Village Editor","Edit Mode, versioned blueprints, preview and safe apply."));
        if(plugin.getCapabilityService().allows(player,"admin.panel"))
            inventory.setItem(12,button(Material.COMPARATOR,legacy(NamedTextColor.GOLD, "")+"Admin & RPG Systems","Open feature and server controls."));
        if(plugin.getCapabilityService().allows(player,"developer.diagnostics"))
            inventory.setItem(14,button(Material.REDSTONE,legacy(NamedTextColor.RED, "")+"Diagnostics","Review warnings, errors and recovery status."));
        if(canReviewReports(player)&&moduleEnabled("community")
                &&plugin.getConfig().getBoolean("core.community.reports.enabled",true))
            inventory.setItem(16,button(Material.PAPER,legacy(NamedTextColor.RED, "")+"Player Reports","Review and resolve private player reports."));
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));player.openInventory(inventory);
    }
    private void handleDeveloperCentreClick(Player player,int slot){
        if(!plugin.getCapabilityService().allows(player,"developer.tools")
                && !plugin.getCapabilityService().allows(player,"admin.panel")){openDeveloperCategory(player);return;}
        if(slot==26){openDeveloperCategory(player);return;}
        if(slot==10&&moduleEnabled("spawn-village")){openSpawnVillage(player,0);return;}
        if(slot==12&&plugin.getCapabilityService().allows(player,"admin.panel")){openRpgSystems(player);return;}
        if(slot==14&&plugin.getCapabilityService().allows(player,"developer.diagnostics")){openDiagnostics(player,0,"");}
        if(slot==16&&canReviewReports(player)&&moduleEnabled("community"))openReports(player);
    }
    private boolean canReviewReports(Player player){
        return plugin.getCapabilityService().allows(player,"admin.panel")
                ||plugin.getCapabilityService().allows(player,"moderator.reports.review");
    }
    private boolean canViewModerationHistory(Player player){
        return plugin.getCapabilityService().allows(player,"admin.panel")
                ||plugin.getCapabilityService().allows(player,"moderator.reports.review")
                ||plugin.getCapabilityService().allows(player,"moderator.players.warn")
                ||plugin.getCapabilityService().allows(player,"moderator.players.mute")
                ||plugin.getCapabilityService().allows(player,"moderator.players.kick")
                ||plugin.getCapabilityService().allows(player,"moderator.players.tempban");
    }
    private boolean canUseModerationActions(Player player){
        return plugin.getCapabilityService().allows(player,"admin.panel")
                ||plugin.getCapabilityService().allows(player,"moderator.players.warn")
                ||plugin.getCapabilityService().allows(player,"moderator.players.mute")
                ||plugin.getCapabilityService().allows(player,"moderator.players.kick")
                ||plugin.getCapabilityService().allows(player,"moderator.players.tempban");
    }
    private void openModerationActions(Player moderator,Player target){
        if(!canUseModerationActions(moderator)||target==null){openCommunity(moderator);return;}
        Inventory inventory=createInventory(MenuPage.MODERATION_ACTIONS,0,legacy(NamedTextColor.DARK_RED, "")+"Moderate • "+target.getName(),54,target.getUniqueId().toString());
        if(plugin.getCapabilityService().allows(moderator,"admin.panel")||plugin.getCapabilityService().allows(moderator,"moderator.players.warn"))
            inventory.setItem(10,button(Material.PAPER,legacy(NamedTextColor.YELLOW, "")+"Warn","Record a reasoned warning. Reason is entered privately."));
        if(plugin.getCapabilityService().allows(moderator,"admin.panel")||plugin.getCapabilityService().allows(moderator,"moderator.players.mute")){
            inventory.setItem(11,button(Material.CLOCK,legacy(NamedTextColor.GOLD, "")+"Mute 10 Minutes","Chat only; enter a reason privately."));
            inventory.setItem(12,button(Material.CLOCK,legacy(NamedTextColor.GOLD, "")+"Mute 1 Hour","Chat only; enter a reason privately."));
            inventory.setItem(13,button(Material.CLOCK,legacy(NamedTextColor.GOLD, "")+"Mute 24 Hours","Chat only; enter a reason privately."));
        }
        if(plugin.getCapabilityService().allows(moderator,"admin.panel")||plugin.getCapabilityService().allows(moderator,"moderator.players.kick"))
            inventory.setItem(15,button(Material.IRON_BOOTS,legacy(NamedTextColor.RED, "")+"Kick","Remove from the server with a recorded reason."));
        if(plugin.getCapabilityService().allows(moderator,"admin.panel")||plugin.getCapabilityService().allows(moderator,"moderator.players.tempban")){
            inventory.setItem(20,button(Material.REDSTONE_BLOCK,legacy(NamedTextColor.DARK_RED, "")+"Tempban 1 Hour","Temporary server ban; enter a reason privately."));
            inventory.setItem(21,button(Material.REDSTONE_BLOCK,legacy(NamedTextColor.DARK_RED, "")+"Tempban 24 Hours","Temporary server ban; enter a reason privately."));
            inventory.setItem(22,button(Material.REDSTONE_BLOCK,legacy(NamedTextColor.DARK_RED, "")+"Tempban 7 Days","Temporary server ban; enter a reason privately."));
        }
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));moderator.openInventory(inventory);
    }
    private void handleModerationActionsClick(Player moderator,String payload,int slot){
        if(slot==26){openCommunityPlayers(moderator,"moderate");return;}
        if(payload==null)return;UUID targetId;try{targetId=UUID.fromString(payload);}catch(IllegalArgumentException invalid){openCommunity(moderator);return;}
        String action=null;long duration=0L;
        switch(slot){
            case 10->action="warn";
            case 11->{action="mute";duration=10;}
            case 12->{action="mute";duration=60;}
            case 13->{action="mute";duration=1440;}
            case 15->action="kick";
            case 20->{action="tempban";duration=1;}
            case 21->{action="tempban";duration=24;}
            case 22->{action="tempban";duration=168;}
            default->{return;}
        }
        boolean started=plugin.getCommunityModule().service().beginModeration(moderator,targetId,action,duration);
        if(!started)moderator.sendMessage(legacy(NamedTextColor.RED, "")+"This action is unavailable for that player or you lack its permission.");
    }

    private void openModerationHistory(Player player){ openModerationHistory(player,0); }

    private void openModerationHistory(Player player,int page){
        if(!canViewModerationHistory(player)||!moduleEnabled("community")){openCommunity(player);return;}
        var service=plugin.getCommunityModule().service();
        int total=service.moderationHistoryCount(player);
        int pageCount=Math.max(1,(total+35)/36);
        int safePage=Math.max(0,Math.min(page,pageCount-1));
        var entries=service.moderationHistory(player,safePage*36,36);
        Inventory inventory=createInventory(MenuPage.MODERATION_HISTORY,safePage,
                legacy(NamedTextColor.DARK_RED, "")+"Staff Activity History • "+(safePage+1)+"/"+pageCount,54);
        for(int i=0;i<entries.size();i++){
            var entry=entries.get(i);Material icon=switch(entry.action()){
                case "WARN"->Material.PAPER;case "MUTE"->Material.BARRIER;case "UNMUTE"->Material.LIME_DYE;
                case "KICK"->Material.IRON_BOOTS;case "TEMPBAN"->Material.REDSTONE_BLOCK;case "UNBAN"->Material.GREEN_DYE;default->Material.BOOK;};
            String expiry=entry.expiresAt()>0?"Expires: "+java.time.Instant.ofEpochMilli(entry.expiresAt()):"No expiry";
            inventory.setItem(9+i,button(icon,legacy(NamedTextColor.RED, "")+entry.action()+" • "+offlineName(entry.target()),
                    "Staff: "+offlineName(entry.actor()),entry.reason(),
                    "Recorded: "+java.time.Instant.ofEpochMilli(entry.createdAt()),expiry));
        }
        if(entries.isEmpty())inventory.setItem(22,button(Material.LIME_DYE,legacy(NamedTextColor.GREEN, "")+"No Moderation Actions Recorded"));
        if(safePage>0)inventory.setItem(48,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Previous Page"));
        inventory.setItem(49,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));
        if(safePage+1<pageCount)inventory.setItem(50,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Next Page"));
        player.openInventory(inventory);
    }

    private void handleModerationHistoryClick(Player player,int page,int slot){
        if(!canViewModerationHistory(player)){openCommunity(player);return;}
        if(slot==49){openCommunity(player);return;}
        if(slot==48){openModerationHistory(player,page-1);return;}
        if(slot==50){openModerationHistory(player,page+1);}
    }

    private void openReports(Player player){ openReports(player, 0); }

    private void openReports(Player player,int page){
        if(!canReviewReports(player)||!moduleEnabled("community")){openMain(player);return;}
        var reports=plugin.getCommunityModule().service().openReports();
        int pageCount=Math.max(1,(reports.size()+35)/36);
        int safePage=Math.max(0,Math.min(page,pageCount-1));
        int start=safePage*36;
        var visible=reports.subList(start,Math.min(reports.size(),start+36));
        List<String> ids=new ArrayList<>();
        for(var report:visible)ids.add(report.id());
        Inventory inventory=createInventory(MenuPage.REPORTS,safePage,
                legacy(NamedTextColor.DARK_RED, "")+"Open Player Reports • "+(safePage+1)+"/"+pageCount,
                54,String.join(",",ids));
        for(int i=0;i<visible.size();i++){
            var report=visible.get(i);
            String reporter=offlineName(report.reporter()),target=offlineName(report.target());
            inventory.setItem(9+i,button(Material.PAPER,legacy(NamedTextColor.RED, "")+target+" • "+reporter,
                    report.reason(),"Submitted: "+java.time.Instant.ofEpochMilli(report.createdAt()),
                    "Click to mark reviewed/resolved."));
        }
        if(reports.isEmpty())inventory.setItem(22,button(Material.LIME_DYE,legacy(NamedTextColor.GREEN, "")+"No Open Reports"));
        if(safePage>0)inventory.setItem(48,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Previous Page"));
        inventory.setItem(49,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));
        if(safePage+1<pageCount)inventory.setItem(50,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Next Page"));
        player.openInventory(inventory);
    }

    private String offlineName(String raw){
        try{String name=Bukkit.getOfflinePlayer(UUID.fromString(raw)).getName();return name==null?raw.substring(0,Math.min(8,raw.length())):name;}
        catch(IllegalArgumentException failure){return raw;}
    }
    private void handleReportsClick(Player player,int page,String payload,int slot){
        if(!canReviewReports(player)){openMain(player);return;}
        if(slot==49){if(plugin.getCapabilityService().allows(player,"admin.panel")||plugin.getCapabilityService().allows(player,"developer.tools"))openDeveloperCentre(player);else openCommunity(player);return;}
        if(slot==48){openReports(player,page-1);return;}
        if(slot==50){openReports(player,page+1);return;}
        int index=slot-9;if(index<0||index>=36||payload==null)return;
        List<String> ids=payload.isBlank()?List.of():List.of(payload.split(","));
        if(index>=ids.size())return;
        boolean resolved=plugin.getCommunityModule().service().resolveReport(player,ids.get(index));
        player.sendMessage(resolved?legacy(NamedTextColor.GREEN, "")+"Report marked reviewed.":legacy(NamedTextColor.RED, "")+"Report could not be resolved.");
        openReports(player,page);
    }

    private void openSpawnVillage(Player player,int confirm){
        if(!moduleEnabled("spawn-village")||!plugin.getConfig().getBoolean("core.spawn-village.enabled",true)){unavailable(player,"Spawn-village tools are disabled.");return;}
        if(!plugin.getCapabilityService().allows(player,"developer.spawn.edit")){player.sendMessage(legacy(NamedTextColor.RED, "")+"Spawn-village editing is developer-only.");return;}
        var service=plugin.getSpawnVillageModule().service();var region=service.bounds();
        Inventory inventory=createInventory(MenuPage.SPAWN_VILLAGE,confirm,legacy(NamedTextColor.DARK_GREEN, "")+"Spawn Village Builder",54);
        inventory.setItem(4,button(Material.MAP,legacy(NamedTextColor.GOLD, "")+"Blueprint v"+service.latestVersion(),
                "Region: "+service.regionSummary(),
                "Saved blocks: "+service.latestBlockCount(),
                "Unsaved edit changes: "+service.pendingChanges(player.getUniqueId()),
                "Region: "+(region==null?"NOT CONFIGURED":region.world().getName()+" ("+region.volume()+" blocks)"),
                "Saving a blueprint never changes the world.",
                "Applying is a separate, confirmed action and fills air only."));
        inventory.setItem(7,button(Material.COMPASS,legacy(NamedTextColor.GREEN, "")+"Set Server Spawn Here","Stand at the exact hub arrival point inside the configured region."));
        inventory.setItem(8,button(Material.MAP,legacy(NamedTextColor.AQUA, "")+"Save Selected Region","After selecting two corners with the wand, save the cuboid here."));
        inventory.setItem(9,button(Material.GOLDEN_HOE,legacy(NamedTextColor.LIGHT_PURPLE, "")+"Get Region Selection Wand","Left-click Corner 1, right-click Corner 2, then Save Selected Region."));
        inventory.setItem(10,button(service.isEditing(player.getUniqueId())?Material.LIME_DYE:Material.GRAY_DYE,
                legacy(NamedTextColor.YELLOW, "")+"Edit Mode: "+(service.isEditing(player.getUniqueId())?"ON":"OFF"),
                "Only developers can edit inside the configured cuboid.",
                "Save Changes or Discard before exiting."));
        inventory.setItem(11,button(Material.VILLAGER_SPAWN_EGG,legacy(NamedTextColor.GREEN, "")+"Generate Starter Village",
                "Create a blueprint with a plaza, fountain, welcome centre, market, blacksmith, adventurers' guild and stable."));
        inventory.setItem(12,button(Material.WRITABLE_BOOK,legacy(NamedTextColor.GREEN, "")+"Save Changes","Capture the configured region as a new version."));
        inventory.setItem(13,button(Material.SPYGLASS,legacy(NamedTextColor.AQUA, "")+"Preview Blueprint","Show a particle preview (up to 512 markers)."));
        inventory.setItem(14,button(confirm==1?Material.RED_CONCRETE:Material.COMMAND_BLOCK,
                confirm==1?legacy(NamedTextColor.RED, "")+"CONFIRM APPLY":legacy(NamedTextColor.GOLD, "")+"Apply Saved Blueprint",
                "Separate from Save Changes.",
                "Only fills air; occupied blocks and player builds are skipped.",
                confirm==1?"Click again to apply this version.":"Click once to review, then confirm."));
        inventory.setItem(15,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Undo Last Edit"));
        inventory.setItem(16,button(Material.SPECTRAL_ARROW,legacy(NamedTextColor.YELLOW, "")+"Redo Last Edit"));
        inventory.setItem(17,button(Material.BARRIER,legacy(NamedTextColor.RED, "")+"Discard Edit Session","Reverse edits made since the last Save Changes."));
        inventory.setItem(18,button(Material.VILLAGER_SPAWN_EGG,legacy(NamedTextColor.GOLD, "")+"Place Village NPCs","Place the quest guide, market trader, blacksmith, guild guide and stable keeper."));
        inventory.setItem(19,button(Material.CHEST,legacy(NamedTextColor.AQUA, "")+"Backup Blueprint","Copy the current blueprint file to a backup."));
        inventory.setItem(20,button(Material.ENDER_CHEST,legacy(NamedTextColor.AQUA, "")+"Restore Blueprint Backup","Restore the saved blueprint file; world blocks are untouched."));
        inventory.setItem(21,button(Material.CLOCK,legacy(NamedTextColor.AQUA, "")+"Restore Previous Version","Select the previous saved version; preview and apply it separately."));
        inventory.setItem(26,button(Material.ARROW,legacy(NamedTextColor.YELLOW, "")+"Back"));player.openInventory(inventory);
    }
    private void handleSpawnVillageClick(Player player,int confirm,int slot){
        if(!moduleEnabled("spawn-village")||!plugin.getConfig().getBoolean("core.spawn-village.enabled",true)){openDeveloperCentre(player);return;}
        if(!plugin.getCapabilityService().allows(player,"developer.spawn.edit")){openDeveloperCentre(player);return;}
        var service=plugin.getSpawnVillageModule().service();
        if(slot==26){openDeveloperCentre(player);return;}
        com.platinum.core.spawn.SpawnVillageService.Result result=null;
        if(slot==7)result=service.setServerSpawn(player);
        else if(slot==8)result=service.saveRegionSelection(player);
        else if(slot==9)result=service.giveRegionWand(player);
        else if(slot==10)result=service.toggleEdit(player);
        else if(slot==11)result=service.generateStarterBlueprint(player);
        else if(slot==12)result=service.saveChanges(player);
        else if(slot==13)result=service.preview(player);
        else if(slot==14){if(confirm==0){openSpawnVillage(player,1);return;}result=service.applyLatest(player);}
        else if(slot==15)result=service.undo(player);
        else if(slot==16)result=service.redo(player);
        else if(slot==17)result=service.discard(player);
        else if(slot==18)result=service.spawnVillageNpcs(player);
        else if(slot==19)result=service.backup(player);
        else if(slot==20)result=service.restoreBackup(player);
        else if(slot==21)result=service.restorePreviousVersion(player);
        if(result!=null)player.sendMessage((result.success()?legacy(NamedTextColor.GREEN, ""):legacy(NamedTextColor.RED, ""))+result.message());
        openSpawnVillage(player,0);
    }

    private static final String[] RPG_SETTING_PATHS = {
            "core.movement.freerunning.enabled", "core.movement.mountaineering.enabled",
            "core.movement.traversal.enabled", "core.movement.aquatic.enabled", "core.flight.enabled",
            "core.mobs.enabled", "core.mobs.movement.enabled", "core.hud.nameplates.mobs",
            "core.hud.boss-bars.arbitration", "core.movement.enabled",
            "core.movement.freerunning.double-jump", "core.movement.freerunning.combat-roll",
            "core.movement.freerunning.sliding", "core.movement.freerunning.air-dash",
            "core.movement.freerunning.wall-jumping"
    };
    private static final String[] RPG_SETTING_LABELS = {
            "Freerunning", "Mountaineering", "Advanced Traversal", "Aquatic Movement", "Aerial & Flight",
            "Mob Profiles", "Mob Special AI", "Mob Nameplates", "Boss Bar Arbitration", "All Player Movement",
            "Double Jump", "Combat Roll", "Floor Slide", "Air Dash", "Wall Jump"
    };
    private static final int[] RPG_SETTING_SLOTS = {
            10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24
    };
    private static final String[] RPG_SURVIVAL_PATHS = {
            "core.survival.features.thirst", "core.survival.features.stamina",
            "core.survival.features.temperature", "core.survival.features.injuries",
            "core.survival.features.food-illness", "core.survival.features.world-events",
            "core.survival.events.blood-moon-enabled", "core.survival.events.acid-rain-enabled",
            "core.survival.medical-recipes.enabled", "core.survival.event-director.enabled"
    };
    private static final String[] RPG_SURVIVAL_LABELS = {
            "Thirst & Hydration", "Stamina", "Body Temperature", "Injuries & Treatment",
            "Food Illness", "World Events", "Blood Moon", "Acid Rain", "Medical Crafting Recipes",
            "Event Director (staff)"
    };
    private static final int[] RPG_SURVIVAL_SLOTS = {10, 11, 12, 13, 14, 15, 16, 17, 18, 19};
    private static final String[] RPG_MOB_PATHS = {
            "core.mobs.enabled", "core.mobs.ranks.hardened", "core.mobs.ranks.veteran",
            "core.mobs.ranks.elite", "core.mobs.ranks.champion", "core.mobs.rank-scaling.enabled",
            "core.mobs.level-scaling.enabled", "core.mobs.movement.enabled"
    };
    private static final String[] RPG_MOB_LABELS = {
            "Mob Profiles", "Hardened Rank", "Veteran Rank", "Elite Rank", "Champion Rank",
            "Rank Stat Scaling", "Level Scaling", "Special Mob Movement"
    };
    private static final int[] RPG_MOB_SLOTS = {10, 11, 12, 13, 14, 15, 16, 17};
    private static final String[] RPG_ADVANCED_PATHS = {
            "core.mobs.movement.ground-hunter", "core.mobs.movement.agile-skirmisher",
            "core.mobs.movement.climbing", "core.mobs.movement.aerial-hunter",
            "core.mobs.movement.aquatic-hunter", "core.mobs.movement.crawler",
            "core.mobs.movement.ceiling-traversal",
            "core.flight.enabled", "core.flight.elytra.enhanced-control",
            "core.flight.elytra.dive-and-pull-up", "core.flight.elytra.braking",
            "core.flight.elytra.emergency-landing", "core.flight.gliders.parachutes",
            "core.flight.gliders.hang-gliders",
            "core.movement.freerunning.wall-running"
    };
    private static final String[] RPG_ADVANCED_LABELS = {
            "Ground Hunter AI", "Agile Skirmisher AI", "Climbing AI", "Aerial Hunter AI",
            "Aquatic Hunter AI", "Crawler AI", "Ceiling Traversal AI",
            "Aerial System", "Enhanced Elytra", "Dive & Pull-up", "Elytra Braking",
            "Emergency Landing", "Parachutes", "Hang Gliders", "Wall Running"
    };
    private static final int[] RPG_ADVANCED_SLOTS = {
            9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23
    };
    private static final String[] RPG_WORLD_PATHS = {
            "core.flight.gliders.launch-boosts", "core.flight.gliders.air-dash",
            "core.flight.weather.wind", "core.flight.weather.thermals",
            "core.flight.weather.storm-effects", "core.mobs.scaling.by-world",
            "core.mobs.scaling.by-biome", "core.mobs.scaling.by-depth",
            "core.mobs.scaling.by-distance", "core.mobs.scaling.by-events",
            "core.mobs.scaling.by-player-progression"
    };
    private static final String[] RPG_WORLD_LABELS = {
            "Glider Launch Boosts", "Aerial Dash", "Wind Effects", "Thermal Currents",
            "Storm Effects", "Scale by World", "Scale by Biome", "Scale by Depth",
            "Scale by Distance", "Scale by Events", "Scale by Player Progression"
    };
    private static final int[] RPG_WORLD_SLOTS = {
            11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21
    };

    private void openRpgSystems(Player player) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) return;
        Inventory inventory = createInventory(MenuPage.RPG_SYSTEMS, legacy(NamedTextColor.DARK_RED, "") + "Admin & Developer Systems");
        for (int i = 0; i < RPG_SETTING_PATHS.length; i++) {
            String path = RPG_SETTING_PATHS[i];
            boolean active = plugin.getConfig().getBoolean(path, false);
            inventory.setItem(RPG_SETTING_SLOTS[i], button(active ? Material.LIME_DYE : Material.GRAY_DYE,
                    legacy(NamedTextColor.YELLOW, "") + RPG_SETTING_LABELS[i] + ": "
                            + (active ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                    "Config gate: " + path, "Click to toggle and save.",
                    "Only implemented mechanics respond to these switches."));
        }
        inventory.setItem(7, button(Material.SHIELD, legacy(NamedTextColor.GOLD, "") + "Combat, Equipment & Professions",
                "Configure combat tags, boss encounters, gathering and profession progression."));
        inventory.setItem(8, button(Material.CAMPFIRE, legacy(NamedTextColor.GREEN, "") + "Survival & Environment",
                "Configure thirst, stamina, temperature, injuries and world events."));
        inventory.setItem(9, button(Material.HEART_OF_THE_SEA, legacy(NamedTextColor.AQUA, "") + "Health & Combat Feedback",
                "Configure player/mob HP displays and ability notices."));
        if (plugin.getCapabilityService().allows(player, "developer.spawn.edit") && moduleEnabled("spawn-village")) inventory.setItem(6, button(Material.VILLAGER_SPAWN_EGG, legacy(NamedTextColor.LIGHT_PURPLE, "") + "Spawn Village Developer Centre",
                "Edit the configured spawn village and manage versioned blueprints."));
        inventory.setItem(25, button(Material.ZOMBIE_HEAD, legacy(NamedTextColor.GOLD, "") + "Mob Difficulty & AI",
                "Configure mob ranks, levels and special behaviours."));
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleRpgSystemsClick(Player player, int slot) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) { openMain(player); return; }
        if (slot == 26) { openDeveloperCentre(player); return; }
        if (slot == 25) { openRpgMobSettings(player); return; }
        if (slot == 7) { openRpgCombatSettings(player); return; }
        if (slot == 9) { openRpgHudSettings(player); return; }
        if (slot == 8) { openRpgSurvivalSettings(player); return; }
        for (int i = 0; i < RPG_SETTING_SLOTS.length; i++) {
            if (RPG_SETTING_SLOTS[i] != slot) continue;
            String path = RPG_SETTING_PATHS[i];
            boolean previous = plugin.getConfig().getBoolean(path, false);
            if (!saveConfigChange(player, path,
                    () -> plugin.getConfig().set(path, !previous),
                    () -> plugin.getConfig().set(path, previous))) {
                openRpgSystems(player);
                return;
            }
            refreshMobNameplates();
            openRpgSystems(player);
            return;
        }
    }

    private static final String[] RPG_COMBAT_PATHS = {
            "core.combat.safe-zones.enabled",
            "core.combat.boss-phases.enabled",
            "core.combat.elemental-affinities.enabled",
            "core.equipment.armor-set-bonuses.enabled",
            "core.gathering.safe-vein-mining.enabled",
            "core.gathering.tree-felling.enabled",
            "core.professions.enabled",
            "core.mobs.ranks.boss"
    };
    private static final String[] RPG_COMBAT_LABELS = {
            "Safe-Zone PvP Protection", "Boss Phases & Warnings", "Elemental Damage Affinities",
            "Armour Set Bonus", "Safe Vein Mining", "Tree Felling", "Profession Progression",
            "Boss-Rank Mob Spawns"
    };
    private static final int[] RPG_COMBAT_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19};

    private void openRpgCombatSettings(Player player) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) return;
        Inventory inventory = createInventory(MenuPage.RPG_SYSTEMS_COMBAT,
                legacy(NamedTextColor.DARK_RED, "") + "Combat, Equipment & Professions");
        for (int i = 0; i < RPG_COMBAT_PATHS.length; i++) {
            String path = RPG_COMBAT_PATHS[i];
            boolean active = plugin.getConfig().getBoolean(path, false);
            inventory.setItem(RPG_COMBAT_SLOTS[i], button(active ? Material.LIME_DYE : Material.GRAY_DYE,
                    legacy(NamedTextColor.YELLOW, "") + RPG_COMBAT_LABELS[i] + ": "
                            + (active ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                    "Config gate: " + path, "Click to toggle and save.",
                    "These feature switches apply live."));
        }
        boolean pluginTeleports = plugin.getConfig().getBoolean(
                "core.combat.allow-plugin-teleports-while-tagged", false);
        inventory.setItem(20, button(pluginTeleports ? Material.LIME_DYE : Material.GRAY_DYE,
                legacy(NamedTextColor.YELLOW, "") + "Plugin Teleports While Tagged: "
                        + (pluginTeleports ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                "Allow trusted plugin teleports to bypass combat-tag restrictions."));
        String logoutPolicy = plugin.getConfig().getString("core.combat.logout-policy", "keep-tag");
        inventory.setItem(22, button("clear-tag".equalsIgnoreCase(logoutPolicy)
                        ? Material.RED_DYE : Material.YELLOW_DYE,
                legacy(NamedTextColor.YELLOW, "") + "Logout Policy: " + logoutPolicy,
                "Click to switch between keep-tag and clear-tag.",
                "keep-tag retains the remaining timer after reconnect.",
                "clear-tag removes the timer when the player disconnects."));
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleRpgCombatSettingsClick(Player player, int slot) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) { openMain(player); return; }
        if (slot == 26) { openRpgSystems(player); return; }
        if (slot == 20) {
            toggleRpgCombatSetting(player, "core.combat.allow-plugin-teleports-while-tagged", false);
            return;
        }
        if (slot == 22) {
            String path = "core.combat.logout-policy";
            String current = plugin.getConfig().getString(path, "keep-tag");
            String next = "clear-tag".equalsIgnoreCase(current) ? "keep-tag" : "clear-tag";
            if (!saveConfigChange(player, path,
                    () -> plugin.getConfig().set(path, next),
                    () -> plugin.getConfig().set(path, current))) {
                openRpgCombatSettings(player);
                return;
            }
            openRpgCombatSettings(player);
            return;
        }
        for (int i = 0; i < RPG_COMBAT_SLOTS.length; i++) {
            if (RPG_COMBAT_SLOTS[i] == slot) {
                toggleRpgCombatSetting(player, RPG_COMBAT_PATHS[i], false);
                return;
            }
        }
    }

    private void toggleRpgCombatSetting(Player player, String path, boolean fallback) {
        boolean previous = plugin.getConfig().getBoolean(path, fallback);
        if (!saveConfigChange(player, path,
                () -> plugin.getConfig().set(path, !previous),
                () -> plugin.getConfig().set(path, previous))) {
            openRpgCombatSettings(player);
            return;
        }
        openRpgCombatSettings(player);
    }

    private void openRpgSurvivalSettings(Player player) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) return;
        Inventory inventory = createInventory(MenuPage.RPG_SYSTEMS_SURVIVAL,
                legacy(NamedTextColor.DARK_GREEN, "") + "Survival & Environment Controls");
        for (int i = 0; i < RPG_SURVIVAL_PATHS.length; i++) {
            String path = RPG_SURVIVAL_PATHS[i];
            boolean fallback = path.equals("core.survival.event-director.enabled") ? false : true;
            boolean active = plugin.getConfig().getBoolean(path, fallback);
            inventory.setItem(RPG_SURVIVAL_SLOTS[i], button(active ? Material.LIME_DYE : Material.GRAY_DYE,
                    legacy(NamedTextColor.YELLOW, "") + RPG_SURVIVAL_LABELS[i] + ": "
                            + (active ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                    "Config: " + path, "Click to toggle and save.",
                    "Changes apply live; recipe changes are reconciled immediately."));
        }
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to Admin & Developer systems."));
        player.openInventory(inventory);
    }

    private void handleRpgSurvivalSettingsClick(Player player, int slot) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) { openMain(player); return; }
        if (slot == 26) { openRpgSystems(player); return; }
        for (int i = 0; i < RPG_SURVIVAL_SLOTS.length; i++) {
            if (RPG_SURVIVAL_SLOTS[i] != slot) continue;
            String path = RPG_SURVIVAL_PATHS[i];
            boolean fallback = path.equals("core.survival.event-director.enabled") ? false : true;
            boolean previous = plugin.getConfig().getBoolean(path, fallback);
            boolean next = !previous;
            if (path.equals("core.survival.event-director.enabled") && next
                    && !plugin.getConfig().getBoolean("core.survival.features.world-events", true)) {
                player.sendMessage(legacy(NamedTextColor.RED, "") + "Enable the parent World Events feature first.");
                return;
            }
            if (path.equals("core.survival.event-director.enabled") && !next
                    && plugin.getSurvivalModule() != null
                    && plugin.getSurvivalModule().eventDirector().hasNonTerminalEvents()) {
                player.sendMessage(legacy(NamedTextColor.RED, "") + "Cancel or complete all scheduled events before disabling the Event Director.");
                return;
            }
            if (path.equals("core.survival.features.world-events") && !next
                    && plugin.getSurvivalModule() != null
                    && plugin.getSurvivalModule().eventDirector().hasNonTerminalEvents()) {
                player.sendMessage(legacy(NamedTextColor.RED, "") + "Cancel or complete scheduled events before disabling World Events.");
                return;
            }
            plugin.getConfig().set(path, next);
            try {
                saveConfigOrThrow();
                if (path.equals("core.survival.features.injuries")
                        || path.equals("core.survival.medical-recipes.enabled")) {
                    if (plugin.getSurvivalModule() != null) plugin.getSurvivalModule().refreshMedicalRecipes();
                }
            } catch (RuntimeException failure) {
                plugin.getConfig().set(path, previous);
                if (path.equals("core.survival.features.injuries")
                        || path.equals("core.survival.medical-recipes.enabled")) {
                    try {
                        if (plugin.getSurvivalModule() != null) plugin.getSurvivalModule().refreshMedicalRecipes();
                    } catch (RuntimeException rollbackFailure) {
                        plugin.getLogger().warning("Could not restore medical recipe state after a settings save failure: "
                                + rollbackFailure.getMessage());
                    }
                }
                player.sendMessage(legacy(NamedTextColor.RED, "") + "The survival setting could not be saved. The previous value was restored.");
                return;
            }
            recordConfigChange(player, path);
            openRpgSurvivalSettings(player);
            return;
        }
    }

    private void openRpgHudSettings(Player player) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) return;
        Inventory inventory = createInventory(MenuPage.RPG_SYSTEMS_HUD, legacy(NamedTextColor.DARK_RED, "") + "Health & Combat Feedback");
        String[] paths = {"core.hud.health.players-below-name", "core.hud.sidebar.show-health",
                "core.hud.health.mobs", "core.hud.combat-feedback.mob-abilities",
                "core.hud.combat-feedback.movement-abilities", "core.hud.combat-feedback.traversal-state"};
        String[] labels = {"Player Health Below Name", "Player HP in Sidebar",
                "Mob HP in Nameplates", "Mob Ability Notifications",
                "Player Ability Notifications", "Climbing / Glide / Swim Status"};
        int[] slots = {10, 12, 14, 16, 20, 22};
        for (int i = 0; i < paths.length; i++) {
            boolean active = plugin.getConfig().getBoolean(paths[i], true);
            inventory.setItem(slots[i], button(active ? Material.LIME_DYE : Material.GRAY_DYE,
                    legacy(NamedTextColor.YELLOW, "") + labels[i] + ": " + (active ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                    "Config: " + paths[i], "Click to toggle and save."));
        }
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleRpgHudSettingsClick(Player player, int slot) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) { openMain(player); return; }
        if (slot == 26) { openRpgSystems(player); return; }
        String[] paths = {"core.hud.health.players-below-name", "core.hud.sidebar.show-health",
                "core.hud.health.mobs", "core.hud.combat-feedback.mob-abilities",
                "core.hud.combat-feedback.movement-abilities", "core.hud.combat-feedback.traversal-state"};
        int[] slots = {10, 12, 14, 16, 20, 22};
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != slot) continue;
            String path = paths[i];
            boolean previous = plugin.getConfig().getBoolean(path, true);
            if (!saveConfigChange(player, path,
                    () -> plugin.getConfig().set(path, !previous),
                    () -> plugin.getConfig().set(path, previous))) {
                openRpgHudSettings(player);
                return;
            }
            refreshMobNameplates();
            openRpgHudSettings(player);
            return;
        }
    }

    private void openRpgMobSettings(Player player) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) return;
        Inventory inventory = createInventory(MenuPage.RPG_SYSTEMS_MOBS, legacy(NamedTextColor.DARK_RED, "") + "Mob Difficulty & Ranks");
        for (int i = 0; i < RPG_MOB_PATHS.length; i++) {
            String path = RPG_MOB_PATHS[i];
            boolean active = plugin.getConfig().getBoolean(path, false);
            inventory.setItem(RPG_MOB_SLOTS[i], button(active ? Material.LIME_DYE : Material.GRAY_DYE,
                    legacy(NamedTextColor.YELLOW, "") + RPG_MOB_LABELS[i] + ": "
                            + (active ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                    "Config gate: " + path, "Click to toggle and save.",
                    "Mob rank and level data is implemented; special AI is not."));
        }
        inventory.setItem(25, button(Material.FEATHER, legacy(NamedTextColor.GOLD, "") + "Flight & Mob Behaviours",
                "Configure individual aerial and AI feature gates."));
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleRpgMobSettingsClick(Player player, int slot) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) { openMain(player); return; }
        if (slot == 26) { openRpgSystems(player); return; }
        if (slot == 25) { openRpgAdvancedSettings(player); return; }
        for (int i = 0; i < RPG_MOB_SLOTS.length; i++) {
            if (RPG_MOB_SLOTS[i] != slot) continue;
            String path = RPG_MOB_PATHS[i];
            boolean previous = plugin.getConfig().getBoolean(path, false);
            if (!saveConfigChange(player, path,
                    () -> plugin.getConfig().set(path, !previous),
                    () -> plugin.getConfig().set(path, previous))) {
                openRpgMobSettings(player);
                return;
            }
            refreshMobNameplates();
            openRpgMobSettings(player);
            return;
        }
    }

    private void openRpgAdvancedSettings(Player player) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) return;
        Inventory inventory = createInventory(MenuPage.RPG_SYSTEMS_ADVANCED, legacy(NamedTextColor.DARK_RED, "") + "Flight & Mob Behaviours");
        for (int i = 0; i < RPG_ADVANCED_PATHS.length; i++) {
            String path = RPG_ADVANCED_PATHS[i];
            boolean active = plugin.getConfig().getBoolean(path, false);
            inventory.setItem(RPG_ADVANCED_SLOTS[i], button(active ? Material.LIME_DYE : Material.GRAY_DYE,
                    legacy(NamedTextColor.YELLOW, "") + RPG_ADVANCED_LABELS[i] + ": "
                            + (active ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                    "Config gate: " + path, "Click to toggle and save.",
                    "Only implemented mechanics respond; unfinished features remain inactive."));
        }
        inventory.setItem(24, button(Material.COMPARATOR, legacy(NamedTextColor.GOLD, "") + "Advanced Scaling & Weather",
                "Configure weather effects and mob scaling sources."));
        inventory.setItem(25, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous: Mob Difficulty"));
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleRpgAdvancedSettingsClick(Player player, int slot) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) { openMain(player); return; }
        if (slot == 26) { openRpgSystems(player); return; }
        if (slot == 25) { openRpgMobSettings(player); return; }
        if (slot == 24) { openRpgWorldSettings(player); return; }
        for (int i = 0; i < RPG_ADVANCED_SLOTS.length; i++) {
            if (RPG_ADVANCED_SLOTS[i] != slot) continue;
            String path = RPG_ADVANCED_PATHS[i];
            boolean previous = plugin.getConfig().getBoolean(path, false);
            if (!saveConfigChange(player, path,
                    () -> plugin.getConfig().set(path, !previous),
                    () -> plugin.getConfig().set(path, previous))) {
                openRpgAdvancedSettings(player);
                return;
            }
            refreshMobNameplates();
            openRpgAdvancedSettings(player);
            return;
        }
    }

    private void saveConfigOrThrow() {
        File target = new File(plugin.getDataFolder(), "config.yml");
        try {
            com.platinum.config.AtomicConfigStore.save(target, plugin.getConfig());
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not persist Platinum config.yml", failure);
        }
    }

    private void recordConfigChange(Player player, String setting) {
        try {
            var auditModule = plugin.getAuditModule();
            if (auditModule == null || !auditModule.audit().record(
                    player.getName(), player.getUniqueId(),
                    "admin.config.setting_change", setting, "SUCCESS",
                    "source=admin-menu")) {
                plugin.getLogger().warning("[Admin] Config setting changed but its audit record was not accepted: "
                        + setting);
            }
        } catch (RuntimeException auditFailure) {
            plugin.getLogger().warning("[Admin] Config setting changed but audit recording failed for "
                    + setting + ": " + auditFailure.getMessage());
        }
    }

    private boolean saveConfigChange(Player player, String setting, Runnable apply, Runnable rollback) {
        ConfigSaveTransaction.Result result = ConfigSaveTransaction.execute(
                apply, rollback, this::saveConfigOrThrow);
        if (result.saved()) {
            recordConfigChange(player, setting);
            return true;
        }

        String failureType = result.failure() == null
                ? "UnknownFailure" : result.failure().getClass().getSimpleName();
        String rollbackState = result.status() == ConfigSaveTransaction.Status.FAILED_ROLLBACK_FAILED
                ? "rollback also failed" : "previous in-memory values restored";
        player.sendMessage(legacy(NamedTextColor.RED, "")
                + "The setting could not be saved; " + rollbackState + ".");
        plugin.getLogger().warning("Config change failed for " + setting + " (" + failureType + ")."
                + (result.rollbackFailure() == null ? "" : " Rollback failure: "
                + result.rollbackFailure().getClass().getSimpleName() + ": "
                + result.rollbackFailure().getMessage()));
        return false;
    }

    private void refreshMobNameplates() {
        if (plugin.getMobProfileModule() != null) {
            plugin.getMobProfileModule().refreshLoadedEntities();
        }
    }

    private void openRpgWorldSettings(Player player) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) return;
        Inventory inventory = createInventory(MenuPage.RPG_SYSTEMS_WORLD, legacy(NamedTextColor.DARK_RED, "") + "Weather & Scaling Sources");
        String preset = plugin.getConfig().getString("core.mobs.difficulty-preset", "standard");
        inventory.setItem(10, button(Material.DIAMOND, legacy(NamedTextColor.GOLD, "") + "Mob Difficulty: " + preset.toUpperCase(),
                "Click to cycle: relaxed → standard → challenging → brutal → adaptive.",
                "Preset adjusts bounded Platinum mob health and damage scaling when a hostile mob is first profiled.",
                "Existing mobs keep their saved scaling; newly profiled mobs use the selected preset.",
                "This does not change Minecraft's vanilla world difficulty."));
        for (int i = 0; i < RPG_WORLD_PATHS.length; i++) {
            String path = RPG_WORLD_PATHS[i];
            boolean active = plugin.getConfig().getBoolean(path, false);
            inventory.setItem(RPG_WORLD_SLOTS[i], button(active ? Material.LIME_DYE : Material.GRAY_DYE,
                    legacy(NamedTextColor.YELLOW, "") + RPG_WORLD_LABELS[i] + ": "
                            + (active ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                    "Config gate: " + path, "Click to toggle and save.",
                    "Mob scaling sources affect newly profiled mobs; Distance and Depth also require mob Level Scaling. Flight weather options remain reserved."));
        }
        inventory.setItem(22, button(Material.COMPASS, legacy(NamedTextColor.AQUA, "") + "Adventure & Vehicles",
                "Configure the native bestiary, companions, exploration, activities, garage and racing."));
        inventory.setItem(25, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous: Flight & Mob Behaviours"));
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleRpgWorldSettingsClick(Player player, int slot) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) { openMain(player); return; }
        if (slot == 26) { openRpgSystems(player); return; }
        if (slot == 25) { openRpgAdvancedSettings(player); return; }
        if (slot == 22) { openAdventureSettings(player); return; }
        if (slot == 10) {
            String[] presets = {"relaxed", "standard", "challenging", "brutal", "adaptive"};
            String current = plugin.getConfig().getString("core.mobs.difficulty-preset", "standard");
            int next = 0;
            for (int i = 0; i < presets.length; i++) {
                if (presets[i].equalsIgnoreCase(current)) { next = (i + 1) % presets.length; break; }
            }
            String path = "core.mobs.difficulty-preset";
            int selectedPreset = next;
            if (!saveConfigChange(player, path,
                    () -> plugin.getConfig().set(path, presets[selectedPreset]),
                    () -> plugin.getConfig().set(path, current))) {
                openRpgWorldSettings(player);
                return;
            }
            openRpgWorldSettings(player);
            return;
        }
        for (int i = 0; i < RPG_WORLD_SLOTS.length; i++) {
            if (RPG_WORLD_SLOTS[i] != slot) continue;
            String path = RPG_WORLD_PATHS[i];
            boolean previous = plugin.getConfig().getBoolean(path, false);
            if (!saveConfigChange(player, path,
                    () -> plugin.getConfig().set(path, !previous),
                    () -> plugin.getConfig().set(path, previous))) {
                openRpgWorldSettings(player);
                return;
            }
            refreshMobNameplates();
            openRpgWorldSettings(player);
            return;
        }
    }

    private static final String[] ADVENTURE_SETTING_PATHS = {
            "core.adventure.enabled", "core.adventure.bestiary.enabled",
            "core.adventure.pets.enabled", "core.adventure.exploration.enabled",
            "core.adventure.activities.enabled", "core.adventure.pets.stable.enabled",
            "core.vehicles.enabled", "core.vehicles.garage.enabled", "core.vehicles.racing.enabled"
    };
    private static final String[] ADVENTURE_SETTING_LABELS = {
            "Adventure Systems", "Bestiary", "Companion Pets", "Biome Exploration",
            "Wildlife Activities", "Companion Stable", "Vehicles", "Vehicle Garage", "Checkpoint Racing"
    };
    private static final int[] ADVENTURE_SETTING_SLOTS = {10, 11, 12, 13, 14, 18, 15, 16, 17};

    private void openAdventureSettings(Player player) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) return;
        Inventory inventory = createInventory(MenuPage.ADVENTURE_SETTINGS, legacy(NamedTextColor.DARK_GREEN, "") + "Adventure & Vehicle Controls");
        for (int i = 0; i < ADVENTURE_SETTING_PATHS.length; i++) {
            String path = ADVENTURE_SETTING_PATHS[i];
            boolean active = plugin.getConfig().getBoolean(path, false);
            boolean blocked = FeatureTogglePolicy.isBlocked(plugin.getConfig(), path);
            String state = blocked ? legacy(NamedTextColor.RED, "") + "BLOCKED (master OFF)"
                    : active ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF";
            inventory.setItem(ADVENTURE_SETTING_SLOTS[i], button(
                    active && !blocked ? Material.LIME_DYE : Material.GRAY_DYE,
                    legacy(NamedTextColor.YELLOW, "") + ADVENTURE_SETTING_LABELS[i] + ": " + state,
                    "Config gate: " + path,
                    blocked ? "Enable the parent system before enabling this feature." : "Click to toggle and save.",
                    "All new features remain disabled by default until staging acceptance."));
        }
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
        player.openInventory(inventory);
    }

    private void handleAdventureSettingsClick(Player player, int slot) {
        if (!plugin.getCapabilityService().allows(player, "admin.panel")) { openMain(player); return; }
        if (slot == 26) { openRpgWorldSettings(player); return; }
        for (int i = 0; i < ADVENTURE_SETTING_SLOTS.length; i++) {
            if (ADVENTURE_SETTING_SLOTS[i] != slot) continue;
            String path = ADVENTURE_SETTING_PATHS[i];
            if (FeatureTogglePolicy.isBlocked(plugin.getConfig(), path)) {
                player.sendMessage(legacy(NamedTextColor.RED, "") + "Enable the parent system before enabling this feature.");
                openAdventureSettings(player);
                return;
            }
            boolean previous = plugin.getConfig().getBoolean(path, false);
            List<String> children = FeatureTogglePolicy.childrenOf(path);
            boolean[] previousChildren = new boolean[children.size()];
            for (int childIndex = 0; childIndex < children.size(); childIndex++) {
                String childPath = children.get(childIndex);
                previousChildren[childIndex] = plugin.getConfig().getBoolean(childPath, false);
            }
            boolean next = !previous;
            boolean saved = saveConfigChange(player, path,
                    () -> {
                        for (String childPath : children) plugin.getConfig().set(childPath, false);
                        plugin.getConfig().set(path, next);
                    },
                    () -> {
                        plugin.getConfig().set(path, previous);
                        for (int childIndex = 0; childIndex < children.size(); childIndex++) {
                            plugin.getConfig().set(children.get(childIndex), previousChildren[childIndex]);
                        }
                    });
            if (!saved) {
                openAdventureSettings(player);
                return;
            }
            openAdventureSettings(player);
            return;
        }
    }

    private void openMovement(Player player) {
        if (!moduleEnabled("movement-abilities")
                || !plugin.getConfig().getBoolean("core.movement.enabled", true)
                || !plugin.getConfig().getBoolean("core.movement.freerunning.enabled", false)) {
            unavailable(player, "Freerunning is currently disabled.");
            return;
        }
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) {
            unavailable(player, "Your progression profile is not ready.");
            return;
        }
        Inventory inventory = createInventory(MenuPage.MOVEMENT, legacy(NamedTextColor.DARK_GREEN, "") + "Movement & Freerunning");
        int agility = (int) Math.max(1, Math.round(plugin.getSkillLevel(player, "agility", 1.0D)));
        inventory.setItem(4, button(Material.FEATHER, legacy(NamedTextColor.AQUA, "") + "Movement Progression",
                "Platinum Level: " + profile.level(), "Agility Level: " + agility,
                "Abilities consume stamina and have individual cooldowns."));
        String[] ids = {"double_jump", "combat_roll", "floor_slide", "air_dash", "wall_jump"};
        String[] labels = {"Double Jump", "Combat Roll", "Floor Slide", "Air Dash", "Wall Jump"};
        Material[] icons = {Material.FEATHER, Material.LEATHER_BOOTS, Material.SLIME_BLOCK, Material.FIREWORK_ROCKET, Material.IRON_BOOTS};
        String[] keys = {"double-jump", "combat-roll", "sliding", "air-dash", "wall-jumping"};
        int[] slots = {10, 12, 14, 16, 22};
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            boolean enabled = plugin.getConfig().getBoolean("core.movement.freerunning." + keys[i], false);
            int overall = plugin.getConfig().getInt("core.progression.ability-unlocks." + id, 1);
            int agilityRequired = plugin.getConfig().getInt("core.movement.unlocks." + id.replace('_', '-'), 1);
            boolean unlocked = profile.hasAbility(id);
            String status = !enabled ? legacy(NamedTextColor.GRAY, "") + "Disabled by server"
                    : profile.level() < overall ? legacy(NamedTextColor.RED, "") + "Platinum Lv. " + overall + " required"
                    : agility < agilityRequired ? legacy(NamedTextColor.YELLOW, "") + "Agility Lv. " + agilityRequired + " required"
                    : !unlocked ? legacy(NamedTextColor.YELLOW, "") + "Unlock pending profile sync" : legacy(NamedTextColor.GREEN, "") + "UNLOCKED";
            inventory.setItem(slots[i], button(enabled && unlocked ? icons[i] : Material.GRAY_DYE,
                    legacy(NamedTextColor.YELLOW, "") + labels[i] + " • " + status,
                    "Platinum level: " + overall, "Agility level: " + agilityRequired,
                    "Use your normal jump/sneak controls in-game."));
        }
        inventory.setItem(26, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to World & Adventure."));
        player.openInventory(inventory);
    }

    private void openHudSettings(Player player) {
        if (!moduleEnabled("hud")) { unavailable(player, "The HUD module is disabled."); return; }
        Inventory inventory = createInventory(MenuPage.HUD_SETTINGS, legacy(NamedTextColor.DARK_AQUA, "") + "HUD & Display Settings");
        var hud = plugin.getHudModule();
        inventory.setItem(11, button(hud.sidebarEnabled(player) ? Material.LIME_DYE : Material.GRAY_DYE,
                legacy(NamedTextColor.YELLOW, "") + "Sidebar: " + (hud.sidebarEnabled(player) ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                "Cash, level, XP, Agility, thirst and stamina.",
                "Click to toggle for your player."));
        inventory.setItem(13, button(hud.healthEnabled(player) ? Material.LIME_DYE : Material.GRAY_DYE,
                legacy(NamedTextColor.YELLOW, "") + "Player Health Display: " + (hud.healthEnabled(player) ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                "Show other players' health beneath their names.", "Also adds your current/max HP to your sidebar."));
        inventory.setItem(15, button(hud.nameplatesEnabled(player) ? Material.LIME_DYE : Material.GRAY_DYE,
                legacy(NamedTextColor.YELLOW, "") + "Player Nameplates: " + (hud.nameplatesEnabled(player) ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                "Show your Platinum overall level above your name.",
                "Click to toggle for your player."));
        inventory.setItem(17, button(hud.mobTrackerEnabled(player) ? Material.LIME_DYE : Material.GRAY_DYE,
                legacy(NamedTextColor.YELLOW, "") + "Mob Tracker Bar: " + (hud.mobTrackerEnabled(player) ? legacy(NamedTextColor.GREEN, "") + "ON" : legacy(NamedTextColor.RED, "") + "OFF"),
                "Track the nearest hostile mob with a personal boss bar.",
                "Includes rank, level and current health.",
                "This setting affects only your own display."));
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Settings & Help."));
        player.openInventory(inventory);
    }

    private void handleHudSettingsClick(Player player, int slot) {
        if (slot == BOTTOM_BACK_SLOT) { openUtilitiesCategory(player); return; }
        if (slot == 11) {
            boolean state = plugin.getHudModule().toggleSidebar(player);
            player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Platinum sidebar " + (state ? "enabled." : "disabled."));
        } else if (slot == 13) {
            boolean state = plugin.getHudModule().toggleHealth(player);
            player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Player health display " + (state ? "enabled." : "disabled."));
        } else if (slot == 15) {
            boolean state = plugin.getHudModule().toggleNameplates(player);
            player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Player nameplates " + (state ? "enabled." : "disabled."));
        } else if (slot == 17) {
            boolean state = plugin.getHudModule().toggleMobTracker(player);
            player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Mob tracker bar " + (state ? "enabled." : "disabled."));
        }
        openHudSettings(player);
    }

    private void openLeaderboards(Player player, int selectedMetric) {
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Your Platinum profile is not loaded yet.");
            return;
        }
        var metrics = com.platinum.core.profile.LeaderboardService.Metric.values();
        int selected = Math.max(0, Math.min(metrics.length - 1, selectedMetric));
        var metric = metrics[selected];
        Inventory inventory = createInventory(MenuPage.LEADERBOARDS, selected,
                legacy(NamedTextColor.DARK_AQUA, "") + "Platinum Leaderboards");
        boolean hidden = com.platinum.core.profile.LeaderboardService.hidden(profile);
        inventory.setItem(4, button(hidden ? Material.GRAY_DYE : Material.LIME_DYE,
                legacy(NamedTextColor.YELLOW, "") + "Leaderboard visibility: " + (hidden ? legacy(NamedTextColor.RED, "") + "HIDDEN" : legacy(NamedTextColor.GREEN, "") + "VISIBLE"),
                "Your preference is saved to your profile.",
                "Click to " + (hidden ? "appear on" : "hide from") + " all Platinum leaderboards."));
        Material[] icons = {Material.EXPERIENCE_BOTTLE, Material.NETHER_STAR, Material.ENCHANTED_BOOK, Material.ANVIL};
        for (int i = 0; i < metrics.length; i++) {
            inventory.setItem(10 + i, button(i == selected ? Material.LIME_STAINED_GLASS_PANE : icons[i],
                    (i == selected ? legacy(NamedTextColor.GREEN, "") : legacy(NamedTextColor.AQUA, "")) + metrics[i].displayName(),
                    i == selected ? "Currently viewing" : "Click to view this ranking."));
        }
        inventory.setItem(15, button(Material.BOOK, legacy(NamedTextColor.GOLD, "") + metric.displayName(),
                "Live shared standings from currently loaded players.",
                "Offline player records are not scanned by this live board."));
        var skillIds = moduleEnabled("skills")
                ? plugin.getSkillProgressionModule().service().skills() : java.util.Set.<String>of();
        var professionIds = moduleEnabled("professions") && plugin.getProfessionModule().enabled()
                ? plugin.getProfessionModule().service().professions() : java.util.Set.<String>of();
        var entries = com.platinum.core.profile.LeaderboardService.top(
                plugin.getPlayerProfileModule().profiles().loadedProfiles(), metric, 9,
                skillIds, professionIds);
        int[] resultSlots = {16, 17, 18, 19, 20, 21, 22, 23, 24};
        for (int i = 0; i < resultSlots.length; i++) {
            if (i >= entries.size()) break;
            var entry = entries.get(i);
            Player ranked = Bukkit.getPlayer(entry.playerId());
            String name = ranked == null ? entry.playerId().toString().substring(0, 8) : ranked.getName();
            inventory.setItem(resultSlots[i], button(i == 0 ? Material.GOLD_INGOT : i == 1 ? Material.IRON_INGOT : Material.PAPER,
                    legacy(NamedTextColor.YELLOW, "") + "#" + (i + 1) + " " + name,
                    legacy(NamedTextColor.GRAY, "") + "Score: " + legacy(NamedTextColor.WHITE, "") + entry.value()));
        }
        if (entries.isEmpty()) {
            inventory.setItem(22, button(Material.BARRIER, legacy(NamedTextColor.RED, "") + "No visible players yet",
                    "Players must be online and have leaderboard visibility enabled."));
        }
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Skills & Progression."));
        player.openInventory(inventory);
    }

    private void handleLeaderboardsClick(Player player, int selectedMetric, int slot) {
        if (slot == BOTTOM_BACK_SLOT) { openProgressionCategory(player); return; }
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) { unavailable(player, "Your profile is unavailable."); return; }
        if (slot == 4) {
            boolean previous = com.platinum.core.profile.LeaderboardService.hidden(profile);
            com.platinum.core.profile.LeaderboardService.setHidden(profile, !previous);
            try {
                plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
                player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Leaderboard visibility " + (previous ? "enabled." : "hidden."));
            } catch (java.io.IOException failure) {
                com.platinum.core.profile.LeaderboardService.setHidden(profile, previous);
                player.sendMessage(legacy(NamedTextColor.RED, "") + "Could not save your privacy setting. No change was made.");
            }
            openLeaderboards(player, selectedMetric);
            return;
        }
        if (slot >= 10 && slot <= 13) openLeaderboards(player, slot - 10);
    }

    private void openProfile(Player player) {
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Your Platinum profile is not loaded yet.");
            return;
        }
        Inventory inventory = createInventory(MenuPage.PROFILE, legacy(NamedTextColor.DARK_AQUA, "") + "My Platinum Profile");
        inventory.setItem(4, button(Material.PLAYER_HEAD, legacy(NamedTextColor.AQUA, "") + player.getName(),
                "Platinum Level: " + profile.level(),
                "Total Platinum XP: " + profile.experience(),
                "Owned content definitions: " + profile.ownedContent().size(),
                "Unique owned content instances: " + profile.contentInstances().size()));
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Player & Profile."));
        inventory.setItem(26, button(Material.COMPARATOR,
                legacy(NamedTextColor.AQUA, "") + "Profile & Privacy Settings",
                "Choose whether a future public profile can show your details.",
                "Visibility is private by default."));
        player.openInventory(inventory);
    }

    private void openProfileSettings(Player player) {
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) { unavailable(player, "Your Platinum profile is not loaded yet."); return; }
        Inventory inventory = createInventory(MenuPage.PROFILE_SETTINGS,
                legacy(NamedTextColor.DARK_AQUA, "") + "Profile & Privacy");
        inventory.setItem(4, button(Material.PLAYER_HEAD,
                legacy(NamedTextColor.AQUA, "") + "Your privacy choices",
                "Changes are saved to your profile.",
                "Private profiles are not shown publicly."));
        inventory.setItem(10, button(profile.profileVisibility() == com.platinum.core.profile.ProfileVisibility.PUBLIC
                        ? Material.ENDER_EYE : Material.BARRIER,
                legacy(profile.profileVisibility() == com.platinum.core.profile.ProfileVisibility.PUBLIC
                        ? NamedTextColor.GREEN : NamedTextColor.YELLOW, "") + "Profile visibility: "
                        + profile.profileVisibility().name(),
                "Click to switch between PRIVATE and PUBLIC.",
                "Public sharing is an explicit choice."));
        inventory.setItem(12, button(profile.showOnlineStatus() ? Material.LIME_DYE : Material.GRAY_DYE,
                legacy(profile.showOnlineStatus() ? NamedTextColor.GREEN : NamedTextColor.GRAY, "")
                        + "Show online status: " + (profile.showOnlineStatus() ? "ON" : "OFF"),
                "Controls online status on future public profile surfaces.",
                "This does not override PRIVATE profile visibility."));
        inventory.setItem(14, button(profile.showProgression() ? Material.EXPERIENCE_BOTTLE : Material.GRAY_DYE,
                legacy(profile.showProgression() ? NamedTextColor.GREEN : NamedTextColor.GRAY, "")
                        + "Show progression: " + (profile.showProgression() ? "ON" : "OFF"),
                "Controls progression details on future public profile surfaces.",
                "This does not override PRIVATE profile visibility."));
        inventory.setItem(16, button(Material.COMPARATOR,
                legacy(NamedTextColor.AQUA, "") + "Interface profile: " + profile.interfaceProfile().displayName(),
                "Sets your default HUD layout and information density.",
                "CLASSIC: familiar full HUD; COMPACT: fewer displays;",
                "RPG: full progression HUD; MINIMAL: hide optional HUD;",
                "ACCESSIBILITY: reduced visual clutter and title fades.",
                "Your individual HUD toggles always override these defaults."));
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW,
                legacy(NamedTextColor.YELLOW, "") + "Back", "Return to your Platinum profile."));
        player.openInventory(inventory);
    }

    private void handleProfileSettingsClick(Player player, int slot) {
        if (slot == BOTTOM_BACK_SLOT) { openProfile(player); return; }
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) { unavailable(player, "Your Platinum profile is unavailable."); return; }
        com.platinum.core.profile.ProfileVisibility oldVisibility = profile.profileVisibility();
        boolean oldOnline = profile.showOnlineStatus();
        boolean oldProgression = profile.showProgression();
        com.platinum.core.profile.InterfaceProfile oldInterfaceProfile = profile.interfaceProfile();
        if (slot == 10) {
            profile.setProfileVisibility(oldVisibility == com.platinum.core.profile.ProfileVisibility.PRIVATE
                    ? com.platinum.core.profile.ProfileVisibility.PUBLIC
                    : com.platinum.core.profile.ProfileVisibility.PRIVATE);
        } else if (slot == 12) {
            profile.setShowOnlineStatus(!oldOnline);
        } else if (slot == 14) {
            profile.setShowProgression(!oldProgression);
        } else if (slot == 16) {
            profile.setInterfaceProfile(oldInterfaceProfile.next());
        } else {
            return;
        }
        try {
            plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
            player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Your profile setting was saved.");
        } catch (java.io.IOException failure) {
            profile.setProfileVisibility(oldVisibility);
            profile.setShowOnlineStatus(oldOnline);
            profile.setShowProgression(oldProgression);
            profile.setInterfaceProfile(oldInterfaceProfile);
            player.sendMessage(legacy(NamedTextColor.RED, "")
                    + "Could not save your profile setting. No change was made.");
        }
        openProfileSettings(player);
    }

    private void openCharacterBuild(Player player) {
        if (!moduleEnabled("character-build") || plugin.getCharacterBuildModule() == null
                || !moduleEnabled("profiles")) {
            unavailable(player, "Character builds are currently unavailable.");
            return;
        }
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) { unavailable(player, "Your Platinum profile is not loaded yet."); return; }
        var service = plugin.getCharacterBuildModule().service();
        Inventory inventory = createInventory(MenuPage.CHARACTER_BUILD, legacy(NamedTextColor.DARK_PURPLE, "") + "Character • Skills & Build");
        String activeProfession = moduleEnabled("professions") && plugin.getProfessionModule() != null
                && plugin.getProfessionModule().enabled()
                ? plugin.getProfessionModule().service().activeJob(profile) : "";
        int skillCount = moduleEnabled("skills") && plugin.getSkillProgressionModule() != null
                ? plugin.getSkillProgressionModule().service().skills().size() : 0;
        List<String> skillSummary = new ArrayList<>();
        if (skillCount > 0) {
            var skillService = plugin.getSkillProgressionModule().service();
            skillSummary.add(legacy(NamedTextColor.GRAY, "") + "Your individual skill progression:");
            for (String skillId : skillService.skills().stream().sorted().toList()) {
                var skill = skillService.snapshot(profile, skillId);
                skillSummary.add(legacy(NamedTextColor.GRAY, "") + skillService.definition(skillId).displayName()
                        + ": " + skill.level() + " (" + skill.totalExperience() + " XP)");
            }
        } else {
            skillSummary.add(legacy(NamedTextColor.GRAY, "") + "Native skills are currently unavailable.");
        }
        List<String> professionSummary = new ArrayList<>();
        if (moduleEnabled("professions") && plugin.getProfessionModule() != null
                && plugin.getProfessionModule().enabled()) {
            var professionService = plugin.getProfessionModule().service();
            professionSummary.add(legacy(NamedTextColor.GRAY, "") + "Your individual profession progression:");
            for (String professionId : professionService.professions().stream().sorted().toList()) {
                var profession = professionService.snapshot(profile, professionId);
                professionSummary.add(legacy(NamedTextColor.GRAY, "")
                        + com.platinum.core.profession.ProfessionProgressionLabels.displayName(professionId)
                        + ": " + profession.level() + " (" + profession.totalExperience() + " XP)");
            }
        } else {
            professionSummary.add(legacy(NamedTextColor.GRAY, "") + "Professions are currently unavailable.");
        }
        inventory.setItem(4, button(Material.PLAYER_HEAD, legacy(NamedTextColor.LIGHT_PURPLE, "") + player.getName(),
                legacy(NamedTextColor.GRAY, "") + "Character level: " + profile.level(),
                legacy(NamedTextColor.GRAY, "") + "Total Platinum XP: " + profile.experience(),
                legacy(NamedTextColor.GRAY, "") + "Available build points: " + service.availablePoints(profile),
                legacy(NamedTextColor.GRAY, "") + "Spent build points: " + service.spentPoints(profile),
                legacy(NamedTextColor.GRAY, "") + "Specialisation: " + (service.specialisation(profile).isEmpty()
                        ? "Unselected" : com.platinum.core.profile.CharacterBuildDisplayLabels.specialisationName(service.specialisation(profile))),
                legacy(NamedTextColor.GRAY, "") + "Prestige: " + profile.longStatistic("build.prestige"),
                legacy(NamedTextColor.GRAY, "") + "Tracked skills: " + skillCount,
                legacy(NamedTextColor.GRAY, "") + "Active profession: " + (activeProfession.isEmpty() ? "None"
                        : com.platinum.core.profession.ProfessionProgressionLabels.displayName(activeProfession))));
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 17, 19, 20, 21, 22};
        int index = 0;
        for (var node : service.skillTree().values().stream().sorted(java.util.Comparator.comparing(
                com.platinum.core.profile.CharacterBuildService.Node::id)).toList()) {
            boolean unlocked = service.isUnlocked(profile, node.id());
            boolean canUnlock = service.canUnlock(profile, node.id());
            List<String> lore = new ArrayList<>();
            lore.add(legacy(NamedTextColor.GRAY, "") + "Cost: " + node.cost()
                    + (node.cost() == 1 ? " build point" : " build points"));
            if (!node.prerequisites().isEmpty()) {
                lore.add(legacy(NamedTextColor.GRAY, "") + "Requires all: "
                        + node.prerequisites().stream().sorted().map(com.platinum.core.profile.CharacterBuildDisplayLabels::nodeName).collect(java.util.stream.Collectors.joining(", ")));
                if (!unlocked && !service.missingPrerequisites(profile, node.id()).isEmpty()) {
                    lore.add(legacy(NamedTextColor.RED, "") + "Still needed: "
                            + service.missingPrerequisites(profile, node.id()).stream().sorted()
                            .map(com.platinum.core.profile.CharacterBuildDisplayLabels::nodeName)
                            .collect(java.util.stream.Collectors.joining(", ")));
                }
            }
            node.attributes().forEach((key, value) ->
                    lore.add(legacy(NamedTextColor.GRAY, "") + com.platinum.core.profile.CharacterBuildDisplayLabels.attributeName(key) + ": +" + value));
            node.unlocks().stream().sorted().forEach(id -> {
                lore.add(legacy(NamedTextColor.AQUA, "") + "Unlocks: " + characterBuildEntitlementName(id));
                lore.add(legacy(NamedTextColor.GRAY, "") + characterBuildEntitlementDescription(id));
            });
            lore.add(unlocked ? legacy(NamedTextColor.GREEN, "") + "Unlocked"
                    : canUnlock ? legacy(NamedTextColor.YELLOW, "") + "Click to unlock"
                    : service.availablePoints(profile) < node.cost()
                    ? legacy(NamedTextColor.RED, "") + "Locked • need " + node.cost() + " build points"
                    : legacy(NamedTextColor.RED, "") + "Locked • prerequisites incomplete");
            inventory.setItem(slots[index++], button(unlocked ? Material.ENCHANTED_BOOK
                    : canUnlock ? Material.BOOK : Material.GRAY_STAINED_GLASS_PANE,
                    legacy(NamedTextColor.GOLD, "") + com.platinum.core.profile.CharacterBuildDisplayLabels.nodeName(node.id()), lore.toArray(String[]::new)));
        }
        int[] specialisationSlots = {28, 29, 30, 31, 32, 33};
        Material[] specialisationIcons = {Material.SHIELD, Material.FEATHER, Material.ANVIL,
                Material.NETHER_STAR, Material.DIAMOND, Material.EMERALD};
        List<String> specialisationIds = service.specialisations().keySet().stream().sorted().toList();
        for (int i = 0; i < specialisationIds.size(); i++) {
            String id = specialisationIds.get(i);
            List<String> lore = new ArrayList<>();
            service.specialisationBonuses().getOrDefault(id, Map.of()).forEach((key, value) ->
                    lore.add(legacy(NamedTextColor.GRAY, "") + com.platinum.core.profile.CharacterBuildDisplayLabels.attributeName(key) + ": +" + value));
            lore.add(service.specialisation(profile).equals(id)
                    ? legacy(NamedTextColor.GREEN, "") + "Currently selected"
                    : legacy(NamedTextColor.YELLOW, "") + "Click to select");
            inventory.setItem(specialisationSlots[i], button(specialisationIcons[i],
                    legacy(NamedTextColor.GOLD, "") + com.platinum.core.profile.CharacterBuildDisplayLabels.specialisationName(id), lore.toArray(String[]::new)));
        }
        boolean buildGameplayEnabled = plugin.getModuleRegistry() != null
                && plugin.getModuleRegistry().isFeatureEnabled("character-build.gameplay");
        var attributes = plugin.getCharacterBuildModule().statProvider().snapshot(profile, buildGameplayEnabled);
        inventory.setItem(24, button(Material.COMPARATOR, legacy(NamedTextColor.LIGHT_PURPLE, "") + "Derived Attributes",
                characterAttributeLine(attributes, "health"),
                characterAttributeLine(attributes, "stamina"),
                characterAttributeLine(attributes, "mining_speed"),
                characterAttributeLine(attributes, "gathering_yield"),
                characterAttributeLine(attributes, "damage"),
                characterAttributeLine(attributes, "defence"),
                attributes.enabled() ? "Bonus = skill levels + unlocked build nodes + specialisation."
                        : "Build bonuses are disabled; base values are shown."));
        inventory.setItem(25, button(Material.BARRIER, legacy(NamedTextColor.RED, "") + "Respec Build",
                "Reset build nodes and specialisation only.", "Your XP and inventory are preserved.",
                "Requires a separate confirmation."));
        int maximumLevel = plugin.getProgressionService().maximumLevel();
        long prestige = profile.longStatistic("build.prestige");
        boolean prestigeReady = profile.level() >= maximumLevel
                && profile.longStatistic("build.prestige-last-level") < maximumLevel;
        inventory.setItem(26, button(prestigeReady ? Material.NETHER_STAR : Material.GRAY_STAINED_GLASS_PANE,
                legacy(prestigeReady ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.GRAY, "") + "Prestige Milestone",
                "Prestige records a maximum-level milestone.",
                "Current prestige: " + prestige,
                "Maximum level: " + maximumLevel,
                prestigeReady ? "Click to claim your milestone."
                        : profile.level() < maximumLevel ? "Reach maximum level to claim."
                        : "This maximum-level milestone has already been claimed.",
                "Prestige does not reset XP, levels or inventory."));
        inventory.setItem(35, button(Material.ENCHANTED_BOOK,
                legacy(NamedTextColor.AQUA, "") + "Skills • " + skillCount,
                skillSummary.toArray(String[]::new)));
        inventory.setItem(37, button(Material.ANVIL,
                legacy(NamedTextColor.GREEN, "") + "Professions",
                professionSummary.toArray(String[]::new)));
        inventory.setItem(39, button(Material.PLAYER_HEAD,
                legacy(NamedTextColor.YELLOW, "") + "Profile & Privacy",
                "View your profile details and privacy settings."));
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Player & Profile."));
        player.openInventory(inventory);
    }

    private String characterBuildEntitlementName(String entitlementId) {
        return switch (entitlementId) {
            case "passive:unyielding" -> "Unyielding passive";
            case "passive:measured-strike" -> "Measured Strike passive";
            case "passive:deep-survey" -> "Deep Survey passive";
            case "ability:trail-mark" -> "Wayfinder Trail Mark ability";
            default -> "Special ability";
        };
    }

    private String characterBuildEntitlementDescription(String entitlementId) {
        return switch (entitlementId) {
            case "passive:unyielding" ->
                    "Effect: reduces non-boss PvE mob damage, within the 10% defence cap.";
            case "passive:measured-strike" ->
                    "Effect: increases non-boss PvE damage, within the 15% damage cap.";
            case "passive:deep-survey" ->
                    "Effect: adds 5% ore-drop yield chance on natural ore; placed and formed blocks are excluded.";
            case "ability:trail-mark" ->
                    "Effect: tracks the nearest hostile within 24 blocks for 8 seconds."
                            + " Sneak while grounded and not sprinting to activate; costs 8 stamina."
                            + " Cooldown: 30 seconds. Your previous compass target is restored afterward.";
            default -> "No active gameplay effect is registered for this entitlement yet.";
        };
    }

    private String characterAttributeLine(com.platinum.core.profile.CharacterStatProvider.Snapshot snapshot,
                                          String id) {
        var definition = plugin.getCharacterBuildModule().statProvider().definitions().get(id);
        var value = snapshot.values().get(id);
        double total = value == null ? definition.baseValue() : value.value();
        double bonus = value == null ? 0.0D : value.bonus();
        String unit = switch (definition.unit()) {
            case HEALTH_POINTS -> " HP";
            case STAMINA_POINTS -> " stamina";
            case MULTIPLIER -> "×";
            case DAMAGE_REDUCTION_RATIO -> " ratio";
        };
        String summary = definition.displayName() + ": " + String.format(java.util.Locale.ROOT, "%.2f", total) + unit
                + " (base " + String.format(java.util.Locale.ROOT, "%.2f", definition.baseValue())
                + ", bonus +" + String.format(java.util.Locale.ROOT, "%.2f", bonus) + unit.trim() + ")";
        if (value == null || value.sources().isEmpty()) return summary + " • no active source bonus";
        String sources = value.sources().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> characterStatSourceLabel(entry.getKey()) + " +"
                        + String.format(java.util.Locale.ROOT, "%.2f", entry.getValue()))
                .collect(java.util.stream.Collectors.joining(", "));
        return summary + " • " + sources;
    }

    private String characterStatSourceLabel(String sourceId) {
        if (sourceId.startsWith("skill:")) {
            return sourceId.substring("skill:".length()).replace('_', ' ') + " skill";
        }
        if (sourceId.startsWith("build:")) {
            return com.platinum.core.profile.CharacterBuildDisplayLabels.nodeName(
                    sourceId.substring("build:".length())) + " node";
        }
        if (sourceId.startsWith("specialisation:")) {
            return com.platinum.core.profile.CharacterBuildDisplayLabels.specialisationName(
                    sourceId.substring("specialisation:".length())) + " specialisation";
        }
        return sourceId;
    }

    private void handleCharacterBuildClick(Player player, int slot) {
        if (slot == BOTTOM_BACK_SLOT) { openPlayerCategory(player); return; }
        if (slot == 35) { openSkills(player, 2); return; }
        if (slot == 37) { openProfessions(player, 2); return; }
        if (slot == 39) { openProfile(player); return; }
        PlayerProfile profile = loadedProfile(player);
        if (profile == null || !moduleEnabled("character-build")) {
            unavailable(player, "Your character build service or profile is not ready; no change was made.");
            return;
        }
        var service = plugin.getCharacterBuildModule().service();
        if (slot == 26) {
            long previousPrestige = profile.longStatistic("build.prestige");
            long previousPrestigeLevel = profile.longStatistic("build.prestige-last-level");
            if (!service.awardPrestige(profile)) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + (profile.level()
                        < plugin.getProgressionService().maximumLevel()
                        ? "Reach maximum Platinum level before claiming prestige."
                        : "Your current maximum-level prestige milestone has already been claimed."));
            } else {
                try {
                    plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
                    player.sendMessage(legacy(NamedTextColor.LIGHT_PURPLE, "")
                            + "Prestige milestone claimed! Your XP, level and inventory are unchanged.");
                } catch (java.io.IOException failure) {
                    profile.setLongStatistic("build.prestige", previousPrestige);
                    profile.setLongStatistic("build.prestige-last-level", previousPrestigeLevel);
                    player.sendMessage(legacy(NamedTextColor.RED, "")
                            + "Prestige could not be saved; the change was rolled back.");
                    plugin.getLogger().warning("[CharacterBuild] Could not save prestige milestone for "
                            + player.getUniqueId() + ": " + failure.getMessage());
                }
            }
            openCharacterBuild(player);
            return;
        }
        if (List.of(10, 11, 12, 13, 14, 15, 16, 17, 19, 20, 21, 22).contains(slot)) {
            var nodes = service.skillTree().values().stream().sorted(java.util.Comparator.comparing(
                    com.platinum.core.profile.CharacterBuildService.Node::id)).toList();
            int[] slots = {10, 11, 12, 13, 14, 15, 16, 17, 19, 20, 21, 22};
            int index = -1;
            for (int i = 0; i < slots.length; i++) if (slots[i] == slot) index = i;
            if (index >= 0 && index < nodes.size()) {
                var before = service.snapshot(profile);
                var result = service.unlock(profile, nodes.get(index).id());
                player.sendMessage(result == com.platinum.core.profile.CharacterBuildService.PurchaseResult.UNLOCKED
                        ? legacy(NamedTextColor.GREEN, "") + "Build node unlocked."
                        : legacy(NamedTextColor.YELLOW, "") + "That node cannot be unlocked yet: " + result.name().toLowerCase().replace('_', ' '));
                saveBuildProfile(player, profile, before);
            }
        } else if (slot >= 28 && slot <= 33) {
            List<String> ids = service.specialisations().keySet().stream().sorted().toList();
            int index = slot - 28;
            if (index >= ids.size()) return;
            String id = ids.get(index);
            var before = service.snapshot(profile);
            if (service.selectSpecialisation(profile, id)) {
                player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Specialisation selected: " + id + ".");
                saveBuildProfile(player, profile, before);
            } else player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "Your specialisation is already locked. Use a confirmed respec to change it.");
        } else if (slot == 25) {
            Inventory confirm = createInventory(MenuPage.CHARACTER_BUILD_RESPEC_CONFIRM,
                    legacy(NamedTextColor.DARK_RED, "") + "Confirm Build Respec");
            confirm.setItem(11, button(Material.RED_CONCRETE, legacy(NamedTextColor.RED, "") + "Confirm Respec",
                    "Reset skill-tree choices and specialisation."));
            confirm.setItem(15, button(Material.LIME_CONCRETE, legacy(NamedTextColor.GREEN, "") + "Cancel",
                    "Keep your current build."));
            confirm.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
            player.openInventory(confirm);
            return;
        } else { openCharacterBuild(player); return; }
        openCharacterBuild(player);
    }

    private void handleCharacterBuildRespecClick(Player player, int slot) {
        if (slot == 15 || slot == BOTTOM_BACK_SLOT) { openCharacterBuild(player); return; }
        if (slot != 11) return;
        PlayerProfile profile = loadedProfile(player);
        if (profile == null || !moduleEnabled("character-build")) {
            unavailable(player, "Your character build service or profile is not ready; no change was made.");
            return;
        }
        var service = plugin.getCharacterBuildModule().service();
        var before = service.snapshot(profile);
        var result = service.respec(profile, true);
        if (result == com.platinum.core.profile.CharacterBuildService.RespecResult.RESET) {
            saveBuildProfile(player, profile, before);
            player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Your build has been reset. Platinum XP, inventory and manual unlocks are untouched.");
        } else if (result == com.platinum.core.profile.CharacterBuildService.RespecResult.NO_CHANGES) {
            player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "There are no build choices to reset.");
        }
        openCharacterBuild(player);
    }

    private void saveBuildProfile(Player player, PlayerProfile profile,
                                   com.platinum.core.profile.CharacterBuildService.BuildSnapshot before) {
        try {
            plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
        } catch (java.io.IOException failure) {
            plugin.getCharacterBuildModule().service().restore(profile, before);
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Your build change could not be saved; the unsaved change was rolled back.");
            plugin.getLogger().warning("[CharacterBuild] Profile save failed for " + player.getUniqueId()
                    + ": " + failure.getMessage());
        }
    }

    private void openEquipmentMastery(Player player, int returnTarget) {
        if (!moduleEnabled("equipment-mastery") || plugin.getEquipmentMasteryModule() == null
                || !plugin.getEquipmentMasteryModule().service().enabled()) {
            unavailable(player, "Equipment mastery is currently disabled.");
            return;
        }
        var mastery = plugin.getEquipmentMasteryModule().service();
        Inventory inventory = createInventory(MenuPage.EQUIPMENT_MASTERY, returnTarget,
                legacy(NamedTextColor.DARK_PURPLE, "") + "Equipment Mastery");
        inventory.setItem(4, button(Material.ANVIL,
                legacy(NamedTextColor.GOLD, "") + "Master the gear you use",
                "Each individual tool or armour piece has its own XP and level.",
                "Level 5: first mastery enchantment. Level 10: second enchantment.",
                "Bonuses travel with the item when it is traded."));
        putMasteryItem(inventory, 10, "Main hand", player.getInventory().getItemInMainHand(), mastery);
        putMasteryItem(inventory, 12, "Helmet", player.getInventory().getHelmet(), mastery);
        putMasteryItem(inventory, 13, "Chestplate", player.getInventory().getChestplate(), mastery);
        putMasteryItem(inventory, 14, "Leggings", player.getInventory().getLeggings(), mastery);
        putMasteryItem(inventory, 15, "Boots", player.getInventory().getBoots(), mastery);
        putMasteryItem(inventory, 16, "Off hand", player.getInventory().getItemInOffHand(), mastery);
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW,
                legacy(NamedTextColor.YELLOW, "") + "Back", "Return to your previous Character section."));
        player.openInventory(inventory);
    }

    private void putMasteryItem(Inventory inventory, int slot, String label, ItemStack item,
                                com.platinum.core.item.EquipmentMasteryService mastery) {
        var progress = mastery.progress(item);
        if (progress == null) {
            inventory.setItem(slot, button(Material.GRAY_STAINED_GLASS_PANE,
                    legacy(NamedTextColor.GRAY, "") + label, "No supported equipment item is in this slot."));
            return;
        }
        List<String> details = new ArrayList<>();
        details.add(legacy(NamedTextColor.GRAY, "") + "Type: " + progress.category().name());
        details.add(legacy(NamedTextColor.GRAY, "") + "Mastery level: " + progress.level());
        details.add(legacy(NamedTextColor.GRAY, "") + "Total mastery XP: " + progress.experience());
        details.add(mastery.progressPercent(progress) >= 100.0D
                ? legacy(NamedTextColor.GREEN, "") + "Mastery progress: MAX"
                : progressBar(mastery.progressPercent(progress)));
        if (progress.level() >= mastery.maximumLevel()) {
            details.add(legacy(NamedTextColor.GREEN, "") + "Maximum mastery level");
        } else {
            details.add(legacy(NamedTextColor.YELLOW, "") + Math.max(0L,
                    progress.nextLevelAt() - progress.experience()) + " XP to next level");
        }
        if (progress.category() == com.platinum.core.item.EquipmentMasteryService.Category.PICKAXE) {
            details.add(legacy(NamedTextColor.GREEN, "") + "Mining XP bonus: "
                    + Math.round(mastery.miningExperienceBonus(item, progress) * 1000.0D) / 10.0D + "%");
        }
        if (progress.category() == com.platinum.core.item.EquipmentMasteryService.Category.SWORD
                || progress.category() == com.platinum.core.item.EquipmentMasteryService.Category.AXE) {
            details.add(legacy(NamedTextColor.GREEN, "") + "Melee damage bonus: "
                    + Math.round(mastery.weaponDamageBonus(item, progress) * 1000.0D) / 10.0D + "%");
        }
        if (progress.category() == com.platinum.core.item.EquipmentMasteryService.Category.BOW
                || progress.category() == com.platinum.core.item.EquipmentMasteryService.Category.CROSSBOW) {
            details.add(legacy(NamedTextColor.GREEN, "") + "Projectile damage bonus: "
                    + Math.round(mastery.projectileDamageBonus(item, progress) * 1000.0D) / 10.0D + "%");
        }
        if (progress.category() == com.platinum.core.item.EquipmentMasteryService.Category.ARMOUR) {
            details.add(legacy(NamedTextColor.GREEN, "") + "Damage reduction: "
                    + Math.round(mastery.armourDamageReduction(item, progress) * 1000.0D) / 10.0D + "%");
        }
        double durabilityChance = mastery.durabilitySaveChance(item, progress);
        if (durabilityChance > 0.0D) {
            details.add(legacy(NamedTextColor.GREEN, "") + "Durability save chance: "
                    + Math.round(durabilityChance * 1000.0D) / 10.0D + "%");
        }
        if (item.getEnchantments().isEmpty()) {
            details.add(legacy(NamedTextColor.GRAY, "") + "No enchantments unlocked yet.");
        } else {
            item.getEnchantments().forEach((enchantment, level) -> details.add(
                    legacy(NamedTextColor.AQUA, "") + "Enchantment: "
                            + enchantment.getKey().getKey().replace('_', ' ') + " " + level));
        }
        if (mastery.hasRewardChoiceAvailable(item, 5)) {
            details.add(legacy(NamedTextColor.LIGHT_PURPLE, "") + "Level 5 enchantment choice available.");
        }
        if (mastery.hasRewardChoiceAvailable(item, 10)) {
            details.add(legacy(NamedTextColor.LIGHT_PURPLE, "") + "Level 10 enchantment choice available.");
        }
        details.add(legacy(NamedTextColor.GRAY, "") + "Rarity tags and content attributes apply bounded bonus modifiers.");
        details.add(legacy(NamedTextColor.AQUA, "") + "Click to view milestone enchantment choices.");
        details.add(legacy(NamedTextColor.GRAY, "") + "Use this exact item to keep progressing it.");
        inventory.setItem(slot, button(item.getType(), legacy(NamedTextColor.GOLD, "") + label,
                details.toArray(String[]::new)));
    }

    private void handleEquipmentMasteryClick(Player player, int returnTarget, int slot) {
        if (slot == BOTTOM_BACK_SLOT) {
            openSkills(player, returnTarget);
            return;
        }
        String itemKey = switch (slot) {
            case 10 -> "main-hand";
            case 12 -> "helmet";
            case 13 -> "chestplate";
            case 14 -> "leggings";
            case 15 -> "boots";
            case 16 -> "off-hand";
            default -> null;
        };
        if (itemKey == null) return;
        ItemStack item = equipmentMasteryItem(player, itemKey);
        var service = plugin.getEquipmentMasteryModule() == null
                ? null : plugin.getEquipmentMasteryModule().service();
        if (service == null || service.progress(item) == null) return;
        openEquipmentMasteryRewards(player, returnTarget, itemKey);
    }

    private void openEquipmentMasteryRewards(Player player, int returnTarget, String itemKey) {
        var module = plugin.getEquipmentMasteryModule();
        if (!moduleEnabled("equipment-mastery") || module == null || !module.service().enabled()) {
            unavailable(player, "Equipment mastery is currently disabled.");
            return;
        }
        ItemStack item = equipmentMasteryItem(player, itemKey);
        var mastery = module.service();
        var progress = mastery.progress(item);
        if (progress == null) {
            openEquipmentMastery(player, returnTarget);
            return;
        }
        Inventory inventory = createInventory(MenuPage.EQUIPMENT_MASTERY_REWARDS, returnTarget,
                legacy(NamedTextColor.DARK_PURPLE, "") + "Mastery Enchantment Choices", MENU_SIZE, itemKey);
        inventory.setItem(4, button(Material.ENCHANTED_BOOK,
                legacy(NamedTextColor.LIGHT_PURPLE, "") + item.getType().name().replace('_', ' '),
                "Mastery level: " + progress.level(),
                "Choose one compatible enchantment at each unlocked milestone.",
                "A choice is permanent for this individual item."));
        putMasteryRewardChoices(inventory, 11, 12, item, mastery, 5);
        putMasteryRewardChoices(inventory, 14, 15, item, mastery, 10);
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW,
                legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Equipment Mastery."));
        player.openInventory(inventory);
    }

    private void putMasteryRewardChoices(Inventory inventory, int firstSlot, int secondSlot,
                                         ItemStack item,
                                         com.platinum.core.item.EquipmentMasteryService mastery,
                                         int milestone) {
        String selected = mastery.selectedReward(item, milestone);
        if (selected != null) {
            inventory.setItem(firstSlot, button(Material.ENCHANTED_BOOK,
                    legacy(NamedTextColor.GREEN, "") + "Level " + milestone + " reward selected",
                    selected.replace('_', ' '), "This item's milestone choice is already claimed."));
            return;
        }
        if (!mastery.hasRewardChoiceAvailable(item, milestone)) {
            inventory.setItem(firstSlot, button(Material.BOOK,
                    legacy(NamedTextColor.GRAY, "") + "Level " + milestone + " milestone",
                    "Reach mastery level " + milestone + " to unlock this choice."));
            return;
        }
        List<com.platinum.core.item.EquipmentMasteryService.RewardChoice> choices =
                mastery.rewardChoices(item, milestone);
        if (choices.isEmpty()) {
            inventory.setItem(firstSlot, button(Material.BOOK,
                    legacy(NamedTextColor.GRAY, "") + "No compatible choices",
                    "Existing enchantments prevent the available milestone options."));
            return;
        }
        int[] slots = {firstSlot, secondSlot};
        for (int i = 0; i < choices.size() && i < slots.length; i++) {
            var choice = choices.get(i);
            inventory.setItem(slots[i], button(Material.ENCHANTED_BOOK,
                    legacy(NamedTextColor.GOLD, "") + choice.displayName(),
                    "Level " + milestone + " reward",
                    "Click to apply " + choice.displayName() + " I to this item."));
        }
    }

    private void handleEquipmentMasteryRewardClick(Player player, int returnTarget,
                                                    String itemKey, int slot) {
        if (slot == BOTTOM_BACK_SLOT) {
            openEquipmentMastery(player, returnTarget);
            return;
        }
        int milestone = slot == 11 || slot == 12 ? 5 : slot == 14 || slot == 15 ? 10 : 0;
        if (milestone == 0 || itemKey == null) return;
        int choiceIndex = slot == 11 || slot == 14 ? 0 : 1;
        ItemStack item = equipmentMasteryItem(player, itemKey);
        var module = plugin.getEquipmentMasteryModule();
        if (module == null || !module.service().enabled()) {
            unavailable(player, "Equipment mastery is currently disabled.");
            return;
        }
        var mastery = module.service();
        List<com.platinum.core.item.EquipmentMasteryService.RewardChoice> choices =
                mastery.rewardChoices(item, milestone);
        if (choiceIndex >= choices.size()) return;
        var choice = choices.get(choiceIndex);
        if (!mastery.chooseReward(item, milestone, choice.enchantmentId())) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "That enchantment choice is no longer available.");
            openEquipmentMasteryRewards(player, returnTarget, itemKey);
            return;
        }
        setEquipmentMasteryItem(player, itemKey, item);
        player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Mastery reward applied: "
                + choice.displayName() + " I.");
        openEquipmentMastery(player, returnTarget);
    }

    private ItemStack equipmentMasteryItem(Player player, String itemKey) {
        return switch (itemKey) {
            case "main-hand" -> player.getInventory().getItemInMainHand();
            case "off-hand" -> player.getInventory().getItemInOffHand();
            case "helmet" -> player.getInventory().getHelmet();
            case "chestplate" -> player.getInventory().getChestplate();
            case "leggings" -> player.getInventory().getLeggings();
            case "boots" -> player.getInventory().getBoots();
            default -> null;
        };
    }

    private void setEquipmentMasteryItem(Player player, String itemKey, ItemStack item) {
        switch (itemKey) {
            case "main-hand" -> player.getInventory().setItemInMainHand(item);
            case "off-hand" -> player.getInventory().setItemInOffHand(item);
            case "helmet" -> player.getInventory().setHelmet(item);
            case "chestplate" -> player.getInventory().setChestplate(item);
            case "leggings" -> player.getInventory().setLeggings(item);
            case "boots" -> player.getInventory().setBoots(item);
            default -> { }
        }
    }

    private void openSkills(Player player) {
        openSkills(player, 0);
    }

    /** Parent route: 0 = progression hub, 1 = profile, 2 = Character overview. */
    private void openSkills(Player player, int returnTarget) {
        if (!moduleEnabled("skills") || !moduleEnabled("profiles")) {
            unavailable(player, "Skills are currently unavailable.");
            return;
        }
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Your Platinum profile is not loaded yet.");
            return;
        }
        Inventory inventory = createInventory(MenuPage.SKILLS, returnTarget, legacy(NamedTextColor.DARK_AQUA, "") + "Platinum Skills");
        inventory.setItem(4, button(Material.ENCHANTED_BOOK,
                legacy(NamedTextColor.AQUA, "") + "Skill Progress",
                "Each skill has its own level and XP track.",
                "Jobs & Professions is a separate main-menu destination."));
        var service = plugin.getSkillProgressionModule().service();
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 23, 24};
        int index = 0;
        for (String skill : service.skills().stream().sorted().toList()) {
            if (index >= slots.length) break;
            var definition = service.definition(skill);
            var snapshot = service.snapshot(profile, skill);
            String progress = progressBar(snapshot.percentComplete());
            inventory.setItem(slots[index++], button(skillIcon(skill),
                    legacy(NamedTextColor.GOLD, "") + definition.displayName(),
                    legacy(NamedTextColor.GRAY, "") + definition.category().name(),
                    legacy(NamedTextColor.GRAY, "") + "Level " + snapshot.level(),
                    legacy(NamedTextColor.GRAY, "") + "Total XP: " + snapshot.totalExperience(),
                    progress,
                    snapshot.maximumLevelReached() ? legacy(NamedTextColor.GREEN, "") + "Maximum level"
                            : legacy(NamedTextColor.YELLOW, "").toString() + snapshot.experienceRemaining() + " XP to next level",
                    legacy(NamedTextColor.AQUA, "") + "Click for skill details"));
        }
        boolean masteryAvailable = moduleEnabled("equipment-mastery")
                && plugin.getEquipmentMasteryModule() != null
                && plugin.getEquipmentMasteryModule().service().enabled();
        inventory.setItem(25, button(masteryAvailable ? Material.NETHERITE_SWORD : Material.GRAY_STAINED_GLASS_PANE,
                legacy(masteryAvailable ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.GRAY, "")
                        + "Equipment Mastery",
                "Track the individual XP and levels of your tools, weapons and armour.",
                "Choose permanent enchantment rewards at mastery levels 5 and 10.",
                masteryAvailable ? "Click to inspect your equipped gear."
                        : "Equipment Mastery is currently unavailable."));
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", returnTarget == 2 ? "Return to Character." : returnTarget == 1 ? "Return to your profile." : "Return to Skills & Progression."));
        player.openInventory(inventory);
    }

    private void handleSkillsClick(Player player, int returnTarget, int slot) {
        if (slot == 25) { openEquipmentMastery(player, returnTarget); return; }
        if (slot == BOTTOM_BACK_SLOT) { openCharacterParent(player, returnTarget); return; }
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 23, 24};
        int index = -1;
        for (int i = 0; i < slots.length; i++) if (slots[i] == slot) { index = i; break; }
        if (index < 0 || !moduleEnabled("skills") || !moduleEnabled("profiles")) return;
        var skills = plugin.getSkillProgressionModule().service().skills().stream().sorted().toList();
        if (index >= skills.size()) return;
        openSkillDetail(player, skills.get(index), returnTarget);
    }

    private void openSkillDetail(Player player, String skillId, int returnTarget) {
        PlayerProfile profile = loadedProfile(player);
        if (profile == null || !moduleEnabled("skills")) {
            unavailable(player, "Your skill profile is not ready.");
            return;
        }
        var service = plugin.getSkillProgressionModule().service();
        if (!service.contains(skillId)) {
            unavailable(player, "That skill is no longer available.");
            return;
        }
        var snapshot = service.snapshot(profile, skillId);
        var definition = service.definition(skillId);
        Inventory inventory = createInventory(MenuPage.SKILL_DETAIL, returnTarget,
                legacy(NamedTextColor.DARK_PURPLE, "") + definition.displayName(),
                MENU_SIZE, skillId);
        List<String> details = new ArrayList<>();
        String categoryName = switch (definition.category()) {
            case COMBAT -> "Combat";
            case GATHERING -> "Gathering";
            case CRAFTING -> "Crafting";
            case MOVEMENT -> "Movement";
            case GENERAL -> "General";
        };
        details.add(legacy(NamedTextColor.GRAY, "") + "Category: " + categoryName);
        details.add(legacy(NamedTextColor.GRAY, "") + "XP curve: " + definition.baseXpPerLevel()
                + " base + " + definition.incrementPerLevel() + " per level");
        details.add(legacy(NamedTextColor.GRAY, "") + "Maximum level: " + definition.maximumLevel());
        if (!definition.linkedAttributes().isEmpty()) {
            details.add(legacy(NamedTextColor.AQUA, "") + "Linked attributes: "
                    + definition.linkedAttributes().stream().sorted()
                        .map(com.platinum.core.profile.CharacterBuildDisplayLabels::attributeName)
                        .collect(java.util.stream.Collectors.joining(", ")));
        }
        if (!definition.attributeBonusesPerLevel().isEmpty()) {
            details.add(legacy(NamedTextColor.AQUA, "") + "Character bonuses earned per level after level 1:");
            definition.attributeBonusesPerLevel().entrySet().stream().sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> details.add(legacy(NamedTextColor.GRAY, "") + com.platinum.core.profile.CharacterBuildDisplayLabels.attributeName(entry.getKey())
                            + ": +" + String.format(java.util.Locale.ROOT, "%.3f", entry.getValue())));
        }
        if (!definition.rewardSourceIds().isEmpty()) {
            details.add(legacy(NamedTextColor.AQUA, "") + "How to earn this skill XP:");
            definition.rewardSourceIds().stream().sorted().forEach(source ->
                    details.add(legacy(NamedTextColor.GRAY, "") + "• "
                            + com.platinum.core.profile.SkillRewardSourceLabels.describe(source)));
        }
        details.add(legacy(NamedTextColor.GRAY, "") + "Current level: " + snapshot.level());
        details.add(legacy(NamedTextColor.GRAY, "") + "Total skill XP: " + snapshot.totalExperience());
        details.add(legacy(NamedTextColor.GRAY, "") + progressBar(snapshot.percentComplete()));
        details.add(snapshot.maximumLevelReached() ? legacy(NamedTextColor.GREEN, "") + "Maximum level reached"
                : legacy(NamedTextColor.YELLOW, "").toString() + snapshot.experienceRemaining() + " XP to next level");
        details.add(legacy(NamedTextColor.GRAY, "") + "Skill XP is awarded by supported gameplay actions.");
        inventory.setItem(13, button(Material.EXPERIENCE_BOTTLE,
                legacy(NamedTextColor.GOLD, "") + "Skill Progress", details.toArray(String[]::new)));
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to all skills."));
        player.openInventory(inventory);
    }

    private void openProfessions(Player player) {
        openProfessions(player, 0);
    }

    private void openProfessions(Player player, int returnTarget) {
        if (!moduleEnabled("professions") || !plugin.getProfessionModule().enabled() || !moduleEnabled("profiles")) {
            unavailable(player, "Professions are currently unavailable.");
            return;
        }
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Your Platinum profile is not loaded yet.");
            return;
        }
        var service = plugin.getProfessionModule().service();
        Inventory inventory = createInventory(MenuPage.PROFESSIONS, returnTarget, legacy(NamedTextColor.DARK_GREEN, "") + "Jobs & Professions");
        boolean requireActiveJob = plugin.getConfig().getBoolean("core.professions.require-active-job", false);
        inventory.setItem(4, button(Material.ANVIL,
                legacy(NamedTextColor.GREEN, "") + "Your Active Job: " + (service.activeJob(profile).isEmpty()
                        ? "None" : com.platinum.core.profession.ProfessionProgressionLabels.displayName(service.activeJob(profile))),
                requireActiveJob ? "Cash rewards require your selected active job."
                        : "Cash rewards are automatic; you do not need to select a job.",
                "Selecting one job gives it a 25% profession XP bonus.",
                "Only one active job can be selected at a time.",
                "Your profession levels and XP are kept when changing jobs."));
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 23, 24, 26};
        int index = 0;
        for (String profession : service.professions().stream().sorted().toList()) {
            if (index >= slots.length) break;
            var snapshot = service.snapshot(profile, profession);
            String activeJob = service.activeJob(profile);
            boolean active = profession.equals(activeJob);
            inventory.setItem(slots[index++], button(professionIcon(profession),
                    (active ? legacy(NamedTextColor.GREEN, "") : legacy(NamedTextColor.GOLD, ""))
                            + com.platinum.core.profession.ProfessionProgressionLabels.displayName(profession),
                    active ? legacy(NamedTextColor.GREEN, "") + "Selected active job" : legacy(NamedTextColor.YELLOW, "") + "Click to select as your active job",
                    legacy(NamedTextColor.GRAY, "") + "How to earn XP: "
                            + com.platinum.core.profession.ProfessionProgressionLabels.activity(profession),
                    legacy(NamedTextColor.GRAY, "") + "Level " + snapshot.level(),
                    legacy(NamedTextColor.GRAY, "") + "Total XP: " + snapshot.totalExperience(),
                    legacy(NamedTextColor.GREEN, "") + "Cash reward: $" + plugin.getConfig().getDouble("core.professions.money-payouts." + profession, 1.0D),
                    legacy(NamedTextColor.GRAY, "") + "Daily cap: $" + plugin.getConfig().getDouble("core.professions.money-daily-caps." + profession, 100.0D),
                    progressBar(snapshot.percentComplete()),
                    snapshot.maximumLevelReached() ? legacy(NamedTextColor.GREEN, "") + "Maximum level"
                            : legacy(NamedTextColor.YELLOW, "").toString() + snapshot.experienceRemaining() + " XP to next level",
                    legacy(NamedTextColor.GRAY, "") + "Active job earns a 25% XP bonus (minimum +1)."));
        }
        inventory.setItem(25, button(Material.BARRIER, legacy(NamedTextColor.RED, "") + "Clear Active Job",
                service.activeJob(profile).isEmpty() ? "No active job is selected."
                        : "Current: " + com.platinum.core.profession.ProfessionProgressionLabels.displayName(service.activeJob(profile)),
                "Requires confirmation; profession XP is kept."));
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back",
                returnTarget == 2 ? "Return to Character." : "Return to Skills & Progression."));
        player.openInventory(inventory);
    }

    private void handleProfessionsClick(Player player, int returnTarget, int slot) {
        if (slot == BOTTOM_BACK_SLOT) { openCharacterParent(player, returnTarget); return; }
        if (slot == 25) {
            Inventory confirm = createInventory(MenuPage.PROFESSION_JOB_CONFIRM, returnTarget,
                    legacy(NamedTextColor.DARK_RED, "") + "Clear Active Job?");
            confirm.setItem(11, button(Material.RED_CONCRETE, legacy(NamedTextColor.RED, "") + "Confirm Clear",
                    "Remove active job selection; keep all profession XP."));
            confirm.setItem(15, button(Material.LIME_CONCRETE, legacy(NamedTextColor.GREEN, "") + "Cancel"));
            confirm.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back"));
            player.openInventory(confirm);
            return;
        }
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 23, 24, 26};
        int index = -1;
        for (int i = 0; i < slots.length; i++) if (slots[i] == slot) { index = i; break; }
        if (index < 0 || !moduleEnabled("professions") || !moduleEnabled("profiles")) return;
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) { unavailable(player, "Your profession profile is not ready."); return; }
        var professions = plugin.getProfessionModule().service().professions().stream().sorted().toList();
        if (index >= professions.size()) return;
        String selected = professions.get(index);
        String previousActiveJob = plugin.getProfessionModule().service().activeJob(profile);
        if (plugin.getProfessionModule().service().selectActiveJob(profile, selected)) {
            try {
                plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
                player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Active job selected: " + selected + ".");
            } catch (java.io.IOException failure) {
                if (previousActiveJob.isEmpty()) {
                    plugin.getProfessionModule().service().clearActiveJob(profile, true);
                }
                player.sendMessage(legacy(NamedTextColor.RED, "") + "Could not save your active job. Please try again.");
                plugin.getLogger().warning("[Professions] Could not save active job for "
                        + player.getUniqueId() + ": " + failure.getMessage());
            }
        } else {
            player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "Your active job is already set. Use a confirmed respec to change your build.");
        }
        openProfessions(player, returnTarget);
    }

    private void handleProfessionJobConfirmClick(Player player, int returnTarget, int slot) {
        if (slot == 15 || slot == BOTTOM_BACK_SLOT) { openProfessions(player, returnTarget); return; }
        if (slot != 11 || !moduleEnabled("professions") || !moduleEnabled("profiles")) return;
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) { unavailable(player, "Your profession profile is not ready."); return; }
        var service = plugin.getProfessionModule().service();
        String previous = service.activeJob(profile);
        if (previous.isEmpty()) { openProfessions(player, returnTarget); return; }
        if (!service.clearActiveJob(profile, true)) { openProfessions(player, returnTarget); return; }
        try {
            plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
            player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Active job cleared. Your profession XP is unchanged.");
        } catch (java.io.IOException failure) {
            service.selectActiveJob(profile, previous);
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Could not save that change; your previous active job was restored.");
            plugin.getLogger().warning("[Professions] Could not save active job reset for "
                    + player.getUniqueId() + ": " + failure.getMessage());
        }
        openProfessions(player, returnTarget);
    }

    private void openCharacterParent(Player player, int returnTarget) {
        switch (returnTarget) {
            case 2 -> openCharacterBuild(player);
            case 1 -> openProfile(player);
            default -> openProgressionCategory(player);
        }
    }

    private static final int[] FORGE_UPGRADE_SLOTS = {10, 12, 14, 16, 19, 21, 23, 25};

    private void openForge(Player player) {
        Inventory inventory = createInventory(MenuPage.FORGE, legacy(NamedTextColor.DARK_PURPLE, "") + "Platinum Forge");
        var forge = plugin.getForgeModule();
        int index = 0;
        for (var upgrade : forge.registry().all()) {
            if (index >= FORGE_UPGRADE_SLOTS.length) break;
            List<String> lore = new ArrayList<>();
            lore.add(legacy(NamedTextColor.GRAY, "") + upgrade.category().name() + " • " + upgrade.rarity().name());
            lore.add(legacy(NamedTextColor.GRAY, "") + "Skill: " + (upgrade.requiredSkill().isBlank()
                    ? "None" : upgrade.requiredSkill() + " " + upgrade.requiredSkillLevel()));
            lore.add(legacy(NamedTextColor.GRAY, "") + "Currency: " + upgrade.currencyCost().toPlainString());
            upgrade.ingredients().forEach((material, amount) ->
                    lore.add(legacy(NamedTextColor.GRAY, "").toString() + amount + "x " + material));
            boolean available = upgrade.enabled() && forge.enabled();
            lore.add(available
                    ? legacy(NamedTextColor.GREEN, "") + "Click to review this upgrade"
                    : legacy(NamedTextColor.YELLOW, "") + "Blueprint only • Player upgrades are disabled");
            ItemStack entry = available
                    ? button(Material.SMITHING_TABLE,
                            legacy(NamedTextColor.GOLD, "") + upgrade.displayName(), lore.toArray(String[]::new))
                    : futureFeatureButton(upgrade.displayName(), lore.toArray(String[]::new));
            inventory.setItem(FORGE_UPGRADE_SLOTS[index++], entry);
        }
        if (index == 0) {
            inventory.setItem(13, button(Material.BARRIER, legacy(NamedTextColor.GRAY, "") + "No upgrade paths configured",
                    "Forge blueprints will appear here."));
        }
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to Economy & Trading."));
        player.openInventory(inventory);
    }

    private void handleForgeClick(Player player, int slot) {
        if (slot == BOTTOM_BACK_SLOT) {
            openEconomyCategory(player);
            return;
        }
        int[] slots = FORGE_UPGRADE_SLOTS;
        List<com.platinum.core.forge.ForgeUpgradeDefinition> upgrades =
                plugin.getForgeModule().registry().all().stream().toList();
        for (int index = 0; index < slots.length && index < upgrades.size(); index++) {
            if (slots[index] != slot) continue;
            var upgrade = upgrades.get(index);
            if (!plugin.getForgeModule().enabled() || !upgrade.enabled()) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "That Forge blueprint is not enabled yet.");
                openForge(player);
                return;
            }
            openForgeConfirmation(player, index, upgrade);
            return;
        }
    }

    private void openForgeConfirmation(Player player, int upgradeIndex,
                                        com.platinum.core.forge.ForgeUpgradeDefinition upgrade) {
        Inventory inventory = createInventory(MenuPage.FORGE_CONFIRM, upgradeIndex,
                legacy(NamedTextColor.DARK_PURPLE, "") + "Confirm Forge Upgrade");
        List<String> details = new ArrayList<>();
        details.add(legacy(NamedTextColor.GRAY, "") + upgrade.displayName());
        details.add(legacy(NamedTextColor.GRAY, "") + "Path: " + upgrade.pathId());
        details.add(legacy(NamedTextColor.GRAY, "") + "Tier: " + upgrade.fromTier() + " → " + upgrade.toTier());
        details.add(legacy(NamedTextColor.GRAY, "") + "Currency: " + upgrade.currencyCost().toPlainString());
        details.add(legacy(NamedTextColor.GRAY, "") + "Platinum XP: " + upgrade.experienceCost());
        upgrade.ingredients().forEach((material, amount) ->
                details.add(legacy(NamedTextColor.GRAY, "").toString() + amount + "x " + material));
        if (!upgrade.requiredSkill().isBlank()) {
            details.add(legacy(NamedTextColor.GRAY, "") + "Required skill: " + upgrade.requiredSkill()
                    + " level " + upgrade.requiredSkillLevel());
        }
        inventory.setItem(13, button(Material.SMITHING_TABLE, legacy(NamedTextColor.GOLD, "") + upgrade.displayName(),
                details.toArray(String[]::new)));
        inventory.setItem(11, button(Material.LIME_CONCRETE, legacy(NamedTextColor.GREEN, "") + "Confirm Upgrade",
                "Consume the listed materials and currency."));
        inventory.setItem(15, button(Material.RED_CONCRETE, legacy(NamedTextColor.RED, "") + "Cancel",
                "Return to the Forge without spending anything."));
        player.openInventory(inventory);
    }

    private void handleForgeConfirmationClick(Player player, int upgradeIndex, int slot) {
        if (slot == 15) {
            openForge(player);
            return;
        }
        if (slot != 11) return;
        List<com.platinum.core.forge.ForgeUpgradeDefinition> upgrades =
                plugin.getForgeModule().registry().all().stream().toList();
        if (upgradeIndex < 0 || upgradeIndex >= upgrades.size()) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "That Forge selection is no longer available.");
            openForge(player);
            return;
        }
        var upgrade = upgrades.get(upgradeIndex);
        var result = plugin.getForgeModule().transactions().upgrade(player, upgrade);
        player.sendMessage(result.successful() ? legacy(NamedTextColor.GREEN, "") + result.message()
                : legacy(NamedTextColor.RED, "") + result.message());
        openForge(player);
    }

    private void openSurvival(Player player) {
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Your Platinum profile is not loaded yet.");
            return;
        }
        Inventory inventory = createInventory(MenuPage.SURVIVAL, legacy(NamedTextColor.DARK_GREEN, "") + "Platinum Survival");
        var survival = plugin.getSurvivalModule();
        boolean thirstEnabled = survival == null || survival.isFeatureEnabled("thirst");
        boolean staminaEnabled = survival == null || survival.isFeatureEnabled("stamina");
        boolean temperatureEnabled = survival == null || survival.isFeatureEnabled("temperature");
        boolean injuriesEnabled = survival == null || survival.isFeatureEnabled("injuries");
        boolean foodIllnessEnabled = survival == null || survival.isFeatureEnabled("food-illness");
        boolean eventsEnabled = survival == null || survival.isFeatureEnabled("world-events");
        inventory.setItem(10, button(thirstEnabled ? Material.POTION : Material.GRAY_STAINED_GLASS_PANE,
                legacy(NamedTextColor.AQUA, "") + "Hydration",
                thirstEnabled ? legacy(NamedTextColor.GRAY, "") + "Thirst: " + Math.round(profile.statistic("survival.thirst")) + "%"
                        : legacy(NamedTextColor.RED, "") + "Disabled by server configuration.",
                legacy(NamedTextColor.GRAY, "") + "Drink clean water to recover."));
        inventory.setItem(12, button(staminaEnabled ? Material.SUGAR : Material.GRAY_STAINED_GLASS_PANE,
                legacy(NamedTextColor.YELLOW, "") + "Stamina",
                staminaEnabled ? legacy(NamedTextColor.GRAY, "") + "Stamina: " + (survival == null ? Math.round(profile.statistic("survival.stamina")) : survival.staminaPercent(profile)) + "%"
                        : legacy(NamedTextColor.RED, "") + "Disabled by server configuration.",
                legacy(NamedTextColor.GRAY, "") + "Sprinting consumes stamina."));
        inventory.setItem(14, button(temperatureEnabled ? Material.CLOCK : Material.GRAY_STAINED_GLASS_PANE,
                legacy(NamedTextColor.GOLD, "") + "Body Temperature",
                temperatureEnabled ? legacy(NamedTextColor.GRAY, "") + "Temperature: " + String.format(java.util.Locale.ROOT, "%.1f°C", profile.statistic("survival.temperature"))
                        : legacy(NamedTextColor.RED, "") + "Disabled by server configuration.",
                legacy(NamedTextColor.GRAY, "") + "Seek shelter from extreme conditions."));
        List<String> injuryLore = new ArrayList<>();
        if (injuriesEnabled) {
            injuryLore.add(legacy(NamedTextColor.GRAY, "") + "Bleeding: " + condition(profile, "survival.bleeding"));
            injuryLore.add(legacy(NamedTextColor.GRAY, "") + "Broken leg: " + condition(profile, "survival.fracture"));
            injuryLore.add(legacy(NamedTextColor.GRAY, "") + "Broken arm: " + condition(profile, "survival.broken_arm"));
            injuryLore.add(legacy(NamedTextColor.GRAY, "") + "Sprain: " + condition(profile, "survival.sprain"));
            injuryLore.add(legacy(NamedTextColor.GRAY, "") + "Infection: " + condition(profile, "survival.infection"));
            injuryLore.add(legacy(NamedTextColor.GRAY, "") + "Concussion: " + condition(profile, "survival.concussion"));
        } else {
            injuryLore.add(legacy(NamedTextColor.RED, "") + "Disabled by server configuration.");
        }
        inventory.setItem(16, button(injuriesEnabled ? Material.RED_DYE : Material.GRAY_STAINED_GLASS_PANE,
                legacy(NamedTextColor.RED, "") + "Injuries & Conditions", injuryLore.toArray(String[]::new)));
        boolean bloodMoon = survival != null && survival.isBloodMoonActive(player.getWorld());
        boolean acidRain = survival != null && survival.isAcidRainActive(player.getWorld());
        inventory.setItem(18, button(foodIllnessEnabled ? Material.ROTTEN_FLESH : Material.GRAY_STAINED_GLASS_PANE,
                legacy(NamedTextColor.DARK_GREEN, "") + "Food Illness",
                foodIllnessEnabled ? legacy(NamedTextColor.GRAY, "") + "Status: " + condition(profile, "survival.food_poisoning")
                        : legacy(NamedTextColor.RED, "") + "Disabled by server configuration.",
                legacy(NamedTextColor.GRAY, "") + "Unsafe food can cause temporary illness."));
        inventory.setItem(19, button(eventsEnabled ? Material.REDSTONE_TORCH : Material.GRAY_STAINED_GLASS_PANE,
                legacy(NamedTextColor.DARK_RED, "") + "Blood Moon",
                !eventsEnabled ? legacy(NamedTextColor.RED, "") + "Disabled by server configuration."
                        : bloodMoon ? legacy(NamedTextColor.RED, "") + "ACTIVE • Hostile mobs are empowered"
                        : legacy(NamedTextColor.GRAY, "") + "Inactive • Watch the night sky."));
        inventory.setItem(21, button(eventsEnabled ? Material.WATER_BUCKET : Material.GRAY_STAINED_GLASS_PANE,
                legacy(NamedTextColor.GREEN, "") + "Acid Rain",
                !eventsEnabled ? legacy(NamedTextColor.RED, "") + "Disabled by server configuration."
                        : acidRain ? legacy(NamedTextColor.RED, "") + "ACTIVE • Take shelter immediately"
                        : legacy(NamedTextColor.GRAY, "") + "Inactive • Shelter protects you during storms."));
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Player & Profile."));
        player.openInventory(inventory);
    }

    private String condition(PlayerProfile profile, String key) {
        return profile.statistic(key) > 0.0D ? legacy(NamedTextColor.RED, "") + "Active" : legacy(NamedTextColor.GREEN, "") + "Clear";
    }

    private void openProgress(Player player) {
        openProgress(player, false);
    }

    private void openProgress(Player player, boolean returnToProfile) {
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Your Platinum profile is not loaded yet.");
            return;
        }
        var snapshot = plugin.getProgressionService().snapshot(profile);
        Inventory inventory = createInventory(MenuPage.PROGRESSION, returnToProfile ? 1 : 0, legacy(NamedTextColor.GOLD, "") + "Platinum Progression");
        String bar = progressBar(snapshot.percentComplete());
        List<String> lore = new ArrayList<>();
        lore.add(legacy(NamedTextColor.GRAY, "") + "Level " + snapshot.level());
        lore.add(legacy(NamedTextColor.GRAY, "") + "Total XP: " + snapshot.totalExperience());
        lore.add(legacy(NamedTextColor.GRAY, "") + bar);
        if (snapshot.maximumLevelReached()) {
            lore.add(legacy(NamedTextColor.GREEN, "") + "Maximum level reached.");
        } else {
            lore.add(legacy(NamedTextColor.YELLOW, "").toString() + snapshot.experienceIntoLevel() + " / "
                    + (snapshot.experienceIntoLevel() + snapshot.experienceRemaining()) + " XP");
            lore.add(legacy(NamedTextColor.GRAY, "").toString() + snapshot.experienceRemaining() + " XP to next level");
        }
        inventory.setItem(13, button(Material.EXPERIENCE_BOTTLE,
                legacy(NamedTextColor.GOLD, "") + "Your Progress", lore.toArray(String[]::new)));
        inventory.setItem(BOTTOM_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", returnToProfile ? "Return to your profile." : "Return to Skills & Progression."));
        player.openInventory(inventory);
    }

    private boolean moduleEnabled(String id) {
        return plugin.getModuleRegistry() != null
                && plugin.getModuleRegistry().stateOf(id) == ModuleState.ENABLED;
    }

    private void unavailable(Player player, String reason) {
        player.sendMessage(legacy(NamedTextColor.YELLOW, "") + reason);
        openMain(player);
    }

    private boolean tradingEnabled() {
        return tradingUnavailableReason() == null;
    }

    private String tradingUnavailableReason() {
        if (!moduleEnabled("trade")) {
            return "Player trading is disabled because its service module is unavailable.";
        }
        if (!plugin.getConfig().getBoolean("core.trade.escrow-verified", false)) {
            return "Player trading is not enabled: escrow and restart-recovery verification must be completed first.";
        }
        return null;
    }

    private Inventory createInventory(MenuPage page, String title) {
        return createInventory(page, 0, title);
    }

    private Inventory createInventory(MenuPage page, int pageIndex, String title) {
        return createInventory(page, pageIndex, title, MENU_SIZE);
    }

    private Inventory createInventory(MenuPage page, int pageIndex, String title, int size) {
        return createInventory(page, pageIndex, title, size, null);
    }

    private Inventory createInventory(MenuPage page, int pageIndex, String title, int size, String payload) {
        if (size < 9 || size > 54 || size % 9 != 0) {
            throw new IllegalArgumentException("Menu size must be a multiple of 9 between 9 and 54.");
        }
        MenuHolder holder = new MenuHolder(page, pageIndex, payload);
        Inventory inventory = Bukkit.createInventory(holder, size, component(title));
        holder.inventory = inventory;
        return inventory;
    }

    private ItemStack button(Material material, String title, String... descriptions) {
        // Grey stained glass is reserved for deliberately marked future
        // features. Disabled or unavailable features are left genuinely empty.
        if (material == null || material == Material.GRAY_STAINED_GLASS_PANE) return null;
        return createMenuButton(material, title, descriptions);
    }

    /** Shows a live action when ready, or a labelled non-interactive status when gated. */
    private ItemStack featureStatusButton(boolean available, Material material, String title, String... descriptions) {
        return available ? button(material, title, descriptions) : futureFeatureButton(title, descriptions);
    }

    /** Creates an explicitly labelled, non-interactive future-feature marker. */
    private ItemStack futureFeatureButton(String title, String... descriptions) {
        return createMenuButton(Material.GRAY_STAINED_GLASS_PANE,
                legacy(NamedTextColor.GRAY, "") + title, descriptions);
    }

    private ItemStack createMenuButton(Material material, String title, String... descriptions) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.customName(component(title));
        List<Component> lore = new ArrayList<>();
        for (String description : descriptions) {
            lore.add(component(description.startsWith("§") ? description : legacy(NamedTextColor.GRAY, "") + description));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static Material professionIcon(String profession) {
        return switch (profession.toLowerCase(java.util.Locale.ROOT)) {
            case "blacksmith" -> Material.ANVIL;
            case "engineer" -> Material.REDSTONE;
            case "chef" -> Material.COOKED_BEEF;
            case "alchemist" -> Material.BREWING_STAND;
            case "hunter" -> Material.BOW;
            case "farmer" -> Material.WHEAT;
            case "miner" -> Material.IRON_PICKAXE;
            case "fisher" -> Material.FISHING_ROD;
            case "merchant" -> Material.EMERALD;
            case "explorer" -> Material.COMPASS;
            case "forager" -> Material.OAK_SAPLING;
            case "woodcutter" -> Material.OAK_LOG;
            case "enchanting" -> Material.ENCHANTING_TABLE;
            default -> Material.EXPERIENCE_BOTTLE;
        };
    }

    private static Material skillIcon(String skill) {
        String id = skill.toLowerCase(java.util.Locale.ROOT);
        if (id.contains("min")) return Material.IRON_PICKAXE;
        if (id.contains("combat") || id.contains("attack")) return Material.IRON_SWORD;
        if (id.contains("farm") || id.contains("grow")) return Material.WHEAT;
        if (id.contains("fish")) return Material.FISHING_ROD;
        if (id.contains("craft")) return Material.CRAFTING_TABLE;
        if (id.contains("magic") || id.contains("enchant")) return Material.ENCHANTED_BOOK;
        if (id.contains("explor")) return Material.COMPASS;
        if (id.contains("surviv")) return Material.SHIELD;
        return Material.EXPERIENCE_BOTTLE;
    }

    private String progressBar(double percent) {
        int filled = (int) Math.round(Math.max(0.0D, Math.min(100.0D, percent)) / 10.0D);
        return legacy(NamedTextColor.GREEN, "") + "■".repeat(filled) + legacy(NamedTextColor.DARK_GRAY, "") + "■".repeat(10 - filled)
                + legacy(NamedTextColor.WHITE, "") + " " + Math.round(percent) + "%";
    }

    // Preserve the original 54-slot Platinum shop layout while keeping navigation
    // and page controls in their own dedicated bottom-row slots.
    private static final int[] SHOP_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int SHOP_PREVIOUS_SLOT = 45;
    private static final int SHOP_NEXT_SLOT = 53;
    private static final int SHOP_BACK_SLOT = MenuNavigationLayout.bottomCenterSlot(MENU_SIZE);
    private static final int SHOP_PAGE_SIZE = SHOP_SLOTS.length;

    private static final int[] MARKET_CATEGORY_SLOTS = {10, 11, 12, 13, 14, 15, 16, 17, 19, 20};
    private static final int[] MARKET_PRODUCT_SLOTS = {
            19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int MARKET_BACK_SLOT = MenuNavigationLayout.bottomCenterSlot(MENU_SIZE);
    private static final int MARKET_PREVIOUS_SLOT = 45;
    private static final int MARKET_NEXT_SLOT = 53;

    private void openTradePlayers(Player viewer, int page) {
        if (plugin.getModuleRegistry().stateOf("trade") != ModuleState.ENABLED) {
            viewer.sendMessage(legacy(NamedTextColor.RED, "") + "Player trading is currently disabled.");
            return;
        }
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        online.removeIf(candidate -> candidate.getUniqueId().equals(viewer.getUniqueId()));
        online.sort(java.util.Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        int safePage = Math.max(0, page);
        Inventory inventory = createInventory(MenuPage.TRADE_PLAYERS, safePage, legacy(NamedTextColor.DARK_PURPLE, "") + "Trade with a Player", 54);
        int start = safePage * 36;
        for (int index = start; index < Math.min(online.size(), start + 36); index++) {
            Player target = online.get(index);
            inventory.setItem(index - start, button(Material.PLAYER_HEAD, legacy(NamedTextColor.AQUA, "") + target.getName(), "Send a secure item-trade request."));
        }
        if (online.isEmpty()) inventory.setItem(22, button(Material.GRAY_DYE, legacy(NamedTextColor.GRAY, "") + "No other players online", "Another player must be online to trade."));
        if (safePage > 0) inventory.setItem(45, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous page"));
        if (start + 36 < online.size()) inventory.setItem(53, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Next page"));
        inventory.setItem(47, button(Material.WRITABLE_BOOK, legacy(NamedTextColor.GOLD, "") + "My Sent Requests",
                "Review or cancel invitations you have sent."));
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Community."));
        viewer.openInventory(inventory);
    }

    private void handleTradePlayerClick(Player viewer, int page, int slot) {
        if (slot == 49) { openCommunityCategory(viewer); return; }
        if (slot == 47) { openSentTradeRequests(viewer, 0); return; }
        if (slot == 45 && page > 0) { openTradePlayers(viewer, page - 1); return; }
        if (slot == 53) { openTradePlayers(viewer, page + 1); return; }
        if (slot < 0 || slot >= 36) return;
        ItemStack selected = viewer.getOpenInventory().getTopInventory().getItem(slot);
        if (selected == null || !selected.hasItemMeta() || !selected.getItemMeta().hasDisplayName()) return;
        String targetName = plainText(selected.getItemMeta().displayName());
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null || target.getUniqueId().equals(viewer.getUniqueId())) {
            viewer.sendMessage(legacy(NamedTextColor.RED, "") + "That player is no longer available.");
            openTradePlayers(viewer, page);
            return;
        }
        if (plugin.getTradeModule().service().request(viewer, target)) viewer.closeInventory();
        else viewer.sendMessage(legacy(NamedTextColor.RED, "") + "A trade could not be started. One of you may already be trading.");
    }

    private void openTradeRequests(Player player, int page) {
        if (plugin.getModuleRegistry().stateOf("trade") != ModuleState.ENABLED) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Player trading is currently disabled.");
            openMain(player);
            return;
        }
        var service = plugin.getTradeModule().service();
        List<com.platinum.core.trade.PlayerTradeService.IncomingRequest> requests =
                service.incomingRequests(player.getUniqueId());
        int safePage = Math.max(0, page);
        Inventory inventory = createInventory(MenuPage.TRADE_REQUESTS, safePage,
                legacy(NamedTextColor.DARK_PURPLE, "") + "Incoming Trade Requests", 54);
        int start = safePage * 36;
        for (int index = start; index < Math.min(requests.size(), start + 36); index++) {
            var request = requests.get(index);
            long seconds = Math.max(0L, (request.expiresAt() - System.currentTimeMillis() + 999L) / 1000L);
            inventory.setItem(index - start, button(Material.PLAYER_HEAD,
                    legacy(NamedTextColor.AQUA, "") + request.requesterName(),
                    "Wants to trade items with you.",
                    legacy(NamedTextColor.YELLOW, "") + "Expires in " + seconds + " seconds",
                    "Click to accept or decline."));
        }
        if (requests.isEmpty()) inventory.setItem(22, button(Material.GRAY_DYE,
                legacy(NamedTextColor.GRAY, "") + "No incoming requests",
                "New invitations will appear here."));
        if (safePage > 0) inventory.setItem(45, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous page"));
        if (start + 36 < requests.size()) inventory.setItem(53, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Next page"));
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Community."));
        player.openInventory(inventory);
    }

    private void handleTradeRequestClick(Player player, int page, int slot) {
        if (slot == 49) { openCommunityCategory(player); return; }
        if (slot == 45 && page > 0) { openTradeRequests(player, page - 1); return; }
        if (slot == 53) { openTradeRequests(player, page + 1); return; }
        if (slot < 0 || slot >= 36) return;
        List<com.platinum.core.trade.PlayerTradeService.IncomingRequest> requests =
                plugin.getTradeModule().service().incomingRequests(player.getUniqueId());
        int index = page * 36 + slot;
        if (index < 0 || index >= requests.size()) {
            openTradeRequests(player, page);
            return;
        }
        var request = requests.get(index);
        openTradeRequestDecision(player, request.requesterId(), request.requesterName());
    }

    private void openSentTradeRequests(Player player, int page) {
        var service = plugin.getTradeModule().service();
        List<com.platinum.core.trade.PlayerTradeService.OutgoingRequest> requests =
                service.outgoingRequests(player.getUniqueId());
        int safePage = Math.max(0, page);
        Inventory inventory = createInventory(MenuPage.TRADE_SENT_REQUESTS, safePage,
                legacy(NamedTextColor.DARK_PURPLE, "") + "My Sent Trade Requests", 54);
        int start = safePage * 36;
        for (int index = start; index < Math.min(requests.size(), start + 36); index++) {
            var request = requests.get(index);
            long seconds = Math.max(0L, (request.expiresAt() - System.currentTimeMillis() + 999L) / 1000L);
            inventory.setItem(index - start, button(Material.PLAYER_HEAD,
                    legacy(NamedTextColor.AQUA, "") + request.targetName(),
                    "Invitation is awaiting a response.",
                    legacy(NamedTextColor.YELLOW, "") + "Expires in " + seconds + " seconds",
                    "Click to cancel this request."));
        }
        if (requests.isEmpty()) inventory.setItem(22, button(Material.GRAY_DYE,
                legacy(NamedTextColor.GRAY, "") + "No sent requests", "Invitations you send will appear here."));
        if (safePage > 0) inventory.setItem(45, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous page"));
        if (start + 36 < requests.size()) inventory.setItem(53, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Next page"));
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back", "Return to player trading."));
        player.openInventory(inventory);
    }

    private void handleSentTradeRequestClick(Player player, int page, int slot) {
        if (slot == 49) { openTradePlayers(player, 0); return; }
        if (slot == 45 && page > 0) { openSentTradeRequests(player, page - 1); return; }
        if (slot == 53) { openSentTradeRequests(player, page + 1); return; }
        if (slot < 0 || slot >= 36) return;
        List<com.platinum.core.trade.PlayerTradeService.OutgoingRequest> requests =
                plugin.getTradeModule().service().outgoingRequests(player.getUniqueId());
        int index = page * 36 + slot;
        if (index < 0 || index >= requests.size()) {
            openSentTradeRequests(player, page);
            return;
        }
        var request = requests.get(index);
        if (plugin.getTradeModule().service().cancelRequest(player, request.targetId())) {
            player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Trade invitation cancelled.");
        } else {
            player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "That invitation is no longer pending.");
        }
        openSentTradeRequests(player, page);
    }

    private void openTradeRequestDecision(Player player, UUID requesterId, String requesterName) {
        Inventory inventory = createInventory(MenuPage.TRADE_REQUEST_DECISION, 0,
                legacy(NamedTextColor.DARK_PURPLE, "") + "Trade Invitation", 27, requesterId.toString());
        inventory.setItem(13, button(Material.PLAYER_HEAD, legacy(NamedTextColor.AQUA, "") + requesterName,
                "This player wants to trade items.",
                "No items move until both players confirm the trade."));
        inventory.setItem(11, button(Material.LIME_CONCRETE, legacy(NamedTextColor.GREEN, "") + "Accept Trade",
                "Open the shared trade window."));
        inventory.setItem(15, button(Material.RED_CONCRETE, legacy(NamedTextColor.RED, "") + "Decline",
                "Decline this invitation."));
        inventory.setItem(22, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to incoming requests."));
        player.openInventory(inventory);
    }

    private void handleTradeRequestDecision(Player player, String payload, int slot) {
        if (slot == 22) { openTradeRequests(player, 0); return; }
        if (slot != 11 && slot != 15) return;
        UUID requesterId;
        try {
            requesterId = UUID.fromString(payload);
        } catch (RuntimeException invalid) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "That trade invitation is no longer valid.");
            openTradeRequests(player, 0);
            return;
        }
        var service = plugin.getTradeModule().service();
        boolean successful = slot == 11
                ? service.accept(player, requesterId) : service.deny(player, requesterId);
        if (!successful) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "That invitation expired or is no longer available.");
            openTradeRequests(player, 0);
        } else if (slot == 15) {
            openTradeRequests(player, 0);
        }
    }

    private static final int[] MARKETPLACE_SLOTS = {
            10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43
    };

    private void openMarketplace(Player player, int page) {
        var market = plugin.getMarketplaceModule().service();
        List<com.platinum.core.marketplace.MarketplaceService.ListingView> listings = market.search("", "", 100);
        int pageCount = Math.max(1, (listings.size() + MARKETPLACE_SLOTS.length - 1) / MARKETPLACE_SLOTS.length);
        int safePage = Math.max(0, Math.min(page, pageCount - 1));
        Inventory inventory = createInventory(MenuPage.MARKETPLACE, safePage,
                legacy(NamedTextColor.DARK_GREEN, "") + "Player Marketplace • " + (safePage + 1) + "/" + pageCount, 54);
        int start = safePage * MARKETPLACE_SLOTS.length;
        for (int index = 0; index < MARKETPLACE_SLOTS.length && start + index < listings.size(); index++) {
            var listing = listings.get(start + index);
            ItemStack display = listing.item();
            ItemMeta meta = display.getItemMeta();
            if (meta != null) {
                List<Component> lore = meta.lore() == null
                        ? new ArrayList<>() : new ArrayList<>(meta.lore());
                lore.add(component(legacy(NamedTextColor.GOLD, "") + "Price: " + listing.price().toPlainString()));
                lore.add(component(legacy(NamedTextColor.GRAY, "") + "Seller: " + listing.sellerName()));
                lore.add(component(legacy(NamedTextColor.GRAY, "") + "Category: " + listing.category()));
                lore.add(component(legacy(NamedTextColor.DARK_GRAY, "") + "Listing: " + listing.id()));
                lore.add(component(legacy(NamedTextColor.YELLOW, "") + "Click to review purchase"));
                meta.lore(lore);
                display.setItemMeta(meta);
            }
            inventory.setItem(MARKETPLACE_SLOTS[index], display);
        }
        if (safePage > 0) inventory.setItem(45, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous"));
        if (safePage + 1 < pageCount) inventory.setItem(53, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Next"));
        inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back to Economy & Trading"));
        inventory.setItem(4, button(Material.BOOK, legacy(NamedTextColor.GOLD, "") + "Marketplace",
                "Browse active player listings.",
                "Purchases reserve the listing and use one atomic economy transfer.",
                "Items are delivered through your persistent mailbox.",
                "List an item: /platinum market list <price> [category] [hours]"));
        player.openInventory(inventory);
    }

    private void handleMarketplaceClick(Player player, int page, int slot) {
        if (slot == 49) { openEconomyCategory(player); return; }
        if (slot == 45) { openMarketplace(player, Math.max(0, page - 1)); return; }
        if (slot == 53) { openMarketplace(player, page + 1); return; }
        for (int index = 0; index < MARKETPLACE_SLOTS.length; index++) {
            if (MARKETPLACE_SLOTS[index] != slot) continue;
            List<com.platinum.core.marketplace.MarketplaceService.ListingView> listings =
                    plugin.getMarketplaceModule().service().search("", "", 100);
            int itemIndex = page * MARKETPLACE_SLOTS.length + index;
            if (itemIndex >= listings.size()) return;
            openMarketplaceConfirm(player, listings.get(itemIndex).id());
            return;
        }
    }

    private void openMarketplaceConfirm(Player player, String listingId) {
        var listing = plugin.getMarketplaceModule().service().search("", "", 100).stream()
                .filter(value -> value.id().equals(listingId)).findFirst().orElse(null);
        if (listing == null) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "That listing is no longer available.");
            openMarketplace(player, 0);
            return;
        }
        Inventory inventory = createInventory(MenuPage.MARKETPLACE_CONFIRM, 0,
                legacy(NamedTextColor.DARK_GREEN, "") + "Confirm Marketplace Purchase", 27, listingId);
        inventory.setItem(13, button(listing.item().getType(), legacy(NamedTextColor.GOLD, "").toString() + listing.item().getAmount()
                        + "x " + listing.item().getType(),
                "Seller: " + listing.sellerName(), "Price: " + listing.price().toPlainString(),
                "The item will be sent to your mailbox if inventory space is unavailable."));
        inventory.setItem(11, button(Material.LIME_CONCRETE, legacy(NamedTextColor.GREEN, "") + "Confirm Purchase",
                "Charge " + listing.price().toPlainString() + " once."));
        inventory.setItem(15, button(Material.RED_CONCRETE, legacy(NamedTextColor.RED, "") + "Cancel"));
        player.openInventory(inventory);
    }

    private void handleMarketplaceConfirm(Player player, String listingId, int slot) {
        if (slot == 15 || slot == 22) { openMarketplace(player, 0); return; }
        if (slot != 11 || listingId == null) return;
        var result = plugin.getMarketplaceModule().service().buyNow(player, listingId);
        player.sendMessage(result.successful() ? legacy(NamedTextColor.GREEN, "") + result.message()
                : legacy(NamedTextColor.RED, "") + result.message());
        openMarketplace(player, 0);
    }

    private void openVipEnderChest(Player player) {
        if (!plugin.getConfig().getBoolean("core.vip.ender-chest.enabled", true)) {
            unavailable(player, "The VIP Ender Chest feature is disabled.");
            return;
        }
        if (!plugin.getCapabilityService().allows(player, "vip.ender-chest")) {
            player.sendMessage(legacy(NamedTextColor.GOLD, "") + "VIP perk: the remote Ender Chest requires platinum.vip.");
            return;
        }
        player.openInventory(player.getEnderChest());
    }

    private void openAtlasJournal(Player player) {
        if (!plugin.getCapabilityService().allows(player, "explorer.atlas") || !moduleEnabled("explorer")) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "The World Atlas is unavailable to you.");
            return;
        }
        try {
            var explorer = plugin.getExplorerModule();
            var world = plugin.getWorldProfileContext(player);
            var records = explorer.discoveries().recordsForPlayer(player.getUniqueId()).stream()
                    .filter(record -> record.worldName().equalsIgnoreCase(world.worldName())
                            && record.profileId().equalsIgnoreCase(world.profile().id()))
                    .sorted(java.util.Comparator.comparing(com.platinum.core.explorer.DiscoveryRecord::discoveredAt).reversed())
                    .limit(28).toList();
            int waypointCount = explorer.waypointStore().list(
                    world.worldName(), world.profile().id(), player.getUniqueId()).size();
            Inventory inventory = createInventory(MenuPage.ATLAS, 0,
                    legacy(NamedTextColor.DARK_GREEN, "") + "World Atlas", 54);
            inventory.setItem(4, button(Material.COMPASS,
                    legacy(NamedTextColor.GOLD, "") + "Your Exploration Journal",
                    "World: " + world.worldName(), "Profile: " + world.profile().id(),
                    "Discoveries: " + records.size(), "Saved waypoints: " + waypointCount,
                    "Manage waypoints with /atlas waypoint add|list|remove|compass <name>."));
            int slot = 10;
            for (var record : records) {
                String display = explorer.landmarkCatalog().landmarks().stream()
                        .filter(item -> item.discoveryId().equalsIgnoreCase(record.discoveryId()))
                        .map(com.platinum.core.explorer.AtlasLandmark::displayName)
                        .findFirst().orElse(record.discoveryId());
                inventory.setItem(slot++, button(Material.MAP,
                        legacy(NamedTextColor.YELLOW, "") + display,
                        "Discovered: " + record.discoveredAt(),
                        "World: " + record.worldName()));
                if (slot == 17 || slot == 26 || slot == 35 || slot == 44) slot += 2;
            }
            inventory.setItem(49, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back to World & Adventure"));
            player.openInventory(inventory);
        } catch (RuntimeException unavailable) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "The World Atlas could not be opened. Your saved data was not changed.");
        }
    }

    private void handleAtlasClick(Player player, int slot) {
        if (slot == 49) openWorldCategory(player);
    }

    private void openSellInventory(Player player) {
        var shop = plugin.getShopModule().service();
        shop.recoverPending(player);
        Inventory inventory = createInventory(MenuPage.SELL_INVENTORY, 0,
                legacy(NamedTextColor.DARK_GREEN, "") + "Sell Items • Review & Confirm", 54);
        inventory.setItem(0, button(Material.CHEST, legacy(NamedTextColor.AQUA, "") + "Your Sell Basket",
                "Add items to the marked slots below.",
                "Drag items in, or shift-click to add a stack quickly.",
                "Basket entries are previews; originals stay in your inventory until confirmation."));
        inventory.setItem(2, button(Material.PAPER, legacy(NamedTextColor.YELLOW, "") + "How selling works",
                "Only items with a configured sell price are included.",
                "The total updates as you add or remove items.",
                "Unsellable items stay in your inventory."));
        inventory.setItem(4, button(Material.EMERALD, legacy(NamedTextColor.GREEN, "") + "Estimated total: $0.00",
                "Eligible items: 0", "Unsellable items: 0"));
        inventory.setItem(6, button(Material.BARREL, legacy(NamedTextColor.GRAY, "") + "Sell area",
                "Use slots 9–44 for items you want to sell."));
        inventory.setItem(8, button(Material.BOOK, legacy(NamedTextColor.LIGHT_PURPLE, "") + "Sale protection",
                "Your items stay yours until confirmation.",
                "Cancelling clears the preview; your items stay in your inventory."));
        inventory.setItem(SELL_BACK_SLOT, button(Material.ARROW,
                legacy(NamedTextColor.YELLOW, "") + "Back to Economy"));
        inventory.setItem(SELL_CONFIRM_SLOT, button(Material.LIME_DYE,
                legacy(NamedTextColor.GREEN, "") + "Confirm Sale",
                "Sell eligible items at the displayed total.",
                "Each product group is processed separately; any failure is reported."));
        inventory.setItem(SELL_CANCEL_SLOT, button(Material.BARRIER,
                legacy(NamedTextColor.RED, "") + "Cancel",
                "Close the page and clear the preview.",
                "Your original items remain in your inventory."));
        player.openInventory(inventory);
    }

    private void handleSellInventoryClick(InventoryClickEvent event, Player player) {
        Inventory top = event.getView().getTopInventory();
        if (event.getClickedInventory() == top) {
            int slot = event.getRawSlot();
            if (slot == SELL_BACK_SLOT) {
                event.setCancelled(true);
                player.closeInventory();
                scheduleTask(() -> {
                    if (player.isOnline()) openEconomyCategory(player);
                }, 0L);
                return;
            }
            if (slot == SELL_CONFIRM_SLOT) {
                event.setCancelled(true);
                restoreCursorToInventory(player, event.getCursor());
                event.getView().setCursor(null);
                confirmSell(player, top);
                return;
            }
            if (slot == SELL_CANCEL_SLOT) {
                event.setCancelled(true);
                player.closeInventory();
                return;
            }
            if (slot < SELL_FIRST_SLOT || slot > SELL_LAST_SLOT) {
                event.setCancelled(true);
                return;
            }
            event.setCancelled(true);
            ItemStack cursor = event.getCursor();
            if (cursor != null && !cursor.getType().isAir()) {
                previewIntoSellArea(top, player, cursor, cursor.getAmount(), true);
                restoreCursorToInventory(player, cursor);
                event.getView().setCursor(null);
            } else {
                // Basket entries are previews; removing one never removes the
                // corresponding original item from the player's inventory.
                top.setItem(slot, null);
            }
            scheduleSellRefresh(player, top);
            return;
        }

        if (event.getClickedInventory() == player.getInventory()) {
            if (event.isShiftClick()) {
                event.setCancelled(true);
                ItemStack source = event.getCurrentItem();
                if (source != null && !source.getType().isAir()) {
                    previewIntoSellArea(top, player, source, source.getAmount(), false);
                }
                scheduleSellRefresh(player, top);
                return;
            }
            if (!event.getClick().isLeftClick() && !event.getClick().isRightClick()) {
                event.setCancelled(true);
            }
            return;
        }
        event.setCancelled(true);
    }

    /**
     * Adds a preview copy to the basket. The real item stays in the player's
     * inventory until confirmation, so closing or interrupting the screen
     * cannot destroy staged items.
     */
    private void previewIntoSellArea(Inventory top, Player player, ItemStack source, int requested, boolean sourceIsCursor) {
        if (source == null || source.getType().isAir() || requested < 1) return;
        int available = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item != null && item.isSimilar(source)) available += item.getAmount();
        }
        ItemStack cursor = player.getItemOnCursor();
        if (sourceIsCursor) {
            available += source.getAmount();
        } else if (cursor != null && !cursor.getType().isAir() && cursor.isSimilar(source)) {
            available += cursor.getAmount();
        }
        int staged = 0;
        for (int slot = SELL_FIRST_SLOT; slot <= SELL_LAST_SLOT; slot++) {
            ItemStack item = top.getItem(slot);
            if (item != null && item.isSimilar(source)) staged += item.getAmount();
        }
        int remaining = Math.min(requested, Math.max(0, available - staged));
        if (remaining <= 0) {
            player.sendMessage(legacy(NamedTextColor.YELLOW, "")
                    + "That quantity is already in your sell basket.");
            return;
        }

        ItemStack preview = source.clone();
        preview.setAmount(Math.min(remaining, preview.getMaxStackSize()));
        int left = remaining;
        for (int slot = SELL_FIRST_SLOT; slot <= SELL_LAST_SLOT && left > 0; slot++) {
            ItemStack existing = top.getItem(slot);
            if (existing == null || existing.getType().isAir() || !existing.isSimilar(preview)) continue;
            int transfer = Math.min(existing.getMaxStackSize() - existing.getAmount(), left);
            if (transfer > 0) {
                existing.setAmount(existing.getAmount() + transfer);
                top.setItem(slot, existing);
                left -= transfer;
            }
        }
        for (int slot = SELL_FIRST_SLOT; slot <= SELL_LAST_SLOT && left > 0; slot++) {
            ItemStack existing = top.getItem(slot);
            if (existing != null && !existing.getType().isAir()) continue;
            int transfer = Math.min(preview.getMaxStackSize(), left);
            ItemStack placed = source.clone();
            placed.setAmount(transfer);
            top.setItem(slot, placed);
            left -= transfer;
        }
        if (left > 0) {
            player.sendMessage(legacy(NamedTextColor.YELLOW, "")
                    + "The sell basket is full; only part of that stack was added.");
        }
    }

    private void restoreCursorToInventory(Player player) {
        restoreCursorToInventory(player, null);
    }

    private void restoreCursorToInventory(Player player, ItemStack fallback) {
        ItemStack cursor = player.getItemOnCursor();
        if (cursor == null || cursor.getType().isAir()) cursor = fallback;
        if (cursor == null || cursor.getType().isAir()) return;
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(cursor.clone());
        player.setItemOnCursor(null);
        for (ItemStack leftover : leftovers.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), leftover);
        }
    }

    private void clearSellPreview(Inventory inventory) {
        for (int slot = SELL_FIRST_SLOT; slot <= SELL_LAST_SLOT; slot++) {
            inventory.setItem(slot, null);
        }
    }

    private void scheduleSellRefresh(Player player, Inventory inventory) {
        scheduleTask(() -> {
            if (player.isOnline() && player.getOpenInventory().getTopInventory() == inventory) {
                refreshSellInventory(player, inventory);
            }
        }, 0L);
    }

    private void refreshSellInventory(Player player, Inventory inventory) {
        var shop = plugin.getShopModule().service();
        Map<String, Integer> quantities = new java.util.LinkedHashMap<>();
        Map<String, com.platinum.core.shop.ShopService.ShopProduct> products = new java.util.LinkedHashMap<>();
        int eligible = 0;
        int unsellable = 0;
        for (int slot = SELL_FIRST_SLOT; slot <= SELL_LAST_SLOT; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType().isAir()) continue;
            var product = shop.saleProduct(player, stack);
            if (product == null) unsellable += stack.getAmount();
            else {
                eligible += stack.getAmount();
                quantities.merge(product.id(), stack.getAmount(), Integer::sum);
                products.putIfAbsent(product.id(), product);
            }
        }
        // Quote each product after grouping all staged stacks. This ensures
        // rounding is identical to the single grouped transaction on confirm.
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        for (var entry : quantities.entrySet()) {
            total = total.add(shop.saleValue(products.get(entry.getKey()), entry.getValue()));
        }
        inventory.setItem(4, button(Material.EMERALD,
                legacy(NamedTextColor.GREEN, "") + "Estimated total: $" + total.toPlainString(),
                "Eligible items: " + eligible,
                "Unsellable items: " + unsellable,
                "Your inventory is checked again at confirmation.",
                "If a quantity changed, that product will not be sold."));
        inventory.setItem(SELL_CONFIRM_SLOT, button(eligible > 0 ? Material.LIME_DYE : Material.GRAY_DYE,
                legacy(eligible > 0 ? NamedTextColor.GREEN : NamedTextColor.GRAY, "") + "Confirm Sale",
                "Eligible items: " + eligible,
                "Estimated payout: $" + total.toPlainString()));
    }

    private void confirmSell(Player player, Inventory inventory) {
        var shop = plugin.getShopModule().service();
        Map<String, Integer> quantities = new java.util.LinkedHashMap<>();
        Map<String, com.platinum.core.shop.ShopService.ShopProduct> products = new java.util.LinkedHashMap<>();
        int unsellableCount = 0;
        for (int slot = SELL_FIRST_SLOT; slot <= SELL_LAST_SLOT; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType().isAir()) continue;
            var product = shop.saleProduct(player, stack);
            if (product != null) {
                quantities.merge(product.id(), stack.getAmount(), Integer::sum);
                products.putIfAbsent(product.id(), product);
            } else {
                unsellableCount += stack.getAmount();
            }
            inventory.setItem(slot, null);
        }
        if (quantities.isEmpty()) {
            clearSellPreview(inventory);
            restoreCursorToInventory(player);
            player.closeInventory();
            player.sendMessage(legacy(NamedTextColor.YELLOW, "")
                    + "There are no eligible items to sell. Your inventory has not been changed.");
            return;
        }

        // Basket entries are previews only; the originals remain in the
        // player's inventory until ShopService commits their removal.
        restoreCursorToInventory(player);
        player.closeInventory();

        int sold = 0;
        java.math.BigDecimal earned = java.math.BigDecimal.ZERO;
        List<String> soldLines = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        for (var entry : quantities.entrySet()) {
            var product = products.get(entry.getKey());
            var result = shop.sell(player, entry.getKey(), entry.getValue());
            if (result.successful()) {
                sold += result.amount();
                earned = earned.add(shop.saleValue(product, result.amount()));
                soldLines.add(result.amount() + "x " + product.name());
            } else {
                failures.add(product.name() + ": " + result.message());
            }
        }

        if (sold > 0) {
            player.sendMessage(legacy(NamedTextColor.GREEN, "") + "Sale complete: " + sold
                    + " item(s) sold for $" + earned.toPlainString() + ".");
            String receiptItems = String.join(", ", soldLines);
            if (receiptItems.length() > 180) receiptItems = receiptItems.substring(0, 177) + "...";
            player.sendMessage(legacy(NamedTextColor.GRAY, "") + "Items: " + receiptItems);
            if (unsellableCount > 0) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "")
                        + unsellableCount + " unsellable item(s) stayed in your inventory.");
            }
        } else {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "No items were sold. Your inventory was not changed.");
        }
        for (String failure : failures) {
            player.sendMessage(legacy(NamedTextColor.YELLOW, "") + failure);
        }
    }

    private void openShop(Player player) {
        var shop = plugin.getShopModule().service();
        shop.recoverPending(player);
        List<String> categories = sortedShopCategories(shop);
        Inventory inventory = createInventory(MenuPage.SHOP, 0, legacy(NamedTextColor.DARK_GREEN, "") + "Server Shop", 54);
        for (int index = 0; index < categories.size() && index < MARKET_CATEGORY_SLOTS.length; index++) {
            String category = categories.get(index);
            inventory.setItem(MARKET_CATEGORY_SLOTS[index], button(
                    marketCategoryIcon(category),
                    legacy(NamedTextColor.GREEN, "") + marketCategoryName(category),
                    legacy(NamedTextColor.GRAY, "").toString() + shop.products(category).size() + " products",
                    legacy(NamedTextColor.YELLOW, "") + "Click to browse"));
        }
        if (categories.isEmpty()) {
            inventory.setItem(13, button(Material.BARREL, legacy(NamedTextColor.GREEN, "") + "Marketplace Catalogue",
                    "No products are configured yet."));
        }
        inventory.setItem(4, button(Material.COMPASS, legacy(NamedTextColor.AQUA, "") + "Search the Shop",
                "Find an item by name, material or category.",
                "Click and type your search in chat."));
        inventory.setItem(MARKET_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to Economy & Trading."));
        player.openInventory(inventory);
    }

    private Material marketCategoryIcon(String category) {
        return switch (category.toLowerCase(java.util.Locale.ROOT)) {
            case "blocks" -> Material.GRASS_BLOCK;
            case "food" -> Material.COOKED_BEEF;
            case "ores" -> Material.DIAMOND;
            case "tools" -> Material.DIAMOND_PICKAXE;
            case "weapons" -> Material.IRON_SWORD;
            case "armor" -> Material.IRON_CHESTPLATE;
            case "redstone" -> Material.REDSTONE;
            case "misc" -> Material.CHEST;
            case "nether" -> Material.NETHERRACK;
            case "spawners" -> Material.SPAWNER;
            default -> Material.BARREL;
        };
    }

    private String marketCategoryName(String category) {
        return switch (category) {
            case "blocks" -> "Blocks & Building";
            case "food" -> "Food & Farming";
            case "ores" -> "Ores & Minerals";
            case "tools" -> "Tools & Utility";
            case "weapons" -> "Weapons & Combat";
            case "armor" -> "Armour & Protection";
            case "redstone" -> "Redstone";
            case "misc" -> "Miscellaneous";
            case "nether" -> "Nether & End";
            case "spawners" -> "Mob Spawners";
            default -> category.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + category.substring(1);
        };
    }

    private List<String> sortedShopCategories(com.platinum.core.shop.ShopService shop) {
        List<String> categories = new ArrayList<>(shop.categories());
        categories.sort(java.util.Comparator
                .comparingInt(this::marketCategoryOrder)
                .thenComparing(this::marketCategoryName, String.CASE_INSENSITIVE_ORDER));
        return categories;
    }

    private int marketCategoryOrder(String category) {
        return switch (category.toLowerCase(java.util.Locale.ROOT)) {
            case "blocks" -> 0;
            case "food" -> 1;
            case "ores" -> 2;
            case "tools" -> 3;
            case "weapons" -> 4;
            case "armor" -> 5;
            case "redstone" -> 6;
            case "nether" -> 7;
            case "misc" -> 8;
            case "spawners" -> 9;
            default -> 10;
        };
    }

    private void handleShopCategoryClick(Player player, int slot) {
        if (slot == MARKET_BACK_SLOT) {
            openEconomyCategory(player);
            return;
        }
        if (slot == 4) {
            UUID searcher = player.getUniqueId();
            pendingShopSearch.add(searcher);
            scheduleTask(() -> pendingShopSearch.remove(searcher), 1200L);
            player.closeInventory();
            player.sendMessage(legacy(NamedTextColor.AQUA, "")
                    + "Type an item name, material or category to search the shop. Type 'cancel' to return.");
            return;
        }
        var shop = plugin.getShopModule().service();
        List<String> categories = sortedShopCategories(shop);
        for (int index = 0; index < MARKET_CATEGORY_SLOTS.length && index < categories.size(); index++) {
            if (MARKET_CATEGORY_SLOTS[index] == slot) {
                openShopCategory(player, index, 0);
                return;
            }
        }
    }

    private void openShopSearchResults(Player player, String rawQuery, int page) {
        String query = rawQuery == null ? "" : rawQuery.trim();
        if (query.length() > 64) query = query.substring(0, 64);
        String normalized = query.toLowerCase(java.util.Locale.ROOT);
        var shop = plugin.getShopModule().service();
        List<com.platinum.core.shop.ShopService.ShopProduct> matches = shop.products().stream()
                .filter(product -> product.name().toLowerCase(java.util.Locale.ROOT).contains(normalized)
                        || product.material().name().toLowerCase(java.util.Locale.ROOT).contains(normalized)
                        || product.id().toLowerCase(java.util.Locale.ROOT).contains(normalized)
                        || product.category().toLowerCase(java.util.Locale.ROOT).contains(normalized))
                .sorted(java.util.Comparator.comparing(
                        com.platinum.core.shop.ShopService.ShopProduct::name,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
        int pageCount = Math.max(1, (matches.size() + MARKET_PRODUCT_SLOTS.length - 1) / MARKET_PRODUCT_SLOTS.length);
        int safePage = Math.max(0, Math.min(page, pageCount - 1));
        Inventory inventory = createInventory(MenuPage.SHOP_SEARCH_RESULTS, safePage,
                legacy(NamedTextColor.DARK_GREEN, "") + "Shop Search • " + query
                        + " • " + (safePage + 1) + "/" + pageCount, 54, query);
        inventory.setItem(4, button(Material.COMPASS,
                legacy(NamedTextColor.AQUA, "") + "Search: " + query,
                matches.size() + " matching product(s).",
                "Search includes item names, materials and categories."));
        int start = safePage * MARKET_PRODUCT_SLOTS.length;
        for (int index = 0; index < MARKET_PRODUCT_SLOTS.length && start + index < matches.size(); index++) {
            var product = matches.get(start + index);
            inventory.setItem(MARKET_PRODUCT_SLOTS[index], button(product.material(),
                    legacy(NamedTextColor.GREEN, "") + product.name(),
                    legacy(NamedTextColor.GRAY, "") + "Category: " + marketCategoryName(product.category()),
                    product.buyEnabled()
                            ? legacy(NamedTextColor.GRAY, "") + "Buy: " + product.price().toPlainString()
                            : legacy(NamedTextColor.DARK_GRAY, "") + "Buying disabled",
                    product.sellEnabled()
                            ? legacy(NamedTextColor.GRAY, "") + "Sell bundle: " + product.sellPrice().toPlainString()
                            : legacy(NamedTextColor.DARK_GRAY, "") + "Selling disabled",
                    product.buyEnabled()
                            ? legacy(NamedTextColor.YELLOW, "") + "Left-click: buy"
                            : legacy(NamedTextColor.DARK_GRAY, "") + "Left-click unavailable",
                    product.sellEnabled()
                            ? legacy(NamedTextColor.YELLOW, "") + "Right-click: sell one bundle"
                            : legacy(NamedTextColor.DARK_GRAY, "") + "Right-click unavailable"));
        }
        if (matches.isEmpty()) {
            inventory.setItem(22, button(Material.BARRIER,
                    legacy(NamedTextColor.YELLOW, "") + "No matching items",
                    "Try a shorter name or a material name."));
        }
        if (safePage > 0) inventory.setItem(MARKET_PREVIOUS_SLOT,
                button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous Page"));
        if (safePage + 1 < pageCount) inventory.setItem(MARKET_NEXT_SLOT,
                button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Next Page"));
        inventory.setItem(MARKET_BACK_SLOT, button(Material.ARROW,
                legacy(NamedTextColor.YELLOW, "") + "Back to Shop Categories"));
        player.openInventory(inventory);
    }

    private void handleShopSearchClick(Player player, int page, String query, int slot, boolean sell) {
        if (slot == MARKET_BACK_SLOT) {
            openShop(player);
            return;
        }
        var shop = plugin.getShopModule().service();
        String normalized = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        List<com.platinum.core.shop.ShopService.ShopProduct> matches = shop.products().stream()
                .filter(product -> product.name().toLowerCase(java.util.Locale.ROOT).contains(normalized)
                        || product.material().name().toLowerCase(java.util.Locale.ROOT).contains(normalized)
                        || product.id().toLowerCase(java.util.Locale.ROOT).contains(normalized)
                        || product.category().toLowerCase(java.util.Locale.ROOT).contains(normalized))
                .sorted(java.util.Comparator.comparing(
                        com.platinum.core.shop.ShopService.ShopProduct::name,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
        int pageCount = Math.max(1, (matches.size() + MARKET_PRODUCT_SLOTS.length - 1) / MARKET_PRODUCT_SLOTS.length);
        if (slot == MARKET_PREVIOUS_SLOT) {
            openShopSearchResults(player, query, Math.max(0, page - 1));
            return;
        }
        if (slot == MARKET_NEXT_SLOT) {
            openShopSearchResults(player, query, Math.min(pageCount - 1, page + 1));
            return;
        }
        int start = page * MARKET_PRODUCT_SLOTS.length;
        for (int index = 0; index < MARKET_PRODUCT_SLOTS.length; index++) {
            int productIndex = start + index;
            if (MARKET_PRODUCT_SLOTS[index] != slot || productIndex >= matches.size()) continue;
            var product = matches.get(productIndex);
            if (sell && !product.sellEnabled()) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "This item cannot be sold here.");
            } else if (!sell && !product.buyEnabled()) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "This item is not available for purchase.");
            } else if (sell) {
                var result = shop.sell(player, product.id());
                player.sendMessage(result.successful()
                        ? legacy(NamedTextColor.GREEN, "") + result.message()
                        : legacy(NamedTextColor.RED, "") + result.message());
            } else {
                var result = shop.purchase(player, product.id());
                player.sendMessage(result.status() == com.platinum.core.shop.ShopService.Status.PENDING_DELIVERY
                        ? legacy(NamedTextColor.YELLOW, "") + result.message()
                        : result.successful() ? legacy(NamedTextColor.GREEN, "") + result.message()
                        : legacy(NamedTextColor.RED, "") + result.message());
            }
            openShopSearchResults(player, query, page);
            return;
        }
    }

    private void openShopCategory(Player player, int categoryIndex, int page) {
        var shop = plugin.getShopModule().service();
        shop.recoverPending(player);
        List<String> categories = sortedShopCategories(shop);
        if (categoryIndex < 0 || categoryIndex >= categories.size()) {
            openShop(player);
            return;
        }
        String category = categories.get(categoryIndex);
        List<com.platinum.core.shop.ShopService.ShopProduct> products = shop.products(category).stream()
                .sorted(java.util.Comparator.comparing(
                        com.platinum.core.shop.ShopService.ShopProduct::name,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
        int pageCount = Math.max(1, (products.size() + MARKET_PRODUCT_SLOTS.length - 1) / MARKET_PRODUCT_SLOTS.length);
        int safePage = Math.max(0, Math.min(page, pageCount - 1));
        Inventory inventory = createInventory(MenuPage.SHOP_CATEGORY, categoryIndex * 1000 + safePage,
                legacy(NamedTextColor.DARK_GREEN, "") + marketCategoryName(category) + " • " + (safePage + 1) + "/" + pageCount, 54);
        int start = safePage * MARKET_PRODUCT_SLOTS.length;
        for (int index = 0; index < MARKET_PRODUCT_SLOTS.length && start + index < products.size(); index++) {
            var product = products.get(start + index);
            inventory.setItem(MARKET_PRODUCT_SLOTS[index], button(product.material(),
                    legacy(NamedTextColor.GREEN, "") + product.name(),
                    product.buyEnabled()
                            ? legacy(NamedTextColor.GRAY, "") + "Buy: " + product.price().toPlainString()
                            : legacy(NamedTextColor.DARK_GRAY, "") + "Buying disabled",
                    product.sellEnabled()
                            ? legacy(NamedTextColor.GRAY, "") + "Sell: " + product.sellPrice().toPlainString()
                            : legacy(NamedTextColor.DARK_GRAY, "") + "Selling disabled",
                    product.buyEnabled()
                            ? legacy(NamedTextColor.YELLOW, "") + "Left-click: buy"
                            : legacy(NamedTextColor.DARK_GRAY, "") + "Left-click unavailable",
                    product.sellEnabled()
                            ? legacy(NamedTextColor.YELLOW, "") + "Right-click: sell"
                            : legacy(NamedTextColor.DARK_GRAY, "") + "Right-click unavailable",
                    legacy(NamedTextColor.DARK_GRAY, "") + "Bundle: " + product.amount()));
        }
        if (safePage > 0) inventory.setItem(MARKET_PREVIOUS_SLOT,
                button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Previous Page"));
        if (safePage + 1 < pageCount) inventory.setItem(MARKET_NEXT_SLOT,
                button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Next Page"));
        inventory.setItem(MARKET_BACK_SLOT, button(Material.ARROW, legacy(NamedTextColor.YELLOW, "") + "Categories"));
        player.openInventory(inventory);
    }

    private void handleShopProductClick(Player player, int pageState, int slot, boolean sell) {
        int categoryIndex = pageState / 1000;
        int currentPage = pageState % 1000;
        if (slot == MARKET_BACK_SLOT) {
            openShop(player);
            return;
        }
        var shop = plugin.getShopModule().service();
        List<String> categories = sortedShopCategories(shop);
        if (categoryIndex < 0 || categoryIndex >= categories.size()) {
            openShop(player);
            return;
        }
        List<com.platinum.core.shop.ShopService.ShopProduct> products = shop.products(categories.get(categoryIndex)).stream()
                .sorted(java.util.Comparator.comparing(
                        com.platinum.core.shop.ShopService.ShopProduct::name,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
        int pageCount = Math.max(1, (products.size() + MARKET_PRODUCT_SLOTS.length - 1) / MARKET_PRODUCT_SLOTS.length);
        if (slot == MARKET_PREVIOUS_SLOT) {
            openShopCategory(player, categoryIndex, Math.max(0, currentPage - 1));
            return;
        }
        if (slot == MARKET_NEXT_SLOT) {
            openShopCategory(player, categoryIndex, Math.min(pageCount - 1, currentPage + 1));
            return;
        }
        for (int index = 0; index < MARKET_PRODUCT_SLOTS.length; index++) {
            int productIndex = currentPage * MARKET_PRODUCT_SLOTS.length + index;
            if (MARKET_PRODUCT_SLOTS[index] != slot || productIndex >= products.size()) continue;
            var product = products.get(productIndex);
            if (sell && !product.sellEnabled()) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "This item cannot be sold here.");
            } else if (!sell && !product.buyEnabled()) {
                player.sendMessage(legacy(NamedTextColor.YELLOW, "") + "This item is not available for purchase.");
            } else if (sell) {
                var result = shop.sell(player, product.id());
                player.sendMessage(result.successful() ? legacy(NamedTextColor.GREEN, "") + result.message()
                        : legacy(NamedTextColor.RED, "") + result.message());
            } else {
                var result = shop.purchase(player, product.id());
                String resultColor = result.status() == com.platinum.core.shop.ShopService.Status.PENDING_DELIVERY
                        ? legacy(NamedTextColor.YELLOW, "") : result.successful() ? legacy(NamedTextColor.GREEN, "") : legacy(NamedTextColor.RED, "");
                player.sendMessage(resultColor + result.message());
            }
            openShopCategory(player, categoryIndex, currentPage);
            return;
        }
    }

    private PlayerProfile loadedProfile(Player player) {
        try {
            PlayerProfileService profiles = plugin.getPlayerProfileModule().profiles();
            return profiles.get(player.getUniqueId()).orElse(null);
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    private void givePlatinumSword(Player player) {
        if (!plugin.getCapabilityService().allows(player, "developer.tools")) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Test items are restricted to Platinum developers.");
            return;
        }
        try {
            giveSafely(player, plugin.getItemModule().factory().createPlatinumSword(), "Platinum Sword");
        } catch (RuntimeException unavailable) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "The Platinum Sword item module is unavailable.");
        }
    }

    private void giveSafely(Player player, ItemStack item, String label) {
        if (player.getInventory().firstEmpty() < 0) {
            player.sendMessage(legacy(NamedTextColor.RED, "") + "Your inventory is full. Make room before claiming this test item.");
            return;
        }
        player.getInventory().addItem(item);
        player.sendMessage(legacy(NamedTextColor.GREEN, "") + label + " added to your inventory.");
        player.closeInventory();
    }

    private static String legacy(NamedTextColor color, String value) {
        String text = value.isEmpty() ? " " : value;
        String serialized = LegacyComponentSerializer.legacySection().serialize(Component.text(text, color));
        return value.isEmpty() ? serialized.substring(0, serialized.length() - 1) : serialized;
    }

    private static Component component(String legacyText) {
        return LegacyComponentSerializer.legacySection().deserialize(legacyText == null ? "" : legacyText);
    }

    private static String plainText(Component value) {
        return PlainTextComponentSerializer.plainText().serialize(value);
    }

    private static String plainText(String value) {
        return PlainTextComponentSerializer.plainText().serialize(
                LegacyComponentSerializer.legacySection().deserialize(value));
    }

    private enum MenuPage { MAIN, DUNGEON_LOBBIES, PARTY_TRAVEL, COMMUNITY_GROUPS, TREASURY_HISTORY, FACTION_LEAVE_CONFIRM, TOWN_NATION_HUB, SETTLEMENT_LEAVE_CONFIRM, DIPLOMACY_HUB, DIPLOMACY_ACTIONS, DIPLOMACY_TARGETS, PLAYER_HUB, EMERGENCY_RESPAWN_CONFIRM, TOMBSTONES, GUILD_TRANSFER_CONFIRM, PROGRESSION_HUB, WORLD_HUB, COMMUNITY_HUB, ECONOMY_HUB, UTILITIES_HUB, DEVELOPER_HUB, ATLAS, HUD_SETTINGS, MOVEMENT, RPG_SYSTEMS, RPG_SYSTEMS_MOBS, RPG_SYSTEMS_ADVANCED, RPG_SYSTEMS_WORLD, RPG_SYSTEMS_HUD, RPG_SYSTEMS_SURVIVAL, RPG_SYSTEMS_COMBAT, HANDBOOK, QUESTS, ACHIEVEMENTS, COMMUNITY, COMMUNITY_PLAYERS, COMMUNITY_MAIL, MODERATION_HISTORY, BLOCK_HISTORY, GUILD_CHALLENGES, GUILD_BANK, GUILD_BANK_CONFIRM, GUILD_BANK_RECEIPT, MODERATION_ACTIONS, PROPERTY, PROPERTY_FURNITURE, DEVELOPER_CENTRE, SPAWN_VILLAGE, REPORTS, PROFILE, PROFILE_SETTINGS, LEADERBOARDS, PROGRESSION, SKILLS, SKILL_DETAIL, EQUIPMENT_MASTERY, EQUIPMENT_MASTERY_REWARDS, CHARACTER_BUILD, CHARACTER_BUILD_RESPEC_CONFIRM, PROFESSION_JOB_CONFIRM, SURVIVAL, FORGE, FORGE_CONFIRM, TRADE_PLAYERS, TRADE_REQUESTS, TRADE_SENT_REQUESTS, TRADE_REQUEST_DECISION, SHOP, SHOP_CATEGORY, SHOP_SEARCH_RESULTS, SELL_INVENTORY, MARKETPLACE, MARKETPLACE_CONFIRM, PROFESSIONS, DIAGNOSTICS, DIAGNOSTIC_DETAIL, TITLES, ADVENTURE, BESTIARY, EXPLORATION, ACTIVITIES, VEHICLE_RACING, COMPANIONS, ADVENTURE_SETTINGS }

    private record CategoryEntry(int slot, Material icon, String title, String description) { }

    private static final class MenuHolder implements InventoryHolder {
        private final MenuPage page;
        private final int pageIndex;
        private final String payload;
        private Inventory inventory;

        private MenuHolder(MenuPage page, int pageIndex) {
            this(page, pageIndex, null);
        }

        private MenuHolder(MenuPage page, int pageIndex, String payload) {
            this.page = page;
            this.pageIndex = pageIndex;
            this.payload = payload;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
