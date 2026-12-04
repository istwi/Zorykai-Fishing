package com.zorykai.fishing;
import com.zorykai.fishing.core.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
class FishingBalanceTest {
 @TempDir Path root;
 @Test void unmarkedWaterInsideMapUsesTierOneAndOutsideDoesNot()throws Exception{var rules=new GameConfig(root);var balance=new FishingBalance(rules);var configuration=new FishingConfiguration(root.resolve("areas-config"));configuration.map=new MapDefinition("mapa","multiworld:pesca",new Bounds(-100,0,-100,100,150,100),0,64,0);var lake=balance.resolve(configuration,"multiworld:pesca",50,64,50);assertNotNull(lake);assertEquals("tier1_livre",lake.id());assertEquals(1,lake.tier());assertEquals(19,lake.pokemon().size());assertNull(balance.resolve(configuration,"multiworld:pesca",150,64,50));assertNull(balance.resolve(configuration,"minecraft:overworld",50,64,50));}
 @Test void speciesCapsAndCategoriesStayIndividual()throws Exception{var rules=new GameConfig(root);var balance=new FishingBalance(rules);assertEquals("Pequeno",balance.category("magikarp",.7));assertEquals("Recordista",balance.category("magikarp",1.65));assertEquals("Normal",balance.category("wailord",1.02));}
 @Test void captureDifficultyIncreasesWithRaritySizeAndShiny(){
  assertEquals(1,FishingBalance.captureDifficulty("common",.7,false));
  assertTrue(FishingBalance.captureDifficulty("rare",1,false)>FishingBalance.captureDifficulty("uncommon",1,false));
  assertTrue(FishingBalance.captureDifficulty("rare",1.5,false)>FishingBalance.captureDifficulty("rare",1,false));
  assertTrue(FishingBalance.captureDifficulty("rare",1.5,true)>FishingBalance.captureDifficulty("rare",1.5,false));
 }
}
