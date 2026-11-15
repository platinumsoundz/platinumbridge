package com.platinum.core.shop;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import com.platinum.Platinum;
import com.platinum.core.economy.EconomyResult;
import com.platinum.core.economy.EconomyService;
import com.platinum.core.audit.PostCommitAudit;
import com.platinum.core.transaction.TransactionId;
import com.platinum.core.transaction.MarkedInventoryReceipt;
import org.bukkit.Material;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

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
public final class ShopService implements Listener {

    private static final int MAX_PRODUCTS = 3000;
    private final Platinum plugin;
    private final Map<String, ShopProduct> products = new LinkedHashMap<>();
    private final ShopOrderLedger orders;
    private final ShopSaleLedger sales;
    private final NamespacedKey deliveryKey;
    private final NamespacedKey saleKey;

    public ShopService(Platinum plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        try {
            this.orders = new ShopOrderLedger(plugin.getDataFolder().toPath().resolve("shop/purchases.yml"));
            this.sales = new ShopSaleLedger(plugin.getDataFolder().toPath().resolve("shop/sales.yml"));
        } catch (IOException failure) {
            throw new IllegalStateException("Could not open durable shop purchase ledger.", failure);
        }
        this.deliveryKey = com.platinum.core.persistence.PersistentDataKeys.key("shop_delivery_order");
        this.saleKey = com.platinum.core.persistence.PersistentDataKeys.key("shop_sale_order");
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
                    boolean buyEnabled = item.getBoolean("buy-enabled", true);
                    boolean sellEnabled = item.getBoolean("sell-enabled", sellPrice.signum() > 0);
                    String permission = item.getString("permission", "").trim();
                    boolean hasConfiguredTemplate = item.contains("item-stack");
                    ItemStack configuredTemplate = item.getItemStack("item-stack");
                    if (hasConfiguredTemplate && configuredTemplate == null) {
                        throw new IllegalArgumentException("Configured item-stack could not be decoded; refusing to replace it with a plain item.");
                    }
                    if (configuredTemplate != null) {
                        configuredTemplate = configuredTemplate.clone();
                        if (configuredTemplate.getType() != material || configuredTemplate.getAmount() != amount
                                || configuredTemplate.getType().isAir()) {
                            throw new IllegalArgumentException("Configured item-stack must match material and amount.");
                        }
                    }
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
                if (category.isEmpty()) category = "misc";
                if (category.equals("misc")
                        && plugin.getConfig().getBoolean("core.shop.catalogue.auto-categorize-misc", true)) {
                    String inferredCategory = spawnerType.isEmpty()
                            ? ShopCatalogueDefaults.category(material) : "spawners";
                    if (!inferredCategory.equals("misc")) category = inferredCategory;
                }
                if (!category.matches("[a-z0-9_-]{1,24}")) {
                    throw new IllegalArgumentException("Invalid marketplace category.");
                }
                products.put(id, new ShopProduct(id, category, material, amount, price, sellPrice,
                        name, spawnerType, configuredTemplate, buyEnabled, sellEnabled, permission));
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

    /**
     * Finds the configured sale product matching an item stack. Product
     * permissions and sell switches are applied before an item is quoted.
     */
    public ShopProduct saleProduct(Player player, ItemStack stack) {
        requirePrimaryThread();
        if (player == null || stack == null || stack.getType().isAir()) return null;
        for (ShopProduct product : products.values()) {
            if (product.sellEnabled() && product.sellPrice().signum() > 0
                    && hasProductPermission(player, product)
                    && stack.isSimilar(product.createItem())) {
                return product;
            }
        }
        return null;
    }

    /** Returns the exact displayed value for this stack using the configured bundle price. */
    public BigDecimal saleValue(Player player, ItemStack stack) {
        ShopProduct product = saleProduct(player, stack);
        return product == null ? BigDecimal.ZERO : saleValue(product, stack.getAmount());
    }

    /** Calculates a sale value for any positive quantity of a configured product. */
    public BigDecimal saleValue(ShopProduct product, int quantity) {
        if (product == null || quantity < 1 || !product.sellEnabled()
                || product.sellPrice().signum() <= 0) return BigDecimal.ZERO;
        return product.sellPrice().multiply(BigDecimal.valueOf(quantity))
                .divide(BigDecimal.valueOf(product.amount()), 2, RoundingMode.HALF_UP);
    }

    /** Preserves the original shop behaviour: sell one configured product bundle. */
    public SaleResult sell(Player player, String productId) {
        requirePrimaryThread();
        ShopProduct product;
        try {
            product = products.get(normalizeId(productId));
        } catch (RuntimeException invalidId) {
            return new SaleResult(false, null, 0, "That product is unavailable.");
        }
        if (product == null) return new SaleResult(false, null, 0, "That product is unavailable.");
        return sell(player, productId, product.amount());
    }

    /**
     * Sells an exact quantity of a configured item. This is used by the
     * inventory sell screen, where players may sell partial bundles.
     */
    public SaleResult sell(Player player, String productId, int quantity) {
        requirePrimaryThread();
        Objects.requireNonNull(player, "player");
        if (!player.isOnline()) return new SaleResult(false, null, 0, "You must be online to sell items.");
        ShopProduct product;
        try {
            product = products.get(normalizeId(productId));
        } catch (RuntimeException invalidId) {
            return new SaleResult(false, null, 0, "That product is unavailable.");
        }
        if (product == null) return new SaleResult(false, null, 0, "That product is unavailable.");
        if (!product.sellEnabled() || product.sellPrice().signum() <= 0) {
            return new SaleResult(false, product, 0, "This item cannot be sold here.");
        }
        if (!hasProductPermission(player, product)) {
            return new SaleResult(false, product, 0, "You do not have permission to sell this item.");
        }
        if (quantity < 1 || quantity > 2304) {
            return new SaleResult(false, product, 0, "That sale quantity is invalid.");
        }
        BigDecimal saleAmount = saleValue(product, quantity);
        if (saleAmount.signum() <= 0) {
            return new SaleResult(false, product, 0, "This item has no configured sale value.");
        }

        Inventory inventory = player.getInventory();
        List<ShopSaleLedger.Line> lines = new ArrayList<>();
        int remaining = quantity;
        for (int slot = 0; slot < inventory.getStorageContents().length && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType() != product.material()
                    || !stack.isSimilar(product.createItem())) continue;
            int take = Math.min(remaining, stack.getAmount());
            lines.add(new ShopSaleLedger.Line(slot, stack.clone(), take));
            remaining -= take;
        }
        if (remaining > 0) {
            return new SaleResult(false, product, 0,
                    "You no longer have the full quantity of " + product.name() + " available.");
        }

        String saleId = UUID.randomUUID().toString();
        String transactionId = "market:sell:" + saleId;
        try {
            sales.create(saleId, player.getUniqueId(), transactionId, saleAmount, lines);
        } catch (IOException failure) {
            plugin.getLogger().severe("[Shop] Could not persist sale intent: " + failure.getMessage());
            return new SaleResult(false, product, 0, "The sale could not be safely started. Please try again.");
        }

        // Mark the exact source stacks before paying. If the process stops
        // after the durable credit, the marker and original slot snapshots
        // let join recovery finish the removal without paying twice.
        for (ShopSaleLedger.Line line : lines) {
            ItemStack tagged = line.original().clone();
            var meta = tagged.getItemMeta();
            meta.getPersistentDataContainer().set(saleKey, PersistentDataType.STRING, saleId);
            tagged.setItemMeta(meta);
            inventory.setItem(line.slot(), tagged);
        }

        EconomyResult credit;
        try {
            credit = plugin.getEconomyModule().service().deposit(player.getUniqueId(), saleAmount,
                    transactionId, "Marketplace sale: " + product.id() + " x" + quantity);
        } catch (RuntimeException failure) {
            clearSaleMarkers(player, saleId);
            setSaleState(saleId, ShopSaleLedger.State.CANCELLED);
            return new SaleResult(false, product, 0, "The sale failed; your items were retained.");
        }
        if (!credit.successful() && credit.status() != EconomyResult.Status.DUPLICATE_TRANSACTION) {
            clearSaleMarkers(player, saleId);
            setSaleState(saleId, ShopSaleLedger.State.CANCELLED);
            return new SaleResult(false, product, 0, "The sale payment failed; your items were retained.");
        }

        if (applySaleRemoval(player, saleId, lines)) {
            setSaleState(saleId, ShopSaleLedger.State.APPLIED);
            boolean complete = setSaleState(saleId, ShopSaleLedger.State.COMPLETE);
            if (complete) clearSaleMarkers(player, saleId);
            recordShopAudit(player, "shop.sale", saleId, complete ? "SUCCESS" : "PENDING_RECONCILIATION",
                    "transaction=" + transactionId + ", product=" + product.id()
                            + ", quantity=" + quantity + ", amount=" + saleAmount);
            recordMerchantProgress(player);
            plugin.getLogger().info("[Shop] " + player.getUniqueId() + " sold " + product.id()
                    + " x" + quantity + " for " + saleAmount + " (sale " + saleId + ").");
            return new SaleResult(true, product, quantity,
                    "Sold " + quantity + " " + product.name() + " for " + saleAmount + ".");
        }

        recordShopAudit(player, "shop.sale", saleId, "PENDING_RECONCILIATION",
                "transaction=" + transactionId + ", product=" + product.id()
                        + ", quantity=" + quantity + ", amount=" + saleAmount);
        plugin.getLogger().severe("[Shop] Paid sale " + saleId
                + " requires inventory reconciliation; its receipt markers were retained.");
        return new SaleResult(true, product, quantity,
                "Sale paid. Your inventory is being reconciled; contact staff if the items remain.");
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
        if (product == null || !product.buyEnabled()) {
            return new PurchaseResult(Status.UNKNOWN_PRODUCT, null, "That product is unavailable for purchase.");
        }
        if (!hasProductPermission(player, product)) {
            return new PurchaseResult(Status.PAYMENT_FAILED, product, "You do not have permission to purchase this item.");
        }
        ItemStack delivery = createItem(product);
        if (!canFit(player.getInventory(), delivery)) {
            return new PurchaseResult(Status.INVENTORY_FULL, product, "Make room in your inventory first.");
        }

        EconomyService economy = plugin.getEconomyModule().service();
        String orderId = UUID.randomUUID().toString();
        TransactionId transactionKey = new TransactionId("shop", orderId);
        String transactionId = transactionKey.toString();
        try {
            orders.create(orderId, player.getUniqueId(), transactionId, product.price(), delivery);
        } catch (IOException failure) {
            plugin.getLogger().severe("[Shop] Could not persist purchase intent: " + failure.getMessage());
            return new PurchaseResult(Status.PAYMENT_FAILED, product,
                    "The purchase could not be safely started. Please try again.");
        }

        EconomyResult debit = economy.withdraw(player.getUniqueId(), product.price(), transactionKey,
                "Shop purchase: " + product.id());
        if (!debit.successful()) {
            try {
                orders.setState(orderId, ShopOrderLedger.State.CANCELLED);
            } catch (IOException failure) {
                plugin.getLogger().severe("[Shop] Could not close rejected purchase order " + orderId + ".");
            }
            Status status = debit.status() == EconomyResult.Status.INSUFFICIENT_FUNDS
                    ? Status.INSUFFICIENT_FUNDS : Status.PAYMENT_FAILED;
            return new PurchaseResult(status, product, debit.message());
        }

        try {
            orders.setState(orderId, ShopOrderLedger.State.PAID);
        } catch (IOException failure) {
            // PREPARED remains on disk. Recovery checks the durable economy
            // journal before deciding whether the order was actually charged.
            plugin.getLogger().severe("[Shop] Purchase " + orderId
                    + " was charged but its order state could not be refreshed; recovery will reconcile it.");
        }
        if (!deliver(player, orderId, delivery)) {
            recordShopAudit(player, "shop.purchase", orderId, "PENDING_DELIVERY",
                    "transaction=" + transactionId + ", product=" + product.id() + ", amount=" + product.price());
            return new PurchaseResult(Status.PENDING_DELIVERY, product,
                    "Payment received. Your item is waiting in purchase deliveries; make room and open the Marketplace again to receive it.");
        }
        recordShopAudit(player, "shop.purchase", orderId, "SUCCESS",
                "transaction=" + transactionId + ", product=" + product.id() + ", amount=" + product.price());
        recordMerchantProgress(player);
        plugin.getLogger().info("[Shop] " + player.getUniqueId() + " purchased "
                + product.id() + " for " + product.price() + " (order " + orderId + ").");
        return new PurchaseResult(Status.SUCCESS, product, "Purchase complete.");
    }

