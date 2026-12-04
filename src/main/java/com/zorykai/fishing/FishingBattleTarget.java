package com.zorykai.fishing;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.UUID;

public record FishingBattleTarget(UUID encounter) implements CustomPayload {
 public static final float RANGE = 16;
 public static final Id<FishingBattleTarget> ID = new Id<>(Identifier.of("zorykai_fishing", "battle_target"));
 public static final PacketCodec<RegistryByteBuf, FishingBattleTarget> CODEC = PacketCodec.of(
  (target, buffer) -> buffer.writeUuid(target.encounter()), buffer -> new FishingBattleTarget(buffer.readUuid()));

 @Override
 public Id<FishingBattleTarget> getId() {
  return ID;
 }
}
