package com.zorykai.fishing;

import com.google.gson.JsonParser;
import java.nio.file.Path;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FishingEconomyDefaultsTest {
 @TempDir Path root;
 @Test void publishedCapsAndRareOddsLoadFromFreshJar()throws Exception{
  var config=new GameConfig(root);
  assertEquals(115,config.get("prices").getAsJsonObject("maximumBySpecies").size());
  for(int tier=1;tier<=6;tier++){
   var pool=config.pool(tier);
   assertEquals(tier==6?20:19,pool.size());
   assertEquals(80,pool.stream().filter(p->p.rarity().equals("common")).mapToDouble(p->p.chance()).sum(),1e-6);
   assertEquals(18,pool.stream().filter(p->p.rarity().equals("uncommon")).mapToDouble(p->p.chance()).sum(),1e-6);
   assertEquals(1.8,pool.stream().filter(p->p.rarity().equals("rare")).mapToDouble(p->p.chance()).sum(),1e-6);
   assertEquals(.2,pool.stream().filter(p->p.rarity().equals("special")).mapToDouble(p->p.chance()).sum(),1e-6);
  }
  var species=config.get("species-balance");
  double magikarpMax=species.getAsJsonObject("species").getAsJsonObject("magikarp").get("maximumRelative").getAsDouble();
  assertEquals(new BigDecimal("506.25"),FishingPrice.value(config.get("prices"),species,"magikarp",magikarpMax,false,"common"));
  assertEquals(new BigDecimal("506.25"),FishingPrice.value(config.get("prices"),species,"magikarp",magikarpMax,true,"common"));
  assertTrue(FishingPrice.value(config.get("prices"),species,"magikarp",.8,false,"common").compareTo(new BigDecimal("506.25"))<0);
  for(var entry:config.get("prices").getAsJsonObject("maximumBySpecies").entrySet()){
   String id=entry.getKey();double maximum=species.getAsJsonObject("species").getAsJsonObject(id).get("maximumRelative").getAsDouble();
   var cap=BigDecimal.valueOf(entry.getValue().getAsDouble()).setScale(2);
   assertEquals(cap,FishingPrice.value(config.get("prices"),species,id,maximum,false,"common"),id);
   assertEquals(cap,FishingPrice.value(config.get("prices"),species,id,maximum,true,"common"),id);
  }
 }
 @Test void baitChangesOnlyTheRandomBiteWindow()throws Exception{
  var config=new GameConfig(root);
  var normal=config.definition("baits","comum");var quick=config.definition("baits","rapida");
  var rng=new java.util.Random(8);
  for(int i=0;i<100;i++){
   long ordinary=FishingTiming.biteMillis(config.get("capture"),normal,rng);
   long boosted=FishingTiming.biteMillis(config.get("capture"),quick,rng);
   assertTrue(ordinary>=25000&&ordinary<=45000);
   assertTrue(boosted>=10000&&boosted<=25000);
  }
 }
 @Test void oldDefaultPoolsUpgradeAndCustomPoolsStay()throws Exception{
  var initial=new GameConfig(root);
  var old=JsonParser.parseString(GameConfig.bundled("/legacy/area-balance-0.6.4.json")).getAsJsonObject();
  old.addProperty("schemaVersion",1);
  var custom=old.getAsJsonObject("pools").getAsJsonArray("2");
  double first=custom.get(0).getAsJsonObject().get("chance").getAsDouble();
  double second=custom.get(1).getAsJsonObject().get("chance").getAsDouble();
  custom.get(0).getAsJsonObject().addProperty("chance",first+1);
  custom.get(1).getAsJsonObject().addProperty("chance",second-1);
  FishingConfiguration.write(root.resolve("area-balance.json"),old);
  var updated=new GameConfig(root);
  assertEquals(first+1,updated.pool(2).get(0).chance());
  assertEquals(80,updated.pool(1).stream().filter(p->p.rarity().equals("common")).mapToDouble(p->p.chance()).sum(),1e-6);
  assertTrue(java.nio.file.Files.exists(root.resolve("backups/pve-previous-area-balance.json")));
 }
}
