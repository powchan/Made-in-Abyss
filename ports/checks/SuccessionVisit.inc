            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var site=dev.deepwell.explore.VillageLives.village(w);town=site;
                    player.getInventory().clear();
                    w.getChunk(town.marker());w.getChunk(town.point(8,-9,9));
                    moveTo(player,town.point(8,-9,11),town.point(8,-9,9));
                });
                next(100);
            }
            case 6 -> {
                if(!ready||!p.getBlockPos().equals(town.point(8,-9,11)))return;
                require(p.getMainHandStack().isEmpty(),"Occupied hand");
                photo(mc,"01-eye");
                use(mc,town.point(8,-9,9));
                next(12);
            }
            case 7 -> {
                if(!book(mc))return;
                photo(mc,"02-desires");
                choose(mc,32);next(12);
            }
            case 8 -> {
                if(!book(mc))return;
                require(p.currentScreenHandler.getSlot(24).getStack().isOf(net.minecraft.item.Items.RED_CONCRETE),"No cost shown");
                click(mc,220,169,0);
                next(52);
            }
            case 9 -> {
                require(book(mc),"An ordinary click accepted the vow");
                photo(mc,"03-vow");
                click(mc,220,169,1);
                next(36);
            }
            case 10 -> {
                if(!ready)return;
                require(p.getInventory().isEmpty()&&p.currentScreenHandler.getCursorStack().isEmpty(),"Menu leaked an icon");
                server(mc,player->{
                    require(dev.deepwell.explore.VillageBook.of(player).shape()==5,"Wrong shape or no vow");
                    var w=player.getServerWorld();
                    moveTo(player,town.point(0,1,-5),town.point(-14,1,-10));
                });
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);
                next(75);
            }
            case 11 -> {
                if(!ready)return;
                photo(mc,"04-body");mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                server(mc,player->{
                    moveTo(player,town.point(-16,1,-9),town.point(-16,1,-11));
                    player.setStackInHand(Hand.MAIN_HAND,dev.deepwell.explore.WhistleItem.attune(player));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.HEAD,new ItemStack(net.minecraft.item.Items.LEATHER_HELMET));
                    player.addExperience(180);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(45);
            }
            case 12 -> {
                if(!ready||!p.getBlockPos().equals(town.point(-16,1,-9)))return;
                use(mc,town.point(-16,1,-11));next(13);
            }
            case 13 -> {
                if(!book(mc))return;
                require(p.currentScreenHandler.getSlot(19).getStack().isOf(dev.deepwell.explore.Catalog.WHISTLES.get(4)),"Missing keepsake preview");
                photo(mc,"05-house");choose(mc,34);next(65);
            }
            case 14 -> {
                if(!book(mc))return;
                photo(mc,"06-handoff");click(mc,220,169,1);next(60);
            }
            case 15 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD)return;
                require(p.experienceLevel==0&&p.getInventory().isEmpty(),"Client retained possessions or XP");
                server(mc,player->{
                    var w=player.getServerWorld();
                    var l=dev.deepwell.explore.VillageBook.of(player);
                    require(!l.resident()&&l.generation()==2,"New identity or vow wrong");
                    successor=l.id();oldBody=dev.deepwell.wild.Town.body(player.getUuid());
                    require(player.getInventory().isEmpty()&&player.totalExperience==0,"Two copies of property");
                    Deepwell.LOG.info("[PLAYTEST] transfer to new explorer in Overworld, old possessions archived");
                });
                photo(mc,"07-surface");next(15);
            }
            case 16 -> {if(!ready)return;next(10);}
            // SAVE_AND_LOAD
            case 19 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD)return;
                server(mc,player->{
                    var l=dev.deepwell.explore.VillageBook.of(player);
                    require(l.id().equals(successor)&&l.generation()==2&&!l.resident(),"New identity lost on disk");
                    var prior=dev.deepwell.explore.VillageBook.get(player.getServerWorld()).former(player.getUuid());
                    require(prior!=null&&prior.shape()==5&&prior.work()==5&&prior.wish()==5,"Previous life lost on disk");
                    require(!dev.deepwell.explore.WhistleItem.recognizes(prior.token(),player),"Inherited a private white whistle");
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(entryItem()));player.playerScreenHandler.sendContentUpdates();
                });next(20);
            }
            case 20 -> {
                if(!ready||!p.getMainHandStack().isOf(entryItem()))return;
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(45);
            }
            case 21 -> {
                if(!ready||!Deepwell.inside(world))return;
                server(mc,player->{
                    player.getInventory().clear();
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.FRUIT));
                    moveTo(player,town.point(0,1,-6),town.point(-2,7,18));
                });next(160);
            }
            case 22 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var previous=w.getEntity(oldBody);
                    require(previous instanceof dev.deepwell.wild.Resident,"Missing previous life after reload");
                    var centre=previous.getBlockPos();
                    boolean arrived=false;
                    for(var offset:BlockPos.iterateOutwards(centre,4,1,4)){
                        double d=offset.getSquaredDistance(centre);
                        if(d<8||d>14||offset.getY()!=centre.getY()||!dev.deepwell.block.AnchorBlock.safe(w,offset)||!dev.deepwell.explore.VillageLives.inside(w,offset))continue;
                        var from=Vec3d.ofBottomCenter(offset).add(0,1.6,0);
                        var to=previous.getEyePos();
                        var ray=new net.minecraft.world.RaycastContext(from,to,net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                                net.minecraft.world.RaycastContext.FluidHandling.NONE,player);
                        if(w.raycast(ray).getType()!=net.minecraft.util.hit.HitResult.Type.MISS)continue;
                        moveTo(player,offset,centre.up());arrived=true;break;
                    }
                    require(arrived,"No way to stand near old explorer");residentId=previous.getId();
                });next(8);
            }
            case 23 -> {
                if(!ready||world.getEntityById(residentId)==null)return;
                var target=world.getEntityById(residentId);
                require(target.getUuid().equals(oldBody),"Stale actor ID");
                var v=target.getEyePos().subtract(p.getEyePos());
                if(aiming++<3){
                    p.setYaw((float)Math.toDegrees(Math.atan2(-v.x,v.z)));
                    p.setPitch((float)-Math.toDegrees(Math.atan2(v.y-.14,Math.hypot(v.x,v.z))));
                    return;
                }
                photo(mc,"08-reunion");
                mc.interactionManager.interactEntity(p,target,Hand.MAIN_HAND);next(15);
            }
            case 24 -> {
                if(!book(mc))return;
                var gui=p.currentScreenHandler;
                require(gui.getSlot(6).getStack().isOf(net.minecraft.item.Items.LEATHER_HELMET)
                        &&gui.getSlot(7).getStack().isOf(dev.deepwell.explore.Catalog.WHISTLES.get(4)),"Former possessions absent");
                photo(mc,"09-memento");choose(mc,11);next(140);
            }
            case 25 -> {
                require(book(mc),"Trade ended before confirmation");
                require(p.squaredDistanceTo(world.getEntityById(residentId))<=36,"Former explorer walked away");
                photo(mc,"10-gift");
                click(mc,220,169,1);next(34);
            }
            case 26 -> {
                if(!ready)return;
                require(p.getMainHandStack().isEmpty()&&p.getInventory().count(dev.deepwell.explore.Catalog.PEARL)==0,"Invalid gift payment");
                server(mc,player->{
                    var w=player.getServerWorld();var old=dev.deepwell.explore.VillageBook.get(w).former(player.getUuid());
                    var gifts=dev.deepwell.explore.VillageBook.get(w).shelf(-old.seat()-1);
                    require(gifts.size()==1&&gifts.get(0).isOf(dev.deepwell.explore.Catalog.FRUIT),"Gift not archived");
                    require(dev.deepwell.explore.VillageBook.of(player).id().equals(successor),"Player reverted");
                    var npcs=w.getEntitiesByClass(dev.deepwell.wild.Resident.class,new net.minecraft.util.math.Box(town.marker()).expand(40),
                            e->oldBody.equals(e.getUuid())||player.getUuid().equals(e.former()));
                    require(npcs.size()==1,"Duplicate old explorer");
                    Deepwell.LOG.info("[PLAYTEST] Succession PASS: unique resident, former white whistle, signed identity, gift and two real entries");
                });next(12);
            }
            case 27 -> {
                if(!ready)return;
                Files.writeString(results.resolve("PASS.txt"),"Succession reloaded and confirmed with a physical former explorer");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile java.util.UUID oldBody,successor;
    private volatile dev.deepwell.world.Landmark town;
    private volatile int residentId;
    private int aiming;
    private static void moveTo(ServerPlayerEntity p,BlockPos feet,BlockPos focus){
        var w=p.getServerWorld();w.getChunk(feet);w.getChunk(focus);
        var v=Vec3d.ofCenter(focus).subtract(feet.getX()+.5,feet.getY()+1.6,feet.getZ()+.5);
        float yaw=(float)Math.toDegrees(Math.atan2(-v.x,v.z));
        float pitch=(float)-Math.toDegrees(Math.atan2(v.y,Math.hypot(v.x,v.z)));
        p.teleport(w,feet.getX()+.5,feet.getY(),feet.getZ()+.5,yaw,pitch);
        p.setVelocity(Vec3d.ZERO);p.fallDistance=0;
        p.playerScreenHandler.sendContentUpdates();
    }
    private static boolean book(MinecraftClient mc){
        if(mc.currentScreen instanceof dev.deepwell.client.LedgerScreen)return true;
        return false;
    }
    private static void click(MinecraftClient mc,int x,int y,int button){
        var s=mc.currentScreen;
        require(s!=null&&s.mouseClicked((s.width-312)/2+x,(s.height-222)/2+y,button),"Ledger button");
    }
    private static void choose(MinecraftClient mc,int slot){
        var gui=mc.player.currentScreenHandler;
        var list=new java.util.ArrayList<Integer>();
        for(int i=0;i<36;i++)if(!gui.getSlot(i).getStack().isEmpty())list.add(i);
        int index=list.indexOf(slot);require(index>=0,"No choice in slot "+slot);
        int cols=list.size()>14?3:2;
        click(mc,20+index%cols*(192/cols),42+index/cols*23,0);
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
