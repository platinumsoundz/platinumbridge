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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Atomic YAML ledger for marketplace sales and inventory-removal recovery. */
final class ShopSaleLedger {
    private static final int MAX_SALES = 100_000;
    private static final int MAX_LINES = 41;

    private final Path file;
    private final YamlConfiguration data = new YamlConfiguration();

    ShopSaleLedger(Path file) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        Files.createDirectories(this.file.getParent());
        if (Files.isRegularFile(this.file)) {
            if (Files.size(this.file) > 32L * 1024L * 1024L) {
                throw new IOException("Shop sale ledger exceeds its 32 MiB safety limit.");
            }
            try {
                data.load(this.file.toFile());
                validate();
            } catch (InvalidConfigurationException | RuntimeException invalid) {
                throw new IOException("Shop sale ledger is invalid; refusing to discard receipts.", invalid);
            }
        }
    }

    synchronized void create(String id, UUID owner, String transactionId,
                             BigDecimal amount, List<Line> lines) throws IOException {
        if (!validId(id) || owner == null || transactionId == null || transactionId.isBlank()
                || amount == null || amount.signum() <= 0 || amount.scale() > 2
                || lines == null || lines.isEmpty() || lines.size() > MAX_LINES) {
            throw new IllegalArgumentException("Invalid marketplace sale.");
        }
        String path = path(id);
        if (data.contains(path)) throw new IllegalArgumentException("Sale ID already exists.");
        ConfigurationSection section = data.getConfigurationSection("sales");
        if (section != null && section.getKeys(false).size() >= MAX_SALES) {
            throw new IOException("Shop sale ledger reached its safety limit.");
        }
        List<Map<String, Object>> encoded = new ArrayList<>();
        for (Line line : lines) {
            if (line == null || line.slot() < 0 || line.slot() >= 41
                    || line.original() == null || line.original().getType().isAir()
                    || line.take() < 1 || line.take() > line.original().getAmount()) {
                throw new IllegalArgumentException("Invalid marketplace sale inventory snapshot.");
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("slot", line.slot());
            row.put("original", line.original().clone());
            row.put("take", line.take());
            encoded.add(row);
        }
        mutateAndPersist(() -> {
            data.set(path + ".id", id);
            data.set(path + ".owner", owner.toString());
            data.set(path + ".transaction", transactionId);
            data.set(path + ".amount", amount.toPlainString());
            data.set(path + ".state", State.PREPARED.name());
            data.set(path + ".lines", encoded);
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
        if (!data.contains(path + ".state")) throw new IllegalArgumentException("Unknown shop sale.");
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
            List<Line> lines = new ArrayList<>();
            List<?> rows = data.getList(path + ".lines");
            if (rows == null || rows.isEmpty() || rows.size() > MAX_LINES) {
                throw new IllegalStateException("Shop sale has missing or oversized inventory snapshots: " + id);
            }
            for (Object value : rows) {
                if (!(value instanceof Map<?, ?> row)
                        || !(row.get("slot") instanceof Number slot)
                        || !(row.get("take") instanceof Number take)
                        || !(row.get("original") instanceof ItemStack original)) {
                    throw new IllegalStateException("Shop sale inventory snapshot is invalid: " + id);
                }
                lines.add(new Line(slot.intValue(), original.clone(), take.intValue()));
            }
            result.add(new Sale(id, owner, data.getString(path + ".transaction", ""),
                    new BigDecimal(data.getString(path + ".amount", "0")),
                    State.valueOf(data.getString(path + ".state", State.PREPARED.name())),
                    List.copyOf(lines)));
        }
        return List.copyOf(result);
    }

    private void validate() throws IOException {
        ConfigurationSection section = data.getConfigurationSection("sales");
        if (section == null) return;
        if (section.getKeys(false).size() > MAX_SALES) throw new IOException("Shop sale ledger exceeds its sale limit.");
        for (String id : section.getKeys(false)) {
            String path = path(id);
            if (!id.equals(data.getString(path + ".id"))
                    || data.getString(path + ".owner") == null
                    || data.getString(path + ".transaction") == null
                    || data.getString(path + ".amount") == null) {
                throw new IOException("Shop sale metadata is incomplete: " + id);
            }
            UUID.fromString(data.getString(path + ".owner"));
            new BigDecimal(data.getString(path + ".amount"));
            State.valueOf(data.getString(path + ".state", State.PREPARED.name()));
            List<?> rows = data.getList(path + ".lines");
            if (rows == null || rows.isEmpty() || rows.size() > MAX_LINES) {
                throw new IOException("Shop sale inventory snapshots are invalid: " + id);
            }
            for (Object value : rows) {
                if (!(value instanceof Map<?, ?> row)
                        || !(row.get("slot") instanceof Number slot)
                        || !(row.get("take") instanceof Number take)
                        || !(row.get("original") instanceof ItemStack original)
                        || slot.intValue() < 0 || slot.intValue() >= 41
                        || take.intValue() < 1 || take.intValue() > original.getAmount()
                        || original.getType().isAir()) {
                    throw new IOException("Shop sale inventory snapshot is invalid: " + id);
                }
            }
        }
    }

    private static boolean allowed(State from, State to) {
        return switch (from) {
            case PREPARED -> to == State.APPLIED || to == State.CANCELLED;
            case APPLIED -> to == State.COMPLETE;
            case COMPLETE, CANCELLED -> false;
        };
    }

    private static boolean validId(String id) {
        return id != null && id.matches("[a-fA-F0-9-]{36}");
    }

    private static String path(String id) {
        if (!validId(id)) throw new IllegalArgumentException("Invalid shop sale ID.");
        return "sales." + id;
    }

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
        @Override public ItemStack original() { return original == null ? null : original.clone(); }
    }

    record Sale(String id, UUID owner, String transactionId, BigDecimal amount,
                State state, List<Line> lines) {
        Sale { lines = List.copyOf(lines); }
    }
}
