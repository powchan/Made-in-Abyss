            case 5 -> {
                if(!ready)return;
                require(!p.isCreative() && gate.up().equals(p.getBlockPos()),"Unexpected arrival");
                for(String name:java.util.List.of("peep","signal","resonance","talons","wings","shell","quills","bellow")){
                    var cue=mc.getSoundManager().get(Deepwell.id(name));
                    require(cue!=null&&cue.getWeight()>0&&cue.getSubtitle()!=null&&
                            !cue.getSubtitle().getString().equals("subtitles.deepwell."+name),"Missing clip or untranslated "+name);
                }
                Deepwell.LOG.info("[PLAYTEST] all eight positional cues resolved with subtitles");
                photo(mc,"arrival");
                server(mc,player->{
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    dock=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.RIM);
                    require(dock.u(gate.getX(),gate.getZ())==0 && gate.getY()==254,"Gate missed dock "+gate);
                });
                phase=51;frame=0;
            }
            case 51 -> {
                if(!ready)return;
                mc.options.forwardKey.setPressed(true);
                if(frame>250)throw new IllegalStateException("Walking to the rope timed out "+p.getPos());
                if(p.getY()>=254)return;
                require(p.getBlockPos().equals(dock.point(0,253,-56)),"Missed hoist "+p.getPos());
                mc.options.forwardKey.setPressed(false);
                p.setPitch(63);
                lastHeight=p.getY();
                phase=52;frame=0;
            }
            case 52 -> {
                if(!ready)return;
                if(frame>390)throw new IllegalStateException("The rope stalled "+p.getPos());
                double y=p.getY();
                if(lastHeight>y){ropeSteps++;ropeDrop=Math.max(ropeDrop,lastHeight-y);}
                lastHeight=y;
                if(frame==70)photo(mc,"rope");
                if(y>231.05)return;
                require(y>=231 && ropeDrop<=.24 && ropeSteps>115 && p.getHealth()>=20 && !p.isCreative(),
                        "Fell off the hoist "+p.getPos()+" damage="+p.getHealth()+" step="+ropeDrop);
                Deepwell.LOG.info("[PLAYTEST] landed in the basket with {} HP in {} steps, max drop {}",p.getHealth(),ropeSteps,ropeDrop);
                p.setPitch(5);
                phase=53;frame=0;
            }
            case 53 -> {
                if(!ready)return;
                double v=(p.getX()-.5-dock.cx())*dock.dx()+(p.getZ()-.5-dock.cz())*dock.dz();
                mc.options.backKey.setPressed(v>-57.1);
                if(v>-57.1)return;
                p.setYaw((float)Math.toDegrees(Math.atan2(-dock.dz(),-dock.dx())));
                phase=54;frame=0;wait=8;
            }
            case 54 -> {
                if(!ready)return;
                if(frame==1)photo(mc,"basket");
                if(frame>375)throw new IllegalStateException("Trail blocked "+p.getPos());
                int u=dock.u(p.getBlockX(),p.getBlockZ());
                int aim=Math.min(34,u+3);
                int v=dev.deepwell.world.Transect.hoistV(Math.min(31,aim));
                var goal=dock.point(aim,210,v);
                p.setYaw((float)Math.toDegrees(Math.atan2(p.getX()-.5-goal.getX(),goal.getZ()+.5-p.getZ())));
                p.setPitch(26);
                mc.options.forwardKey.setPressed(u<33);
                if(u<=16&&u>=14&&!slope){photo(mc,"downhill");slope=true;}
                if(u<33)return;
                require(!p.isCreative() && p.getHealth()==20 && p.getBlockY()==211,"Injury or displacement on foot "+p.getPos());
                Deepwell.LOG.info("[PLAYTEST] survival gate to first ledge {} HP at {}",p.getHealth(),p.getPos());
                phase=55;frame=0;wait=8;
            }
            case 55 -> {
                if(!ready)return;
                photo(mc,"first-ledge");
                phase=5;
                server(mc,player->{
                    var w=player.getServerWorld();
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    w.setTimeOfDay(1800);
                    player.changeGameMode(GameMode.CREATIVE);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,20000,0,false,false,false));
                    player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                    camera(player,0);
                });
                mc.options.hudHidden=true;
                next(124);
            }
            case 6 -> {
                if(!ready||!world.isChunkLoaded(p.getBlockPos()))return;
                photo(mc,labels[camera]);
                if(++camera<labels.length){
                    int n=camera;
                    server(mc,player->camera(player,n));
                    wait=labels[n].startsWith("goblet-")?126:
                            labels[n].equals("village-gate")?150:views[n][0]==views[n-1][0]?47:76;
                    frame=0;
                }else{
                    mc.options.hudHidden=false;
                    server(mc,player->{
                        var w=player.getServerWorld();
                        long seed=dev.deepwell.ruins.Surveyor.seed(w);
                        w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                        var station=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.SEA);
                        dive=station.point(0,0,17);
                        var land=new Landform(seed);
                        var front=dev.deepwell.world.Transect.frame(seed,land,Stratum.SEA);
                        var city=dev.deepwell.world.Transect.frame(seed,land,Stratum.CITY);
                        var town=dev.deepwell.world.Landmark.forCell(seed,land,0,0,Stratum.CITY);
                        for(int i=71;i>49;i--)shore.add(front.point(0,-196,i));
                        for(var step:dev.deepwell.world.CrownWalk.upper(front,city))
                            shore.add(city.point(step.u(),step.y()+1,step.v()));
                        springStep=shore.size();
                        for(var step:dev.deepwell.world.CrownWalk.lower(town.y()))
                            shore.add(city.point(step.u(),step.y()+1,step.v()));
                        for(int i=-38;i<=-27;i++)shore.add(town.point(0,1,i));
                        exitBearing=(float)Math.toDegrees(Math.atan2(front.dx(),-front.dz()));
                        require(w.getBlockState(dive).isOf(dev.deepwell.explore.Catalog.CRADLE),"Missing altar "+dive);
                        player.teleport(w,dive.getX()+.5,dive.getY()+1,dive.getZ()+.5,0,89);
                        player.getAbilities().flying=true;player.sendAbilitiesUpdate();
                        player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    });
                    next(40);
                }
            }
            case 7 -> {
                if(!ready||!p.getBlockPos().equals(dive.up()))return;
                server(mc,player->{
                        player.changeGameMode(GameMode.SURVIVAL);
                        player.getAbilities().flying=false;player.sendAbilitiesUpdate();
                        player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                        player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                        player.setStackInHand(Hand.MAIN_HAND,dev.deepwell.explore.WhistleItem.attune(player));
                        player.playerScreenHandler.sendContentUpdates();
                    });
                next(35);
            }
            case 8 -> {
                if(!ready||!p.getMainHandStack().isOf(dev.deepwell.explore.Catalog.WHISTLES.get(4)))return;
                require(!p.isCreative()&&p.getBlockPos().equals(dive.up()),"Not standing on cradle "+p.getPos());
                photo(mc,"dive-start");
                use(mc,dive);
                lastHeight=p.getY();
                next(0);
            }
            case 9 -> {
                if(!ready)return;
                double y=p.getY();
                if(frame==26){
                    require(p.getVehicle() instanceof dev.deepwell.explore.DivingBellEntity,"Did not board the bell");
                    server(mc,player->{
                        require(player.getVehicle() instanceof dev.deepwell.explore.DivingBellEntity,"Unconfirmed boarding");
                        ride=(dev.deepwell.explore.DivingBellEntity)player.getVehicle();
                    });
                    mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK);
                    p.setPitch(5);p.setYaw(exitBearing+20);
                }
                if(frame==62)photo(mc,"aboard");
                if(frame==81){
                    mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                    p.setPitch(12);p.setYaw(exitBearing+6);
                }
                long now=System.nanoTime();
                if(y<lastHeight-.001){
                    double fall=lastHeight-y;
                    if(fall>.251)Deepwell.LOG.info("[PLAYTEST] client fall {} after {}ms at {} tick {} dt={}",
                            fall,(now-lastClock)/1000000,y,frame,p.age-lastAge);
                    steps++;maxStep=Math.max(maxStep,fall);
                }
                lastAge=p.age;lastClock=now;
                lastHeight=y;
                if(p.getBlockY()>=-196&&p.getBlockY()<=-153)columnsSeen.set(-153-p.getBlockY());
                if(y<-174&&!midway){diveShot=ScreenshotRecorder.takeScreenshot(mc.getFramebuffer());midway=true;}
                if(y<-188 && !deepPhoto){iceShot=ScreenshotRecorder.takeScreenshot(mc.getFramebuffer());deepPhoto=true;p.setYaw(exitBearing);p.setPitch(4);}
                if(frame>750)throw new IllegalStateException("Altar stalled at "+y+" in "+steps+" frames");
                if(p.hasVehicle()||p.getBlockY()>-196)return;
                // Keep PNG encoding outside measured client ticks.
                require(diveShot!=null && iceShot!=null,"Missing onboard views");
                try(var a=diveShot;var b=iceShot){
                    a.writeTo(results.resolve("dive-motion.png"));
                    b.writeTo(results.resolve("under-ice.png"));
                }
                require(p.isAlive()&&Stratum.at(p.getBlockY())==Stratum.CITY&&columnsSeen.cardinality()==44&&steps>=120&&maxStep<=.5&&p.getHealth()==20,
                        "Skipped descent "+steps+" / "+maxStep+" in "+columnsSeen.cardinality()+" layers hp="+p.getHealth());
                Deepwell.LOG.info("[PLAYTEST] physical dive steps={} max={} finalY={} health={}",steps,maxStep,y,p.getHealth());
                photo(mc,"dive-land");
                server(mc,player->{
                    require(player.getBlockY()<-192&&player.isAlive(),"No server landing");
                    require(ride!=null && !ride.isAlive() && ride.descent()==176
                            && Math.abs(ride.getY()+196)<.001,"The server ride stopped early");
                    Deepwell.LOG.info("[PLAYTEST] verified {} server steps",ride.descent());
                });
                phase=90;wait=15;frame=0;
            }
            case 90 -> {
                if(!ready)return;
                require(!p.isCreative()&&!p.hasVehicle()&&p.isAlive()&&!p.getAbilities().flying,
                        "Lost traveller at "+cursor+" "+p.getPos());
                if(frame>1460)throw new IllegalStateException("No way out at "+cursor+" "+p.getPos()+" towards "+shore.get(cursor));
                int nearest=cursor;
                double best=Double.POSITIVE_INFINITY;
                for(int i=cursor;i<Math.min(cursor+6,shore.size());i++){
                    var pos=shore.get(i);
                    double gap=Math.hypot(p.getX()-.5-pos.getX(),p.getZ()-.5-pos.getZ());
                    if(gap<best){nearest=i;best=gap;}
                }
                cursor=nearest;
                if(frame%140==0)Deepwell.LOG.info("[PLAYTEST] shore step {}/{} at {}",cursor,shore.size(),p.getPos());
                boolean arrived=cursor>=shore.size()-1;
                mc.options.jumpKey.setPressed(cursor<3&&p.getY()<-196);
                mc.options.forwardKey.setPressed(!arrived);
                var aim=shore.get(Math.min(shore.size()-1,cursor+3));
                if(!arrived){
                    p.setYaw((float)Math.toDegrees(Math.atan2(p.getX()-.5-aim.getX(),aim.getZ()+.5-p.getZ())));
                    p.setPitch(cursor<20?3:14);
                    if(cursor>=14&&!tunnel){photo(mc,"dive-exit");tunnel=true;}
                    if(cursor>=36&&!lookout){photo(mc,"crown");lookout=true;}
                    if(cursor>=springStep-4&&!bank){photo(mc,"spring-route");bank=true;}
                    if(cursor>=shore.size()-27&&!below){photo(mc,"village-approach");below=true;}
                    return;
                }
                require(tunnel&&lookout&&bank&&below && p.getBlockY()==aim.getY(),"Did not reach the village gate "+p.getPos());
                photo(mc,"enter-village");
                Deepwell.LOG.info("[PLAYTEST] dry route {} waypoints in {} ticks to {} HP={}",shore.size(),frame,p.getPos(),p.getHealth());
                server(mc,player->{
                    var notes=dev.deepwell.explore.Folio.get(player.getServerWorld());
                    require(!notes.hollow(player.getUuid()) && notes.pass(player.getUuid())==0,"Forced to pay on the descent");
                    require(!player.isCreative() && player.isAlive() && player.getBlockPos().isWithinDistance(aim,3.0),"Missed the entrance");
                    player.changeGameMode(GameMode.CREATIVE);
                    player.getAbilities().flying=true;player.sendAbilitiesUpdate();
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.wild.FieldJournal.BOOK));
                    player.playerScreenHandler.sendContentUpdates();
                });
                phase=9;next(25);
            }
            case 10 -> {
                if(!ready||!p.getMainHandStack().isOf(dev.deepwell.wild.FieldJournal.BOOK))return;
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);next(16);
            }
            case 11 -> {
                if(!(mc.currentScreen instanceof dev.deepwell.client.JournalScreen book))return;
                require(book.index()==70,"Did not open the village chapter "+book.index());
                require(book.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0)&&book.index()==89,"No seventh chapter");
                require(book.keyPressed(GLFW.GLFW_KEY_DOWN,0,0)&&book.index()==96,"No tide bird in VII");
                require(book.keyPressed(GLFW.GLFW_KEY_DOWN,0,0)&&book.index()==89,"No wrap in VII");
                require(book.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0)&&book.index()==75,"Archive leaked into field pages");
                var accessible=new java.util.BitSet();
                for(int layer=0;layer<7;layer++){
                    int first=book.index();
                    do {
                        int key=book.index();
                        require(!accessible.get(key)&&!dev.deepwell.wild.FieldJournal.page(key).archived(),"Bad active entry "+key);
                        accessible.set(key);
                        require(book.keyPressed(GLFW.GLFW_KEY_DOWN,0,0),"No keyboard navigation");
                    } while(book.index()!=first);
                    if(layer==3){
                        require(book.mouseClicked((book.width-312)/2+31,(book.height-224)/2+44+4*17+5,0)
                                &&book.index()==97,"No spring fish in IV");
                    }
                    require(book.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0),"No chapter navigation");
                }
                require(accessible.cardinality()==30&&book.index()==75,"Incomplete field guide");
                Deepwell.LOG.info("[PLAYTEST] 30 keyboard entries, spring fish in IV, tide bird in VII, wrap to I");
                book.openEntry(0);next(4);
            }
            case 12 -> {
                if(!(mc.currentScreen instanceof dev.deepwell.client.JournalScreen book))return;
                require(book.index()==page,"Wrong journal entry "+book.index());
                if(page==0||page>=67)photo(mc,"book-"+page);
                if(++page<dev.deepwell.wild.FieldJournal.COUNT){
                    book.openEntry(page);wait=(page>=67||page==0)?11:3;frame=0;
                }else {
                    book.close();
                    Files.writeString(results.resolve("ALBUM.txt"),"Seven layers, "+(camera==0?1:camera)+
                            " habitat photos. Personal white whistle descent in survival: "+steps+
                            " steps, largest drop "+maxStep+". Opened "+page+" journal pages.");
                    server(mc,player->{
                        var w=player.getServerWorld();
                        long seed=dev.deepwell.ruins.Surveyor.seed(w);
                        var a=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.FOREST);
                        spray=a.point(0,111,-70);
                        player.teleport(w,spray.getX()+.5,111,spray.getZ()+.5,0,-75);
                        player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    });
                    next(30);
                }
            }
            case 13 -> {
                if(!ready||!world.isChunkLoaded(spray))return;
                server(mc,player->{
                    player.changeGameMode(GameMode.SURVIVAL);
                    player.getAbilities().flying=false;player.sendAbilitiesUpdate();
                    player.teleport(player.getServerWorld(),spray.getX()+.5,111,spray.getZ()+.5,0,-75);
                    player.setVelocity(Vec3d.ZERO);
                });
                next(8);
            }
            case 14 -> {
                if(!ready)return;
                if(frame==115)photo(mc,"in-spray");
                if(frame>520)throw new IllegalStateException("Waterfall failed to lift: "+p.getPos());
                if(p.getY()>=171.5) {
                    require(p.isAlive()&&!p.isCreative(),"No survival lift");
                    Deepwell.LOG.info("[PLAYTEST] ascent to {} hp={} in {} t",p.getY(),p.getHealth(),frame);
                    photo(mc,"at-rim");
                    mc.options.sneakKey.setPressed(true);
                    next(4);
                }
            }
            case 15 -> {
                if(!ready)return;
                mc.options.sneakKey.setPressed(true);
                if(frame>520)throw new IllegalStateException("Failed to descend "+p.getPos());
                if(p.getY()<=111.6) {
                    mc.options.sneakKey.setPressed(false);
                    require(p.isAlive()&&!p.isCreative(),"No survival descent");
                    Deepwell.LOG.info("[PLAYTEST] sneaking descent to {} hp={} in {} t",p.getY(),p.getHealth(),frame);
                    Files.writeString(results.resolve("PASS.txt"),Files.readString(results.resolve("ALBUM.txt"))+
                            " Waterfall ascended and descended in survival.");
                    stop=true;mc.scheduleStop();
                }
            }
        }
    }
    private int page,steps,ropeSteps;
    private dev.deepwell.world.Landmark dock;
    private double ropeDrop;
    private boolean slope;
    private double lastHeight,maxStep;
    private final java.util.BitSet columnsSeen=new java.util.BitSet(44);
    private boolean midway,deepPhoto,tunnel,lookout,bank,below;
    private int cursor,springStep,lastAge;
    private long lastClock;
    private net.minecraft.client.texture.NativeImage diveShot,iceShot;
    private float exitBearing;
    private final java.util.List<BlockPos> shore=new java.util.ArrayList<>();
    private dev.deepwell.explore.DivingBellEntity ride;
    private BlockPos dive,spray;
    private static final String[] labels={"orth","orth-rim","orth-wheel","orth-hoist","prayers","pond","skyfall","skyfall-bank","skyfall-top","fault-entry","roots","fault-window","fault-high","fault-fruit","fault-low","flowers","goblet-bank","goblet-rim","garden-stone","floe","ice-surface","sandbank","bell","shaft","springs","water","arcade","deep-camp","spiral","spiral-side",
        "approach-orth",
        "approach-seeker",
        "approach-wreck",
        "approach-refuge",
        "approach-front",
        "approach-seventh",
        "lost-airship",
        "canopy-nest",
        "watch-hollow",
        "watch-lift",
        "watch-glass",
        "watch-bough",
        "village-gate",
        "village-street",
        "village-inn",
        "village-kitchen",
        "village-lap",
        "village-market",
        "village-top",
        "village-stairs",
        "village-eye",
        "village-inhabitants","inversion-fork","inversion","low-arch",
        "burial-entrance","burial-gallery","burial-stairs","burial-remains","fossil-stand","fossil-stair","fossil-crown","orth-light","falls-light","fault-light","goblet-light","sea-light","spring-light","spiral-light","village-light","tower-light","horizon-light"};
    private static final int[][] views={
        {0,27,272,-50,-11,256,-92},
        {0,0,255,-68,-5,265,-115},
        {0,-10,247,-46,-23,243,-63},
        {0,-17,247,-43,0,239,-56},
        {0,-4,4,-17,1,2,4,1},
        {0,-9,2,2,-11,1,-7,1},
        {1,0,115,-44,0,134,-68},
        {1,12,113,-51,-6,116,-68},
        {1,8,160,-71,0,140,-63},
        {2,-60,95,-40,-60,96,-67},
        {2,-16,58,-86,-15,59,-92},
        {2,7,40,-57,7,41,-27},
        {2,-32,72,-43,-32,73,-26},
        {2,7,40,-42,7,41,-33},
        {2,41,12,-43,41,13,-26},
        {3,-1,-39,-41,1,-47,-60},
        {3,22,-41,-62,28,-44,-71},
        {3,27,-44,-66,27,-44,-76},
        {3,-7,-43,-53,-13,-44,-59},
        {4,0,-148,-38,0,-142,-58},
        {4,12,-126,-43,5,-133,-62},
        {4,75,-166,8,68,-169,-1},
        {4,1,3,13,0,0,17,1},
        {4,-1,-171,72,0,-197,72},
        {5,58,-220,1,63,-225,-6},
        {5,52,-223,3,49,-225,-1},
        {5,57,-222,-7,60,-221,8},
        {5,-60,-271,-11,-63,-275,0},
        {6,-72,-292,-9,-67,-299,-30},
        {6,5,-328,-65,22,-336,-55},
        {0,0,2,-41,0,3,-18,1},
        {1,0,2,-41,0,5,-16,1},
        {2,0,2,-41,0,5,-18,1},
        {3,0,2,-41,0,3,-20,1},
        {4,0,2,-41,0,4,-12,1},
        {6,0,2,-41,0,4,-10,1},
        {1,42,126,-33,56,133,-48},
        {1,-49,165,-43,-56,158,-34},
        {1,-4,22,-12,2,23,-1,1},
        {1,4,2,-23,-1,7,-16,1},
        {1,-4,21,-16,-3,22,-18,1},
        {1,-3,22,-20,-20,19,-55,1},
        {5,0,2,-41,0,4,-18,1},
        {5,0,1,-16,0,4,-2,1},
        {5,-12,1,-9,-16,2,-11,1},
        {5,12,1,-9,16,2,-11,1},
        {5,12,4,10,17,5,9,1},
        {5,2,1,-4,6,2,-2,1},
        {5,0,7,17,0,2,-5,1},
        {5,0,7,20,0,5,26,1},
        {5,8,-9,17,8,-8,9,1},
        {5,-4,1,-12,-9,2,-10,1},
        {6,-32,-316,-54,-24,-320,-51},
        {6,-23,-318,-59,-13,-317,-67},
        {6,-15,-323,-44,-9,-326,-45},
        {0,1,2,2,0,3,17,1},
        {0,-3,2,16,4,2,22,1},
        {0,-1,2,14,-1,-3,21,1},
        {0,-3,1,20,-6,2,21,1},
        {0,-29,254,-41,-42,245,-50},
        {0,-9,231,-54,-33,241,-54},
        {0,-43,246,-53,-44,244,-49},
        {0,0,255,-68,-5,265,-115},
        {1,12,113,-51,-6,116,-68},
        {2,7,40,-42,7,41,-33},
        {3,27,-44,-66,27,-44,-76},
        {4,12,-126,-43,5,-133,-62},
        {5,52,-223,3,49,-225,-1},
        {6,5,-328,-65,22,-336,-55},
        {5,0,1,-16,0,4,-2,1},
        {0,-1,1,8,0,3,17,1},
        {0,0,-13,18,-6,-12,22,1}
    };
    private void camera(ServerPlayerEntity player,int view){
        ServerWorld w=player.getServerWorld();
        long seed=dev.deepwell.ruins.Surveyor.seed(w);
        if(labels[view].equals("orth-light")){
            player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
        }
        if(labels[view].equals("village-gate"))
            w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,w.getServer());
        int[] a=views[view];
        var layer=Stratum.values()[a[0]];
        var f=a.length==8?dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,layer):
                dev.deepwell.world.Transect.frame(seed,new Landform(seed),layer);
        var pos=f.point(a[1],a[2],a[3]);var aim=f.point(a[4],a[5],a[6]);
        double dx=aim.getX()-pos.getX(),dz=aim.getZ()-pos.getZ(),dy=aim.getY()-pos.getY()-1.44;
        float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
        float pitch=(float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz)));
        player.teleport(w,pos.getX()+.5,pos.getY(),pos.getZ()+.5,yaw,pitch);
        player.getAbilities().flying=true;player.sendAbilitiesUpdate();
        player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
        Deepwell.LOG.info("[PLAYTEST] view {} at {} eye {}",labels[view],pos,w.getBlockState(pos.up()));
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
