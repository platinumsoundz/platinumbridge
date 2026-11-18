package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/** Explicit second-step confirmation for removing a property claim. */
public final class PropertyUnclaimMenuRenderer {

    private PropertyUnclaimMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        inventory.setItem(4, context.button(Material.RED_BANNER,
                context.legacy(NamedTextColor.RED, "") + "Unclaim " + snapshot.claimName(),
                "Owner: " + snapshot.ownerName(),
                "Chunk: " + snapshot.chunkX() + ", " + snapshot.chunkZ()));
        inventory.setItem(11, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Keep Property",
                "Cancel and return without changing the claim."));
        inventory.setItem(13, context.button(Material.BOOK,
                context.legacy(NamedTextColor.GOLD, "") + "What will happen?",
                "The claim protection will be removed.",
                "Blocks and terrain will not be deleted.",
                "All furniture displays must be removed first.",
                "Linked group ownership rules still apply."));
        inventory.setItem(15, context.button(Material.RED_CONCRETE,
                context.legacy(NamedTextColor.RED, "") + "Confirm Unclaim",
                "This action removes the claim protection.",
                "Your current claim will be checked again before removal."));
        inventory.setItem(26, context.button(Material.BARRIER,
                context.legacy(NamedTextColor.GRAY, "") + "Back"));
    }

    public record Snapshot(String claimKey, String claimName, String ownerName, int chunkX, int chunkZ) {
        public Snapshot {
            requireText(claimKey, "claimKey");
            requireText(claimName, "claimName");
            requireText(ownerName, "ownerName");
        }
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
