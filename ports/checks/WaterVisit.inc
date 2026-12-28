            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    f=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.CITY);
                    sampleSite=f.point(49,-225,1);light=f.point(56,-224,10);
                    var foot=f.point(49,-224,4);
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    player.teleport(w,foot.getX()+.5,foot.getY(),foot.getZ()+.5,0,20);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.getInventory().setStack(0,new ItemStack(net.minecraft.item.Items.GLASS_BOTTLE,2));
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(59);
            }
            case 6 -> {
                if(!ready)return;
                require(!p.isCreative()&&world.getBlockState(sampleSite).isOf(dev.deepwell.explore.Catalog.MIMIC),"No pool "+sampleSite);
                look(mc,sampleSite);next(14);
            }
            case 7,8 -> {
                if(!ready)return;
                if(phase==7)photo(mc,"sample-pool");
                require(mc.crosshairTarget instanceof BlockHitResult hit&&world.getBlockState(hit.getBlockPos()).isOf(dev.deepwell.explore.Catalog.MIMIC),"Pool out of reach "+p.getPos()+" "+mc.crosshairTarget);
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,(BlockHitResult)mc.crosshairTarget);
                next(13);
            }
            case 9,10,11 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.SAMPLE)==2,"2 samples missing");
                // Enter along the open aisle. The northern pier at (51,5)
                // has a knee-high base at v=6 and a case stands at (52,8).
                var goal=phase==9?f.point(49,-224,7):phase==10?f.point(54,-224,7):f.point(55,-224,8);
                if(!walk(mc,goal))return;
                if(phase==10)photo(mc,"sample-aisle");
                next(4);
            }
            case 12 -> {
                if(!ready)return;
                look(mc,light);
                require(world.getBlockState(light).isOf(dev.deepwell.explore.Catalog.STONE_LIGHT),"No stone lamp");
                require(p.getMainHandStack().isEmpty(),"Still holding glass");
                next(8);
            }
            case 13,14 -> {
                if(!ready)return;
                require(mc.crosshairTarget instanceof BlockHitResult hit&&hit.getBlockPos().equals(light),"Lamp out of reach "+p.getPos());
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,(BlockHitResult)mc.crosshairTarget);
                if(phase==13)p.getInventory().selectedSlot=1;
                next(12);
            }
            case 15 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.CYST)==1
                        &&p.getInventory().count(net.minecraft.item.Items.GLASS_BOTTLE)==1
                        &&p.getInventory().count(dev.deepwell.explore.Catalog.SAMPLE)==1
                        &&!p.hasStatusEffect(StatusEffects.POISON),"Lamp did not reveal the sample");
                photo(mc,"sample-lamp");
                p.setPitch(-36);
                next(5);
            }
            case 16 -> {
                if(!ready)return;
                mc.options.useKey.setPressed(true);
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(0);
            }
            case 17 -> {
                if(!ready)return;
                if(frame==16)photo(mc,"sample-drink");
                require(frame<75,"No illness from drinking on client");
                if(!p.hasStatusEffect(StatusEffects.POISON))return;
                mc.options.useKey.setPressed(false);p.setPitch(9);next(12);
            }
            case 18 -> {
                if(!ready)return;
                require(p.hasStatusEffect(StatusEffects.HUNGER)&&p.hasStatusEffect(StatusEffects.SLOWNESS)
                        &&p.getInventory().count(net.minecraft.item.Items.GLASS_BOTTLE)==2
                        &&p.getInventory().count(dev.deepwell.explore.Catalog.SAMPLE)==0,"Lost bottle or incorrect effect");
                photo(mc,"sample-sick");
                server(mc,player->{
                    require(player.hasStatusEffect(StatusEffects.POISON)&&player.getInventory().count(net.minecraft.item.Items.GLASS_BOTTLE)==2,
                            "Server disagreed with client");
                    Deepwell.LOG.info("[PLAYTEST] Two bottles recovered. Lamp safe. Drink triggered illness.");
                });
                next(0);
            }
            case 19 -> {
                Files.writeString(results.resolve("PASS.txt"),"Took two samples. Walked to lamp. Tested one and drank one.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private dev.deepwell.world.Landmark f;
    private BlockPos sampleSite,light;
    private static void look(MinecraftClient mc,BlockPos pos) {
        var p=mc.player;
        var d=pos.toCenterPos().add(0,.41,0).subtract(p.getEyePos());
        p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));
    }
    private boolean walk(MinecraftClient mc,BlockPos goal) {
        var p=mc.player;
        double dx=goal.getX()+.5-p.getX(),dz=goal.getZ()+.5-p.getZ();
        if(frame>138)throw new IllegalStateException("Blocked going to "+goal+" from "+p.getPos());
        boolean reached=Math.hypot(dx,dz)<.32;
        if(!reached){
            p.setYaw((float)Math.toDegrees(Math.atan2(-dx,dz)));p.setPitch(16);
        }
        mc.options.forwardKey.setPressed(!reached);
        return reached;
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
