package com.platinum.menu;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class DiagnosticsMenuRendererTest{
 @Test void copiesDiagnosticListsAndEnforcesCapacity(){
  var modules=new java.util.ArrayList<>(List.of("Enabled: 1"));
  var snap=new DiagnosticsMenuRenderer.ListSnapshot(0,1,"",1,0,0,0,modules,List.of("Adventure: ON"),
   List.of(new DiagnosticsMenuRenderer.DiagnosticEntry("id","WARNING","core","startup",1,"message",false)));
  modules.clear();assertEquals(1,snap.moduleLore().size());assertEquals(1,snap.entries().size());
  assertThrows(IllegalArgumentException.class,()->new DiagnosticsMenuRenderer.ListSnapshot(1,1,"",0,0,0,0,List.of(),List.of(),List.of()));
  assertThrows(IllegalArgumentException.class,()->new DiagnosticsMenuRenderer.ListSnapshot(0,1,"",0,0,0,0,List.of(),List.of(),
   java.util.Collections.nCopies(37,new DiagnosticsMenuRenderer.DiagnosticEntry("id","INFO","s","p",0,"m",false))));
 }
 @Test void detailRequiresCompleteEvidence(){
  assertThrows(IllegalArgumentException.class,()->new DiagnosticsMenuRenderer.DetailSnapshot(null,"INFO","s","p",0,"m","","","","",false,""));
 }
}
