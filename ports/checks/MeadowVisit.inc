            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    var land=new Landform(seed);
                    a=dev.deepwell.world.Transect.frame(seed,land,Stratum.CITY);
                    int y=dev.deepwell.world.Landmark.forCell(seed,land,0,0,Stratum.CITY).y();
                    path=new int[][]{{0,y+1,25},{0,y+1,16},{-5,y+1,16},{-14,dev.deepwell.world.ClockMeadow.ridge(-14,y)+1,16},
                            {-19,dev.deepwell.world.ClockMeadow.ridge(-19,y)+1,16},{-26,-252,16},{-30,dev.deepwell.world.ClockMeadow.ridge(-30,y)+1,16},
                            {-34,dev.deepwell.world.ClockMeadow.ridge(-34,y)+1,16},{-43,-262,16},{-51,-265,16},{-51,-271,31},
                            {-58,-271,31},{-66,-271,31},{-66,-276,13},{-66,-276,2}};
                    views=new int[][]{{0,y+2,16},{-10,y+1,16},{-5,y+1,14},{-24,-242,11},{-25,-242,10},{-26,-252,14},
                            {-40,-249,23},{-42,-247,24},{-43,-262,18},{-54,-269,34},{-65,-270,38},{-58,-271,33},
                            {-63,-270,9},{-64,-274,2},{-63,-276,0}};
                    var start=a.point(0,y+1,25);
                    w.getChunk(start);
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                mc.options.hudHidden=true;next(82);
            }
            case 6 -> {
                if(!ready||p.getY()>-220)return;
                if(frame>1350)throw new IllegalStateException("Stopped "+index+" at "+p.getPos());
                if(!walk(mc,path[index]))return;
                int[] face=views[index];
                look(mc,face[0],face[1],face[2]);
                phase=60;wait=14;
            }
            case 60 -> {
                if(!ready)return;
                photo(mc,"meadow-"+names[index]);
                if(index==2||index==5||index==8||index==11||index==14){
                    var face=views[index];
                    var target=a.point(face[0],face[1],face[2]);
                    require(world.getBlockState(target).isOf(index==11?dev.deepwell.explore.Catalog.FLOWER:dev.deepwell.explore.Catalog.CASE),
                            "Bad sign or flower "+index);
                    use(mc,target);wait=18;
                }
                phase=++index==path.length?7:6;
            }
            case 7 -> {
                if(!ready)return;
                server(mc,player->{
                    require(a.point(-66,-276,2).equals(player.getBlockPos()),"Did not reach camp");
                    require(player.getHealth()==player.getMaxHealth(),"Hurt on downhill path");
                    var w=player.getServerWorld();
                    require(!dev.deepwell.explore.Folio.get(w).hollow(player.getUuid()),"Lost humanity on descent");
                    require(player.getInventory().count(dev.deepwell.explore.Catalog.FLOWER.asItem())==1,"Flower missing");
                    for(int i=0;i<5;i++){
                        int top=i==1||i==2?-261:-269;
                        for(int h=-276;h<=top;h++)
                            require(!w.isAir(a.point(-76+i*6,h,45+Math.abs(i-2))),"Unsupported pillar "+i+" at "+h);
                    }
                    require(player.getInventory().count(dev.deepwell.explore.Catalog.SPICE)==1,"No Eternal Fortune fruit from road");
                    Deepwell.LOG.info("[PLAYTEST] Walked from village gate past both clock faces to camp, picked an Eternal Fortune fruit at full health");
                    // Separate encounter. Step from the dry curbstone into the imitation.
                    var start=a.point(-58,-271,31);
                    w.getChunk(start);
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(36);
            }
            case 8 -> {
                if(!ready)return;
                look(mc,-58,-271,37);
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(w.getBlockState(a.point(-58,-271,37)).isOf(dev.deepwell.explore.Catalog.FALSE_BLOOM),"No mimic");
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,w.getServer());
                });
                next(13);
            }
            case 9 -> {
                if(!ready)return;
                if(frame==1)photo(mc,"meadow-mimic");
                if(!walk(mc,new int[]{-58,-271,37}))return;
                next(1);
            }
            case 10 -> {
                if(!ready)return;
                var bugs=world.getEntitiesByClass(dev.deepwell.wild.Hunter.class,p.getBoundingBox().expand(18),
                        e->e.kind().siteIndex()==dev.deepwell.wild.Ecology.SWARM&&e.isAlive());
                if(bugs.isEmpty()){
                    require(frame<100,"No insects on false flowers");
                    return;
                }
                var v=bugs.get(0).getPos().add(0,bugs.get(0).getHeight()*.45,0).subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-v.x,v.z)));
                p.setPitch((float)-Math.toDegrees(Math.atan2(v.y,Math.hypot(v.x,v.z))));
                if(frame==6||frame==15||frame==28)photo(mc,"meadow-swarm-"+frame);
                if(frame<29)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    var alive=w.getEntitiesByClass(dev.deepwell.wild.Hunter.class,player.getBoundingBox().expand(24),
                            e->e.kind().siteIndex()==dev.deepwell.wild.Ecology.SWARM&&e.isAlive());
                    require(!alive.isEmpty()&&alive.size()<=5,"Unexpected count "+alive.size());
                    Deepwell.LOG.info("[PLAYTEST] Both clock towers, safe harvest, camp and VI false bloom with {} insects",alive.size());
                });
                next(10);
            }
            case 11 -> {
                if(!ready)return;
                mc.options.hudHidden=false;
                Files.writeString(results.resolve("PASS.txt"),"Downhill to camp, false-flower encounter");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark a;
    private int index,pause;
    private volatile int[][] path,views;
    private static final String[] names={"throat","fork","note","last","last-near","base","later","later-near","broken","opening","flowers","pick","down","camp","case"};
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
        require(Math.abs(player.getY()-to[1])<.06,"Missed "+index+" expected "+end+" from "+player.getPos());
        Deepwell.LOG.info("[PLAYTEST] Meadow on foot {}, Y={}, hp={}",index,player.getY(),player.getHealth());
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
