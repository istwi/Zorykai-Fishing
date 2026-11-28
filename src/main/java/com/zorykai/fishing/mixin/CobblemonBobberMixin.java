package com.zorykai.fishing.mixin;

import com.cobblemon.mod.common.entity.fishing.PokeRodFishingBobberEntity;
import com.zorykai.fishing.FishingMod;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops Cobblemon's approaching-fish wake while Zorykai controls the cast. */
@Mixin(value=PokeRodFishingBobberEntity.class,remap=false)
public abstract class CobblemonBobberMixin {
 @Inject(method="tickFishingLogic",at=@At("HEAD"),cancellable=true)
 private void zorykaiFishing$disableCobblemonTrail(BlockPos pos,CallbackInfo ci){var mod=FishingMod.INSTANCE;var self=(FishingBobberEntity)(Object)this;if(mod!=null&&mod.engine!=null&&mod.engine.equipment.ownsLine(self))ci.cancel();}
}
