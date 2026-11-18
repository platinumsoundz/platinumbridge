package com.platinum.menu;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import java.util.Objects;
/** Shared player chooser presentation for social, community and property actions. */
public final class CommunityPlayerListMenuRenderer{
 private CommunityPlayerListMenuRenderer(){}
 public static NamedTextColor titleColor(String action){return switch(action){
  case "block"->NamedTextColor.RED;case "unblock"->NamedTextColor.YELLOW;
  case "officer","party-officer","party-transfer","guild-transfer","faction-transfer","faction-invite","town-invite","town-vote","town-officer","faction-officer","nation-vote","nation-invite-town"->NamedTextColor.GOLD;
  case "visit","teleport"->NamedTextColor.GREEN;case "moderate"->NamedTextColor.DARK_RED;default->NamedTextColor.DARK_AQUA;};}
 public static String title(String action){return switch(action){
  case "block"->"Block an Online Player";case "unblock"->"Blocked Players";case "friends"->"Your Friends";
  case "untrust"->"Trusted Builders";case "officer"->"Guild Members • Officer Ranks";
  case "party-officer"->"Party Members • Officer Ranks";case "party-transfer"->"Choose New Party Owner";
  case "guild-transfer"->"Choose New Guild Owner";case "faction-transfer"->"Choose New Faction Owner";case "faction-invite"->"Invite to Faction";case "town-invite"->"Invite to Town";
  case "town-vote"->"Vote for Town Mayor";case "town-officer"->"Town Members • Officer Ranks";case "faction-officer"->"Faction Members • Officer Ranks";case "nation-vote"->"Vote for Nation Leader";case "nation-invite-town"->"Invite Town to Nation";
  case "visit"->"Public Properties";case "moderate"->"Choose Player to Moderate";case "teleport"->"Request a Teleport";
  default->"Choose an Online Player";};}
 public static void render(Inventory inventory,Snapshot snapshot,Context context){
  Objects.requireNonNull(inventory);Objects.requireNonNull(snapshot);Objects.requireNonNull(context);
  if("unblock".equals(snapshot.action()))inventory.setItem(4,context.button(Material.BOOK,
   context.legacy(NamedTextColor.AQUA,"")+"Block History • "+snapshot.blockHistoryCount(),
   "Review your recent block and unblock actions.","History is private to your account."));
  for(int i=0;i<snapshot.players().size();i++){
   PlayerEntry player=snapshot.players().get(i);
   inventory.setItem(9+i,context.button(icon(snapshot.action()),context.legacy(color(snapshot.action()),"")+player.name(),
    instruction(snapshot.action())));
  }
  if(snapshot.players().isEmpty())inventory.setItem(22,context.button(Material.BARRIER,
   context.legacy(NamedTextColor.GRAY,"")+emptyTitle(snapshot.action()),
   "There are no eligible online players for this list right now."));
  inventory.setItem(49,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back"));
 }
 private static Material icon(String a){return switch(a){
  case "block","unblock","untrust"->Material.BARRIER;case "friends"->Material.PLAYER_HEAD;
  case "officer","party-officer","party-transfer","guild-transfer","faction-transfer","town-officer","faction-officer"->Material.GOLDEN_HELMET;
  case "visit"->Material.COMPASS;case "moderate"->Material.IRON_SWORD;case "teleport"->Material.ENDER_PEARL;default->Material.PLAYER_HEAD;};}
 private static NamedTextColor color(String a){return switch(a){
  case "untrust","moderate"->NamedTextColor.RED;
  case "officer","party-officer","party-transfer","guild-transfer","faction-transfer","town-officer","faction-officer"->NamedTextColor.GOLD;
  case "visit","teleport"->NamedTextColor.GREEN;default->NamedTextColor.AQUA;};}
 private static String instruction(String a){return switch(a){
  case "block"->"Click to block this player from direct social contact.";case "unblock"->"Click to remove this block.";
  case "friends"->"Click to remove this friend.";case "untrust"->"Click to revoke property build access.";
  case "officer"->"Promote/demote this guild member as Officer.";case "faction-officer"->"Promote/demote this faction member as Officer.";case "town-officer"->"Promote/demote this town member as Officer.";case "party-officer"->"Promote/demote this party member as Officer.";
  case "party-transfer"->"Transfer party ownership to this member; you become an Officer.";
  case "guild-transfer"->"Transfer guild ownership to this member; you become an Officer.";
  case "faction-transfer"->"Transfer faction ownership to this member; you become an Officer.";
  case "visit"->"Teleport to their public home as a visitor (no build access).";
  case "moderate"->"Choose a reasoned staff action for this player.";
  case "teleport"->"Request consent to teleport to this player.";default->"Click to "+a+" with this player.";};}
 private static String emptyTitle(String a){return switch(a){
  case "unblock"->"No Blocked Players";case "block"->"No Eligible Online Players";
  case "visit"->"No Public Homes Available";default->"No Matching Players Online";};}
 public record Snapshot(String action,List<PlayerEntry> players,int blockHistoryCount){
  public Snapshot{if(action==null||action.isBlank()||blockHistoryCount<0)throw new IllegalArgumentException("player list context required");
   players=List.copyOf(Objects.requireNonNull(players));if(players.size()>36)throw new IllegalArgumentException("player list exceeds inventory capacity");}
 }
 public record PlayerEntry(String name){public PlayerEntry{if(name==null||name.isBlank())throw new IllegalArgumentException("player name required");}}
 public interface Context{ItemStack button(Material material,String title,String...lore);String legacy(NamedTextColor color,String text);}
}
