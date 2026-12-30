            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    f=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.RIM);
                    nest=dev.deepwell.world.BeakRoost.marker(f);
                    var start=f.point(31,227,-61);
                    w.getChunk(start);w.getChunk(nest);
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.getInventory().clear();
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.GOLD_NUGGET));
                    player.getInventory().setStack(2,new ItemStack(net.minecraft.item.Items.WHEAT_SEEDS));
                    player.playerScreenHandler.sendContentUpdates();
                    w.getGameRules().get(GameRules.DO_MOB_GRIEFING).set(true,w.getServer());
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                });
                next(68);
            }
            case 6 -> {
                if(!ready)return;
                require(p.getBlockPos().equals(f.point(31,227,-61)),"Missed roost bank");
                aim(mc,nest.toCenterPos());
                server(mc,player->{
                    var w=player.getServerWorld();
                    var at=f.point(31,228,-60);
                    var bird=dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.HAMMER).spawn(w,at,net.minecraft.entity.SpawnReason.NATURAL);
                    require(bird!=null,"Failed to place bird");
                    id=bird.getId();
                });
                next(2);
            }
            case 7 -> {
                if(!ready)return;
                var e=world.getEntityById(id);
                if(e==null)return;
                aim(mc,e.getEyePos());
                if(!(mc.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult h&&h.getEntity()==e)){
                    if(frame>90)throw new IllegalStateException("Not in reach "+e.getPos()+" from "+p.getPos());
                    return;
                }
                server(mc,player->{
                    var w=player.getServerWorld();
                    var bird=w.getEntityById(id);
                    Deepwell.LOG.info("[PLAYTEST] Roost at {} {} bird {} allowed {}",nest,w.getBlockState(nest),bird.getPos(),w.canPlayerModifyAt(player,nest));
                });
                photo(mc,"beak-offer");mc.options.useKey.setPressed(true);next(1);
            }
            case 8 -> {
                mc.options.useKey.setPressed(false);
                next(7);
            }
            case 9 -> {
                if(!ready)return;
                var e=(dev.deepwell.wild.Resident)world.getEntityById(id);
                if(e!=null)aim(mc,e.getEyePos());
                if(frame==2){
                    photo(mc,"beak-taken");
                    }
                if(frame==14){
                    require(p.getMainHandStack().isEmpty(),"Bird refused "+p.getMainHandStack());
                }
                if(world.getBlockState(nest).get(dev.deepwell.explore.BeakNest.GLINT)){
                    next(9);
                }else if(frame>175)throw new IllegalStateException("No delivery");
            }
            case 10 -> {
                if(!ready)return;
                var eye=p.getEyePos();
                var mid=eye.lerp(nest.toCenterPos(),.816);
                aim(mc,new Vec3d(mid.x,nest.getY()+.28,mid.z));
                next(13);
            }
            case 11 -> {
                if(!ready)return;
                photo(mc,"beak-nest");
                require(mc.crosshairTarget instanceof BlockHitResult hit&&hit.getBlockPos().equals(nest),
                        "Cannot reach the nest from the boardwalk, aiming at "+mc.crosshairTarget.getPos());
                mc.options.useKey.setPressed(true);next(1);
            }
            case 12 -> {
                mc.options.useKey.setPressed(false);
                next(20);
            }
            case 13 -> {
                if(!ready)return;
                require(p.getInventory().count(Content.ECHO)==1&&p.getInventory().count(net.minecraft.item.Items.GOLD_NUGGET)==1,
                        "Missing nest loot");
                photo(mc,"beak-shard");
                p.getInventory().selectedSlot=2;
                next(9);
            }
            case 14 -> {
                if(!ready)return;
                var bird=world.getEntityById(id);
                require(bird!=null,"No bird");
                aim(mc,bird.getEyePos());
                if(!(mc.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult h&&h.getEntity()==bird)){
                    if(frame>190)throw new IllegalStateException("Bird did not approach for seed "+bird.getPos());
                    return;
                }
                mc.options.useKey.setPressed(true);next(1);
            }
            case 15 -> {
                mc.options.useKey.setPressed(false);
                next(18);
            }
            case 16 -> {
                if(!ready)return;
                photo(mc,"beak-down");
                server(mc,player->{
                    var w=player.getServerWorld();
                    var inv=player.getInventory();
                    require(inv.count(dev.deepwell.explore.Catalog.QUILL)==1&&inv.count(net.minecraft.item.Items.WHEAT_SEEDS)==0,"Failed to feed");
                    require(inv.count(Content.ECHO)==1&&inv.count(net.minecraft.item.Items.GOLD_NUGGET)==1,"Gifts lost");
                    require(!w.getBlockState(nest).get(dev.deepwell.explore.BeakNest.LINED)
                        &&!w.getBlockState(nest).get(dev.deepwell.explore.BeakNest.GLINT),"Nest did not empty");
                    Deepwell.LOG.info("[PLAYTEST] Hammerbeak returned the nugget to its nest. One shard and one quill.");
                });
                next(6);
            }
            case 17 -> {
                Files.writeString(results.resolve("PASS.txt"),"Bird collecting gold, emptied nest, dry down");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark f;
    private volatile BlockPos nest;
    private volatile int id;
    private static void aim(MinecraftClient mc,Vec3d pos){
        var p=mc.player;
        var d=pos.subtract(p.getEyePos());
        p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
