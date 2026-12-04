package com.zorykai.fishing;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.battles.ActiveBattlePokemon;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.battles.BattleCaptureAction;
import com.cobblemon.mod.common.battles.ForcePassActionResponse;
import com.cobblemon.mod.common.battles.SuccessfulBattleStart;
import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import com.cobblemon.mod.common.pokemon.activestate.SentOutState;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.StreamSupport;

final class FishingBattles {
 private final FishingMod mod;
 private final Map<UUID, PokemonBattle> battles = new HashMap<>();
 private FishingMod.Encounter starting;

 FishingBattles(FishingMod mod) {
  this.mod = mod;
 }

 boolean allowsStart(PokemonBattle battle) {
  var encounter = starting;
  if (encounter == null) return false;
  var playerActor = battle.getActor(encounter.owner());
  return playerActor != null && StreamSupport.stream(battle.getActors().spliterator(), false).anyMatch(actor ->
   actor != playerActor && actor.getPokemonList().size() == 1 &&
   actor.getPokemonList().getFirst().getEffectedPokemon() == encounter.entity().getPokemon());
 }

 boolean start(ServerPlayerEntity player, FishingMod.Encounter encounter, UUID selectedPokemon) {
  starting = encounter;
  var pokemon = encounter.entity().getPokemon();
  int oldLevel = pokemon.getLevel();
  var oldState = pokemon.getState();
  boolean started = false;
  try {
   // Cobblemon resolves the wild battle actor through the Pokémon's active state.
   if (pokemon.getEntity() != encounter.entity()) pokemon.setState(new SentOutState(encounter.entity()));
   pokemon.setLevel((int) Math.min(100, oldLevel + 10 * (FishingBalance.captureDifficulty(pokemon) - 1)));
   pokemon.heal();
   var result = BattleBuilder.INSTANCE.pve(player, encounter.entity(), selectedPokemon);
   if (!(result instanceof SuccessfulBattleStart success)) {
    FishingMod.tell(player, "Não foi possível iniciar a batalha. Confira se há um Pokémon apto na Party.");
    return false;
   }
   battles.put(encounter.entity().getUuid(), success.getBattle());
   started = true;
   return true;
  } finally {
   starting = null;
   if (!started) {
    pokemon.setState(oldState);
    pokemon.setLevel(oldLevel);
    pokemon.heal();
   }
  }
 }

 PokemonBattle get(FishingMod.Encounter encounter) {
  return battles.get(encounter.entity().getUuid());
 }

 boolean canThrow(ServerPlayerEntity player, FishingMod.Encounter encounter) {
  var battle = get(encounter);
  if (battle == null || battle.getEnded()) return false;
  var actor = battle.getActor(player.getUuid());
  return actor != null && actor.canFitForcedAction() && target(battle, encounter) != null;
 }

 private ActiveBattlePokemon target(PokemonBattle battle, FishingMod.Encounter encounter) {
  for (var actor : battle.getActors()) {
   for (var active : actor.getActivePokemon()) {
    var pokemon = active.getBattlePokemon();
    if (pokemon != null && pokemon.getHealth() > 0 && pokemon.getEffectedPokemon() == encounter.entity().getPokemon()) return active;
   }
  }
  return null;
 }

 void attach(ServerPlayerEntity player, FishingMod.Encounter encounter, EmptyPokeBallEntity ball) {
  var battle = get(encounter);
  var action = new BattleCaptureAction(battle, target(battle, encounter), ball);
  battle.getCaptureActions().add(action);
  action.attach();
  battle.getActor(player.getUuid()).forceChoose(new ForcePassActionResponse());
 }

 void close(FishingMod.Encounter encounter) {
  var battle = battles.remove(encounter.entity().getUuid());
  if (battle != null && !battle.getEnded()) battle.stop();
 }

 boolean allowsSendOut(com.cobblemon.mod.common.pokemon.Pokemon pokemon, UUID battleId) {
  var owner = pokemon.getOwnerUUID();
  if (owner == null || !mod.sessions.pending.containsKey(owner)) return false;
  return battles.values().stream().anyMatch(battle -> {
   if (battle.getEnded() || battleId != null && !battleId.equals(battle.getBattleId())) return false;
   var actor = battle.getActor(owner);
   return actor != null && actor.getPokemonList().stream().anyMatch(member -> member.getEffectedPokemon() == pokemon);
  });
 }

 void closeOwner(UUID owner) {
  for (var entry : List.copyOf(battles.entrySet())) {
   var battle = entry.getValue();
   if (battle.getActor(owner) == null) continue;
   battles.remove(entry.getKey());
   if (!battle.getEnded()) battle.stop();
  }
 }

 void tick() {
  for (var id : List.copyOf(battles.keySet())) {
   var encounter = mod.encounters.get(id);
   if (!battles.get(id).getEnded()) continue;
   if (encounter != null) mod.expire(encounter);
   else battles.remove(id);
  }
 }
}
