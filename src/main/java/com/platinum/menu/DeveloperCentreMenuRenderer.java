package com.platinum.menu;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.Objects;
/** Presentation-only Developer Centre entry cards; permissions are resolved by the coordinator. */
public final class DeveloperCentreMenuRenderer{
 private DeveloperCentreMenuRenderer(){}
 public static void render(Inventory inventory,Snapshot snapshot,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(snapshot);Objects.requireNonNull(context);
  if(snapshot.spawnEditor())inventory.setItem(10,context.button(Material.VILLAGER_SPAWN_EGG,context.legacy(NamedTextColor.LIGHT_PURPLE,"")+"Spawn Village Editor","Edit Mode, versioned blueprints, preview and safe apply."));
  if(snapshot.adminSystems())inventory.setItem(12,context.button(Material.COMPARATOR,context.legacy(NamedTextColor.GOLD,"")+"Admin & RPG Systems","Open feature and server controls."));
  if(snapshot.diagnostics())inventory.setItem(14,context.button(Material.REDSTONE,context.legacy(NamedTextColor.RED,"")+"Diagnostics","Review warnings, errors and recovery status."));
  if(snapshot.reports())inventory.setItem(16,context.button(Material.PAPER,context.legacy(NamedTextColor.RED,"")+"Player Reports","Review and resolve private player reports."));
  inventory.setItem(26,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back"));
 }
 public record Snapshot(boolean spawnEditor,boolean adminSystems,boolean diagnostics,boolean reports){}
 public interface Context{ItemStack button(Material material,String title,String...lore);String legacy(NamedTextColor color,String text);}
}
