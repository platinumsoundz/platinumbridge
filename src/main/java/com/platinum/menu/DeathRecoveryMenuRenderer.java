package com.platinum.menu;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import java.util.Objects;
/** Presentation-only permanent tombstone and emergency-respawn confirmation screens. */
public final class DeathRecoveryMenuRenderer{
 private DeathRecoveryMenuRenderer(){}
 public static void renderTombstones(Inventory inventory,TombstoneSnapshot snapshot,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(snapshot);Objects.requireNonNull(context);
  inventory.setItem(4,context.button(Material.CHEST,context.legacy(NamedTextColor.GOLD,"")+
   (snapshot.publicList()?"Public Tombstones":"Your Tombstones"),
   "Permanent recovery records never expire automatically.","Your records are owner-only for the first 10 minutes.",
   "Public records can be opened after that protection window.","Ambiguous interrupted claims stay locked for staff review.",
   "Records: "+snapshot.total()));
  if(snapshot.entries().isEmpty())inventory.setItem(22,context.button(Material.PAPER,
   context.legacy(NamedTextColor.GRAY,"")+"No tombstones on this page",
   snapshot.publicList()?"No public tombstones are available yet.":"You do not have any saved tombstone records."));
  for(int i=0;i<snapshot.entries().size();i++){TombstoneEntry e=snapshot.entries().get(i);
   inventory.setItem(10+i,context.button(e.claimPending()?Material.BARRIER:
    snapshot.publicList()?Material.ENDER_CHEST:Material.CHEST,
    context.legacy(e.claimPending()?NamedTextColor.RED:NamedTextColor.YELLOW,"")+"Tombstone • "+e.idShort(),
    "Owner: "+e.ownerShort(),"Cause: "+e.cause(),"World: "+e.worldName(),
    "Location: "+e.x()+", "+e.y()+", "+e.z(),"Item stacks: "+e.itemStacks(),"Created: "+e.created(),
    e.claimPending()?"Locked for manual recovery review.":"Click to open and retrieve available items."));
  }
  inventory.setItem(45,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Previous Page"));
  inventory.setItem(48,context.button(Material.BARRIER,context.legacy(NamedTextColor.GRAY,"")+"Back to Player & Profile"));
  inventory.setItem(49,context.button(snapshot.publicList()?Material.CHEST:Material.ENDER_CHEST,
   context.legacy(NamedTextColor.AQUA,"")+(snapshot.publicList()?"My Records":"Public Records"),
   "Switch between your records and public tombstones."));
  inventory.setItem(53,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Next Page"));
 }
 public static void renderEmergencyRespawn(Inventory inventory,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(context);
  inventory.setItem(4,context.button(Material.TOTEM_OF_UNDYING,context.legacy(NamedTextColor.GOLD,"")+"Emergency Respawn",
   "This action causes a genuine player death.",
   "Eligible carried items, armour and offhand drops will be secured in a tombstone.",
   "Normal bed, anchor and server respawn rules remain in control.",
   "Cancel to leave your inventory and health unchanged."));
  inventory.setItem(20,context.button(Material.RED_CONCRETE,context.legacy(NamedTextColor.RED,"")+"Confirm Emergency Respawn",
   "This cannot be undone once confirmed."));
  inventory.setItem(24,context.button(Material.BARRIER,context.legacy(NamedTextColor.GREEN,"")+"Cancel",
   "Return without dying or changing your inventory."));
  inventory.setItem(49,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back"));
 }
 public record TombstoneSnapshot(boolean publicList,int total,List<TombstoneEntry> entries){
  public TombstoneSnapshot{if(total<0)throw new IllegalArgumentException("tombstone count cannot be negative");
   entries=List.copyOf(Objects.requireNonNull(entries));if(entries.size()>20)throw new IllegalArgumentException("tombstone page exceeds capacity");}
 }
 public record TombstoneEntry(String idShort,String ownerShort,String cause,String worldName,int x,int y,int z,
                              int itemStacks,String created,boolean claimPending){
  public TombstoneEntry{if(idShort==null||ownerShort==null||cause==null||worldName==null||created==null||itemStacks<0)
   throw new IllegalArgumentException("tombstone display details required");}
 }
 public interface Context{ItemStack button(Material material,String title,String...lore);String legacy(NamedTextColor color,String text);}
}
