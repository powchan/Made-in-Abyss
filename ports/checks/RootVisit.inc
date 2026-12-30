            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    a=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.FAULT);
                    var start=a.point(-47,85,-70);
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
                if(!ready||p.getY()>100)return;
                if(frame>1400)throw new IllegalStateException("Stopped "+index+" at "+p.getPos());
                if(index==2){
                    require(p.getY()>=57.99,"Fell below the ledge");
                    BlockPos knot=a.point(-47,85,-90);
                    if(!descending){
                        var d=knot.toCenterPos().subtract(p.getPos());
                        if(Math.hypot(d.x,d.z)>.38){
                            p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
                            p.setPitch(38);
                            mc.options.forwardKey.setPressed(true);
                            return;
                        }
                        mc.options.forwardKey.setPressed(false);descending=true;
                    }
                    if(p.getY()>58.01){
                        require(p.isClimbing(),"Missed rope at "+p.getPos());
                        if(slide++==5)look(mc,-47,60,-90);
                        if(slide==44)photo(mc,"root-rope");
                        if(slide==125)look(mc,-39,59,-90);
                        return;
                    }
                    require(slide>150&&slide<220,"Unexpected descent "+slide);
                    Deepwell.LOG.info("[PLAYTEST] Root slide {} climbing samples. Landed at {}, HP {}",slide,p.getPos(),p.getHealth());
                }else if(!walk(mc,path[index]))return;
                int[] face=views[index];
                look(mc,face[0],face[1],face[2]);
                phase=60;wait=14;
            }
            case 60 -> {
                if(!ready)return;
                photo(mc,"root-"+names[index]);
                if(index==4) {
                    var fruit=a.point(-16,61,-90);
                    require(world.getBlockState(fruit).isOf(dev.deepwell.explore.Catalog.FRUIT_VINE),"Vine gone");
                    mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,
                            new BlockHitResult(Vec3d.ofCenter(fruit),Direction.DOWN,fruit,false));
                    wait=21;
                }
                if(++index==path.length){
                    phase=7;wait=16;
                }else phase=6;
            }
            case 7 -> {
                if(!ready)return;
                server(mc,player->{
                    require(a.point(-15,58,-80).equals(player.getBlockPos()),"Missed lower join");
                    require(player.getHealth()==player.getMaxHealth(),"Took damage on descent");
                    require(player.getInventory().count(dev.deepwell.explore.Catalog.FRUIT)==2,"No fruit");
                    Deepwell.LOG.info("[PLAYTEST] On foot from upper tunnel to lower gallery, harvested two Baracocha fruits");
                });
                next(10);
            }
            case 8 -> {
                if(!ready)return;
                mc.options.hudHidden=false;
                Files.writeString(results.resolve("PASS.txt"),"Root shaft and fruit harvest");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark a;
    private int index,pause,slide;
    private boolean descending;
    private static final String[] names={"turn","lip","foot","nook","fruit","den","join"};
    private static final int[][] path={{-47,85,-70},{-47,85,-88},{-47,58,-90},{-35,58,-90},{-18,58,-90},{-15,58,-90},{-15,58,-80}};
    private static final int[][] views={{-47,86,-83},{-47,84,-90},{-33,59,-90},{-34,59,-92},{-15,60,-90},{-15,59,-81},{-8,55,-79}};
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
        Deepwell.LOG.info("[PLAYTEST] Root on foot {}, Y={}, hp={}",index,player.getY(),player.getHealth());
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
