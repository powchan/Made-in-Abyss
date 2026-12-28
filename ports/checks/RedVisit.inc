            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var seed=dev.deepwell.ruins.Surveyor.seed(w);
                    dock=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.RIM);
                    seam=dev.deepwell.world.Transect.starterBed(dock,seed,true);
                    ore=dock.point(18,231,-65);
                    require(dock.u(gate.getX(),gate.getZ())==0 && gate.getY()==254,"Gate missed dock");
                    var found=dev.deepwell.explore.WhistleItem.nearest(w,gate.up(),48);
                    require(found!=null,"No first echo");
                    Deepwell.LOG.info("[PLAYTEST] Red whistle sees {} at deck {}",found,gate);
                    // Seed only the starting kit. Keep every later interaction
                    // on the client's normal path, with no teleport or extra gear.
                    var kit=new Item[]{dev.deepwell.explore.Catalog.WHISTLES.get(0),net.minecraft.item.Items.BRUSH,
                            net.minecraft.item.Items.IRON_PICKAXE,net.minecraft.item.Items.CRAFTING_TABLE,
                            dev.deepwell.explore.Catalog.BENCH.asItem(),net.minecraft.item.Items.PAPER,
                            net.minecraft.item.Items.COMPASS};
                    for(int i=0;i<kit.length;i++)player.getInventory().setStack(i,new ItemStack(kit[i]));
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,w.getServer());
                });
                next(13);
            }
            case 6 -> {
                if(!ready)return;
                require(p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.WHISTLES.get(0))&&!p.isCreative(),"Starting inventory");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(18);
            }
            case 7 -> {
                if(!ready)return;
                photo(mc,"echo");
                phase=51;frame=0;
            }
            // HOIST
            case 54 -> {
                if(!ready)return;
                if(!walk(mc,dock.point(7,231,-57)))return;
                next(4);
            }
            case 55 -> {
                if(!ready)return;
                if(frame==1)look(mc,seam);
                if(frame<6)return;
                if(frame==6)photo(mc,"side-path");
                if(!walk(mc,dock.point(7,231,-64)))return;
                next(5);
            }
            case 56 -> {
                if(!ready)return;
                if(frame==1)look(mc,seam);
                if(frame<12)return;
                if(frame==12)photo(mc,"outcrop");
                if(!walk(mc,dock.point(13,231,-65)))return;
                p.getInventory().selectedSlot=1;
                look(mc,seam);
                next(8);
            }
            case 57,58,59 -> {
                if(!ready)return;
                require(p.getBlockY()==231&&p.getHealth()==20,"Hazard in the first cut");
                require(world.getBlockState(seam).isOf(dev.deepwell.explore.Catalog.bed(Stratum.RIM))
                        &&world.getBlockState(seam).get(dev.deepwell.explore.DigBlock.DUST)==phase-57,"Brush step "+phase);
                require(seam.toCenterPos().squaredDistanceTo(p.getEyePos())<20.25,"Out of brush range");
                if(phase==59)photo(mc,"last-brush");
                use(mc,seam);
                next(12);
            }
            case 60 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.SEALED)==1
                        &&p.getInventory().count(dev.deepwell.explore.Catalog.SHARD)==2,"No real find");
                if(!walk(mc,dock.point(15,231,-65)))return;
                p.getInventory().selectedSlot=2;
                look(mc,ore);
                next(8);
            }
            case 61 -> {
                if(!ready)return;
                if(world.isAir(ore)){next(6);return;}
                if(frame==1){
                    require(world.getBlockState(ore).isOf(Content.ECHO_ORE)&&
                            mc.crosshairTarget instanceof BlockHitResult h&&h.getBlockPos().equals(ore),"Rock face obscured");
                    photo(mc,"ore");
                }
                require(frame<110,"Pick stalled");
                // Hidden windows don't capture a held mouse button. Send
                // the normal start and finish actions and wait long enough for
                // the server's Survival hardness check, durability and loot.
                if(frame==1||frame==31) {
                    var action=frame==1?
                            net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action.START_DESTROY_BLOCK:
                            net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK;
                    p.networkHandler.sendPacket(new net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket(
                            action,ore,((BlockHitResult)mc.crosshairTarget).getSide()));
                }
                if(frame%7==1)p.swingHand(Hand.MAIN_HAND);
            }
            case 62 -> {
                if(!ready)return;
                if(!walk(mc,dock.point(18,231,-65)))return;
                next(22);
            }
            case 63 -> {
                if(!ready)return;
                require(p.getInventory().count(Content.ECHO)==1&&p.getMainHandStack().getDamage()==1,"Missing ore drop or wear");
                if(!walk(mc,dock.point(7,231,-64)))return;
                next(5);
            }
            case 64 -> {
                if(!ready)return;
                if(!walk(mc,dock.point(7,231,-57)))return;
                next(4);
            }
            case 65 -> {
                if(!ready)return;
                if(!walk(mc,dock.point(0,231,-57)))return;
                next(5);
            }
            case 66 -> {
                if(!ready)return;
                if(!walk(mc,dock.point(0,231,-56)))return;
                next(5);
            }
            case 67 -> {
                if(!ready)return;
                if(frame==1) {
                    require(world.getBlockState(p.getBlockPos()).isOf(dev.deepwell.explore.Catalog.ROPE),"Missed rope "+p.getPos());
                    mc.options.jumpKey.setPressed(true);
                    p.setYaw((float)Math.toDegrees(Math.atan2(dock.dx(),-dock.dz())));p.setPitch(-43);
                }
                if(frame==62)photo(mc,"climb");
                require(frame<270,"Can't climb "+p.getPos());
                if(p.getY()<254)return;
                mc.options.jumpKey.setPressed(false);
                next(0);
            }
            case 68 -> {
                if(!ready)return;
                require(p.getY()>252,"Failed to step off at the top "+p.getPos());
                if(!walk(mc,dock.point(0,254,-60)))return;
                next(5);
            }
            case 69 -> {
                if(!ready)return;
                if(!walk(mc,dock.point(0,254,-72)))return;
                require(p.getHealth()==20&&!p.isCreative(),"Red whistle came home hurt");
                p.setPitch(37);look(mc,gate);
                next(14);
            }
            case 70 -> {
                if(!ready)return;
                require(gate.toCenterPos().squaredDistanceTo(p.getEyePos())<20.25,"Gate out of reach");
                photo(mc,"returned");
                use(mc,gate);
                next(42);
            }
            case 71 -> {
                if(!ready || world.getRegistryKey()!=World.OVERWORLD || !bed.up().equals(p.getBlockPos()))return;
                require(p.getHealth()==20&&!p.isCreative(),"Gate injured the player");
                p.getInventory().selectedSlot=3;
                look(mc,bed.add(0,0,2));
                next(8);
            }
            case 72 -> {
                if(!ready)return;
                use(mc,bed.add(0,0,2));
                next(8);
            }
            case 73 -> {
                if(!ready)return;
                require(world.getBlockState(bed.add(0,1,2)).isOf(Blocks.CRAFTING_TABLE),"Didn't place table");
                p.getInventory().selectedSlot=4;
                look(mc,bed.add(1,0,2));
                next(8);
            }
            case 74 -> {
                if(!ready)return;
                use(mc,bed.add(1,0,2));
                next(8);
            }
            case 75 -> {
                if(!ready)return;
                require(world.getBlockState(bed.add(1,1,2)).isOf(dev.deepwell.explore.Catalog.BENCH),"No appraisal bench");
                require(p.getInventory().getStack(7).isOf(dev.deepwell.explore.Catalog.SEALED),"Find missing in hotbar");
                p.getInventory().selectedSlot=7;
                look(mc,bed.add(1,1,2));
                next(10);
            }
            case 76 -> {
                if(!ready)return;
                use(mc,bed.add(1,1,2));
                next(22);
            }
            case 77 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.SUN_SPHERE))==1,"No sun sphere");
                photo(mc,"sun");
                p.getInventory().selectedSlot=3;
                look(mc,bed.add(0,1,2));
                next(6);
            }
            case 78 -> {
                if(!ready)return;
                use(mc,bed.add(0,1,2));next(10);
            }
            case 79 -> {
                if(!(p.currentScreenHandler instanceof net.minecraft.screen.CraftingScreenHandler))return;
                place(mc,net.minecraft.item.Items.PAPER,2,-1);
                place(mc,dev.deepwell.explore.Catalog.SHARD,4,6);
                place(mc,net.minecraft.item.Items.COMPASS,5,-1);
                place(mc,Content.ECHO,8,-1);
                next(18);
            }
            case 80 -> {
                require(p.currentScreenHandler.getSlot(0).getStack().isOf(dev.deepwell.depth.Band.CHART),"Ruin chart recipe");
                photo(mc,"chart-recipe");
                mc.interactionManager.clickSlot(p.currentScreenHandler.syncId,0,0,net.minecraft.screen.slot.SlotActionType.QUICK_MOVE,p);
                next(14);
            }
            case 81 -> { p.closeHandledScreen();next(10); }
            case 82 -> {
                if(!ready)return;
                server(mc,user->{
                    var inv=user.getInventory();
                    require(user.getServerWorld().getRegistryKey()==World.OVERWORLD&&!user.isCreative()&&user.getHealth()==20,"After trip");
                    require(inv.count(dev.deepwell.depth.Band.CHART)==1&&inv.count(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.SUN_SPHERE))==1,"Missing results on server");
                    require(inv.count(dev.deepwell.explore.Catalog.SHARD)==0&&inv.count(Content.ECHO)==0&&
                            inv.count(net.minecraft.item.Items.COMPASS)==0&&inv.count(net.minecraft.item.Items.PAPER)==0,"Wrong ingredients");
                });
                next(5);
            }
            case 83 -> {
                if(!ready)return;
                photo(mc,"home");
                Deepwell.LOG.info("[PLAYTEST] Red whistle round trip on foot, HP 20, appraised moon and crafted one chart");
                Files.writeString(results.resolve("PASS.txt"),"Red whistle, brush, mine, climb, gate, sun sphere and chart.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private static void place(MinecraftClient mc,Item item,int dest,int second){
        var p=mc.player;var ui=p.currentScreenHandler;
        for(int k=10;k<ui.slots.size();k++)if(ui.getSlot(k).getStack().isOf(item)){
            var pick=net.minecraft.screen.slot.SlotActionType.PICKUP;
            mc.interactionManager.clickSlot(ui.syncId,k,0,pick,p);
            mc.interactionManager.clickSlot(ui.syncId,dest,second<0?0:1,pick,p);
            if(second>0)mc.interactionManager.clickSlot(ui.syncId,second,0,pick,p);
            require(ui.getCursorStack().isEmpty(),"Stuck item on cursor");
            return;
        }
        throw new IllegalStateException("Missing ingredient "+item);
    }
    private static void look(MinecraftClient mc,BlockPos pos) {
        var p=mc.player;
        var d=pos.toCenterPos().subtract(p.getEyePos());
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
    private BlockPos seam,ore;
    private int ropeSteps;
    private double ropeDrop,lastHeight;
    private dev.deepwell.world.Landmark dock;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
