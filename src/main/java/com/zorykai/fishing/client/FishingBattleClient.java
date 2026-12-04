package com.zorykai.fishing.client;

import com.zorykai.fishing.FishingBattleTarget;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;

import java.util.UUID;

public final class FishingBattleClient implements ClientModInitializer {
 private static UUID encounter;

 @Override
 public void onInitializeClient() {
  ClientPlayNetworking.registerGlobalReceiver(FishingBattleTarget.ID, (payload, context) -> encounter = payload.encounter());
  // Send the interaction to the server without running Cobblemon's local ball consumption.
  UseBlockCallback.EVENT.register((player, world, hand, hit) ->
      world.isClient && isSessionBall(player.getStackInHand(hand)) ? ActionResult.SUCCESS : ActionResult.PASS);
  UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
      world.isClient && isSessionBall(player.getStackInHand(hand)) ? ActionResult.SUCCESS : ActionResult.PASS);
  ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> encounter = null);
 }

 private static boolean isSessionBall(ItemStack stack) {
  var data = stack.get(DataComponentTypes.CUSTOM_DATA);
  return data != null && data.contains("zf_reserve");
 }

 public static float battleRange(Entity target, float normalRange) {
  return target.getUuid().equals(encounter) ? FishingBattleTarget.RANGE : normalRange;
 }
}