    private void recordShopAudit(Player player, String action, String target, String result, String details) {
        if (player == null || plugin.getAuditModule() == null) return;
        PostCommitAudit.record(
                () -> plugin.getAuditModule().audit().record(player.getName(), player.getUniqueId(),
                        action, target, result, details),
                message -> plugin.getLogger().warning("[Shop] " + message));
    }

    private boolean hasProductPermission(Player player, ShopProduct product) {
        return product.permission().isBlank() || player.hasPermission(product.permission());
    }

    private void recordMerchantProgress(Player player) {
        try {
            if (plugin.getProfessionModule().enabled()) plugin.getProfessionModule().recordCommerce(player);
        } catch (RuntimeException unavailable) {
            // Commerce remains committed even if optional profession progression is unavailable.
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        recoverPending(event.getPlayer());
    }

    /** Shared recovery entry point for login and Marketplace GUI access. */
    public void recoverPending(Player player) {
        requirePrimaryThread();
        recoverDeliveries(player);
        recoverSales(player);
    }

    /** Retry paid deliveries and reconcile orders interrupted between charge and receipt. */
    public void recoverDeliveries(Player player) {
        requirePrimaryThread();
        clearResolvedDeliveryMarkers(player);
        EconomyService economy = plugin.getEconomyModule().service();
        for (ShopOrderLedger.Order order : orders.ordersFor(player.getUniqueId())) {
            if (order.state() == ShopOrderLedger.State.PREPARED) {
                if (economy.hasProcessedTransaction(order.transactionId())) {
                    setOrderState(order.id(), ShopOrderLedger.State.PAID);
                } else {
                    setOrderState(order.id(), ShopOrderLedger.State.CANCELLED);
                    continue;
                }
            } else if (order.state() == ShopOrderLedger.State.DELIVERED) {
                removeDeliveryMarker(player, order.id());
                continue;
            } else if (order.state() != ShopOrderLedger.State.PAID) {
                continue;
            }

            ItemStack item = order.item();
            if (item == null) {
                plugin.getLogger().severe("[Shop] Paid order " + order.id()
                        + " has no recoverable item snapshot. Manual review required.");
                continue;
            }
            MarkedInventoryReceipt.Status receipt = MarkedInventoryReceipt.inspect(
                    player.getInventory(), deliveryKey, order.id(), item);
            if (receipt == MarkedInventoryReceipt.Status.COMPLETE) {
                if (setOrderState(order.id(), ShopOrderLedger.State.DELIVERED)) {
                    removeDeliveryMarker(player, order.id());
                }
                continue;
            }
            if (receipt == MarkedInventoryReceipt.Status.CONFLICT) {
                plugin.getLogger().severe("[Shop] Delivery receipt " + order.id()
                        + " conflicts with its stored item snapshot; manual review is required.");
                continue;
            }
            if (receipt == MarkedInventoryReceipt.Status.PARTIAL) {
                try {
                    MarkedInventoryReceipt.removeMarked(player.getInventory(), deliveryKey, order.id());
                } catch (RuntimeException cleanupFailure) {
                    plugin.getLogger().severe("[Shop] Partial delivery " + order.id()
                            + " could not be removed safely; recovery remains pending.");
                    continue;
                }
            }
            if (!deliver(player, order.id(), item)) {
                player.sendMessage("§eYou have a paid shop delivery waiting. Make room in your inventory and rejoin to receive it.");
            } else {
                recordShopAudit(player, "shop.purchase.recovered", order.id(), "SUCCESS",
                        "transaction=" + order.transactionId());
                player.sendMessage("§aRecovered a paid shop delivery from your purchase history.");
            }
        }
    }


    /** Reconcile marketplace sales whose wallet commit and inventory save were interrupted. */
    public void recoverSales(Player player) {
        requirePrimaryThread();
        clearResolvedSaleMarkers(player);
        EconomyService economy = plugin.getEconomyModule().service();
        for (ShopSaleLedger.Sale sale : sales.salesFor(player.getUniqueId())) {
            boolean committed = economy.hasProcessedTransaction(sale.transactionId());
            if (!committed) {
                if (sale.state() == ShopSaleLedger.State.PREPARED) {
                    clearSaleMarkers(player, sale.id());
                    setSaleState(sale.id(), ShopSaleLedger.State.CANCELLED);
                } else if (sale.state() != ShopSaleLedger.State.CANCELLED) {
                    plugin.getLogger().severe("[Shop] Sale ledger says " + sale.state()
                            + " but no committed economy transaction exists for " + sale.id()
                            + "; manual review required.");
                }
                continue;
            }
            if (sale.state() == ShopSaleLedger.State.CANCELLED
                    || sale.state() == ShopSaleLedger.State.COMPLETE) continue;
            if (applySaleRemoval(player, sale.id(), sale.lines())) {
                if (sale.state() == ShopSaleLedger.State.PREPARED) {
                    setSaleState(sale.id(), ShopSaleLedger.State.APPLIED);
                }
                if (setSaleState(sale.id(), ShopSaleLedger.State.COMPLETE)) {
                    clearSaleMarkers(player, sale.id());
                    recordShopAudit(player, "shop.sale.recovered", sale.id(), "SUCCESS",
                            "transaction=" + sale.transactionId());
                    player.sendMessage("§aA pending marketplace sale was safely reconciled.");
                }
            } else {
                player.sendMessage("§eA paid marketplace sale needs inventory reconciliation. Please contact staff.");
            }
        }
    }

    private boolean applySaleRemoval(Player player, String saleId, List<ShopSaleLedger.Line> lines) {
        Inventory inventory = player.getInventory();
        for (ShopSaleLedger.Line line : lines) {
            ItemStack current = inventory.getItem(line.slot());
            if (current == null || current.getType().isAir()) {
                // An entirely sold stack may already have been saved as empty.
                if (line.take() == line.original().getAmount()) continue;
                return false;
            }
            if (current.getType() != line.original().getType()) return false;
            String marker = current.hasItemMeta()
                    ? current.getItemMeta().getPersistentDataContainer().get(saleKey, PersistentDataType.STRING)
                    : null;
            boolean tagged = saleId.equals(marker);
            int originalAmount = line.original().getAmount();
            if (!tagged && current.hasItemMeta()) return false;
            if (current.getAmount() == originalAmount) {
                if (!tagged) {
                    var meta = current.getItemMeta();
                    meta.getPersistentDataContainer().set(saleKey, PersistentDataType.STRING, saleId);
                    current.setItemMeta(meta);
                }
                if (line.take() >= current.getAmount()) inventory.setItem(line.slot(), null);
                else {
                    current.setAmount(current.getAmount() - line.take());
                    inventory.setItem(line.slot(), current);
                }
            } else if (current.getAmount() == originalAmount - line.take()) {
                // The inventory reduction was saved before the sale ledger
                // state update; leave the remaining stack for marker cleanup.
                if (!tagged) {
                    var meta = current.getItemMeta();
                    meta.getPersistentDataContainer().set(saleKey, PersistentDataType.STRING, saleId);
                    current.setItemMeta(meta);
                    inventory.setItem(line.slot(), current);
                }
            } else if (current.getAmount() < originalAmount
                    && current.getAmount() > originalAmount - line.take()) {
                int alreadyRemoved = originalAmount - current.getAmount();
                int stillToRemove = line.take() - alreadyRemoved;
                if (!tagged) {
                    var meta = current.getItemMeta();
                    meta.getPersistentDataContainer().set(saleKey, PersistentDataType.STRING, saleId);
                    current.setItemMeta(meta);
                }
                if (stillToRemove >= current.getAmount()) inventory.setItem(line.slot(), null);
                else {
                    current.setAmount(current.getAmount() - stillToRemove);
                    inventory.setItem(line.slot(), current);
                }
            } else {
                return false;
            }
        }
        return true;
    }

    private void clearResolvedSaleMarkers(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (ItemStack item : contents) {
            if (item == null || !item.hasItemMeta()) continue;
            String marker = item.getItemMeta().getPersistentDataContainer()
                    .get(saleKey, PersistentDataType.STRING);
            if (marker == null) continue;
            try {
                ShopSaleLedger.State state = sales.state(marker);
                if (state == ShopSaleLedger.State.COMPLETE || state == ShopSaleLedger.State.CANCELLED) {
                    clearSaleMarkers(player, marker);
                }
            } catch (RuntimeException invalidReceipt) {
                plugin.getLogger().warning("[Shop] Ignoring malformed marketplace sale receipt on player inventory.");
            }
        }
    }

    private void clearSaleMarkers(Player player, String saleId) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || !item.hasItemMeta()) continue;
            var meta = item.getItemMeta();
            String marker = meta.getPersistentDataContainer().get(saleKey, PersistentDataType.STRING);
            if (!saleId.equals(marker)) continue;
            meta.getPersistentDataContainer().remove(saleKey);
            item.setItemMeta(meta);
            player.getInventory().setItem(slot, item);
        }
    }

    private boolean setSaleState(String saleId, ShopSaleLedger.State state) {
        try {
            sales.setState(saleId, state);
            return true;
        } catch (IOException failure) {
            plugin.getLogger().severe("[Shop] Could not persist sale " + saleId + " state " + state + ": "
                    + failure.getMessage());
            return false;
        }
    }

    private boolean deliver(Player player, String orderId, ItemStack rawItem) {
        ItemStack item = rawItem.clone();
        var meta = item.getItemMeta();
        if (meta == null) return false;
        meta.getPersistentDataContainer().set(deliveryKey, PersistentDataType.STRING, orderId);
        item.setItemMeta(meta);
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
        if (!leftovers.isEmpty()) {
            try {
                MarkedInventoryReceipt.removeMarked(player.getInventory(), deliveryKey, orderId);
            } catch (RuntimeException cleanupFailure) {
                plugin.getLogger().severe("[Shop] Partial delivery " + orderId
                        + " remains marked for safe retry: " + cleanupFailure.getMessage());
            }
            return false;
        }
        try {
            orders.setState(orderId, ShopOrderLedger.State.DELIVERED);
            removeDeliveryMarker(player, orderId);
            return true;
        } catch (IOException failure) {
            // Keep the receipt on the delivered stack. On next join the
            // ledger can recognise it and avoid issuing a second copy.
            plugin.getLogger().severe("[Shop] Delivery " + orderId
                    + " reached inventory but its receipt could not be saved; marker retained for recovery.");
            return true;
        }
    }

    private boolean hasDeliveryMarker(Player player, String orderId) {
        return findDeliveryMarker(player, orderId) != null;
    }

    private void clearResolvedDeliveryMarkers(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || !item.hasItemMeta()) continue;
            String marker = item.getItemMeta().getPersistentDataContainer()
                    .get(deliveryKey, PersistentDataType.STRING);
            if (marker == null) continue;
            try {
                ShopOrderLedger.State state = orders.state(marker);
                if (state == ShopOrderLedger.State.DELIVERED || state == ShopOrderLedger.State.CANCELLED) {
                    removeDeliveryMarker(player, marker);
                }
            } catch (RuntimeException invalidReceipt) {
                plugin.getLogger().warning("[Shop] Ignoring malformed purchase receipt on player inventory.");
            }
        }
    }

    private ItemStack findDeliveryMarker(Player player, String orderId) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            String marker = item.getItemMeta().getPersistentDataContainer()
                    .get(deliveryKey, PersistentDataType.STRING);
            if (orderId.equals(marker)) return item;
        }
        return null;
    }

    private void removeDeliveryMarker(Player player, String orderId) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || !item.hasItemMeta()) continue;
            var meta = item.getItemMeta();
            String marker = meta.getPersistentDataContainer().get(deliveryKey, PersistentDataType.STRING);
            if (!orderId.equals(marker)) continue;
            meta.getPersistentDataContainer().remove(deliveryKey);
            item.setItemMeta(meta);
            player.getInventory().setItem(slot, item);
        }
    }

    private boolean setOrderState(String orderId, ShopOrderLedger.State state) {
        try {
            orders.setState(orderId, state);
            return true;
        } catch (IOException failure) {
            plugin.getLogger().severe("[Shop] Could not persist purchase order " + orderId
                    + " state " + state + ": " + failure.getMessage());
            return false;
        }
    }

    private static Component legacyComponent(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text == null ? "" : text);
    }

    private ItemStack createItem(ShopProduct product) {
        ItemStack item = product.createItem();
        if (!product.spawnerType().isBlank()) {
            var meta = item.getItemMeta();
            meta.customName(legacyComponent("§6" + product.name()));
            meta.lore(List.of(legacyComponent("§7Native Platinum mob spawner"),
                    legacyComponent("§7Mob: §f" + product.spawnerType()),
                    legacyComponent("§8Place to configure the spawner")));
            meta.getPersistentDataContainer().set(
                    com.platinum.core.persistence.PersistentDataKeys.key("spawner_type"),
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
                              BigDecimal price, BigDecimal sellPrice, String name, String spawnerType,
                              ItemStack itemTemplate, boolean buyEnabled, boolean sellEnabled, String permission) {
        public ShopProduct(String id, String category, Material material, int amount,
                           BigDecimal price, BigDecimal sellPrice, String name, String spawnerType) {
            this(id, category, material, amount, price, sellPrice, name, spawnerType,
                    null, true, sellPrice != null && sellPrice.signum() > 0, "");
        }

        public ShopProduct {
            itemTemplate = itemTemplate == null ? null : itemTemplate.clone();
            permission = permission == null ? "" : permission.trim();
        }

        @Override
        public ItemStack itemTemplate() {
            return itemTemplate == null ? null : itemTemplate.clone();
        }

        public ItemStack createItem() {
            // An optional Bukkit ItemStack template preserves supported item
            // metadata/variants. Ordinary products remain plain vanilla stacks.
            return itemTemplate == null ? new ItemStack(material, amount) : itemTemplate.clone();
        }
    }

    public record SaleResult(boolean successful, ShopProduct product, int amount, String message) { }

    public enum Status {
        SUCCESS, UNKNOWN_PRODUCT, INVENTORY_FULL, INSUFFICIENT_FUNDS, PAYMENT_FAILED, REFUND_REQUIRED, PENDING_DELIVERY
    }

    public record PurchaseResult(Status status, ShopProduct product, String message) {
        public boolean successful() {
            return status == Status.SUCCESS;
        }
    }
}
