            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    a=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.GOBLETS);
                    var start=a.point(-12,1,0);
                    var pool=dev.deepwell.world.RefugeSpring.deep(a);
                    w.getChunk(start);w.getChunk(pool);
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setHealth(10);
                    player.getInventory().clear();
                    w.getGameRules().get(GameRules.NATURAL_REGENERATION).set(false,w.getServer());
                    var species=dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.BATHER);
                    for(var at:java.util.List.of(pool,pool.west(),pool.east(),pool.south())){
                        require(species.spawn(w,at,net.minecraft.entity.SpawnReason.NATURAL)!=null,"Cannot spawn fish "+at);
                    }
                });
                mc.options.hudHidden=true;
                next(74);
            }
            case 6 -> {
                if(!ready)return;
                if(frame>1050)throw new IllegalStateException("Stopped "+index+" at "+p.getPos()+" seeking "+java.util.Arrays.toString(path[index]));
                if(!walk(mc,path[index]))return;
                look(mc,-11,-2,18);
                phase=60;wait=11;
            }
            case 60 -> {
                if(!ready)return;
                photo(mc,"bath-step-"+index);
                if(++index==path.length){
                    phase=7;wait=17;
                }else phase=6;
            }
            case 7 -> {
                if(!ready)return;
                record(mc);
                require(p.isTouchingWater(),"Not bathing at "+p.getPos());
                look(mc,-11,-3,17);
                photo(mc,"bath-water");
                mc.options.hudHidden=false;
                next(86);
            }
            case 8 -> {
                if(!ready)return;
                look(mc,-12,-3,16);
                if(frame%35==0)record(mc);
                if(frame>360)throw new IllegalStateException("No healing. Player "+p.getPos()+" wet="+p.isTouchingWater());
                if(p.getHealth()<11)return;
                require(p.getBlockPos().equals(dev.deepwell.world.RefugeSpring.bath(a)),"Slid off shelf to "+p.getPos());
                photo(mc,"bath-health");
                server(mc,player->{
                    var w=player.getServerWorld();
                    var fish=w.getEntitiesByClass(dev.deepwell.wild.Resident.class,player.getBoundingBox().expand(7),
                            e->e.kind().siteIndex()==dev.deepwell.wild.Ecology.BATHER);
                    require(!w.getGameRules().getBoolean(GameRules.NATURAL_REGENERATION)&&player.getHealth()>10&&!fish.isEmpty(),"Not recovered");
                    Deepwell.LOG.info("[PLAYTEST] Spring fish tending patient, {} nearby, health {} at {}",fish.size(),player.getHealth(),player.getPos());
                });
                next(16);
            }
            case 9 -> {
                if(!ready)return;
                Files.writeString(results.resolve("PASS.txt"),"Observation from drying racks, recovery in shallow water");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark a;
    private int index,pause;
    private static final int[][] path={{-12,1,6},{-12,0,10},{-12,-1,14},{-12,-2,15}};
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
        Deepwell.LOG.info("[PLAYTEST] Spring on foot {}, Y={}, hp={}",index,player.getY(),player.getHealth());
        return true;
    }
    private void record(MinecraftClient mc){
        server(mc,player->{
            var w=player.getServerWorld();
            var fish=w.getEntitiesByClass(dev.deepwell.wild.Resident.class,player.getBoundingBox().expand(12),
                    e->e.kind().siteIndex()==dev.deepwell.wild.Ecology.BATHER);
            Deepwell.LOG.info("[PLAYTEST] Bath health {}, player {} wet={} velocity={} fish {}",
                    player.getHealth(), player.getPos(),player.isTouchingWater(), player.getVelocity(),
                    fish.stream().map(e->Math.round(100*e.distanceTo(player))+(e.special()?"!":"?")+(e.canSee(player)?"":"x")).toList());
        });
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
