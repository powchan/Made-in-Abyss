            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    var f=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.FAULT);
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    start=f.point(7,40,-28);
                    w.setBlockState(start.down(),Blocks.DRIPSTONE_BLOCK.getDefaultState());
                    w.setBlockState(start.up(26),Blocks.SPRUCE_LOG.getDefaultState());
                    for(int h=25;h>=0;h--)w.setBlockState(start.up(h),dev.deepwell.explore.Catalog.ROPE.getDefaultState());
                    float yaw=(float)Math.toDegrees(Math.atan2(-f.dx(),f.dz()));
                    player.teleport(w,start.getX()+.5,40,start.getZ()+.5,yaw,-2);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(55);
            }
            case 6 -> {
                if(!ready)return;
                require(p.getBlockPos().equals(start)&&!p.isCreative()&&p.getHealth()==20,"Not on rope");
                require(!p.hasStatusEffect(dev.deepwell.explore.Catalog.VISION),"Mirage before climbing");
                photo(mc,"window");
                mc.options.jumpKey.setPressed(true);
                next(0);
            }
            case 7 -> {
                if(!ready)return;
                require(frame<136,"No vision during continuous climb "+p.getPos());
                if(!p.hasStatusEffect(dev.deepwell.explore.Catalog.VISION))return;
                mc.options.jumpKey.setPressed(false);
                mc.options.sneakKey.setPressed(true);
                height=p.getY();
                require(height>43.5&&height<62,"Wrong trigger height "+height);
                Deepwell.LOG.info("[PLAYTEST] Mirage on rope after {} steps and {} blocks",frame,height-40);
                next(0);
            }
            case 8 -> {
                if(!ready)return;
                require(p.hasStatusEffect(dev.deepwell.explore.Catalog.VISION),"Vision wore off early");
                if(frame==13)photo(mc,"shape");
                if(frame==30)photo(mc,"falling");
                if(frame<47)return;
                photo(mc,"trailing");
                next(65);
            }
            case 9 -> {
                if(!ready)return;
                require(!p.hasStatusEffect(dev.deepwell.explore.Catalog.VISION)&&Math.abs(p.getY()-height)<.7,"Did not clear on rope "+p.getPos());
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(w.getEntitiesByClass(dev.deepwell.explore.BalloonEntity.class,player.getBoundingBox().expand(24),
                            net.minecraft.entity.Entity::isAlive).isEmpty(),"Mirage created mail");
                    Deepwell.LOG.info("[PLAYTEST] Fault mirage passed without a mail entity");
                });
                photo(mc,"cleared");next(0);
            }
            case 10 -> {
                Files.writeString(results.resolve("PASS.txt"),"Climbed "+(height-40)+" on a rope. No real balloon. Cleared while resting.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private BlockPos start;
    private double height;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
