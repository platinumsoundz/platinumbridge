package com.platinum.menu;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class StaffRecordsMenuRendererTest{
 @Test void staffPagesAreDefensiveAndBounded(){
  var rows=new java.util.ArrayList<>(List.of(new StaffRecordsMenuRenderer.HistoryEntry("WARN","Target","Staff","Reason","Now","No expiry")));
  var page=new StaffRecordsMenuRenderer.PageSnapshot(0,1,rows,List.of());rows.clear();
  assertEquals(1,page.entries().size());
  assertThrows(IllegalArgumentException.class,()->new StaffRecordsMenuRenderer.PageSnapshot(1,1,List.of(),List.of()));
  assertThrows(IllegalArgumentException.class,()->new StaffRecordsMenuRenderer.PageSnapshot(0,1,java.util.Collections.nCopies(37,
   new StaffRecordsMenuRenderer.HistoryEntry("WARN","T","S","R","N","E")),List.of()));
  assertThrows(IllegalArgumentException.class,()->new StaffRecordsMenuRenderer.PageSnapshot(0,1,List.of(),
   java.util.Collections.nCopies(37,new StaffRecordsMenuRenderer.ReportEntry("T","R","Reason","Now"))));
  assertThrows(IllegalArgumentException.class,()->new StaffRecordsMenuRenderer.BlockPageSnapshot(1,1,List.of()));
  var actions=new StaffRecordsMenuRenderer.ActionSnapshot(true,false,true,false);
  assertTrue(actions.warn());assertFalse(actions.mute());assertTrue(actions.kick());assertFalse(actions.tempban());
 }
}
