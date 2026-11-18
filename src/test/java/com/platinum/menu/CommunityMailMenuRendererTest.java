package com.platinum.menu;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class CommunityMailMenuRendererTest {
 @Test void copiesMessagesAndChecksPageBounds() {
  var messages=new java.util.ArrayList<>(List.of(new CommunityMailMenuRenderer.MessageEntry("Hello","Sender","Body",false)));
  var snapshot=new CommunityMailMenuRenderer.Snapshot(0,1,1,messages); messages.clear();
  assertEquals(1,snapshot.messages().size());
  assertThrows(UnsupportedOperationException.class,()->snapshot.messages().clear());
  assertThrows(IllegalArgumentException.class,()->new CommunityMailMenuRenderer.Snapshot(1,1,1,List.of()));
  assertThrows(IllegalArgumentException.class,()->new CommunityMailMenuRenderer.Snapshot(0,1,37,
    java.util.Collections.nCopies(37,new CommunityMailMenuRenderer.MessageEntry("s","f","b",true))));
 }
}
