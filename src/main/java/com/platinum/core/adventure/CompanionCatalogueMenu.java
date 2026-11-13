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

/** Read-only player catalogue for the four initial companion families. */
public final class CompanionCatalogueMenu implements Listener {
    private final Platinum plugin;
    private final NamespacedKey catalogueKey;
    private final NamespacedKey actionKey;

    public CompanionCatalogueMenu(Platinum plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        catalogueKey = new NamespacedKey(plugin, "companion_catalogue_id");
        actionKey = new NamespacedKey(plugin, "companion_catalogue_action");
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
        if ("back".equals(action)) {
            openCatalogue(player);
            return;
        }
        String catalogueId = meta.getPersistentDataContainer().get(catalogueKey, PersistentDataType.STRING);
        if (catalogueId != null) openDetails(player, catalogueId);
    }

    private void openCatalogue(Player player) {
        CatalogueHolder holder = new CatalogueHolder(player.getUniqueId());
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("Companions"));
        holder.inventory = inventory;
        Material[] icons = {Material.BONE, Material.STRING, Material.SADDLE, Material.FEATHER};
        int[] slots = {10, 12, 14, 16};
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
        player.openInventory(inventory);
    }

    private void openDetails(Player player, String catalogueId) {
        CompanionCatalogueEntry entry = CompanionCatalogue.find(catalogueId).orElse(null);
        if (entry == null) {
            player.sendMessage(Component.text("That companion catalogue entry is unavailable.", NamedTextColor.RED));
            return;
        }
        CatalogueHolder holder = new CatalogueHolder(player.getUniqueId());
        holder.selectedId = catalogueId;
        Inventory inventory = Bukkit.createInventory(holder, 27,
                Component.text(entry.displayName()));
        holder.inventory = inventory;

        ItemStack profile = new ItemStack(iconFor(entry.family()));
        ItemMeta profileMeta = profile.getItemMeta();
        profileMeta.displayName(Component.text(entry.displayName(), NamedTextColor.GOLD));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Family: " + entry.family().name().toLowerCase(java.util.Locale.ROOT), NamedTextColor.GRAY));
        lore.add(Component.text("Acquisition routes:", NamedTextColor.YELLOW));
        entry.acquisitionSources().stream().sorted()
                .forEach(source -> lore.add(Component.text("• "
                        + source.name().toLowerCase(java.util.Locale.ROOT), NamedTextColor.GRAY)));
        lore.add(Component.text(entry.marketplaceEnabled()
                ? "Marketplace price: " + entry.marketplacePrice() + " in-game currency"
                : "Marketplace: not available yet (no price configured)", NamedTextColor.YELLOW));
        lore.add(Component.text("Wild creature taming does not register a Platinum companion.", NamedTextColor.DARK_GRAY));
        profileMeta.lore(lore);
        profile.setItemMeta(profileMeta);
        inventory.setItem(13, profile);

        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.displayName(Component.text("Back to Companions", NamedTextColor.YELLOW));
        backMeta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "back");
        back.setItemMeta(backMeta);
        inventory.setItem(22, back);
        player.openInventory(inventory);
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
        private String selectedId;
        private Inventory inventory;

        private CatalogueHolder(UUID ownerId) { this.ownerId = ownerId; }

        @Override public Inventory getInventory() { return inventory; }
    }
}
