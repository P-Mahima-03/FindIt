package com.findit.service;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
class ItemSearchPatternTest {
 @Test void escapesLiteralWildcardCharacters() {
  assertEquals("%50!%!_!!%", ItemService.containsPattern(" 50%_! "));
 }
 @Test void trimsAndNormalizesCase() {
  assertEquals("%keys%", ItemService.containsPattern(" KEYS "));
 }
}
