package com.platinum.core.shop;

import org.bukkit.Material;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import java.util.HashSet;
import java.util.Collection;

/**
 * Deterministic fallback pricing for vanilla items not explicitly configured
 * in config.yml. Explicit catalogue entries always take precedence.
 */
public final class ShopCatalogueDefaults {

    private static final Set<String> NEVER_SELL_AS_VANILLA = Set.of(
            "AIR", "CAVE_AIR", "VOID_AIR",
            "BARRIER", "BEDROCK", "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK",
            "REPEATING_COMMAND_BLOCK", "COMMAND_BLOCK_MINECART",
            "STRUCTURE_BLOCK", "STRUCTURE_VOID", "JIGSAW", "DEBUG_STICK",
            "LIGHT", "KNOWLEDGE_BOOK", "SPAWNER", "END_PORTAL_FRAME",
            "REINFORCED_DEEPSLATE", "BUDDING_AMETHYST"
    );

    private ShopCatalogueDefaults() { }

    public static boolean isEligible(Material material) {
        return material != null && material.isItem() && !material.isAir()
                && !NEVER_SELL_AS_VANILLA.contains(material.name());
    }

    /**
     * Materials already represented by a generic vanilla product. Metadata
     * variants do not suppress the generated plain-material entry.
     */
    static Set<Material> genericProductMaterials(Collection<ShopService.ShopProduct> products) {
        Set<Material> materials = new HashSet<>();
        for (ShopService.ShopProduct product : products) {
            if (product.itemTemplate() == null && product.spawnerType().isBlank()) {
                materials.add(product.material());
            }
        }
        return Set.copyOf(materials);
    }

    public static String category(Material material) {
        String name = material.name();
        if (material.isEdible()) return "food";
        if (isArmor(name)) return "armor";
        if (isWeapon(name)) return "weapons";
        if (isTool(name)) return "tools";
        if (isRedstone(name)) return "redstone";
        if (isOreOrResource(name)) return "ores";
        if (name.contains("NETHER") || name.startsWith("END_")
                || name.contains("PURPUR") || name.contains("CHORUS")
                || name.contains("SHULKER") || name.contains("BLAZE")
                || name.contains("GHAST") || name.contains("MAGMA")
                || name.contains("SOUL_")) return "nether";
        if (material.isBlock()) return "blocks";
        return "misc";
    }

    private static boolean isArmor(String name) {
        return name.equals("ELYTRA") || name.contains("HELMET") || name.contains("CHESTPLATE")
                || name.contains("LEGGINGS") || name.contains("BOOTS")
                || name.contains("HORSE_ARMOR") || name.contains("WOLF_ARMOR");
    }

    private static boolean isWeapon(String name) {
        return name.endsWith("_SWORD") || name.equals("BOW") || name.endsWith("_BOW")
                || name.contains("CROSSBOW") || name.contains("TRIDENT")
                || name.contains("MACE") || name.contains("SHIELD")
                || name.equals("ARROW") || name.equals("SPECTRAL_ARROW")
                || name.equals("TIPPED_ARROW");
    }

    private static boolean isTool(String name) {
        return name.endsWith("_PICKAXE") || name.endsWith("_AXE")
                || name.contains("SHOVEL") || name.contains("HOE")
                || name.equals("FISHING_ROD") || name.equals("SHEARS")
                || name.equals("FLINT_AND_STEEL") || name.equals("BRUSH");
    }

