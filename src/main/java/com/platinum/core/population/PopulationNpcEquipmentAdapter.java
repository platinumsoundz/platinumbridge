package com.platinum.core.population;

import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Maps a Mannequin's visible equipment to fixed durable NPC inventory slots. */
public final class PopulationNpcEquipmentAdapter {
    public static final int CARRIED_SLOTS = 36;
    public static final int ARMOUR_START = 36;
    public static final int MAIN_HAND_SLOT = 40;
    public static final int OFF_HAND_SLOT = 41;
    public static final int TOTAL_SLOTS = 42;

    private PopulationNpcEquipmentAdapter() { }

    public static PopulationNpcInventoryRecord capture(Mannequin mannequin,
                                                        List<ItemStack> carriedItems,
                                                        long nowEpochMillis) {
        Objects.requireNonNull(mannequin, "mannequin");
        Objects.requireNonNull(carriedItems, "carriedItems");
        if (carriedItems.size() > CARRIED_SLOTS) {
            throw new IllegalArgumentException("NPC carried inventory cannot exceed 36 slots.");
        }
        EntityEquipment equipment = Objects.requireNonNull(mannequin.getEquipment(),
                "mannequin equipment");
        List<ItemStack> slots = new ArrayList<>(Collections.nCopies(TOTAL_SLOTS, null));
        for (int i = 0; i < carriedItems.size(); i++) {
            ItemStack item = carriedItems.get(i);
            slots.set(i, item == null ? null : item.clone());
        }
        ItemStack[] armour = equipment.getArmorContents();
        for (int i = 0; i < 4; i++) {
            ItemStack item = i < armour.length ? armour[i] : null;
            slots.set(ARMOUR_START + i, item == null ? null : item.clone());
        }
        ItemStack mainHand = equipment.getItemInMainHand();
        ItemStack offHand = equipment.getItemInOffHand();
        slots.set(MAIN_HAND_SLOT, mainHand == null ? null : mainHand.clone());
        slots.set(OFF_HAND_SLOT, offHand == null ? null : offHand.clone());
        return PopulationNpcInventoryRecord.fromItems(
                mannequin.getPersistentDataContainer().getKeys().stream()
                        .filter(key -> key.getKey().equals("population_npc_id"))
                        .findFirst()
                        .map(key -> {
                            String raw = mannequin.getPersistentDataContainer().get(key,
                                    org.bukkit.persistence.PersistentDataType.STRING);
                            return raw == null ? null : java.util.UUID.fromString(raw);
                        })
                        .orElseThrow(() -> new IllegalArgumentException("Mannequin has no stable population NPC identity.")),
                nowEpochMillis, slots);
    }

    /** Restores visible equipment and returns the separate 36-slot carried inventory. */
    public static List<ItemStack> restore(Mannequin mannequin, PopulationNpcInventoryRecord record) {
        Objects.requireNonNull(mannequin, "mannequin");
        Objects.requireNonNull(record, "record");
        if (!mannequin.getPersistentDataContainer().getKeys().stream()
                .anyMatch(key -> key.getKey().equals("population_npc_id"))) {
            throw new IllegalArgumentException("Mannequin has no stable population NPC identity.");
        }
        List<ItemStack> slots = record.items();
        if (slots.size() != TOTAL_SLOTS) {
            throw new IllegalArgumentException("NPC equipment snapshot must contain exactly 42 slots.");
        }
        EntityEquipment equipment = Objects.requireNonNull(mannequin.getEquipment(), "mannequin equipment");
        ItemStack[] armour = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            ItemStack item = slots.get(ARMOUR_START + i);
            armour[i] = item == null ? null : item.clone();
        }
        equipment.setArmorContents(armour);
        ItemStack mainHand = slots.get(MAIN_HAND_SLOT);
        ItemStack offHand = slots.get(OFF_HAND_SLOT);
        equipment.setItemInMainHand(mainHand == null ? null : mainHand.clone());
        equipment.setItemInOffHand(offHand == null ? null : offHand.clone());
        List<ItemStack> carried = new ArrayList<>(CARRIED_SLOTS);
        for (int i = 0; i < CARRIED_SLOTS; i++) {
            ItemStack item = slots.get(i);
            carried.add(item == null ? null : item.clone());
        }
        return Collections.unmodifiableList(carried);
    }
}
