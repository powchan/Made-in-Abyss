            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    town=dev.deepwell.explore.VillageLives.village(w);
                    require(dev.deepwell.explore.MemoryItem.surface(player.getInventory().getStack(19)),"Missing surface recording");
                    for(int i=-32;i<=32;i+=16)for(int k=-32;k<=32;k+=16)w.getChunk(town.marker().add(i,0,k));
                    require(dev.deepwell.world.UnderMarket.exists(w,town),"No lower street");
                    moveTo(player,town.point(0,1,-23),town.point(0,3,3));
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,w.getServer());
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                });next(130);
            }
            case 6 -> {
                if(!ready)return;
                photo(mc,"01-gate");
                server(mc,player->{
                    moveTo(player,town.point(5,1,-3),town.point(7,1,-2));
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.PAPER));
                    player.playerScreenHandler.sendContentUpdates();
                });next(22);
            }
            case 7 -> {
                if(!ready||!p.getMainHandStack().isOf(net.minecraft.item.Items.PAPER))return;
                use(mc,town.point(7,1,-2));next(12);
            }
            case 8 -> {
                if(!ready||!p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.PLAN))return;
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);next(10);
            }
            case 9 -> {
                if(!(mc.currentScreen instanceof dev.deepwell.client.VillageSheet map))return;
                photo(mc,"02-map");require(map.keyPressed(258,0,0),"No second map page");next(10);
            }
            case 10 -> {
                if(!(mc.currentScreen instanceof dev.deepwell.client.VillageSheet map))return;
                require(map.keyPressed(51,0,0),"No light rack");
                next(9);
            }
            case 11 -> {
                require(mc.currentScreen instanceof dev.deepwell.client.VillageSheet,"No lower sheet");
                photo(mc,"03-market-plan");mc.currentScreen.close();
                server(mc,player->{
                    moveTo(player,town.point(0,1,-6),town.point(0,2,10));
                    player.setStackInHand(Hand.MAIN_HAND,player.getInventory().removeStack(19));
                    player.playerScreenHandler.sendContentUpdates();
                });next(80);
            }
            case 12,36,42 -> {
                if(!ready||!p.getMainHandStack().isOf(phase==12?dev.deepwell.explore.Catalog.RECORDER:phase==36?dev.deepwell.explore.Catalog.FRUIT:net.minecraft.item.Items.WRITTEN_BOOK))return;
                if(actor>0){next(7);return;}
                int role=phase==12?1:phase==36?5:2;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var villagers=w.getEntitiesByClass(dev.deepwell.wild.Resident.class,new net.minecraft.util.math.Box(town.marker()).expand(38),
                        npc->npc.shape()>0&&npc.shape()<=6&&npc.former()==null);
                    if(villagers.size()<6)return;
                    require(villagers.size()==6,"Duplicate artist");
                    var npc=villagers.stream().filter(e->e.shape()==role).findFirst().orElseThrow();
                    if(approach(player,npc))actor=npc.getId();
                });
                wait=8;
            }
            case 13,37,43 -> {
                if(!ready||world.getEntityById(actor)==null)return;
                var npc=world.getEntityById(actor);
                var v=npc.getEyePos().subtract(p.getEyePos());
                if(look++<3){
                    p.setYaw((float)Math.toDegrees(Math.atan2(-v.x,v.z)));
                    p.setPitch((float)-Math.toDegrees(Math.atan2(v.y-.14,Math.hypot(v.x,v.z))));
                    return;
                }
                require(npc instanceof dev.deepwell.wild.Resident person&&person.shape()==(phase==13?1:phase==37?5:2),"Wrong collector");
                if(!inReach(mc))return;
                photo(mc,phase==13?"04-artisan":phase==37?"22-cartographer":"26-binder");
                mc.interactionManager.interactEntity(p,npc,Hand.MAIN_HAND);next(12);
            }
            case 14 -> {
                if(!book(mc))return;
                photo(mc,"05-offer");
                choose(mc,11);next(63);
            }
            case 15 -> {
                require(book(mc)&&p.currentScreenHandler.getSlot(24).getStack().isOf(net.minecraft.item.Items.RED_CONCRETE),"No transfer price");
                photo(mc,"06-transfer");click(mc,220,169,1);next(28);
            }
            case 16 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.RECORDER)==0&&
                    p.getInventory().count(dev.deepwell.explore.Catalog.PEARL)==10,"Failed to exchange surface recording");
                server(mc,player->{
                    var w=player.getServerWorld();
                    var items=dev.deepwell.explore.VillageBook.get(w).shelf(1);
                    require(items.size()==1&&dev.deepwell.explore.MemoryItem.surface(items.get(0)),"No archived surface view");
                    var pos=dev.deepwell.world.UnderMarket.rack(town,1);
                    require(w.getBlockEntity(pos) instanceof dev.deepwell.explore.StandEntity display&&display.house()==1&&
                            display.display().isOf(dev.deepwell.explore.Catalog.RECORDER)&&w.getBlockState(pos).get(net.minecraft.state.property.Properties.LIT),"No light");
                    player.getInventory().setStack(21,player.getInventory().removeStack(0));
                    moveTo(player,town.point(-4,1,-16),town.point(-12,-6,-16));
                });next(25);
            }
            case 17 -> {
                if(!ready)return;
                photo(mc,"07-stairs");server(mc,player->moveTo(player,town.point(-19,-15,-6),town.point(12,-12,-6)));
                next(45);
            }
            case 18 -> {
                if(!ready)return;
                photo(mc,"08-street");server(mc,player->moveTo(player,town.point(-12,-15,-7),town.point(-12,-14,-10)));
                next(40);
            }
            case 19 -> {
                if(!ready)return;
                var pos=dev.deepwell.world.UnderMarket.rack(town,1);
                require(world.getBlockEntity(pos) instanceof dev.deepwell.explore.StandEntity view&&view.house()==1&&
                    view.display().isOf(dev.deepwell.explore.Catalog.RECORDER),"Client projection is stale");
                photo(mc,"09-stand");use(mc,pos);next(18);
            }
            case 20 -> {
                if(!book(mc))return;
                require(dev.deepwell.explore.MemoryItem.surface(p.currentScreenHandler.getSlot(9).getStack()),"Shelf data missing");
                photo(mc,"10-cabinet");choose(mc,9);next(18);
            }
            case 21 -> {
                if(!(mc.currentScreen instanceof dev.deepwell.client.MemoryView))return;
                photo(mc,"11-view");mc.currentScreen.close();
                server(mc,player->moveTo(player,town.point(-6,-15,2),town.point(-13,-12,10)));next(42);
            }
            case 22 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.RECORDER)==0,"Gift escaped");
                photo(mc,"12-court");
                actor=0;look=0;next(10);
            }
            case 23,26,29,32 -> {
                if(!ready)return;
                if(actor>0){next(21);return;}
                int seek=9+(phase-23)/3;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var people=w.getEntitiesByClass(dev.deepwell.wild.Resident.class,new net.minecraft.util.math.Box(town.marker()).expand(38),
                        npc->npc.shape()>=9&&npc.former()==null&&npc.isAlive());
                    require(people.size()==4&&people.stream().map(dev.deepwell.wild.Resident::shape).distinct().count()==4,
                        "Expected four lower residents, found "+people.size());
                    var npc=people.stream().filter(e->e.shape()==seek).findFirst().orElseThrow();
                    if(seek==10)player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.MUSHROOM));
                    if(approach(player,npc))actor=npc.getId();
                });
                wait=3;
            }
            case 24,27,30,33 -> {
                if(!ready||world.getEntityById(actor)==null)return;
                var npc=world.getEntityById(actor);
                var v=npc.getEyePos().subtract(p.getEyePos());
                if(look++<2){
                    p.setYaw((float)Math.toDegrees(Math.atan2(-v.x,v.z)));
                    p.setPitch((float)-Math.toDegrees(Math.atan2(v.y-.31,Math.hypot(v.x,v.z))));
                    return;
                }
                if(!inReach(mc))return;
                photo(mc,""+(13+(phase-24)/3*2)+"-street-actor");
                mc.interactionManager.interactEntity(p,npc,Hand.MAIN_HAND);next(10);
            }
            case 25,28,31,34 -> {
                if(!book(mc))return;
                require(p.currentScreenHandler.getSlot(25).getStack().isOf(net.minecraft.item.Items.MAP),"Missing order board");
                photo(mc,""+(14+(phase-25)/3*2)+"-street-visit");
                if(phase==25)choose(mc,9);
                else if(phase==28)choose(mc,16);
                else if(phase==31)mc.currentScreen.close();
                else choose(mc,10);
                actor=0;look=0;next(15);
            }
            case 35 -> {
                if(!(mc.currentScreen instanceof dev.deepwell.client.MemoryView))return;
                photo(mc,"21-reading");mc.currentScreen.close();
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(dev.deepwell.explore.VillageBook.get(w).kettle()==1,"Failed to add cap");
                    require(player.getInventory().count(dev.deepwell.explore.Catalog.RECORDER)==0,"Borrowed memory");
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.FRUIT));
                    player.playerScreenHandler.sendContentUpdates();
                    moveTo(player,town.point(0,1,-6),town.point(0,2,-13));
                    actor=0;look=0;
                });
                next(18);
            }
            case 38 -> {
                if(!book(mc))return;
                require(p.currentScreenHandler.getSlot(18).getStack().isOf(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.WEATHER_VANE)),"Missing private object");
                photo(mc,"23-barter");choose(mc,18);next(65);
            }
            case 39 -> {
                require(book(mc)&&p.currentScreenHandler.getSlot(24).getStack().isOf(net.minecraft.item.Items.RED_CONCRETE),"No barter price");
                photo(mc,"24-barter-price");click(mc,220,169,1);next(16);
            }
            case 40 -> {
                if(!ready||world.getEntityById(actor)==null)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.WEATHER_VANE))==1&&
                     p.getInventory().count(dev.deepwell.explore.Catalog.PEARL)==10&&p.getInventory().count(dev.deepwell.explore.Catalog.FRUIT)==0,
                    "Barter yielded both rewards or consumed the wrong object");
                if(!inReach(mc))return;
                mc.interactionManager.interactEntity(p,world.getEntityById(actor),Hand.MAIN_HAND);next(15);
            }
            case 41 -> {
                if(!book(mc))return;
                require(p.currentScreenHandler.getSlot(18).getStack().isOf(net.minecraft.item.Items.ITEM_FRAME),"Stall restocked");
                photo(mc,"25-sold");mc.currentScreen.close();
                actor=0;look=0;
                server(mc,player->{
                    var saved=player.getMainHandStack().copy();
                    if(!saved.isEmpty()){
                        require(player.getInventory().getStack(19).isEmpty(),"Fixture storage");
                        player.getInventory().setStack(19,saved);
                    }
                    var diary=new ItemStack(net.minecraft.item.Items.WRITTEN_BOOK);
                    var tag=diary.getOrCreateNbt();
                    tag.putString("title","晚饭");tag.putString("author",player.getName().getString());
                    var pages=new net.minecraft.nbt.NbtList();
                    for(var entry:new String[]{"风停了。\n\n你说今晚轮到你做饭。\n我信了，连锅都没带。","好在楼下还有一锅汤。\n\n我出了两朵水菇，坐在旁边等。\n有人添了第三朵。\n\n我替你留了一碗。"}){
                        pages.add(net.minecraft.nbt.NbtString.of(new com.google.gson.Gson().toJson(java.util.Map.of("text",entry))));
                    }
                    tag.put("pages",pages);
                    player.setStackInHand(Hand.MAIN_HAND,diary);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(15);
            }
            case 44 -> {
                if(!book(mc))return;
                photo(mc,"27-diary");choose(mc,11);next(62);
            }
            case 45 -> {
                require(book(mc)&&p.currentScreenHandler.getSlot(24).getStack().isOf(net.minecraft.item.Items.RED_CONCRETE),"No reader consent");
                photo(mc,"28-permission");click(mc,220,169,1);next(14);
            }
            case 46 -> {
                if(!ready||world.getEntityById(actor)==null)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.PEARL)==17&&
                    p.getInventory().count(net.minecraft.item.Items.WRITTEN_BOOK)==0,"Wrong diary price");
                if(!inReach(mc))return;
                mc.interactionManager.interactEntity(p,world.getEntityById(actor),Hand.MAIN_HAND);
                next(16);
            }
            case 47 -> {
                if(!book(mc))return;
                choose(mc,13);next(15);
            }
            case 48 -> {
                if(!book(mc))return;
                var shelf=p.currentScreenHandler.getSlot(9).getStack();
                require(shelf.isOf(net.minecraft.item.Items.WRITTEN_BOOK)&&shelf.getCount()==1,"Shelf missing");
                var copy=net.minecraft.client.gui.screen.ingame.BookScreen.Contents.create(shelf);
                require(copy.getPageCount()==2&&copy.getPage(1).getString().contains("我替你留了一碗"),"Wrong diary");
                photo(mc,"29-library");choose(mc,9);next(16);
            }
            case 49 -> {
                require(mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.BookScreen,"Cannot read");
                var reader=(net.minecraft.client.gui.screen.ingame.BookScreen)mc.currentScreen;
                require(!reader.handleTextClick(net.minecraft.text.Style.EMPTY)&&reader.getTextStyleAt(reader.width/2,60)==null,
                    "Interactive archive");
                photo(mc,"30-first");require(reader.keyPressed(267,0,0),"No page down");next(16);
            }
            case 50 -> {
                require(mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.BookScreen,"Left reading room");
                photo(mc,"31-second");mc.currentScreen.close();next(12);
            }
            case 51 -> {
                if(!ready)return;
                require(p.getInventory().count(net.minecraft.item.Items.WRITTEN_BOOK)==0,"Took diary");
                server(mc,player->{
                    var collection=dev.deepwell.explore.VillageBook.get(player.getServerWorld()).shelf(2);
                    require(collection.size()==1&&collection.get(0).isOf(net.minecraft.item.Items.WRITTEN_BOOK)
                        &&player.getInventory().count(net.minecraft.item.Items.WRITTEN_BOOK)==0,"Lost diary");
                });
                next(5);
            }
            case 52 -> {
                Deepwell.LOG.info("[PLAYTEST] Bazaar PASS: surface gift, two plans, ten individual residents, shared meal, lit stand, public playback, exclusive barter and two read-only book pages");
                Files.writeString(results.resolve("PASS.txt"),"Village field trip, dinner and public record");
                next(10);
            }
            case 53 -> {stop=true;mc.scheduleStop();}
        }
    }
    private volatile dev.deepwell.world.Landmark town;
    private volatile int actor;
    private int look;
    // A trader can start walking again as soon as the price screen closes.
    // Reacquire the same NPC before clicking. Never extend the player's reach.
    private boolean inReach(MinecraftClient mc){
        var npc=mc.world.getEntityById(actor);
        require(npc instanceof dev.deepwell.wild.Resident,"Stall owner unavailable");
        double d=mc.player.getEyePos().distanceTo(npc.getEyePos());
        if(d<2.9&&mc.player.canSee(npc)){
            Deepwell.LOG.info("[PLAYTEST] reachable collector stage={} eyeDistance={}",phase,d);
            return true;
        }
        int id=actor;
        Deepwell.LOG.info("[PLAYTEST] approach same collector stage={} eyeDistance={}",phase,d);
        server(mc,player->{
            var target=player.getServerWorld().getEntityById(id);
            require(target instanceof dev.deepwell.wild.Resident,"Stall owner left");
            approach(player,target);
        });
        look=0;
        wait=7;
        return false;
    }
    private boolean approach(ServerPlayerEntity player,net.minecraft.entity.Entity npc){
        var w=player.getServerWorld();
        var centre=npc.getBlockPos();
        for(var at:BlockPos.iterateOutwards(centre,4,1,4)){
            double d=Vec3d.ofBottomCenter(at).add(0,1.6,0).squaredDistanceTo(npc.getEyePos());
            if(d<2.25||d>6.25||!dev.deepwell.block.AnchorBlock.safe(w,at)||!dev.deepwell.explore.VillageLives.inside(w,at))continue;
            var ray=new net.minecraft.world.RaycastContext(Vec3d.ofBottomCenter(at).add(0,1.6,0),npc.getEyePos(),
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.NONE,player);
            if(w.raycast(ray).getType()!=net.minecraft.util.hit.HitResult.Type.MISS)continue;
            moveTo(player,at,centre.up());return true;
        }
        return false;
    }
    private void captureDaylight(ServerPlayerEntity player){
        var compass=player.getMainHandStack();
        var w=player.getServerWorld();
        player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.RECORDER));
        player.setSneaking(true);player.setPitch(7);
        player.interactionManager.interactItem(player,w,player.getMainHandStack(),Hand.MAIN_HAND);
        require(dev.deepwell.explore.MemoryItem.surface(player.getMainHandStack()),"No daylight in recorder");
        player.getInventory().setStack(19,player.getMainHandStack());
        player.setStackInHand(Hand.MAIN_HAND,compass);
        player.setSneaking(false);
        player.playerScreenHandler.sendContentUpdates();
    }
