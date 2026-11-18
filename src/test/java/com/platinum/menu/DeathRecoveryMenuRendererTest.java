package com.platinum.menu;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class DeathRecoveryMenuRendererTest{
 @Test void tombstoneSnapshotCopiesAndBoundsEntries(){
  var entries=new java.util.ArrayList<>(List.of(new DeathRecoveryMenuRenderer.TombstoneEntry("12345678","abcdefgh","FALL","world",1,2,3,2,"Now",false)));
  var snapshot=new DeathRecoveryMenuRenderer.TombstoneSnapshot(false,1,entries);entries.clear();
  assertEquals(1,snapshot.entries().size());assertFalse(snapshot.publicList());
  assertThrows(IllegalArgumentException.class,()->new DeathRecoveryMenuRenderer.TombstoneSnapshot(true,0,
   java.util.Collections.nCopies(21,new DeathRecoveryMenuRenderer.TombstoneEntry("id","owner","FALL","world",0,0,0,0,"Now",false))));
 }
 @Test void requiresValidTombstoneDisplayData(){
  assertThrows(IllegalArgumentException.class,()->new DeathRecoveryMenuRenderer.TombstoneEntry(null,"owner","FALL","world",0,0,0,0,"Now",false));
 }
}
