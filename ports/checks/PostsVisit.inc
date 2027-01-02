            case 5 -> {
                if(!ready)return;
                mc.options.getFov().setValue(74);
                server(mc,player->{
                    player.getInventory().clear();
                    player.getServerWorld().getGameRules().get(GameRules.NATURAL_REGENERATION).set(false,player.getServer());
                    station(player,false);
                });next(90);
            }
            case 6,10 -> {
                if(!ready)return;
                var cast=world.getEntitiesByClass(dev.deepwell.wild.Resident.class,p.getBoundingBox().expand(9),
                    e->e.isAlive()&&e.shape()==(phase==6?7:8));
                if(cast.isEmpty())return;
                require(cast.size()==1,"Multiple instructors");
                var npc=cast.get(0);opponent=npc.getId();lookAt(p,npc);
                if(frame<16)return;
                require(p.canSee(npc)&&p.distanceTo(npc)<3.9,"Unreachable opponent");
                mc.interactionManager.interactEntity(p,npc,Hand.MAIN_HAND);
                next(18);
            }
            case 7 -> {
                if(!book(mc))return;
                choose(mc,19);next(8);
            }
            case 8,13 -> {
                if(!ready)return;
                boolean sea=phase==13;
                var npc=(dev.deepwell.wild.Resident)world.getEntityById(opponent);
                require(npc!=null&&npc.isAlive()&&p.isAlive(),"Fight interrupted");
                var hud=message(mc);
                if(hud.isEmpty()){
                    drive(mc,false,false,false);
                    if(++lostBar<12)return;
                    require(!previous.isEmpty(),"No HUD");
                    Deepwell.LOG.info("[PLAYTEST] End of exercise, sea={} swings={} cues={} health={}",sea,swings,cues,p.getHealth());
                    if(sea){
                        require((cues&7)==7&&swings>=7&&p.getInventory().count(dev.deepwell.explore.Catalog.RECORDER)==1,
                            "No recorded victory");
                        server(mc,player->{
                            require(dev.deepwell.explore.VillageBook.of(player).research()==2,"Wrong path");
                            require(player.getHealth()>0&&player.getArmor()==15&&!player.isCreative(),"Wrong armour or flight");
                        });
                    }else{
                        require(p.getHealth()==20&&swings==3&&(cues&7)==7,"Sparring did not end cleanly");
                        server(mc,player->require((dev.deepwell.explore.VillageBook.of(player).lessons()&16)!=0,"No lesson"));
                    }
                    next(10);return;
                }
                lostBar=0;
                if(!previous.equals(hud)){
                    previous=hud;elapsed=0;
                    Deepwell.LOG.info("[PLAYTEST] {} on screen, range {}, health {}",hud,p.distanceTo(npc),p.getHealth());
                }
                elapsed++;
                double gap=p.distanceTo(npc);lookAt(p,npc);
                require(gap<9.8,"Out of bounds");
                int turn=hud.startsWith(sea?"trial.move.":"spar.move.")?Integer.parseInt(hud.substring(hud.length()-1)):-1;
                boolean open=hud.equals(sea?"trial.exposed":"spar.now");
                boolean forward=false,back=false,across=false;
                if(turn>=0){
                    cues|=1<<turn;
                    if(elapsed==5)photo(mc,(sea?"pressure-":"foot-")+turn);
                    if(!sea){
                        if(turn==0)back=gap<3.9;
                        if(turn==1)forward=gap>1.55;
                        if(turn==2){back=gap<2.1;across=elapsed>=7&&elapsed<=18;}
                    }else{
                        if(turn==0)across=elapsed>=6&&elapsed<=16;
                        if(turn==1)across=elapsed>=5&&elapsed<=20;
                        if(turn==2)forward=gap>2.8;
                    }
                }else if(open){
                    if(elapsed==3)photo(mc,sea?"pressure-go":"foot-go");
                    forward=gap>2.25;back=gap<1.8;
                    if(elapsed>3&&npc.special()&&p.age-lastAttack>13&&p.getAttackCooldownProgress(.5f)>.98f&&p.canSee(npc)&&
                        p.getEyePos().distanceTo(npc.getBoundingBox().getCenter())<=3&&mc.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit&&hit.getEntity()==npc){
                        mc.interactionManager.attackEntity(p,npc);
                        p.swingHand(Hand.MAIN_HAND);lastAttack=p.age;swings++;
                    }
                }else if(hud.equals("spar.good")||hud.equals("spar.ready")){
                    forward=gap>2.45;back=gap<2.0;
                }
                drive(mc,forward,back,across);
            }
            case 9 -> {
                if(!ready)return;
                photo(mc,"foot-finished");cues=swings=lostBar=0;previous="";lastAttack=-100;
                server(mc,player->{
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.DIAMOND_SWORD));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.HEAD,net.minecraft.item.Items.IRON_HELMET.getDefaultStack());
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST,net.minecraft.item.Items.IRON_CHESTPLATE.getDefaultStack());
                    player.equipStack(net.minecraft.entity.EquipmentSlot.LEGS,net.minecraft.item.Items.IRON_LEGGINGS.getDefaultStack());
                    player.equipStack(net.minecraft.entity.EquipmentSlot.FEET,net.minecraft.item.Items.IRON_BOOTS.getDefaultStack());
                    station(player,true);
                });
                next(110);
            }
            case 11 -> {
                if(!book(mc))return;
                choose(mc,15);next(60);
            }
            case 12 -> {
                require(book(mc),"No pressure warning");
                photo(mc,"pressure-enter");click(mc,220,169,1);next(2);
            }
            case 14 -> {
                if(!ready)return;
                photo(mc,"pressure-won");
                Deepwell.LOG.info("[PLAYTEST] Posts PASS: three clean touches, three pressure cues, one recorder and a live director");
                Files.writeString(results.resolve("PASS.txt"),"Sparring and pressure with real keyboard movement and sword swings");
                next(15);
            }
            case 15 -> {stop=true;mc.scheduleStop();}
        }
    }
    private int opponent,lostBar,swings,cues,elapsed,lastAttack=-100;
    private String previous="";
    private dev.deepwell.world.Landmark lab;
    // Read the translated title of the boss bar actually on this client's screen.
    // No query into server combat state until after the bar has disappeared.
    private static String message(MinecraftClient mc)throws Exception{
        var hud=mc.inGameHud.getBossBarHud();
        for(var f:net.minecraft.client.gui.hud.BossBarHud.class.getDeclaredFields()){
            if(java.lang.reflect.Modifier.isStatic(f.getModifiers())||!java.util.Map.class.isAssignableFrom(f.getType()))continue;
            f.setAccessible(true);
            for(var value:((java.util.Map<?,?>)f.get(hud)).values()){
                if(value instanceof net.minecraft.entity.boss.BossBar bar&&bar.getName().getContent() instanceof net.minecraft.text.TranslatableTextContent text&&text.getKey().startsWith("deepwell.life."))
                    return text.getKey().substring("deepwell.life.".length());
            }
        }
        return "";
    }
    private static void drive(MinecraftClient mc,boolean forward,boolean back,boolean strafe){
        mc.options.forwardKey.setPressed(forward);
        mc.options.backKey.setPressed(back);
        mc.options.rightKey.setPressed(strafe);
    }
    private static void lookAt(net.minecraft.entity.player.PlayerEntity p,net.minecraft.entity.Entity npc){
        var d=npc.getBoundingBox().getCenter().subtract(p.getEyePos());
        p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));
    }
