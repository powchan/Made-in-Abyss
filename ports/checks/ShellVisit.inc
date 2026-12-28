            case 5 -> {
                if(!ready)return;
                mc.options.hudHidden=true;
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    site=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.CITY);
                    nest=site.point(57,-224,-4);
                    var eye=site.point(57,-224,2);
                    w.getChunk(nest);w.getChunk(eye);
                    w.getGameRules().get(GameRules.NATURAL_REGENERATION).set(false,w.getServer());
                    require(w.isAir(eye)&&w.getFluidState(eye.down()).isEmpty()&&!w.isAir(eye.down()),"No dry ground at "+eye);
                    // Keep the observer under a roof, so the first iron shower
                    // cannot be mistaken for damage from the lizard.
                    if(w.isAir(eye.up(4)))w.setBlockState(eye.up(4),Blocks.STONE.getDefaultState());
                    require(dev.deepwell.field.ExpeditionWeather.covered(w,eye),"Missing storm cover");
                    player.teleport(w,eye.getX()+.5,eye.getY(),eye.getZ()+.5,0,6);
                    player.setHealth(20);player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,4000,0,false,false,false));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(48);
            }
            case 6 -> {
                if(!ready||!world.isChunkLoaded(nest))return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    var kind=dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.DAIO);
                    animal=(dev.deepwell.wild.ShellLizard)kind.spawn(w,nest,net.minecraft.entity.SpawnReason.NATURAL);
                    require(animal!=null,"Shell spawn at "+nest);
                    // Hold a fixed camera and pin walking speed to compare the same
                    // animal and scale against the same background as it grows.
                    animal.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0);
                    float yaw=(float)Math.toDegrees(Math.atan2(-site.dx(),site.dz()))+25;
                    animal.refreshPositionAndAngles(nest.getX()+.5,nest.getY(),nest.getZ()+.5,yaw,0);
                    animal.setBodyYaw(yaw);animal.setHeadYaw(yaw);animal.setPersistent();
                    animalId=animal.getId();
                });
                next(15);
            }
            case 7 -> {
                if(!ready||!(world.getEntityById(animalId) instanceof dev.deepwell.wild.ShellLizard liz))return;
                look(mc,nest);
                if(liz.special()&&!rain&&frame>10){photo(mc,"shell-cover");rain=true;}
                if(frame<16||liz.special()||dev.deepwell.field.ExpeditionWeather.weather(world.getTime())!=0)return;
                require(p.getHealth()==20,"Storm reached camera "+p.getHealth());
                require(liz.stage()==0&&Math.abs(liz.getWidth()-1.52f)<.002&&!p.isCreative(),"Incorrect small body");
                photo(mc,"shell-small");
                next(2);
            }
            case 8,10,12 -> {
                if(!ready)return;
                final int tier=(phase-6)/2;
                server(mc,player->{
                    require(animal.stage()==tier-1,"Unexpected previous shell stage");
                    // Age samples only. Space, tracking, renderer and the actual
                    // growth decision are still handled by the shipping entity.
                    var tag=new net.minecraft.nbt.NbtCompound();
                    animal.writeCustomDataToNbt(tag);
                    tag.putInt("ShellTime",tier*12000-1);
                    animal.readCustomDataFromNbt(tag);
                    animal.age=97;
                });
                next(17);
            }
            case 9,11,13 -> {
                if(!ready)return;
                int tier=(phase-7)/2;
                var liz=(dev.deepwell.wild.ShellLizard)world.getEntityById(animalId);
                require(liz!=null,"No synchronized animal");
                require(frame<150,"No synced growth, expected "+tier+" saw "+liz.stage());
                if(liz.stage()!=tier)return;
                require(Math.abs(liz.getWidth()-1.52f*(1+tier*.25))<.002&&Math.abs(liz.getHeight()-1.38f*(1+tier*.25))<.002,
                        "Size mismatch on client "+liz.getBoundingBox());
                photo(mc,"shell-"+tier);
                if(tier==3){
                    mc.options.hudHidden=false;
                    server(mc,player->{
                        require(animal.stage()==3&&Math.abs(animal.getWidth()-2.66)<.002,"Server size");
                        player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.explore.Catalog.MUSHROOM));
                        player.playerScreenHandler.sendContentUpdates();
                    });
                }
                next(8);
            }
            case 14 -> {
                if(!ready)return;
                look(mc,nest);
                double distance=p.distanceTo((dev.deepwell.wild.ShellLizard)world.getEntityById(animalId));
                mc.options.forwardKey.setPressed(distance>3.01);
                require(frame<100,"Approach blocked "+p.getPos());
                if(distance>3.01)return;
                next(0);
            }
            case 15 -> {
                if(!ready)return;
                var liz=(dev.deepwell.wild.ShellLizard)world.getEntityById(animalId);
                look(mc,nest);
                require(frame<145,"No warning or bite "+p.getPos()+" vs "+liz.getPos()+" health "+p.getHealth());
                if(liz.isAttacking()&&p.getHealth()==20){
                    if(++warned==9)photo(mc,"shell-warning");
                    return;
                }
                if(p.getHealth()>=20)return;
                // Health and entity flags arrive in two packets. Give both
                // time to reach the client without allowing a second windup.
                if(liz.isAttacking()&&++packetLag<=8)return;
                require(warned>=9&&p.getHealth()==16&&!liz.isAttacking(),"Damage or warning "+warned+" health "+p.getHealth());
                next(5);
            }
            case 16 -> {
                if(!ready)return;
                var liz=(dev.deepwell.wild.ShellLizard)world.getEntityById(animalId);
                look(mc,nest);
                require(p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.MUSHROOM),"Missing food");
                require(mc.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult focus&&focus.getEntity()==liz,"Wrong target "+mc.crosshairTarget);
                mc.interactionManager.interactEntity(p,liz,Hand.MAIN_HAND);
                next(9);
            }
            case 17 -> {
                if(!ready)return;
                require(p.getInventory().count(dev.deepwell.explore.Catalog.MUSHROOM)==0,"Did not eat");
                if(!shown){photo(mc,"shell-fed");shown=true;}
                // Knockback from the bite can leave the player outside the
                // attack radius. Deliberately step back within reach.
                var liz=(dev.deepwell.wild.ShellLizard)world.getEntityById(animalId);
                look(mc,nest);
                double gap=p.distanceTo(liz);
                mc.options.forwardKey.setPressed(gap>2.87);
                require(frame<100,"Cannot approach after feeding, gap="+gap);
                if(gap>2.87)return;
                next(112);
            }
            case 18 -> {
                if(!ready)return;
                server(mc,player->{
                    require(animal.stage()==3&&player.getHealth()==16&&!animal.isAttacking()&&player.distanceTo(animal)<3.01,"After feeding stage="+animal.stage()+" hp="+player.getHealth()+" gap="+player.distanceTo(animal)+" angry="+animal.isAttacking());
                    Deepwell.LOG.info("[PLAYTEST] Shell growth synchronized at every stage, width={} height={} hp={} warned={} storm={} gap={}",
                            animal.getWidth(),animal.getHeight(),player.getHealth(),warned,rain,player.distanceTo(animal));
                });next(3);
            }
            case 19 -> {
                Files.writeString(results.resolve("PASS.txt"),"Client and server shell sizes matched, warning and bite, water mushroom, no repeated bite.");
                stop=true;mc.scheduleStop();
            }
        }
    }
    private volatile BlockPos nest;
    private volatile dev.deepwell.world.Landmark site;
    private volatile dev.deepwell.wild.ShellLizard animal;
    private volatile int animalId;
    private int warned,packetLag;
    private boolean rain,shown;
    private static void look(MinecraftClient mc,BlockPos pos) {
        var p=mc.player;
        var d=pos.toCenterPos().add(0,.41,0).subtract(p.getEyePos());
        p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
