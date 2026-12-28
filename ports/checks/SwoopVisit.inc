            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    camp=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.CITY);
                    var perch=camp.point(-69,-276,-17);
                    var mid=camp.point(-69,-274,-11);
                    w.getChunk(perch);w.getChunk(mid);
                    require(w.isAir(perch)&&!w.isAir(perch.down()),"Missing camp terrace "+perch);
                    yaw=(float)Math.toDegrees(Math.atan2(-camp.dx(),camp.dz()));
                    player.teleport(w,perch.getX()+.5,perch.getY(),perch.getZ()+.5,yaw,-6);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,4000,0,false,false,false));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(62);
            }
            case 6 -> {
                if(!ready||camp==null)return;
                require(!p.isCreative(),"Observer mode");
                mc.options.hudHidden=true;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var lodger=dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.YADONE);
                    var sail=dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.SAKA);
                    var wild=(dev.deepwell.wild.Resident)lodger.spawn(w,camp.point(-64,-276,-11),net.minecraft.entity.SpawnReason.NATURAL);
                    pet=(dev.deepwell.wild.Resident)lodger.spawn(w,camp.point(-70,-276,-11),net.minecraft.entity.SpawnReason.NATURAL);
                    require(wild!=null&&pet!=null,"Lodgers missing");
                    // Keep the two subjects in shot. Only the nearby one is
                    // protected. The bird is entirely controlled by its own AI.
                    for(var e:new dev.deepwell.wild.Resident[]{pet,wild}){
                        e.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0);
                    }
                    pet.setCustomName(net.minecraft.text.Text.literal("Hemp"));
                    prey=wild;preyId=wild.getId();
                    bird=(dev.deepwell.wild.Resident)sail.spawn(w,camp.point(-74,-272,-11),net.minecraft.entity.SpawnReason.NATURAL);
                    require(bird!=null,"No bird");birdId=bird.getId();
                });
                next(0);
            }
            case 7 -> {
                if(!ready||birdId==0)return;
                require(frame<145,"No natural swoop "+bird.getPos()+" "+prey.isAlive());
                if(!(world.getEntityById(birdId) instanceof dev.deepwell.wild.Resident b))return;
                var e=world.getEntityById(preyId);
                if(e==null&&visible){photo(mc,"swoop-rise");next(12);return;}
                if(e==null||!b.special())return;
                visible=true;
                Vec3d mid=b.getPos().add(0,1,0).lerp(e.getPos(),.44);
                var delta=mid.subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
                p.setPitch((float)-Math.toDegrees(Math.atan2(delta.y,Math.hypot(delta.x,delta.z))));
                double gap=b.distanceTo(e);
                if(!perchPhoto&&frame>10&&gap>8){photo(mc,"swoop-high");perchPhoto=true;}
                if(!flight&&gap<6.1){photo(mc,"swoop-fall");flight=true;}
                if(!catchPhoto&&gap<3.6){photo(mc,"swoop-catch");catchPhoto=true;}
            }
            case 8 -> {
                if(!ready)return;
                server(mc,player->{
                    var tag=new net.minecraft.nbt.NbtCompound();
                    bird.writeCustomDataToNbt(tag);
                    require(bird.isAlive()&&!prey.isAlive()&&pet.isAlive()&&!bird.special()
                            &&tag.getLong("SwoopAfter")-player.getServerWorld().getTime()>1450,"Wrong prey or missing cooldown");
                    require(player.getHealth()==20&&bird.getTarget()==null,"Targeted observer");
                    Deepwell.LOG.info("[PLAYTEST] Wild lodger hunted on camp terrace, named lodger and observer safe");
                });
                next(3);
            }
            case 9 -> {
                Files.writeString(results.resolve("PASS.txt"),"Natural AI selected wild prey and left the named animal and player alone.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile float yaw;
    private volatile dev.deepwell.world.Landmark camp;
    private volatile dev.deepwell.wild.Resident pet,prey,bird;
    private volatile int birdId,preyId;
    private boolean perchPhoto,visible,flight,catchPhoto;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
