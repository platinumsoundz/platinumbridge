package com.platinum.core.shop;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import com.platinum.Platinum;
import com.platinum.core.economy.EconomyResult;
import com.platinum.core.item.ItemIdentityService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.TileState;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.persistence.PersistentDataType;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Native auto-sell chest. Only explicitly placed Platinum chests are processed;
 * ordinary chests and all custom/metadata-bearing items are left untouched.
 */
public final class AutoSellChestService implements Listener {
    public static final String ITEM_ID = "utility.auto_sell_chest";
    private final Platinum plugin;
    private final ShopService shop;
    private final ItemIdentityService identities;
    private final NamespacedKey blockKey;
    private final NamespacedKey saleSequenceKey;
    private final Path registryFile;
    private final YamlConfiguration registry = new YamlConfiguration();
    private final Set<String> locations = new HashSet<>();

    public AutoSellChestService(Platinum plugin, ShopService shop, ItemIdentityService identities) {
        this.plugin = plugin;
        this.shop = shop;
        this.identities = identities;
        this.blockKey = new NamespacedKey(plugin, "auto_sell_chest");
        this.saleSequenceKey = new NamespacedKey(plugin, "auto_sell_sale_sequence");
        this.registryFile = plugin.getDataFolder().toPath().resolve("shop/auto-sell-chests.yml");
        loadRegistry();
        registerRecipe();
    }

