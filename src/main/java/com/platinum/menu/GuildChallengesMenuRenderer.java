package com.platinum.menu;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import java.util.Objects;
/** Read-only Guild challenge progress presentation. */
public final class GuildChallengesMenuRenderer {
 private GuildChallengesMenuRenderer(){}
 public static void render(Inventory inventory,Snapshot snapshot,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(snapshot);Objects.requireNonNull(context);
  inventory.setItem(4,context.button(Material.WHITE_BANNER,context.legacy(NamedTextColor.GOLD,"")+snapshot.guildName()+" • Level "+snapshot.level(),
   "Shared Guild XP: "+snapshot.xp()+"/"+snapshot.nextLevelXp()));
  int[] slots={20,24};
  for(int i=0;i<snapshot.challenges().size();i++){
   ChallengeEntry state=snapshot.challenges().get(i);
   inventory.setItem(slots[i],context.button(state.completed()?Material.LIME_DYE:Material.NETHER_STAR,
    context.legacy(NamedTextColor.AQUA,"")+state.title(),state.description(),
    "Shared progress: "+state.progress()+"/"+state.target(),
    "Completion reward: "+state.rewardXp()+" Guild XP",state.completed()?"COMPLETED":"ACTIVE"));
  }
  inventory.setItem(49,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back"));
 }
 public record Snapshot(String guildName,int level,long xp,long nextLevelXp,List<ChallengeEntry> challenges){
  public Snapshot{if(guildName==null||guildName.isBlank()||level<0||xp<0||nextLevelXp<0)throw new IllegalArgumentException("guild progress required");
   challenges=List.copyOf(Objects.requireNonNull(challenges));if(challenges.size()>2)throw new IllegalArgumentException("challenge display capacity exceeded");}
 }
 public record ChallengeEntry(String title,String description,long progress,long target,long rewardXp,boolean completed){
  public ChallengeEntry{if(title==null||title.isBlank()||description==null||progress<0||target<0||rewardXp<0)throw new IllegalArgumentException("challenge details required");}
 }
 public interface Context{ItemStack button(Material material,String title,String...lore);String legacy(NamedTextColor color,String text);}
}
