            case 7 -> {
                if(!book(mc))return;
                choose(mc,11);next(54);
            }
            case 8 -> {
                require(book(mc),"No confirmation before sale");
                photo(mc,"02-hearts");
                click(mc,220,169,1);next(18);
            }
            case 9 -> {
                if(!ready||p.getMaxHealth()!=16)return;
                server(mc,player->{
                    require(player.getMaxHealth()==16,"Wrong price");
                    var chest=player.getEnderChestInventory();
                    require(chest.isEmpty(),"Unexpected preexisting inventory");
                    var inv=player.getInventory();
                    for(int i=0;i<36;i++)if(!inv.getStack(i).isEmpty()){
                        var stack=inv.getStack(i);
                        require(chest.isEmpty()&&stack.isOf(dev.deepwell.explore.Catalog.PEARL)&&stack.getCount()==16,"Unexpected payment");
                        chest.setStack(0,inv.removeStack(i));
                    }
                    checkDeposit(player);
                    require(inv.isEmpty(),"Carried input");
                    player.playerScreenHandler.sendContentUpdates();
                });next(12);
            }
            case 10 -> {
                if(!ready||!p.getMainHandStack().isEmpty())return;
                use(mc,town.point(8,-9,9));next(15);
            }
            case 11 -> {
                if(!book(mc))return;
                require(p.currentScreenHandler.getSlot(11).getStack().isOf(net.minecraft.item.Items.GRAY_DYE),"Heart can be sold twice");
                choose(mc,32);next(55);
            }
            case 12 -> {
                require(book(mc),"No confirmation before staying");
                click(mc,220,169,1);next(32);
            }
            case 13 -> {
                if(!ready||!p.hasStatusEffect(dev.deepwell.explore.Catalog.PLEDGE))return;
                server(mc,player->{
                    owner=dev.deepwell.explore.VillageBook.of(player).id();
                    resident(player);
                    moveTo(player,town.point(0,1,-5),town.point(-14,1,-10));
                });next(45);
            }
            case 14 -> {
                if(!ready||!p.isOnGround())return;
                beforeMove=p;
                server(mc,player->{
                    resident(player);
                    var w=player.getServerWorld();
                    var bedInVillage=town.point(-16,1,-11);
                    require(w.getBlockState(bedInVillage).isOf(dev.deepwell.explore.Catalog.COCOON),"Missing cocoon fixture");
                    w.removeBlock(bedInVillage,false);
                    var surface=w.getServer().getOverworld();
                    player.teleport(surface,bed.getX()+.5,bed.getY()+1,bed.getZ()+.5,0,0);
                    require(player.getServerWorld()==surface,"External dimension move did not execute");
                    Deepwell.LOG.info("[PLAYTEST] Cocoon removed. External move to Overworld accepted");
                });next(4);
            }
            case 15 -> {
                if(!ready||!Deepwell.inside(world)||!p.isOnGround())return;
                if(p==beforeMove)return;
                requireSynced(p,"after return");
                beforeMove=null;
                // Assert immediately. Render a few frames before capturing the new world.
                server(mc,this::resident);
                next(42);
            }
            case 16 -> {
                if(!ready)return;
                requireSynced(p,"before save");
                photo(mc,"03-recalled");
                next(3);
            }
            // SAVE_AND_LOAD
            case 19 -> {
                if(!ready||!Deepwell.inside(world)||!p.isOnGround()||!p.hasStatusEffect(dev.deepwell.explore.Catalog.PLEDGE))return;
                require(p.getMaxHealth()==16,"Heart restored on disk");
                if(!aimedAfterLoad){p.setPitch(25);aimedAfterLoad=true;wait=42;return;}
                photo(mc,"04-still-here");
                server(mc,player->{
                    resident(player);
                    require(!player.getServerWorld().getBlockState(town.point(-16,1,-11)).isOf(dev.deepwell.explore.Catalog.COCOON),
                            "World did not remember removed bed");
                    Deepwell.LOG.info("[PLAYTEST] Enforced while bound after restart");
                    player.kill();
                });next(35);
            }
            case 20, 27 -> {
                if(!(mc.currentScreen instanceof net.minecraft.client.gui.screen.DeathScreen))return;
                require(p!=null&&!p.isAlive(),"Missing vanilla death");
                photo(mc,phase==20?"05-first-death":"09-next-death");
                p.requestRespawn();
                next(65);
            }
            case 21 -> {
                if(!ready||!p.isAlive()||!p.isOnGround()||!Deepwell.inside(world))return;
                requireSynced(p,"after respawn");
                photo(mc,"06-returned");
                server(mc,player->{
                    resident(player);
                    Deepwell.LOG.info("[PLAYTEST] First life respawned as resident with 16 HP and one deposit");
                });next(12);
            }
            case 22 -> {
                if(!ready)return;
                require(p.getInventory().isEmpty(),"Occupied inventory on rebirth");
                p.setPitch(90);mc.options.sneakKey.setPressed(true);
                next(0);
            }
            case 23 -> {
                if(!book(mc)){
                    if(ready){p.setPitch(90);mc.options.sneakKey.setPressed(true);}
                    require(frame<300,"Fallback office did not open");
                    return;
                }
                mc.options.sneakKey.setPressed(false);
                next(12);
            }
            case 24 -> {
                require(book(mc),"Kneeling menu closed");
                photo(mc,"07-kneel");
                choose(mc,34);next(55);
            }
            case 25 -> {
                require(book(mc),"Missing retirement confirmation");
                click(mc,220,169,1);next(65);
            }
            case 26 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD||!p.isOnGround())return;
                require(p.getMaxHealth()==20&&!p.hasStatusEffect(dev.deepwell.explore.Catalog.PLEDGE),"Successor still under vow");
                photo(mc,"08-next");
                server(mc,player->{
                    successor=dev.deepwell.explore.VillageBook.of(player).id();
                    fresh(player);
                    Deepwell.LOG.info("[PLAYTEST] Handoff on bare ground confirmed");
                    player.kill();
                });next(35);
            }
            case 28 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD||!p.isAlive()||!p.isOnGround())return;
                require(p.getMaxHealth()==20&&!p.hasStatusEffect(dev.deepwell.explore.Catalog.PLEDGE),"Second life forced back");
                server(mc,this::fresh);next(25);
            }
            case 29 -> {
                if(!ready)return;
                photo(mc,"10-free");
                Deepwell.LOG.info("[PLAYTEST] Continuity PASS: two real deaths, one handoff, one archived life, one payment");
                Files.writeString(results.resolve("PASS.txt"),"Separate survival respawns on both sides of an irreversible village handoff");
                stop=true;mc.scheduleStop();
            }
            default -> throw new IllegalStateException("Missing stage "+phase);
        }
    }

    private boolean aimedAfterLoad;
    private Object beforeMove;
    private static void requireSynced(net.minecraft.client.network.ClientPlayerEntity p, String event){
        var effect=p.getStatusEffect(dev.deepwell.explore.Catalog.PLEDGE);
        Deepwell.LOG.info("[PLAYTEST] Local body {} age={} max={} effect={}",event,p.age,p.getMaxHealth(),effect);
        require(p.getMaxHealth()==16&&effect!=null&&effect.getAmplifier()==10,
                "Wrong first body "+event+": max="+p.getMaxHealth()+" pledge="+effect);
    }
    private volatile java.util.UUID owner,successor;
    private volatile dev.deepwell.world.Landmark town;
    private void checkDeposit(ServerPlayerEntity player){
        var bank=player.getEnderChestInventory();
        require(bank.getStack(0).isOf(dev.deepwell.explore.Catalog.PEARL)&&bank.getStack(0).getCount()==16,"Lost pearls");
        for(int i=1;i<bank.size();i++)require(bank.getStack(i).isEmpty(),"Duplicated pearl payment");
        require(player.getInventory().count(dev.deepwell.explore.Catalog.PEARL)==0,"Payment in inventory");
    }
    private void resident(ServerPlayerEntity player){
        checkDeposit(player);
        var w=player.getServerWorld();
        var life=dev.deepwell.explore.VillageBook.of(player);
        require(life.id().equals(owner)&&life.generation()==1&&life.shape()==5&&life.lost(1),"Residence lost or replaced");
        require(player.isAlive()&&player.getMaxHealth()==16&&player.getHealth()<=16,"Price lost");
        require(dev.deepwell.explore.VillageLives.inside(w,player.getBlockPos()),"Left town");
        require(dev.deepwell.explore.VillageBook.get(w).roll().isEmpty(),"Early predecessor");
    }
    private void fresh(ServerPlayerEntity player){
        checkDeposit(player);
        var w=player.getServerWorld();
        var life=dev.deepwell.explore.VillageBook.of(player);
        require(!life.resident()&&!life.lost(1)&&life.generation()==2&&life.id().equals(successor)&&!life.id().equals(owner),"Previous identity returned");
        require(w.getRegistryKey()==World.OVERWORLD&&player.getMaxHealth()==20&&player.isAlive(),"Bad successor location/health");
        var book=dev.deepwell.explore.VillageBook.get(w);
        require(book.roll().size()==1&&book.former(owner)!=null&&book.former(owner).shape()==5,"Changed former explorer");
    }