    private static Component legacyComponent(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text == null ? "" : text);
    }

    public ItemStack createItem() {
        ItemStack item = new ItemStack(Material.CHEST);
        var meta = item.getItemMeta();
        meta.customName(legacyComponent("§6Platinum Auto-Sell Chest"));
        meta.lore(java.util.List.of(legacyComponent("§7Automatically sells eligible vanilla items"),
                legacyComponent("§7stored inside at regular intervals."), legacyComponent("§8Platinum utility")));
        item.setItemMeta(meta);
        return identities.tag(item, ITEM_ID);
    }

    private void registerRecipe() {
        NamespacedKey key = new NamespacedKey(plugin, "auto_sell_chest");
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, createItem());
        recipe.shape("HGH", "GCG", "HGH");
        recipe.setIngredient('H', Material.HOPPER);
        recipe.setIngredient('G', Material.GOLD_INGOT);
        recipe.setIngredient('C', Material.CHEST);
        Bukkit.addRecipe(recipe);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        boolean placingAutoSell = identities.is(event.getItemInHand(), ITEM_ID);
        if (block.getType() == Material.CHEST && wouldCreateAutoSellDoubleChest(block, placingAutoSell)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§cAuto-Sell Chests must remain single chests; they cannot be joined to another chest.");
            return;
        }
        if (!placingAutoSell) return;
        if (!(block.getState() instanceof TileState state) || !(block.getState() instanceof Chest)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§cAuto-Sell Chests must be placed as single chests.");
            return;
        }
        state.getPersistentDataContainer().set(blockKey, PersistentDataType.BYTE, (byte) 1);
        state.getPersistentDataContainer().set(new NamespacedKey(plugin, "auto_sell_owner"),
                PersistentDataType.STRING, event.getPlayer().getUniqueId().toString());
        if (!state.update(true, false)) {
            event.setCancelled(true);
            return;
        }
        locations.add(key(block));
        saveRegistry();
        event.getPlayer().sendMessage("§aAuto-Sell Chest registered. Eligible contents are sold every minute.");
    }

    @EventHandler(ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        Block block = inventoryBlock(event.getInventory());
        if (block == null || !(block.getState() instanceof Chest chest)
                || !chest.getPersistentDataContainer().has(blockKey, PersistentDataType.BYTE)) return;
        UUID owner = ownerId(chest);
        if (owner == null || (!owner.equals(player.getUniqueId())
                && !player.hasPermission("platinum.admin"))) {
            event.setCancelled(true);
            player.sendMessage("§cOnly the owner or a Platinum administrator can access this Auto-Sell Chest.");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryMove(InventoryMoveItemEvent event) {
        if (isAutoSellChest(event.getSource()) || isAutoSellChest(event.getDestination())) {
            event.setCancelled(true);
        }
    }

    private Block inventoryBlock(org.bukkit.inventory.Inventory inventory) {
        if (inventory.getLocation() == null) return null;
        return inventory.getLocation().getBlock();
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::isAutoSellChest);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::isAutoSellChest);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        if (isAutoSellChest(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(this::isAutoSellChest)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(this::isAutoSellChest)) event.setCancelled(true);
    }

    private boolean isAutoSellChest(Block block) {
        return block.getState() instanceof Chest chest
                && chest.getPersistentDataContainer().has(blockKey, PersistentDataType.BYTE);
    }

    private boolean wouldCreateAutoSellDoubleChest(Block placed, boolean placingAutoSell) {
        for (org.bukkit.block.BlockFace face : new org.bukkit.block.BlockFace[]{
                org.bukkit.block.BlockFace.NORTH, org.bukkit.block.BlockFace.SOUTH,
                org.bukkit.block.BlockFace.EAST, org.bukkit.block.BlockFace.WEST}) {
            Block adjacent = placed.getRelative(face);
            boolean adjacentIsChest = adjacent.getType() == Material.CHEST;
            boolean adjacentIsAutoSell = adjacentIsChest && isAutoSellChest(adjacent);
            if (AutoSellChestPlacementRules.rejectsAdjacentChest(
                    placingAutoSell, adjacentIsChest, adjacentIsAutoSell)) return true;
        }
        return false;
    }

    private boolean isAutoSellChest(org.bukkit.inventory.Inventory inventory) {
        Block block = inventoryBlock(inventory);
        return block != null && block.getState() instanceof Chest chest
                && chest.getPersistentDataContainer().has(blockKey, PersistentDataType.BYTE);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!(block.getState() instanceof Chest chest)
                || !chest.getPersistentDataContainer().has(blockKey, PersistentDataType.BYTE)) return;

        UUID owner = ownerId(chest);
        if (owner == null || (!owner.equals(event.getPlayer().getUniqueId())
                && !event.getPlayer().hasPermission("platinum.admin"))) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§cOnly the owner or a Platinum administrator can reclaim this Auto-Sell Chest.");
            return;
        }

        event.setDropItems(false);
        locations.remove(key(block));
        saveRegistry();
        for (ItemStack content : chest.getBlockInventory().getContents()) {
            if (content != null && content.getType() != Material.AIR) {
                block.getWorld().dropItemNaturally(block.getLocation(), content.clone());
            }
        }
        block.getWorld().dropItemNaturally(block.getLocation(), createItem());
        event.getPlayer().sendMessage("§7Auto-Sell Chest reclaimed.");
    }

    public void tick() {
        for (String locationKey : Set.copyOf(locations)) {
            String[] parts = locationKey.split(":");
            if (parts.length != 4) {
                locations.remove(locationKey);
                continue;
            }
            try {
                UUID worldId = UUID.fromString(parts[0]);
                var world = Bukkit.getWorld(worldId);
                if (world == null) continue;
                int x = Integer.parseInt(parts[1]), y = Integer.parseInt(parts[2]), z = Integer.parseInt(parts[3]);
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                Block block = world.getBlockAt(x, y, z);
                if (!(block.getState() instanceof Chest chest)
                        || !(block.getState() instanceof TileState tile)
                        || !tile.getPersistentDataContainer().has(blockKey, PersistentDataType.BYTE)) {
                    locations.remove(locationKey);
                    saveRegistry();
                    continue;
                }
                sellContents(chest);
            } catch (IllegalArgumentException invalid) {
                locations.remove(locationKey);
                saveRegistry();
            }
        }
    }

    private void sellContents(Chest chest) {
        var inventory = chest.getBlockInventory();
        ItemStack[] before = new ItemStack[inventory.getContents().length];
        for (int index = 0; index < before.length; index++) {
            ItemStack current = inventory.getItem(index);
            before[index] = current == null ? null : current.clone();
        }

        BigDecimal payout = BigDecimal.ZERO.setScale(2);
        int soldItems = 0;
        StringBuilder fingerprint = new StringBuilder();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack stack = before[slot];
            if (stack == null || stack.getAmount() <= 0 || stack.hasItemMeta()) continue;
            BigDecimal unitPrice = shop.products().stream()
                    .filter(product -> product.material() == stack.getType() && product.sellPrice().signum() > 0)
                    .map(product -> product.sellPrice().divide(BigDecimal.valueOf(product.amount()), 6, RoundingMode.DOWN))
                    .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            if (unitPrice.signum() <= 0) continue;
            payout = payout.add(unitPrice.multiply(BigDecimal.valueOf(stack.getAmount())))
                    .setScale(2, RoundingMode.DOWN);
            soldItems += stack.getAmount();
            fingerprint.append(slot).append(':').append(stack.getType().name())
                    .append(':').append(stack.getAmount()).append(';');
        }
        if (soldItems == 0 || payout.signum() <= 0) return;

        UUID owner = ownerId(chest);
        if (owner == null) {
            plugin.getLogger().warning("[Shop] Auto-Sell Chest has no valid owner; contents retained.");
            return;
        }

        long sequence = Math.max(0L, chest.getPersistentDataContainer()
                .getOrDefault(saleSequenceKey, PersistentDataType.LONG, 0L));
        String transactionId = AutoSellSaleIdentity.transactionId(
                key(chest.getBlock()), sequence, fingerprint.toString());
        EconomyResult result;
        try {
            // Credit before clearing stock. If the server stops after the
            // durable wallet commit but before the empty chest state is saved,
            // the unchanged snapshot retries with the same transaction ID.
            result = plugin.getEconomyModule().service().deposit(
                    owner, payout, transactionId, "Auto-Sell Chest at " + key(chest.getBlock()));
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("[Shop] Auto-Sell Chest payout failed; contents retained: "
                    + failure.getMessage());
            return;
        }
        if (!result.successful() && result.status() != EconomyResult.Status.DUPLICATE_TRANSACTION) {
            plugin.getLogger().warning("[Shop] Auto-Sell Chest payout rejected; contents retained.");
            return;
        }

        inventory.clear();
        chest.getPersistentDataContainer().set(saleSequenceKey, PersistentDataType.LONG, sequence + 1L);
        if (!chest.update(true, false)) {
            inventory.setContents(before);
            chest.getPersistentDataContainer().set(saleSequenceKey, PersistentDataType.LONG, sequence);
            plugin.getLogger().severe("[Shop] Auto-Sell Chest could not save its post-sale state; "
                    + "stock restored for idempotent reconciliation.");
            return;
        }
        plugin.getLogger().fine("[Shop] Auto-Sell Chest sold " + soldItems + " item(s) for "
                + payout + " using transaction " + transactionId + ".");
    }

    // Chest ownership is assigned on first successful placement and persisted in tile metadata.
    // The owner UUID is stored in the block PDC by the placement handler.
    private UUID ownerId(Chest chest) {
        TileState state = (TileState) chest;
        String owner = state.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "auto_sell_owner"), PersistentDataType.STRING);
        if (owner == null) return null;
        try { return UUID.fromString(owner); }
        catch (IllegalArgumentException invalid) { return null; }
    }

    private String key(Block block) {
        return block.getWorld().getUID() + ":" + block.getX() + ":" + block.getY() + ":" + block.getZ();
    }

    private String key(org.bukkit.block.BlockState block) {
        return key(block.getBlock());
    }

    private void loadRegistry() {
        try {
            Files.createDirectories(registryFile.getParent());
            if (Files.exists(registryFile)) registry.load(registryFile.toFile());
            locations.addAll(registry.getStringList("locations"));
        } catch (Exception failure) {
            plugin.getLogger().warning("[Shop] Could not load Auto-Sell Chest registry: " + failure.getMessage());
        }
    }

    private void saveRegistry() {
        registry.set("locations", locations.stream().sorted().toList());
        try {
            Path temp = registryFile.resolveSibling(registryFile.getFileName() + ".tmp");
            Files.writeString(temp, registry.saveToString());
            try {
                Files.move(temp, registryFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, registryFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failure) {
            plugin.getLogger().severe("[Shop] Failed to persist Auto-Sell Chest registry: " + failure.getMessage());
        }
    }
}
