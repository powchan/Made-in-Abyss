            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    a=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.VORTEX);
                    var start=a.point(64,-346,-44);
                    w.getChunk(start);
                    player.teleport(w,start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.DRESSING,2));
                    player.setStackInHand(Hand.OFF_HAND,new ItemStack(net.minecraft.item.Items.WATER_BUCKET));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(82);
            }
            case 6 -> {
                if(!ready||!p.getBlockPos().equals(a.point(64,-346,-44)))return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    player.setHealth(8);
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,w.getServer());
                    for(int i=0;i<5;i++)require(dev.deepwell.wild.TideFlock.gather(w,player),"No response to injury");
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                });
                next(65);
            }
            case 7 -> {
                if(!ready)return;
                require(p.getHealth()==8,"Wounds did not persist");
                mc.options.hudHidden=true;
                var nearby=world.getEntitiesByClass(dev.deepwell.wild.Resident.class,
                        p.getBoundingBox().expand(24),e->e.kind().siteIndex()==dev.deepwell.wild.Ecology.FLOCK&&e.special());
                if(nearby.isEmpty())return;
                subject=nearby.get(0).getId();
                next(12);
            }
            case 8 -> {
                if(!ready)return;
                var e=world.getEntityById(subject);
                require(e!=null,"Bird left");
                var v=e.getPos().add(0,e.getHeight()*.6,0).subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-v.x,v.z)));
                p.setPitch((float)-Math.toDegrees(Math.atan2(v.y,Math.hypot(v.x,v.z))));
                if(frame==14||frame==31||frame==55||frame==89)photo(mc,"flock-"+frame);
                if(frame<90)return;
                mc.options.hudHidden=false;
                p.setPitch(1);
                next(8);
            }
            case 9 -> {
                if(!ready)return;
                photo(mc,"flock-hurt");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(29);
            }
            case 10 -> {
                if(!ready)return;
                require(p.getHealth()>=12&&p.getMainHandStack().getCount()==1&&p.getOffHandStack().isOf(net.minecraft.item.Items.BUCKET),
                        "Treatment failed, health="+p.getHealth()+" stacks "+p.getMainHandStack()+" / "+p.getOffHandStack());
                photo(mc,"flock-care");
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                server(mc,player->{
                    var w=player.getServerWorld();
                    int count=w.getEntitiesByClass(dev.deepwell.wild.Resident.class,player.getBoundingBox().expand(32),
                            e->e.kind().siteIndex()==dev.deepwell.wild.Ecology.FLOCK&&e.special()).size();
                    require(count==0&&player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.REGENERATION),"Flock failed to break");
                    Deepwell.LOG.info("[PLAYTEST] Flight, layer-seven first aid, bucket returned, healing and dispersal at {} health",player.getHealth());
                });
                next(12);
            }
            case 11 -> {
                if(!ready)return;
                require(p.getMainHandStack().getCount()==1,"Second treatment charged");
                Files.writeString(results.resolve("PASS.txt"),"Wound, circling behaviour and field dressing");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private int subject;
    private volatile dev.deepwell.world.Landmark a;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
