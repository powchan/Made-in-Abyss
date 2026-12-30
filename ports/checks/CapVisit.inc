            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    // A sealed, unlit room away from the player's routes.
                    for(int x=-4;x<=4;x++)for(int z=-5;z<=5;z++)for(int y=-1;y<=5;y++){
                        boolean boundary=Math.abs(x)==4||Math.abs(z)==5||y==-1||y==5;
                        Block b=!boundary?Blocks.AIR:y==-1?Blocks.SPRUCE_PLANKS:
                                (Math.abs(x)==4&&z%3==0||Math.abs(z)==5&&x%3==0)?Blocks.STRIPPED_SPRUCE_WOOD:
                                (x+z+y)%3==0?Blocks.ANDESITE:Blocks.TUFF;
                        w.setBlockState(HAT.add(x,y,z),b.getDefaultState());
                    }
                    w.setBlockState(HAT.south(5).up(),Blocks.COPPER_BLOCK.getDefaultState());
                    w.setBlockState(HAT.south(4).east(2),dev.deepwell.explore.Catalog.BEAK_NEST.getDefaultState());
                    player.teleport(w,HAT.getX()+.5,HAT.getY(),HAT.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.depth.Band.LAMP_HAT));
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(66);
            }
            case 6 -> {
                if(!ready||!p.getBlockPos().equals(HAT))return;
                p.setPitch(0);p.setYaw(0);
                require(p.getMainHandStack().isOf(dev.deepwell.depth.Band.LAMP_HAT),"Cap missing");
                require(light(world)<2,"Leaking test room "+light(world));
                mc.options.hudHidden=true;next(15);
            }
            case 7 -> {
                if(!ready)return;
                photo(mc,"lamp-dark");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(45);
            }
            case 8 -> {
                if(!ready)return;
                var state=world.getBlockState(BEAM);
                Deepwell.LOG.info("[PLAYTEST] Local light={} at {} {}, raycast {}",light(world),BEAM,state,p.raycast(5,1,false));
                require(p.getEquippedStack(HEAD).isOf(dev.deepwell.depth.Band.LAMP_HAT),"Not equipped");
                require(light(world)>=13&&state.isOf(dev.deepwell.explore.Catalog.GLOW),"No light "+state+" "+light(world));
                require(p.raycast(5,1,false) instanceof BlockHitResult hit
                        &&hit.getBlockPos().equals(HAT.south(5).up()),"Beam intercepted selection");
                photo(mc,"lamp-lit");
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(w.isAir(BEAM)&&light(w)<2,"Light changed the server");
                    Deepwell.LOG.info("[PLAYTEST] Same cell on server: light={} state={}",light(w),w.getBlockState(BEAM));
                    w.setBlockState(BEAM,Blocks.DIAMOND_BLOCK.getDefaultState());
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.WHISTLES.get(0)));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(34);
            }
            case 9 -> {
                if(!ready)return;
                require(world.getBlockState(BEAM).isOf(Blocks.DIAMOND_BLOCK),"New block overwritten");
                require(world.getBlockState(BEAM.north()).isOf(dev.deepwell.explore.Catalog.GLOW),"Through wall");
                p.setYaw(180);
                next(40);
            }
            case 10 -> {
                if(!ready)return;
                require(world.getBlockState(BEAM).isOf(Blocks.DIAMOND_BLOCK)&&world.isAir(BEAM.north()),"Did not turn");
                require(world.getBlockState(HAT.north(3).up()).isOf(dev.deepwell.explore.Catalog.GLOW),"Beam didn't turn");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(28);
            }
            case 11 -> {
                if(!ready)return;
                require(dev.deepwell.explore.WhistleItem.ringing(p.getEquippedStack(HEAD),world.getTime()),"No synchronized strike");
                p.setYaw(0);p.setPitch(-2);
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);
                next(25);
            }
            case 12 -> {
                if(!ready)return;
                photo(mc,"lamp-hat");
                mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                p.setPitch(0);p.setYaw(0);
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(w.getBlockState(BEAM).isOf(Blocks.DIAMOND_BLOCK),"Missing control block");
                    player.equipStack(HEAD,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(40);
            }
            case 13 -> {
                if(!ready)return;
                require(p.getEquippedStack(HEAD).isEmpty()&&world.getBlockState(BEAM).isOf(Blocks.DIAMOND_BLOCK),"No hat removal");
                require(light(world)<2&&world.isAir(BEAM.north()),"Residual "+light(world));
                photo(mc,"lamp-removed");
                server(mc,player->{
                    var w=player.getServerWorld();
                    w.setBlockState(BEAM,Blocks.AIR.getDefaultState());
                    var water=HAT.south(2).up();
                    for(var face:Direction.values())if(face!=Direction.NORTH)
                        w.setBlockState(water.offset(face),Blocks.GLASS.getDefaultState());
                    var state=Blocks.OAK_FENCE.getDefaultState().with(net.minecraft.state.property.Properties.WATERLOGGED,true);
                    w.setBlockState(water,state);
                    player.equipStack(HEAD,new ItemStack(dev.deepwell.depth.Band.LAMP_HAT));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(32);
            }
            case 14 -> {
                if(!ready)return;
                var water=HAT.south(2).up();
                require(world.getBlockState(water).isOf(Blocks.OAK_FENCE)&&!world.getFluidState(water).isEmpty(),"Water erased");
                require(!world.getBlockState(BEAM).isOf(dev.deepwell.explore.Catalog.GLOW),"Emitted behind water");
                require(!world.getBlockState(water).isOf(dev.deepwell.explore.Catalog.GLOW),"Fence lost");
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(w.getBlockState(water).isOf(Blocks.OAK_FENCE)&&!w.getFluidState(water).isEmpty(),"Server water erased");
                    require(w.getBlockState(BEAM).isOf(Blocks.GLASS),"New block lost");
                });
                next(12);
            }
            case 15 -> {
                Deepwell.LOG.info("[PLAYTEST] Hat changed local light only, face and removal verified");
                Files.writeString(results.resolve("PASS.txt"),"Local projection, selection, direction, block replacement, whistle and removal");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private static final net.minecraft.entity.EquipmentSlot HEAD=net.minecraft.entity.EquipmentSlot.HEAD;
    private static final BlockPos HAT=new BlockPos(135,209,136),BEAM=HAT.south(3).up();
    private static int light(World w){return w.getLightLevel(net.minecraft.world.LightType.BLOCK,BEAM);}
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
