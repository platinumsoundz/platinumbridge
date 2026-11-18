package com.platinum.menu;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import java.util.Objects;
/** Read-only diagnostics list/detail presentation. Permission checks and diagnostic queries remain in the coordinator. */
public final class DiagnosticsMenuRenderer{
 private DiagnosticsMenuRenderer(){}
 public static void renderList(Inventory inventory,ListSnapshot snapshot,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(snapshot);Objects.requireNonNull(context);
  inventory.setItem(4,context.button(Material.REDSTONE,context.legacy(NamedTextColor.GOLD,"")+"Diagnostic overview",
   "Conditions: "+snapshot.total(),"Warnings: "+snapshot.warnings(),"Errors: "+snapshot.errors(),
   "Critical: "+snapshot.critical(),"Search: "+(snapshot.query().isBlank()?"all conditions":snapshot.query()),
   "Use /platinum diagnostics search <words> to filter."));
  inventory.setItem(2,context.button(Material.COMPASS,context.legacy(NamedTextColor.AQUA,"")+"Module readiness",
   snapshot.moduleLore().toArray(String[]::new)));
  inventory.setItem(6,context.button(Material.REDSTONE_TORCH,context.legacy(NamedTextColor.LIGHT_PURPLE,"")+"Gameplay feature gates",
   snapshot.featureLore().toArray(String[]::new)));
  for(int i=0;i<snapshot.entries().size();i++){DiagnosticEntry e=snapshot.entries().get(i);
   Material material=switch(e.severity()){case "INFO"->Material.PAPER;case "WARNING"->Material.YELLOW_STAINED_GLASS_PANE;
    case "ERROR"->Material.REDSTONE;case "CRITICAL"->Material.REDSTONE_BLOCK;default->Material.PAPER;};
   String message=e.message().length()>90?e.message().substring(0,87)+"...":e.message();
   inventory.setItem(i+9,context.button(material,context.legacy(NamedTextColor.WHITE,"")+e.id(),
    context.legacy(NamedTextColor.GRAY,"")+e.severity()+" • "+e.system(),"Phase: "+e.phase(),
    "Occurrences: "+e.occurrences(),message,e.recovered()?context.legacy(NamedTextColor.GREEN,"")+"Recovery recorded":
    context.legacy(NamedTextColor.YELLOW,"")+"Click for details"));
  }
  if(snapshot.entries().isEmpty())inventory.setItem(22,context.button(Material.LIME_DYE,
   context.legacy(NamedTextColor.GREEN,"")+"No matching diagnostics","No conditions match this search."));
  if(snapshot.page()>0)inventory.setItem(45,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Previous page"));
  inventory.setItem(49,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back to Developer & Admin"));
  if(snapshot.page()+1<snapshot.pageCount())inventory.setItem(53,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Next page"));
 }
 public static void renderDetail(Inventory inventory,DetailSnapshot s,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(s);Objects.requireNonNull(context);
  inventory.setItem(4,context.button("CRITICAL".equals(s.severity())?Material.REDSTONE_BLOCK:Material.REDSTONE,
   context.legacy(NamedTextColor.RED,"")+s.severity()+" • "+s.id(),"System: "+s.system(),"Phase: "+s.phase(),
   "Occurrences: "+s.occurrences()));
  inventory.setItem(20,context.button(Material.BOOK,context.legacy(NamedTextColor.WHITE,"")+"Failure details",
   s.message(),"Exception: "+(s.exceptionType().isBlank()?"none":s.exceptionType())));
  inventory.setItem(22,context.button(Material.CLOCK,context.legacy(NamedTextColor.YELLOW,"")+"Timeline",
   "First seen: "+s.firstSeen(),"Last seen: "+s.lastSeen()));
  inventory.setItem(24,context.button(s.recovered()?Material.LIME_DYE:Material.GRAY_DYE,
   s.recovered()?context.legacy(NamedTextColor.GREEN,"")+"Recovery recorded":context.legacy(NamedTextColor.YELLOW,"")+"Not marked recovered",
   s.recovered()?s.recoveryMessage():"Resolve the cause, then record recovery."));
  inventory.setItem(49,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back to diagnostics"));
 }
 public record ListSnapshot(int page,int pageCount,String query,int total,long warnings,long errors,long critical,
                            List<String> moduleLore,List<String> featureLore,List<DiagnosticEntry> entries){
  public ListSnapshot{if(page<0||pageCount<1||page>=pageCount||query==null||total<0||warnings<0||errors<0||critical<0)
   throw new IllegalArgumentException("diagnostic page data required");
   moduleLore=List.copyOf(Objects.requireNonNull(moduleLore));featureLore=List.copyOf(Objects.requireNonNull(featureLore));
   entries=List.copyOf(Objects.requireNonNull(entries));if(entries.size()>36)throw new IllegalArgumentException("diagnostic page exceeds capacity");}
 }
 public record DiagnosticEntry(String id,String severity,String system,String phase,int occurrences,String message,boolean recovered){
  public DiagnosticEntry{if(id==null||severity==null||system==null||phase==null||occurrences<0||message==null)
   throw new IllegalArgumentException("diagnostic entry data required");}
 }
 public record DetailSnapshot(String id,String severity,String system,String phase,int occurrences,String message,
                              String exceptionType,String firstSeen,String lastSeen,boolean recovered,String recoveryMessage){
  public DetailSnapshot{if(id==null||severity==null||system==null||phase==null||occurrences<0||message==null
   ||exceptionType==null||firstSeen==null||lastSeen==null||recoveryMessage==null)
   throw new IllegalArgumentException("diagnostic detail data required");}
 }
 public interface Context{ItemStack button(Material material,String title,String...lore);String legacy(NamedTextColor color,String text);}
}
