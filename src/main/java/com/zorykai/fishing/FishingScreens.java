package com.zorykai.fishing;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.*;
import net.minecraft.screen.*;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.component.*;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.ProfileComponent;
import com.mojang.authlib.properties.PropertyMap;
import com.zorykai.fishing.core.Lake;
import com.zorykai.fishing.core.PlayerData;
import java.util.*;
import com.google.gson.*;
import static com.zorykai.fishing.GameConfig.*;

/** Server-owned, immutable screens: every mutation rechecks ownership and persistent state. */
public final class FishingScreens {
 public static boolean isFishing(ScreenHandler h){return h instanceof Menu;}
 public static void open(FishingMod m,ServerPlayerEntity p,String page){open(m,p,page,0);}
 static String configPage(String page){return switch(page){case "perfil"->"profile";case "armazem"->"storage";case "areas"->"areas";case "varas"->"rods";case "iscas"->"baits";case "bolas"->"pokeballs";case "melhorias"->"upgrades";case "tempo"->"time-shop";case "missoes"->"missions";case "conquistas"->"achievements";case "ranking"->"rankings";case "recordes"->"records";case "torneios"->"tournaments";case "museu"->"museum";case "tesouros"->"treasures";case "prestigio"->"prestige";default->page.contains(":")?"storage":page;};}
 static JsonObject settings(FishingMod m,String page){return m.rules.files.getOrDefault("menus/"+(speciesNotebook(page)?"dex":configPage(page)),new JsonObject());}
 public static void open(FishingMod m,ServerPlayerEntity p,String page,int index){
  page=switch(page){case "venda"->"armazem";case "varas"->"melhorias";case "recompensas"->"conquistas";default->page;};
  if(m.store==null)return;
  if((page.equals("armazem")||page.startsWith("armazem:")||page.startsWith("peixe:"))&&!m.vendorAccess(p)){FishingMod.tell(p,"Abra o armazém com o NPC comerciante.");return;}
  final String targetPage=page;
  if(page.equals("main")&&!m.sessions.protectedPlayer(p)&&m.menuIntegrationReady&&MenuBridge.openConfigured(m,p))return;
  int targetIndex=Math.max(0,index);
  if(storagePage(page)&&targetIndex>0){
   try{
    var data=m.data.profile(p.getUuid());
    if(targetIndex>=data.capacity/PlayerData.STORAGE_PAGE_SIZE){
     long count=m.engine.fish(p.getUuid()).stream().filter(fish->fish.state().equals("AVAILABLE")).count();
     targetIndex=Math.min(targetIndex,storagePages(data.capacity,count)-1);
    }
   }catch(Exception e){
    m.fail(e);
    FishingMod.tell(p,"Não foi possível abrir a página do armazém.");
    return;
   }
  }
  final int displayIndex=targetIndex;
  Text title=screenTitle(m,page,displayIndex);
  if(p.currentScreenHandler instanceof Menu current&&current.canRefresh(m,page,title)){
   current.refresh(page,displayIndex);
   return;
  }
  boolean navigatingStorage=p.currentScreenHandler instanceof Menu previous&&storagePage(previous.page);
  var opened=p.openHandledScreen(new SimpleNamedScreenHandlerFactory((sync,inv,user)->new Menu(sync,p,m,targetPage,displayIndex,title,false),title));
  if(storagePage(page)&&opened.isPresent()&&!navigatingStorage)playMenuClick(p);
 }
 static int storagePages(int capacity,long count){
  int size=PlayerData.STORAGE_PAGE_SIZE;
  return Math.max(1,Math.max(capacity/size,(int)((count+size-1)/size)));
 }
 static Text screenTitle(FishingMod m,String page,int index){
  String configured=str(settings(m,page),"title","");
  if(!configured.isBlank()&&!configured.equals("✦ ZORYKAI · "+configPage(page))&&!configured.equals("✦ ZORYKAI · "+page)){
   var title=AreaText.parse(configured);
   return storagePage(page)?title.copy().append(" - "+(index+1)):title;
  }
  if(storagePage(page))return AreaText.parse(FishingStyle.menuHeading("✦ Armazém de Capturas - "+(index+1),0x00c6ff,0x0072ff));
  if(speciesNotebook(page))return AreaText.parse(FishingStyle.menuHeading("✦ Caderno de Espécies",0x00c6ff,0x0072ff));
  return AreaText.parse(FishingStyle.menuHeading("✦ "+(compact(page)?compactTitle(page):FishingStyle.label(page)),0x00c6ff,0x0072ff));
 }
 static String compactTitle(String page){
  if(page.startsWith("peixe:"))return "DETALHES DA CAPTURA";
  return switch(page){
  case "main"->"PESCA";
  case "areas"->"MAPA DOS LAGOS";
  case "perfil"->"DIÁRIO DO PESCADOR";
  case "melhorias"->"OFICINA DE PESCA";
  case "oficina_varas"->"VARAS DE PESCA";
  case "oficina_iscas"->"ISCAS DE PESCA";
  case "oficina_aprimorar"->"APRIMORAR VARA";
  case "oficina_armazem"->"GESTÃO DO ARMAZÉM";
  default->throw new IllegalArgumentException("Tela compacta desconhecida");
 };}
 static boolean compact(String page){return page.startsWith("peixe:")||page.equals("main")||page.equals("areas")||page.equals("perfil")||page.equals("melhorias")||page.startsWith("oficina_");}
 static boolean storagePage(String page){return page.equals("armazem")||page.startsWith("armazem:");}
 static boolean speciesNotebook(String page){return page.equals("dex")||page.startsWith("dex:");}
 static void back(FishingMod mod,ServerPlayerEntity player,String page){
  if(page.equals("main")){MenuBridge.openServerMenu(mod,player);return;}
  String parent=page.startsWith("oficina_")?"melhorias":page.startsWith("peixe:")?"armazem":"main";
  open(mod,player,parent);
 }
 private static List<String> lore(String accent,String click,String... details){
  var lines=new ArrayList<String>();
  Collections.addAll(lines,details);
  if(click!=null){
   lines.add("");
   lines.add("&"+accent+"➜ Clique para "+click);
  }
  return lines;
 }
 private static void playMenuClick(ServerPlayerEntity player){
  player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(),SoundCategory.MASTER,0.25f,1.0f);
 }
 interface Work{void run()throws Exception;}
 static final class Menu extends GenericContainerScreenHandler {
  final ServerPlayerEntity owner;
  final FishingMod m;
  final Text title;
  final Map<Integer,Work> actions=new HashMap<>();
  final boolean confirming;
  String page;
  int index;
  long clicked;

  Menu(int sync,ServerPlayerEntity p,FishingMod mod,String page,int index,Text title,boolean confirming){
   super(confirming?ScreenHandlerType.GENERIC_9X3:compact(page)?ScreenHandlerType.GENERIC_9X5:ScreenHandlerType.GENERIC_9X6,
    sync,p.getInventory(),new SimpleInventory(confirming?27:compact(page)?45:54),confirming?3:compact(page)?5:6);
   owner=p;
   m=mod;
   this.title=title;
   this.confirming=confirming;
   this.page=page;
   this.index=index;
   draw();
  }
  boolean canRefresh(FishingMod mod,String nextPage,Text nextTitle){
   return m==mod&&!confirming&&getCursorStack().isEmpty()
    &&compact(page)==compact(nextPage)&&title.equals(nextTitle);
  }
  void refresh(String nextPage,int nextIndex){
   page=nextPage;
   index=nextIndex;
   getInventory().clear();
   actions.clear();
   draw();
   sendContentUpdates();
  }
  private void draw(){
   var p=owner;
   background();
   if(confirming)return;
   try{render();}catch(Exception e){
    m.fail(e);
    getInventory().clear();
    actions.clear();
    background();
    button(22,Items.BARRIER,"&cMenu indisponível",List.of("&7Volte e tente abrir novamente."),null);
   }
   if(!speciesNotebook(page)&&!storagePage(page))navigation();
   button(compact(page)?28:49,
    new ItemStack(FishingStyle.menuIcon("eject_button")),
    FishingStyle.itemName(storagePage(page)?"✦ FECHAR":page.equals("main")?"✦ VOLTAR AO MENU":page.startsWith("oficina_")?"✦ VOLTAR À OFICINA":page.startsWith("peixe:")?"✦ VOLTAR AO ARMAZÉM":"✦ VOLTAR À PESCA",0xffff55,0xffaa00),
    List.of("&6➜ Clique para "+(storagePage(page)?"fechar":"voltar")),storagePage(page)?p::closeHandledScreen:()->back(m,p,page),true);
  }
  void background(){
   for(int i=0;i<getInventory().size();i++){
    if(speciesNotebook(page)&&i>=9&&i<45&&i%9!=0&&i%9!=8)continue;
    if(storagePage(page)&&i>=9&&i<45&&i%9>0&&i%9<8)continue;
    Item pane;
    if(compact(page)&&!confirming){
     if(i>=9&&i<36&&i%9!=0&&i%9!=8&&i%9!=2)continue;
     pane=Items.GRAY_STAINED_GLASS_PANE;
    }else pane=!confirming&&!speciesNotebook(page)&&!storagePage(page)&&i>=getInventory().size()-9?Items.BLACK_STAINED_GLASS_PANE:Items.GRAY_STAINED_GLASS_PANE;
    var stack=new ItemStack(pane);
    stack.set(DataComponentTypes.CUSTOM_NAME,Text.literal(" "));
    getInventory().setStack(i,stack);
   }
  }
  void navigation(){
    var p=owner;
    var profile=p.getGameProfile();
    boolean hasSkin=profile.getProperties().containsKey("textures");
    var head=new ItemStack(hasSkin?Items.PLAYER_HEAD:Items.NAME_TAG);
    if(hasSkin)head.set(DataComponentTypes.PROFILE,new ProfileComponent(profile));
    button(10,head,FishingStyle.itemName("✦ PERFIL DO PESCADOR",0x00e5ff,0x0072ff),lore("3", page.equals("perfil")?null:"ver seu perfil", "&bConfira seu nível, suas capturas", "&be as espécies já registradas."),page.equals("perfil")?null:()->open(m,p,"perfil"),true);
    if(!hasSkin){
     var lookup=new ProfileComponent(Optional.empty(),Optional.of(p.getUuid()),new PropertyMap());
     var server=p.getServerWorld().getServer();
     lookup.getFuture().thenAccept(resolved->{
      if(!resolved.properties().containsKey("textures"))return;
      server.execute(()->{
       if(confirming||speciesNotebook(page)||!getInventory().getStack(10).isOf(Items.NAME_TAG))return;
       var dressed=getInventory().getStack(10).copyComponentsToNewStack(Items.PLAYER_HEAD,1);
       dressed.set(DataComponentTypes.PROFILE,resolved);
       getInventory().setStack(10,dressed);
       if(p.currentScreenHandler==this)sendContentUpdates();
      });
     });
    }
    boolean active=m.sessions.protectedPlayer(p);
    button(19,new ItemStack(FishingStyle.menuIcon(active?"ancient_roseate_rod":"ancient_verdant_rod")),active?FishingStyle.itemName("✦ SAIR DA PESCA",0xff7777,0xdd4444):FishingStyle.itemName("✦ ENTRAR NA PESCA",0x55ff55,0x45b965),
     active?lore("c", "encerrar a sessão", "&7Venda suas capturas antes de sair.", "&cCapturas não vendidas serão perdidas.", "&7Você recebe de volta as Poké Bolas restantes."):
      lore("a", "começar a pescar", "&7Traga Poké Bolas no inventário.", "&7Você recebe uma vara durante a sessão."),
     ()->{
      if(m.sessions.protectedPlayer(p)){
       m.sessions.exit(p);
       return;
      }
      m.sessions.enter(p);
      open(m,p,"main");
     },true);
  }
  void render()throws Exception{var p=owner;var d=m.data.profile(p.getUuid());
   if(page.equals("main")){
    button(2,FishingStyle.menuIcon("scope_lens"),FishingStyle.itemName("✦ ÁREAS E LICENÇAS",0x55dfff,0x0066ff),lore("3", "consultar as áreas", "&bConsulte os pontos de pesca,", "&bas licenças e as varas exigidas."),()->open(m,p,"areas"));
    button(6,FishingStyle.menuIcon("rocky_helmet"),FishingStyle.itemName("✦ OFICINA DE PESCA",0xffd700,0xff8c00),lore("e", "abrir a oficina", "&6Equipe uma vara, aplique melhorias", "&6e gerencie seu armazém."),()->open(m,p,"melhorias"));
    button(8,FishingStyle.menuIcon("pokedex_white"),FishingStyle.itemName("✦ CADERNO DE ESPÉCIES",0xffffff,0xa5c5e7),lore("b", "abrir o caderno", "&7Veja as espécies que você encontrou", "&7e os recordes das suas capturas."),()->open(m,p,"dex"));
   }else if(page.equals("perfil")){
    button(12,Items.WRITABLE_BOOK,"&6Progresso",
     lore("6",null,"&7Pescador: &f"+p.getGameProfile().getName(),
      "&6Nível: &f"+m.rules.level(d.xp),"&6XP: &f"+d.xp,"&6Prestígio: &f"+d.prestige),null);
    button(13,Items.COD_BUCKET,"&bCapturas",
     lore("b",null,"&bTotal de capturas: &f"+d.captures,
      "&bEspécies registradas: &f"+d.dex.size(),"&dCapturas shiny: &f"+d.shinyCaptures),null);
    button(14,Items.CHEST,"&6Armazém",
     lore("6",null,"&6Capturas vendidas: &f"+d.sales,
      "&6Capacidade: &f"+d.capacity),null);
   }else if(page.startsWith("peixe:")){
    captureDetails(p);
   }else if(storagePage(page)){
    storage(p,d);
   }else if(page.equals("areas")){
    lakeMap(p,d);
   }else if(page.equals("melhorias")){
    button(12,FishingStyle.menuIcon("great_rod"),"Varas de pesca",lore("b","ver as varas","&bCompare as varas disponíveis,","&bcompre uma nova ou troque a equipada."),()->open(m,p,"oficina_varas"));
    button(13,FishingStyle.menuIcon("protective_pads"),FishingStyle.itemName("✦ APRIMORAR VARA",0xb266ff,0x7744cc),lore("d","ver os aprimoramentos","&dMelhore a resistência e a precisão","&dda sua vara equipada."),()->open(m,p,"oficina_aprimorar"));
    button(14,FishingStyle.menuIcon("relic_coin_pouch"),FishingStyle.itemName("✦ GESTÃO DO ARMAZÉM",0xffd700,0xff8c00),lore("6","gerenciar o armazém","&6Amplie o espaço para guardar","&6mais capturas."),()->open(m,p,"oficina_armazem"));
    button(15,Items.NAUTILUS_SHELL,FishingStyle.itemName("✦ ISCAS DE PESCA",0x52decb,0x398cd9),lore("b","abrir as iscas","&7Compre iscas e escolha a ativa.","&bA rápida reduz a espera da fisgada."),()->open(m,p,"oficina_iscas"));
   }else if(page.equals("oficina_iscas")){
    var baits=rows(m.rules.get("baits"));
    for(int n=0;n<baits.size()&&n<7;n++){
     var def=baits.get(n);String id=str(def,"id",""),name=str(def,"name",id);
     boolean infinite=bool(def,"infinite",false);int stock=d.baits.getOrDefault(id,0);boolean selected=id.equals(d.selectedBait);
     int slot=10+n;int selectSlot=19+n;
     button(slot,Items.NAUTILUS_SHELL,(selected?"&a":"&b")+name,lore("b",infinite?null:"comprar",
      infinite?"&aGratuita e ilimitada":"&7Lote: &f"+num(def,"amount",1)+" &8· &7Estoque: &f"+stock,
      infinite?"&7Sem custo":"&bPreço: &f"+FishingStyle.money(decimal(def,"price",0)),
      id.equals("rapida")?"&aFisgada entre 10 e 25 segundos.":"&7Selecione abaixo para usar."),
      infinite?null:()->confirm(m,p,"Comprar "+name,()->m.finance.buy(p,"bait",id)));
     button(selectSlot,selected?Items.LIME_DYE:Items.GRAY_DYE,selected?"&aIsca selecionada":"&7Selecionar "+name,
      lore("b",selected||!infinite&&stock<=0?null:"selecionar",selected?"&aAtiva na próxima pescaria.":infinite||stock>0?"&7Usada na próxima pescaria.":"&7Compre esta isca primeiro."),
      selected||!infinite&&stock<=0?null:()->{m.data.update(p.getUuid(),v->{if(!infinite&&v.baits.getOrDefault(id,0)<=0)throw new IllegalStateException("Isca esgotada");v.selectedBait=id;return null;});open(m,p,page);});
    }
   }else if(page.equals("oficina_varas")){
    var rods=rows(m.rules.get("rods"));
    int start=Math.min(Math.max(0,index),Math.max(0,(rods.size()-1)/3))*3;
    for(int n=start;n<Math.min(rods.size(),start+3);n++){
     var def=rods.get(n);String id=str(def,"id",""),name=str(def,"name",id);
     boolean own=d.rods.containsKey(id),equipped=id.equals(d.selectedRod);
     button(12+n-start,FishingStyle.rodItem(def,id),(equipped?"&a":"&b")+name,lore("3",equipped?null:own?"equipar esta vara":"ver a compra",
      "&bTier &f"+num(def,"tier",1)+" &8· &7Nível &f"+num(def,"minimumLevel",1),
      "&7Resistência &f"+decimal(def,"resistance",1)+"x &8· &7Precisão &f"+decimal(def,"precision",1)+"x",
      equipped?"&aEquipada":own?"&aDisponível no seu perfil":"&bPreço: &f"+FishingStyle.money(decimal(def,"price",0))),
      equipped?null:own?()->{m.data.update(p.getUuid(),v->{v.selectedRod=id;return null;});if(m.sessions.active(p))m.engine.equip(p);open(m,p,page,index);}
      :()->confirm(m,p,"Comprar "+name,()->m.finance.buy(p,"rod",id)));
    }
    if(start>0)button(30,Items.ARROW,"&bVaras anteriores",lore("3","voltar uma página","&bVeja as varas da página anterior."),()->open(m,p,page,index-1));
    if(start+3<rods.size())button(32,Items.ARROW,"&bMais varas",lore("3","avançar uma página","&bVeja outras varas disponíveis."),()->open(m,p,page,index+1));
   }else if(page.equals("oficina_aprimorar")){
    String selectedRod=d.selectedRod;
    for(var def:rows(m.rules.get("upgrades"))){
     String id=str(def,"id","");
     if(!Set.of("resistance","precision").contains(id))continue;
     boolean resistance=id.equals("resistance");
     String name=str(def,"name",id);
     var equipped=d.rods.get(selectedRod);
     if(equipped==null){
      button(13,Items.PAPER,"&7Nenhuma vara equipada",List.of("&7Equipe uma vara na oficina."),null);
      break;
     }
     int level=equipped.upgrades.getOrDefault(id,0),maximum=num(def,"maximumLevel",5);
     String price=FishingStyle.money(decimal(def,"price",0)*(level+1))+" + "+num(def,"xpPrice",250)*(level+1)+" XP";
     button(resistance?12:13,FishingStyle.menuIcon(resistance?"protective_pads":"wide_lens"),FishingStyle.itemName("✦ "+name.toUpperCase(Locale.ROOT),resistance?0xc0a6ff:0x80e8ff,resistance?0x9a72e6:0x59b8de),lore(resistance?"d":"b",level>=maximum?null:"ver o aprimoramento",
      resistance?"&7Reduz a tensão ao recolher.":"&7Aumenta o progresso ao recolher.",
      "&7Nível &f"+level+"/"+maximum+" &8· &7Bônus &f+"+level*10+"%",
      level>=maximum?"&aNível máximo":"&7Próximo nível: &f"+price),
      level>=maximum?null:()->confirm(m,p,"Aprimorar "+name,()->{
       if(!m.data.profile(p.getUuid()).selectedRod.equals(selectedRod))throw new IllegalStateException("A vara equipada mudou. Abra a oficina novamente.");
       m.finance.buy(p,"upgrade",id);
      }));
    }
   }else if(page.equals("oficina_armazem")){
    var storage=m.rules.get("storage");
    int maximum=PlayerData.wholeStoragePages(num(storage,"maximumCapacity",336));
    button(12,FishingStyle.menuIcon("relic_coin_pouch"),FishingStyle.itemName("✦ EXPANDIR ARMAZÉM",0xffd179,0xe6963f),lore("6",d.capacity>=maximum?null:"ver a expansão",
     "&7Libere mais uma página de "+STORAGE_PAGE_SIZE+" espaços.",
     "&6Capacidade: &f"+d.capacity+"/"+maximum,
     d.capacity>=maximum?"&aCapacidade máxima.":"&6Preço: &f"+FishingStyle.money(decimal(storage,"expansionPrice",10000))),
     d.capacity>=maximum?null:()->confirm(m,p,"Comprar página do armazém",()->m.finance.buy(p,"capacity","capacity")));
    var economy=m.rules.get("economy-farm");
    double fee=Math.max(0,Math.min(100,decimal(economy,"automaticSellPenaltyPercent",25)));
    button(13,FishingStyle.menuIcon("relic_coin"),"&6Venda automática",
     lore("6",d.automaticSellUnlocked?null:"ver a compra",
      "&7Vende novas capturas, inclusive as de batalha.",
      "&6Taxa por venda: &f"+FishingStyle.number(fee)+"%",
      d.automaticSellUnlocked?"&aComprada.":"&6Preço: &f"+FishingStyle.money(decimal(economy,"automaticSellUnlockPrice",100000)),
      "&7Ative no Armazém do NPC comerciante."),
     d.automaticSellUnlocked?null:()->confirm(m,p,"Comprar venda automática",()->m.finance.buy(p,"auto-sell","automatic")));
   }else if(page.equals("missoes")){int slot=0;for(var q:m.progress.quests()){if(slot>=36)break;String id=str(q,"id","");var state=m.progress.quest(d,q);button(slot++,Items.WRITABLE_BOOK,"§b"+str(q,"name",id),List.of("&7"+switch(str(q,"period","STORY")){case "DAILY"->"Pedido diário";case "WEEKLY"->"Pedido semanal";default->"Missão de jornada";},"§7Progresso: "+state.progress+"/"+num(q,"target",1),"§7Clique para resgatar se concluída."),()->{m.progress.claimQuest(p,id);open(m,p,page);});}
   }else if(page.equals("conquistas")){int slot=0;for(var q:rows(m.rules.get("achievements"))){String id=str(q,"id","");button(slot++,Items.GOLDEN_APPLE,"§b"+str(q,"name",id),List.of("§7Progresso: "+m.progress.statistic(d,str(q,"stat","captures"))+"/"+num(q,"target",1),"§7Recebida: "+d.achievements.contains(id)),()->{m.progress.claimAchievement(p,id);open(m,p,page);});}
   }else if(speciesNotebook(page)){
    notebook(d);
   }else if(page.equals("museu")){var favourites=m.engine.fish(p.getUuid()).stream().filter(x->x.favourite()&&x.state().equals("AVAILABLE")).toList();int slot=0;for(var f:favourites.stream().limit(24).toList())button(slot++,FishingStyle.pokemon(f.species(),f.shiny()),"&9♥ "+FishingStyle.name(f.species()),fishLore(f),()->open(m,p,"peixe:"+f.id()));for(String achievement:d.achievements.stream().limit(12).toList())button(slot++,Items.GOLD_INGOT,"§bTroféu: "+achievement,List.of("§7Conquista permanente."),null);
   }else if(page.equals("ranking")||page.startsWith("ranking:")){String stat=page.contains(":")?page.substring(8):"captures";var list=m.data.profiles().stream().sorted(Comparator.<Map.Entry<UUID,com.zorykai.fishing.core.PlayerData>>comparingDouble(x->m.progress.statistic(x.getValue(),stat)).reversed().thenComparing(x->x.getKey().toString())).toList();for(int i=0;i<Math.min(num(m.rules.get("rankings"),"displayLimit",20),Math.min(36,list.size()));i++){var row=list.get(i);button(i,Items.GOLD_INGOT,"§b#"+(i+1)+" "+(row.getValue().name==null||row.getValue().name.isBlank()?row.getKey():row.getValue().name),List.of("§7"+metricLabel(stat)+": "+m.progress.statistic(row.getValue(),stat)),null);}int slot=45;for(String metric:List.of("captures","largest","level","species","tournaments")){String target=metric;button(slot==49?++slot:slot++,Items.PAPER,"§b"+metricLabel(metric),lore("3","ver a classificação","&bClassifique os pescadores por "+metricLabel(metric).toLowerCase(Locale.ROOT)+"."),()->open(m,p,"ranking:"+target));}
   }else if(page.equals("recordes")){var records=m.data.global("records").entrySet().stream().sorted(Comparator.<Map.Entry<String,JsonElement>>comparingDouble(x->decimal(x.getValue().getAsJsonObject(),"metres",0)).reversed()).toList();int start=pageStart(records.size());for(int i=start;i<Math.min(records.size(),start+36);i++){var row=records.get(i);button(i-start,Items.GOLD_INGOT,"§b"+row.getKey(),List.of("§7Pescador: "+str(row.getValue().getAsJsonObject(),"name",""),"§7Tamanho: "+FishingStyle.formatSize(decimal(row.getValue().getAsJsonObject(),"metres",0))),null);}arrows(records.size());
   }else if(page.equals("premios")){var runs=new ArrayList<JsonObject>();for(var def:rows(m.rules.get("tournaments/example"))){var state=m.data.global("tournament:"+str(def,"id",""));if(str(state,"state","").equals("FINISHED"))runs.add(state);}for(var entry:m.data.global("tournament-history").entrySet())runs.add(entry.getValue().getAsJsonObject());var relevant=runs.stream().filter(x->x.has("ranking")&&x.getAsJsonArray("ranking").asList().stream().anyMatch(y->str(y.getAsJsonObject(),"player","").equals(p.getUuidAsString()))).toList();int start=pageStart(relevant.size());for(int i=start;i<Math.min(relevant.size(),start+36);i++){var run=relevant.get(i);String id=str(run,"definition",""),runId=str(run,"run","");button(i-start,Items.GOLD_INGOT,"§b"+id,List.of("§7Edição: "+runId,"§7Recebido: "+d.counters.containsKey("reward:tournament:"+runId)),()->{m.progress.claimTournament(p,id,runId);open(m,p,page);});}arrows(relevant.size());
   }else if(page.equals("eventos")){var events=m.data.global("events");int slot=0;for(var def:rows(m.rules.get("events/example"))){String id=str(def,"id","");long ends=events.has(id)?events.getAsJsonObject(id).get("ends").getAsLong():0;button(slot++,Items.CLOCK,"§b"+str(def,"name",id),List.of("§7Estado: "+(ends>System.currentTimeMillis()?"ativo":"inativo"),"§7Restam: "+Math.max(0,(ends-System.currentTimeMillis())/1000)+" segundos","§7Lagos: "+(def.has("lakes")?def.get("lakes"):"todos")),null);}
   }else if(page.equals("prestigio")){button(22,Items.NETHER_STAR,"§bPrestígio "+d.prestige,List.of("§7Requer nível máximo.","§7Mantém varas, capturas e progresso permanente.","§7Clique para confirmar."),()->confirm(m,p,"Avançar prestígio",()->m.progress.prestige(p)));
   }else if(page.equals("tesouros")){int slot=0;for(var e:d.counters.entrySet())if(e.getKey().equals("fragments")||e.getKey().startsWith("treasure:"))button(slot++,Items.DIAMOND,"§b"+e.getKey(),List.of("§7Quantidade: "+e.getValue(),"§7Clique para retirar após sair da pesca."),()->{m.delivery.claim(p,e.getKey());open(m,p,page);});
    for(String reserve:m.delivery.reserves(p.getUuid()))button(slot++,Items.CHEST,"§bItens preservados",List.of("§7"+reserve,"§7Retire fora da pesca."),()->{m.delivery.claim(p,reserve);open(m,p,page);});
   }else if(page.equals("pendencia")){var tx=m.finance.pending(p.getUuid());button(22,Items.PAPER,"§bTransação",tx==null?List.of("§7Nenhuma pendência."):List.of("§7"+tx.id(),"§7"+tx.stage(),"§7$"+tx.amount(),"§7Clique para tentar concluir aplicação confirmada."),()->{m.finance.recover(p.getUuid());open(m,p,page);});
   }else throw new IllegalArgumentException("Menu inexistente");
  }
  static final int STORAGE_PAGE_SIZE=PlayerData.STORAGE_PAGE_SIZE;
  static int captureSlot(int offset){return 10+(offset/7)*9+offset%7;}

  void storage(ServerPlayerEntity player,PlayerData data)throws Exception{
   var stored=m.engine.fish(player.getUuid()).stream()
    .filter(fish->fish.state().equals("AVAILABLE"))
    .sorted(Comparator.comparingLong(GameEngine.Fish::captured).reversed()).toList();
   int pages=storagePages(data.capacity,stored.size());
   int current=Math.min(Math.max(0,index),pages-1),start=current*STORAGE_PAGE_SIZE;
   var visible=stored.subList(Math.min(start,stored.size()),Math.min(stored.size(),start+STORAGE_PAGE_SIZE));
   for(int i=0;i<visible.size();i++){
    var fish=visible.get(i);
    button(captureSlot(i),FishingStyle.pokemon(fish.species(),fish.shiny()),
     (fish.shiny()?"&d":"&b")+FishingStyle.name(fish.species())+(fish.shiny()?" ★":"")+(fish.favourite()?" ♥":""),
     fishLore(fish),()->open(m,player,"peixe:"+fish.id()));
   }
   long saleLimit=Math.max(0,num(m.rules.get("storage"),"maximumBatchSale",100));
   var saleIds=visible.stream().filter(fish->!fish.favourite()).limit(saleLimit).map(GameEngine.Fish::id).toList();
   boolean canSell=m.vendorAccess(player)&&!saleIds.isEmpty();
   button(48,Items.GOLD_INGOT,"&6Vender capturas da página",
    lore("6",canSell?"revisar a venda":null,
     "&6Capturas neste lote: &f"+saleIds.size(),"&7Favoritos ficam protegidos."),
    canSell?()->confirm(m,player,"Vender "+saleIds.size()+" capturas",()->{
     m.finance.sell(player,saleIds);
     open(m,player,page,current);
    }):null);
   String toggle=data.automaticSellEnabled?"Desativar venda automática":"Ativar venda automática";
   button(50,FishingStyle.menuIcon("relic_coin"),"&6"+(data.automaticSellUnlocked?toggle:"Venda automática"),
    lore("6",data.automaticSellUnlocked?toggle.toLowerCase(Locale.ROOT):null,
     data.automaticSellUnlocked?(data.automaticSellEnabled?"&aAtiva":"&eDesativada"):
      "&7Compre na Oficina → Gestão do Armazém."),
    data.automaticSellUnlocked?()->{
     if(!m.vendorAccess(player))throw new IllegalStateException("Abra o armazém com o NPC comerciante.");
     m.data.update(player.getUuid(),v->{
      if(!v.automaticSellUnlocked)throw new IllegalStateException("Compre a venda automática na Oficina.");
      v.automaticSellEnabled=!v.automaticSellEnabled;
      return null;
     });
     open(m,player,page,current);
    }:null);
   if(current>0)button(45,Items.ARROW,"&bPágina anterior",lore("b","voltar uma página","&7Veja as capturas anteriores."),()->open(m,player,page,current-1));
   if(current+1<pages)button(53,Items.ARROW,"&bPróxima página",lore("b","avançar uma página","&7Veja mais capturas."),()->open(m,player,page,current+1));
  }

  void captureDetails(ServerPlayerEntity player)throws Exception{
   String id=page.substring(6);
   var fish=m.engine.fish(player.getUuid()).stream()
    .filter(entry->entry.id().equals(id)&&entry.state().equals("AVAILABLE")).findFirst().orElse(null);
   if(fish==null){
    button(13,Items.PAPER,"&7Captura indisponível",
     lore("b",null,"&7Volte ao armazém para atualizar a lista."),null);
    return;
   }
   button(13,FishingStyle.pokemon(fish.species(),fish.shiny()),(fish.shiny()?"&d":"&b")+FishingStyle.name(fish.species()),fishLore(fish),null);
   boolean canSell=m.vendorAccess(player)&&!fish.favourite();
   button(21,Items.GOLD_INGOT,"&6Vender captura",
    lore("6",canSell?"revisar a venda":null,"&6Valor: &#33DD77"+FishingStyle.money(fish.value()),
     fish.favourite()?"&7Remova a proteção para vender.":"&7A venda é feita pelo comerciante."),
    canSell?()->confirm(m,player,"Vender captura",()->{m.finance.sell(player,List.of(id));open(m,player,"armazem");}):null);
   button(22,Items.NETHER_STAR,fish.favourite()?"&eRemover proteção":"&eFavoritar captura",
    lore("e",fish.favourite()?"remover a proteção":"proteger a captura",
     "&7A proteção impede venda e soltura."),
    ()->{m.engine.favourite(player.getUuid(),id);open(m,player,page);});
   button(23,Items.BARRIER,"&cSoltar captura",
    lore("c",fish.favourite()?null:"revisar a soltura",
     fish.favourite()?"&7Remova a proteção para soltar.":"&7A soltura é definitiva."),
    fish.favourite()?null:()->confirm(m,player,"Soltar captura",()->{m.engine.release(player.getUuid(),id);open(m,player,"armazem");}));
  }

  void notebook(PlayerData data){
   String search=page.contains(":")?page.substring(4).toLowerCase(Locale.ROOT):"";
   boolean shiny=search.equals("shiny");
   var species=data.dex.entrySet().stream()
    .filter(entry->shiny?entry.getValue().shiny>0:entry.getKey().contains(search))
    .sorted(Map.Entry.comparingByKey()).toList();
   int pageSize=28;
   int current=Math.min(Math.max(0,index),Math.max(0,(species.size()-1)/pageSize));
   int start=current*pageSize;
   for(int i=start;i<Math.min(species.size(),start+pageSize);i++){
    var entry=species.get(i);
    var record=entry.getValue();
    int offset=i-start;
    int slot=10+(offset/7)*9+offset%7;
    var details=new ArrayList<>(List.of(
     "&7Encontrados: &f"+record.seen,
     "&7Capturados: &f"+record.caught,
     "&7Shiny: &f"+record.shiny));
    if(record.caught>0){
     details.add("&7Menor: &f"+FishingStyle.formatSize(record.smallest));
     details.add("&7Maior: &f"+FishingStyle.formatSize(record.largest));
    }
    button(slot,FishingStyle.pokemon(entry.getKey(),record.shiny>0),
     (record.shiny>0?"&d":"&b")+FishingStyle.name(entry.getKey()),details,null);
   }
   if(current>0)button(45,Items.ARROW,"&b← Página anterior",List.of(),()->open(m,owner,page,current-1));
   if(start+pageSize<species.size())button(53,Items.ARROW,"&bPróxima página →",List.of(),()->open(m,owner,page,current+1));
   button(48,Items.CLOCK,"&bFiltrar shiny",List.of(
    "&7Filtro: &f"+(shiny?"Somente shiny":search.isBlank()?"Todas as espécies":search),
    shiny?"&eClique para mostrar todas.":"&eClique para mostrar só as shiny."),
    ()->open(m,owner,shiny?"dex":"dex:shiny"));
   button(50,Items.HOPPER,"&cLimpar filtros",List.of("&7Remove a busca e o filtro atual."),
    search.isBlank()?null:()->open(m,owner,"dex"));
  }
  void lakeMap(ServerPlayerEntity player,PlayerData data){
   var lakes=m.config.lakes.values().stream()
    .sorted(Comparator.comparingInt(Lake::tier).thenComparing(Lake::name)).toList();
   int pageSize=10;
   int current=Math.min(Math.max(0,index),Math.max(0,(lakes.size()-1)/pageSize));
   int start=current*pageSize;
   var licenses=m.rules.get("area-licenses").getAsJsonArray("tiers");
   for(int i=start;i<Math.min(lakes.size(),start+pageSize);i++){
    var lake=lakes.get(i);
    int offset=i-start;
    int slot=12+(offset/5)*9+offset%5;
    boolean blocked=data.blockedAreas.contains(lake.id());
    boolean allowed=m.engine.allowed(player,lake,data),compatible=m.engine.rodAllowed(lake,data);
    boolean buyLicense=!allowed&&!blocked&&lake.tier()>1&&licenses!=null&&lake.tier()<=licenses.size();
    var lines=new ArrayList<>(List.of("&bTier: &f"+lake.tier(),
     "&bVara equipada: "+(compatible?"&aCompatível":"&cIncompatível"),
     blocked?"&cÁrea bloqueada.":allowed?"&aAcesso liberado.":buyLicense?"&6Licença necessária.":"&7Licença indisponível."));
    if(buyLicense){
     var tier=licenses.get(lake.tier()-1).getAsJsonObject();
     lines.add("&6Preço: &f"+FishingStyle.money(decimal(tier,"money",0))+" + "+num(tier,"xp",0)+" XP");
    }
    button(slot,blocked?Items.BARRIER:allowed?Items.MAP:Items.TRIPWIRE_HOOK,
     (blocked?"&c":allowed?"&b":"&6")+lake.name(),
     lore("3",buyLicense?"ver a licença":null,lines.toArray(String[]::new)),
     buyLicense?()->confirm(m,player,"Comprar licença de "+lake.name(),()->{
      m.finance.buy(player,"license",lake.id());
      open(m,player,page,current);
     }):null);
   }
   if(lakes.isEmpty())button(12,Items.MAP,"&bNenhum lago cadastrado",
    lore("3",null,"&7Os lagos disponíveis aparecem aqui."),null);
   if(current>0)button(30,Items.ARROW,"&bPágina anterior",
    lore("3","voltar uma página","&7Veja os lagos anteriores."),()->open(m,player,page,current-1));
   if(start+pageSize<lakes.size())button(34,Items.ARROW,"&bPróxima página",
    lore("3","avançar uma página","&7Veja mais pontos de pesca."),()->open(m,player,page,current+1));
  }
  String metricLabel(String metric){return switch(metric){
   case "captures"->"Capturas";
   case "largest"->"Maior captura";
   case "level"->"Nível";
   case "species"->"Espécies";
   case "tournaments"->"Torneios";
   default->metric;
  };}
  int pageStart(int size){return Math.min(Math.max(0,index),Math.max(0,(size-1)/36))*36;}
  void arrows(int size){if(index>0)button(51,Items.ARROW,"§bAnterior",lore("3","voltar uma página","&bConsulte os registros da página anterior."),()->open(m,owner,page,index-1));if((index+1)*36<size)button(53,Items.ARROW,"§bPróxima",lore("3","avançar uma página","&bConsulte mais registros."),()->open(m,owner,page,index+1));}
  List<String> fishLore(GameEngine.Fish fish){
   var lake=m.config.lakes.get(fish.lake());
   String rarity=switch(fish.rarity()){
    case "legendary"->"Lendário";
    case "rare"->"Raro";
    case "uncommon"->"Incomum";
    case "special"->"Especial";
    default->"Comum";
   };
   String size=FishingStyle.formatSize(fish.metres());
   String date=java.time.Instant.ofEpochMilli(fish.captured())
    .atZone(java.time.ZoneId.of("America/Sao_Paulo"))
    .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
   var details=new ArrayList<>(List.of(
    "&7Local: &f"+(lake==null?fish.lake():lake.name()),"",
    "&7Tamanho: &b"+size,
    "&7Categoria: &f"+fish.size(),
    "&7Raridade: &f"+rarity));
   if(fish.shiny())details.add("&d★ Shiny");
   if(fish.favourite())details.add("&e♥ Favorito protegido");
   details.add("");
   details.add("&7Valor de venda: &#33DD77"+FishingStyle.money(fish.value()));
   details.add("&7Capturado em: &f"+date);
   if(!page.startsWith("peixe:")){
    details.add("");
    details.add("&eClique para ver a captura.");
   }
   return details;
  }
  String actionHint(String page){
   if(page.startsWith("armazem")||page.equals("museu"))return "ver os detalhes";
   if(page.startsWith("peixe:"))return "revisar a ação";
   return switch(page){
    case "areas"->"ver a compra da licença";
    case "conquistas","premios"->"resgatar a recompensa";
    case "tesouros"->"retirar os itens";
    case "pendencia"->"consultar a transação";
    default->null;
   };
  }
  boolean reservedSlot(int slot){
   return slot==(compact(page)?28:49)||!speciesNotebook(page)&&!storagePage(page)&&(slot==10||slot==19);
  }
  void button(int slot,Item item,String name,List<String> lore,Work action){button(slot,new ItemStack(item),name,lore,action);}
  void button(int slot,ItemStack icon,String name,List<String> lore,Work action){button(slot,icon,name,lore,action,false);}
  void button(int slot,ItemStack icon,String name,List<String> lore,Work action,boolean fixed){
   var cfg=settings(m,page);var stack=icon.copy();int original=slot;if(!fixed&&!confirming){if(page.equals("main"))slot=FishingStyle.mainSlot(slot);else if(!speciesNotebook(page)&&!storagePage(page)&&!compact(page)&&slot==10)slot=36;else if(!speciesNotebook(page)&&!storagePage(page)&&!compact(page)&&slot==19)slot=37;}int defaultSlot=slot;boolean customLore=false,customName=false;if(!fixed&&!confirming&&cfg.has("buttons")&&cfg.getAsJsonObject("buttons").has(Integer.toString(original))){var override=cfg.getAsJsonObject("buttons").getAsJsonObject(Integer.toString(original));if(!bool(override,"enabled",true))return;slot=num(override,"slot",slot);customName=override.has("name");name=str(override,"name",name);if(override.has("item"))stack=new ItemStack(net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.of(str(override,"item","minecraft:paper"))));if(override.has("lore")){customLore=true;lore=override.getAsJsonArray("lore").asList().stream().map(JsonElement::getAsString).toList();}}if(!fixed&&!confirming){
    if(reservedSlot(slot))slot=defaultSlot;
    if(reservedSlot(slot))return;
   }
   if(slot<0||slot>=getInventory().size())return;
   if(!confirming&&!speciesNotebook(page)&&!customLore&&!lore.isEmpty()&&!(lore.size()>1&&lore.get(1).isEmpty())){
    var lines=new ArrayList<String>();
    for(String line:lore){
     line=line.replace(": true",": Sim").replace(": false",": Não");
     int colon=line.indexOf(':');
     if(colon>=0&&!line.substring(colon+1).strip().matches("^[&§].*"))line=line.substring(0,colon+1)+" &f"+line.substring(colon+1).strip();
     lines.add(line.stripLeading());
    }
    String hint=action!=null&&lines.stream().noneMatch(line->line.toLowerCase(Locale.ROOT).contains("clique"))?actionHint(page):null;
    lore=lore("3",hint,lines.toArray(String[]::new));
   }
   if(!speciesNotebook(page)&&!customName&&!name.contains("✦")&&!name.isBlank()){
    int[] colors=switch(name.substring(0,Math.min(2,name.length())).replace('§','&')){
     case "&a"->new int[]{0x55ff55,0x00aa00};
     case "&c"->new int[]{0xff7777,0xaa0000};
     case "&6","&e"->new int[]{0xffda79,0xffa040};
     case "&d","&5"->new int[]{0xe3afff,0xb278ee};
     case "&f","&7"->new int[]{0xffffff,0xbcc7d8};
     default->new int[]{0x55dfff,0x0072ff};
    };
    name=FishingStyle.itemName("✦ "+name.replaceFirst("^[&§][a-f0-9]","").toUpperCase(Locale.ROOT),colors[0],colors[1]);
   }
   stack.set(DataComponentTypes.CUSTOM_NAME,AreaText.parse(name.replaceAll("(?i)[&§]l","")).copy().setStyle(net.minecraft.text.Style.EMPTY.withItalic(false).withBold(true)));
   stack.set(DataComponentTypes.LORE,new LoreComponent(lore.stream().map(x->(Text)AreaText.parse(x.replaceAll("(?i)[&§]l","")).copy().setStyle(net.minecraft.text.Style.EMPTY.withItalic(false).withBold(false))).toList()));
   getInventory().setStack(slot,stack);if(action==null)actions.remove(slot);else actions.put(slot,action);
  }
  @Override public boolean canUse(PlayerEntity p){return p==owner;}
  @Override public ItemStack quickMove(PlayerEntity p,int slot){return ItemStack.EMPTY;}
  @Override public boolean canInsertIntoSlot(ItemStack stack,net.minecraft.screen.slot.Slot slot){return false;}
  @Override public void onSlotClick(int slot,int button,SlotActionType type,PlayerEntity p){
   if(p!=owner||p.currentScreenHandler!=this||type!=SlotActionType.PICKUP||button!=0||System.currentTimeMillis()-clicked<250)return;
   var action=actions.get(slot);
   if(action==null)return;
   clicked=System.currentTimeMillis();
   playMenuClick(owner);
   try{action.run();}catch(Exception e){FishingMod.tell(owner,e.getMessage());m.log(e);}
  }
 }
 static void confirm(FishingMod m,ServerPlayerEntity player,String label,Work work){
  var parent=player.currentScreenHandler instanceof Menu current?current:null;
  Work returnToParent=()->open(m,player,parent==null?"main":parent.page,parent==null?0:parent.index);
  Text title=AreaText.parse(FishingStyle.menuHeading("✦ CONFIRMAR",0x00c6ff,0x0072ff));
  player.openHandledScreen(new SimpleNamedScreenHandlerFactory((sync,inv,user)->{
   var menu=new Menu(sync,player,m,"main",0,title,true);
   menu.button(12,Items.LIME_DYE,"&aConfirmar",
    List.of("&7"+label),()->{
     work.run();
     if(player.currentScreenHandler==menu)returnToParent.run();
    });
   menu.button(14,Items.RED_DYE,"&cCancelar",
    List.of("&7Volta à tela anterior."),returnToParent);
   return menu;
  },title));
 }
}
