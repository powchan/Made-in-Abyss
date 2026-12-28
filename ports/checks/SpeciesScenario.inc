    // Fabric 1.20.4, integrated server thread, isolated save only. Use fresh
    // prey so neither hits nor cleanup change any part of the visiting player.
    private static final class SpeciesTrial implements AutoCloseable {
        private final java.util.List<net.minecraft.entity.Entity> actors=new java.util.ArrayList<>();
        private final ServerWorld w;
        SpeciesTrial(ServerWorld w){this.w=w;}

        private <T extends net.minecraft.entity.mob.MobEntity> T place(T actor,Vec3d feet){
            require(actor!=null,"Missing trial entity");
            actors.add(actor);
            actor.refreshPositionAndAngles(feet.x,feet.y,feet.z,0,0);
            // Suppress random walking and vanilla melee without turning off
            // mobTick, attack warnings, target tracking or line-of-sight checks.
            actor.clearGoalsAndTasks();
            actor.setNoGravity(true);
            return actor;
        }
        private dev.deepwell.wild.Hunter hunter(int index,Vec3d feet){
            var type=dev.deepwell.wild.Species.site(index).type;
            return place((dev.deepwell.wild.Hunter)type.create(w),feet);
        }
        private net.minecraft.entity.passive.CowEntity prey(Vec3d feet){
            return place(net.minecraft.entity.EntityType.COW.create(w),feet);
        }
        private void tick(dev.deepwell.wild.Hunter hunter){
            // Normally ServerWorld advances age before Entity.tick(). Only
            // advance this actor, never the player, world clock or nearby AI.
            hunter.age++;
            hunter.tick();
            require(hunter.isAlive(),"Test hunter removed during "+hunter.kind().skill);
        }
        private void charge(dev.deepwell.wild.Hunter hunter,net.minecraft.entity.LivingEntity prey,
                            dev.deepwell.wild.Hunter.Move expected){
            hunter.setTarget(prey);
            for(int n=0;n<90&&!hunter.charging();n++)tick(hunter);
            require(hunter.charging()&&hunter.currentMove()==expected,"No windup for "+expected);
        }
        private void release(dev.deepwell.wild.Hunter hunter){
            for(int n=0;n<48&&hunter.charging();n++)tick(hunter);
            require(!hunter.charging(),"Stuck in windup "+hunter.kind().skill);
        }
        private void spines(Vec3d origin,boolean dodge){
            var beast=hunter(1,origin);
            var victim=prey(origin.add(7,0,-6));
            beast.setTarget(victim);
            for(int n=0;n<48&&!beast.charging();n++){
                // Change real positions without reporting velocity, as a
                // moving networked player can do on the server.
                victim.setPosition(victim.getPos().add(0,0,.25));
                tick(beast);
            }
            require(beast.charging()&&beast.currentMove()==dev.deepwell.wild.Hunter.Move.ORBPIERCER,
                    "Orbpiercer did not wind up");
            Vec3d here=victim.getPos(),ahead=here.add(0,0,4),behind=here.add(0,0,-4);
            require(!beast.touches(here)&&beast.touches(ahead)&&!beast.touches(behind),
                    "Spines failed to lead a moving target");
            float before=victim.getHealth();
            victim.setPosition(dodge?behind:ahead);
            release(beast);
            var venom=victim.getStatusEffect(StatusEffects.POISON);
            require(beast.touches(ahead)&&!beast.touches(behind),"Spine ring moved after warning");
            if(dodge)require(victim.getHealth()==before&&venom==null,"Reversal still took a hit");
            else require(victim.getHealth()<before&&venom!=null&&venom.getAmplifier()==1
                    &&venom.getDuration()==140,"Missing poison II on a direct hit");
        }
        private void flock(Vec3d origin){
            var bird=hunter(0,origin);
            var idle=hunter(0,origin.add(0,0,4));
            var busy=hunter(0,origin.add(0,0,-4));
            var oldPrey=prey(origin.add(-6,0,0));
            var target=prey(origin.add(7,0,0));
            // Only these two have to be indexed by the real world's query.
            require(w.spawnEntity(idle)&&w.spawnEntity(busy),"Cannot index flock");
            busy.setTarget(oldPrey);
            require(idle.getTarget()==null&&idle.canSee(target),"Bad flock baseline");
            charge(bird,target,dev.deepwell.wild.Hunter.Move.CARRION);
            require(idle.getTarget()==target&&busy.getTarget()==oldPrey,
                    "Carrion call missed idle ally or replaced an existing target");
            float before=target.getHealth();
            require(bird.getMaxHealth()==18&&bird.getArmor()==1,"Unexpected canopy bird attributes");
            require(!bird.touches(target.getPos().add(1.8,0,0)),"Carrion dive escaped the warning circle");
            release(bird);
            require(target.getHealth()==before-3&&bird.getVelocity().x>0,"Carrion dive damage changed");
            require(!bird.tryAttack(target),"Unmarked melee hit between dives");
        }
        private void pursuit(Vec3d origin){
            var dragon=hunter(5,origin);
            var target=place(net.minecraft.entity.EntityType.RAVAGER.create(w),origin.add(12,-10,0));
            float before=target.getHealth();
            charge(dragon,target,dev.deepwell.wild.Hunter.Move.TURBINID);
            require(dragon.getY()<origin.y-1&&dragon.touches(target.getPos())
                    &&!dragon.touches(target.getPos().add(0,0,4)),"Dragon failed to aim down the shaft");
            release(dragon);
            require(target.getHealth()<before&&dragon.getVelocity().y<0,"Dragon failed to dive");
            var second=place(net.minecraft.entity.EntityType.RAVAGER.create(w),target.getPos());
            charge(dragon,second,dev.deepwell.wild.Hunter.Move.PINCER);
            require(dragon.squaredDistanceTo(second)<=36,"Pincers opened at long range");
            release(dragon);
            require(second.hasStatusEffect(StatusEffects.SLOWNESS),"No close-range pincer hit");
            for(boolean dodge:new boolean[]{false,true}){
                var jaw=hunter(6,origin.add(0,-15,0));
                var above=prey(origin);
                before=above.getHealth();
                charge(jaw,above,dev.deepwell.wild.Hunter.Move.CRIMSONJAW);
                require(jaw.getY()>origin.y-14&&jaw.touches(above.getPos()),"No vertical splitjaw pursuit");
                if(dodge)above.setPosition(above.getPos().add(3,0,0));
                release(jaw);
                require((above.getHealth()==before)==dodge,"Vertical bite did not respect the marked lane");
            }
        }
        private void rain(Vec3d origin){
            var dragon=hunter(5,origin);
            var open=prey(origin.add(4,0,0));
            var behind=prey(origin.add(0,0,-4));
            var under=prey(origin.add(-4,0,0));
            for(var animal:java.util.List.of(open,behind,under))require(w.spawnEntity(animal),"Missing rain control");
            var cover=new java.util.ArrayList<BlockPos>();
            for(int y=0;y<=3;y++)cover.add(dragon.getBlockPos().north(2).up(y));
            cover.add(under.getBlockPos().up(3));
            var old=new java.util.LinkedHashMap<BlockPos,net.minecraft.block.BlockState>();
            try{
                for(var pos:cover){
                    require(w.isAir(pos),"Rain test needs open sky");
                    old.put(pos,w.getBlockState(pos));
                    require(w.setBlockState(pos,Blocks.STONE.getDefaultState()),"Cannot stage shelter");
                }
                dragon.distract(null,40);
                require(dragon.damage(w.getDamageSources().mobAttack(open),8),"Dragon did not take a heavy impact");
                require(!open.hasStatusEffect(StatusEffects.POISON),"No warning before rain");
                for(int i=0;i<11;i++)tick(dragon);
                require(open.hasStatusEffect(StatusEffects.POISON)&&!behind.hasStatusEffect(StatusEffects.POISON)
                        &&!under.hasStatusEffect(StatusEffects.POISON),"Rain ignored a wall or roof");
            }finally{
                old.forEach((pos,state)->w.setBlockState(pos,state));
            }
            for(int i=0;i<10;i++)tick(dragon);
            require(behind.hasStatusEffect(StatusEffects.POISON)&&under.hasStatusEffect(StatusEffects.POISON),
                    "Rain stopped before the second pulse");
        }
        private void collision(Vec3d origin){
            var left=hunter(5,origin);
            var right=hunter(5,origin.add(2.47,0,0));
            var victim=prey(origin.add(0,0,4));
            require(w.spawnEntity(right)&&w.spawnEntity(victim),"Cannot stage scale collision");
            left.setVelocity(.42,0,0);
            left.age=Math.floorMod(-left.getId()-1,3);
            for(int i=0;i<12;i++)tick(left);
            require(victim.hasStatusEffect(StatusEffects.POISON)&&!right.hasStatusEffect(StatusEffects.POISON),
                    "Colliding dragons did not shed poisonous scales safely");
        }
        private void membrane(Vec3d origin){
            var mist=hunter(7,origin);
            var scorched=hunter(7,origin);
            var target=prey(origin.add(7,0,0));
            var hit=w.getDamageSources().mobAttack(target);
            scorched.setOnFireFor(3);
            require(mist.damage(hit,10)&&scorched.damage(hit,10),"Membrane setup");
            scorched.extinguish();
            require(scorched.getMaxHealth()-scorched.getHealth()>2*(mist.getMaxHealth()-mist.getHealth()),
                    "Fire did not break the membrane");
            float before=mist.getHealth();
            charge(mist,target,dev.deepwell.wild.Hunter.Move.MIST);
            release(mist);
            require(target.hasStatusEffect(StatusEffects.SLOWNESS)&&target.hasStatusEffect(StatusEffects.MINING_FATIGUE)
                    &&mist.getHealth()>before,"Mist did not bind and feed");
        }
        private void ward(BlockPos square){
            for(int x:new int[]{-2,2})for(int z:new int[]{-2,2})w.getChunk(square.add(x,0,z));
            require(w.isAir(square),"Not in the village square");
            for(int n:new int[]{5,7}){
                var actor=hunter(n,Vec3d.ofBottomCenter(square));
                require(!actor.kind().fits(w,square),"Wild predator may spawn inside village");
                var victim=prey(actor.getPos().add(4,0,0));
                actor.setTarget(victim);
                for(int i=0;i<42;i++)tick(actor);
                require(actor.getTarget()==null&&!actor.charging(),"Wild predator hunted inside the membrane");
            }
        }
        private void pool(BlockPos from,BlockPos to){
            // Keep the complete fluid checks in loaded chunks even if the
            // observation tank straddles a chunk boundary.
            for(BlockPos p:java.util.List.of(from,to))
                for(int x:new int[]{-2,2})for(int z:new int[]{-2,2})w.getChunk(p.add(x,0,z));
            var fish=hunter(2,Vec3d.ofBottomCenter(from));
            var wet=prey(Vec3d.ofBottomCenter(to));
            var dry=prey(Vec3d.ofBottomCenter(to.up(8)));
            wet.baseTick();dry.baseTick();
            require(wet.isTouchingWater()&&!dry.isTouchingWater(),"Invalid pool controls");
            float life=fish.getHealth();
            int air=fish.getMaxAir();
            for(int t=0;t<air+40;t++)fish.baseTick();
            require(fish.isSubmergedInWater()&&fish.canBreatheInWater()&&fish.getHealth()==life
                    &&fish.getAir()==air,"Lurefin controls at "+from+" in "+w.getBlockState(from)+"/"+w.getBlockState(from.up())
                    +" wet="+fish.isSubmergedInWater()+" canBreathe="+fish.canBreatheInWater()+" contact="+fish.isTouchingWater()
                    +" life="+fish.getHealth()+"/"+life+" air="+fish.getAir()+"/"+air+" feet="+fish.getPos());
            fish.setTarget(dry);tick(fish);
            require(fish.getTarget()==null,"Lurefin kept a dry target");
            charge(fish,wet,dev.deepwell.wild.Hunter.Move.LUREFIN);
            require(fish.touches(wet.getPos()),"Lurefin warning missed swimmer");
            fish.distract(from,6);
            require(!fish.charging()&&fish.getTarget()==null,"Decoy did not cancel the strike");
            for(int t=0;t<6;t++){
                fish.setTarget(wet);
                require(fish.getTarget()==null,"Decoy lock expired early");
                tick(fish);
            }
            float before=wet.getHealth();
            charge(fish,wet,dev.deepwell.wild.Hunter.Move.LUREFIN);
            release(fish);
            var dark=wet.getStatusEffect(StatusEffects.DARKNESS);
            require(wet.getHealth()<before&&dark!=null&&dark.getDuration()==54,
                    "Underwater lunge failed to inflict darkness");
        }
        @Override public void close(){
            for(var actor:actors)actor.discard();
        }
    }
    private void checkSpecies(ServerPlayerEntity player){
        var server=player.getServerWorld().getServer();
        require(server.isOnThread(),"Species test requires the integrated server thread");
        var sky=server.getOverworld();
        var spawn=sky.getSpawnPos();
        var origin=new Vec3d(spawn.getX()+.5,sky.getTopY()-10,spawn.getZ()+.5);
        require(sky.getClosestPlayer(origin.x,origin.y,origin.z,32,false)==null,
                "Keep players out of the temporary flock trial");
        try(var trial=new SpeciesTrial(sky)){
            trial.flock(origin);
        }
        try(var trial=new SpeciesTrial(sky)){trial.pursuit(origin);}
        try(var trial=new SpeciesTrial(sky)){trial.rain(origin);}
        try(var trial=new SpeciesTrial(sky)){trial.collision(origin);}
        try(var trial=new SpeciesTrial(sky)){trial.membrane(origin);}
        var abyss=server.getWorld(Deepwell.ABYSS);
        require(abyss!=null,"Missing Abyss dimension");
        long seed=dev.deepwell.ruins.Surveyor.seed(abyss);
        var land=new Landform(seed);
        // The prediction depends on the field now. Use a live strong pocket
        // in the open shaft at layer IV instead of empty overworld sky.
        int x=land.centreX(0),z=land.centreZ(0);
        Vec3d field=null;
        for(int y=-8;y>-86;y--){
            BlockPos at=new BlockPos(x+3,y,z+3);
            var read=new Survey(abyss,at,0);
            if(read.read(at).strength()<1.68||read.read(at.north()).strength()<1.68)continue;
            boolean open=true;
            for(var pos:BlockPos.iterate(at.add(-9,0,-10),at.add(2,2,6)))if(!abyss.isAir(pos)){open=false;break;}
            if(open){field=new Vec3d(x-3.5,y,z+.5);break;}
        }
        require(field!=null,"No open field for the quill trial");
        try(var trial=new SpeciesTrial(abyss)){
            trial.spines(field,false);
            trial.spines(field,true);
        }
        var site=dev.deepwell.world.Transect.frame(seed,land,Stratum.SEA);
        int side=8;
        var from=site.point(side,-137,-61);
        require(abyss.getClosestPlayer(from.getX()+.5,from.getY(),from.getZ()+.5,14,false)==null,
                "Keep players out of the observation tank");
        try(var trial=new SpeciesTrial(abyss)){
            // Historical lurefin regression only. No natural lurefin spawn or guide photo.
            trial.pool(from,site.point(side,-137,-55));
            var city=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.CITY);
            trial.ward(city.point(0,4,0));
        }
        Deepwell.LOG.info("[PLAYTEST] aerial fauna passed: dive, pincers, wall and roof cover, collision, vertical bite, membrane, village ward");
        Deepwell.LOG.info("[PLAYTEST] fauna passed: spine prediction, poison, dodge, call, dive; legacy lurefin submersion, dry target, decoy and darkness");
    }
