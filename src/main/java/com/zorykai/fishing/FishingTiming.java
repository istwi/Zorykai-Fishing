package com.zorykai.fishing;

import com.google.gson.JsonObject;
import java.util.random.RandomGenerator;
import static com.zorykai.fishing.GameConfig.decimal;

public final class FishingTiming {
 private FishingTiming(){}
 public static long biteMillis(JsonObject capture,JsonObject bait,RandomGenerator random){
  boolean quick=decimal(bait,"speedMultiplier",1)<1;
  int minimum=(int)decimal(capture,quick?"quickBiteMinSeconds":"biteMinSeconds",quick?10:25);
  int maximum=(int)decimal(capture,quick?"quickBiteMaxSeconds":"biteMaxSeconds",quick?25:45);
  if(minimum<1||maximum<minimum)throw new IllegalArgumentException("Intervalo de fisgada inválido");
  return random.nextLong(minimum,maximum+1L)*1000L;
 }
}
