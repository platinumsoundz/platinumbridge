package com.platinum.core.shop;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Atomic YAML ledger for paid shop orders and their recoverable item snapshots. */
final class ShopOrderLedger {
    private static final int MAX_ORDERS = 100_000;
    private final Path file;
    private final ShopLedgerPersistence persistence;
    private final YamlConfiguration data = new YamlConfiguration();

    ShopOrderLedger(Path file) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        this.persistence = new ShopLedgerPersistence(this.file, "shop purchase ledger");
        try {
            YamlConfiguration loaded = persistence.load(ShopOrderLedger::validate);
            data.loadFromString(loaded.saveToString());
            validate(data);
        } catch (org.bukkit.configuration.InvalidConfigurationException | RuntimeException invalid) {
            throw new IOException("Shop purchase ledger is invalid; refusing to discard orders.", invalid);
        }
    }

    synchronized void create(String id, UUID owner, String transactionId,
                             BigDecimal price, ItemStack item) throws IOException {
        if (id == null || id.isBlank() || owner == null || transactionId == null
                || transactionId.isBlank() || price == null || price.signum() <= 0
                || item == null || item.getType().isAir()) {
            throw new IllegalArgumentException("Invalid shop order.");
        }
        String path = path(id);
        if (data.contains(path)) throw new IllegalArgumentException("Shop order ID already exists.");
        ConfigurationSection section = data.getConfigurationSection("orders");
        if (section != null && section.getKeys(false).size() >= MAX_ORDERS) {
            throw new IOException("Shop order ledger reached its safety limit.");
        }
        mutateAndPersist(() -> {
            data.set(path + ".id", id);
            data.set(path + ".owner", owner.toString());
            data.set(path + ".transaction", transactionId);
            data.set(path + ".price", price.toPlainString());
            data.set(path + ".item", item.clone());
            data.set(path + ".state", State.PREPARED.name());
        });
    }

    synchronized void setState(String id, State state) throws IOException {
        Objects.requireNonNull(state, "state");
        String path = path(id);
        if (!data.contains(path + ".id")) throw new IllegalArgumentException("Unknown shop order.");
        State previous = State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
        if (!allowed(previous, state)) {
            throw new IllegalStateException("Invalid shop order transition " + previous + " -> " + state + ".");
        }
        mutateAndPersist(() -> data.set(path + ".state", state.name()));
    }

    synchronized State state(String id) {
        String path = path(id);
        if (!data.contains(path + ".state")) throw new IllegalArgumentException("Unknown shop order.");
        return State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
    }

    synchronized List<Order> ordersFor(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        ConfigurationSection section = data.getConfigurationSection("orders");
        if (section == null) return List.of();
        List<Order> result = new ArrayList<>();
        for (String id : section.getKeys(false)) {
            String path = path(id);
            if (!owner.toString().equals(data.getString(path + ".owner"))) continue;
            ItemStack item = data.getItemStack(path + ".item");
            result.add(new Order(id, owner, data.getString(path + ".transaction", ""),
                    new BigDecimal(data.getString(path + ".price", "0")),
                    State.valueOf(data.getString(path + ".state", State.PREPARED.name())),
                    item == null ? null : item.clone()));
        }
        return List.copyOf(result);
    }

    static void validate(YamlConfiguration data) throws IOException {
        ConfigurationSection section = data.getConfigurationSection("orders");
        if (section == null) {
            if (!data.getKeys(false).isEmpty()) throw new IOException("Shop purchase ledger has an unexpected structure.");
            return;
        }
        if (data.getKeys(false).stream().anyMatch(key -> !key.equals("orders"))) {
            throw new IOException("Shop purchase ledger contains unexpected root fields.");
        }
        if (section.getKeys(false).size() > MAX_ORDERS) {
            throw new IOException("Shop purchase ledger exceeds its order limit.");
        }
        for (String id : section.getKeys(false)) {
            String path = path(id);
            if (!id.equals(data.getString(path + ".id"))
                    || data.getString(path + ".transaction") == null
                    || data.getString(path + ".transaction").isBlank()) {
                throw new IOException("Shop purchase order metadata is incomplete: " + id);
            }
            UUID.fromString(data.getString(path + ".owner"));
            BigDecimal price = new BigDecimal(data.getString(path + ".price", ""));
            if (price.signum() <= 0 || price.scale() > 2) {
                throw new IOException("Shop purchase order price is invalid: " + id);
            }
            Object rawItem = data.get(path + ".item");
            if (!(rawItem instanceof ItemStack item) || item.getType().isAir()) {
                throw new IOException("Shop purchase order item snapshot is invalid: " + id);
            }
            State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
        }
    }

    private boolean allowed(State from, State to) {
        return switch (from) {
            case PREPARED -> to == State.PAID || to == State.CANCELLED;
            case PAID -> to == State.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    private static String path(String id) {
        if (!isCanonicalUuid(id)) {
            throw new IllegalArgumentException("Invalid shop order ID.");
        }
        return "orders." + id;
    }

    private static boolean isCanonicalUuid(String value) {
        if (value == null) return false;
        try {
            return UUID.fromString(value).toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    /**
     * Keep the in-memory view aligned with disk. A failed atomic replacement
     * must not leave a phantom order/state transition visible to later calls.
     */
    private void mutateAndPersist(Runnable mutation) throws IOException {
        String previous = data.saveToString();
        mutation.run();
        try {
            persist();
        } catch (IOException failure) {
            try {
                data.loadFromString(previous);
            } catch (org.bukkit.configuration.InvalidConfigurationException restoreFailure) {
                failure.addSuppressed(restoreFailure);
            }
            throw failure;
        }
    }

    private void persist() throws IOException {
        persistence.save(data, ShopOrderLedger::validate);
    }

    enum State { PREPARED, PAID, DELIVERED, CANCELLED }
    record Order(String id, UUID owner, String transactionId, BigDecimal price,
                 State state, ItemStack item) { }
}
