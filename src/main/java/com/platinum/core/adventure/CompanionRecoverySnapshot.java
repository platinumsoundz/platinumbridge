package com.platinum.core.adventure;

import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Tameable;
import org.bukkit.attribute.Attribute;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Duplication-safe, bounded snapshot of a registered companion's carried
 * equipment and supported inventory, plus its last pre-lethal health fraction.
 *
 * <p>Paper's NBT item codec is used instead of Java object serialization.
 * Snapshots are stored in the owner's existing companion content record.</p>
 */
public record CompanionRecoverySnapshot(String equipmentData, String inventoryData,
                                        double healthFraction) {
    public static final String EQUIPMENT_KEY = "recovery-equipment-v1";
    public static final String INVENTORY_KEY = "recovery-inventory-v1";
    public static final String HEALTH_KEY = "recovery-health-fraction";
    private static final int MAX_SERIALIZED_BYTES = 64 * 1024;
    private static final int EQUIPMENT_SLOTS = 6;

    public CompanionRecoverySnapshot {
        equipmentData = equipmentData == null ? "" : equipmentData;
        inventoryData = inventoryData == null ? "" : inventoryData;
        if (equipmentData.length() > 100_000 || inventoryData.length() > 100_000
                || !Double.isFinite(healthFraction)
                || healthFraction < 0.05D || healthFraction > 1.0D) {
            throw new IllegalArgumentException("Companion recovery snapshot is outside its safe bounds.");
        }
    }

    public static CompanionRecoverySnapshot capture(Tameable companion, double savedHealthFraction) {
        Objects.requireNonNull(companion, "companion");
        EntityEquipment equipment = companion.getEquipment();
        if (equipment == null) throw new IllegalStateException("Companion equipment is unavailable for recovery.");
        ItemStack[] equipmentItems = companion instanceof AbstractHorse
                ? new ItemStack[EQUIPMENT_SLOTS]
                : new ItemStack[] {
                    equipment.getItemInMainHand(),
                    equipment.getItemInOffHand(),
                    equipment.getHelmet(),
                    equipment.getChestplate(),
                    equipment.getLeggings(),
                    equipment.getBoots()
                };
        String encodedEquipment = encode(equipmentItems);

        String encodedInventory = companion instanceof AbstractHorse horse
                ? encode(horse.getInventory().getContents()) : "";
        double health = Double.isFinite(savedHealthFraction)
                ? Math.max(0.05D, Math.min(1.0D, savedHealthFraction)) : 0.5D;
        return new CompanionRecoverySnapshot(encodedEquipment, encodedInventory, health);
    }

    public static CompanionRecoverySnapshot fromMetadata(Map<String, String> metadata) {
        Objects.requireNonNull(metadata, "metadata");
        String equipment = metadata.getOrDefault(EQUIPMENT_KEY, "");
        String inventory = metadata.getOrDefault(INVENTORY_KEY, "");
        double health;
        try {
            health = Double.parseDouble(metadata.getOrDefault(HEALTH_KEY, "0.5"));
        } catch (NumberFormatException invalid) {
            throw new IllegalArgumentException("Stored companion recovery health is invalid.", invalid);
        }
        return new CompanionRecoverySnapshot(equipment, inventory, health);
    }

    public Map<String, String> toMetadata() {
        return Map.of(EQUIPMENT_KEY, equipmentData, INVENTORY_KEY, inventoryData,
                HEALTH_KEY, Double.toString(healthFraction));
    }

    public void restore(Tameable companion) {
        Objects.requireNonNull(companion, "companion");
        if (!equipmentData.isEmpty()) {
            ItemStack[] items = decode(equipmentData);
            if (items.length != EQUIPMENT_SLOTS) {
                throw new IllegalArgumentException("Stored companion equipment slot count is invalid.");
            }
            EntityEquipment equipment = companion.getEquipment();
            if (equipment == null) throw new IllegalStateException("Replacement companion equipment is unavailable.");
            equipment.setItemInMainHand(items[0]);
            equipment.setItemInOffHand(items[1]);
            equipment.setHelmet(items[2]);
            equipment.setChestplate(items[3]);
            equipment.setLeggings(items[4]);
            equipment.setBoots(items[5]);
        }

        if (!inventoryData.isEmpty()) {
            if (!(companion instanceof AbstractHorse horse)) {
                throw new IllegalStateException("Stored companion inventory requires a horse-family entity.");
            }
            Inventory inventory = horse.getInventory();
            ItemStack[] items = decode(inventoryData);
            if (items.length > inventory.getSize()) {
                throw new IllegalArgumentException("Stored companion inventory exceeds the replacement inventory size.");
            }
            inventory.clear();
            for (int slot = 0; slot < items.length; slot++) {
                inventory.setItem(slot, items[slot]);
            }
        }

        var maxHealth = companion.getAttribute(Attribute.MAX_HEALTH);
        double maximum = maxHealth == null ? 0.0D : maxHealth.getValue();
        if (Double.isFinite(maximum) && maximum > 0.0D) {
            companion.setHealth(Math.max(1.0D, Math.min(maximum, maximum * healthFraction)));
        }
    }

    /**
     * Removes only the exact item quantities included in this saved snapshot
     * from vanilla death drops. Unmatched drops are left untouched.
     */
    public void removeCapturedItemsFromDrops(List<ItemStack> drops) {
        Objects.requireNonNull(drops, "drops");
        List<ItemStack> captured = new ArrayList<>();
        if (!equipmentData.isEmpty()) captured.addAll(Arrays.asList(decode(equipmentData)));
        if (!inventoryData.isEmpty()) captured.addAll(Arrays.asList(decode(inventoryData)));

        for (ItemStack saved : captured) {
            if (saved == null || saved.isEmpty()) continue;
            int remaining = saved.getAmount();
            for (int index = 0; index < drops.size() && remaining > 0; ) {
                ItemStack drop = drops.get(index);
                if (drop == null || drop.isEmpty() || !drop.isSimilar(saved)) {
                    index++;
                    continue;
                }
                int removed = Math.min(remaining, drop.getAmount());
                remaining -= removed;
                int left = drop.getAmount() - removed;
                if (left <= 0) drops.remove(index);
                else {
                    drop.setAmount(left);
                    index++;
                }
            }
        }
    }

    private static String encode(ItemStack[] items) {
        byte[] bytes = ItemStack.serializeItemsAsBytes(items);
        if (bytes.length > MAX_SERIALIZED_BYTES) {
            throw new IllegalArgumentException("Companion inventory snapshot exceeds the 64 KiB safety limit.");
        }
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static ItemStack[] decode(String encoded) {
        if (encoded.length() > 100_000) {
            throw new IllegalArgumentException("Stored companion item snapshot exceeds the encoded size limit.");
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(encoded);
            if (bytes.length == 0 || bytes.length > MAX_SERIALIZED_BYTES) {
                throw new IllegalArgumentException("Stored companion item snapshot has an invalid size.");
            }
            return ItemStack.deserializeItemsFromBytes(bytes);
        } catch (IllegalArgumentException malformed) {
            throw new IllegalArgumentException("Stored companion item snapshot is corrupt.", malformed);
        }
    }
}
