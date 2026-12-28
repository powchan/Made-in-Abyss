            case 5 -> {
                if(!ready)return;
                server(mc,player->{
                    // The fish's fluid check includes a one-block margin across
                    // a seam. Wait a tick for the FULL chunks to become visible
                    // to Entity.isRegionUnloaded before manually ticking it.
                    var w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    var f=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.SEA);
                    for(int u:new int[]{5,11})for(int v:new int[]{-64,-52}){
                        var probe=f.point(u,-137,v);
                        w.setChunkForced(probe.getX()>>4,probe.getZ()>>4,true);
                        w.getChunk(probe);
                    }
                });
                phase=49;wait=15;frame=0;
            }
            case 49 -> {
                if(!ready)return;
                phase=5;
                mc.options.hudHidden=true;
                server(mc,player->{
                    ServerWorld w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    Landform land=new Landform(seed);
                    for(Stratum layer:Stratum.values()){
                        var b=dev.deepwell.depth.Band.of(layer);
                        var at=dev.deepwell.world.Landmark.forCell(seed,land,0,0,layer);
                        require(at.present(),"Centre well lacks landmark");
                        require(w.getBlockState(at.marker()).isOf(b.block("landmark")),"Missing site "+layer);
                        BlockPos door=at.threshold();
                        require(w.getBlockState(door).isAir() && w.getBlockState(door.up()).isAir() && !w.getBlockState(door.down()).isAir(),"Bad threshold "+layer);
                        require(w.getBlockState(at.point(0,1,0)).isAir() && w.getBlockState(at.point(0,2,0)).isAir(),"No standing room "+layer);
                        require(at.equals(dev.deepwell.ruins.SiteUse.closest(w,door,layer,false)),"Wrong chart "+layer);
                        var far=dev.deepwell.ruins.SiteUse.closest(w,door.add(-1760,0,3520),layer,true);
                        require(at.equals(far),"Distant chart invented a duplicate "+layer);
                        var pt=at.point(0,1,0);
                        player.teleport(w,pt.getX()+.5,pt.getY(),pt.getZ()+.5,0,0);
                        boolean clear=layer==Stratum.CITY||layer==Stratum.GOBLETS;
                        require(new Survey(w,pt,0).read(pt).clear()==clear,"Wrong shelter "+layer);
                        require(new Survey(w,door,0).read(door).natural()>0,"Exterior shield "+layer);
                        player.setStackInHand(Hand.MAIN_HAND,new ItemStack(net.minecraft.item.Items.PAPER,2));
                        player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
                        w.getBlockState(at.marker()).onUse(w,player,Hand.MAIN_HAND,
                             new BlockHitResult(Vec3d.ofCenter(at.marker()),Direction.UP,at.marker(),false));
                        require(player.getMainHandStack().getCount()==1 && player.getInventory().contains(b.stack("imprint",1)),"No rubbing "+layer);
                        Deepwell.LOG.info("[PLAYTEST] site {} door {} seal {} interior={} imprint verified",layer,door,at.marker(),clear);
                    }
                    checkRoute(player);
                    try { checkSpecies(player); }
                    finally {
                        var f=dev.deepwell.world.Transect.frame(seed,land,Stratum.SEA);
                        for(int u:new int[]{5,11})for(int v:new int[]{-64,-52}){
                            var probe=f.point(u,-137,v);
                            w.setChunkForced(probe.getX()>>4,probe.getZ()>>4,false);
                        }
                    }
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.changeGameMode(GameMode.CREATIVE);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,20000,0,false,false,false));
                    w.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(true,w.getServer());
                    w.setTimeOfDay(4800);
                    camera(player,0);
                });
                next(115);
            }
            case 6 -> {
                if(!ready)return;
                int i=camera;
                photo(mc,labels[i]);
                if(++camera==labels.length){
                    next(15);
                } else {
                    int n=camera;
                    server(mc,player->camera(player,n));
                    wait=n==16?175:64;
                }
            }
            case 7 -> {
                if(!ready)return;
                server(mc,player->{
                    ServerWorld w=player.getServerWorld();
                    long seed=dev.deepwell.ruins.Surveyor.seed(w);
                    Landform land=new Landform(seed);
                    for(Stratum layer:Stratum.values()){
                        var at=dev.deepwell.world.Landmark.forCell(seed,land,0,0,layer);
                        require(w.getBlockState(at.marker()).isOf(dev.deepwell.depth.Band.of(layer).block("landmark")),"lost marker "+layer);
                    }
                    Deepwell.LOG.info("[PLAYTEST] all seven sites checked again after tick");
                });
                next(20);
            }
            case 8 -> {
                Files.writeString(results.resolve("PASS.txt"),"Star Compass entry, seven generated sites, entrances, navigation, natural field pockets, seven paper rubbings, post-tick check.");
                stop=true;
                mc.scheduleStop();
            }
        }
    }
    private static final String[] labels={"carrion","orbpiercer","hamashirama","rim","forest","forest-side","fault","fault-bow","goblets","goblets-side","goblets-interior","goblets-garden","sea","sea-door","sea-dive","city-gate","city","city-square","city-side","vortex","forest-bridge","goblets-yard","city-high","nest","turbinid","crimsonjaw","mist","oldcity","dragon-side"};
    private static final int[][] views={
        {1,0,2,-23,2,3,-19},{3,-15,2,-26,-20,2,-23},{4,4,-138,-61,8,-137,-58},
        {0,6,11,-20,0,2,1},
        {1,8,6,-24,0,5,2},{1,-21,10,-16,3,4,0},
        {2,-8,9,-21,0,5,0},{2,16,7,-19,-5,4,0},
        {3,8,6,-16,0,4,2},{3,-11,9,-13,1,5,3},{3,1,1,-4,0,2,3},{3,-17,2,-3,-19,1,1},
        {4,6,8,-16,0,4,2},{4,0,3,-23,0,6,4},{4,0,2,13,0,-2,18},
        {5,0,3,-30,0,5,4},{5,0,4,-16,0,4,5},{5,2,1,-7,-2,2,2},{5,-3,7,11,6,3,-7},
        {6,4,11,-17,0,0,6},{1,0,2,-23,0,5,4},{3,-3,2,-13,0,4,1},{5,0,10,-11,0,2,6},
        {5,-2,6,-16,0,8,4},{5,-2,5,-10,0,6,-2},{2,0,6,-14,1,7,-9},
        {5,-2,3,-17,1,5,-12},{5,6,12,7,-5,6,-4},{5,4,5,-7,0,6,-2}
    };
    private void camera(ServerPlayerEntity player,int view){
        ServerWorld w=player.getServerWorld();
        long seed=dev.deepwell.ruins.Surveyor.seed(w);
        int[] a=views[view];
        var at=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.values()[a[0]]);
        if(view==2)at=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.SEA);
        if (view>=23 && at.layer()==Stratum.CITY)at=dev.deepwell.world.FossilCity.plan(at);
        var pos=at.point(a[1],a[2],a[3]);var aim=at.point(a[4],a[5],a[6]);
        double dx=aim.getX()-pos.getX(),dz=aim.getZ()-pos.getZ(),dy=aim.getY()-pos.getY()-1.62;
        float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
        float pitch=(float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz)));
        player.teleport(w,pos.getX()+.5,pos.getY(),pos.getZ()+.5,yaw,pitch);
        player.getAbilities().flying=true;
        player.sendAbilitiesUpdate();player.setVelocity(Vec3d.ZERO);player.fallDistance=0;
        if(view<2)require(w.getBlockState(pos.up()).isAir(),"Fauna view obstructed "+labels[view]);
        if(view==24)pose(player,at,5,at.point(0,5,-2));
        if(view==25)pose(player,at,6,at.point(1,6,-9));
        if(view==26)pose(player,at,7,at.point(1,4,-12));
        if(view==0)pose(player,at,0,at.point(2,2,-19));
        if(view==1)pose(player,at,1,at.point(-20,1,-23));
        if(view==2)pose(player,at,20,at.point(8,-137,-58));
        Deepwell.LOG.info("[PLAYTEST] camera {} {} {}",labels[view],pos,w.getBlockState(pos.up()));
        if(at.layer()==Stratum.CITY)Deepwell.LOG.info("[PLAYTEST] population {}",w.getEntitiesByClass(dev.deepwell.wild.Resident.class,new net.minecraft.util.math.Box(at.marker()).expand(28),e->e.isAlive()).stream().map(e->e.getType().getTranslationKey()).toList());
    }
    /** Exercise the actual interaction handlers, recipes and all three spawn surfaces. */
    private void checkRoute(ServerPlayerEntity player){
        ServerWorld w=player.getServerWorld();
        long seed=dev.deepwell.ruins.Surveyor.seed(w);
        var land=new Landform(seed);
        var grid=new net.minecraft.inventory.CraftingInventory(player.playerScreenHandler,3,3);
        for(var layer:Stratum.values()){
            var b=dev.deepwell.depth.Band.of(layer);
            var inv=player.getInventory();
            int index=inv.getSlotWithStack(b.stack("imprint",1));
            require(index>=0,"Rubbing missing "+layer);
            grid.setStack(layer.ordinal(),inv.removeStack(index,1));
        }
        grid.setStack(8,new ItemStack(net.minecraft.item.Items.COMPASS));
        var recipe=w.getRecipeManager().getFirstMatch(net.minecraft.recipe.RecipeType.CRAFTING,grid,w).orElseThrow();
        ItemStack atlas=recipe.value().craft(grid,w.getRegistryManager());
        var end=dev.deepwell.depth.Band.of(Stratum.VORTEX);
        require(atlas.isOf(end.item("atlas")),"Wrong product");
        grid.setStack(0,grid.getStack(1).copy());
        require(!recipe.value().matches(grid,w),"Duplicate rubbing accepted");
        for(int i=0;i<13;i++)player.getItemCooldownManager().update();
        var spot=dev.deepwell.world.Landmark.forCell(seed,land,0,0,Stratum.VORTEX).point(0,1,-1);
        w.setBlockState(spot,end.state("atlas"));
        player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
        player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
        press(player,spot);
        w.removeBlock(spot,false);
        for(var layer:Stratum.values()){
            if(layer==Stratum.CITY||layer==Stratum.GOBLETS)continue; // already tested by SettlementScenario
            var at=dev.deepwell.world.Landmark.forCell(seed,land,0,0,layer);
            var pt=at.point(0,1,0);
            player.teleport(w,pt.getX()+.5,pt.getY(),pt.getZ()+.5,0,0);
            var item=switch(layer){
                case RIM -> new ItemStack(dev.deepwell.explore.Catalog.FLOWER.asItem());
                case FOREST -> new ItemStack(net.minecraft.item.Items.SPYGLASS);
                case FAULT -> new ItemStack(dev.deepwell.explore.Catalog.SILK);
                case SEA -> dev.deepwell.explore.WhistleItem.attune(player);
                default -> new ItemStack(dev.deepwell.depth.Band.CHART);
            };
            player.setStackInHand(Hand.MAIN_HAND,item);
            press(player,at.marker());
            var b=dev.deepwell.depth.Band.of(layer);
            require(player.getItemCooldownManager().isCoolingDown(b.item("landmark")),"Failed station "+layer);
            switch(layer){
                case RIM -> require(player.getInventory().count(dev.deepwell.explore.Catalog.FLOWER.asItem())==0 && player.getMainHandStack().isEmpty(),"Flower not offered");
                case FOREST -> require(player.getMainHandStack().isOf(net.minecraft.item.Items.SPYGLASS),"Spyglass consumed");
                case FAULT -> require(player.getInventory().count(dev.deepwell.explore.Catalog.ROPE.asItem())==16,"Bad rope amount");
                case SEA -> {
                    require(!player.hasStatusEffect(StatusEffects.WATER_BREATHING)
                            &&!player.hasStatusEffect(StatusEffects.SLOW_FALLING)
                            &&!player.hasStatusEffect(dev.deepwell.explore.Catalog.DIVING)
                            &&dev.deepwell.explore.WhistleItem.recognizes(player.getMainHandStack(),player)
                            &&w.getBlockState(at.point(0,0,17)).isOf(dev.deepwell.explore.Catalog.CRADLE),
                            "Idofront marker should locate the altar without applying a buff");
                }
                case VORTEX -> require(!player.hasStatusEffect(StatusEffects.NIGHT_VISION)&&!player.hasStatusEffect(StatusEffects.SLOW_FALLING) && player.getMainHandStack().isOf(dev.deepwell.depth.Band.CHART),"Survey ledge granted an invented buff");
                default -> {}
            }
        }
        player.clearStatusEffects();
        Deepwell.LOG.info("[PLAYTEST] atlas crafted and used, duplicate rubbing rejected, stations I II III V VII verified");
    }

    private void press(ServerPlayerEntity player,BlockPos pos){
        var hit=new BlockHitResult(Vec3d.ofCenter(pos),Direction.UP,pos,false);
        var action=player.interactionManager.interactBlock(player,player.getServerWorld(),
            player.getMainHandStack(),Hand.MAIN_HAND,hit);
        require(action.isAccepted(),"Station rejected "+pos);
    }

    private void pose(ServerPlayerEntity player,dev.deepwell.world.Landmark at, int id, BlockPos pos){
        var w=player.getServerWorld();
        var species=dev.deepwell.wild.Species.site(id);
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)w.getChunk(pos.add(x,0,z));
        var mob=species.spawn(w,pos,net.minecraft.entity.SpawnReason.MOB_SUMMONED);
        require(mob!=null,"Cannot spawn "+id+" at "+pos+" below="+w.getBlockState(pos.down()));
        mob.setAiDisabled(true);
        mob.setNoGravity(true);
        mob.setPersistent();
        var dir=player.getPos().subtract(mob.getPos());
        float angle=(float)Math.toDegrees(Math.atan2(-dir.x,dir.z))+(id==5?53f:id==6?65f:24f);
        mob.setYaw(angle);mob.setHeadYaw(angle);mob.setBodyYaw(angle);
        Deepwell.LOG.info("[PLAYTEST] staged {} on generated spawn surface {}",mob.getType().getTranslationKey(),pos);
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
