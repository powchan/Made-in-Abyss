            case 5 -> {
                if(!ready)return;
                mc.options.hudHidden=false;
                warned=false;
                sawFinish=false;
                swings=0;
                lastSwing=-1;
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(!player.isCreative()&&!player.isSpectator()&&w.getDifficulty()==Difficulty.NORMAL,"Expected normal survival");
                    w.getGameRules().get(GameRules.NATURAL_REGENERATION).set(false,w.getServer());
                    // A lit 3 by 5 by 3 pen in the column of air, well away from the gate.
                    // Containment only. No AI, health or movement overrides for the creature.
                    var foot=new BlockPos(cx,199,cz);
                    require(gate.getSquaredDistance(foot)>48*48,"Inside the gate exclusion");
                    for(int x=-2;x<=2;x++)for(int z=-2;z<=4;z++)for(int y=-1;y<=3;y++){
                        if(Math.abs(x)!=2&&z!=-2&&z!=4&&y!=-1&&y!=3)continue;
                        var pos=foot.add(x,y,z);
                        if(round==0)require(w.isAir(pos),"Expected open shaft "+pos);
                        w.setBlockState(pos,(y<0?Blocks.STONE:y==3?Blocks.SEA_LANTERN:Blocks.GLASS).getDefaultState());
                    }
                    player.getInventory().clear();
                    player.clearStatusEffects();
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.setAbsorptionAmount(0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance=0;
                    if(round==1){
                        player.equipStack(EquipmentSlot.HEAD,new ItemStack(Items.NETHERITE_HELMET));
                        player.equipStack(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE));
                        player.equipStack(EquipmentSlot.LEGS,new ItemStack(Items.NETHERITE_LEGGINGS));
                        player.equipStack(EquipmentSlot.FEET,new ItemStack(Items.NETHERITE_BOOTS));
                    }
                    player.teleport(w,cx+.5,199,cz+.5,0,8);
                    player.playerScreenHandler.sendContentUpdates();
                    var kind=dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.JAW);
                    jaw=(dev.deepwell.wild.Hunter)kind.type.create(w);
                    jaw.refreshPositionAndAngles(cx+.5,199,cz+2.8,180,0);
                    require(w.spawnEntity(jaw),"Could not place splitjaw");
                    beastId=jaw.getId();
                    require(jaw.getHealth()==46&&jaw.getArmor()==4,"Unexpected animal attributes "+jaw.getHealth()+" "+jaw.getArmor());
                    startTick=w.getTime();
                });
                next(125);
            }
            case 6 -> {
                if(!ready||!(world.getEntityById(beastId) instanceof dev.deepwell.wild.Hunter mob))return;
                look(p,mob);
                require(p.getHealth()==20&&p.getArmor()==20*round&&p.getMainHandStack().isEmpty()
                        &&!mob.charging()&&mob.getHealth()==46,"Client before contact "+p.getHealth()+" "+mob.getHealth());
                photo(mc,"watch-"+round);
                server(mc,player->{
                    var w=player.getServerWorld();
                    idle=w.getTime()-startTick;
                    require(idle>=100&&jaw.isAlive()&&jaw.getTarget()==null&&!jaw.charging()&&jaw.getAttacker()==null
                            &&player.getHealth()==20&&player.getArmor()==20*round,
                            "Before contact ticks="+idle+" health="+player.getHealth()+" armour="+player.getArmor());
                    // Reset both starting positions once, before the first hit. From here
                    // on the player absorbs the first hit, then closes with the sword.
                    jaw.refreshPositionAndAngles(cx+.5,199,cz+2.8,180,0);
                    jaw.setVelocity(Vec3d.ZERO);
                    player.teleport(w,cx+.5,199,cz+.5,0,8);
                    startTick=w.getTime();
                });
                next(6);
            }
            case 7 -> {
                if(!ready||!(world.getEntityById(beastId) instanceof dev.deepwell.wild.Hunter mob))return;
                require(p.getHealth()==20&&!mob.charging()&&p.getMainHandStack().isEmpty(),"Ambush");
                attack(mc,mob);
                next(0);
            }
            case 8 -> {
                if(!ready)return;
                require(frame<=180,"No response to the first attack");
                if(!(world.getEntityById(beastId) instanceof dev.deepwell.wild.Hunter mob))return;
                look(p,mob);
                if(!warned&&mob.charging()&&p.getHealth()==20){
                    warned=true;
                    photo(mc,"warning-"+round);
                }
                if(p.getHealth()>=20)return;
                require(warned&&mob.getHealth()<46,"No advance warning");
                float first=p.getHealth();
                server(mc,player->{
                    require(Math.abs(player.getHealth()-first)<.001f
                            &&Math.abs(first-(round==0?18f:19.568f))<.002f,"Incorrect damage "+first);
                    require(!worn(player)||round==1,"Unexpected armour");
                    if(round==1)require(worn(player),"Armour did not absorb a hit");
                    require(player.getServerWorld().getTime()-startTick>=36,"Instant strike");
                    afterFirst=first;
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(round==0?Items.IRON_SWORD:Items.NETHERITE_SWORD));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(16);
            }
            case 9 -> {
                if(!ready)return;
                require(frame<=540,"Client did not beat the splitjaw with "+swings+" swings");
                if(!p.getMainHandStack().isOf(round==0?Items.IRON_SWORD:Items.NETHERITE_SWORD))return;
                if(!(world.getEntityById(beastId) instanceof dev.deepwell.wild.Hunter mob)||!mob.isAlive()) {
                    mc.options.forwardKey.setPressed(false);
                    photo(mc,"won-"+round);
                    next(8);
                    return;
                }
                look(p,mob);
                // The first strike can knock the target outside sword reach.
                // Approach using ordinary forward input. Capture just one frame,
                // when the player can actually swing, even if the animal retreats.
                double distance=reach(p,mob);
                mc.options.forwardKey.setPressed(distance>2.55);
                if(distance<=3 && (lastSwing<0||p.age-lastSwing>=15)&&p.getAttackCooldownProgress(.5f)>.98f){
                    if(swings==0)photo(mc,"hit-"+round);
                    attack(mc,mob);
                    swings++;
                    lastSwing=p.age;
                }
            }
            case 10 -> {
                if(!ready)return;
                var current=p.getHealth();
                require(p.isAlive()&&current>0&&current<=afterFirst,"Client finish "+current);
                server(mc,player->{
                    var w=player.getServerWorld();
                    int used=player.getMainHandStack().getDamage();
                    require(swings>0&&!jaw.isAlive()&&jaw.getHealth()<=0&&player.isAlive()
                            &&Math.abs(player.getHealth()-current)<.001f&&used>0&&used<=swings,"Not defeated by sword");
                    require(w.getDifficulty()==Difficulty.NORMAL&&!w.getGameRules().getBoolean(GameRules.NATURAL_REGENERATION),"Rules changed");
                    Deepwell.LOG.info("[PLAYTEST] Rim duel armour={} idle={} warned=true first={} swings={} hits={} final={} elapsed={}",
                            player.getArmor(),idle,afterFirst,swings,used,current,w.getTime()-startTick);
                    sawFinish=true;
                });
                next(20);
            }
            case 11 -> {
                require(sawFinish,"Unverified duel");
                if(++round<2){phase=5;frame=0;return;}
                Files.writeString(results.resolve("PASS.txt"),
                        "Two normal survival duels at Y 199 in a lit pen. Full splitjaw AI, no healing. Iron sword without armour, then netherite.");
                stop=true;mc.scheduleStop();
            }
        }
    }

    private int round,swings,lastSwing;
    private boolean warned;
    private volatile boolean sawFinish;
    private volatile dev.deepwell.wild.Hunter jaw;
    private volatile int beastId;
    private volatile long startTick,idle;
    private volatile float afterFirst;

    private static boolean worn(ServerPlayerEntity player) {
        return player.getEquippedStack(EquipmentSlot.CHEST).getDamage()>0;
    }
    private static double reach(net.minecraft.entity.player.PlayerEntity p,net.minecraft.entity.Entity mob) {
        return mob.getBoundingBox().getCenter().distanceTo(p.getEyePos());
    }
    private static void look(net.minecraft.entity.player.PlayerEntity p,net.minecraft.entity.Entity mob) {
        var d=mob.getBoundingBox().getCenter().subtract(p.getEyePos());
        p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));
    }
    private static void attack(MinecraftClient mc,dev.deepwell.wild.Hunter mob) {
        var p=mc.player;
        look(p,mob);
        require(reach(p,mob)<=3&&p.canSee(mob)&&p.getAttackCooldownProgress(.5f)>.98f,"Cannot reach at "+reach(p,mob));
        mc.interactionManager.attackEntity(p,mob);
        p.swingHand(Hand.MAIN_HAND);
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
