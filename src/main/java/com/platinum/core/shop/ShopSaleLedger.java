package com.platinum.core.shop;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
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

/**
 * Durable, atomic ledger for player marketplace sales from the native shop.
 *
 * A PREPARED sale is written before inventory stacks are marked and the wallet
 * is credited. The economy journal is the source of truth for whether payment
 * committed; APPLIED and COMPLETE record the subsequent inventory reconciliation.
 */
final class ShopSaleLedger {
    private static final long MAX_FILE_BYTES = 64L * 1024 * 1024;
    private static final int MAX_SALES = 100_000;
    private static final int MAX_LINES = 41;

    private final Path file;
    private final YamlConfiguration data = new YamlConfiguration();

    ShopSaleLedger(Path file) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        Files.createDirectories(this.file.getParent());
        if (Files.isRegularFile(this.file)) {
            if (Files.size(this.file) > MAX_FILE_BYTES) {
                throw new IOException("Shop sale ledger exceeds its 64 MiB safety limit.");
            }
            try {
                data.load(this.file.toFile());
                validate();
            } catch (InvalidConfigurationException | RuntimeException invalid) {
                throw new IOException("Shop sale ledger is invalid; refusing to discard sale records.", invalid);
            }
        }
    }

    synchronized void create(String id, UUID owner, String transactionId,
                             BigDecimal amount, List<Line> lines) throws IOException {
        if (!validId(id) || owner == null || transactionId == null || transactionId.isBlank()
                || transactionId.length() > 180 || amount == null || amount.signum() <= 0
                || amount.scale() > 2 || lines == null || lines.isEmpty() || lines.size() > MAX_LINES) {
            throw new IllegalArgumentException("Invalid shop sale.");
        }
        List<Line> safeLines = List.copyOf(lines);
        java.util.HashSet<Integer> slots = new java.util.HashSet<>();
        for (Line line : safeLines) {
            if (line == null || line.slot() < 0 || line.slot() >= MAX_LINES
                    || !slots.add(line.slot()) || line.original() == null
                    || line.original().getType().isAir() || line.take() < 1
                    || line.take() > line.original().getAmount()) {
                throw new IllegalArgumentException("Invalid shop sale inventory line.");
            }
        }
        ConfigurationSection section = data.getConfigurationSection("sales");
        if (section != null && section.getKeys(false).size() >= MAX_SALES) {
            throw new IOException("Shop sale ledger reached its safety limit.");
        }
        String path = path(id);
        if (data.contains(path + ".id")) throw new IllegalArgumentException("Shop sale ID already exists.");
        mutateAndPersist(() -> {
            data.set(path + ".id", id);
            data.set(path + ".owner", owner.toString());
            data.set(path + ".transaction", transactionId);
            data.set(path + ".amount", amount.toPlainString());
            data.set(path + ".state", State.PREPARED.name());
            for (int index = 0; index < safeLines.size(); index++) {
                Line line = safeLines.get(index);
                String linePath = path + ".lines." + index;
                data.set(linePath + ".slot", line.slot());
                data.set(linePath + ".original", line.original().clone());
                data.set(linePath + ".take", line.take());
            }
        });
    }

    synchronized void setState(String id, State state) throws IOException {
        Objects.requireNonNull(state, "state");
        String path = path(id);
        if (!data.contains(path + ".id")) throw new IllegalArgumentException("Unknown shop sale.");
        State previous = State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
        if (!allowed(previous, state)) {
            throw new IllegalStateException("Invalid shop sale transition " + previous + " -> " + state + ".");
        }
        mutateAndPersist(() -> data.set(path + ".state", state.name()));
    }

    synchronized State state(String id) {
        String path = path(id);
        if (!data.contains(path + ".id")) throw new IllegalArgumentException("Unknown shop sale.");
        return State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
    }

    synchronized List<Sale> salesFor(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        ConfigurationSection section = data.getConfigurationSection("sales");
        if (section == null) return List.of();
        List<Sale> result = new ArrayList<>();
        for (String id : section.getKeys(false)) {
            String path = path(id);
            if (!owner.toString().equals(data.getString(path + ".owner"))) continue;
            UUID saleOwner = UUID.fromString(data.getString(path + ".owner"));
            List<Line> lines = new ArrayList<>();
            ConfigurationSection savedLines = data.getConfigurationSection(path + ".lines");
            if (savedLines == null) throw new IllegalStateException("Shop sale has no inventory snapshot.");
            for (String key : savedLines.getKeys(false)) {
                String linePath = path + ".lines." + key;
                ItemStack original = data.getItemStack(linePath + ".original");
                if (original == null) throw new IllegalStateException("Shop sale inventory snapshot is missing.");
                lines.add(new Line(data.getInt(linePath + ".slot"), original,
                        data.getInt(linePath + ".take")));
            }
            result.add(new Sale(id, saleOwner, data.getString(path + ".transaction", ""),
                    new BigDecimal(data.getString(path + ".amount", "0")),
                    State.valueOf(data.getString(path + ".state", State.PREPARED.name())), lines));
        }
        return List.copyOf(result);
    }

    private boolean allowed(State from, State to) {
        return switch (from) {
            case PREPARED -> to == State.APPLIED || to == State.CANCELLED;
            case APPLIED -> to == State.COMPLETE;
            case COMPLETE, CANCELLED -> false;
        };
    }

    private void validate() throws IOException {
        ConfigurationSection section = data.getConfigurationSection("sales");
        if (section == null) return;
        if (section.getKeys(false).size() > MAX_SALES) throw new IOException("Shop sale count exceeds its safety limit.");
        for (String id : section.getKeys(false)) {
            String path = path(id);
            if (!id.equals(data.getString(path + ".id"))) throw new IOException("Shop sale ID does not match its key.");
            UUID.fromString(data.getString(path + ".owner"));
            String transaction = data.getString(path + ".transaction");
            if (transaction == null || transaction.isBlank() || transaction.length() > 180) {
                throw new IOException("Shop sale transaction ID is invalid.");
            }
            BigDecimal amount = new BigDecimal(data.getString(path + ".amount", "0"));
            if (amount.signum() <= 0 || amount.scale() > 2) throw new IOException("Shop sale amount is invalid.");
            State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
            ConfigurationSection lines = data.getConfigurationSection(path + ".lines");
            if (lines == null || lines.getKeys(false).isEmpty() || lines.getKeys(false).size() > MAX_LINES) {
                throw new IOException("Shop sale inventory snapshot is invalid.");
            }
            java.util.HashSet<Integer> slots = new java.util.HashSet<>();
            for (String key : lines.getKeys(false)) {
                String linePath = path + ".lines." + key;
                int slot = data.getInt(linePath + ".slot", -1);
                int take = data.getInt(linePath + ".take", 0);
                ItemStack original = data.getItemStack(linePath + ".original");
                if (slot < 0 || slot >= MAX_LINES || !slots.add(slot) || original == null
                        || original.getType().isAir() || take < 1 || take > original.getAmount()) {
                    throw new IOException("Shop sale inventory line is invalid.");
                }
            }
        }
    }

    private String path(String id) {
        if (!validId(id)) throw new IllegalArgumentException("Invalid shop sale ID.");
        return "sales." + id;
    }

    private boolean validId(String id) {
        return id != null && id.matches("[a-fA-F0-9-]{36}");
    }

    /** Restore memory if an atomic disk replacement fails. */
    private void mutateAndPersist(Runnable mutation) throws IOException {
        String previous = data.saveToString();
        mutation.run();
        try {
            persist();
        } catch (IOException failure) {
            try {
                data.loadFromString(previous);
            } catch (InvalidConfigurationException restoreFailure) {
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

    enum State { PREPARED, APPLIED, COMPLETE, CANCELLED }

    record Line(int slot, ItemStack original, int take) {
        Line {
            original = original == null ? null : original.clone();
        }
        @Override public ItemStack original() {
            return original == null ? null : original.clone();
        }
    }

    record Sale(String id, UUID owner, String transactionId, BigDecimal amount,
                State state, List<Line> lines) {
        Sale {
            lines = List.copyOf(lines);
        }
    }
}
