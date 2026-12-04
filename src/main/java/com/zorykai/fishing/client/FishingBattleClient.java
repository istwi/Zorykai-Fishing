package com.zorykai.fishing.client;

import com.zorykai.fishing.FishingBattleTarget;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.entity.Entity;

import java.util.UUID;

public final class FishingBattleClient implements ClientModInitializer {
 private static UUID encounter;

 @Override
 public void onInitializeClient() {
  ClientPlayNetworking.registerGlobalReceiver(FishingBattleTarget.ID, (payload, context) -> encounter = payload.encounter());
  ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> encounter = null);
 }

 public static float battleRange(Entity target, float normalRange) {
  return target.getUuid().equals(encounter) ? FishingBattleTarget.RANGE : normalRange;
 }
}
