package com.zorykai.fishing.mixin;

import com.cobblemon.mod.common.net.messages.server.BattleChallengePacket;
import com.cobblemon.mod.common.net.serverhandling.ChallengeHandler;
import com.zorykai.fishing.FishingMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChallengeHandler.class, remap = false)
abstract class FishingChallengeMixin {
 @Inject(target = @Desc(value = "handle", args = {BattleChallengePacket.class, MinecraftServer.class, ServerPlayerEntity.class}),
         at = @At("HEAD"), cancellable = true)
 private void fishing$challenge(BattleChallengePacket packet, MinecraftServer server, ServerPlayerEntity player, CallbackInfo ci) {
  var mod = FishingMod.INSTANCE;
  var target = player.getServerWorld().getEntityById(packet.getTargetedEntityId());
  if (mod != null && target != null && target.getCommandTags().contains(FishingMod.TAG)) {
   ci.cancel();
   mod.challengeEncounter(player, target, packet.getSelectedPokemonId());
  }
 }
}
