package com.zorykai.fishing.mixin;

import com.cobblemon.mod.common.client.keybind.keybinds.PartySendBinding;
import com.cobblemon.mod.common.config.CobblemonConfig;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.zorykai.fishing.client.FishingBattleClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = PartySendBinding.class, remap = false)
abstract class FishingBattleRangeMixin {
 @Redirect(method = "processEntityTarget", at = @At(value = "INVOKE",
  target = "Lcom/cobblemon/mod/common/config/CobblemonConfig;getBattleWildMaxDistance()F"))
 private float fishing$battleRange(CobblemonConfig config, ClientPlayerEntity player, Pokemon selected, LivingEntity target) {
  return FishingBattleClient.battleRange(target, config.getBattleWildMaxDistance());
 }
}
