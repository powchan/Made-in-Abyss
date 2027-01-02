            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var s=dev.deepwell.explore.VillageLives.village(w);villageSite=s;
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    player.getInventory().clear();
                    for(int i=-24;i<=24;i+=12)for(int z=-24;z<=24;z+=12)w.getChunk(s.marker().add(i,0,z));
                    moveTo(player,s.point(0,1,-8),s.point(6,3,-18));
                    outfit(player,1);
                });
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);
                mc.options.hudHidden=true;mc.options.getFov().setValue(49);next(110);
            }
            case 6,7,8,9,10,11 -> {
                if(!ready||!p.getBlockPos().equals(villageSite.point(0,1,-8)))return;
                int shape=phase-5;var effect=p.getStatusEffect(dev.deepwell.explore.Catalog.PLEDGE);
                if(effect==null||effect.getAmplifier()!=2*shape)return;
                photo(mc,"0"+shape+"-wish");
                server(mc,player->outfit(player,shape+1));
                next(43);
            }
            case 12 -> {
                if(!ready||p.hasStatusEffect(dev.deepwell.explore.Catalog.PLEDGE))return;
                mc.options.hudHidden=false;mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                mc.options.getFov().setValue(66);
                server(mc,player->station(player,false));next(110);
            }
            case 13,16 -> {
                if(!ready)return;
                int n=phase==13?7:8;
                var target=world.getEntitiesByClass(dev.deepwell.wild.Resident.class,p.getBoundingBox().expand(9),
                    mob->mob.shape()==n&&mob.isAlive());
                if(target.isEmpty())return;
                require(target.size()==1,"Duplicate host");
                var e=target.get(0);var d=e.getEyePos().subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
                p.setPitch((float)-Math.toDegrees(Math.atan2(d.y-.24,Math.hypot(d.x,d.z))));
                if(aim++<26)return;
                photo(mc,"0"+n+"-host");aim=0;
                mc.interactionManager.interactEntity(p,e,Hand.MAIN_HAND);next(12);
            }
            case 14 -> {
                if(!book(mc))return;
                photo(mc,"07-training");choose(mc,19);next(42);
            }
            case 15 -> {
                if(!ready)return;
                photo(mc,"07-practice");
                var target=world.getEntitiesByClass(dev.deepwell.wild.Resident.class,p.getBoundingBox().expand(9),
                    mob->mob.shape()==7&&mob.isAlive()).get(0);
                mc.interactionManager.interactEntity(p,target,Hand.MAIN_HAND);
                server(mc,player->station(player,true));next(130);
            }
            case 17 -> {
                if(!book(mc))return;
                require(p.currentScreenHandler.getSlot(26).getStack().isOf(net.minecraft.item.Items.GLASS),"No observation decks");
                photo(mc,"08-hall");mc.currentScreen.close();
                server(mc,player->glass(player,-1));next(42);
            }
            case 18,19 -> {
                if(!ready||!p.getMainHandStack().isOf(net.minecraft.item.Items.PAPER))return;
                mc.options.sneakKey.setPressed(true);
                if(++aim<121)return;
                photo(mc,phase==18?"09-window":"10-window");aim=0;
                mc.options.sneakKey.setPressed(false);
                boolean left=phase==18;
                server(mc,player->{
                    int bits=dev.deepwell.explore.VillageBook.of(player).lessons();
                    require((bits&96)==(left?32:96),"Missing notes "+bits);
                    if(left)glass(player,1);
                    else station(player,true);
                });
                next(38);
            }
            case 20 -> {
                if(!ready)return;
                var list=world.getEntitiesByClass(dev.deepwell.wild.Resident.class,p.getBoundingBox().expand(8),
                    mob->mob.shape()==8&&mob.isAlive());
                if(list.isEmpty())return;
                mc.interactionManager.interactEntity(p,list.get(0),Hand.MAIN_HAND);next(18);
            }
            case 21 -> {
                if(!book(mc))return;
                photo(mc,"11-comparison");
                choose(mc,18);next(55);
            }
            case 22 -> {
                require(book(mc),"Lost comparison");
                photo(mc,"12-price");click(mc,220,169,1);next(35);
            }
            case 23 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();var ledger=dev.deepwell.explore.VillageBook.get(w);
                    require(dev.deepwell.explore.VillageBook.of(player).research()==3
                        &&player.getInventory().count(dev.deepwell.explore.Catalog.RECORDER)==0,"Wrong choice");
                    require(ledger.archive().size()==6,"Lost any of six visual fixtures");
                    moveTo(player,villageSite.point(-5,-15,-6),villageSite.point(9,-13,-6));
                    var scissors=new ItemStack(net.minecraft.item.Items.SHEARS);scissors.setDamage(scissors.getMaxDamage()-16);
                    player.setStackInHand(Hand.MAIN_HAND,scissors);
                    player.playerScreenHandler.sendContentUpdates();
                });next(100);
            }
            case 24 -> {
                if(!ready)return;
                if(artist>0){next(8);return;}
                server(mc,player->{
                    var w=player.getServerWorld();
                    dev.deepwell.wild.Town.visit(player);
                    var found=w.getEntitiesByClass(dev.deepwell.wild.Resident.class,new net.minecraft.util.math.Box(villageSite.marker()).expand(37),
                        mob->mob.isAlive()&&mob.shape()==11);
                    if(found.isEmpty())return;
                    var e=found.get(0);var v=e.getBlockPos();
                    for(var q:BlockPos.iterateOutwards(v,4,0,4)){
                        double d=q.getSquaredDistance(v);
                        if(d<7||d>12||!dev.deepwell.block.AnchorBlock.safe(w,q))continue;
                        var ray=new net.minecraft.world.RaycastContext(Vec3d.ofBottomCenter(q).add(0,1.6,0),e.getEyePos(),
                            net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.NONE,player);
                        if(w.raycast(ray).getType()!=net.minecraft.util.hit.HitResult.Type.MISS)continue;
                        moveTo(player,q,v.up());artist=e.getId();break;
                    }
                });
                wait=5;
            }
            case 25 -> {
                if(!ready||world.getEntityById(artist)==null)return;
                var e=world.getEntityById(artist);
                var d=e.getEyePos().subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
                p.setPitch((float)-Math.toDegrees(Math.atan2(d.y-.31,Math.hypot(d.x,d.z))));
                if(++aim<16)return;
                if(d.length()>4.65){phase--;wait=8;artist=0;aim=0;return;}
                photo(mc,"13-tailor");
                mc.interactionManager.interactEntity(p,e,Hand.MAIN_HAND);next(14);
            }
            case 26 -> {
                if(!book(mc))return;
                photo(mc,"14-lend");choose(mc,20);next(54);
            }
            case 27 -> {
                require(book(mc),"No loan choice");
                photo(mc,"15-wear");click(mc,220,169,1);next(19);
            }
            case 28 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.SILK)==1&&
                    p.getMainHandStack().getDamage()==p.getMainHandStack().getMaxDamage()-10,"Loan failed");
                photo(mc,"16-bound");
                server(mc,player->{
                    var w=player.getServerWorld();
                    var due=dev.deepwell.explore.Reparation.get(w);
                    require(due.purse()==4&&due.credit(player.getUuid())==2,"No restitution");
                    player.getInventory().setStack(23,player.getInventory().removeStack(0));
                    moveTo(player,villageSite.point(8,-9,11),villageSite.point(8,-9,9));
                });next(36);
            }
            case 29 -> {
                if(!ready||!p.getMainHandStack().isEmpty())return;
                use(mc,villageSite.point(8,-9,9));next(20);
            }
            case 30 -> {
                if(!book(mc))return;
                photo(mc,"17-repay");choose(mc,8);next(42);
            }
            case 31 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.PEARL)==2,"No collected pearls");
                server(mc,player->{
                    moveTo(player,villageSite.point(-14,-15,9),villageSite.point(-14,-14,11));
                    if(!player.getMainHandStack().isEmpty())player.getInventory().setStack(27,player.getInventory().removeStack(0));
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.IRON_PICKAXE));
                    player.playerScreenHandler.sendContentUpdates();
                });next(40);
            }
            case 32 -> {
                if(!ready||!p.getMainHandStack().isOf(net.minecraft.item.Items.IRON_PICKAXE))return;
                require(!p.isSneaking(),"Not standing");
                photo(mc,"18-court");use(mc,villageSite.point(-14,-14,11));next(16);
            }
            case 33 -> {
                if(!book(mc))return;
                photo(mc,"19-ink");choose(mc,11);next(64);
            }
            case 34 -> {
                require(book(mc),"Missing bench consent");
                photo(mc,"20-sign");click(mc,220,169,1);next(24);
            }
            case 35 -> {
                if(!ready)return;
                server(mc,player->require(dev.deepwell.explore.ItemTrail.seal(player.getMainHandStack())!=null,"No mark"));
                use(mc,villageSite.point(-14,-14,11));next(20);
            }
            case 36 -> {
                require(ready,"Checking a mark opened a consent form again");
                photo(mc,"21-signed");
                Deepwell.LOG.info("[PLAYTEST] Bodies PASS: six display fixtures, training, two windows, notes, one damaged tool and two pearls, normal bench click");
                Files.writeString(results.resolve("PASS.txt"),"Six silhouettes and training plus restitution");
                next(10);
            }
            case 37 -> {stop=true;mc.scheduleStop();}
        }
    }
    private volatile dev.deepwell.world.Landmark villageSite,lab;
    private volatile int artist;
    private int aim;
    private void outfit(ServerPlayerEntity player,int index){
        var w=player.getServerWorld();var id=player.getUuid();
        var book=dev.deepwell.explore.VillageBook.get(w);
        // Rendering fixtures only. The full handoff and relog have their own probes.
        if(index>1){
            var life=book.life(id);
            require(book.retire(id,life.id(),"Form "+(index-1),ItemStack.EMPTY,ItemStack.EMPTY)!=null,"Bad fixture");
            player.removeStatusEffect(dev.deepwell.explore.Catalog.PLEDGE);
        }
        if(index<=6){
            book.bind(id,index,villageSite.point(0,1,-5),w.getTime());
            dev.deepwell.explore.VillageLives.tick(player);
        }
    }
    private void station(ServerPlayerEntity player,boolean sea){
        var w=player.getServerWorld();var seed=dev.deepwell.ruins.Surveyor.seed(w);
        lab=dev.deepwell.world.Landmark.forCell(seed,new dev.deepwell.world.Landform(seed),0,0,
            sea?dev.deepwell.world.Stratum.SEA:dev.deepwell.world.Stratum.FOREST);
        w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,w.getServer());
        w.getChunk(lab.marker());
        moveTo(player,lab.point(-1,1,0),lab.point(-3,2,-2));
    }
    private void glass(ServerPlayerEntity player,int side){
        moveTo(player,lab.point(side*10,-3,0),lab.point(side*12,-2,0));
        player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.PAPER));
        player.playerScreenHandler.sendContentUpdates();
    }
