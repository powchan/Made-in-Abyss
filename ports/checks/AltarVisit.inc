            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    a=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.SEA);
                    var start=a.point(10,1,-11);
                    w.getChunk(start);
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.getInventory().clear();
                    player.playerScreenHandler.sendContentUpdates();
                });
                mc.options.hudHidden=true;
                next(55);
            }
            case 6 -> {
                if(!ready)return;
                if(frame>370)throw new IllegalStateException("Stuck at "+p.getPos());
                if(!walk(mc,new int[]{10,-3,-5}))return;
                look(mc,9,-3,-2);
                next(14);
            }
            case 7 -> {
                if(!ready)return;
                photo(mc,"altar-gallery");
                look(mc,9,-3,-3);next(11);
            }
            case 8 -> {
                if(!ready)return;
                var c=a.point(9,-3,-3);
                require(world.getBlockState(c).get(dev.deepwell.explore.OldPaving.MEND)==3,"Not mature");
                photo(mc,"altar-full");
                use(mc,c);next(22);
            }
            case 9 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.PRISM.asItem())==1,"Did not collect");
                int state=world.getBlockState(a.point(9,-3,-3)).get(dev.deepwell.explore.OldPaving.MEND);
                require(state==0||state==1,"Did not leave a crack");
                photo(mc,"altar-split");
                server(mc,player->{
                    var w=player.getServerWorld();
                    speed=w.getGameRules().getInt(GameRules.RANDOM_TICK_SPEED);
                    w.getGameRules().get(GameRules.RANDOM_TICK_SPEED).set(96,w.getServer());
                });
                index=state;next(2);
            }
            case 10 -> {
                if(!ready)return;
                int now=world.getBlockState(a.point(9,-3,-3)).get(dev.deepwell.explore.OldPaving.MEND);
                require(now>=index,"Growth reversed "+now+" after "+index);
                if(now>index){
                    Deepwell.LOG.info("[PLAYTEST] Natural gallery growth under accelerated random ticks: {} at {}",now,frame);
                    photo(mc,"altar-stage-"+now);
                    index=now;
                }
                if(now<3)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    w.getGameRules().get(GameRules.RANDOM_TICK_SPEED).set(speed,w.getServer());
                    require(player.getInventory().count(dev.deepwell.explore.Catalog.PRISM.asItem())==1,"Extra or lost crystals");
                    require(w.getBlockState(a.point(12,-3,-3)).isOf(Blocks.GLASS),"Tank wall damaged");
                    Deepwell.LOG.info("[PLAYTEST] Harvested altar crystal on foot. Regrew in place; glass intact");
                });
                next(16);
            }
            case 11 -> {
                if(!ready)return;
                mc.options.hudHidden=false;
                Files.writeString(results.resolve("PASS.txt"),"Crystalline regrowth");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark a;
    private volatile int speed;
    private int index,pause;
    private boolean walk(MinecraftClient mc,int[] to){
        var player=mc.player;
        BlockPos end=a.point(to[0],to[1],to[2]);
        Vec3d d=end.toCenterPos().subtract(player.getPos());
        if(pause==0){
            if(Math.hypot(d.x,d.z)>.33){
                player.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));player.setPitch(18f);
                mc.options.forwardKey.setPressed(true);
                return false;
            }
            mc.options.forwardKey.setPressed(false);
        }
        if(++pause<9)return false;
        pause=0;
        require(Math.abs(player.getY()-end.getY())<.06,"Missed "+index+" expected "+end+" from "+player.getPos());
        Deepwell.LOG.info("[PLAYTEST] Gallery on foot {}, Y={}, hp={}",index,player.getY(),player.getHealth());
        return true;
    }
    private void look(MinecraftClient mc,int x,int y,int z){
        var p=mc.player;Vec3d v=a.point(x,y,z).toCenterPos().subtract(p.getEyePos());
        p.setYaw((float)Math.toDegrees(Math.atan2(-v.x,v.z)));
        p.setPitch((float)-Math.toDegrees(Math.atan2(v.y,Math.hypot(v.x,v.z))));
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
