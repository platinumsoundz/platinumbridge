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
        this.deliveryKey = new NamespacedKey(plugin, "shop_delivery_order");
        this.saleKey = new NamespacedKey(plugin, "shop_sale_order");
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
        if (!player.isOnline()) return new SaleResult(false, null, 0, "You must be online to sell items.");
        ShopProduct product;
        try {
            product = products.get(normalizeId(productId));
        } catch (RuntimeException invalidId) {
            return new SaleResult(false, null, 0, "That product is unavailable.");
        }
        if (product == null) return new SaleResult(false, null, 0, "That product is unavailable.");
        if (product.sellPrice().signum() <= 0) return new SaleResult(false, product, 0, "This item cannot be sold here.");

        Inventory inventory = player.getInventory();
        List<ShopSaleLedger.Line> lines = new ArrayList<>();
        int remaining = product.amount();
        for (int slot = 0; slot < inventory.getStorageContents().length && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType() != product.material() || stack.hasItemMeta()) continue;
            int take = Math.min(remaining, stack.getAmount());
            lines.add(new ShopSaleLedger.Line(slot, stack.clone(), take));
            remaining -= take;
        }
        if (remaining > 0) {
            return new SaleResult(false, product, 0,
                    "You need the full bundle of " + product.amount() + " plain " + product.name() + ".");
        }

        String saleId = UUID.randomUUID().toString();
        String transactionId = "market:sell:" + saleId;
        try {
            sales.create(saleId, player.getUniqueId(), transactionId, product.sellPrice(), lines);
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
            credit = plugin.getEconomyModule().service().deposit(player.getUniqueId(), product.sellPrice(),
                    transactionId, "Marketplace sale: " + product.id() + " x" + product.amount());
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
            if (setSaleState(saleId, ShopSaleLedger.State.COMPLETE)) clearSaleMarkers(player, saleId);
            recordMerchantProgress(player);
            plugin.getLogger().info("[Shop] " + player.getUniqueId() + " sold " + product.id()
                    + " x" + product.amount() + " for " + product.sellPrice() + " (sale " + saleId + ").");
            return new SaleResult(true, product, product.amount(),
                    "Sold " + product.amount() + " for " + product.sellPrice() + ".");
        }

        plugin.getLogger().severe("[Shop] Paid sale " + saleId
                + " requires inventory reconciliation; its receipt markers were retained.");
        return new SaleResult(true, product, product.amount(),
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
        if (product == null) return new PurchaseResult(Status.UNKNOWN_PRODUCT, null, "That product is unavailable.");
        ItemStack delivery = createItem(product);
        if (!canFit(player.getInventory(), delivery)) {
            return new PurchaseResult(Status.INVENTORY_FULL, product, "Make room in your inventory first.");
        }

        EconomyService economy = plugin.getEconomyModule().service();
        String orderId = UUID.randomUUID().toString();
        String transactionId = "shop:" + orderId;
        try {
            orders.create(orderId, player.getUniqueId(), transactionId, product.price(), delivery);
        } catch (IOException failure) {
            plugin.getLogger().severe("[Shop] Could not persist purchase intent: " + failure.getMessage());
            return new PurchaseResult(Status.PAYMENT_FAILED, product,
                    "The purchase could not be safely started. Please try again.");
        }

        EconomyResult debit = economy.withdraw(player.getUniqueId(), product.price(), transactionId,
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
            return new PurchaseResult(Status.PENDING_DELIVERY, product,
                    "Payment received. Your item is waiting in purchase deliveries; make room and open the Marketplace again to receive it.");
        }
        recordMerchantProgress(player);
        plugin.getLogger().info("[Shop] " + player.getUniqueId() + " purchased "
                + product.id() + " for " + product.price() + " (order " + orderId + ").");
        return new PurchaseResult(Status.SUCCESS, product, "Purchase complete.");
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

            if (hasDeliveryMarker(player, order.id())) {
                if (setOrderState(order.id(), ShopOrderLedger.State.DELIVERED)) {
                    removeDeliveryMarker(player, order.id());
                }
                continue;
            }
            ItemStack item = order.item();
            if (item == null) {
                plugin.getLogger().severe("[Shop] Paid order " + order.id()
                        + " has no recoverable item snapshot. Manual review required.");
                continue;
            }
            if (!deliver(player, order.id(), item)) {
                player.sendMessage("§eYou have a paid shop delivery waiting. Make room in your inventory and rejoin to receive it.");
            } else {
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
        if (!leftovers.isEmpty()) return false;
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
        SUCCESS, UNKNOWN_PRODUCT, INVENTORY_FULL, INSUFFICIENT_FUNDS, PAYMENT_FAILED, REFUND_REQUIRED, PENDING_DELIVERY
    }

    public record PurchaseResult(Status status, ShopProduct product, String message) {
        public boolean successful() {
            return status == Status.SUCCESS;
        }
    }
}