    public static BigDecimal buyPrice(Material material) {
        String name = material.name();
        if (name.contains("DRAGON_EGG")) return money("10000.00");
        if (name.contains("NETHER_STAR")) return money("5000.00");
        if (name.contains("ELYTRA")) return money("5000.00");
        if (name.contains("ENCHANTED_GOLDEN_APPLE")) return money("4500.00");
        if (name.contains("HEAVY_CORE") || name.contains("MACE")) return money("3000.00");
        if (name.contains("TOTEM_OF_UNDYING")) return money("2500.00");
        if (name.contains("NETHERITE")) return money("1800.00");
        if (name.contains("TRIDENT")) return money("1200.00");
        if (name.contains("ANCIENT_DEBRIS")) return money("900.00");
        if (isEquipment(name)) {
            if (name.startsWith("WOODEN_") || name.startsWith("STONE_")) return money("25.00");
            if (name.startsWith("GOLDEN_") || name.startsWith("IRON_")) return money("65.00");
            if (name.startsWith("DIAMOND_")) return money("300.00");
            return money("75.00");
        }
        if (name.contains("DIAMOND")) return money("180.00");
        if (name.contains("EMERALD")) return money("150.00");
        if (name.contains("ECHO_SHARD") || name.contains("HEART_OF_THE_SEA")) return money("350.00");
        if (name.contains("SHULKER_SHELL")) return money("250.00");
        if (name.contains("NAUTILUS_SHELL")) return money("120.00");
        if (name.contains("GOLDEN_APPLE")) return money("180.00");
        if (name.contains("GOLD")) return money("35.00");
        if (name.contains("IRON")) return money("18.00");
        if (name.contains("COPPER")) return money("10.00");
        if (name.contains("AMETHYST")) return money("22.00");
        if (name.contains("PRISMARINE")) return money("28.00");
        if (name.contains("SCULK")) return money("45.00");
        if (name.contains("BREEZE_ROD") || name.contains("WIND_CHARGE")) return money("90.00");
        if (name.contains("TRIAL_KEY")) return money("125.00");
        if (name.contains("BUNDLE")) return money("80.00");
        return switch (category(material)) {
            case "blocks" -> money("5.00");
            case "food" -> money("8.00");
            case "ores" -> money("20.00");
            case "redstone" -> money("12.00");
            case "nether" -> money("22.00");
            case "misc" -> money("18.00");
            default -> money("15.00");
        };
    }

    public static BigDecimal sellPrice(Material material, BigDecimal ratio) {
        if (ratio == null || ratio.signum() < 0 || ratio.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("Sell ratio must be between zero and one.");
        }
        return buyPrice(material).multiply(ratio).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public static String displayName(Material material) {
        String[] words = material.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (result.length() > 0) result.append(' ');
            if (!word.isEmpty()) result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    private static boolean isEquipment(String name) {
        return name.endsWith("_SWORD") || name.endsWith("_PICKAXE") || name.endsWith("_AXE")
                || name.contains("SHOVEL") || name.contains("HOE") || name.contains("HELMET")
                || name.contains("CHESTPLATE") || name.contains("LEGGINGS") || name.contains("BOOTS")
                || name.contains("HORSE_ARMOR") || name.contains("WOLF_ARMOR")
                || name.contains("BOW") || name.contains("CROSSBOW") || name.contains("TRIDENT")
                || name.contains("MACE") || name.contains("SHIELD") || name.equals("ARROW")
                || name.equals("SPECTRAL_ARROW") || name.equals("TIPPED_ARROW")
                || name.equals("FISHING_ROD") || name.equals("SHEARS")
                || name.equals("FLINT_AND_STEEL") || name.equals("BRUSH");
    }

    private static boolean isRedstone(String name) {
        return name.contains("REDSTONE") || name.contains("PISTON") || name.contains("HOPPER")
                || name.contains("REPEATER") || name.contains("COMPARATOR") || name.contains("OBSERVER")
                || name.contains("DISPENSER") || name.contains("DROPPER") || name.contains("SLIME")
                || name.equals("TNT") || name.contains("TRIPWIRE") || name.contains("DAYLIGHT_DETECTOR")
                || name.contains("TARGET") || name.contains("LEVER") || name.contains("PRESSURE_PLATE")
                || name.contains("BUTTON");
    }

    private static boolean isOreOrResource(String name) {
        return name.contains("ORE") || name.startsWith("RAW_") || name.endsWith("_INGOT")
                || name.endsWith("_NUGGET") || name.equals("COAL") || name.equals("CHARCOAL")
                || name.equals("DIAMOND") || name.equals("EMERALD") || name.equals("LAPIS_LAZULI")
                || name.equals("QUARTZ") || name.equals("AMETHYST_SHARD") || name.equals("FLINT");
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
