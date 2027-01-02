            case 5 -> {
                if(!ready)return;
                require(!p.isCreative()&&p.getBlockPos().equals(gate.up()),"Unexpected arrival");
                continuousWorld=world;
                // Forge constructs its test mod before registries are ready.
                // Resolve the real supplies only after entering the world.
                rope=dev.deepwell.explore.Catalog.ROPE;
                first=dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.IRON_SHEARS);
                second=dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.GHOST_SEEK);
                require(gate.equals(new BlockPos(-16,254,-83))&&cx==-24&&cz==-9,"Unexpected seed or dock");
                fence=gate.add(-7,0,9);
                tip=new BlockPos(fence.getX(),253,cz-1);
                beam=tip.add(0,3,1);
                end=fence.down();
                var bottom=beam.down();
                while(world.isAir(bottom)&&bottom.getY()>-384)bottom=bottom.down();
                require(bottom.getY()<=-354,"Expected an uninterrupted shaft, stopped at "+bottom);
                ground=bottom;
                needed=beam.getY()-ground.getY()-1;
                require(needed<=640,"Unexpected length");
                Deepwell.LOG.info("[PLAYTEST] Dock {}, support {}, floor {}, rope bill {}",gate,beam,ground,needed);
                server(mc,u->{
                    var w=u.getServerWorld();
                    require(!u.isCreative() && w.getDifficulty()==Difficulty.NORMAL,"Not normal survival");
                    // Test the uninterrupted passage, not combat. No further
                    // equipment, block changes, movement or healing from the fixture.
                    w.getGameRules().get(GameRules.NATURAL_REGENERATION).set(true,w.getServer());
                    require(!w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING),"Other animals enabled");
                    var inv=u.getInventory();
                    inv.setStack(0,new ItemStack(net.minecraft.item.Items.IRON_AXE));
                    for(int i=1;i<=2;i++)inv.setStack(i,new ItemStack(Blocks.COBBLESTONE,64));
                    inv.setStack(3,new ItemStack(rope,64));
                    for(int i=9;i<18;i++)inv.setStack(i,new ItemStack(rope,64));
                    inv.setStack(4,new ItemStack(first));inv.setStack(5,new ItemStack(second));
                    // A broken rail can tumble into the shaft. Take a spare
                    // before we leave, never inject one on the way back.
                    inv.setStack(35,new ItemStack(Blocks.SPRUCE_FENCE));
                    u.playerScreenHandler.sendContentUpdates();
                });
                next(12);
            }
            case 6 -> {
                safety(mc);
                if(approach(mc,gate.getX()+.5,fence.getZ()-.68,.27)){
                    mc.options.sneakKey.setPressed(true);
                    next(6);
                }
            }
            case 7 -> {
                safety(mc);
                if(!approach(mc,fence.getX()+.5,fence.getZ()-.5,.08))return;
                sight(mc,Vec3d.ofCenter(fence));next(6);
            }
            case 8 -> {
                safety(mc);
                if(world.isAir(fence)){
                    p.getInventory().selectedSlot=1;
                    next(12);return;
                }
                require(p.getMainHandStack().isOf(net.minecraft.item.Items.IRON_AXE)&&frame<=72,"Fence not open");
                // Ordinary survival break packets. No world edit.
                if(frame==1||frame==25){
                    var hit=cast(mc,Vec3d.ofCenter(fence));
                    require(hit.getBlockPos().equals(fence),"Fence ray obstructed");
                    var action=frame==1?
                        net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action.START_DESTROY_BLOCK:
                        net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK;
                    p.networkHandler.sendPacket(new net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket(
                            action,fence,hit.getSide()));
                }
                if(frame%7==1)p.swingHand(Hand.MAIN_HAND);
            }
            case 9 -> {
                safety(mc);
                if(frame==1)photo(mc,"dock");
                if(end.equals(tip)){next(5);return;}
                if(bridge(mc,Direction.SOUTH)){
                    if(end.getZ()==-40)photo(mc,"span");
                    if(end.getZ()%16==0)Deepwell.LOG.info("[PLAYTEST] Built to {}",end);
                }
            }
            case 10 -> {
                safety(mc);
                if(approach(mc,tip.getX()+.5,tip.getZ()+.5,.10))next(4);
            }
            case 11 -> {
                safety(mc);
                if(bridge(mc,Direction.EAST))next(5);
            }
            case 12 -> {
                safety(mc);
                if(approach(mc,end.getX()+.5,end.getZ()+.5,.10))next(4);
            }
            case 13 -> {
                safety(mc);
                if(bridge(mc,Direction.SOUTH))next(4);
            }
            case 14 -> {
                safety(mc);
                if(approach(mc,tip.getX()+.5,tip.getZ()+.5,.09)){
                    mc.options.sneakKey.setPressed(false);next(8);
                }
            }
            case 15,16 -> {
                require(end.equals(beam.east().down(18-phase)),"Bad pillar base "+end);
                click(mc,end,Direction.UP,.5);end=end.up();next(6);
            }
            case 17 -> {
                if(frame==1)mc.options.jumpKey.setPressed(true);
                if(p.getY()<254.8){require(frame<18,"Jump failed");return;}
                mc.options.jumpKey.setPressed(false);
                click(mc,end,Direction.UP,.5);end=end.up();next(20);
            }
            case 18 -> {
                require(end.equals(beam.east())&&p.getBlockPos().equals(tip.up()),"Bad standing point "+p.getPos());
                var hit=cast(mc,new Vec3d(end.getX(),end.getY()+.52,end.getZ()+.78));
                place(mc,hit,end,Direction.WEST);
                p.getInventory().selectedSlot=3;
                next(10);
            }
            case 19 -> {
                require(world.getBlockState(beam).isOf(Blocks.COBBLESTONE),"No crossbeam");
                click(mc,beam,Direction.DOWN,.5);
                hung=1;
                next(12);
            }
            case 20 -> {
                safety(mc);
                require(world.getBlockState(beam.down()).isOf(rope),"No suspension");
                if(hung>=needed){
                    Deepwell.LOG.info("[PLAYTEST] Paid {} pieces to suspend the line",hung);
                    server(mc,u->{
                        var w=u.getServerWorld();
                        for(int i=1;i<=needed;i++)
                            require(w.getBlockState(beam.down(i)).isOf(rope),"Missing rope segment "+i);
                        require(u.getInventory().count(rope.asItem())==640-needed,"Wrong rope consumption");
                    });
                    next(14);return;
                }
                if(p.getMainHandStack().isEmpty()){
                    require(refill<18,"No more rope");
                    mc.interactionManager.clickSlot(p.currentScreenHandler.syncId,refill++,3,
                            net.minecraft.screen.slot.SlotActionType.SWAP,p);
                    wait=6;return;
                }
                require(p.getMainHandStack().isOf(rope.asItem()),"Need rope");
                var h=cast(mc,Vec3d.ofCenter(beam.down()));
                require(h.getBlockPos().equals(beam.down()),"Rope ray blocked "+h);
                require(mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,h).isAccepted(),"Cannot lower line");
                p.swingHand(Hand.MAIN_HAND);
                hung++;
                if(hung%100==0)Deepwell.LOG.info("[PLAYTEST] Hung {} at {}",hung,p.getPos());
                wait=3;
            }
            case 21 -> {
                safety(mc);
                if(frame==1){
                    p.setYaw(0);p.setPitch(60);
                    mc.options.sneakKey.setPressed(true);
                }
                if(frame<6)return;
                require(frame<72,"Could not reach top "+p.getPos());
                if(p.getZ()<beam.getZ()+.14){
                    mc.options.forwardKey.setPressed(true);return;
                }
                mc.options.forwardKey.setPressed(false);
                require(world.getBlockState(p.getBlockPos()).isOf(rope),"Rope not at lip "+p.getPos());
                p.setPitch(48);
                next(12);
            }
            case 22 -> {
                safety(mc);
                photo(mc,"lip");
                last=p.getY();
                p.getInventory().selectedSlot=6;
                mc.options.sneakKey.setPressed(false);
                next(0);
            }
            case 23 -> {
                safety(mc);sample(mc,false);
                if(frame==9){p.setYaw(175);p.setPitch(24);}
                if(frame%470==0)p.setYaw(p.getYaw()+88);
                require(frame<5500,"Stalled lowering "+p.getPos());
                // A player dropping sneak on a cable can still carry the
                // previous onGround flag. Confirm both movement and support.
                if(frame==4&&p.getY()==254&&p.getZ()<beam.getZ()+.36)
                    mc.options.forwardKey.setPressed(true);
                if(frame==5)mc.options.forwardKey.setPressed(false);
                if(p.getY()>253){
                    require(frame<46,"Still at the edge "+p.getPos());return;
                }
                if(!p.isOnGround())return;
                require(p.getBlockPos().equals(ground.up())&&down==127&&fall<.42,"Wrong landing "+p.getPos()+" "+fall);
                mc.options.sneakKey.setPressed(true);
                p.getInventory().selectedSlot=4;
                next(14);
            }
            case 24,27 -> {
                safety(mc);
                boolean seven=phase==24;
                require(p.isSneaking()&&p.getMainHandStack().isOf(seven?first:second),"No offering in hand");
                photo(mc,seven?"offering-vii":"offering-vi");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(14);
            }
            case 25,28 -> {
                safety(mc);
                int layer=phase==25?7:6;
                require(p.getMainHandStack().isEmpty(),"Unspent payment");
                server(mc,u->{
                    var f=dev.deepwell.explore.Folio.get(u.getServerWorld());
                    require(f.pass(u.getUuid())==layer&&!f.hollow(u.getUuid()),"No coverage "+layer);
                    Deepwell.LOG.info("[PLAYTEST] Single offering active on layer {} at {}",layer,u.getBlockPos());
                });
                next(5);
            }
            case 26,29 -> {
                safety(mc);sample(mc,true);
                if(frame==1){
                    p.setYaw(-79);p.setPitch(-35);
                    mc.options.sneakKey.setPressed(false);mc.options.jumpKey.setPressed(true);
                }
                boolean seven=phase==26;
                require(frame<1150,"Stalled at depth "+p.getPos());
                if(p.getY()<(seven?-287.78:-191.78))return;
                mc.options.jumpKey.setPressed(false);mc.options.sneakKey.setPressed(true);
                p.getInventory().selectedSlot=seven?5:6;
                server(mc,u->{
                    var f=dev.deepwell.explore.Folio.get(u.getServerWorld());
                    require(u.isAlive()&&!f.hollow(u.getUuid())&&f.pass(u.getUuid())==0,"Wrong border cost");
                    Deepwell.LOG.info("[PLAYTEST] Reached {} alive, coverage spent",u.getBlockPos());
                });
                next(14);
            }
            case 30 -> {
                safety(mc);sample(mc,true);
                require(frame<10400,"Stalled ascending "+p.getPos());
                if(frame%380==1)p.setYaw(p.getYaw()+76);
                if(p.getY()>=254) {
                    mc.options.jumpKey.setPressed(false);mc.options.sneakKey.setPressed(true);
                    require(up==127&&rise<.6,"Missed a layer "+up+" step "+rise);
                    next(6);return;
                }
                if(rest>0){rest--;return;}
                if(!mc.options.jumpKey.isPressed()){
                    from=p.getY();
                    mc.options.sneakKey.setPressed(false);
                    mc.options.jumpKey.setPressed(true);
                }else if(p.getY()<97&&p.getY()-from>=2.97){
                    mc.options.jumpKey.setPressed(false);
                    mc.options.sneakKey.setPressed(true);
                    rest=35;pauses++;
                }
            }
            case 31 -> {
                safety(mc);
                if(frame==1)photo(mc,"back-top");
                if(!approach(mc,tip.getX()+.5,tip.getZ()+.5,.105))return;
                mc.options.sneakKey.setPressed(false);
                next(5);
            }
            case 32 -> {
                safety(mc);
                if(!approach(mc,fence.getX()+.5,fence.getZ()-.36,.28))return;
                mc.options.sneakKey.setPressed(true);next(5);
            }
            case 33 -> {
                safety(mc);
                if(!approach(mc,fence.getX()+.5,fence.getZ()-.5,.085))return;
                int n=0;
                while(n<36&&!p.getInventory().getStack(n).isOf(Blocks.SPRUCE_FENCE.asItem()))n++;
                rails=p.getInventory().count(Blocks.SPRUCE_FENCE.asItem());
                require(n<36 && (rails==1||rails==2),"Bad fence count "+rails);
                Deepwell.LOG.info("[PLAYTEST] Rails before repair {} (1 packed, 0 or 1 salvaged)",rails);
                if(n>=9){
                    mc.interactionManager.clickSlot(p.currentScreenHandler.syncId,n,6,
                            net.minecraft.screen.slot.SlotActionType.SWAP,p);n=6;
                }
                p.getInventory().selectedSlot=n;
                next(7);
            }
            case 34 -> {
                safety(mc);
                mc.options.sneakKey.setPressed(false);
                click(mc,fence.down(),Direction.UP,.5);
                next(9);
            }
            case 35 -> {
                safety(mc);
                require(world.getBlockState(fence).isOf(Blocks.SPRUCE_FENCE),"Unrepaired fence");
                require(p.getInventory().count(Blocks.SPRUCE_FENCE.asItem())==rails-1,"Fence consumption");
                if(approach(mc,gate.getX()+.5,fence.getZ()-.5,.27))next(4);
            }
            case 36 -> {
                safety(mc);
                if(approach(mc,gate.getX()+.5,gate.getZ()+2.5,.32)){
                    p.getInventory().selectedSlot=4;
                    sight(mc,Vec3d.ofCenter(gate));next(14);
                }
            }
            case 37 -> {
                safety(mc);photo(mc,"back-gate");
                var h=cast(mc,Vec3d.ofCenter(gate));
                require(h.getBlockPos().equals(gate),"Cannot reach the gate");
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,h);
                next(49);
            }
            case 38 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD||!bed.up().equals(p.getBlockPos()))return;
                server(mc,u->{
                    require(u.getServerWorld().getRegistryKey()==World.OVERWORLD&&u.getBlockPos().equals(bed.up())
                            &&u.isAlive()&&!u.isCreative(),"Did not return");
                    require(!dev.deepwell.explore.Folio.get(u.getServerWorld()).hollow(u.getUuid()),"Hollow after paying");
                    var inv=u.getInventory();
                    require(inv.count(Blocks.SPRUCE_FENCE.asItem())==rails-1,"Bad rail count at home");
                    require(inv.count(first)==0&&inv.count(second)==0&&inv.count(rope.asItem())==640-needed,"Bad return inventory");
                    Deepwell.LOG.info("[PLAYTEST] Home with {} HP, {} cobble, {} rope unused",u.getHealth(),
                            inv.count(Blocks.COBBLESTONE.asItem()),inv.count(rope.asItem()));
                });
                next(4);
            }
            case 39 -> {
                photo(mc,"home");
                String summary="All seven layers both ways in survival. Rope "+hung+" segments. Largest down "+fall+
                        ", up "+rise+". Pauses "+pauses+". Two offerings, neither death nor hollowing. Back at "+bed.up();
                Deepwell.LOG.info("[PLAYTEST] {}",summary);
                Files.writeString(results.resolve("PASS.txt"),summary);
                stop=true;mc.scheduleStop();
            }
        }
    }
    private Block rope;
    private Item first,second;
    private BlockPos fence,tip,end,beam,ground;
    private int hung,needed,refill=9,down,up,rest,pauses,rails;
    private double last,fall,rise,from;

    // The shared launcher's older gate fixture references this helper.
    protected static void use(MinecraftClient mc,BlockPos pos){
        click(mc,pos,Direction.UP,.5);
    }
    private void safety(MinecraftClient mc) {
        require(mc.world==continuousWorld&&mc.player!=null&&mc.player.isAlive()&&mc.player.getHealth()>0
                &&!mc.player.isCreative()&&!mc.player.getAbilities().flying&&mc.player.getY()>=-384,
                "Left survival, died or changed the world");
    }
    private void sample(MinecraftClient mc,boolean ascending)throws Exception{
        var p=mc.player;
        double dy=p.getY()-last;last=p.getY();
        rise=Math.max(rise,dy);fall=Math.max(fall,-dy);
        var band=Stratum.at(p.getBlockY());
        int flag=1<<band.ordinal();
        if(((ascending?up:down)&flag)==0){
            if(ascending)up|=flag;else down|=flag;
            Deepwell.LOG.info("[PLAYTEST] {} {} at {} HP={} max up={} down={}",
                    ascending?"Climbed":"Descended",band,p.getPos(),p.getHealth(),rise,fall);
            photo(mc,(ascending?"up-":"down-")+band.id);
        }
        require(Math.abs(dy)<.62&&p.getBlockX()==beam.getX()&&p.getBlockZ()==beam.getZ(),
                "Discontinuity "+p.getPos()+" dy="+dy);
    }
    private boolean approach(MinecraftClient mc,double x,double z,double tolerance){
        var p=mc.player;double dx=x-p.getX(),dz=z-p.getZ();
        require(frame<(phase==9?1650:650),"Walk jammed at "+p.getPos()+" en route to "+x+" "+z);
        boolean done=Math.hypot(dx,dz)<tolerance;
        if(!done){p.setYaw((float)Math.toDegrees(Math.atan2(-dx,dz)));p.setPitch(23);}
        mc.options.forwardKey.setPressed(!done);
        return done;
    }
    private static void sight(MinecraftClient mc,Vec3d pos){
        var p=mc.player;var d=pos.subtract(p.getEyePos());
        p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));
    }
    private static BlockHitResult cast(MinecraftClient mc,Vec3d target){
        sight(mc,target);
        var ray=mc.player.raycast(4.5,1f,false);
        require(ray instanceof BlockHitResult&&ray.getType()==net.minecraft.util.hit.HitResult.Type.BLOCK,
                "Missed "+target+" from "+mc.player.getEyePos());
        return (BlockHitResult)ray;
    }
    private static void place(MinecraftClient mc,BlockHitResult h,BlockPos support,Direction side){
        var p=mc.player;
        require(h.getBlockPos().equals(support)&&h.getSide()==side,
                "At "+p.getPos()+" hit "+h.getBlockPos()+"/"+h.getSide()+" expected "+support+"/"+side);
        var result=mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,h);
        require(result.isAccepted(),"Placement refused on "+support+" "+side+" with "+p.getMainHandStack());
        p.swingHand(Hand.MAIN_HAND);
    }
    private static void click(MinecraftClient mc,BlockPos support,Direction side,double distance){
        var aim=Vec3d.ofCenter(support).add(side.getOffsetX()*distance,side.getOffsetY()*distance,side.getOffsetZ()*distance);
        place(mc,cast(mc,aim),support,side);
    }
    private boolean bridge(MinecraftClient mc,Direction dir){
        var p=mc.player;
        require(p.isSneaking()&&p.getY()==254&&frame<1650,"Bridge drift "+p.getPos()+" at "+end);
        require(mc.world.getBlockState(end).isSolidBlock(mc.world,end),"Support missing "+end);
        if(p.getMainHandStack().isEmpty()){
            require(p.getInventory().selectedSlot==1,"Too few blocks");
            p.getInventory().selectedSlot=2;
            mc.options.forwardKey.setPressed(false);wait=5;return false;
        }
        double x=end.getX()+.5+dir.getOffsetX()*.78,z=end.getZ()+.5+dir.getOffsetZ()*.78;
        if(!approach(mc,x,z,.122))return false;
        click(mc,end,dir,.49);
        end=end.offset(dir);
        wait=2;return true;
    }
}
