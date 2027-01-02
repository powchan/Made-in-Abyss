            case 7 -> {
                if(!book(mc))return;
                choose(mc,12);next(48);
            }
            case 8 -> {
                require(book(mc),"Missing eye sale confirmation");
                photo(mc,"02-warning");
                click(mc,220,169,1);next(30);
            }
            case 9 -> {
                if(!ready)return;
                checkEye(p,"in village");
                photo(mc,"03-sold");
                server(mc,player->{
                    owner=dev.deepwell.explore.VillageBook.of(player).id();
                    checkPrice(player);
                    require(dev.deepwell.explore.VillageLives.inside(player.getServerWorld(),player.getBlockPos()),"Wrong sale location");
                    // This fixture skips the climb. Exit by using the actual compass landing.
                    moveTo(player,gate.up(),gate);
                    dev.deepwell.field.Expeditions.reset(player);
                });next(58);
            }
            case 10 -> {
                if(!ready||!gate.up().equals(p.getBlockPos())||!world.getBlockState(gate).isOf(Content.GATE))return;
                photo(mc,"04-landing");
                use(mc,gate);next(3);
            }
            case 11 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD||!p.isOnGround())return;
                require(bed.up().equals(p.getBlockPos()),"Wrong return point");
                checkEye(p,"on surface");
                server(mc,this::home);next(55);
            }
            case 12 -> {
                if(!ready)return;
                photo(mc,"05-home");
                server(mc,player->{
                    home(player);
                    require(player.getMainHandStack().getCount()==18,"Missing payment in active slot");
                    player.getInventory().setStack(10,player.getMainHandStack());
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.MILK_BUCKET));
                    player.playerScreenHandler.sendContentUpdates();
                    checkPrice(player);
                });next(15);
            }
            case 13 -> {
                if(!ready||!p.getMainHandStack().isOf(net.minecraft.item.Items.MILK_BUCKET))return;
                p.setPitch(-55);
                mc.options.useKey.setPressed(true);
                next(14);
            }
            case 14 -> {
                if(!ready||!p.isUsingItem())return;
                photo(mc,"06-drink");next(0);
            }
            case 15 -> {
                if(!ready||!p.getMainHandStack().isOf(net.minecraft.item.Items.BUCKET))return;
                mc.options.useKey.setPressed(false);
                p.setPitch(8);next(22);
            }
            case 16 -> {
                if(!ready)return;
                checkEye(p,"after milk");
                photo(mc,"07-empty");
                server(mc,this::home);next(10);
            }
            // SAVE_AND_LOAD
            case 19 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD||!p.isOnGround())return;
                checkEye(p,"after reload");
                server(mc,player->{
                    home(player);
                    require(player.getMainHandStack().isOf(net.minecraft.item.Items.BUCKET),"Drink did not persist");
                });next(60);
            }
            case 20 -> {
                if(!ready)return;
                require(bed.up().equals(p.getBlockPos()),"Did not stay on the surface");
                require(p.getInventory().count(dev.deepwell.explore.Catalog.PEARL)==18,"Wrong payment after reload");
                photo(mc,"08-after-load");
                Deepwell.LOG.info("[PLAYTEST] Sight PASS: no vow, left eye paid once, used the gate, drank milk and reloaded");
                Files.writeString(results.resolve("PASS.txt"),"Permanent eye sale on a free traveller");
                stop=true;mc.scheduleStop();
            }
            default -> throw new IllegalStateException("Missing stage "+phase);
        }
    }

    private volatile java.util.UUID owner;
    private volatile dev.deepwell.world.Landmark town;
    private static void checkEye(net.minecraft.client.network.ClientPlayerEntity p,String where){
        var pledge=p.getStatusEffect(dev.deepwell.explore.Catalog.PLEDGE);
        require(p.getMaxHealth()==20&&pledge!=null&&pledge.getAmplifier()==1,"Wrong eye status "+where+" age="+p.age+" "+pledge);
        Deepwell.LOG.info("[PLAYTEST] Eye only {} age={} max={} pledge={}",where,p.age,p.getMaxHealth(),pledge.getAmplifier());
    }
    private void checkPrice(ServerPlayerEntity player){
        var life=dev.deepwell.explore.VillageBook.of(player);
        require(life.id().equals(owner)&&!life.resident()&&life.generation()==1&&life.lost(2)&&!life.lost(1),"New body or lost price");
        require(player.getInventory().count(dev.deepwell.explore.Catalog.PEARL)==18,"Wrong eye payment");
        require(player.getMaxHealth()==20&&player.isAlive()&&!player.isCreative()&&!player.isSpectator(),"Not a healthy survivor");
    }
    private void home(ServerPlayerEntity player){
        checkPrice(player);
        require(player.getServerWorld().getRegistryKey()==World.OVERWORLD&&bed.up().equals(player.getBlockPos()),"Held in the village without vow");
    }
