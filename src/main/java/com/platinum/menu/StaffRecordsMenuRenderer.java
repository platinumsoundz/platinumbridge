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
  if(snapshot.entries().isEmpty())inventory.setItem(22,context.button(Material.LIME_DYE,context.legacy(NamedTextColor.GREEN,"")+"No Open Reports"));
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
