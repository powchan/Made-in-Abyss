            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    f=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.RIM);
                    var start=f.point(40,227,-55);
                    pot=f.point(40,228,-57); fire=f.point(35,227,-53);
                    smoker=f.point(40,227,-53);bench=f.point(39,227,-53);
                    w.getChunk(start);w.getChunk(fire);
                    require(w.getBlockState(pot).isOf(dev.deepwell.explore.Catalog.POT)&&w.getBlockEntity(smoker)!=null,"No kitchen");
                    require(w.getBlockState(fire).isOf(Blocks.CAMPFIRE)&&w.getBlockEntity(fire)!=null,"No firepit");
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    var inv=player.getInventory();
                    inv.clear();
                    inv.setStack(1,new ItemStack(dev.deepwell.explore.Catalog.TROUT));
                    inv.setStack(2,new ItemStack(dev.deepwell.explore.Catalog.MISO,2));
                    inv.setStack(3,new ItemStack(dev.deepwell.explore.Catalog.SAINONA));
                    inv.setStack(4,new ItemStack(net.minecraft.item.Items.BOWL));
                    inv.setStack(5,new ItemStack(net.minecraft.item.Items.COAL));
                    inv.setStack(6,new ItemStack(dev.deepwell.explore.Catalog.QUILL));
                    inv.setStack(7,new ItemStack(dev.deepwell.explore.Catalog.POULTRY));
                    player.setStackInHand(Hand.OFF_HAND,new ItemStack(dev.deepwell.explore.Catalog.SPICE));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(56);
            }
            case 6 -> {
                if(!ready)return;
                look(mc,pot.down());
                next(6);
            }
            case 7 -> {
                if(!ready)return;
                require(p.getMainHandStack().isEmpty(),"Unexpected food");
                use(mc,pot.down());
                next(14);
            }
            case 8 -> {
                if(!ready)return;
                require(world.getBlockState(pot.down()).get(dev.deepwell.explore.HeatStone.ON),"Stove cold");
                look(mc,pot);p.getInventory().selectedSlot=1;
                next(11);
            }
            case 9 -> {
                if(!ready)return;
                photo(mc,"pot-stock");
                use(mc,pot);next(20);
            }
            case 10 -> {
                if(!ready)return;
                int stage=world.getBlockState(pot).get(dev.deepwell.explore.PotBlock.MEAL);
                require(stage==7||stage==8,"Missing stock "+stage);
                if(stage==7)return;
                p.getInventory().selectedSlot=2;
                next(12);
            }
            case 11 -> {
                if(!ready)return;
                photo(mc,"pot-miso");use(mc,pot);next(14);
            }
            case 12 -> {
                if(!ready)return;
                require(world.getBlockState(pot).get(dev.deepwell.explore.PotBlock.MEAL)==9,"Miso");
                p.getInventory().selectedSlot=8;
                look(mc,pot.down());
                next(8);
            }
            case 13 -> {
                if(!ready)return;
                use(mc,pot.down());next(9);
            }
            case 14 -> {
                if(!ready)return;
                require(!world.getBlockState(pot.down()).get(dev.deepwell.explore.HeatStone.ON),"Stove did not go out");
                look(mc,pot);p.getInventory().selectedSlot=3;next(10);
            }
            case 15 -> {
                if(!ready)return;
                use(mc,pot);next(9);
            }
            case 16 -> {
                if(!ready)return;
                require(world.getBlockState(pot).get(dev.deepwell.explore.PotBlock.MEAL)==10,"Herb");
                p.getInventory().selectedSlot=4;next(10);
            }
            case 17 -> {
                if(!ready)return;
                photo(mc,"pot-serve");use(mc,pot);next(14);
            }
            case 18 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.RIKO_SOUP)==1&&p.getInventory().count(dev.deepwell.explore.Catalog.LIVER)==1,
                        "No soup or liver");
                look(mc,smoker);next(7);
            }
            case 19 -> {
                if(!ready)return;
                use(mc,smoker);next(9);
            }
            case 20 -> {
                if(!(p.currentScreenHandler instanceof net.minecraft.screen.SmokerScreenHandler))return;
                place(mc,dev.deepwell.explore.Catalog.LIVER,0,-1);
                place(mc,net.minecraft.item.Items.COAL,1,-1);next(24);
            }
            case 21 -> {
                if(!p.currentScreenHandler.getSlot(2).getStack().isOf(dev.deepwell.explore.Catalog.SMOKED_LIVER))return;
                photo(mc,"pot-smoke");
                take(mc,2);next(12);
            }
            case 22 -> {p.closeHandledScreen();next(12);}
            case 23 -> {
                if(!ready)return;
                look(mc,bench);use(mc,bench);next(15);
            }
            case 24 -> {
                if(!(p.currentScreenHandler instanceof net.minecraft.screen.CraftingScreenHandler))return;
                place(mc,dev.deepwell.explore.Catalog.SMOKED_LIVER,1,-1);
                place(mc,dev.deepwell.explore.Catalog.MISO,5,-1);
                next(13);
            }
            case 25 -> {
                require(p.currentScreenHandler.getSlot(0).getStack().isOf(dev.deepwell.explore.Catalog.STORED_LIVER),"Miso preservation");
                photo(mc,"pot-preserve");take(mc,0);next(14);
            }
            case 26 -> {p.closeHandledScreen();next(12);}
            case 27 -> {
                if(!ready)return;
                server(mc,player->{
                    var inv=player.getInventory();
                    require(inv.count(dev.deepwell.explore.Catalog.RIKO_SOUP)==1&&inv.count(dev.deepwell.explore.Catalog.STORED_LIVER)==1&&inv.count(dev.deepwell.explore.Catalog.MISO)==0,"Wrong cooked items");
                    var at=f.point(35,227,-55);
                    player.teleport(player.getServerWorld(),at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);
                });
                next(27);
            }
            case 28 -> {
                if(!ready)return;
                require(!world.getBlockState(fire).get(net.minecraft.state.property.Properties.LIT),"Already lit");
                p.getInventory().selectedSlot=6;look(mc,fire.up());
                next(12);
            }
            case 29 -> {
                if(!ready)return;
                photo(mc,"pan-down");use(mc,fire.up());next(16);
            }
            case 30 -> {
                if(!ready)return;
                require(world.getBlockState(fire).get(net.minecraft.state.property.Properties.LIT)&&p.getMainHandStack().isEmpty(),"Did not light");
                p.getInventory().selectedSlot=7;next(8);
            }
            case 31 -> {
                if(!ready)return;
                use(mc,fire.up());next(18);
            }
            case 32 -> {
                if(!ready)return;
                if(frame==10)photo(mc,"pan-heat");
                int stage=world.getBlockState(fire.up()).get(dev.deepwell.explore.BeakSkull.MEAL);
                require(stage==2||stage==5,"Missing poultry "+stage);
                if(stage==2)return;
                photo(mc,"pan-roast");use(mc,fire.up());next(25);
            }
            case 33 -> {
                if(!ready)return;
                server(mc,player->{
                    var inv=player.getInventory();
                    require(inv.count(dev.deepwell.explore.Catalog.ROAST_BIRD)==1&&inv.count(dev.deepwell.explore.Catalog.QUILL)==0,"Missing bird");
                    require(inv.count(dev.deepwell.explore.Catalog.RIKO_SOUP)==1&&inv.count(dev.deepwell.explore.Catalog.STORED_LIVER)==1&&inv.count(dev.deepwell.explore.Catalog.LIVER)==0,"Receipt");
                    Deepwell.LOG.info("[PLAYTEST] Cooked fish soup and preserved liver. Lit the cold fire with down and collected one roast bird.");
                });
                next(10);
            }
            case 34 -> {
                Files.writeString(results.resolve("PASS.txt"),"Soup, smoked liver, tinder and roast");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile dev.deepwell.world.Landmark f;
    private volatile BlockPos pot,fire,smoker,bench;
    private void take(MinecraftClient mc,int n){
        var p=mc.player;
        mc.interactionManager.clickSlot(p.currentScreenHandler.syncId,n,0,net.minecraft.screen.slot.SlotActionType.QUICK_MOVE,p);
    }
    private static void place(MinecraftClient mc,Item item,int dest,int second){
        var p=mc.player;var ui=p.currentScreenHandler;
        for(int k=3;k<ui.slots.size();k++)if(ui.getSlot(k).getStack().isOf(item)){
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
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
