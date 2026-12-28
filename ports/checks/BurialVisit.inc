            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var seed=dev.deepwell.ruins.Surveyor.seed(w);
                    tower=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.RIM);
                    var start=tower.point(0,1,6);
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    w.getChunk(start);
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.BRUSH));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(48);
            }
            case 6 -> {
                if(!ready||tower==null||!world.isChunkLoaded(tower.point(0,1,6)))return;
                require(p.getMainHandStack().isOf(net.minecraft.item.Items.BRUSH)&&!p.isCreative(),"No brush in survival");
                mc.options.hudHidden=true;
                sight(mc,tower.point(0,4,15).toCenterPos());
                next(8);
            }
            case 7 -> {
                if(!ready)return;
                photo(mc,"burial-start");
                next(2);
            }
            case 8 -> {
                if(!ready||!walkSteps(mc,false))return;
                trace=tower.point(-6,-12,19);
                require(world.getBlockState(trace).isOf(dev.deepwell.explore.Catalog.REMAINS)
                        &&!world.getBlockState(trace).get(dev.deepwell.explore.PrayerRemains.EXPOSED),"No buried relief");
                sight(mc,trace.toCenterPos());next(9);
            }
            case 9 -> {
                if(!ready)return;
                photo(mc,"burial-before");
                sight(mc,trace.toCenterPos());
                var ray=p.raycast(4.5,1f,false);
                require(ray instanceof BlockHitResult&&trace.equals(((BlockHitResult)ray).getBlockPos()),"Niche out of reach "+ray);
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,(BlockHitResult)ray);
                next(38);
            }
            case 10 -> {
                if(!ready)return;
                require(world.getBlockState(trace).get(dev.deepwell.explore.PrayerRemains.EXPOSED)&&
                        p.getMainHandStack().getDamage()==1,"Brush did not reveal remains");
                photo(mc,"burial-after");
                mc.options.hudHidden=false;
                next(9);
            }
            case 11 -> {
                if(!ready)return;
                photo(mc,"burial-note");
                next(3);
            }
            case 12 -> {
                if(!ready||!walkSteps(mc,true))return;
                next(8);
            }
            case 13 -> {
                if(!ready)return;
                require(p.getHealth()==20f&&p.getMainHandStack().getDamage()==1,"Unexpected harm or brush wear");
                require(p.getBlockPos().equals(tower.point(0,0,6))&&world.getBlockState(p.getBlockPos()).isOf(Blocks.DIRT_PATH),
                        "Did not return to the sunken surface path");
                photo(mc,"burial-exit");
                Deepwell.LOG.info("[PLAYTEST] Returned by both staircases in survival. 14 blocks down, 14 up. One brush use. Health {}",p.getHealth());
                Files.writeString(results.resolve("PASS.txt"),"Walked down to the third horizon, exposed one pair of hands and climbed back up.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark tower;
    private BlockPos trace;
    private static final int[][] route={{0,1,6},{0,1,15},{0,-6,24},{2,-6,24},{2,-13,15},{-3,-13,15},{-3,-13,19}};
    private int index=1, pause;
    private boolean walkSteps(MinecraftClient mc,boolean up){
        var p=mc.player;
        int[] v=route[index];
        var target=tower.point(v[0],v[1],v[2]);
        var delta=target.toCenterPos().subtract(p.getPos());
        require(frame<500,"Failed at step "+index+" "+target+" from "+p.getPos());
        if(pause==0){
            if(Math.hypot(delta.x,delta.z)>=.28){
                p.setYaw((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));p.setPitch(25);
                mc.options.forwardKey.setPressed(true);
                return false;
            }
            mc.options.forwardKey.setPressed(false);
        }
        if(++pause<7)return false;
        pause=0;
        double expected=target.getY()-(mc.world.getBlockState(target.down()).isOf(Blocks.DIRT_PATH)?1/16d:0);
        require(Math.abs(p.getY()-expected)<.01,"Wrong floor at "+target+" from "+p.getPos());
        Deepwell.LOG.info("[PLAYTEST] Burial stair {} reached {}",index,p.getPos());
        if(index==route.length-1&&!up){index--;return true;}
        if(index==0&&up)return true;
        index+=up?-1:1;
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
