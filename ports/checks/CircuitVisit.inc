            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    a=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.RIM);
                    require(player.getBlockPos().equals(gate.up()),"Didn't begin on top of compass gate");
                    var low=dev.deepwell.explore.GondolaEntity.berth(a,false);
                    w.getChunk(low);
                    var shaft=a.point(52,255,-47);
                    w.getChunk(shaft);
                    require(w.getBlockEntity(shaft) instanceof dev.deepwell.explore.MillSpindle wheel
                            && wheel.visibleSails(),"Missing or obstructed mill spindle");
                    require(dev.deepwell.explore.GondolaEntity.clear(w,a),"Cable not clear");
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                mc.options.hudHidden=true;
                next(30);
            }
            case 6 -> {
                if(!ready)return;
                if(frame>1500)throw new IllegalStateException("Stopped "+index+" at "+p.getPos()+" seeking "+java.util.Arrays.toString(path[index]));
                if(!walk(mc,path[index]))return;
                String pic=null;
                switch(index){
                    case 0 -> {look(mc,16,257,-70);pic="flags";}
                    case 1 -> {look(mc,25,255,-65);pic="bridge";}
                    case 2 -> {look(mc,26,251,-65);pic="top";}
                    case 4 -> {look(mc,58,250,-48);pic="skywalk";}
                    case 5 -> {look(mc,52,255,-47);pic="toward";}
                    case 6 -> {look(mc,63,250,-47);pic="hill";}
                    case 7 -> {look(mc,52,255,-47);pic="windmill";}
                    case 8 -> {look(mc,52,255,-47);pic="sails";}
                    case 10 -> {look(mc,47,239,-49);pic="steps";}
                    case 11 -> {look(mc,47,239,-47);pic="door";}
                    case 13 -> {look(mc,36,228,-60);pic="cot";}
                    case 14 -> {look(mc,35,235,-65);pic="spray";}
                    case 15 -> {look(mc,36,228,-55);pic="house";}
                    case 16 -> {look(mc,35,228,-53);pic="skull";}
                    case 17 -> {look(mc,35,228,-65);pic="falls";}
                    case 19 -> {look(mc,30,230,-59);pic="nest";}
                    case 20 -> {look(mc,26,229,-64);pic="car";}
                }
                if(pic!=null){
                    label=pic;phase=60;wait=12;
                }else if(++index==path.length){
                    require(p.getBlockPos().equals(a.point(26,227,-63))&&p.getHealth()==20,"Fell or missed low berth");
                    p.setPitch(89);mc.options.hudHidden=false;
                    next(10);
                }
            }
            case 60 -> {
                if(!ready)return;
                photo(mc,"quay-"+label);
                index++;phase=6;
            }
            case 7 -> {
                if(!ready)return;
                require(!p.isCreative()&&!p.isSpectator(),"Not survival");
                var low=dev.deepwell.explore.GondolaEntity.berth(a,false);
                require(mc.crosshairTarget instanceof BlockHitResult hit&&hit.getBlockPos().equals(low),"Not aiming at winch");
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,(BlockHitResult)mc.crosshairTarget);
                last=p.getY();next(0);
            }
            case 8 -> {
                if(!ready)return;
                require(frame<400,"Timed out waiting for Orth car "+p.getPos());
                if(p.hasVehicle()){
                    require(p.getVehicle() instanceof dev.deepwell.explore.GondolaEntity,"Wrong car");
                    if(frame%14==3)server(mc,observer->{
                        if(observer.hasStatusEffect(StatusEffects.NAUSEA)){
                            if(!felt)Deepwell.LOG.info("[PLAYTEST] Nausea while car was rising, server Y={}",observer.getY());
                            felt=true;
                        }
                    });
                    if(frame==17){
                        mc.options.hudHidden=true;
                        look(mc,36,230,-63);
                        mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);
                    }
                    if(frame==72)photo(mc,"quay-ascent");
                    if(frame==93){
                        mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                        look(mc,43,241,-63);
                    }
                    if(frame==156)photo(mc,"quay-ride");
                    if(frame==194)look(mc,26,254,-69);
                    double d=Math.abs(p.getY()-last);
                    if(d>.006){vertical++;largest=Math.max(largest,d);}
                    last=p.getY();return;
                }
                if(vertical==0)return;
                require(vertical>155&&largest<.72&&p.getBlockPos().equals(a.point(26,254,-67))&&p.getHealth()==20,
                    "Did not return "+p.getPos()+" "+vertical+" "+largest+" HP "+p.getHealth());
                server(mc,player->{
                    require(player.getBlockPos().equals(a.point(26,254,-67)),"Wrong berth server");
                    require(felt,"No ascent load while riding");
                    Deepwell.LOG.info("[PLAYTEST] Real walk past Orth mill, rest and roost, {} vertical steps with {}, health={} load confirmed",
                            vertical,largest,player.getHealth());
                });
                next(25);
            }
            case 9 -> {
                if(!ready||!walk(mc,new int[]{26,254,-70}))return;
                look(mc,0,254,-70);
                next(12);
            }
            case 10 -> {
                if(!ready)return;
                photo(mc,"quay-horizon");next(0);
            }
            case 11 -> {
                if(!ready||!walk(mc,new int[]{0,254,-70}))return;
                next(3);
            }
            case 12 -> {
                if(!ready)return;
                require(gate.getSquaredDistance(p.getBlockPos())<=12&&p.getHealth()==20,"No safe return from Orth");
                look(mc,0,254,a.v(gate.getX(),gate.getZ()));
                next(8);
            }
            case 13 -> {
                if(!ready)return;
                require(mc.crosshairTarget instanceof BlockHitResult hit&&hit.getBlockPos().equals(gate),"Not looking at gate");
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,(BlockHitResult)mc.crosshairTarget);
                next(24);
            }
            case 14 -> {
                if(!ready||Deepwell.inside(world))return;
                require(p.getBlockPos().equals(bed.up())&&p.getHealth()==20,"Missed starting point");
                mc.options.hudHidden=false;
                Deepwell.LOG.info("[PLAYTEST] Full circuit on foot and winch, back at gate with 20 health");
                Files.writeString(results.resolve("PASS.txt"),"Star hill from compass, mill, rest, lift and safe return to same gate");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark a;
    private int index,pause,vertical;
    private volatile boolean felt;
    private double last,largest;
    private String label;
    private static final int[][] path={
        {0,254,-70},{14,254,-70},{26,254,-70},{30,254,-70},{42,254,-62},{55,252,-54},{61,251,-50},
        {61,251,-45},{61,251,-42},{54,246,-42},{54,237,-54},{47,237,-54},{43,233,-54},{43,227,-61},
        {37,227,-61},{37,227,-59},{36,227,-56},{37,227,-57},{37,227,-61},{31,227,-61},{26,227,-61},{26,227,-63}};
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
        Deepwell.LOG.info("[PLAYTEST] Orth on foot {}, Y={}, hp={}",index,player.getY(),player.getHealth());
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
