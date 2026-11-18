package com.platinum.menu;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class CommunityPlayerListMenuRendererTest{
 @Test void mapsKnownActionTitlesAndCopiesEntries(){
  assertEquals("Blocked Players",CommunityPlayerListMenuRenderer.title("unblock"));
  assertEquals("Choose New Guild Owner",CommunityPlayerListMenuRenderer.title("guild-transfer"));
  assertEquals("Town Members • Officer Ranks",CommunityPlayerListMenuRenderer.title("town-officer"));
  assertEquals("Faction Members • Officer Ranks",CommunityPlayerListMenuRenderer.title("faction-officer"));
  assertEquals("Choose New Faction Owner",CommunityPlayerListMenuRenderer.title("faction-transfer"));
  var entries=new java.util.ArrayList<>(List.of(new CommunityPlayerListMenuRenderer.PlayerEntry("Player")));
  var snapshot=new CommunityPlayerListMenuRenderer.Snapshot("friends",entries,0);entries.clear();
  assertEquals(1,snapshot.players().size());
 }
 @Test void rejectsExcessiveOrUnnamedEntries(){
  assertThrows(IllegalArgumentException.class,()->new CommunityPlayerListMenuRenderer.Snapshot("friends",
   java.util.Collections.nCopies(37,new CommunityPlayerListMenuRenderer.PlayerEntry("P")),0));
  assertThrows(IllegalArgumentException.class,()->new CommunityPlayerListMenuRenderer.PlayerEntry(" "));
 }
}
