            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    a=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.RIM);
                    require(player.getBlockPos().equals(gate.up()),"Start gate");
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.STAR_COMPASS)));
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                mc.options.hudHidden=true;
                next(35);
            }
            case 6 -> {
                if(!ready)return;
                if(frame>1550)throw new IllegalStateException("Stopped "+index+" at "+p.getPos()+" targeting "+a.point(path[index][0],path[index][1],path[index][2]));
                if(!walk(mc,path[index]))return;
                switch(index){
                    case 0 -> look(mc,-31,254,-74);
                    case 5 -> look(mc,-36,247,-64);
                    case 6 -> look(mc,-46,245,-60);
                    case 8 -> look(mc,-44,244,-60);
                    case 9 -> look(mc,-42,244,-49);
                    case 10 -> look(mc,-2,225,-43);
                    case 11 -> look(mc,4,226,-42);
                    case 12 -> look(mc,-2,242,-54);
                    case 13 -> look(mc,20,214,-41);
                    case 14 -> look(mc,21,214,-41);
                    default -> {index++;return;}
                }
                phase=60;wait=14;
            }
            case 60 -> {
                if(!ready)return;
                photo(mc,"bank-"+index);
                int done=index++;
                if(done==8){mc.options.sneakKey.setPressed(true);phase=7;wait=12;}
                else if(done==9){phase=11;wait=10;}
                else if(index==path.length){phase=12;wait=18;}
                else phase=6;
            }
            case 7 -> {
                if(!ready)return;
                require(p.isSneaking(),"Sneak not sent");
                look(mc,-44,244,-60);
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(16);
            }
            case 8 -> {
                mc.options.sneakKey.setPressed(false);
                require(mc.currentScreen instanceof dev.deepwell.client.CompassView,"No compass view");
                photo(mc,"bank-study");
                var screen=mc.currentScreen;
                for(int i=0;i<4;i++)require(screen.keyPressed(262,0,0),"Turn right");
                require(screen.keyPressed(32,0,0),"Lower");
                next(32);
            }
            case 9 -> {
                require(mc.currentScreen instanceof dev.deepwell.client.CompassView,"Closed early");
                photo(mc,"bank-glass");
                mc.currentScreen.close();
                next(18);
            }
            case 10 -> {
                if(!ready)return;
                require(p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.STAR_COMPASS)),"Spent compass");
                phase=6;
            }
            case 11 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var start=a.point(-4,231,-54);
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                });
                phase=6;wait=28;
            }
            case 12 -> {
                if(!ready)return;
                require(p.getHealth()==20,"Lost HP on steps: "+p.getHealth());
                mc.options.hudHidden=false;
                Deepwell.LOG.info("[PLAYTEST] Compass observed by spring; routes on foot to west shaft and trout pond, both at full health");
                Files.writeString(results.resolve("PASS.txt"),"Stone steps, lens, ark and pool at full health");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark a;
    private int index,pause;
    private static final int[][] path={
        {0,254,-79},{-12,254,-79},{-20,254,-77},{-27,254,-75},{-31,254,-74},
        {-36,254,-73},{-36,248,-64},{-41,245,-64},{-41,245,-60},{-41,245,-51},
        {-6,231,-54},{-6,225,-44},{0,225,-44},{6,225,-44},{18,215,-44}};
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
