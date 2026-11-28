package com.zorykai.fishing;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
class GameConfigTest {
 @TempDir Path root;
 @Test void editableRulesAreGeneratedAndPreservedWithBackup()throws Exception{var cfg=new GameConfig(root);assertTrue(cfg.files.size()>40);var p=root.resolve("prices.json");var json=cfg.get("prices").deepCopy();json.addProperty("base",123);FishingConfiguration.write(p,json);var reload=new GameConfig(root);assertEquals(123,GameConfig.num(reload.get("prices"),"base",0));try(var list=Files.list(root.resolve("backups"))){assertTrue(list.anyMatch(x->x.toString().endsWith(".zip")));}}
 @Test void invalidPricesOrNewerSchemaAreRejected()throws Exception{var cfg=new GameConfig(root);var j=cfg.get("prices").deepCopy();j.addProperty("base",-1);FishingConfiguration.write(root.resolve("prices.json"),j);assertThrows(IllegalArgumentException.class,()->new GameConfig(root));j.addProperty("base",123);j.addProperty("schemaVersion",999);FishingConfiguration.write(root.resolve("prices.json"),j);assertThrows(IllegalArgumentException.class,()->new GameConfig(root));}
 @Test void explicitSafeFallbackCanUseNegativeCoordinates()throws Exception{var cfg=new GameConfig(root);var j=cfg.get("worlds").deepCopy();j.add("recoverySpawn",com.google.gson.JsonParser.parseString("{\"dimension\":\"minecraft:overworld\",\"x\":-500,\"y\":64,\"z\":-300}"));FishingConfiguration.write(root.resolve("worlds.json"),j);assertDoesNotThrow(()->new GameConfig(root));}
 @Test void oldMinigameIsMigratedWithoutLosingEditedValues()throws Exception{var cfg=new GameConfig(root);var old=com.google.gson.JsonParser.parseString("{\"schemaVersion\":1,\"calmMinSeconds\":5}").getAsJsonObject();FishingConfiguration.write(root.resolve("minigame.json"),old);var migrated=new GameConfig(root);assertEquals(5,GameConfig.num(migrated.get("minigame"),"calmMinSeconds",0));assertTrue(migrated.get("minigame").has("dynamic"));}
 @Test void sixPoolsAndSizeProfilesAreComplete()throws Exception{var cfg=new GameConfig(root);int total=0;for(int tier=1;tier<=6;tier++){var pool=cfg.pool(tier);total+=pool.size();assertEquals(100,pool.stream().mapToDouble(com.zorykai.fishing.core.Lake.Species::chance).sum(),1e-6);assertEquals(100,java.util.Arrays.stream(cfg.sizeProfile(tier)).sum(),1e-6);}assertEquals(115,total);assertTrue(cfg.get("species-balance").getAsJsonObject("species").size()>=115);}
}
