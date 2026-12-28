            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    grove=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.RIM);
                    sun=dev.deepwell.world.Transect.fossilBed(grove,false);
                    moon=dev.deepwell.world.Transect.fossilBed(grove,true);
                    var start=grove.point(-1,231,-54);
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    w.getChunk(start);
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.getInventory().setStack(0,new ItemStack(dev.deepwell.explore.Catalog.WHISTLES.get(0)));
                    player.getInventory().setStack(1,new ItemStack(net.minecraft.item.Items.BRUSH));
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(47);
            }
            case 6 -> {
                if(!ready)return;
                require(!p.isCreative()&&p.getBlockPos().equals(grove.point(-1,231,-54)),"Missed basket");
                mc.options.hudHidden=true;
                sight(mc,grove.point(-26,239,-54).toCenterPos());
                next(15);
            }
            case 7 -> {
                if(!ready)return;
                photo(mc,"grove-basket");next(1);
            }
            case 8 -> {
                if(!ready||!stair(mc,false))return;
                mc.options.hudHidden=false;
                sight(mc,sun.toCenterPos());
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(12);
            }
            case 9 -> {
                if(!ready)return;
                require(p.getHealth()==20&&p.getBlockY()==245,"Hurt on stairs");
                photo(mc,"grove-sun");
                server(mc,player->require(sun.equals(dev.deepwell.explore.WhistleItem.nearest(
                        player.getServerWorld(),player.getBlockPos(),48)),"Not the first close bed"));
                p.getInventory().selectedSlot=1;next(7);
            }
            case 10,11,12,16,17,18 -> {
                if(!ready)return;
                int dust=phase<16?phase-10:phase-16;
                var pos=phase<16?sun:moon;
                require(world.getBlockState(pos).isOf(dev.deepwell.explore.Catalog.bed(Stratum.RIM))
                        &&world.getBlockState(pos).get(dev.deepwell.explore.DigBlock.DUST)==dust,"Brush step "+phase);
                require(p.getMainHandStack().isOf(net.minecraft.item.Items.BRUSH),"Not holding a brush");
                sight(mc,pos.toCenterPos());
                var trace=p.raycast(4.5,1f,false);
                require(trace instanceof BlockHitResult&&pos.equals(((BlockHitResult)trace).getBlockPos()),"Bed out of reach "+trace);
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,(BlockHitResult)trace);
                next(14);
            }
            case 13 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.SEALED)==1,"Lost sun find");
                server(mc,player->require(moon.equals(dev.deepwell.explore.WhistleItem.nearest(
                        player.getServerWorld(),player.getBlockPos(),48)),"No moon response after sun"));
                sight(mc,moon.toCenterPos());
                p.getInventory().selectedSlot=0;next(55);
            }
            case 14 -> {
                if(!ready)return;
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);next(9);
            }
            case 15 -> {
                if(!ready)return;
                photo(mc,"grove-moon");
                p.getInventory().selectedSlot=1;next(5);
            }
            case 19 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.SEALED)==2
                        &&p.getInventory().count(dev.deepwell.explore.Catalog.SHARD)==4,"No second find");
                server(mc,player->{
                    var near=dev.deepwell.explore.WhistleItem.nearest(player.getServerWorld(),player.getBlockPos(),48);
                    require(!sun.equals(near)&&!moon.equals(near),"Echo after both beds exhausted");
                    Deepwell.LOG.info("[PLAYTEST] Mined both tree beds. Brush wear={} next={}",player.getMainHandStack().getDamage(),near);
                });
                sight(mc,grove.point(-43,247,-42).toCenterPos());mc.options.hudHidden=true;
                next(10);
            }
            case 20 -> {
                if(!ready)return;
                photo(mc,"grove-opening");next(2);
            }
            case 21 -> {
                if(!ready||!stair(mc,true))return;
                mc.options.hudHidden=false;next(9);
            }
            case 22 -> {
                if(!ready)return;
                require(p.getHealth()==20&&p.getBlockPos().equals(grove.point(-1,231,-54)),"Missed home platform "+p.getPos());
                photo(mc,"grove-home");
                Deepwell.LOG.info("[PLAYTEST] Fossil stair round trip on foot, rise=14 health={}",p.getHealth());
                Files.writeString(results.resolve("PASS.txt"),"Fossil grove from basket and back on foot, sun then moon, both brushed.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark grove;
    private volatile BlockPos sun,moon;
    private int index,pause;
    private static final int[][] path={{-1,231,-54},{-9,231,-54},{-19,235,-54},{-29,240,-54},
            {-39,245,-54},{-43,245,-54},{-43,245,-51}};
    private boolean stair(MinecraftClient mc,boolean back)throws Exception {
        var p=mc.player;
        var goal=path[index];var foot=grove.point(goal[0],goal[1],goal[2]);
        var v=foot.toCenterPos().subtract(p.getPos());
        require(frame<600,"Stuck at "+index+" from "+p.getPos()+" to "+foot);
        if(pause==0){
            if(Math.hypot(v.x,v.z)>.31){
                p.setYaw((float)Math.toDegrees(Math.atan2(-v.x,v.z)));p.setPitch(back?18:-4);
                mc.options.forwardKey.setPressed(true);
                return false;
            }
            mc.options.forwardKey.setPressed(false);
        }
        if(++pause<7)return false;
        pause=0;
        require(Math.abs(p.getY()-goal[1])<.05,"Missed step "+foot+" from "+p.getPos());
        if(index==1&&!back)photo(mc,"grove-branch");
        if(index==3&&back)photo(mc,"grove-down");
        if(index==path.length-1&&!back){index--;return true;}
        if(index==0&&back)return true;
        index+=back?-1:1;
        return false;
    }
    private static void sight(MinecraftClient mc,Vec3d pos){
        var p=mc.player;var d=pos.subtract(p.getEyePos());
        p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
