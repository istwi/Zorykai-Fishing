package com.zorykai.fishing;

import com.google.gson.JsonObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import static com.zorykai.fishing.GameConfig.decimal;

/** The published species price is the ceiling at its natural maximum size. */
public final class FishingPrice {
 private FishingPrice(){}
 public static BigDecimal value(JsonObject prices,JsonObject speciesBalance,String species,double relative,boolean shiny,String rarity){
  String key=species.replace("cobblemon:","");
  double globalMax=decimal(prices,"maximum",100000);
  var ceilings=prices.getAsJsonObject("maximumBySpecies");
  if(ceilings!=null&&ceilings.has(key)){
   double cap=ceilings.get(key).getAsDouble();
   var speciesRows=speciesBalance.getAsJsonObject("species");
   var row=speciesRows==null?null:speciesRows.getAsJsonObject(key);
   double maxRelative=row==null?1.6:decimal(row,"maximumRelative",1.6);
   double exponent=decimal(prices,"sizeExponent",2);
   double ratio=Math.min(1,Math.max(0,relative)/maxRelative);
   double result=Math.min(globalMax,Math.min(cap,cap*Math.pow(ratio,exponent)*(shiny?decimal(prices,"shinyMultiplier",2):1)));
   return BigDecimal.valueOf(Math.max(0.01,result)).setScale(2,RoundingMode.HALF_UP);
  }
  double base=decimal(prices,rarity.equals("legendary")?"legendary":rarity.equals("rare")?"rare":"base",250);
  var old=prices.getAsJsonObject("species");if(old!=null&&old.has(key))base=old.get(key).getAsDouble();
  double result=Math.min(globalMax,base*Math.pow(relative,decimal(prices,"sizeExponent",2))*(shiny?decimal(prices,"shinyMultiplier",2):1));
  return BigDecimal.valueOf(Math.max(0.01,result)).setScale(2,RoundingMode.HALF_UP);
 }
}
