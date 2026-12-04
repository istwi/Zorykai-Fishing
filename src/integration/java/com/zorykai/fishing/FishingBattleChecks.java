package com.zorykai.fishing;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.zorykai.fishing.core.Bounds;
import com.zorykai.fishing.core.Lake;
import com.zorykai.fishing.core.MapDefinition;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Set;
import java.util.UUID;

final class FishingBattleChecks {
 private final FishingProofChecks proof;
 private FishingMod mod;
 private ServerPlayerEntity player;
 private FishingMod.Encounter encounter;
 private Set<UUID> party, pc;
 private int ticks;
 private com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity failedBall;
 private boolean hit, thrown;
 private final boolean failCapture = Boolean.getBoolean("zorykai.fishing.testFailedCapture");

 FishingBattleChecks(FishingProofChecks proof) {
  this.proof = proof;
 }

 void start(MinecraftServer server) throws Exception {
  mod = FishingMod.INSTANCE;
  var world = server.getOverworld();
  world.setChunkForced(0,0,true);
  for (int x = 0; x <= 24; x++) {
   for (int z = 0; z <= 8; z++) {
    world.setBlockState(new BlockPos(x,63,z), Blocks.STONE.getDefaultState());
    world.setBlockState(new BlockPos(x,64,z), Blocks.AIR.getDefaultState());
   }
  }
  var water = new BlockPos(2,64,2);
  world.setBlockState(water, Blocks.WATER.getDefaultState());
  var bounds = new Bounds(0,60,0,24,75,8);
  var map = new MapDefinition("mapa","minecraft:overworld",bounds,.5,64,.5);
  FishingConfiguration.write(mod.config.root.resolve("mapa.json"),map);
  mod.config.reload();
  mod.rules.get("worlds").addProperty("allowVanillaDimensions",true);
  mod.rules.definition("pokeballs","boa").addProperty("captureChance",failCapture ? 0 : 1);

  player = proof.player(server,"FishingBattle");
  player.setPosition(.5,64,.5);
  var storage = Cobblemon.INSTANCE.getStorage();
  storage.getParty(player).add(PokemonProperties.Companion.parse("pikachu level=8"," ","=").create());
  party = proof.ids(storage.getParty(player));
  pc = proof.ids(storage.getPC(player));
  player.getInventory().setStack(1,new ItemStack(Registries.ITEM.get(Identifier.of("cobblemon:great_ball")), 1));
  mod.sessions.enter(player);
  server.getCommandManager().executeWithPrefix(player.getCommandSource(),"pesca armazem");
  proof.check("A player's direct command cannot open the warehouse",player.currentScreenHandler==player.playerScreenHandler);
  server.getCommandManager().executeWithPrefix(server.getCommandSource(),"pesca abrir venda "+player.getGameProfile().getName());
  proof.check("The NPC console command opens the warehouse",FishingScreens.isFishing(player.currentScreenHandler));
  player.closeHandledScreen();
  if(!mod.finance.available())mod.data.update(player.getUuid(),profile->{
   profile.automaticSellUnlocked=true;profile.automaticSellEnabled=true;return null;
  });
  player.getInventory().selectedSlot = 1;

  var lake = new Lake("lago","Lago","mapa",map.dimension(),bounds,1,null,List.of(new Lake.Species("magikarp",100)));
  encounter = mod.spawnProof(player,world,water,lake);
  proof.check("The encounter leaves the player in the world",player.currentScreenHandler==player.playerScreenHandler);
  proof.check("The encounter is eligible for the client's battle key",encounter.entity().canBattle(player));
  var format = com.cobblemon.mod.common.battles.BattleFormat.Companion.getGEN_9_SINGLES();
  var challenge = new com.cobblemon.mod.common.net.messages.server.BattleChallengePacket(
   encounter.entity().getId(), party.iterator().next(), format);
  var handler = com.cobblemon.mod.common.net.serverhandling.ChallengeHandler.INSTANCE;
  var other = proof.player(server,"FishingOther");
  other.setPosition(player.getPos());
  handler.handle(challenge,server,other);
  proof.check("Another player cannot challenge the encounter",mod.battles.get(encounter)==null);
  var near = player.getPos();
  player.setPosition(20.5,64,2.5);
  handler.handle(challenge,server,player);
  proof.check("The fishing challenge rejects distances beyond 16 blocks",mod.battles.get(encounter)==null);
  player.setPosition(16.5,64,2.5);
  handler.handle(challenge,server,player);
  proof.check("The native challenge starts the owner's fishing battle from 14 blocks",mod.battles.get(encounter)!=null);
  player.setPosition(near);
  proof.check("Battle opponent remains protected from native capture",encounter.entity().isUncatchable());
 }

 boolean tick() throws Exception {
  if (++ticks > 600) {
   var battle = mod.battles.get(encounter);
   if (battle == null) throw new AssertionError("Battle ended before capture");
   var actor = battle.getActor(player.getUuid());
   throw new AssertionError("Battle capture timed out: started="+battle.getStarted()+", turn="+battle.getTurn()+
    ", choosing="+actor.getMustChoose()+", sending="+actor.getStillSendingOutCount()+
    ", target="+(encounter.entity().getPokemon().getEntity()==encounter.entity())+", log="+battle.getBattleLog());
  }
  if (failCapture) {
   if (failedBall == null && mod.battles.canThrow(player, encounter)) {
    player.setPosition(16.5, 64, 2.5);
    mod.engine.throwBall(player, Hand.MAIN_HAND);
    failedBall = player.getServerWorld().getEntitiesByClass(
        com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity.class,
        player.getBoundingBox().expand(3), ball -> ball.getOwner() == player).getFirst();
    proof.check("The ball is still in flight when thrown from 14 blocks",
        !mod.engine.captures.active(failedBall.getUuid()) && failedBall.getVelocity().lengthSquared() > 0);
   }
   if (failedBall == null) return false;
   hit |= mod.engine.captures.active(failedBall.getUuid());
   if (failedBall.isAlive()) return false;
   proof.check("A failed battle capture restores the opponent and leaves the battle running",
       hit && Boolean.FALSE.equals(failedBall.getCaptureFuture().getNow(null))
       && encounter.entity().isAlive() && !encounter.entity().isInvisible()
       && mod.battles.get(encounter) != null && !mod.battles.get(encounter).getEnded()
       && mod.store.captures(player.getUuid()).isEmpty());
   mod.sessions.exit(player);
   return true;
  }
  if (!thrown && mod.battles.canThrow(player,encounter)) {
   mod.engine.throwBall(player,Hand.MAIN_HAND);
   thrown = true;
   proof.check("Throw spends a real session ball",player.getMainHandStack().isEmpty());
  }
  if (!thrown || mod.store.captures(player.getUuid()).isEmpty()) return false;
  var storage = Cobblemon.INSTANCE.getStorage();
  proof.check("Native battle capture creates one fishing warehouse record",mod.engine.fish(player.getUuid()).size()==1);
  proof.check("Battle capture leaves Party, PC and native capture events unchanged",
   party.equals(proof.ids(storage.getParty(player))) && pc.equals(proof.ids(storage.getPC(player))) && proof.nativeCaptures==0);
  mod.sessions.exit(player);
  if(!mod.finance.available()){
   proof.check("A battle catch queued for auto-sale survives leaving the session while Impactor is unavailable",
    mod.engine.fish(player.getUuid()).stream().anyMatch(f->f.state().equals("AVAILABLE")));
  }
  return true;
 }
}
