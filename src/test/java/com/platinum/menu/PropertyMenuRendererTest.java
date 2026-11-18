package com.platinum.menu;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PropertyMenuRendererTest{
 @Test void supportsUnclaimedAndClaimedStates(){
  assertDoesNotThrow(()->new PropertyMenuRenderer.Snapshot(false,null,null,0,false,"No",0,0,false,false));
  var owned=new PropertyMenuRenderer.Snapshot(true,"Home","Owner",2,true,"Guild",4,-3,true,true);
  assertTrue(owned.showPublicVisitToggle());assertTrue(owned.confirmUnclaim());assertEquals(-3,owned.chunkZ());
 }
 @Test void rejectsIncompleteClaimEvidence(){
  assertThrows(IllegalArgumentException.class,()->new PropertyMenuRenderer.Snapshot(true,"Home",null,0,false,"No",0,0,false,false));
  assertThrows(IllegalArgumentException.class,()->new PropertyMenuRenderer.Snapshot(false,null,null,-1,false,"No",0,0,false,false));
 }
}
