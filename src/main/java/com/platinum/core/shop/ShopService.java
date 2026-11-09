package com.platinum.core.shop;

import com.platinum.Platinum;
import com.platinum.core.economy.EconomyResult;
import com.platinum.core.economy.EconomyService;
import org.bukkit.Material;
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

    private static final int MAX_PRODUCTS = 200;
    private final Platinum plugin;
    private final Map<String, ShopProduct> products = new LinkedHashMap<>();

    public ShopService(Platinum plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        reload();
    }

    public void reload() {
        products.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("core.shop.products");
        if (section == null) return;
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
                if (price.signum() <= 0 || price.compareTo(new BigDecimal("1000000000000.00")) > 0) {
                    throw new IllegalArgumentException("Price must be positive and within the economy limit.");
                }
                String name = item.getString("name", material.name().replace('_', ' '));
                products.put(id, new ShopProduct(id, material, amount, price, name));
            } catch (RuntimeException invalid) {
                plugin.getLogger().warning("[Shop] Ignoring product '" + rawId + "': " + invalid.getMessage());
            }
        }
        plugin.getLogger().info("[Shop] Loaded " + products.size() + " native shop product(s).");
    }

    public List<ShopProduct> products() {
        return Collections.unmodifiableList(new ArrayList<>(products.values()));
    }

    public ShopProduct product(String id) {
        return products.get(normalizeId(id));
    }

    public PurchaseResult purchase(Player player, String productId) {
        Objects.requireNonNull(player, "player");
        ShopProduct product = products.get(normalizeId(productId));
        if (product == null) return new PurchaseResult(Status.UNKNOWN_PRODUCT, null, "That product is unavailable.");
        if (!canFit(player.getInventory(), product.createItem())) {
            return new PurchaseResult(Status.INVENTORY_FULL, product, "Make room in your inventory first.");
        }

        EconomyService economy = plugin.getEconomyModule().service();
        String transactionId = "shop:" + UUID.randomUUID();
        EconomyResult debit = economy.withdraw(player.getUniqueId(), product.price(), transactionId,
                "Shop purchase: " + product.id());
        if (!debit.successful()) {
            Status status = debit.status() == EconomyResult.Status.INSUFFICIENT_FUNDS
                    ? Status.INSUFFICIENT_FUNDS : Status.PAYMENT_FAILED;
            return new PurchaseResult(status, product, debit.message());
        }

        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(product.createItem());
        if (!leftovers.isEmpty()) {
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

    private boolean canFit(Inventory inventory, ItemStack item) {
        Inventory simulation = org.bukkit.Bukkit.createInventory(null, inventory.getStorageContents().length);
        ItemStack[] contents = inventory.getStorageContents();
        for (int slot = 0; slot < contents.length; slot++) {
            simulation.setItem(slot, contents[slot] == null ? null : contents[slot].clone());
        }
        return simulation.addItem(item.clone()).isEmpty();
    }

    private static String normalizeId(String id) {
        String normalized = Objects.requireNonNull(id, "product id").trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
            throw new IllegalArgumentException("Invalid shop product ID: " + id);
        }
        return normalized;
    }

    public record ShopProduct(String id, Material material, int amount, BigDecimal price, String name) {
        public ItemStack createItem() {
            ItemStack item = new ItemStack(material, amount);
            org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
            if (meta != null && name != null && !name.isBlank()) {
                meta.setDisplayName(org.bukkit.ChatColor.GREEN + name);
                item.setItemMeta(meta);
            }
            return item;
        }
    }

    public enum Status {
        SUCCESS, UNKNOWN_PRODUCT, INVENTORY_FULL, INSUFFICIENT_FUNDS, PAYMENT_FAILED, REFUND_REQUIRED
    }

    public record PurchaseResult(Status status, ShopProduct product, String message) {
        public boolean successful() {
            return status == Status.SUCCESS;
        }
    }
}
