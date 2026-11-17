package com.platinum.core.adventure;

import com.platinum.Platinum;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Player catalogue and owner-scoped companion roster management menus. */
public final class CompanionCatalogueMenu implements Listener {
    private static final int ROSTER_PAGE_SIZE = 21;

    private final Platinum plugin;
    private final NamespacedKey catalogueKey;
    private final NamespacedKey instanceKey;
    private final NamespacedKey actionKey;

    public CompanionCatalogueMenu(Platinum plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        catalogueKey = com.platinum.core.persistence.PersistentDataKeys.key("companion_catalogue_id");
        instanceKey = com.platinum.core.persistence.PersistentDataKeys.key("companion_instance_id");
        actionKey = com.platinum.core.persistence.PersistentDataKeys.key("companion_catalogue_action");
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        openCatalogue(player);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof CatalogueHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)
                || !player.getUniqueId().equals(holder.ownerId)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir() || !clicked.hasItemMeta()) return;
        ItemMeta meta = clicked.getItemMeta();
        String action = meta.getPersistentDataContainer().get(actionKey, PersistentDataType.STRING);
        String rawInstance = meta.getPersistentDataContainer().get(instanceKey, PersistentDataType.STRING);
        String rawCatalogue = meta.getPersistentDataContainer().get(catalogueKey, PersistentDataType.STRING);

        if (action != null) {
            switch (action) {
                case "back-catalogue" -> openCatalogue(player);
                case "roster" -> openRoster(player, 0);
                case "purchase-history" -> openPurchaseHistory(player);
                case "back-roster" -> openRoster(player, holder.page);
                case "previous-roster" -> openRoster(player, Math.max(0, holder.page - 1));
                case "next-roster" -> openRoster(player, holder.page + 1);
                case "inspect" -> openOwnedDetails(player, parseUuid(rawInstance));
                case "summon" -> {
                    if (rawInstance != null && plugin.getAdventureModule().summonCompanion(player, parseUuid(rawInstance))) {
                        player.sendMessage(Component.text("Companion summoned.", NamedTextColor.GREEN));
                    }
                    openRoster(player, holder.page);
                }
                case "attack-target" -> {
                    if (rawInstance != null && plugin.getAdventureModule()
                            .commandCompanionAttack(player, parseUuid(rawInstance))) {
                        player.sendMessage(Component.text("Your companion is attacking the hostile mob you targeted.",
                                NamedTextColor.GREEN));
                    } else {
                        player.sendMessage(Component.text(
                                "No safe hostile target was found in your line of sight, or your companion is unavailable.",
                                NamedTextColor.YELLOW));
                    }
                    openOwnedDetails(player, parseUuid(rawInstance));
                }
                case "defend" -> {
                    if (rawInstance != null && plugin.getAdventureModule().setCompanionStance(player, parseUuid(rawInstance), CompanionStance.DEFEND)) {
                        player.sendMessage(Component.text("Your companion will defend you when a hostile mob attacks.", NamedTextColor.GREEN));
                    }
                    openOwnedDetails(player, parseUuid(rawInstance));
                }
                case "follow" -> {
                    if (rawInstance != null && plugin.getAdventureModule().setCompanionStance(player, parseUuid(rawInstance), CompanionStance.FOLLOW)) {
                        player.sendMessage(Component.text("Your companion is set to follow.", NamedTextColor.GREEN));
                    }
                    openOwnedDetails(player, parseUuid(rawInstance));
                }
                case "stable" -> {
                    if (rawInstance != null && plugin.getAdventureModule().stableCompanion(player, parseUuid(rawInstance))) {
                        player.sendMessage(Component.text("Companion stabled.", NamedTextColor.GREEN));
                    }
                    openRoster(player, holder.page);
                }
                case "release" -> openReleaseConfirmation(player, parseUuid(rawInstance), holder.page);
                case "confirm-release" -> {
                    if (rawInstance != null && plugin.getAdventureModule().releaseCompanion(player, parseUuid(rawInstance))) {
                        player.sendMessage(Component.text("Companion released from your Platinum roster.", NamedTextColor.YELLOW));
                    }
                    openRoster(player, holder.page);
                }
                case "cancel-release" -> openOwnedDetails(player, parseUuid(rawInstance));
                case "claim-available" -> {
                    if (rawCatalogue != null) {
                        CompanionAcquisitionService.Result result = plugin.getAdventureModule()
                                .claimAvailableCompanion(player, rawCatalogue);
                        switch (result) {
                            case GRANTED -> player.sendMessage(Component.text(
                                    "Your completed Platinum achievement or quest earned you a companion. It is waiting in your stable.",
                                    NamedTextColor.GREEN));
                            case ALREADY_GRANTED -> player.sendMessage(Component.text(
                                    "That achievement or quest reward has already been claimed.", NamedTextColor.YELLOW));
                            case ALREADY_OWNED -> player.sendMessage(Component.text(
                                    "You already own this companion family.", NamedTextColor.YELLOW));
                            case OWNERSHIP_LIMIT -> player.sendMessage(Component.text(
                                    "Your companion roster is full.", NamedTextColor.YELLOW));
                            case SAVE_FAILED -> player.sendMessage(Component.text(
                                    "The companion could not be saved safely. Nothing was granted.", NamedTextColor.RED));
                            default -> player.sendMessage(Component.text(
                                    "No eligible completed achievement, quest or event reward was found for this companion.",
                                    NamedTextColor.YELLOW));
                        }
                        openCatalogueDetails(player, rawCatalogue);
                    }
                }
                case "purchase" -> openPurchaseConfirmation(player, rawCatalogue);
                case "confirm-purchase" -> {
                    if (rawCatalogue != null) {
                        CompanionMarketplaceService.Result result = plugin.getAdventureModule()
                                .purchaseCompanion(player, rawCatalogue);
                        switch (result) {
                            case PURCHASED -> player.sendMessage(Component.text(
                                    "Purchase complete. Your companion is waiting in your stable.", NamedTextColor.GREEN));
                            case INSUFFICIENT_FUNDS -> player.sendMessage(Component.text(
                                    "You do not have enough in-game currency for this companion.", NamedTextColor.RED));
                            case ALREADY_OWNED -> player.sendMessage(Component.text(
                                    "You already own this companion family.", NamedTextColor.YELLOW));
                            case OWNERSHIP_LIMIT -> player.sendMessage(Component.text(
                                    "Your companion roster is full.", NamedTextColor.YELLOW));
                            case REVIEW_REQUIRED -> player.sendMessage(Component.text(
                                    "The purchase is being held for safe reconciliation. Do not retry it yet.", NamedTextColor.YELLOW));
                            default -> player.sendMessage(Component.text(
                                    "This companion is not currently available to purchase.", NamedTextColor.YELLOW));
                        }
                        openCatalogueDetails(player, rawCatalogue);
                    }
                }
                case "cancel-purchase" -> openCatalogueDetails(player, rawCatalogue);
                default -> { }
            }
            return;
        }

        String catalogueId = meta.getPersistentDataContainer().get(catalogueKey, PersistentDataType.STRING);
        if (catalogueId != null) openCatalogueDetails(player, catalogueId);
    }

    private void openCatalogue(Player player) {
        CatalogueHolder holder = new CatalogueHolder(player.getUniqueId(), 0);
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("Companions"));
        holder.inventory = inventory;
        Material[] icons = {Material.BONE, Material.STRING, Material.SADDLE, Material.FEATHER};
        int[] slots = {10, 12, 14, 16};
        inventory.setItem(4, infoItem(Material.BOOK, "Recruit a companion",
                "Tame a supported wolf, cat, horse or parrot, stand nearby, then use /platinum companions recruit."));
        List<CompanionCatalogueEntry> entries = CompanionCatalogue.entries();
        for (int i = 0; i < entries.size(); i++) {
            CompanionCatalogueEntry entry = entries.get(i);
            ItemStack item = new ItemStack(icons[i]);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text(entry.displayName(), NamedTextColor.GOLD));
            meta.lore(List.of(
                    Component.text("Family: " + entry.family().name().toLowerCase(java.util.Locale.ROOT),
                            NamedTextColor.GRAY),
                    Component.text("Select to view approved acquisition routes", NamedTextColor.YELLOW)));
            meta.getPersistentDataContainer().set(catalogueKey, PersistentDataType.STRING, entry.catalogueId());
            item.setItemMeta(meta);
            inventory.setItem(slots[i], item);
        }
        inventory.setItem(21, actionItem(Material.BOOK, "My Companions", "roster", null));
        inventory.setItem(23, actionItem(Material.PAPER, "Purchase History", "purchase-history", null));
        player.openInventory(inventory);
    }

    private void openPurchaseHistory(Player player) {
        List<CompanionPurchaseRecord> history = plugin.getAdventureModule().companionPurchaseHistory(player);
        CatalogueHolder holder = new CatalogueHolder(player.getUniqueId(), 0);
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("Companion Purchase History"));
        holder.inventory = inventory;
        if (!plugin.getAdventureModule().companionMarketplaceHistoryAvailable()) {
            inventory.setItem(13, infoItem(Material.GRAY_STAINED_GLASS_PANE, "Purchase history unavailable",
                    "The companion marketplace is disabled or its purchase journal could not be opened."));
        } else if (history.isEmpty()) {
            inventory.setItem(13, infoItem(Material.PAPER, "No purchases recorded",
                    "Completed, refunded and pending purchases will appear here."));
        } else {
            for (int index = 0; index < history.size(); index++) {
                CompanionPurchaseRecord record = history.get(index);
                Material icon = switch (record.status()) {
                    case GRANTED -> Material.EMERALD;
                    case REFUNDED -> Material.GOLD_INGOT;
                    case ABORTED -> Material.REDSTONE;
                    case PREPARED, DEBITED, REVIEW_REQUIRED -> Material.CLOCK;
                };
                ItemStack item = new ItemStack(icon);
                ItemMeta meta = item.getItemMeta();
                meta.displayName(Component.text(record.catalogueId() + " — "
                        + record.status().name().toLowerCase(java.util.Locale.ROOT), NamedTextColor.GOLD));
                meta.lore(List.of(
                        Component.text("Cost: " + record.price() + " Platinum currency", NamedTextColor.GRAY),
                        Component.text("Updated: " + java.time.format.DateTimeFormatter
                                .ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(java.time.ZoneOffset.UTC)
                                .format(java.time.Instant.ofEpochMilli(record.updatedAtMillis())), NamedTextColor.DARK_GRAY),
                        Component.text("Receipt: " + record.purchaseId(), NamedTextColor.DARK_GRAY)));
                item.setItemMeta(meta);
                inventory.setItem(index, item);
            }
        }
        inventory.setItem(22, actionItem(Material.ARROW, "Back to Companions", "back-catalogue", null));
        player.openInventory(inventory);
    }

    private void openCatalogueDetails(Player player, String catalogueId) {
        CompanionCatalogueEntry entry = plugin.getAdventureModule().marketplaceEntry(catalogueId);
        if (entry == null) {
            player.sendMessage(Component.text("That companion catalogue entry is unavailable.", NamedTextColor.RED));
            return;
        }
        CatalogueHolder holder = new CatalogueHolder(player.getUniqueId(), 0);
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text(entry.displayName()));
        holder.inventory = inventory;

        ItemStack profile = new ItemStack(iconFor(entry.family()));
        ItemMeta profileMeta = profile.getItemMeta();
        profileMeta.displayName(Component.text(entry.displayName(), NamedTextColor.GOLD));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Family: " + entry.family().name().toLowerCase(java.util.Locale.ROOT), NamedTextColor.GRAY));
        lore.add(Component.text("Acquisition routes:", NamedTextColor.YELLOW));
        entry.acquisitionSources().stream().sorted().forEach(source -> {
            String status = switch (source) {
                case RECRUITMENT -> "available";
                case MARKETPLACE -> entry.marketplaceEnabled() ? "available" : "disabled until configured";
                case RESCUE -> rescueNpcRouteEnabled()
                        ? "complete Village Protector, then ask a friendly inhabitant"
                        : "disabled by server settings";
                case ACHIEVEMENT, QUEST, EXPLORATION, EVENT ->
                        "claimable when your saved profile proves completion";
            };
            NamedTextColor colour = switch (source) {
                case RECRUITMENT, ACHIEVEMENT, QUEST, EXPLORATION, EVENT -> NamedTextColor.GREEN;
                case RESCUE -> rescueNpcRouteEnabled() ? NamedTextColor.GREEN : NamedTextColor.DARK_GRAY;
                case MARKETPLACE -> entry.marketplaceEnabled() ? NamedTextColor.GREEN : NamedTextColor.DARK_GRAY;
            };
            lore.add(Component.text("• " + source.name().toLowerCase(java.util.Locale.ROOT)
                    + " — " + status, colour));
        });
        lore.add(Component.text(entry.marketplaceEnabled()
                ? "Marketplace price: " + entry.marketplacePrice() + " Platinum currency"
                : "Marketplace: not available yet (disabled or no price configured)", NamedTextColor.YELLOW));
        lore.add(Component.text("Claim checks saved achievements, quests, event completions and discovered biomes where supported.", NamedTextColor.YELLOW));
        lore.add(Component.text("Wild creature taming does not register a Platinum companion.", NamedTextColor.DARK_GRAY));
        profileMeta.lore(lore);
        profile.setItemMeta(profileMeta);
        inventory.setItem(13, profile);
        if (entry.acquisitionSources().stream().anyMatch(source ->
                source == CompanionAcquisitionSource.ACHIEVEMENT
                        || source == CompanionAcquisitionSource.QUEST
                        || source == CompanionAcquisitionSource.EVENT)) {
            inventory.setItem(11, catalogueActionItem(Material.WRITABLE_BOOK,
                    "Claim profile-earned companion", "claim-available", catalogueId));
        }
        if (entry.marketplaceEnabled()) {
            inventory.setItem(15, catalogueActionItem(Material.EMERALD, "Purchase for "
                    + entry.marketplacePrice() + " Platinum", "purchase", catalogueId));
        }
        inventory.setItem(22, actionItem(Material.ARROW, "Back to Companions", "back-catalogue", null));
        player.openInventory(inventory);
    }

    private void openRoster(Player player, int requestedPage) {
        List<CompanionRosterSummary> roster = plugin.getAdventureModule().companionRoster(player);
        int pages = Math.max(1, (roster.size() + ROSTER_PAGE_SIZE - 1) / ROSTER_PAGE_SIZE);
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        CatalogueHolder holder = new CatalogueHolder(player.getUniqueId(), page);
        Inventory inventory = Bukkit.createInventory(holder, 27,
                Component.text("My Companions " + (page + 1) + "/" + pages));
        holder.inventory = inventory;
        int start = page * ROSTER_PAGE_SIZE;
        int end = Math.min(roster.size(), start + ROSTER_PAGE_SIZE);
        for (int index = start; index < end; index++) {
            CompanionRosterSummary summary = roster.get(index);
            String name = summary.customName().isBlank() ? summary.catalogueId() : summary.customName();
            ItemStack item = new ItemStack(iconFor(summary.catalogueId()));
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text(name, NamedTextColor.GOLD));
            meta.lore(List.of(
                    Component.text("State: " + summary.state().name().toLowerCase(java.util.Locale.ROOT), NamedTextColor.GRAY),
                    Component.text("Stance: " + summary.stance().name().toLowerCase(java.util.Locale.ROOT), NamedTextColor.GRAY),
                    Component.text("Level: " + summary.level() + " | XP: " + summary.experience(), NamedTextColor.GRAY),
                    Component.text("Acquired: " + summary.acquisitionSource(), NamedTextColor.DARK_GRAY),
                    Component.text("Select to inspect and manage", NamedTextColor.YELLOW)));
            meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "inspect");
            meta.getPersistentDataContainer().set(instanceKey, PersistentDataType.STRING, summary.instanceId().toString());
            item.setItemMeta(meta);
            inventory.setItem(index - start, item);
        }
        inventory.setItem(22, actionItem(Material.ARROW, "Back to Catalogue", "back-catalogue", null));
        if (page > 0) inventory.setItem(18, actionItem(Material.SPECTRAL_ARROW, "Previous Page", "previous-roster", null));
        if (page + 1 < pages) inventory.setItem(26, actionItem(Material.SPECTRAL_ARROW, "Next Page", "next-roster", null));
        player.openInventory(inventory);
    }

    private void openOwnedDetails(Player player, UUID instanceId) {
        if (instanceId == null) return;
        CompanionRosterSummary summary = plugin.getAdventureModule()
                .inspectCompanion(player, instanceId).orElse(null);
        if (summary == null) {
            player.sendMessage(Component.text("That companion is not in your roster.", NamedTextColor.RED));
            openRoster(player, 0);
            return;
        }
        CatalogueHolder holder = new CatalogueHolder(player.getUniqueId(), 0);
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("Manage Companion"));
        holder.inventory = inventory;
        String name = summary.customName().isBlank() ? summary.catalogueId() : summary.customName();
        ItemStack profile = new ItemStack(iconFor(summary.catalogueId()));
        ItemMeta profileMeta = profile.getItemMeta();
        profileMeta.displayName(Component.text(name, NamedTextColor.GOLD));
        profileMeta.lore(List.of(
                Component.text("State: " + summary.state().name().toLowerCase(java.util.Locale.ROOT), NamedTextColor.GRAY),
                Component.text("Level: " + summary.level() + " | XP: " + summary.experience(), NamedTextColor.GRAY),
                Component.text("Acquired: " + summary.acquisitionSource(), NamedTextColor.DARK_GRAY)));
        profile.setItemMeta(profileMeta);
        inventory.setItem(13, profile);

        if (summary.state() == CompanionRoster.State.STABLED) {
            inventory.setItem(10, actionItem(Material.LEAD, "Summon", "summon", instanceId));
        } else if (summary.state() == CompanionRoster.State.ACTIVE) {
            inventory.setItem(10, actionItem(Material.CHEST, "Stable", "stable", instanceId));
            inventory.setItem(11, actionItem(Material.SHIELD, "Defend Me", "defend", instanceId));
            inventory.setItem(12, actionItem(Material.LEATHER_BOOTS, "Follow", "follow", instanceId));
            inventory.setItem(14, actionItem(Material.IRON_SWORD, "Attack Target", "attack-target", instanceId));
        }
        if (CompanionManagementRules.mayRelease(summary.state())) {
            inventory.setItem(15, actionItem(Material.SHEARS, "Release", "release", instanceId));
        }
        inventory.setItem(17, infoItem(Material.NAME_TAG, "Rename",
                "Use /platinum companions rename " + instanceId + " <name>"));
        inventory.setItem(22, actionItem(Material.ARROW, "Back to Roster", "back-roster", null));
        player.openInventory(inventory);
    }

    private void openReleaseConfirmation(Player player, UUID instanceId, int page) {
        if (instanceId == null) return;
        CatalogueHolder holder = new CatalogueHolder(player.getUniqueId(), page);
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("Confirm Companion Release"));
        holder.inventory = inventory;
        inventory.setItem(11, actionItem(Material.LIME_DYE, "Confirm Release", "confirm-release", instanceId));
        inventory.setItem(15, actionItem(Material.RED_DYE, "Cancel", "cancel-release", instanceId));
        player.openInventory(inventory);
    }


    private void openPurchaseConfirmation(Player player, String catalogueId) {
        if (catalogueId == null) return;
        CompanionCatalogueEntry entry = plugin.getAdventureModule().marketplaceEntry(catalogueId);
        if (entry == null || !entry.marketplaceEnabled()) {
            player.sendMessage(Component.text("This companion is not currently available to purchase.", NamedTextColor.YELLOW));
            openCatalogueDetails(player, catalogueId);
            return;
        }
        CatalogueHolder holder = new CatalogueHolder(player.getUniqueId(), 0);
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("Confirm Companion Purchase"));
        holder.inventory = inventory;
        ItemStack summary = new ItemStack(iconFor(entry.family()));
        ItemMeta meta = summary.getItemMeta();
        meta.displayName(Component.text(entry.displayName(), NamedTextColor.GOLD));
        meta.lore(List.of(
                Component.text("Cost: " + entry.marketplacePrice() + " Platinum currency", NamedTextColor.YELLOW),
                Component.text("The companion will be placed in your stable.", NamedTextColor.GRAY),
                Component.text("No real-money payment is involved.", NamedTextColor.GRAY)));
        summary.setItemMeta(meta);
        inventory.setItem(13, summary);
        inventory.setItem(11, catalogueActionItem(Material.LIME_DYE, "Confirm Purchase", "confirm-purchase", catalogueId));
        inventory.setItem(15, catalogueActionItem(Material.RED_DYE, "Cancel", "cancel-purchase", catalogueId));
        player.openInventory(inventory);
    }

    private boolean rescueNpcRouteEnabled() {
        var registry = plugin.getModuleRegistry();
        return registry != null
                && registry.stateOf("population") == com.platinum.core.module.ModuleState.ENABLED
                && registry.isFeatureEnabled("population.interactions")
                && registry.isFeatureEnabled("population.companions")
                && registry.stateOf("adventure") == com.platinum.core.module.ModuleState.ENABLED
                && registry.isFeatureEnabled("adventure.pets");
    }

    private ItemStack catalogueActionItem(Material material, String name, String action, String catalogueId) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.YELLOW));
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        if (catalogueId != null) meta.getPersistentDataContainer().set(
                catalogueKey, PersistentDataType.STRING, catalogueId);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack actionItem(Material material, String name, String action, UUID instanceId) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.YELLOW));
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        if (instanceId != null) meta.getPersistentDataContainer().set(
                instanceKey, PersistentDataType.STRING, instanceId.toString());
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack infoItem(Material material, String name, String description) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.YELLOW));
        meta.lore(List.of(Component.text(description, NamedTextColor.GRAY)));
        item.setItemMeta(meta);
        return item;
    }

    private static UUID parseUuid(String raw) {
        if (raw == null) return null;
        try { return UUID.fromString(raw); }
        catch (IllegalArgumentException invalid) { return null; }
    }

    private static Material iconFor(String catalogueId) {
        return switch (catalogueId) {
            case "wolf" -> Material.BONE;
            case "cat" -> Material.STRING;
            case "horse" -> Material.SADDLE;
            case "parrot" -> Material.FEATHER;
            default -> Material.BOOK;
        };
    }

    private static Material iconFor(CompanionCatalogueEntry.Family family) {
        return switch (family) {
            case PROTECTOR -> Material.BONE;
            case PET -> Material.STRING;
            case MOUNT -> Material.SADDLE;
            case SCOUT -> Material.FEATHER;
        };
    }

    private static final class CatalogueHolder implements InventoryHolder {
        private final UUID ownerId;
        private final int page;
        private Inventory inventory;

        private CatalogueHolder(UUID ownerId, int page) {
            this.ownerId = ownerId;
            this.page = page;
        }

        @Override public Inventory getInventory() { return inventory; }
    }
}
