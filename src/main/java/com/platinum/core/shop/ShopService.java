package com.platinum.core.shop;

import com.platinum.Platinum;
import com.platinum.core.economy.EconomyResult;
import com.platinum.core.economy.EconomyService;
import org.bukkit.Material;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Native, config-driven shop catalogue and purchase service.
 * Purchases use the Platinum economy and never depend on an external shop plugin.
 */
public final class ShopService {

    private static final int MAX_PRODUCTS = 3000;
    private final Platinum plugin;
    private final Map<String, ShopProduct> products = new LinkedHashMap<>();

    public ShopService(Platinum plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        reload();
    }

    public void reload() {
        requirePrimaryThread();
        products.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("core.shop.products");
        if (section != null) {
            for (String rawId : section.getKeys(false)) {
                if (products.size() >= MAX_PRODUCTS) {
                    plugin.getLogger().warning("[Shop] Product limit reached; remaining entries ignored.");
                    break;
                }
                ConfigurationSection item = section.getConfigurationSection(rawId);
                if (item == null) continue;
                try {
                    String id = normalizeId(rawId);
                    Material material = Material.matchMaterial(item.getString("material", ""));
                    if (material == null || !material.isItem()) {
                        throw new IllegalArgumentException("Unknown or non-item material.");
                    }
                    int amount = item.getInt("amount", 1);
                    if (amount < 1 || amount > material.getMaxStackSize()) {
                        throw new IllegalArgumentException("Amount must be within the material stack limit.");
                    }
                    BigDecimal price = new BigDecimal(item.getString("price", "0"))
                            .setScale(2, RoundingMode.UNNECESSARY);
                    BigDecimal sellPrice = new BigDecimal(item.getString("sell-price", "0"))
                            .setScale(2, RoundingMode.UNNECESSARY);
                    if (price.signum() <= 0 || price.compareTo(new BigDecimal("1000000000000.00")) > 0
                            || sellPrice.signum() < 0 || sellPrice.compareTo(price) > 0) {
                        throw new IllegalArgumentException("Buy price must be positive; sell price must be between zero and buy price.");
                    }
                    String name = item.getString("name", material.name().replace('_', ' '));
                    String spawnerType = item.getString("spawner-type", "").trim().toUpperCase(Locale.ROOT);
                    if (!spawnerType.isEmpty()) {
                        if (material != Material.SPAWNER) {
                            throw new IllegalArgumentException("Spawner products must use SPAWNER material.");
                        }
                        org.bukkit.entity.EntityType type = org.bukkit.entity.EntityType.valueOf(spawnerType);
                        if (!java.util.Set.of("ZOMBIE", "SKELETON", "SPIDER", "CREEPER").contains(type.name())) {
                            throw new IllegalArgumentException("Spawner type is not in the supported marketplace whitelist.");
                    }
                }
                String category = item.getString("category", "misc").trim().toLowerCase(Locale.ROOT);
                if (!category.matches("[a-z0-9_-]{1,24}")) {
                    throw new IllegalArgumentException("Invalid marketplace category.");
                }
                products.put(id, new ShopProduct(id, category, material, amount, price, sellPrice, name, spawnerType));
            } catch (RuntimeException invalid) {
                plugin.getLogger().warning("[Shop] Ignoring product '" + rawId + "': " + invalid.getMessage());
            }
            }
        }
        if (plugin.getConfig().getBoolean("core.shop.catalogue.auto-include-vanilla-items", true)) {
            includeMissingVanillaItems();
        }
        plugin.getLogger().info("[Shop] Loaded " + products.size() + " native shop product(s).");
    }

    private void includeMissingVanillaItems() {
        java.util.Set<Material> alreadyListed = new java.util.HashSet<>();
        products.values().forEach(product -> alreadyListed.add(product.material()));
        BigDecimal sellRatio;
        try {
            sellRatio = new BigDecimal(plugin.getConfig().getString(
                    "core.shop.catalogue.default-sell-ratio", "0.20"));
        } catch (RuntimeException invalidRatio) {
            sellRatio = new BigDecimal("0.20");
        }
        if (sellRatio == null || sellRatio.signum() < 0 || sellRatio.compareTo(BigDecimal.ONE) > 0) {
            plugin.getLogger().warning("[Shop] Invalid generated sell ratio; using 0.20.");
            sellRatio = new BigDecimal("0.20");
        }
        BigDecimal maximumPrice;
        try {
            maximumPrice = new BigDecimal(plugin.getConfig().getString(
                    "core.shop.catalogue.maximum-generated-price", "100000000.00"));
        } catch (RuntimeException invalidMaximum) {
            maximumPrice = new BigDecimal("100000000.00");
        }
        if (maximumPrice == null || maximumPrice.signum() <= 0) {
            maximumPrice = new BigDecimal("100000000.00");
        }
        int generated = 0;
        for (Material material : Material.values()) {
            if (products.size() >= MAX_PRODUCTS) {
                plugin.getLogger().warning("[Shop] Generated catalogue reached the " + MAX_PRODUCTS + " product limit.");
                break;
            }
            if (!ShopCatalogueDefaults.isEligible(material) || alreadyListed.contains(material)) continue;
            String id = "vanilla_" + material.name().toLowerCase(Locale.ROOT);
            BigDecimal price = ShopCatalogueDefaults.buyPrice(material).min(maximumPrice)
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal sellPrice = price.multiply(sellRatio).setScale(2, RoundingMode.HALF_UP);
            if (price.signum() <= 0) continue;
            products.put(id, new ShopProduct(id, ShopCatalogueDefaults.category(material), material, 1,
                    price, sellPrice, ShopCatalogueDefaults.displayName(material), ""));
            alreadyListed.add(material);
            generated++;
        }
        plugin.getLogger().info("[Shop] Added " + generated + " automatically priced vanilla item(s).");
    }

