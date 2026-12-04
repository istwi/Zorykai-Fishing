package com.zorykai.fishing;
import com.zorykai.menus.api.ZorykaiMenusAPI;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.screen.ScreenHandler;
import com.google.gson.JsonParser;
/** Calls only the audited public API; never edits another mod's configuration. */
public final class MenuBridge {
 /** ZorykaiMenus uses an immutable server-owned handler, so it is safe inside an isolated fishing session. */
 public static boolean safeScreen(FishingMod mod,ScreenHandler handler){return mod.menuIntegrationReady&&handler!=null&&handler.getClass().getName().equals("com.zorykai.menus.gui.LockedMenu");}
 public static void register(FishingMod mod){
  for(String key:java.util.List.of("level","xp","time","captures","capacity","prestige"))ZorykaiMenusAPI.registerPlaceholder("zorykai_fishing:"+key,(player,argument)->{try{var d=mod.data.profile(player.getUuid());return net.minecraft.text.Text.literal(switch(key){case "level"->Integer.toString(mod.rules.level(d.xp));case "xp"->Long.toString(d.xp);case "time"->"ilimitado";case "captures"->Long.toString(d.captures);case "capacity"->Integer.toString(d.capacity);default->Integer.toString(d.prestige);});}catch(Exception e){mod.fail(e);return net.minecraft.text.Text.literal("indisponível");}});
  ZorykaiMenusAPI.registerCondition("zorykai_fishing:active",(player,json)->mod.sessions!=null&&mod.sessions.active(player));
  ZorykaiMenusAPI.registerCondition("zorykai_fishing:fora_sessao",(player,json)->mod.sessions!=null&&!mod.sessions.protectedPlayer(player));
  ZorykaiMenusAPI.registerAction("zorykai_fishing:entrar","zorykai_fishing.use",context->{try{mod.sessions.enter(context.player());}catch(Exception e){FishingMod.tell(context.player(),e.getMessage());}});
  ZorykaiMenusAPI.registerAction("zorykai_fishing:sair","zorykai_fishing.use",context->{try{mod.sessions.exit(context.player());}catch(Exception e){mod.fail(e);}});
  for(String page:java.util.List.of("areas","perfil","varas","melhorias","dex"))ZorykaiMenusAPI.registerAction("zorykai_fishing:"+page,"zorykai_fishing.use",context->FishingScreens.open(mod,context.player(),page));
  ZorykaiMenusAPI.registerAction("zorykai_fishing:menu","zorykai_fishing.use",context->openServerMenu(mod,context.player()));
  ZorykaiMenusAPI.registerCondition("zorykai_fishing:loja_autorizada",(player,json)->mod.ballShopAccess(player));
  // Old menu files can still load while their shortcuts are being replaced.
  for(String page:java.util.List.of("armazem","pendencia","comprar_bolas","torneios"))
   ZorykaiMenusAPI.registerAction("zorykai_fishing:"+page,"zorykai_fishing.use",context->FishingMod.tell(context.player(),
    page.equals("torneios")?"Os torneios de pesca foram removidos.":"Acesse este serviço pelo NPC de pesca."));
  ZorykaiMenusAPI.beforePurchase(trade->{if(mod.sessions==null||!trade.shopId().equals(GameConfig.str(mod.rules.get("economy-farm"),"pokeballShopId","loja_pokebolas_pesca")))return true;var p=mod.server.getPlayerManager().getPlayer(trade.playerId());if(p==null||!mod.ballShopAccess(p))return false;try{var product=ZorykaiMenusAPI.product(trade.shopId(),trade.productId()).orElseThrow();var json=JsonParser.parseString(product.itemJson()).getAsJsonObject();var item=Registries.ITEM.get(Identifier.of(GameConfig.str(json,"id","minecraft:air")));if(!(item instanceof com.cobblemon.mod.common.item.PokeBallItem))return false;var session=mod.sessions.pending.get(p.getUuid());boolean fits=mod.sessionBalls.canFitPurchase(session.id(),session.snapshot(),new ItemStack(item),trade.quantity());if(!fits)FishingMod.tell(p,"Sem espaço no inventário normal para devolver essa compra ao sair da pesca.");return fits;}catch(Exception e){mod.fail(e);return false;}});
  ZorykaiMenusAPI.afterPurchase(trade->{if(mod.sessions==null||!trade.shopId().equals(GameConfig.str(mod.rules.get("economy-farm"),"pokeballShopId","loja_pokebolas_pesca")))return;var p=mod.server.getPlayerManager().getPlayer(trade.playerId());if(p==null||!mod.sessions.active(p))return;try{var product=ZorykaiMenusAPI.product(trade.shopId(),trade.productId()).orElseThrow();var json=JsonParser.parseString(product.itemJson()).getAsJsonObject();var item=Registries.ITEM.get(Identifier.of(GameConfig.str(json,"id","minecraft:air")));if(!(item instanceof com.cobblemon.mod.common.item.PokeBallItem))throw new IllegalArgumentException("O produto comprado não é uma Poké Bola");int remaining=trade.quantity();for(int i=0;i<36&&remaining>0;i++){var stack=p.getInventory().getStack(i);if(stack.getItem()!=item||!mod.engine.gearType(p,stack).isEmpty())continue;int take=Math.min(stack.getCount(),remaining);stack.decrement(take);remaining-=take;}if(remaining>0)throw new IllegalStateException("Entrega da loja não foi localizada no inventário temporário");var template=new ItemStack(item);try{mod.sessionBalls.addPurchased(mod.sessions.pending.get(p.getUuid()).id(),p.getUuid(),template,trade.quantity());}catch(Exception failure){p.getInventory().insertStack(new ItemStack(item,trade.quantity()));throw failure;}mod.engine.equip(p);((com.zorykai.fishing.mixin.PlayerSaveInvoker)mod.server.getPlayerManager()).fishing$save(p);mod.audit(p.getUuid(),"SESSION_BALL_PURCHASE",java.util.Map.of("transaction",trade.transactionId(),"item",Registries.ITEM.getId(item).toString(),"amount",trade.quantity()));FishingMod.tell(p,"Poké Bolas adicionadas à sua sessão: "+trade.quantity()+". O saldo será devolvido ao sair.");}catch(Exception e){mod.fail(e);FishingMod.tell(p,"Compra concluída, mas a importação precisa de conferência. Não saia; avise a administração.");}});
 }
 public static void openBallShop(FishingMod mod,ServerPlayerEntity p){if(!mod.sessions.active(p)){FishingMod.tell(p,"Entre em /pesca para usar a loja de Poké Bolas da sessão.");return;}String id=GameConfig.str(mod.rules.get("economy-farm"),"pokeballShopId","loja_pokebolas_pesca");if(!ZorykaiMenusAPI.ready()||!ZorykaiMenusAPI.shopExists(id)||!ZorykaiMenusAPI.openShop(p,id))FishingMod.tell(p,"Loja de Poké Bolas indisponível. Confira o JSON "+id+" no Zorykai-menu.");}
 static void openServerMenu(FishingMod mod,ServerPlayerEntity player){
  if(!mod.menuIntegrationReady||!ZorykaiMenusAPI.ready()||!ZorykaiMenusAPI.menuExists("menu")){
   player.closeHandledScreen();
   FishingMod.tell(player,"O menu principal do servidor está indisponível.");
   return;
  }
  if(!ZorykaiMenusAPI.openMenu(player,"menu"))FishingMod.tell(player,"O menu principal do servidor não pôde ser aberto.");
 }
 public static boolean openConfigured(FishingMod mod,ServerPlayerEntity p){
  if(!ZorykaiMenusAPI.ready()||!ZorykaiMenusAPI.menuExists(mod.config.settings.menuId))return false;
  // A configured menu's access denial must not open an alternative UI.
  if(!ZorykaiMenusAPI.openMenu(p,mod.config.settings.menuId))FishingMod.tell(p,"Menu externo solicitado; se não abrir, confira suas permissões.");
  return true;
 }
}
