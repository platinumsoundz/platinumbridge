package com.platinum.menu;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.Objects;
/** Static furniture catalogue presentation; placement/removal remains in PropertyService. */
public final class PropertyFurnitureMenuRenderer{
 private PropertyFurnitureMenuRenderer(){}
 public static void render(Inventory inventory,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(context);
  inventory.setItem(10,context.button(Material.OAK_STAIRS,context.legacy(NamedTextColor.GREEN,"")+"Wooden Chair","Consumes one Oak Stairs item.","Select this, close the menu, then right-click a block inside your property."));
  inventory.setItem(12,context.button(Material.OAK_SLAB,context.legacy(NamedTextColor.GREEN,"")+"Wooden Table","Consumes one Oak Slab item.","Select this, close the menu, then right-click a block inside your property."));
  inventory.setItem(14,context.button(Material.LANTERN,context.legacy(NamedTextColor.GREEN,"")+"Lantern","Consumes one Lantern item.","Select this, close the menu, then right-click a block inside your property."));
  inventory.setItem(16,context.button(Material.BARRIER,context.legacy(NamedTextColor.RED,"")+"Remove Nearby Furniture","Sneak close to a piece of Platinum furniture and click."));
  inventory.setItem(26,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back"));
 }
 public interface Context{ItemStack button(Material material,String title,String...lore);String legacy(NamedTextColor color,String text);}
}
