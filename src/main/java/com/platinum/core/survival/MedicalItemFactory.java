package com.platinum.core.survival;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import com.platinum.core.item.ItemIdentityService;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;

/** Creates stable-ID medical supplies owned by PlatinumBridge. */
public final class MedicalItemFactory {
    public static final String BANDAGE = "medical.bandage";
    public static final String SPLINT = "medical.splint";
    public static final String ANTISEPTIC = "medical.antiseptic";
    public static final String ANTIBIOTICS = "medical.antibiotics";
    public static final String MEDICAL_KIT = "medical.kit";
    public static final String ACTIVATED_CHARCOAL = "medical.activated_charcoal";
    public static final String MEDICAL_STATION = "medical.station";
    private final ItemIdentityService identities;

    public MedicalItemFactory(ItemIdentityService identities) {
        this.identities = Objects.requireNonNull(identities, "identities");
    }

    public ItemStack create(String id) {
        Material material;
        String name;
        List<String> lore;
        switch (id.toLowerCase()) {
            case BANDAGE -> { material = Material.PAPER; name = "§fSterile Bandage"; lore = List.of("§7Stops active bleeding", "§8Platinum Medical Supply"); }
            case SPLINT -> { material = Material.STICK; name = "§eLimb Splint"; lore = List.of("§7Treats fractures", "§8Platinum Medical Supply"); }
            case ANTISEPTIC -> { material = Material.HONEY_BOTTLE; name = "§aAntiseptic"; lore = List.of("§7Cleans infected wounds", "§8Platinum Medical Supply"); }
            case ANTIBIOTICS -> { material = Material.POTION; name = "§bAntibiotics"; lore = List.of("§7Treats systemic infection", "§8Platinum Medical Supply"); }
            case MEDICAL_KIT -> { material = Material.CHEST; name = "§6Medical Kit"; lore = List.of("§7Treats bleeding and minor fractures", "§8Platinum Medical Supply"); }
            case ACTIVATED_CHARCOAL -> { material = Material.CHARCOAL; name = "§8Activated Charcoal"; lore = List.of("§7Treats food poisoning", "§8Platinum Medical Supply"); }
            case MEDICAL_STATION -> { material = Material.SMOKER; name = "§bMedical Station"; lore = List.of("§7Place to create an owner-bound treatment station", "§7Treatments take five seconds; leaving the station area cancels safely", "§8Platinum Medical Supply"); }
            default -> throw new IllegalArgumentException("Unknown medical item: " + id);
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        LegacyComponentSerializer legacy = LegacyComponentSerializer.legacySection();
        meta.customName(legacy.deserialize(name));
        meta.lore(lore.stream().map(legacy::deserialize).toList());
        item.setItemMeta(meta);
        return identities.tag(item, id);
    }
}
