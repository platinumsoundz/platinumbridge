package com.platinum.menu;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class GuildChallengesMenuRendererTest{
 @Test void immutableSnapshotAndCapacity(){var values=new java.util.ArrayList<>(List.of(new GuildChallengesMenuRenderer.ChallengeEntry("A","B",1,2,3,false)));
  var snapshot=new GuildChallengesMenuRenderer.Snapshot("Guild",2,10,20,values);values.clear();assertEquals(1,snapshot.challenges().size());
  assertThrows(IllegalArgumentException.class,()->new GuildChallengesMenuRenderer.Snapshot("Guild",2,10,20,List.of(
   new GuildChallengesMenuRenderer.ChallengeEntry("A","B",0,1,1,false),new GuildChallengesMenuRenderer.ChallengeEntry("B","B",0,1,1,false),new GuildChallengesMenuRenderer.ChallengeEntry("C","B",0,1,1,false))));
 }
}
