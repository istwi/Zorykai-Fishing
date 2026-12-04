package com.zorykai.fishing;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.google.gson.*;
import com.zorykai.fishing.core.*;
import java.util.*;
import java.util.random.RandomGenerator;
import net.minecraft.util.Identifier;
import static com.zorykai.fishing.GameConfig.*;

/** Deterministic formulas and configurable pools used by both runtime and tests. */
public final class FishingBalance {
 public record Prepared(String species,double relative,String rarity,String category,double difficulty,FishingFight.Rules rules,double safeTension,double clickTension,double clickProgress,double targetProgress){}
 private final GameConfig config;
 public FishingBalance(GameConfig config){this.config=config;}

 public Lake defaultLake(MapDefinition map){
  var display=new Lake.Display();display.enabled=false;display.sound=false;
  return new Lake("tier1_livre","Águas Livres · Tier 1",map.id(),map.dimension(),map.bounds(),1,null,config.pool(1),"FREE",List.of(),List.of(),List.of(),1d,display,1);
 }
 public boolean requiresDeepWater(String species){return Set.of("wailord","dondozo","gyarados","milotic","lapras").contains(species.replace("cobblemon:",""));}
 public Lake resolve(FishingConfiguration areas,String dimension,double x,double y,double z){
  var explicit=areas.at(dimension,x,y,z);if(explicit!=null)return explicit;var map=areas.map;
  return map!=null&&map.dimension().equals(dimension)&&map.bounds().contains(x,y,z)?defaultLake(map):null;
 }
 public Prepared prepare(Lake lake,String species,double sizeBoost,RandomGenerator random){
  var entry=Objects.requireNonNull(lake.species(species),"Espécie ausente no lago: "+species);double relative=relative(lake,species,sizeBoost,random);double difficulty=difficulty(lake,entry,relative);var dynamic=dynamic(difficulty);
  return new Prepared(species,relative,entry.rarity(),category(species,relative),difficulty,dynamic.rules,dynamic.safeTension,dynamic.clickTension,dynamic.clickProgress,dynamic.targetProgress);
 }
 public String category(String species,double relative){String id=species.replace("cobblemon:","");var all=config.get("species-balance").getAsJsonObject("species");var row=all!=null&&all.has(id)?all.getAsJsonObject(id):null;double minimum=row==null?.7:decimal(row,"minimumRelative",.7),maximum=row==null?1.6:decimal(row,"maximumRelative",1.6),delta=maximum-1;double normalEnd=Math.min(maximum,1+delta*.25),largeEnd=Math.min(maximum,1+delta*.65),giantEnd=Math.min(maximum,1+delta*.9);return relative>giantEnd?"Recordista":relative>largeEnd?"Gigante":relative>normalEnd?"Grande":relative<Math.max(minimum,.9)?"Pequeno":"Normal";}
 double relative(Lake lake,String species,double sizeBoost,RandomGenerator random){
  String id=species.replace("cobblemon:","");var all=config.get("species-balance").getAsJsonObject("species");var row=all!=null&&all.has(id)?all.getAsJsonObject(id):null;
  double minimum=row==null?.7:decimal(row,"minimumRelative",.7),maximum=row==null?1.6:decimal(row,"maximumRelative",1.6);if(maximum<=minimum)throw new IllegalArgumentException("Faixa de tamanho inválida: "+id);
  var profile=config.sizeProfile(lake.tier());double roll=random.nextDouble()*100,cumulative=0;int band=profile.length-1;for(int i=0;i<profile.length;i++){cumulative+=profile[i];if(roll<cumulative){band=i;break;}}
  double delta=maximum-1,lo,hi;switch(band){case 0->{lo=minimum;hi=Math.min(maximum,.9);}case 1->{lo=Math.max(minimum,.9);hi=Math.min(maximum,1+delta*.25);}case 2->{lo=Math.max(minimum,1+delta*.25);hi=Math.min(maximum,1+delta*.65);}case 3->{lo=Math.max(minimum,1+delta*.65);hi=Math.min(maximum,1+delta*.9);}default->{lo=Math.max(minimum,1+delta*.9);hi=maximum;}}
  if(hi<lo){lo=Math.max(minimum,Math.min(maximum,lo));hi=lo;}double picked=lo+(hi-lo)*random.nextDouble();double boost=Math.sqrt(Math.max(.1,sizeBoost*lake.sizeMultiplier()));return Math.max(minimum,Math.min(maximum,picked*boost));
 }
 double difficulty(Lake lake,Lake.Species entry,double relative){
  var nativeSpecies=PokemonSpecies.getByIdentifier(Identifier.of(entry.species().contains(":")?entry.species():"cobblemon:"+entry.species()));double kg=nativeSpecies==null?10:nativeSpecies.getStandardForm().getWeight()/10d;
  var balance=config.get("species-balance").getAsJsonObject("species");String id=entry.species().replace("cobblemon:","");var row=balance!=null&&balance.has(id)?balance.getAsJsonObject(id):null;double minimum=row==null?.7:decimal(row,"minimumRelative",.7),maximum=row==null?1.6:decimal(row,"maximumRelative",1.6);
  var d=config.get("minigame").getAsJsonObject("dynamic");double base=decimal(d,"baseDifficulty",10),massCap=decimal(d,"maximumMassScore",22),massScale=decimal(d,"massLogMultiplier",6),sizeMaximum=decimal(d,"maximumSizeScore",18);double areaBonus=(lake.tier()-1)*decimal(d,"areaBonusPerTier",3);double rarity=switch(entry.rarity()){case "uncommon"->decimal(d,"uncommonBonus",4);case "rare"->decimal(d,"rareBonus",8);case "special"->decimal(d,"specialBonus",12);default->0;};double mass=Math.min(massCap,massScale*Math.log10(1+Math.max(0,kg))),size=Math.max(0,Math.min(sizeMaximum,(relative-minimum)/Math.max(.001,maximum-minimum)*sizeMaximum));return base+areaBonus+mass+size+rarity;
 }
 static double captureDifficulty(com.cobblemon.mod.common.pokemon.Pokemon pokemon){
  var data=pokemon.getPersistentData();
  return captureDifficulty(data.getString("zf_rarity"),data.getDouble("zf_relative"),pokemon.getShiny());
 }
 static double captureDifficulty(String rarity,double relative,boolean shiny){
  double rarityFactor=switch(rarity){case "uncommon"->1.2;case "rare"->1.5;case "special"->1.8;case "legendary"->2;default->1;};
  return rarityFactor*Math.max(1,relative)*(shiny?1.5:1);
 }
 private Dynamic dynamic(double difficulty){
  var global=config.fightRules();var d=config.get("minigame").getAsJsonObject("dynamic");if(d==null||!bool(d,"enabled",true))return new Dynamic(global,80,decimal(config.get("capture"),"clickTension",22),decimal(config.get("capture"),"clickProgress",20),100);
  double safe=Math.max(decimal(d,"minimumSafeTension",62),decimal(d,"baseSafeTension",90)-difficulty*decimal(d,"safeTensionLoss",.25));double target=decimal(d,"baseTargetProgress",100)+difficulty*decimal(d,"targetProgressPerDifficulty",.9);double clickProgress=Math.max(decimal(d,"minimumClickProgress",10),decimal(d,"baseClickProgress",20)-difficulty*decimal(d,"clickProgressLoss",.08));double clickTension=decimal(d,"baseClickTension",14)+difficulty*decimal(d,"clickTensionPerDifficulty",.12);
  double calmMax=Math.max(decimal(d,"minimumCalmSeconds",3),decimal(d,"baseCalmSeconds",7)-difficulty*decimal(d,"calmLossPerDifficulty",.045)),calmMin=Math.max(1,calmMax-decimal(d,"calmRangeSeconds",2));double pullMid=decimal(d,"basePullSeconds",1.2)+difficulty*decimal(d,"pullSecondsPerDifficulty",.025),pullRange=decimal(d,"pullRangeSeconds",.4);double idle=Math.max(decimal(d,"minimumIdleSeconds",1.5),decimal(d,"baseIdleSeconds",3.5)-difficulty*decimal(d,"idleLossPerDifficulty",.02));double pullLoss=decimal(d,"basePullLoss",2)+difficulty*decimal(d,"pullLossPerDifficulty",.09),slackLoss=decimal(d,"baseSlackLoss",1.5)+difficulty*decimal(d,"slackLossPerDifficulty",.06);
  var rules=new FishingFight.Rules(ticks(calmMin),ticks(calmMax),ticks(Math.max(.5,pullMid-pullRange/2)),ticks(pullMid+pullRange/2),ticks(idle),global.recoveryGrace(),pullLoss,slackLoss,global.slackThreshold(),global.calmGain(),global.pullGain(),global.pullTension());return new Dynamic(rules,safe,clickTension,clickProgress,target);
 }
 private static int ticks(double seconds){return Math.max(1,(int)Math.round(seconds*20));}
 private record Dynamic(FishingFight.Rules rules,double safeTension,double clickTension,double clickProgress,double targetProgress){}
}