/** Atomic YAML ledger for paid shop orders and their recoverable item snapshots. */
final class ShopOrderLedger {
    private static final int MAX_ORDERS = 100_000;
    private final java.nio.file.Path file;
    private final org.bukkit.configuration.file.YamlConfiguration data =
            new org.bukkit.configuration.file.YamlConfiguration();
    private final java.util.Map<java.util.UUID, java.util.Set<String>> pendingByOwner = new java.util.HashMap<>();

    ShopOrderLedger(java.nio.file.Path file) throws java.io.IOException {
        this.file = java.util.Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        java.nio.file.Files.createDirectories(this.file.getParent());
        if (java.nio.file.Files.exists(this.file)) {
            try {
                data.load(this.file.toFile());
            } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
                throw new java.io.IOException("Shop purchase ledger is invalid YAML; refusing to discard orders.", invalid);
            }
        }
        rebuildPendingIndex();
    }

    synchronized void create(String id, java.util.UUID owner, String transactionId,
                             java.math.BigDecimal price, org.bukkit.inventory.ItemStack item) throws java.io.IOException {
        if (id == null || id.isBlank() || owner == null || transactionId == null
                || transactionId.isBlank() || price == null || price.signum() <= 0
                || item == null || item.getType().isAir()) {
            throw new IllegalArgumentException("Invalid shop order.");
        }
        String path = path(id);
        if (data.contains(path)) throw new IllegalArgumentException("Shop order ID already exists.");
        org.bukkit.configuration.ConfigurationSection section = data.getConfigurationSection("orders");
        if (section != null && section.getKeys(false).size() >= MAX_ORDERS) {
            throw new java.io.IOException("Shop order ledger reached its safety limit.");
        }
        String snapshot = data.saveToString();
        data.set(path + ".id", id);
        data.set(path + ".owner", owner.toString());
        data.set(path + ".transaction", transactionId);
        data.set(path + ".price", price.toPlainString());
        data.set(path + ".item", item.clone());
        data.set(path + ".state", State.PREPARED.name());
        persistOrRestore(snapshot);
        pendingByOwner.computeIfAbsent(owner, ignored -> new java.util.HashSet<>()).add(id);
    }

    synchronized void setState(String id, State state) throws java.io.IOException {
        java.util.Objects.requireNonNull(state, "state");
        String path = path(id);
        if (!data.contains(path + ".id")) throw new IllegalArgumentException("Unknown shop order.");
        State previous = State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
        boolean allowed = switch (previous) {
            case PREPARED -> state == State.PAID || state == State.CANCELLED;
            case PAID -> state == State.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
        if (!allowed) throw new IllegalStateException("Invalid shop order transition " + previous + " -> " + state + ".");
        String snapshot = data.saveToString();
        data.set(path + ".state", state.name());
        persistOrRestore(snapshot);
        java.util.UUID owner = java.util.UUID.fromString(data.getString(path + ".owner"));
        if (state == State.DELIVERED || state == State.CANCELLED) removePending(owner, id);
        else pendingByOwner.computeIfAbsent(owner, ignored -> new java.util.HashSet<>()).add(id);
    }

    synchronized State state(String id) {
        String orderPath = path(id);
        if (!data.contains(orderPath + ".state")) throw new IllegalArgumentException("Unknown shop order.");
        return State.valueOf(data.getString(orderPath + ".state"));
    }

    synchronized java.util.List<Order> ordersFor(java.util.UUID owner) {
        java.util.Objects.requireNonNull(owner, "owner");
        java.util.Set<String> ids = pendingByOwner.getOrDefault(owner, java.util.Set.of());
        java.util.List<Order> result = new java.util.ArrayList<>();
        for (String id : ids) {
            String path = path(id);
            State orderState = State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
            if (orderState == State.DELIVERED || orderState == State.CANCELLED) continue;
            org.bukkit.inventory.ItemStack item = data.getItemStack(path + ".item");
            result.add(new Order(id, owner, data.getString(path + ".transaction", ""),
                    new java.math.BigDecimal(data.getString(path + ".price", "0")),
                    orderState, item == null ? null : item.clone()));
        }
        return java.util.List.copyOf(result);
    }

    private void rebuildPendingIndex() throws java.io.IOException {
        org.bukkit.configuration.ConfigurationSection section = data.getConfigurationSection("orders");
        if (section == null) return;
        if (section.getKeys(false).size() > MAX_ORDERS) throw new java.io.IOException("Shop order ledger exceeds its safety limit.");
        for (String id : section.getKeys(false)) {
            String path = path(id);
            java.util.UUID owner;
            State state;
            try {
                owner = java.util.UUID.fromString(data.getString(path + ".owner", ""));
                state = State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
            } catch (RuntimeException invalid) {
                throw new java.io.IOException("Shop order ledger contains invalid identity/state for " + id + ".", invalid);
            }
            if (state == State.PREPARED || state == State.PAID) {
                pendingByOwner.computeIfAbsent(owner, ignored -> new java.util.HashSet<>()).add(id);
            }
        }
    }

    private void removePending(java.util.UUID owner, String id) {
        java.util.Set<String> ids = pendingByOwner.get(owner);
        if (ids == null) return;
        ids.remove(id);
        if (ids.isEmpty()) pendingByOwner.remove(owner);
    }

    private String path(String id) {
        if (id == null || !id.matches("[a-fA-F0-9-]{36}")) throw new IllegalArgumentException("Invalid shop order ID.");
        return "orders." + id;
    }

    private void persistOrRestore(String snapshot) throws java.io.IOException {
        try {
            persist();
        } catch (java.io.IOException failure) {
            try {
                data.loadFromString(snapshot);
            } catch (org.bukkit.configuration.InvalidConfigurationException restoreFailure) {
                failure.addSuppressed(restoreFailure);
            }
            throw failure;
        }
    }

    private void persist() throws java.io.IOException {
        java.nio.file.Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        java.nio.file.Files.writeString(temporary, data.saveToString(), java.nio.charset.StandardCharsets.UTF_8);
        try {
            try {
                java.nio.file.Files.move(temporary, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                java.nio.file.Files.move(temporary, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (java.io.IOException failure) {
            java.nio.file.Files.deleteIfExists(temporary);
            throw failure;
        }
    }

    enum State { PREPARED, PAID, DELIVERED, CANCELLED }
    record Order(String id, java.util.UUID owner, String transactionId, java.math.BigDecimal price,
                 State state, org.bukkit.inventory.ItemStack item) { }
}


/** Durable intent journal for marketplace item removals and wallet credits. */
final class ShopSaleLedger {
    private static final int MAX_SALES = 100_000;
    private final java.nio.file.Path file;
    private final org.bukkit.configuration.file.YamlConfiguration data =
            new org.bukkit.configuration.file.YamlConfiguration();
    private final java.util.Map<java.util.UUID, java.util.Set<String>> pendingByOwner = new java.util.HashMap<>();

    ShopSaleLedger(java.nio.file.Path file) throws java.io.IOException {
        this.file = java.util.Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        java.nio.file.Files.createDirectories(this.file.getParent());
        if (java.nio.file.Files.exists(this.file)) {
            try {
                data.load(this.file.toFile());
            } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
                throw new java.io.IOException("Shop sale ledger is invalid YAML; refusing to discard sale intents.", invalid);
            }
        }
        rebuildPendingIndex();
    }

    synchronized void create(String id, java.util.UUID owner, String transactionId,
                             java.math.BigDecimal payout, java.util.List<Line> lines) throws java.io.IOException {
        String path = path(id);
        if (data.contains(path) || owner == null || transactionId == null || transactionId.isBlank()
                || payout == null || payout.signum() <= 0 || lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("Invalid marketplace sale intent.");
        }
        org.bukkit.configuration.ConfigurationSection existing = data.getConfigurationSection("sales");
        if (existing != null && existing.getKeys(false).size() >= MAX_SALES) {
            throw new java.io.IOException("Marketplace sale ledger reached its safety limit.");
        }
        for (Line line : lines) {
            if (line == null || line.slot() < 0 || line.slot() >= 36 || line.original() == null
                    || line.original().getType().isAir() || line.original().hasItemMeta()
                    || line.take() < 1 || line.take() > line.original().getAmount()) {
                throw new IllegalArgumentException("Invalid marketplace sale item snapshot.");
            }
        }
        String snapshot = data.saveToString();
        data.set(path + ".id", id);
        data.set(path + ".owner", owner.toString());
        data.set(path + ".transaction", transactionId);
        data.set(path + ".payout", payout.toPlainString());
        data.set(path + ".state", State.PREPARED.name());
        for (int index = 0; index < lines.size(); index++) {
            Line line = lines.get(index);
            data.set(path + ".items." + index + ".slot", line.slot());
            data.set(path + ".items." + index + ".original", line.original().clone());
            data.set(path + ".items." + index + ".take", line.take());
        }
        persistOrRestore(snapshot);
        pendingByOwner.computeIfAbsent(owner, ignored -> new java.util.HashSet<>()).add(id);
    }

    synchronized void setState(String id, State next) throws java.io.IOException {
        String path = path(id);
        State current = State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
        boolean allowed = switch (current) {
            case PREPARED -> next == State.APPLIED || next == State.CANCELLED;
            case APPLIED -> next == State.COMPLETE;
            case COMPLETE, CANCELLED -> false;
        };
        if (!allowed) throw new IllegalStateException("Invalid sale transition " + current + " -> " + next + ".");
        String snapshot = data.saveToString();
        data.set(path + ".state", next.name());
        persistOrRestore(snapshot);
        java.util.UUID owner = java.util.UUID.fromString(data.getString(path + ".owner"));
        if (next == State.COMPLETE || next == State.CANCELLED) removePending(owner, id);
        else pendingByOwner.computeIfAbsent(owner, ignored -> new java.util.HashSet<>()).add(id);
    }

    synchronized State state(String id) {
        String salePath = path(id);
        if (!data.contains(salePath + ".state")) throw new IllegalArgumentException("Unknown marketplace sale.");
        return State.valueOf(data.getString(salePath + ".state"));
    }

    synchronized java.util.List<Sale> salesFor(java.util.UUID owner) {
        java.util.Set<String> ids = pendingByOwner.getOrDefault(owner, java.util.Set.of());
        java.util.List<Sale> result = new java.util.ArrayList<>();
        for (String id : ids) {
            String path = path(id);
            State saleState = State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
            if (saleState == State.COMPLETE || saleState == State.CANCELLED) continue;
            org.bukkit.configuration.ConfigurationSection itemSection = data.getConfigurationSection(path + ".items");
            java.util.List<Line> lines = new java.util.ArrayList<>();
            if (itemSection != null) {
                for (String index : itemSection.getKeys(false)) {
                    org.bukkit.inventory.ItemStack original = data.getItemStack(path + ".items." + index + ".original");
                    if (original == null) throw new IllegalStateException("Sale intent is missing an item snapshot.");
                    lines.add(new Line(data.getInt(path + ".items." + index + ".slot"),
                            original.clone(), data.getInt(path + ".items." + index + ".take")));
                }
            }
            result.add(new Sale(id, owner, data.getString(path + ".transaction", ""),
                    saleState, java.util.List.copyOf(lines)));
        }
        return java.util.List.copyOf(result);
    }

    private void rebuildPendingIndex() throws java.io.IOException {
        org.bukkit.configuration.ConfigurationSection section = data.getConfigurationSection("sales");
        if (section == null) return;
        if (section.getKeys(false).size() > MAX_SALES) throw new java.io.IOException("Marketplace sale ledger exceeds its safety limit.");
        for (String id : section.getKeys(false)) {
            String path = path(id);
            java.util.UUID owner;
            State state;
            try {
                owner = java.util.UUID.fromString(data.getString(path + ".owner", ""));
                state = State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
            } catch (RuntimeException invalid) {
                throw new java.io.IOException("Marketplace sale ledger contains invalid identity/state for " + id + ".", invalid);
            }
            if (state == State.PREPARED || state == State.APPLIED) {
                pendingByOwner.computeIfAbsent(owner, ignored -> new java.util.HashSet<>()).add(id);
            }
        }
    }

    private void removePending(java.util.UUID owner, String id) {
        java.util.Set<String> ids = pendingByOwner.get(owner);
        if (ids == null) return;
        ids.remove(id);
        if (ids.isEmpty()) pendingByOwner.remove(owner);
    }

    private String path(String id) {
        if (id == null || !id.matches("[a-fA-F0-9-]{36}")) throw new IllegalArgumentException("Invalid sale ID.");
        return "sales." + id;
    }

    private void persistOrRestore(String snapshot) throws java.io.IOException {
        try {
            persist();
        } catch (java.io.IOException failure) {
            try {
                data.loadFromString(snapshot);
            } catch (org.bukkit.configuration.InvalidConfigurationException restoreFailure) {
                failure.addSuppressed(restoreFailure);
            }
            throw failure;
        }
    }

    private void persist() throws java.io.IOException {
        java.nio.file.Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        java.nio.file.Files.writeString(temporary, data.saveToString(), java.nio.charset.StandardCharsets.UTF_8);
        try {
            try {
                java.nio.file.Files.move(temporary, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                java.nio.file.Files.move(temporary, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (java.io.IOException failure) {
            java.nio.file.Files.deleteIfExists(temporary);
            throw failure;
        }
    }

    enum State { PREPARED, APPLIED, COMPLETE, CANCELLED }
    record Line(int slot, org.bukkit.inventory.ItemStack original, int take) { }
    record Sale(String id, java.util.UUID owner, String transactionId, State state, java.util.List<Line> lines) { }
}
