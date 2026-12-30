            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    f=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.SEA);
                    var start=f.point(-3,-132,-54);
                    var at=f.point(-9,-136,-54);
                    w.getChunk(start);w.getChunk(at);
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    var kind=dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.HAMA);
                    var fish=kind.spawn(w,at,net.minecraft.entity.SpawnReason.NATURAL);
                    require(fish!=null,"No opening");
                    id=fish.getId();
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.getInventory().clear();
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.BAIT));
                    player.setStackInHand(Hand.OFF_HAND,new ItemStack(net.minecraft.item.Items.FISHING_ROD));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(60);
            }
            case 6 -> {
                if(!ready)return;
                var d=f.point(-9,-133,-54).toCenterPos().subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
                p.setPitch(22);
                next(13);
            }
            case 7 -> {
                if(!ready)return;
                photo(mc,"fishing-hole");
                mc.options.useKey.setPressed(true);
                next(1);
            }
            case 8 -> {
                mc.options.useKey.setPressed(false);
                if(!ready||p.fishHook==null){
                    if(frame>40)throw new IllegalStateException("Use key did not cast");
                    return;
                }
                next(22);
            }
            case 9 -> {
                if(!ready)return;
                var hook=p.fishHook;
                require(hook!=null,"Bobber disappeared");
                if(frame==2)photo(mc,"fishing-cast");
                if(frame>350)throw new IllegalStateException("No bite at "+hook.getPos());
                if(frame%6==1)server(mc,player->{
                    var w=player.getServerWorld();
                    var fish=(dev.deepwell.wild.Resident)w.getEntityById(id);
                    require(fish!=null,"Lost fish");
                    var b=player.fishHook;
                    require(b!=null,"Server bobber lost");
                    bite=fish.atLine(b);
                    if(bite||frame%42==1)Deepwell.LOG.info("[PLAYTEST] Angler {} float {} wet={} fish {} biting={}",
                            player.getPos(),b.getPos(),b.isTouchingWater(),fish.getPos(),bite);
                });
                if(!bite)return;
                next(10);
            }
            case 10 -> {
                if(!ready)return;
                photo(mc,"fishing-bite");
                mc.options.useKey.setPressed(true);
                next(1);
            }
            case 11 -> {
                mc.options.useKey.setPressed(false);
                next(24);
            }
            case 12 -> {
                if(!ready)return;
                require(p.fishHook==null,"Client float stuck");
                require(p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.HAMA),"Hand "+p.getMainHandStack());
                photo(mc,"fishing-up");
                server(mc,player->{
                    var w=player.getServerWorld();
                    var inv=player.getInventory();
                    require(player.fishHook==null&&w.getEntityById(id)==null,"Fish or float left behind");
                    require(inv.count(dev.deepwell.explore.Catalog.HAMA)==1&&inv.count(dev.deepwell.explore.Catalog.BAIT)==0,"Catch mismatch");
                    require(player.getOffHandStack().getDamage()==1,"Rod wear "+player.getOffHandStack());
                    Deepwell.LOG.info("[PLAYTEST] Reeled one actual Hamashirama on last bait with one point of rod wear");
                });
                next(14);
            }
            case 13 -> {
                if(!ready)return;
                Files.writeString(results.resolve("PASS.txt"),"Baited line and open ice");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark f;
    private volatile int id;
    private volatile boolean bite;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