    public List<ShopProduct> products() {
        return Collections.unmodifiableList(new ArrayList<>(products.values()));
    }

    public ShopProduct product(String id) {
        return products.get(normalizeId(id));
    }

    public List<String> categories() {
        return products.values().stream().map(ShopProduct::category).distinct().toList();
    }

    public List<ShopProduct> products(String category) {
        String normalized = Objects.requireNonNull(category, "category").trim().toLowerCase(Locale.ROOT);
        return products.values().stream().filter(product -> product.category().equals(normalized)).toList();
    }

    public SaleResult sell(Player player, String productId) {
        requirePrimaryThread();
        Objects.requireNonNull(player, "player");
        if (!player.isOnline()) {
            return new SaleResult(false, null, 0, "You must be online to sell items.");
        }
        ShopProduct product;
        try {
            product = products.get(normalizeId(productId));
        } catch (RuntimeException invalidId) {
            return new SaleResult(false, null, 0, "That product is unavailable.");
        }
        if (product == null) return new SaleResult(false, null, 0, "That product is unavailable.");
        if (product.sellPrice().signum() <= 0) {
            return new SaleResult(false, product, 0, "This item cannot be sold here.");
        }
        Inventory inventory = player.getInventory();
        ItemStack[] before = cloneContents(inventory.getStorageContents());
        int remaining = product.amount();
        for (int slot = 0; slot < inventory.getStorageContents().length && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType() != product.material() || stack.hasItemMeta()) continue;
            int take = Math.min(remaining, stack.getAmount());
            if (take == stack.getAmount()) inventory.setItem(slot, null);
            else {
                ItemStack reduced = stack.clone();
                reduced.setAmount(stack.getAmount() - take);
                inventory.setItem(slot, reduced);
            }
            remaining -= take;
        }
        int sold = product.amount() - remaining;
        if (remaining > 0) {
            inventory.setStorageContents(before);
            return new SaleResult(false, product, 0,
                    "You need the full bundle of " + product.amount() + " plain " + product.name() + ".");
        }
        BigDecimal payout = product.sellPrice();
        EconomyResult credit;
        try {
            credit = plugin.getEconomyModule().service().deposit(player.getUniqueId(), payout,
                    "market:sell:" + UUID.randomUUID(), "Marketplace sale: " + product.id() + " x" + sold);
        } catch (RuntimeException failure) {
            inventory.setStorageContents(before);
            return new SaleResult(false, product, 0, "The sale failed; your items were restored.");
        }
        if (!credit.successful()) {
            inventory.setStorageContents(before);
            return new SaleResult(false, product, 0, "The sale payment failed; your items were restored.");
        }
        plugin.getLogger().info("[Shop] " + player.getUniqueId() + " sold " + product.id()
                + " x" + sold + " for " + payout + ".");
        return new SaleResult(true, product, sold, "Sold " + sold + " for " + payout + ".");
    }

    public PurchaseResult purchase(Player player, String productId) {
        requirePrimaryThread();
        Objects.requireNonNull(player, "player");
        if (!player.isOnline()) {
            return new PurchaseResult(Status.PAYMENT_FAILED, null, "You must be online to make a purchase.");
        }
        String normalizedId;
        try {
            normalizedId = normalizeId(productId);
        } catch (IllegalArgumentException | NullPointerException invalidId) {
            return new PurchaseResult(Status.UNKNOWN_PRODUCT, null, "That product is unavailable.");
        }
        ShopProduct product = products.get(normalizedId);
        if (product == null) return new PurchaseResult(Status.UNKNOWN_PRODUCT, null, "That product is unavailable.");
        if (!canFit(player.getInventory(), createItem(product))) {
            return new PurchaseResult(Status.INVENTORY_FULL, product, "Make room in your inventory first.");
        }

        Inventory inventory = player.getInventory();
        ItemStack[] originalContents = cloneContents(inventory.getStorageContents());

        EconomyService economy = plugin.getEconomyModule().service();
        String transactionId = "shop:" + UUID.randomUUID();
        EconomyResult debit = economy.withdraw(player.getUniqueId(), product.price(), transactionId,
                "Shop purchase: " + product.id());
        if (!debit.successful()) {
            Status status = debit.status() == EconomyResult.Status.INSUFFICIENT_FUNDS
                    ? Status.INSUFFICIENT_FUNDS : Status.PAYMENT_FAILED;
            return new PurchaseResult(status, product, debit.message());
        }

        Map<Integer, ItemStack> leftovers = inventory.addItem(createItem(product));
        if (!leftovers.isEmpty()) {
            // addItem may have inserted part of a stack before returning leftovers.
            // Restore the exact pre-purchase storage snapshot before refunding, so a
            // failed delivery cannot become a free partial purchase.
            inventory.setStorageContents(originalContents);
            try {
                EconomyResult refund = economy.deposit(player.getUniqueId(), product.price(), transactionId + ":refund",
                        "Shop purchase inventory rollback: " + product.id());
                if (!refund.successful()) {
                    throw new IllegalStateException("Refund transaction was rejected: " + refund.status());
                }
            } catch (RuntimeException refundFailure) {
                plugin.getLogger().severe("[Shop] CRITICAL: purchase refund failed for "
                        + player.getUniqueId() + ", product=" + product.id()
                        + ", amount=" + product.price() + ". Manual review required.");
                return new PurchaseResult(Status.REFUND_REQUIRED, product,
                        "The item could not be delivered. Please contact an administrator.");
            }
            return new PurchaseResult(Status.INVENTORY_FULL, product,
                    "The item could not be delivered; the payment was refunded.");
        }
        plugin.getLogger().info("[Shop] " + player.getUniqueId() + " purchased "
                + product.id() + " for " + product.price() + ".");
        return new PurchaseResult(Status.SUCCESS, product, "Purchase complete.");
    }

    private ItemStack createItem(ShopProduct product) {
        ItemStack item = product.createItem();
        if (!product.spawnerType().isBlank()) {
            var meta = item.getItemMeta();
            meta.setDisplayName("§6" + product.name());
            meta.setLore(List.of("§7Native Platinum mob spawner",
                    "§7Mob: §f" + product.spawnerType(),
                    "§8Place to configure the spawner"));
            meta.getPersistentDataContainer().set(
                    new org.bukkit.NamespacedKey(plugin, "spawner_type"),
                    org.bukkit.persistence.PersistentDataType.STRING, product.spawnerType());
            item.setItemMeta(meta);
        }
        return item;
    }

    private boolean canFit(Inventory inventory, ItemStack item) {
        ItemStack[] contents = cloneContents(inventory.getStorageContents());
        Inventory simulation = Bukkit.createInventory(null, contents.length);
        simulation.setStorageContents(contents);
        return simulation.addItem(item.clone()).isEmpty();
    }

    private ItemStack[] cloneContents(ItemStack[] contents) {
        ItemStack[] copy = new ItemStack[contents.length];
        for (int slot = 0; slot < contents.length; slot++) {
            copy[slot] = contents[slot] == null ? null : contents[slot].clone();
        }
        return copy;
    }

    private static void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Shop operations must run on the server thread.");
        }
    }

    private static String normalizeId(String id) {
        String normalized = Objects.requireNonNull(id, "product id").trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
            throw new IllegalArgumentException("Invalid shop product ID: " + id);
        }
        return normalized;
    }

    public record ShopProduct(String id, String category, Material material, int amount,
                              BigDecimal price, BigDecimal sellPrice, String name, String spawnerType) {
        public ItemStack createItem() {
            // Keep ordinary catalogue stock as unmodified vanilla items. The
            // display name belongs in the menu, not on the purchased stack:
            // this lets players resell marketplace goods while the sell path
            // still rejects named, enchanted, damaged, or PDC-tagged custom items.
            return new ItemStack(material, amount);
        }
    }

    public record SaleResult(boolean successful, ShopProduct product, int amount, String message) { }

    public enum Status {
        SUCCESS, UNKNOWN_PRODUCT, INVENTORY_FULL, INSUFFICIENT_FUNDS, PAYMENT_FAILED, REFUND_REQUIRED
    }

    public record PurchaseResult(Status status, ShopProduct product, String message) {
        public boolean successful() {
            return status == Status.SUCCESS;
        }
    }
}
