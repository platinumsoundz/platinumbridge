package com.platinum.menu;

import com.platinum.Platinum;
import com.platinum.core.content.ContentId;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileService;
import com.platinum.core.sleeve.SleeveIds;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Objects;

/**
 * Platinum's central player menu.
 *
 * The Nether Star is an access key, not a reserved hotbar slot. It is added
 * only when an empty inventory slot exists, and its identity uses persistent
 * item data rather than lore or display text.
 */
public final class PlatinumMenu implements CommandExecutor, Listener {

    private static final int MENU_SIZE = 27;
    private static final int SHOP_SLOT = 10;
    private static final int PROFILE_SLOT = 12;
    private static final int PROGRESS_SLOT = 14;
    private static final int SWORD_SLOT = 16;
    private static final int SLEEVE_SLOT = 22;

    private final Platinum plugin;
    private final NamespacedKey menuItemKey;
    private final NamespacedKey menuItemValue;

    public PlatinumMenu(Platinum plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.menuItemKey = new NamespacedKey(plugin, "menu_item");
        this.menuItemValue = new NamespacedKey(plugin, "menu_item_type");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("The Platinum menu can only be opened in-game.");
            return true;
        }
        open(player);
        return true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        upgradeLegacyMenuItems(event.getPlayer());
        giveAccessItem(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::isMenuItem);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> giveAccessItem(event.getPlayer()));
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND
                || (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK)
                || !isMenuItem(event.getItem())) {
            return;
        }
        event.setCancelled(true);
        open(event.getPlayer());
    }

    @EventHandler
    public void onMenuDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof MenuHolder) {
            int topSize = event.getView().getTopInventory().getSize();
            if (event.getRawSlots().stream().anyMatch(slot -> slot < topSize)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (isMenuItem(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.GRAY + "Your Platinum Menu key cannot be dropped.");
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder holder)) {
            return;
        }
        if (event.getClickedInventory() == null) {
            return;
        }
        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            event.setCancelled(true);
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)
                || (!event.getClick().isLeftClick() && !event.getClick().isRightClick())) {
            return;
        }
        switch (event.getRawSlot()) {
            case SHOP_SLOT -> openShop(player);
            case PROFILE_SLOT -> showProfile(player);
            case PROGRESS_SLOT -> showProgress(player);
            case SWORD_SLOT -> givePlatinumSword(player);
            case SLEEVE_SLOT -> giveSleevePrototype(player);
            default -> {
                // Decorative or reserved menu space.
            }
        }
    }

    private void giveAccessItem(Player player) {
        if (!player.isOnline() || hasMenuItem(player)) {
            return;
        }
        ItemStack key = createMenuItem();
        if (player.getInventory().firstEmpty() < 0) {
            player.sendMessage(ChatColor.LIGHT_PURPLE
                    + "Your Platinum Menu is ready. Use /menu to open it (your inventory was full).");
            return;
        }
        player.getInventory().addItem(key);
    }

    private boolean hasMenuItem(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isMenuItem(item)) {
                return true;
            }
        }
        return false;
    }

    private ItemStack createMenuItem() {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + "Platinum Menu");
        meta.setLore(List.of(
                ChatColor.GRAY + "Right-click to open PlatinumBridge.",
                ChatColor.DARK_GRAY + "Menu access item"
        ));
        item.setItemMeta(meta);
        tagMenuItem(item);
        return item;
    }

    private boolean isMenuItem(ItemStack item) {
        if (item == null || item.getType() != Material.NETHER_STAR || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        Byte marker = meta.getPersistentDataContainer().get(menuItemKey, PersistentDataType.BYTE);
        String type = meta.getPersistentDataContainer().get(menuItemValue, PersistentDataType.STRING);
        if (marker != null && marker == (byte) 1 && "main".equals(type)) {
            return true;
        }
        // Upgrade the original lore-tagged Nether Star without losing it.
        List<String> lore = meta.getLore();
        return lore != null && lore.stream().anyMatch(line ->
                ChatColor.stripColor(line).contains("platinum_menu_item"));
    }

    private void upgradeLegacyMenuItems(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isMenuItem(item)) {
                tagMenuItem(item);
            }
        }
    }

    private void tagMenuItem(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        meta.getPersistentDataContainer().set(menuItemKey, PersistentDataType.BYTE, (byte) 1);
        meta.getPersistentDataContainer().set(menuItemValue, PersistentDataType.STRING, "main");
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + "Platinum Menu");
        meta.setLore(List.of(
                ChatColor.GRAY + "Right-click to open PlatinumBridge.",
                ChatColor.DARK_GRAY + "Menu access item"
        ));
        item.setItemMeta(meta);
    }

    private void open(Player player) {
        MenuHolder holder = new MenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, MENU_SIZE,
                ChatColor.DARK_PURPLE + "PlatinumBridge");
        holder.inventory = inventory;
        inventory.setItem(SHOP_SLOT, button(Material.EMERALD, ChatColor.GREEN + "Server Shop",
                "Open the existing shop menu."));
        inventory.setItem(PROFILE_SLOT, button(Material.PLAYER_HEAD, ChatColor.AQUA + "My Profile",
                "View your Platinum profile and equipped Sleeve."));
        inventory.setItem(PROGRESS_SLOT, button(Material.EXPERIENCE_BOTTLE, ChatColor.GOLD + "Progression",
                "View your Platinum level and XP."));
        inventory.setItem(SWORD_SLOT, button(Material.DIAMOND_SWORD, ChatColor.GOLD + "Platinum Sword",
                "Developer test item only."));
        inventory.setItem(SLEEVE_SLOT, button(Material.PAPER, ChatColor.LIGHT_PURPLE + "Sleeve Prototype",
                "Developer test item only. Canon details remain unassigned."));
        player.openInventory(inventory);
    }

    private ItemStack button(Material material, String title, String description) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(title);
        meta.setLore(List.of(ChatColor.GRAY + description));
        item.setItemMeta(meta);
        return item;
    }

    private void openShop(Player player) {
        if (Bukkit.getPluginCommand("shop_menu") == null) {
            player.sendMessage(ChatColor.RED
                    + "The existing shop menu provider is not installed.");
            return;
        }
        player.closeInventory();
        player.performCommand("shop_menu");
    }

    private void showProfile(Player player) {
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) {
            player.sendMessage(ChatColor.RED + "Your Platinum profile is not loaded yet.");
            return;
        }
        String sleeve = profile.equippedSleeve().map(ContentId::toString).orElse("None");
        player.sendMessage(ChatColor.LIGHT_PURPLE + "Your Platinum Profile");
        player.sendMessage(ChatColor.GRAY + "Level " + profile.level()
                + "  •  " + profile.experience() + " XP");
        player.sendMessage(ChatColor.GRAY + "Equipped Sleeve: " + sleeve);
        player.sendMessage(ChatColor.GRAY + "Owned Sleeves: " + profile.ownedSleeves().size());
    }

    private void showProgress(Player player) {
        PlayerProfile profile = loadedProfile(player);
        if (profile == null) {
            player.sendMessage(ChatColor.RED + "Your Platinum profile is not loaded yet.");
            return;
        }
        var snapshot = plugin.getProgressionService().snapshot(profile);
        player.sendMessage(ChatColor.GOLD + "Platinum Progression");
        player.sendMessage(ChatColor.GRAY + "Level " + snapshot.level()
                + "  •  " + snapshot.totalExperience() + " total XP");
        if (snapshot.maximumLevelReached()) {
            player.sendMessage(ChatColor.GREEN + "Maximum level reached.");
        } else {
            player.sendMessage(ChatColor.YELLOW + snapshot.experienceIntoLevel()
                    + " / " + (snapshot.experienceIntoLevel() + snapshot.experienceRemaining())
                    + " XP to next level.");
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
        if (!player.hasPermission("platinum.developer")) {
            player.sendMessage(ChatColor.RED + "Test items are restricted to Platinum developers.");
            return;
        }
        giveSafely(player, plugin.getItemModule().factory().createPlatinumSword(), "Platinum Sword");
    }

    private void giveSleevePrototype(Player player) {
        if (!player.hasPermission("platinum.developer")) {
            player.sendMessage(ChatColor.RED + "Test items are restricted to Platinum developers.");
            return;
        }
        ItemStack prototype = plugin.getSleeveModule().items()
                .createPrototype(SleeveIds.SLEEVE_1);
        giveSafely(player, prototype, "Sleeve Prototype 01");
    }

    private void giveSafely(Player player, ItemStack item, String label) {
        if (player.getInventory().firstEmpty() < 0) {
            player.sendMessage(ChatColor.RED + "Your inventory is full. Make room before claiming this test item.");
            return;
        }
        player.getInventory().addItem(item);
        player.sendMessage(ChatColor.GREEN + label + " added to your inventory.");
        player.closeInventory();
    }

    private static final class MenuHolder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
