            case 15 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    // Clear the waterlogging fixture before rotating the camera.
                    var wet=HAT.south(2).up();
                    w.setBlockState(wet,Blocks.AIR.getDefaultState());
                    for(var face:Direction.values())if(face!=Direction.NORTH)
                        w.setBlockState(wet.offset(face),Blocks.AIR.getDefaultState());
                    for(int z : new int[]{-3,3})for(int x : new int[]{-2,2}){
                        w.setBlockState(HAT.add(x,3,z),Blocks.SEA_LANTERN.getDefaultState());
                        w.setBlockState(HAT.add(x,0,z),Blocks.SEA_LANTERN.getDefaultState());
                    }
                    player.playerScreenHandler.sendContentUpdates();
                });
                p.setYaw(0);p.setPitch(7);
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);
                next(46);
            }
            case 16 -> {
                if(!ready)return;
                require(p.getEquippedStack(HEAD).isOf(dev.deepwell.depth.Band.LAMP_HAT),"Missing lamp hat");
                require(mc.options.getPerspective()==net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT,"Not visible");
                photo(mc,"armor-cap");
                next(5);
            }
            case 17 -> {
                if(!ready)return;
                var set=dev.deepwell.depth.Band.at(outfit);
                server(mc,player->{
                    for(int i=0;i<slots.length;i++){
                        player.equipStack(slots[i],set.stack(parts[i],1));
                        require(player.getEquippedStack(slots[i]).isOf(set.item(parts[i])),"Server slot "+i);
                    }
                    player.playerScreenHandler.sendContentUpdates();
                });
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);
                p.setYaw(0);p.setPitch(7);
                next(25);
            }
            case 18,19 -> {
                if(!ready)return;
                var set=dev.deepwell.depth.Band.at(outfit);
                for(int i=0;i<slots.length;i++)
                    require(p.getEquippedStack(slots[i]).isOf(set.item(parts[i])),"Missing "+set.id(parts[i]));
                require(p.getBlockPos().equals(HAT)&&!p.isCreative()&&!p.isSpectator(),"Left station");
                boolean front=phase==18;
                require(mc.options.getPerspective()==(front?net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT:
                        net.minecraft.client.option.Perspective.THIRD_PERSON_BACK),"Unexpected view");
                photo(mc,"armor-"+outfit+(front?"-front":"-back"));
                if(front){
                    p.setPitch(7);
                    mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK);
                    next(18);
                }else{
                    Deepwell.LOG.info("[PLAYTEST] Armor {} in both views, 4 slots on client and server",set.layer.id);
                    if(++outfit<7){phase=17;wait=5;frame=0;}
                    else next(5);
                }
            }
            case 20 -> {
                mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                Deepwell.LOG.info("[PLAYTEST] Lamp hat and 7 complete armor sets, both views verified");
                Files.writeString(results.resolve("PASS.txt"),"Lamp hat and 7 complete armor sets, both views verified");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private int outfit;
    private static final String[] parts={"helmet","chestplate","leggings","boots"};
    private static final net.minecraft.entity.EquipmentSlot[] slots={
            net.minecraft.entity.EquipmentSlot.HEAD,net.minecraft.entity.EquipmentSlot.CHEST,
            net.minecraft.entity.EquipmentSlot.LEGS,net.minecraft.entity.EquipmentSlot.FEET};
