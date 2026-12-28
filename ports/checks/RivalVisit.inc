            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var axis=new Landform(dev.deepwell.ruins.Surveyor.seed(w)).axis(0,0);
                    focal=new BlockPos(axis.x(),-273,axis.z());
                    for(int x=-32;x<=32;x+=16)for(int z=-32;z<=32;z+=16)w.getChunk(focal.add(x,0,z));
                    var obs=focal.south(30);
                    w.setBlockState(obs.down(),Blocks.STONE.getDefaultState());
                    w.setBlockState(obs,Blocks.AIR.getDefaultState());
                    w.setBlockState(obs.up(),Blocks.AIR.getDefaultState());
                    player.teleport(w,obs.getX()+.5,obs.getY(),obs.getZ()+.5,180,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,4000,0,false,false,false));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(51);
            }
            case 6 -> {
                if(!ready||focal==null||!world.isChunkLoaded(focal))return;
                mc.options.hudHidden=true;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var d=dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.DRAGON);
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,w.getServer());
                    var first=(dev.deepwell.wild.Hunter)d.spawn(w,focal,net.minecraft.entity.SpawnReason.NATURAL);
                    require(first!=null,"No first dragon");
                    require(dev.deepwell.wild.Habitat.challenge(w,first,player.getBlockPos()),"No second dragon");
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    var crowd=w.getEntitiesByType(d.type,new net.minecraft.util.math.Box(focal).expand(35),e->e.isAlive());
                    require(crowd.size()==2,"Wrong dragon count "+crowd.size());
                    var last=crowd.get(0)==first?crowd.get(1):crowd.get(0);
                    Vec3d mid=first.getPos().lerp(last.getPos(),.5);
                    Vec3d line=first.getPos().subtract(last.getPos()).normalize();
                    Vec3d normal=new Vec3d(line.z,0,-line.x);
                    if(mid.subtract(Vec3d.ofCenter(focal)).dotProduct(normal)>.1)normal=normal.multiply(-1);
                    // The camera alone is staged to watch a short, naturally resolved encounter.
                    var perch=mid.add(normal.multiply(12)).add(0,.5,0);
                    var floor=new BlockPos((int)Math.floor(perch.x),focal.getY(),(int)Math.floor(perch.z));
                    w.setBlockState(floor.down(),Blocks.STONE.getDefaultState());
                    require(w.isAir(floor)&&w.isAir(floor.up()),"No free viewpoint");
                    var look=mid.subtract(perch);
                    player.teleport(w,perch.x,focal.getY(),perch.z,(float)Math.toDegrees(Math.atan2(-look.x,look.z)),0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    contestant=first;challenger=(dev.deepwell.wild.Hunter)last;
                    clash=mid;
                });
                next(0);
            }
            case 7 -> {
                if(!ready||clash==null)return;
                var pair=world.getEntitiesByClass(dev.deepwell.wild.Hunter.class,
                        new net.minecraft.util.math.Box(focal).expand(37),h->h.getType()==dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.DRAGON).type&&h.isAlive());
                require(frame<145,"No confirmed impact. Rivals="+pair.size()+" client min="+closest+" server min="+serverMin);
                if(pair.size()!=2)return;
                var a=pair.get(0);var b=pair.get(1);
                Vec3d center=a.getPos().lerp(b.getPos(),.5).add(0,1.23,0);
                var delta=center.subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
                p.setPitch((float)-Math.toDegrees(Math.atan2(delta.y,Math.hypot(delta.x,delta.z))));
                double gap=a.distanceTo(b);
                if(!faced&&gap>12&&frame>=17){photo(mc,"rival-display");faced=true;}
                if(gap<closest)closest=gap;
                if(!dive&&gap<9.5){photo(mc,"rival-charge");dive=true;}
                // Client interpolation can hide the instant of contact. The server must
                // see the close pass AND both recovery timers turn on together.
                if(!impact&&burst){
                    require(dive&&serverMin<3.8,"No close-range impact");
                    photo(mc,"rival-clash");impact=true;since=frame;
                }
                if(impact&&!rain&&frame-since>=13){photo(mc,"rival-rain");rain=true;}
                if(rain&&frame-since>32){
                    photo(mc,"rival-separation");
                    require(faced&&gap>4&&p.isAlive()&&!p.hasStatusEffect(StatusEffects.POISON),"Missed separation or poisoned bystander");
                    server(mc,player->{
                        var w=player.getServerWorld();
                        var type=dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.DRAGON).type;
                        var list=w.getEntitiesByType(type,new net.minecraft.util.math.Box(focal).expand(37),e->e.isAlive());
                        require(list.size()==2,"Rivals vanished");
                        for(var h:list){
                            var tag=new net.minecraft.nbt.NbtCompound();
                            h.writeCustomDataToNbt(tag);
                            require(tag.getInt("ScaleRecovery")>0&&tag.getInt("RivalryRest")>0&&h.getTarget()==null,
                                    "No physical burst or immediate chase");
                        }
                        player.setStackInHand(Hand.MAIN_HAND,new ItemStack(Content.METER));
                    player.setStackInHand(Hand.OFF_HAND,new ItemStack(net.minecraft.item.Items.CLOCK));
                    player.playerScreenHandler.sendContentUpdates();
                    var journey=dev.deepwell.explore.Folio.get(w).journey(player.getUuid());
                    require(journey!=null&&journey.deepest()==Stratum.CITY&&journey.surface()>journey.subjective(),
                            "No clock drift");
                    Deepwell.LOG.info("[PLAYTEST] Two rivals burst their scales and separated, min={} current={}",closest,gap);
                    });
                    next(14);
                }
            }
            case 8 -> {
                if(!ready)return;
                require(p.getMainHandStack().isOf(Content.METER)&&p.getOffHandStack().isOf(net.minecraft.item.Items.CLOCK),"No clock and meter");
                mc.options.hudHidden=false;
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(10);
            }
            case 9 -> {
                if(!ready)return;
                photo(mc,"compare-clocks");
                Files.writeString(results.resolve("PASS.txt"),"Two dragons met in the lower city. Nearest server "+serverMin+", client "+closest);
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile BlockPos focal;
    private volatile Vec3d clash;
    private dev.deepwell.wild.Hunter contestant,challenger;
    private volatile double serverMin=200;
    private volatile boolean burst;
    private boolean unbroken;
    private static int recovery(dev.deepwell.wild.Hunter h){
        var tag=new net.minecraft.nbt.NbtCompound();
        h.writeCustomDataToNbt(tag);
        return tag.getInt("ScaleRecovery");
    }
    private void followContest(net.minecraft.server.world.ServerWorld w){
        if(contestant==null||challenger==null||burst||contestant.getWorld()!=w||challenger.getWorld()!=w)return;
        if(!contestant.isAlive()||!challenger.isAlive())return;
        double gap=contestant.distanceTo(challenger);
        if(gap<serverMin)serverMin=gap;
        if(gap>=10)return;
        int a=recovery(contestant),b=recovery(challenger);
        if(a==0&&b==0)unbroken=true;
        if(unbroken&&a>=119&&b>=119&&serverMin<3.8){
            Deepwell.LOG.info("[PLAYTEST] Server impact nearest={} recovery={} and {}",serverMin,a,b);
            burst=true;
        }
    }
    private double closest=200;
    private boolean faced,dive,impact,rain;
    private int since;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
