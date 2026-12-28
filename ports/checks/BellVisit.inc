            case 5 -> {
                if(!ready)return;
                require(!p.isCreative() && gate.up().equals(p.getBlockPos()),"Unexpected arrival");
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    var station=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.SEA);
                    altar=station.point(0,0,17);
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    require(w.getBlockState(altar).isOf(dev.deepwell.explore.Catalog.CRADLE),"No altar");
                    player.teleport(w,altar.getX()+.5,altar.getY()+1,altar.getZ()+.5,0,89);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,dev.deepwell.explore.WhistleItem.attune(player));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(40);
            }
            case 6 -> {
                if(!ready||!p.getBlockPos().equals(altar.up())||!world.isChunkLoaded(altar)||
                        !p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.WHISTLES.get(4)))return;
                photo(mc,"fifth");
                require(!p.isCreative()&&p.getHealth()==20,"Staged rider not ready");
                use(mc,altar);
                next(30);
            }
            case 7 -> {
                if(!ready)return;
                require(p.getVehicle() instanceof dev.deepwell.explore.DivingBellEntity,"Not aboard");
                seat(p,p.getVehicle());
                server(mc,player->{
                    ride=(dev.deepwell.explore.DivingBellEntity)player.getVehicle();
                    seat(player,ride);
                    transientVehicle(ride);
                    Deepwell.LOG.info("[PLAYTEST] Verified pilot offsets on both sides");
                });
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK);
                p.setPitch(8);
                next(13);
            }
            case 8 -> {
                if(!ready)return;
                photo(mc,"seated");
                mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                next(1);
            }
            case 9 -> {
                if(!ready)return;
                int y=p.getBlockY();
                if(y>=-196 && y<=-153)seen.set(-153-y);
                if(p.hasVehicle()||y>-196)return;
                require(!p.isCreative()&&p.isAlive()&&p.getHealth()==20&&seen.cardinality()==44,
                        "Not all depths seen "+seen);
                photo(mc,"sixth");
                server(mc,player->{
                    require(!player.hasVehicle()&&player.getBlockY()<-192&&player.isAlive()&&player.getHealth()==20,
                            "Rider still aboard or injured");
                    require(ride!=null&&!ride.isAlive()&&ride.descent()==176&&Math.abs(ride.getY()+196)<.001,
                            "Incomplete trip");
                    Deepwell.LOG.info("[PLAYTEST] Verified 176 steps and 44 depths");
                });
                next(9);
            }
            case 10 -> {
                if(!ready)return;
                // Start the second independent test at the camp. There is no
                // normal path from the bell to the gondola without climbing.
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    var tree=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.FOREST);
                    lower=dev.deepwell.explore.GondolaEntity.berth(tree,false);
                    upper=dev.deepwell.explore.GondolaEntity.berth(tree,true);
                    w.getChunk(lower);
                    w.getChunk(upper);
                    player.changeGameMode(net.minecraft.world.GameMode.CREATIVE);
                    player.teleport(w,lower.getX()+.5,lower.getY()+1,lower.getZ()+.5,0,89);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(32);
            }
            case 11 -> {
                if(!ready || !p.isCreative() || !p.getBlockPos().equals(lower.up()))return;
                server(mc,player->{
                    player.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);
                    player.getAbilities().flying=false;player.sendAbilitiesUpdate();
                });
                next(25);
            }
            case 12,14 -> {
                var origin=phase==12?lower:upper;
                if(!ready||!world.isChunkLoaded(origin))return;
                require(!p.isCreative()&&!p.isSpectator()&&p.getMainHandStack().isEmpty()
                        &&p.getBlockPos().equals(origin.up()),"Test rider off pad "+p.getPos());
                require(world.getBlockState(origin).isOf(dev.deepwell.explore.Catalog.HOIST),"No tree lift");
                boarded=false;climbs=0;prior=p.getY();
                use(mc,origin);
                next(0);
            }
            case 13,15 -> {
                if(!ready)return;
                require(frame<400,"Hoist failed at "+phase+" "+p.getPos());
                if(p.hasVehicle()){
                    require(p.getVehicle() instanceof dev.deepwell.explore.GondolaEntity,"Wrong conveyance");
                    if(!boarded) {
                        boarded=true;
                        server(mc,player->{
                            require(player.getVehicle() instanceof dev.deepwell.explore.GondolaEntity,"No server lift");
                            transientVehicle(player.getVehicle());
                        });
                    }
                    if(frame==80)photo(mc,phase==13?"lift-up":"lift-down");
                    double moved=Math.abs(p.getY()-prior);
                    if(moved>.004)climbs++;
                    require(moved<1.4,"Discontinuous lift "+moved);
                    prior=p.getY();return;
                }
                if(!boarded)return;
                var target=phase==13?upper:lower;
                require(climbs>=100&&p.getBlockPos().equals(target.up())&&p.isAlive()&&p.getHealth()==20,
                        "Missed landing "+p.getPos()+" moves="+climbs);
                server(mc,player->{
                    require(!player.hasVehicle()&&player.getBlockPos().equals(target.up()),"Lift ended out of sync");
                    Deepwell.LOG.info("[PLAYTEST] Server verified lift at {}",target);
                });
                p.setPitch(89);
                next(24);
            }
            case 16 -> {
                if(!ready)return;
                Files.writeString(results.resolve("PASS.txt"),"Pilot seat, 176 steps, all 44 depths, dismount and two tree lift trips passed.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private static void seat(net.minecraft.entity.Entity rider,net.minecraft.entity.Entity vehicle){
        require(vehicle!=null&&Math.abs(rider.getX()-vehicle.getX())<.002&&
                Math.abs(rider.getY()-vehicle.getY()-.21)<.002&&Math.abs(rider.getZ()-vehicle.getZ()+.18)<.002,
                "Incorrect pilot offset at "+rider.getPos());
    }
    protected static void use(MinecraftClient mc,BlockPos target){
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(target).add(0,.5,0),Direction.UP,target,false));
    }
    private static void transientVehicle(net.minecraft.entity.Entity e){
        var data=new net.minecraft.nbt.NbtCompound();
        require(!e.saveNbt(data) && !e.saveSelfNbt(data) && data.isEmpty(),"Temporary vehicle would be saved");
    }
    private BlockPos altar,lower,upper;
    private int climbs;
    private double prior;
    private boolean boarded;
    private final java.util.BitSet seen=new java.util.BitSet(44);
    private dev.deepwell.explore.DivingBellEntity ride;
}
