            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var seed=dev.deepwell.ruins.Surveyor.seed(w);
                    dock=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.RIM);
                    seam=dev.deepwell.world.Transect.starterBed(dock,seed,true);
                    sunSeam=dev.deepwell.world.Transect.starterBed(dock,seed,false);
                    ore=dock.point(18,231,-65);upperOre=dock.point(18,232,-66);
                    require(dock.u(gate.getX(),gate.getZ())==0 && gate.getY()==254,"Gate missed dock");
                    var found=dev.deepwell.explore.WhistleItem.nearest(w,gate.up(),48);
                    require(found!=null,"No first echo");
                    Deepwell.LOG.info("[PLAYTEST] Red whistle sees {} at deck {}",found,gate);
                    // Seed only the starting kit. Keep every later interaction
                    // on the client's normal path, with no teleport or extra gear.
                    require(player.getArmor()==0&&player.getInventory().count(entryItem())==1,"No original compass or unexpected armour");
                    var kit=new Item[]{dev.deepwell.explore.Catalog.WHISTLES.get(0),net.minecraft.item.Items.BRUSH,
                            net.minecraft.item.Items.IRON_PICKAXE,net.minecraft.item.Items.CRAFTING_TABLE,
                            dev.deepwell.explore.Catalog.BENCH.asItem(),net.minecraft.item.Items.PAPER,
                            net.minecraft.item.Items.COMPASS};
                    for(int i=0;i<kit.length;i++)player.getInventory().setStack(i,new ItemStack(kit[i]));
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,w.getServer());
                    require(w.getDifficulty()==Difficulty.NORMAL&&!w.getGameRules().getBoolean(GameRules.NATURAL_REGENERATION)
                            &&w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING),"Not normal survival");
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
                require(world.getBlockState(seam).get(dev.deepwell.explore.DigBlock.MOON)!=seam.equals(sunSeam),"Seams have the same pattern");
                if(phase==59)photo(mc,seam.equals(sunSeam)?"second-brush":"last-brush");
                use(mc,seam);
                next(12);
            }
            case 60 -> {
                if(!ready)return;
                if(!seam.equals(sunSeam)){
                    require(p.getInventory().count(dev.deepwell.explore.Catalog.SEALED)==1
                            &&p.getInventory().count(dev.deepwell.explore.Catalog.SHARD)==2,"Missing first find");
                    server(mc,user->require(sunSeam.equals(dev.deepwell.explore.WhistleItem.nearest(
                            user.getServerWorld(),user.getBlockPos(),48)),"Second whistle pointed elsewhere"));
                    p.getInventory().selectedSlot=0;
                    look(mc,sunSeam);
                    phase=84;frame=0;wait=8;return;
                }
                require(p.getInventory().count(dev.deepwell.explore.Catalog.SEALED)==2
                        &&p.getInventory().count(dev.deepwell.explore.Catalog.SHARD)==4
                        &&p.getInventory().getStack(1).getDamage()==2,"Missing second find or brush wear");
                if(!walk(mc,dock.point(15,231,-65)))return;
                p.getInventory().selectedSlot=2;
                look(mc,ore);
                next(8);
            }
            case 84 -> {
                if(!ready||p.getItemCooldownManager().isCoolingDown(p.getMainHandStack().getItem()))return;
                require(p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.WHISTLES.get(0)),"No second whistle");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(15);
            }
            case 85 -> {
                if(!ready)return;
                require(p.getItemCooldownManager().isCoolingDown(dev.deepwell.explore.Catalog.WHISTLES.get(0)),"Second whistle did not sound");
                photo(mc,"second-echo");
                seam=sunSeam;
                p.getInventory().selectedSlot=1;
                look(mc,seam);
                phase=57;frame=0;wait=10;
            }
            case 61 -> {
                if(!ready)return;
                if(world.isAir(ore)){next(6);return;}
                if(frame==1){
                    require(world.getBlockState(ore).isOf(Content.ECHO_ORE)&&
                            mc.crosshairTarget instanceof BlockHitResult h&&h.getBlockPos().equals(ore),"Rock face obscured");
                    photo(mc,ore.equals(upperOre)?"upper-ore":"ore");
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
                if(!ore.equals(upperOre)){
                    ore=upperOre;
                    look(mc,ore);
                    phase=61;frame=0;wait=10;return;
                }
                if(!walk(mc,dock.point(18,231,-65)))return;
                next(22);
            }
            case 63 -> {
                if(!ready)return;
                require(p.getInventory().count(Content.ECHO)==2&&p.getMainHandStack().getDamage()==2,"Missing ore drop or wear");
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
                var inv=p.getInventory();
                int other=-1;
                for(int k=9;k<36;k++)if(inv.getStack(k).isOf(dev.deepwell.explore.Catalog.SEALED))other=k;
                require(other>=9&&p.currentScreenHandler==p.playerScreenHandler,"No second sealed item");
                mc.interactionManager.clickSlot(p.currentScreenHandler.syncId,other,7,
                        net.minecraft.screen.slot.SlotActionType.SWAP,p);
                phase=86;frame=0;wait=12;
            }
            case 86 -> {
                if(!ready)return;
                require(p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.SEALED)
                        &&!dev.deepwell.explore.FindItem.reverse(p.getMainHandStack())&&p.getOffHandStack().isEmpty(),"Missing sun find");
                use(mc,bed.add(1,1,2));next(16);
            }
            case 87 -> {
                if(!ready)return;
                require(p.getInventory().count(entryItem())==2&&p.getInventory().count(dev.deepwell.explore.Catalog.SEALED)==0,"No spare star compass");
                photo(mc,"spare-compass");
                p.getInventory().selectedSlot=3;
                look(mc,bed.add(0,1,2));
                phase=78;frame=0;wait=8;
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
                    require(inv.count(dev.deepwell.explore.Catalog.SHARD)==2&&inv.count(Content.ECHO)==1&&inv.count(entryItem())==2&&
                            inv.count(net.minecraft.item.Items.COMPASS)==0&&inv.count(net.minecraft.item.Items.PAPER)==0,"Wrong ingredients");
                    require(user.getArmor()==0&&inv.getStack(1).getDamage()==2&&inv.getStack(2).getDamage()==2,"Unexpected armour or tool wear");
                    Deepwell.LOG.info("[PLAYTEST] Red supply check: normal, no armour, natural spawns, no regeneration, 2 appraisals, 2 star compasses, 1 sun sphere, 1 chart, 2 shards, 1 echo left");
                });
                next(5);
            }
            case 83 -> {
                if(!ready)return;
                photo(mc,"home");
                Deepwell.LOG.info("[PLAYTEST] Red whistle round trip on foot, HP 20, appraised both patterns and crafted one chart");
                // The first trip is complete. Only now add a display stand at home
                // to test its light independently of the starter material budget.
                server(mc,user->{
                    var ow=user.getServerWorld();
                    var target=bed.add(-1,1,2);
                    require(ow.isAir(target)&&ow.setBlockState(target,dev.deepwell.explore.Catalog.STAND.getDefaultState()),
                            "Home stand position occupied");
                    require(ow.getBlockState(target).getLuminance()==0,"Stand already lit");
                });
                select(mc,dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.SUN_SPHERE));
                p.setPitch(-50);
                phase=88;frame=0;wait=12;
            }
            case 88 -> {
                if(!ready)return;
                require(p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.SUN_SPHERE)),"Wrong relic in hand");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(16);
            }
            case 89 -> {
                if(!ready)return;
                require(!p.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.NIGHT_VISION),"Overworld casting");
                look(mc,bed.add(-1,1,2));next(8);
            }
            case 90 -> {
                if(!ready)return;
                use(mc,bed.add(-1,1,2));next(20);
            }
            case 91 -> {
                if(!ready)return;
                var here=bed.add(-1,1,2);
                require(p.getMainHandStack().isEmpty()&&world.getBlockState(here).getLuminance()==15,"Display did not light up");
                server(mc,user->{
                    var ow=user.getServerWorld();
                    require(ow.getBlockState(here).getLuminance()==15&&
                            ow.getLightLevel(net.minecraft.world.LightType.BLOCK,here)==15,"No actual light");
                });
                photo(mc,"sun-home");next(5);
            }
            case 92 -> {
                if(!ready)return;
                use(mc,bed.add(-1,1,2));next(15);
            }
            case 93 -> {
                if(!ready)return;
                require(world.getBlockState(bed.add(-1,1,2)).getLuminance()==0&&
                        p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.SUN_SPHERE)),"Sphere retrieval");
                require(p.getInventory().count(entryItem())==2&&p.getInventory().getStack(26).isOf(entryItem()),"Missing spare");
                select(mc,entryItem());p.setPitch(-42);
                next(8);
            }
            case 94 -> {
                if(!ready)return;
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(36);
            }
            case 95 -> {
                if(!ready||!Deepwell.inside(world))return;
                require(p.getBlockPos().equals(gate.up()),"Spare compass did not lead to the same gate");
                select(mc,dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.SUN_SPHERE));
                p.setPitch(-18);next(10);
            }
            case 96 -> {
                if(!ready)return;
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);next(15);
            }
            case 97 -> {
                if(!ready)return;
                var vision=p.getStatusEffect(net.minecraft.entity.effect.StatusEffects.NIGHT_VISION);
                require(vision!=null&&vision.getDuration()>365&&vision.getDuration()<=440,"No temporary night vision");
                server(mc,user->{
                    var effect=user.getStatusEffect(net.minecraft.entity.effect.StatusEffects.NIGHT_VISION);
                    require(effect!=null&&effect.getDuration()>360&&effect.getDuration()<=440,"Server disagrees");
                    Deepwell.LOG.info("[PLAYTEST] Stand 0 to 15 to 0, no hand effect at home, same gate with spare compass, night vision {} ticks remaining",effect.getDuration());
                });
                photo(mc,"sun-deep");
                select(mc,null);look(mc,gate);next(10);
            }
            case 98 -> {
                if(!ready)return;
                require(p.getMainHandStack().isEmpty(),"No free hand");
                use(mc,gate);next(42);
            }
            case 99 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD)return;
                require(p.getBlockPos().equals(bed.up())&&p.getHealth()==20&&p.getInventory().count(entryItem())==2,
                        "Second return did not preserve the inventory and arrival");
                Files.writeString(results.resolve("PASS.txt"),"Red whistle, brush, mine, climb, gate, sun sphere and chart. Appraised both, kept two compasses and one echo.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private static void select(MinecraftClient mc,Item item){
        var p=mc.player;var inv=p.getInventory();
        require(p.currentScreenHandler==p.playerScreenHandler,"Unexpected screen");
        for(int k=0;k<36;k++){
            if(k==26)continue; // Original compass stays put.
            var stack=inv.getStack(k);
            if(item==null ? !stack.isEmpty() : !stack.isOf(item))continue;
            if(k>=9)mc.interactionManager.clickSlot(p.currentScreenHandler.syncId,k,4,
                    net.minecraft.screen.slot.SlotActionType.SWAP,p);
            inv.selectedSlot=k<9?k:4;
            return;
        }
        throw new IllegalStateException("Missing hotbar choice "+item);
    }
    private static void place(MinecraftClient mc,Item item,int dest,int second){
        var p=mc.player;var ui=p.currentScreenHandler;
        for(int k=10;k<ui.slots.size();k++)if(ui.getSlot(k).getStack().isOf(item)){
            var pick=net.minecraft.screen.slot.SlotActionType.PICKUP;
            mc.interactionManager.clickSlot(ui.syncId,k,0,pick,p);
            mc.interactionManager.clickSlot(ui.syncId,dest,1,pick,p);
            if(second>0)mc.interactionManager.clickSlot(ui.syncId,second,1,pick,p);
            if(!ui.getCursorStack().isEmpty())mc.interactionManager.clickSlot(ui.syncId,k,0,pick,p);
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
    private BlockPos seam,sunSeam,ore,upperOre;
    private int ropeSteps;
    private double ropeDrop,lastHeight;
    private dev.deepwell.world.Landmark dock;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
