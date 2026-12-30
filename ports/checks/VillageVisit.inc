            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    a=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.CITY);
                    var start=a.point(4,1,-2);
                    w.getChunk(start);
                    w.getChunk(a.marker());
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.getInventory().clear();
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.PAPER));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(85);
            }
            case 6 -> {
                if(!ready||!p.getBlockPos().equals(a.point(4,1,-2))||!world.isChunkLoaded(a.marker()))return;
                var target=a.point(7,1,-2);
                require(world.getBlockState(target).isOf(dev.deepwell.explore.Catalog.SCALE),"No scale");
                var v=Vec3d.ofCenter(target).subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-v.x,v.z)));
                p.setPitch((float)-Math.toDegrees(Math.atan2(v.y,Math.hypot(v.x,v.z))));
                next(20);
            }
            case 7 -> {
                if(!ready)return;
                photo(mc,"sketch-scales");
                use(mc,a.point(7,1,-2));
                next(18);
            }
            case 8 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.PLAN)==1,"No village map");
                require(a.equals(dev.deepwell.explore.VillageMap.read(p.getMainHandStack())),"Wrong sketch origin "+p.getMainHandStack());
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(19);
            }
            case 9 -> {
                require(mc.currentScreen instanceof dev.deepwell.client.VillageSheet,"No viewer");
                photo(mc,"sketch-market");
                require(mc.currentScreen.keyPressed(57,0,0),"Keyboard navigation");
                next(12);
            }
            case 10 -> {
                var s=mc.currentScreen;
                photo(mc,"sketch-eye");
                require(s.mouseClicked((s.width-308)/2+119,(s.height-220)/2+123,0),"Click on inn");
                next(12);
            }
            case 11 -> {
                photo(mc,"sketch-inn");
                var s=mc.currentScreen;
                require(s.mouseClicked((s.width-308)/2+232,(s.height-220)/2+131,0),"Location list");
                next(12);
            }
            case 12 -> {
                photo(mc,"sketch-wheel");
                mc.currentScreen.close();
                server(mc,player->{
                    require(a.equals(dev.deepwell.explore.VillageMap.read(player.getMainHandStack())),"Server and client disagree");
                    Deepwell.LOG.info("[PLAYTEST] Village map made at scales, keyboard and clicks tested, origin {} dir {}:{}",a.marker(),a.dx(),a.dz());
                });
                next(14);
            }
            case 13 -> {
                if(!ready)return;
                Files.writeString(results.resolve("PASS.txt"),"Village map acquired and navigated");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark a;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
