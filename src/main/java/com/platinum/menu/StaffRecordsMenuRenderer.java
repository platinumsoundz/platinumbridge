package com.platinum.menu;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import java.util.Objects;
/** Presentation for read-only moderation history and open player reports. */
public final class StaffRecordsMenuRenderer{
 private StaffRecordsMenuRenderer(){}
 public static void renderBlockHistory(Inventory inventory,BlockPageSnapshot snapshot,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(snapshot);Objects.requireNonNull(context);
  for(int i=0;i<snapshot.entries().size();i++){BlockEntry e=snapshot.entries().get(i);
   inventory.setItem(9+i,context.button("BLOCK".equals(e.action())?Material.BARRIER:Material.SHIELD,
    context.legacy("BLOCK".equals(e.action())?NamedTextColor.RED:NamedTextColor.GREEN,"")+e.action()+" • "+e.target(),
    "Recorded: "+e.recordedAt(),"This history is visible only to your account."));
  }
  if(snapshot.entries().isEmpty())inventory.setItem(22,context.button(Material.BOOK,context.legacy(NamedTextColor.GRAY,"")+"No Block History Yet"));
  if(snapshot.page()>0)inventory.setItem(48,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Previous Page"));
  inventory.setItem(49,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back"));
  if(snapshot.page()+1<snapshot.pageCount())inventory.setItem(50,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Next Page"));
 }
 public record BlockPageSnapshot(int page,int pageCount,List<BlockEntry> entries){
  public BlockPageSnapshot{if(page<0||pageCount<1||page>=pageCount)throw new IllegalArgumentException("invalid block history page");
   entries=List.copyOf(Objects.requireNonNull(entries));if(entries.size()>36)throw new IllegalArgumentException("block history page exceeds capacity");}
 }
 public record BlockEntry(String action,String target,String recordedAt){
  public BlockEntry{if(action==null||target==null||recordedAt==null)throw new IllegalArgumentException("block history details required");}
 }
 public static void renderActions(Inventory inventory,ActionSnapshot snapshot,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(snapshot);Objects.requireNonNull(context);
  if(snapshot.warn())inventory.setItem(10,context.button(Material.PAPER,context.legacy(NamedTextColor.YELLOW,"")+"Warn","Record a reasoned warning. Reason is entered privately."));
  if(snapshot.mute()){
   inventory.setItem(11,context.button(Material.CLOCK,context.legacy(NamedTextColor.GOLD,"")+"Mute 10 Minutes","Chat only; enter a reason privately."));
   inventory.setItem(12,context.button(Material.CLOCK,context.legacy(NamedTextColor.GOLD,"")+"Mute 1 Hour","Chat only; enter a reason privately."));
   inventory.setItem(13,context.button(Material.CLOCK,context.legacy(NamedTextColor.GOLD,"")+"Mute 24 Hours","Chat only; enter a reason privately."));
  }
  if(snapshot.kick())inventory.setItem(15,context.button(Material.IRON_BOOTS,context.legacy(NamedTextColor.RED,"")+"Kick","Remove from the server with a recorded reason."));
  if(snapshot.tempban()){
   inventory.setItem(20,context.button(Material.REDSTONE_BLOCK,context.legacy(NamedTextColor.DARK_RED,"")+"Tempban 1 Hour","Temporary server ban; enter a reason privately."));
   inventory.setItem(21,context.button(Material.REDSTONE_BLOCK,context.legacy(NamedTextColor.DARK_RED,"")+"Tempban 24 Hours","Temporary server ban; enter a reason privately."));
   inventory.setItem(22,context.button(Material.REDSTONE_BLOCK,context.legacy(NamedTextColor.DARK_RED,"")+"Tempban 7 Days","Temporary server ban; enter a reason privately."));
  }
  inventory.setItem(26,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back"));
 }
 public record ActionSnapshot(boolean warn,boolean mute,boolean kick,boolean tempban){}

 public static void renderHistory(Inventory inventory,PageSnapshot snapshot,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(snapshot);Objects.requireNonNull(context);
  for(int i=0;i<snapshot.entries().size();i++){HistoryEntry e=snapshot.entries().get(i);
   inventory.setItem(9+i,context.button(historyIcon(e.action()),context.legacy(NamedTextColor.RED,"")+e.action()+" • "+e.target(),
    "Staff: "+e.actor(),e.reason(),"Recorded: "+e.recordedAt(),e.expiry()));}
  if(snapshot.entries().isEmpty())inventory.setItem(22,context.button(Material.LIME_DYE,context.legacy(NamedTextColor.GREEN,"")+"No Moderation Actions Recorded"));
  renderNavigation(inventory,snapshot,context,"Back");
 }
 public static void renderReports(Inventory inventory,PageSnapshot snapshot,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(snapshot);Objects.requireNonNull(context);
  for(int i=0;i<snapshot.reports().size();i++){ReportEntry e=snapshot.reports().get(i);
   inventory.setItem(9+i,context.button(Material.PAPER,context.legacy(NamedTextColor.RED,"")+e.target()+" • "+e.reporter(),
    e.reason(),"Submitted: "+e.submittedAt(),"Click to mark reviewed/resolved."));}
  if(snapshot.reports().isEmpty())inventory.setItem(22,context.button(Material.LIME_DYE,context.legacy(NamedTextColor.GREEN,"")+"No Open Reports"));
  renderNavigation(inventory,snapshot,context,"Back");
 }
 private static void renderNavigation(Inventory inventory,PageSnapshot snapshot,Context context,String back){
  if(snapshot.page()>0)inventory.setItem(48,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Previous Page"));
  inventory.setItem(49,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+back));
  if(snapshot.page()+1<snapshot.pageCount())inventory.setItem(50,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Next Page"));
 }
 private static Material historyIcon(String action){return switch(action){case "WARN"->Material.PAPER;case "MUTE"->Material.BARRIER;case "UNMUTE"->Material.LIME_DYE;case "KICK"->Material.IRON_BOOTS;case "TEMPBAN"->Material.REDSTONE_BLOCK;case "UNBAN"->Material.GREEN_DYE;default->Material.BOOK;};}
 public record PageSnapshot(int page,int pageCount,List<HistoryEntry> entries,List<ReportEntry> reports){
  public PageSnapshot{if(page<0||pageCount<1||page>=pageCount)throw new IllegalArgumentException("invalid staff page");
   entries=List.copyOf(Objects.requireNonNull(entries));reports=List.copyOf(Objects.requireNonNull(reports));
   if(entries.size()>36||reports.size()>36)throw new IllegalArgumentException("staff page exceeds capacity");}
 }
 public record HistoryEntry(String action,String target,String actor,String reason,String recordedAt,String expiry){
  public HistoryEntry{if(action==null||target==null||actor==null||reason==null||recordedAt==null||expiry==null)throw new IllegalArgumentException("history display data required");}
 }
 public record ReportEntry(String target,String reporter,String reason,String submittedAt){
  public ReportEntry{if(target==null||reporter==null||reason==null||submittedAt==null)throw new IllegalArgumentException("report display data required");}
 }
 public interface Context{ItemStack button(Material material,String title,String...lore);String legacy(NamedTextColor color,String text);}
}
