            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    a=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.VORTEX);
                    var start=a.point(21,-338,-57);
                    w.getChunk(start);
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                mc.options.hudHidden=true;next(72);
            }
            case 6 -> {
                if(!ready||p.getY()>-330)return;
                if(frame>1330)throw new IllegalStateException("Stopped "+index+" at "+p.getPos()+" seeking "+java.util.Arrays.toString(path[index]));
                if(last<0)require(p.getY()-last<.08,"Climbed at "+index+" from "+last+" to "+p.getY());
                last=p.getY();
                if(!walk(mc,path[index]))return;
                int[] face=views[index];
                look(mc,face[0],face[1],face[2]);
                phase=60;wait=14;
            }
            case 60 -> {
                if(!ready)return;
                photo(mc,"tide-"+names[index]);
                if(++index==path.length){
                    phase=7;wait=10;
                }else{
                    phase=6;wait=4;
                }
            }
            case 7 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(a.point(44,-352,-32).equals(player.getBlockPos()),"Missed lower join");
                    require(player.getHealth()==player.getMaxHealth(),"Took damage on descent");
                    require(w.getBlockState(a.point(73,-347,-44)).isOf(Blocks.WATER),"No water under cover");
                    Deepwell.LOG.info("[PLAYTEST] Walked the current to the spring and lower join without rising or taking damage");
                });
                next(10);
            }
            case 8 -> {
                if(!ready)return;
                mc.options.hudHidden=false;
                Files.writeString(results.resolve("PASS.txt"),"Level rendezvous and both joins on foot");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark a;
    private int index,pause;
    private double last;
    private static final String[] names={"spur","dawn","hanging","bend","shelf","pocket","pool","across","branch","return","join"};
    private static final int[][] path={
        {21,-338,-57},{32,-338,-57},{43,-339,-57},{54,-343,-57},{64,-346,-57},{64,-346,-44},
        {71,-346,-44},{64,-346,-44},{64,-346,-32},{54,-349,-32},{44,-352,-32}};
    private static final int[][] views={
        {45,-339,-57},{54,-334,-53},{53,-330,-51},{64,-345,-57},{64,-345,-39},{72,-345,-44},
        {73,-347,-44},{46,-337,-49},{44,-345,-53},{44,-351,-32},{50,-357,-23}};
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
        Deepwell.LOG.info("[PLAYTEST] Tide on foot {}, Y={}, hp={}",index,player.getY(),player.getHealth());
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
