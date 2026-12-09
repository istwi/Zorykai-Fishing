package com.zorykai.fishing;

import com.google.gson.JsonObject;
import java.util.random.RandomGenerator;
import static com.zorykai.fishing.GameConfig.decimal;

public final class FishingTiming {
 private FishingTiming(){}
 public static int[] biteRange(JsonObject capture,int level){
  if(level<0||level>5)throw new IllegalArgumentException("Nível da fisgada inválido");
  int baseMin=(int)decimal(capture,"biteMinSeconds",25),baseMax=(int)decimal(capture,"biteMaxSeconds",45);
  int finalMin=(int)decimal(capture,"quickBiteMinSeconds",10),finalMax=(int)decimal(capture,"quickBiteMaxSeconds",25);
  int minimum=baseMin+(finalMin-baseMin)*level/5;
  int maximum=baseMax+(finalMax-baseMax)*level/5;
  if(minimum<1||maximum<minimum)throw new IllegalArgumentException("Intervalo de fisgada inválido");
  return new int[]{minimum,maximum};
 }
 public static long biteMillis(JsonObject capture,int level,RandomGenerator random){
  int[] range=biteRange(capture,level);
  int minimum=range[0],maximum=range[1];
  return random.nextLong(minimum,maximum+1L)*1000L;
 }
}
