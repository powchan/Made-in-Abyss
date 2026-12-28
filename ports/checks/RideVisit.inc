            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    ServerWorld w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    var s=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.FOREST);
                    require(dev.deepwell.explore.GondolaEntity.clear(w,s)
                            || w.getChunk(dev.deepwell.explore.GondolaEntity.berth(s,false))!=null,"No camp");
                    camp=s;
                    lower=dev.deepwell.explore.GondolaEntity.berth(s,false);
                    upper=dev.deepwell.explore.GondolaEntity.berth(s,true);
                    float yaw=(float)Math.toDegrees(Math.atan2(-s.dx(),s.dz()));
                    player.teleport(w,lower.getX()+.5,lower.getY()+1,lower.getZ()+.5,yaw,88);
                    player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(62);
            }
            case 6,8 -> {
                var pad=phase==6?lower:upper;
                if(!ready||!world.isChunkLoaded(pad))return;
                require(!p.isCreative()&&p.getBlockPos().equals(pad.up()),"Missed pad "+p.getPos()+" expected "+pad.up());
                require(world.getBlockState(pad).isOf(dev.deepwell.explore.Catalog.HOIST),"Missing pad "+pad);
                photo(mc,phase==6?"station":"balcony");
                use(mc,pad);
                last=p.getY();aboard=false;steps=0;
                next(0);
            }
            case 7,9 -> {
                if(!ready)return;
                if(frame>360)throw new IllegalStateException("Hoist timed out "+p.getPos()+" mounted="+p.hasVehicle());
                if(p.hasVehicle()){
                    if(!aboard){
                        aboard=true;
                        p.setPitch(10);
                        mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK);
                    }
                    require(p.getVehicle() instanceof dev.deepwell.explore.GondolaEntity,"Unexpected vehicle");
                    if(frame==80)photo(mc,phase==7?"ride-up":"ride-down");
                    if(frame==154){
                        mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                        p.setPitch(-4);
                    }
                    if(frame==171)photo(mc,phase==7?"at-canopy":"approach-bridge");
                    double height=p.getY();
                    if(Math.abs(height-last)>.006){
                        largest=Math.max(largest,Math.abs(height-last));
                        steps++;
                    }
                    last=height;
                    return;
                }
                if(!aboard)return;
                var dest=(phase==7?upper:lower).up();
                Deepwell.LOG.info("[PLAYTEST] Gondola phase={} frames={} vertical steps={} max={} rider={} dest={} health={}",
                        phase,frame,steps,largest,p.getPos(),dest,p.getHealth());
                require(steps>=120&&largest<.64&&p.getBlockPos().equals(dest)&&p.isAlive()&&p.getHealth()==20,
                        "Bad hoist landing "+p.getPos()+" "+steps+" ticks "+largest+" hp="+p.getHealth());
                if(phase==7){
                    p.setPitch(88);
                    server(mc,player->{
                        require(player.getBlockPos().equals(upper.up()),"No server ascent");
                        require(player.hasStatusEffect(StatusEffects.NAUSEA)||player.hasStatusEffect(StatusEffects.WEAKNESS),
                                "Ride ignored the curse");
                        player.getServerWorld().getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,player.getServer());
                        Deepwell.LOG.info("[PLAYTEST] ascent strain in the gondola verified on the server");
                    });
                }
                if(phase==7){phase=70;frame=0;wait=28;return;}
                next(42);
            }
            case 70,71,76,77 -> {
                if(!ready)return;
                var goal=phase==77?upper:camp.point(-3,21,phase==71?-16:-12);
                if(!walk(mc,goal))return;
                if(phase==76){phase=80;frame=0;wait=4;return;}
                if(phase==77){
                    p.setPitch(88);phase=8;frame=0;wait=12;
                }else next(6);
            }
            case 72 -> {
                if(!ready)return;
                var lens=camp.point(-3,22,-18);
                look(mc,lens);
                require(world.getBlockState(lens).isOf(dev.deepwell.explore.Catalog.SCOPE),"Missing telescope");
                var group=world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class,new net.minecraft.util.math.Box(
                        camp.point(-20,19,-55)).expand(9),e->e.getType()==dev.deepwell.wild.Species.site(13).type&&e.isAlive());
                if(frame>480)throw new IllegalStateException("No natural Inbyo opposite the balcony");
                if(group.isEmpty())return;
                Deepwell.LOG.info("[PLAYTEST] Wild Inbyo on high branches in {} ticks at {}",frame,group.get(0).getBlockPos());
                next(4);
            }
            case 73 -> {
                if(!ready)return;
                var lens=camp.point(-3,22,-18);
                require(mc.crosshairTarget instanceof BlockHitResult aim&&aim.getBlockPos().equals(lens),"Scope not in reach");
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,(BlockHitResult)mc.crosshairTarget);
                next(9);
            }
            case 74 -> {
                if(!ready)return;
                photo(mc,"spy");
                server(mc,player->{
                    var w=player.getServerWorld();
                    require(dev.deepwell.explore.Folio.get(w).sightings(player.getUuid()).isEmpty(),"Looked without journal");
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(dev.deepwell.wild.FieldJournal.BOOK));
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(14);
            }
            case 75 -> {
                if(!ready||!p.getMainHandStack().isOf(dev.deepwell.wild.FieldJournal.BOOK))return;
                var lens=camp.point(-3,22,-18);
                require(mc.crosshairTarget instanceof BlockHitResult aim&&aim.getBlockPos().equals(lens),"Lost telescope");
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,(BlockHitResult)mc.crosshairTarget);
                phase=78;frame=0;wait=9;
            }
            case 78 -> {
                if(!ready)return;
                photo(mc,"scope-notes");
                server(mc,player->{
                    var w=player.getServerWorld();
                    var journal=dev.deepwell.explore.Folio.get(w);
                    var entries=journal.sightings(player.getUuid());
                    require(entries.get(80)&&journal.studies(player.getUuid()).isEmpty(),"Incorrect observation "+entries);
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,w.getServer());
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                    Deepwell.LOG.info("[PLAYTEST] Telescope logged wild Inbyo on journal page 80");
                });
                phase=76;frame=0;wait=12;
            }
            case 80 -> {
                if(!ready||!walk(mc,camp.point(0,21,-8)))return;
                server(mc,player->{
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.BEEF,2));
                    player.playerScreenHandler.sendContentUpdates();
                    var w=player.getServerWorld();
                    var axis=new Landform(dev.deepwell.ruins.Surveyor.seed(w)).axis(0,0);
                    shaft=new Vec3d(axis.x()+.5,0,axis.z()+.5);
                });
                next(10);
            }
            case 81 -> {
                if(!ready||shaft==null||p.getMainHandStack().getCount()!=2)return;
                var box=camp.point(-3,21,-6);
                require(world.getBlockState(box).isOf(dev.deepwell.explore.Catalog.VESSEL),"Missing white box");
                look(mc,box);
                next(8);
            }
            case 82 -> {
                if(!ready)return;
                var box=camp.point(-3,21,-6);
                require(mc.crosshairTarget instanceof BlockHitResult aim&&aim.getBlockPos().equals(box),"White box out of reach");
                photo(mc,"white-box");
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,(BlockHitResult)mc.crosshairTarget);
                next(0);
            }
            case 83 -> {
                var box=camp.point(-3,21,-6);
                var pieces=world.getEntitiesByClass(dev.deepwell.explore.RemnantEntity.class,
                        new net.minecraft.util.math.Box(box).expand(12),e->e.isAlive());
                if(pieces.isEmpty()){
                    if(frame<12)return;
                    require(sawMorsel&&maxCrawl>6.3&&p.getMainHandStack().getCount()==1,"No crawl or wrong cost "+maxCrawl);
                    Deepwell.LOG.info("[PLAYTEST] White vessel. One raw beef spent, crawled {} blocks toward the real axis and expired",maxCrawl);
                    phase=84;frame=0;wait=2;return;
                }
                require(frame<174&&pieces.size()==1,"Duplicate or persistent sample");
                var piece=pieces.get(0);
                var target=piece.getPos().add(0,.12,0);
                var d=target.subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
                p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));
                double before=Math.hypot(box.getX()+.5-shaft.x,box.getZ()+.5-shaft.z);
                double now=Math.hypot(target.x-shaft.x,target.z-shaft.z);
                maxCrawl=Math.max(maxCrawl,before-now);sawMorsel=true;
                if(frame==10||frame==36||frame==79)photo(mc,"stir-"+frame);
            }
            case 84 -> {
                if(!ready||!walk(mc,camp.point(0,21,-11)))return;
                server(mc,player->{
                    require(player.getMainHandStack().getCount()==1,"Server cost mismatch");
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                phase=77;frame=0;wait=8;
            }
            case 10 -> {
                if(!ready)return;
                require(!p.hasVehicle()&&p.getBlockPos().equals(lower.up()),"Lost return");
                photo(mc,"back-on-bridge");
                Files.writeString(results.resolve("PASS.txt"),"Rode both ways through layer II. Strain on ascent. Largest step "+largest);
                stop=true;mc.scheduleStop();
            }
        }
    }
    private static void look(MinecraftClient mc,BlockPos pos) {
        var p=mc.player;
        var d=pos.toCenterPos().subtract(p.getEyePos());
        p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));
    }
    private boolean walk(MinecraftClient mc,BlockPos goal) {
        var p=mc.player;
        double dx=goal.getX()+.5-p.getX(),dz=goal.getZ()+.5-p.getZ();
        if(frame>138)throw new IllegalStateException("Blocked going to "+goal+" from "+p.getPos());
        boolean reached=Math.hypot(dx,dz)<.32;
        if(!reached){
            p.setYaw((float)Math.toDegrees(Math.atan2(-dx,dz)));p.setPitch(16);
        }
        mc.options.forwardKey.setPressed(!reached);
        return reached;
    }
    private dev.deepwell.world.Landmark camp;
    private BlockPos lower,upper;
    private double last,largest;
    private int steps;
    private boolean aboard,sawMorsel;
    private double maxCrawl;
    private volatile Vec3d shaft;
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
