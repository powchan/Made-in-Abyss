            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    require(!changed(player),"Already changed");
                    for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++){
                        BlockPos foot=chamber.add(x,0,z);
                        for(int i=0;i<=5;i++){
                            var material=Math.abs(x)==6||Math.abs(z)==6
                                    ?i==3?Blocks.SEA_LANTERN:i==0?Blocks.DEEPSLATE_TILES:Blocks.CYAN_TERRACOTTA
                                    :Blocks.AIR;
                            w.setBlockState(foot.up(i),material.getDefaultState());
                        }
                        w.setBlockState(foot.down(),(Math.abs(x)==4||Math.abs(z)==4?
                                Blocks.SEA_LANTERN:Blocks.POLISHED_ANDESITE).getDefaultState());
                    }
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.teleport(w,chamber.getX()+.5,chamber.getY(),chamber.getZ()+.5,0,2);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(40);
            }
            case 6 -> {
                if(!ready || p.getBlockY()!=-193)return;
                require(!p.isCreative()&&!p.hasStatusEffect(dev.deepwell.explore.Catalog.HOLLOW),"Invalid preflight");
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);
                mc.options.hudHidden=true;
                next(24);
            }
            case 7 -> {
                if(!ready)return;
                photo(mc,"before");
                mc.options.jumpKey.setPressed(true);
                next(0);
            }
            case 8 -> {
                if(!ready||p.getY()<-192.92)return;
                mc.options.jumpKey.setPressed(false);
                next(144);
            }
            case 9 -> {
                if(!ready)return;
                require(p.getBlockY()==-193 && p.hasStatusEffect(dev.deepwell.explore.Catalog.HOLLOW),"No visible loss on unpaid ascent");
                photo(mc,"changed");
                Deepwell.LOG.info("[PLAYTEST] Hollow shell {} after unpaid ascent",Math.floorMod(p.getUuid().hashCode(),3));
                server(mc,player->{
                    require(changed(player),"No record after losing humanity");
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST,new ItemStack(net.minecraft.item.Items.IRON_CHESTPLATE));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.HEAD,new ItemStack(net.minecraft.item.Items.IRON_HELMET));
                });
                p.setYaw(22);p.setPitch(-9);
                next(30);
            }
            case 10 -> {
                if(!ready)return;
                require(p.getArmor()>=8,"Missing worn armour");
                photo(mc,"armoured");
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK);
                mc.options.sneakKey.setPressed(true);
                next(18);
            }
            case 11 -> {
                if(!ready)return;
                photo(mc,"behind");
                mc.options.sneakKey.setPressed(false);
                mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                mc.options.hudHidden=false;
                server(mc,player->{
                    var w=player.getServerWorld();
                    // Setup only. Jump, save/reload, gate and item use are live.
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST,ItemStack.EMPTY);
                    player.equipStack(net.minecraft.entity.EquipmentSlot.HEAD,ItemStack.EMPTY);
                    player.teleport(w,gate.getX()+.5,gate.getY()+1,gate.getZ()+.5,0,89);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                });
                phase=17;wait=45;frame=0;
            }
            // RESTART
            case 20 -> {
                if(!ready || !world.getBlockState(gate).isOf(Content.GATE))return;
                require(!p.isCreative()&&p.hasStatusEffect(dev.deepwell.explore.Catalog.HOLLOW),"Restored by relog");
                server(mc,player->require(changed(player),"Missing persistent hollow state"));
                use(mc,gate);
                next(44);
            }
            case 21 -> {
                if(!ready||world.getRegistryKey()!=World.OVERWORLD||!p.getBlockPos().equals(bed.up()))return;
                require(p.hasStatusEffect(dev.deepwell.explore.Catalog.HOLLOW),"Restored by returning home");
                server(mc,player->{
                    require(changed(player),"Ledger cleared by gate");
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.IRON_SHEARS)));
                    player.playerScreenHandler.sendContentUpdates();
                });
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);
                p.setYaw(0);p.setPitch(-4);
                next(30);
            }
            case 22 -> {
                if(!ready)return;
                photo(mc,"home");
                mc.options.sneakKey.setPressed(true);
                next(10);
            }
            case 23 -> {
                if(!ready||!p.isSneaking())return;
                require(p.getMainHandStack().getCount()==1,"Not one offering");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(12);
            }
            case 24 -> {
                if(!ready)return;
                mc.options.sneakKey.setPressed(false);
                next(108);
            }
            case 25 -> {
                if(!ready)return;
                require(p.getMainHandStack().isEmpty()&&!p.hasStatusEffect(dev.deepwell.explore.Catalog.HOLLOW),"Not restored");
                server(mc,player->require(!changed(player)&&player.getMainHandStack().isEmpty(),"Offering did not restore"));
                next(8);
            }
            case 26 -> {
                if(!ready)return;
                photo(mc,"restored");
                Deepwell.LOG.info("[PLAYTEST] Hollow state survived restart and gate, one offering restored the explorer");
                Files.writeString(results.resolve("PASS.txt"),"Survival unpaid VI, armour, reload, return, restoration.");
                mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                stop=true;mc.scheduleStop();
            }
        }
    }
    private final BlockPos chamber=new BlockPos(36,-193,19);
    private static boolean changed(ServerPlayerEntity player){
        return dev.deepwell.explore.Folio.get(player.getServerWorld()).hollow(player.getUuid());
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
