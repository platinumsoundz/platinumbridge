package com.platinum.menu;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.Objects;
/** Read-only property overview presentation; all claim and access changes remain in PropertyService. */
public final class PropertyMenuRenderer{
 private PropertyMenuRenderer(){}
 public static void render(Inventory inventory,Snapshot snapshot,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(snapshot);Objects.requireNonNull(context);
  if(!snapshot.claimed()) inventory.setItem(4,context.button(Material.MAP,context.legacy(NamedTextColor.YELLOW,"")+"No claimed property",
   "Claim the chunk you are standing in. One claim per player by default."));
  else inventory.setItem(4,context.button(Material.FILLED_MAP,context.legacy(NamedTextColor.GREEN,"")+snapshot.claimName(),
   "Owner: "+snapshot.ownerName(),"Trusted builders: "+snapshot.trustedBuilders(),
   "Public visits: "+(snapshot.publicVisits()?"ON":"OFF"),"Guild property: "+snapshot.guildLabel(),
   "Chunk: "+snapshot.chunkX()+", "+snapshot.chunkZ()));
  inventory.setItem(11,context.button(Material.GRASS_BLOCK,context.legacy(NamedTextColor.GREEN,"")+"Claim This Chunk","Claim the 16×16 chunk you are standing in."));
  inventory.setItem(13,context.button(Material.RED_BED,context.legacy(NamedTextColor.AQUA,"")+"Set Property Home","Save your current location inside your property."));
  inventory.setItem(15,context.button(Material.ENDER_PEARL,context.legacy(NamedTextColor.AQUA,"")+"Go Home","Teleport to your saved property home."));
  inventory.setItem(17,context.button(Material.PLAYER_HEAD,context.legacy(NamedTextColor.GREEN,"")+"Trust an Online Player","Give a visitor build permissions on your property."));
  inventory.setItem(18,context.button(Material.BARRIER,context.legacy(NamedTextColor.RED,"")+"Remove Trusted Builder","Choose a current trusted builder to revoke access."));
  inventory.setItem(19,context.button(Material.OAK_STAIRS,context.legacy(NamedTextColor.GOLD,"")+"Furniture Catalogue","Place decorative furniture using matching items from your inventory."));
  if(snapshot.showPublicVisitToggle()) inventory.setItem(20,context.button(snapshot.publicVisits()?Material.LIME_DYE:Material.GRAY_DYE,
   context.legacy(NamedTextColor.AQUA,"")+"Public Visits: "+(snapshot.publicVisits()?"ON":"OFF"),
   "Allow or prevent visitors from teleporting to your saved property home."));
  inventory.setItem(21,context.button(Material.COMPASS,context.legacy(NamedTextColor.GREEN,"")+"Visit Public Properties","Browse online players who have opted in to public visits."));
  inventory.setItem(22,context.button(snapshot.confirmUnclaim()?Material.RED_CONCRETE:Material.BARRIER,
   snapshot.confirmUnclaim()?context.legacy(NamedTextColor.RED,"")+"Confirm Unclaim":context.legacy(NamedTextColor.RED,"")+"Unclaim Property",
   "This removes the claim protection; it does not delete blocks.",
   "Remove all furniture first to avoid leaving unprotected displays.",
   snapshot.confirmUnclaim()?"Click again to confirm.":"Click once to review, then confirm."));
  inventory.setItem(26,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back"));
 }
 public record Snapshot(boolean claimed,String claimName,String ownerName,int trustedBuilders,boolean publicVisits,
                        String guildLabel,int chunkX,int chunkZ,boolean showPublicVisitToggle,boolean confirmUnclaim){
  public Snapshot{if(trustedBuilders<0||guildLabel==null)throw new IllegalArgumentException("property display details required");
   if(claimed&&(claimName==null||ownerName==null))throw new IllegalArgumentException("claimed property identity required");}
 }
 public interface Context{ItemStack button(Material material,String title,String...lore);String legacy(NamedTextColor color,String text);}
}
