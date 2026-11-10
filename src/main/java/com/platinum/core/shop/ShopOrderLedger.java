package com.platinum.core.shop;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Atomic YAML ledger for paid shop orders and their recoverable item snapshots. */
final class ShopOrderLedger {
    private static final int MAX_ORDERS = 100_000;
    private final Path file;
    private final YamlConfiguration data = new YamlConfiguration();

    ShopOrderLedger(Path file) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        Files.createDirectories(this.file.getParent());
        if (Files.exists(this.file)) {
            try {
                data.load(this.file.toFile());
            } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
                throw new IOException("Shop purchase ledger is invalid YAML; refusing to discard orders.", invalid);
            }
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

    private boolean allowed(State from, State to) {
        return switch (from) {
            case PREPARED -> to == State.PAID || to == State.CANCELLED;
            case PAID -> to == State.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    private String path(String id) {
        if (id == null || !id.matches("[a-fA-F0-9-]{36}")) {
            throw new IllegalArgumentException("Invalid shop order ID.");
        }
        return "orders." + id;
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
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temporary, data.saveToString(), StandardCharsets.UTF_8);
        try {
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failure) {
            Files.deleteIfExists(temporary);
            throw failure;
        }
    }

    enum State { PREPARED, PAID, DELIVERED, CANCELLED }
    record Order(String id, UUID owner, String transactionId, BigDecimal price,
                 State state, ItemStack item) { }
}
