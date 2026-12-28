            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    ServerWorld w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    var f=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.CITY);
                    pack=dev.deepwell.explore.MemoryItem.pack(f);
                    floor=f.point(-54,-276,10);
                    var camp=f.point(-63,-276,0);
                    yaw=(float)Math.toDegrees(Math.atan2(floor.getX()-camp.getX(),camp.getZ()-floor.getZ()));
                    float towards=(float)Math.toDegrees(Math.atan2(floor.getX()-pack.getX(),pack.getZ()-floor.getZ()));
                    w.getChunk(pack);w.getChunk(floor);w.getChunk(camp);
                    require(w.getBlockState(pack).isOf(dev.deepwell.explore.Catalog.CASE),"Missing case");
                    player.getInventory().clear();
                    player.teleport(w,floor.getX()+.5,floor.getY(),floor.getZ()+.5,towards,25);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,1300,0,false,false,false));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(93);
            }
            case 6 -> {
                if(!ready||!world.isChunkLoaded(pack))return;
                require(p.getBlockPos().equals(floor) && p.getMainHandStack().isEmpty(),"Traveller moved");
                photo(mc,"memory-pack");
                use(mc,pack);
                next(24);
            }
            case 7 -> {
                if(!ready)return;
                require(p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.RECORDER),"Not holding recorder");
                photo(mc,"memory-find");
                p.setYaw(yaw);p.setPitch(1);
                mc.options.sneakKey.setPressed(true);
                next(18);
            }
            case 8 -> {
                if(!ready)return;
                require(p.isSneaking()&&!p.isCreative()&&!p.isSpectator(),"Not recording in survival");
                photo(mc,"memory-view");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(18);
            }
            case 9 -> {
                mc.options.sneakKey.setPressed(false);
                if(!ready)return;
                var captured=dev.deepwell.explore.MemoryItem.read(p.getMainHandStack());
                require(captured!=null&&captured.at().equals(floor),"Did not receive image");
                image=captured.pixels().clone();
                var colors=new java.util.HashSet<Byte>();
                for(byte value:image)colors.add(value);
                require(colors.size()>=5,"Empty exposure");
                photo(mc,"memory-recorded");
                Deepwell.LOG.info("[PLAYTEST] recorded {} pixels in {} tones at {}",image.length,colors.size(),floor);
                next(65);
            }
            case 10 -> {
                if(!ready)return;
                require(!p.isSneaking(),"Crouch held");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(18);
            }
            case 11 -> {
                require(mc.currentScreen instanceof dev.deepwell.client.MemoryView,"No viewer");
                photo(mc,"memory-replay");
                mc.currentScreen.close();
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(java.util.Arrays.equals(image,dev.deepwell.explore.MemoryItem.read(player.getMainHandStack()).pixels()),
                            "Server and client disagree");
                    player.changeGameMode(GameMode.CREATIVE);
                    player.teleport(w,gate.getX()+.5,gate.getY()+1,gate.getZ()+.5,20,88);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.changeGameMode(GameMode.SURVIVAL);
                });
                next(94);
            }
            case 12 -> {
                if(!ready||!world.isChunkLoaded(gate))return;
                require(gate.up().equals(p.getBlockPos()),"Away from gate");
                use(mc,gate);next(94);
            }
            case 13 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD)return;
                require(!p.isCreative()&&p.getBlockPos().equals(bed.up()),"Did not return");
                require(java.util.Arrays.equals(image,dev.deepwell.explore.MemoryItem.read(p.getMainHandStack()).pixels()),"Image lost between dimensions");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);next(17);
            }
            case 14 -> {
                require(mc.currentScreen instanceof dev.deepwell.client.MemoryView,"No viewer at home");
                photo(mc,"memory-return");
                mc.currentScreen.close();
                Files.writeString(results.resolve("PASS.txt"),"Survival recovery, recording and replay. Relocated to gate for Overworld return. Same terrain image at home.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private float yaw;
    private BlockPos pack,floor;
    private byte[] image;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
