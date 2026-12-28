            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(gate.up().equals(player.getBlockPos()),"Need a level deck");
                    require(!player.isCreative()&&!player.isSpectator(),"Not survival");
                    for(int i=1;i<=18;i++)require(w.isAir(gate.up(i)),"Natural roof at "+i);
                    // Simulate shelter. Refusing a launch must not take either stack.
                    w.setBlockState(gate.up(7),Blocks.COPPER_BLOCK.getDefaultState());
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.BOAT));
                    player.setStackInHand(Hand.OFF_HAND,new ItemStack(dev.deepwell.explore.Catalog.SHARD,2));
                    player.playerScreenHandler.sendContentUpdates();
                    w.getServer().getOverworld().setBlockState(bed.add(0,1,2),dev.deepwell.explore.Catalog.BOX.getDefaultState());
                });
                p.setYaw(0);p.setPitch(-9);
                next(25);
            }
            case 6 -> {
                if(!ready||!world.getBlockState(gate.up(7)).isOf(Blocks.COPPER_BLOCK))return;
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(13);
            }
            case 7 -> {
                if(!ready)return;
                photo(mc,"blocked");
                server(mc,player->{
                    require(player.getMainHandStack().getCount()==1&&player.getOffHandStack().getCount()==2,"Blocked launch took items");
                    var w=player.getServerWorld();
                    require(dev.deepwell.explore.Folio.get(w).pending(player.getUuid())==0,"Blocked launch queued delivery");
                    w.setBlockState(gate.up(7),Blocks.AIR.getDefaultState());
                });
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK);
                mc.options.hudHidden=true;
                p.setYaw(-23);p.setPitch(-16);
                next(16);
            }
            case 8 -> {
                if(!ready||!world.isAir(gate.up(7)))return;
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(15);
            }
            case 9 -> {
                if(!ready)return;
                photo(mc,"dispatch");
                require(p.getMainHandStack().isEmpty()&&p.getOffHandStack().isEmpty(),"Post debit");
                var list=world.getEntitiesByClass(dev.deepwell.explore.BalloonEntity.class,
                        new net.minecraft.util.math.Box(gate).expand(2,24,2),e->e.isAlive());
                require(list.size()==1,"No single outgoing balloon");
                launch=list.get(0).getY();
                mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                p.setPitch(-89.8f);
                next(12);
            }
            case 10 -> {
                if(!ready)return;
                photo(mc,"letter");
                server(mc,player->{
                    var w=player.getServerWorld();
                    var book=dev.deepwell.explore.Folio.get(w);
                    require(book.pending(player.getUuid())==1,"No single letter in the ledger");
                    var list=w.getEntitiesByClass(dev.deepwell.explore.BalloonEntity.class,new net.minecraft.util.math.Box(gate).expand(2,24,2),e->e.isAlive());
                    require(list.size()==1&&list.get(0).getY()>launch+.28,"Did not rise");
                    Deepwell.LOG.info("[PLAYTEST] Letter rose from {} to {} at the landing",launch,list.get(0).getY());
                });
                next(24);
            }
            case 11 -> {
                if(!ready)return;
                photo(mc,"letter-high");
                mc.options.hudHidden=false;
                p.setPitch(85);
                phase=17;wait=10;frame=0;
            }
            // RESTART
            case 20 -> {
                if(!ready || !world.getBlockState(gate).isOf(Content.GATE))return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var book=dev.deepwell.explore.Folio.get(w);
                    require(book.pending(player.getUuid())==1,"Missing posted item on reload");
                    require(w.getEntitiesByClass(dev.deepwell.explore.BalloonEntity.class,
                            new net.minecraft.util.math.Box(gate).expand(3,24,3),e->true).isEmpty(),"Cosmetic entity persisted");
                });
                next(12);
            }
            case 21 -> {
                if(!ready)return;
                use(mc,gate);
                next(160);
            }
            case 22 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD||!p.getBlockPos().equals(bed.up()))return;
                require(world.getBlockState(bed.add(0,1,2)).isOf(dev.deepwell.explore.Catalog.BOX),"Box missing");
                p.setYaw(0);p.setPitch(27);
                use(mc,bed.add(0,1,2));
                next(25);
            }
            case 23 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.SHARD)==2,"Not received");
                photo(mc,"received");
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(dev.deepwell.explore.Folio.get(w).pending(player.getUuid())==0,"Still queued");
                    require(player.getInventory().count(dev.deepwell.explore.Catalog.SHARD)==2,"Different count on server");
                    if(!player.getMainHandStack().isEmpty()) {
                        player.getInventory().setStack(7,player.getMainHandStack().copy());
                        player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                        player.playerScreenHandler.sendContentUpdates();
                    }
                });
                next(12);
            }
            case 24 -> {
                if(!ready)return;
                require(p.getMainHandStack().isEmpty(),"Need an empty hand for a second try");
                use(mc,bed.add(0,1,2));
                next(26);
            }
            case 25 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.SHARD)==2,"Duplicate delivery");
                Deepwell.LOG.info("[PLAYTEST] Blocked launch, flight, save and single delivery verified");
                Files.writeString(results.resolve("PASS.txt"),"Survival post, flight and one delivery after restart.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private double launch;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
