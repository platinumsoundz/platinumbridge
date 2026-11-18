package com.platinum.menu;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class DeveloperCentreMenuRendererTest{
 @Test void snapshotPreservesIndependentCapabilities(){
  var s=new DeveloperCentreMenuRenderer.Snapshot(true,false,true,false);
  assertTrue(s.spawnEditor());assertFalse(s.adminSystems());assertTrue(s.diagnostics());assertFalse(s.reports());
 }
}
