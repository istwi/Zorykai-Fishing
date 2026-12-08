package com.zorykai.fishing;
import com.zorykai.fishing.core.*;
import com.zorykai.fishing.session.*;
import com.google.gson.*;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import com.cobblemon.mod.common.item.PokeBallItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.component.*;
import net.minecraft.component.type.*;
import net.minecraft.nbt.*;
import net.minecraft.text.*;
import java.util.*;
import java.sql.*;
import java.math.*;
import me.lucko.fabric.api.permissions.v0.Permissions;
import static com.zorykai.fishing.GameConfig.*;

public final class GameEngine {
 public final FishingMod mod;public final Map<UUID,Line> lines=new HashMap<>();public final FishingEquipment equipment;public final AreaFeedback areas;public final FishingCaptures captures;public final FishingBalance balance;public final Set<UUID> projectiles=new HashSet<>();
 public static class Line extends FishingFight.State {public FishingBobberEntity bobber;public String lake,bait;public Lake lakeDefinition;public FishingBalance.Prepared fish;public long started,waterAt,biteAt;public int stage,lastClick,progressSegments=10;public int lastSignalTick=-100;}
 public record Fish(String id,String species,String lake,double metres,double relative,String rarity,String size,boolean shiny,BigDecimal value,boolean favourite,String state,long captured,String session){}
 public GameEngine(FishingMod mod){this.mod=mod;this.equipment=new FishingEquipment(mod);this.areas=new AreaFeedback(mod);this.captures=new FishingCaptures(mod);this.balance=new FishingBalance(mod.rules);}
 public void equip(ServerPlayerEntity p)throws Exception{var profile=mod.data.profile(p.getUuid());var session=mod.sessions.pending.get(p.getUuid());if(session==null)return;for(int i=0;i<p.getInventory().size();i++)if(!gearType(p,p.getInventory().getStack(i)).isEmpty())p.getInventory().setStack(i,ItemStack.EMPTY);var rod=mod.rules.definition("rods",profile.selectedRod);var r=profile.rods.getOrDefault(profile.selectedRod,new PlayerData.Rod());var stack=gear(new ItemStack(FishingStyle.rodItem(rod,profile.selectedRod)),"rod",profile.selectedRod,session.id());stack.set(DataComponentTypes.CUSTOM_NAME,Text.literal("§b"+str(rod,"name",profile.selectedRod)+" §7Nv. "+mod.rules.level(r.xp)));p.getInventory().setStack(0,stack);
  var slots=new ArrayList<Integer>();for(int i=1;i<36;i++)slots.add(i);slots.add(40);int cursor=0;for(var imported:mod.sessionBalls.active(session.id())){if(cursor>=slots.size())throw new IllegalStateException("Muitas pilhas de Poké Bolas para a sessão");var bs=gear(imported.stack().copy(),"ball",Registries.ITEM.getId(imported.stack().getItem()).toString(),session.id());var custom=bs.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();custom.putString("zf_reserve",imported.id());bs.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(custom));p.getInventory().setStack(slots.get(cursor++),bs);}if(bool(mod.rules.get("navigation"),"boatEnabled",true)){int boatSlot=-1;for(int i=2;i<36;i++)if(p.getInventory().getStack(i).isEmpty()){boatSlot=i;break;}if(boatSlot>=0){var boat=gear(new ItemStack(Items.OAK_BOAT),"boat","boat",session.id());boat.set(DataComponentTypes.CUSTOM_NAME,Text.literal("§bBote de Pesca §7· usar para colocar/recolher"));p.getInventory().setStack(boatSlot,boat);}}equipment.sync(p);
 }
 static ItemStack gear(ItemStack stack,String type,String id,String session){var n=new NbtCompound();n.putString("zf_type",type);n.putString("zf_id",id);n.putString("zf_session",session);stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(n));return stack;}
 public String gearType(ServerPlayerEntity p,ItemStack stack){var n=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();var session=mod.sessions.pending.get(p.getUuid());return session!=null&&session.id().equals(n.getString("zf_session"))?n.getString("zf_type"):"";}
 public boolean allowed(ServerPlayerEntity p,Lake lake,PlayerData d){if(d.blockedAreas.contains(lake.id()))return false;return lake.tier()<=1||d.unlocks.contains(lake.id())||lake.permission()!=null&&Permissions.check(p,lake.permission(),false);}
 public boolean rodAllowed(Lake lake,PlayerData d){int required=1;var cfg=mod.rules.get("area-licenses");if(cfg.has("rodTierByAreaTier")){var tiers=cfg.getAsJsonArray("rodTierByAreaTier");if(!tiers.isEmpty())required=tiers.get(Math.min(tiers.size()-1,Math.max(0,lake.tier()-1))).getAsInt();}var rods=rows(mod.rules.get("rods"));int ownedTier=1;for(int i=0;i<rods.size();i++)if(str(rods.get(i),"id","").equals(d.selectedRod)){ownedTier=num(rods.get(i),"tier",i+1);break;}return ownedTier>=required;}

 public void rod(ServerPlayerEntity p)throws Exception{rod(p,Hand.MAIN_HAND);}
 public void rod(ServerPlayerEntity p,Hand hand)throws Exception{
  if(!mod.sessions.active(p))return;var profile=mod.data.profile(p.getUuid());var current=lines.get(p.getUuid());if(current!=null&&p.isSneaking()){equipment.retrieve(p);closeLine(p.getUuid());equipment.sync(p);FishingMod.actionbar(p,"Vara recolhida.");return;}if(current!=null&&current.stage==0){FishingMod.actionbar(p,"Aguarde o splash azul para puxar. Shift + botão direito recolhe.");return;}if(current==null){if(p.isSneaking())return;if(mod.encounters.values().stream().anyMatch(e->e.owner().equals(p.getUuid())))throw new IllegalStateException("Capture seu encontro atual antes de lançar novamente");var stack=p.getStackInHand(hand);if(!(stack.getItem() instanceof FishingRodItem rod))throw new IllegalStateException("A vara equipada não é compatível");var line=new Line();line.started=System.currentTimeMillis();line.bait=profile.selectedBait;lines.put(p.getUuid(),line);rod.use(p.getWorld(),p,hand);line.bobber=p.fishHook;if(line.bobber==null||!line.bobber.isAlive()){lines.remove(p.getUuid());throw new IllegalStateException("Não foi possível lançar a boia");}equipment.cast(p);return;}
  int tick=mod.server.getTicks();if(tick-current.lastClick<num(mod.rules.get("capture"),"minimumReelTicks",5))return;if(current.fish==null)throw new IllegalStateException("A fisgada ainda não foi preparada");current.lastClick=tick;current.stage=2;FishingFight.begin(current,tick,current.fish.rules(),java.util.concurrent.ThreadLocalRandom.current());advanceFight(p,current,tick);var rod=mod.rules.definition("rods",profile.selectedRod);var progress=profile.rods.get(profile.selectedRod);double resistance=decimal(rod,"resistance",1)*(1+progress.upgrades.getOrDefault("resistance",0)*.1),precision=decimal(rod,"precision",1)*(1+progress.upgrades.getOrDefault("precision",0)*.1);
  FishingFight.reel(current,tick,current.fish.rules(),current.fish.clickTension()/resistance,current.fish.clickProgress()*precision);
  if(current.tension>=100){closeLine(p.getUuid());FishingMod.actionbar(p,"A linha arrebentou! Recolha com mais calma.");return;}
  if(current.progress>=current.targetProgress){spawn(p,current.lakeDefinition,current.fish,current.bobber.getBlockPos(),profile,current.bait);closeLine(p.getUuid());}
 }
 public void tick(){captures.tick();mod.battles.tick();if(mod.server.getTicks()%20==0)for(var world:mod.server.getWorlds())for(var entity:world.iterateEntities())if(entity.getCommandTags().contains("zf_projectile")&&(entity.age>200&&!captures.active(entity.getUuid())||!(entity instanceof EmptyPokeBallEntity b)||!(b.getOwner() instanceof ServerPlayerEntity p)||!mod.sessions.active(p))){projectiles.remove(entity.getUuid());entity.discard();}for(var pair:List.copyOf(lines.entrySet()))try{var p=mod.server.getPlayerManager().getPlayer(pair.getKey());var line=pair.getValue();if(p==null||!mod.sessions.active(p)||!line.bobber.isAlive()||System.currentTimeMillis()-line.started>num(mod.rules.get("capture"),"lineExpirySeconds",120)*1000L){closeLine(pair.getKey());continue;}
  var pos=line.bobber.getBlockPos();if(!p.getWorld().getFluidState(pos).isIn(FluidTags.WATER)){if(line.waterAt!=0)closeLine(p.getUuid());continue;}var lake=balance.resolve(mod.config,p.getWorld().getRegistryKey().getValue().toString(),line.bobber.getX(),line.bobber.getY(),line.bobber.getZ());var d=mod.data.profile(p.getUuid());if(lake==null||!allowed(p,lake,d)||!rodAllowed(lake,d)||line.lake!=null&&!line.lake.equals(lake.id())){closeLine(p.getUuid());mod.sessions.notice(p,"Pesca bloqueada: confira sua licença e a qualidade da vara equipada.");continue;}
  if(line.waterAt==0){
   line.lake=lake.id();line.lakeDefinition=lake;line.waterAt=System.currentTimeMillis();
   var bait=mod.rules.definition("baits",line.bait);
   if(!bool(bait,"infinite",false)&&d.baits.getOrDefault(line.bait,0)<=0){line.bait="comum";bait=mod.rules.definition("baits","comum");}
   line.fish=prepare(lake,d,line.bait,p.getServerWorld(),pos);line.targetProgress=line.fish.targetProgress();
   var minSegments=num(mod.rules.get("minigame"),"progressBarMinimumSegments",10);
   var maxSegments=num(mod.rules.get("minigame"),"progressBarMaximumSegments",20);
   var pointsPerSegment=decimal(mod.rules.get("minigame"),"progressBarPointsPerSegment",10);
   line.progressSegments=Math.max(minSegments,Math.min(maxSegments,(int)Math.ceil(line.targetProgress/pointsPerSegment)));
   var selectedBait=bait;var effectiveBait=line.bait;
   line.biteAt=line.waterAt+FishingTiming.biteMillis(mod.rules.get("capture"),selectedBait,java.util.concurrent.ThreadLocalRandom.current());
   mod.data.update(p.getUuid(),profile->{if(!bool(selectedBait,"infinite",false)){int stock=profile.baits.getOrDefault(effectiveBait,0);if(stock<=0)throw new IllegalStateException("Isca esgotada; selecione outra na oficina");profile.baits.put(effectiveBait,stock-1);if(stock==1)profile.selectedBait="comum";}return null;});
  }
  if(line.stage==0&&System.currentTimeMillis()>=line.biteAt){line.stage=1;equipment.bite(p,line.bobber);line.lastSignalTick=mod.server.getTicks();}
  if(line.stage==1&&System.currentTimeMillis()-line.biteAt>10000){closeLine(p.getUuid());FishingMod.actionbar(p,"O Pokémon escapou da fisgada.");continue;}
  if(line.stage==2){advanceFight(p,line,mod.server.getTicks());p.sendMessage(fightText(line),true);}
  if(line.stage>=1&&mod.server.getTicks()-line.lastSignalTick>=num(mod.rules.get("capture"),"bobberSignalIntervalTicks",10)){equipment.signal(p,line.bobber,line.pulling||line.fish!=null&&line.tension>=line.fish.safeTension());line.lastSignalTick=mod.server.getTicks();}
 }catch(Exception e){closeLine(pair.getKey());var p=mod.server.getPlayerManager().getPlayer(pair.getKey());if(p!=null)FishingMod.tell(p,e.getMessage());mod.log(e);}equipment.tick();areas.tick();}
 void advanceFight(ServerPlayerEntity p,Line line,int tick){boolean wasPulling=line.pulling;if(FishingFight.advance(line,tick,line.fish.rules(),java.util.concurrent.ThreadLocalRandom.current(),decimal(mod.rules.get("capture"),"tensionDecayPerSecond",12))){equipment.pull(p,line.bobber);line.lastSignalTick=tick;}else if(wasPulling&&!line.pulling){equipment.signal(p,line.bobber,line.tension>=line.fish.safeTension());line.lastSignalTick=tick;}}
 static Text fightText(Line line){double safe=line.fish==null?80:line.fish.safeTension(),shownProgress=line.targetProgress<=0?line.progress:line.progress/line.targetProgress*100;var color=line.tension>=safe?Formatting.RED:line.tension>=safe*.75?Formatting.YELLOW:Formatting.GREEN;return Text.literal("Tensão: ").formatted(Formatting.WHITE).append(bar(line.tension,color,10)).append(Text.literal(" · Progresso: ").formatted(Formatting.WHITE)).append(bar(shownProgress,Formatting.AQUA,line.progressSegments)).append(Text.literal(" · "+(line.pulling?"Nadando! Dê folga":line.tension>=safe?"Tensão alta! Dê folga":line.slack?"Linha frouxa! Recolha":"Calmo · Recolha")).formatted(line.pulling||line.tension>=safe?Formatting.RED:line.slack?Formatting.YELLOW:Formatting.GRAY));}
 static Text bar(double value,Formatting color,int segments){int filled=Math.max(0,Math.min(segments,(int)Math.floor(value*segments/100)));return Text.literal("I".repeat(filled)).formatted(color).append(Text.literal("I".repeat(segments-filled)).formatted(Formatting.DARK_GRAY));}
 FishingBalance.Prepared prepare(Lake lake,PlayerData profile,String baitId,net.minecraft.server.world.ServerWorld world,BlockPos water)throws Exception{int depth=waterDepth(world,water);var bait=mod.rules.definition("baits",baitId);double total=0;var weights=new LinkedHashMap<String,Double>();for(var entry:lake.pokemon()){if(balance.requiresDeepWater(entry.species())&&depth<6)continue;double weight=entry.chance()*mod.progress.speciesMultiplier(lake.id(),entry.species());if(Set.of("rare","special").contains(entry.rarity()))weight*=mod.progress.eventMultiplier(lake.id(),"rareMultiplier")*decimal(bait,"rareMultiplier",1);if(bait.has("species")&&bait.getAsJsonArray("species").asList().stream().anyMatch(x->x.getAsString().equals(entry.species())))weight*=decimal(bait,"speciesMultiplier",1);weights.put(entry.species(),weight);total+=weight;}if(total<=0)throw new IllegalStateException("Pool do lago sem chance disponível nesta profundidade");double roll=new Random().nextDouble()*total;String species=weights.keySet().iterator().next();for(var e:weights.entrySet()){species=e.getKey();if(roll<e.getValue())break;roll-=e.getValue();}double sizeBoost=mod.progress.eventMultiplier(lake.id(),"sizeMultiplier")*decimal(bait,"sizeMultiplier",1);return balance.prepare(lake,species,sizeBoost,java.util.concurrent.ThreadLocalRandom.current());}
 static int waterDepth(net.minecraft.server.world.ServerWorld world,BlockPos surface){int depth=0;var cursor=surface;while(depth<32&&world.getFluidState(cursor).isIn(FluidTags.WATER)){depth++;cursor=cursor.down();}return depth;}
 void spawn(ServerPlayerEntity p,Lake lake,FishingBalance.Prepared fish,BlockPos water,PlayerData profile,String baitId)throws Exception{
  if(new Random().nextDouble()<decimal(mod.rules.get("capture"),"treasureChance",.05)*mod.progress.eventMultiplier(lake.id(),"treasureMultiplier")){treasure(p,lake);return;}
  var bait=mod.rules.definition("baits",baitId);boolean shiny=new Random().nextDouble()<Math.min(1,decimal(mod.rules.get("capture"),"shinyChance",1d/4096)*mod.progress.eventMultiplier(lake.id(),"shinyMultiplier")*decimal(bait,"shinyMultiplier",1));var e=mod.spawnConfigured(p,p.getServerWorld(),water,lake,fish.species(),fish.relative(),shiny);var n=e.entity().getPokemon().getPersistentData();n.putString("zf_rod",profile.selectedRod);n.putString("zf_size_category",fish.category());n.putDouble("zf_difficulty",fish.difficulty());n.putDouble("zf_xp",mod.progress.eventMultiplier(lake.id(),"xpMultiplier")*decimal(bait,"xpMultiplier",1));FishingMod.actionbar(p,"Mire no Pokémon: lance uma Poké Bola ou pressione R para batalhar.");
 }
 static final double BALL_RANGE_SQUARED = 20 * 20;
 public void throwBall(ServerPlayerEntity p,Hand hand)throws Exception{
  if(!mod.sessions.active(p))return;
  if(captures.busyOwner(p.getUuid()))return;
  var encounter=mod.encounters.values().stream().filter(e->e.owner().equals(p.getUuid())).findFirst().orElse(null);
  boolean battle=encounter!=null&&mod.battles.get(encounter)!=null;
  if(battle&&(!mod.battles.canThrow(p,encounter)||p.getWorld()!=encounter.entity().getWorld()||p.squaredDistanceTo(encounter.entity())>BALL_RANGE_SQUARED))return;
  if(battle&&p.getServerWorld().getEntitiesByClass(EmptyPokeBallEntity.class,
     p.getBoundingBox().expand(24),ball->ball.getOwner()==p&&ball.getCommandTags().contains("zf_battle_ball")
       &&ball.getCaptureState()==EmptyPokeBallEntity.CaptureState.NOT).size()>0)return;
  var held=p.getStackInHand(hand);
  if(!(held.getItem() instanceof PokeBallItem poke))throw new IllegalArgumentException("Segure uma Poké Bola importada do seu inventário");
  var custom=held.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();
  String reserve=custom.getString("zf_reserve"),session=mod.sessions.pending.get(p.getUuid()).id();
  if(reserve.isBlank())throw new IllegalStateException("Poké Bola sem reserva de sessão");
  mod.sessionBalls.consume(session,reserve);

  var ball=new EmptyPokeBallEntity(p.getWorld());
  ball.setPokeBall(poke.getPokeBall());
  ball.setOwner(p);
  ball.addCommandTag("zf_projectile");
  ball.addCommandTag("zf_ball:"+Registries.ITEM.getId(held.getItem()));
  if(battle)ball.addCommandTag("zf_battle_ball");
  ball.setPosition(p.getX(),p.getEyeY()-.1,p.getZ());
  if(battle){
   // Let the spawned ball fly to the opponent before starting the recall sequence.
   ball.setNoGravity(true);
   var aim=encounter.entity().getBoundingBox().getCenter().subtract(ball.getPos());
   ball.setVelocity(aim.normalize().multiply(Math.min(2.5,aim.length())));
  }else{
   ball.setVelocity(p,p.getPitch(),p.getYaw(),0,2.2f,1);
  }
  projectiles.add(ball.getUuid());
  if(!p.getWorld().spawnEntity(ball)){
   projectiles.remove(ball.getUuid());
   mod.sessionBalls.refund(session,reserve);
   equip(p);
   throw new IllegalStateException("Lançamento recusado; Poké Bola devolvida");
  }
  equip(p);
 }
 public void hit(EmptyPokeBallEntity ball,net.minecraft.entity.Entity target){captures.start(ball,target);}

 public boolean complete(ServerPlayerEntity p,FishingMod.Encounter encounter)throws Exception{
  var pokemon=encounter.entity().getPokemon();String reference=pokemon.getSpecies().getResourceIdentifier().toString();double natural=pokemon.getForm().getHeight()/10d;double relative=pokemon.getPersistentData().getDouble("zf_relative");if(relative<=0)relative=1;double metres=natural*relative;String storedRarity=pokemon.getPersistentData().getString("zf_rarity");final String rarity=storedRarity.isBlank()?rarity(reference,encounter.lake()):storedRarity;String storedCategory=pokemon.getPersistentData().getString("zf_size_category");final String category=storedCategory.isBlank()?balance.category(reference,relative):storedCategory;BigDecimal value=value(reference,relative,pokemon.getShiny(),rarity);final double rel=relative;
  boolean[] automatic={false};
  boolean captured=mod.store.transaction(c->{var d=mod.data.profile(c,p.getUuid());int capacity=mod.sessions.active(p)?d.capacity:mod.config.settings.storageCapacity;if(!mod.store.capture(encounter.id(),p.getUuid(),capacity,System.currentTimeMillis()))return false;
   var meta=new JsonObject();automatic[0]=d.automaticSellUnlocked&&d.automaticSellEnabled;meta.addProperty("automaticSale",automatic[0]);meta.addProperty("relative",rel);meta.addProperty("rarity",rarity);meta.addProperty("category",category);meta.addProperty("value",value.toPlainString());var active=mod.sessions.pending.get(p.getUuid());String session=active!=null&&active.phase().equals("ACTIVE")?active.id():null;try(var q=c.prepareStatement("INSERT INTO capture_details(id,payload,state,favourite,session_id) VALUES(?,?,'AVAILABLE',0,?)")){q.setString(1,encounter.id().toString());q.setString(2,meta.toString());q.setString(3,session);q.executeUpdate();}
   d.name=p.getGameProfile().getName();d.largest=Math.max(d.largest,metres);d.counters.merge("lake:"+encounter.lake(),1L,Long::sum);d.captures++;if(pokemon.getShiny())d.shinyCaptures++;var dex=d.dex.computeIfAbsent(reference,k->new PlayerData.Dex());dex.caught++;if(pokemon.getShiny())dex.shiny++;dex.smallest=Math.min(dex.smallest,metres);dex.largest=Math.max(dex.largest,metres);d.speciesFound=d.dex.size();
   long xp=(long)(num(mod.rules.get("levels"),"captureXp",25)*(1+d.prestige*decimal(mod.rules.get("prestige"),"xpBonusPerPrestige",.02))*Math.max(1,pokemon.getPersistentData().getDouble("zf_xp")));d.xp+=xp;String rod=pokemon.getPersistentData().getString("zf_rod");if(!d.rods.containsKey(rod))rod=d.selectedRod;d.rods.get(rod).xp+=num(mod.rules.get("levels"),"rodCaptureXp",20);
   mod.progress.event(d,"CAPTURE",reference,category,1,encounter.lake());mod.data.save(c,p.getUuid(),d);mod.progress.capture(c,p.getUuid(),reference,metres,rel,value);mod.data.audit(c,p.getUuid(),"CAPTURE",meta);return true;
  });
  if(captured){
   try{mod.progress.checkRecords(p,reference,metres);}catch(Exception e){mod.fail(e);}
   FishingMod.actionbar(p,FishingStyle.name(reference)+" · "+FishingStyle.formatSize(metres)
    +(automatic[0]?" · Venda pendente":" · Guardado"));
   if(automatic[0])mod.finance.processAutomaticSales(p);
  }
  return captured;
 }
 public String category(double r){return r>=2.1?"Recordista":r>=1.6?"Gigante":r>=1.2?"Grande":r<.9?"Pequeno":"Normal";}
 public String rarity(String species,String lake){var id=Identifier.of(species.contains(":")?species:"cobblemon:"+species);var nativeSpecies=PokemonSpecies.getByIdentifier(id);if(nativeSpecies!=null&&nativeSpecies.getLabels().stream().anyMatch(x->Set.of("legendary","mythical","ultra_beast","paradox").contains(x)))return "legendary";var area=mod.config.lakes.get(lake);if(area!=null){var entry=area.species(id.toString());if(entry!=null)return Set.of("rare","special").contains(entry.rarity())?"rare":"common";}return "common";}
 public BigDecimal value(String species,double relative,boolean shiny,String rarity){return FishingPrice.value(mod.rules.get("prices"),mod.rules.get("species-balance"),species,relative,shiny,rarity);}
 public List<Fish> fish(UUID owner)throws Exception{return mod.store.transaction(c->{var out=new ArrayList<Fish>();try(var q=c.prepareStatement("SELECT captures.*,capture_details.payload,capture_details.state,capture_details.favourite AS fav,capture_details.session_id FROM captures LEFT JOIN capture_details USING(id) WHERE owner=? ORDER BY captured DESC")){q.setString(1,owner.toString());try(var r=q.executeQuery()){while(r.next()){var json=r.getString("payload");var meta=json==null?new JsonObject():JsonParser.parseString(json).getAsJsonObject();String state=r.getString("state");if(state==null)state="AVAILABLE";double rel=decimal(meta,"relative",1);out.add(new Fish(r.getString("id"),r.getString("species"),r.getString("lake"),r.getDouble("metres"),rel,str(meta,"rarity","common"),str(meta,"category",category(rel)),r.getInt("shiny")!=0,new BigDecimal(str(meta,"value",value(r.getString("species"),rel,r.getInt("shiny")!=0,"common").toPlainString())),r.getInt("fav")!=0,state,r.getLong("captured"),r.getString("session_id")));}}}return out;});}
 public void favourite(UUID owner,String id)throws Exception{mod.store.transaction(c->{try(var p=c.prepareStatement("INSERT INTO capture_details(id,payload,state,favourite) SELECT id,'{}','AVAILABLE',1 FROM captures WHERE id=? AND owner=? ON CONFLICT(id) DO UPDATE SET favourite=1-capture_details.favourite WHERE capture_details.state='AVAILABLE'")){p.setString(1,id);p.setString(2,owner.toString());p.executeUpdate();}return null;});}
 public void release(UUID owner,String id)throws Exception{mod.store.transaction(c->{var fish=fish(owner).stream().filter(f->f.id.equals(id)&&f.state.equals("AVAILABLE")&&!f.favourite).findFirst().orElseThrow(()->new IllegalArgumentException("Captura indisponível ou favorita"));try(var p=c.prepareStatement("INSERT INTO capture_details(id,payload,state,favourite,session_id) VALUES(?,'{}','RELEASED',0,NULL) ON CONFLICT(id) DO UPDATE SET state='RELEASED'")){p.setString(1,id);p.executeUpdate();}mod.data.audit(c,owner,"RELEASE",id);return null;});}
 public int forfeitSession(UUID owner,String session)throws Exception{return mod.store.transaction(c->{int changed;try(var q=c.prepareStatement("UPDATE capture_details SET state='FORFEITED' WHERE session_id=? AND state='AVAILABLE' AND COALESCE(json_extract(payload,'$.automaticSale'),0)=0 AND id IN (SELECT id FROM captures WHERE owner=?)")){q.setString(1,session);q.setString(2,owner.toString());changed=q.executeUpdate();}mod.data.audit(c,owner,"SESSION_CATCHES_FORFEITED",Map.of("session",session,"amount",changed));return changed;});}
 public void treasure(ServerPlayerEntity p,Lake lake)throws Exception{var entries=rows(mod.rules.get("treasures/default")).stream().filter(x->!Set.of("bait","ball").contains(str(x,"type",""))).filter(x->num(x,"minimumLevel",1)<=mod.rules.level(uncheckedProfile(p).xp)).filter(x->!x.has("lakes")||x.getAsJsonArray("lakes").isEmpty()||x.getAsJsonArray("lakes").asList().stream().anyMatch(y->y.getAsString().equals(lake.id()))).toList();if(entries.isEmpty())return;double total=entries.stream().mapToDouble(x->decimal(x,"weight",1)).sum(),roll=new Random().nextDouble()*total;JsonObject chosen=entries.getLast();for(var e:entries){roll-=decimal(e,"weight",1);if(roll<0){chosen=e;break;}}final var reward=chosen;mod.data.update(p.getUuid(),d->{String type=str(reward,"type","fragment"),ref=str(reward,"reference","");int amount=num(reward,"amount",1);d.counters.merge(type.equals("fragment")?"fragments":"treasure:"+ref,(long)amount,Long::sum);return null;});FishingMod.tell(p,"Tesouro encontrado: "+str(chosen,"id","")+"! Consulte seus equipamentos e tesouros.");}
 private PlayerData uncheckedProfile(ServerPlayerEntity p){try{return mod.data.profile(p.getUuid());}catch(Exception e){throw new IllegalStateException(e);}}
 public void closeLine(UUID id){var line=lines.remove(id);if(line!=null)line.bobber.discard();}
 public void closeEncounter(UUID id){captures.cancelOwner(id);equipment.close(id);areas.clear(id);closeLine(id);for(var e:List.copyOf(mod.encounters.values()))if(e.owner().equals(id))mod.expire(e);mod.battles.closeOwner(id);}
}
