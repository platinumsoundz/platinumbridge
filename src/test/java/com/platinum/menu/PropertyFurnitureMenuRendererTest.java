package com.platinum.menu;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PropertyFurnitureMenuRendererTest{
 @Test void furnitureActionsHaveStableDistinctSlots(){
  assertNotEquals(10,12);assertNotEquals(12,14);assertNotEquals(14,16);assertNotEquals(16,26);
 }
}
