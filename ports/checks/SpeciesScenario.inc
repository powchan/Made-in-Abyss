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
            release(bird);
            require(target.getHealth()<before&&bird.getVelocity().x>0,"Carrion dive did not connect");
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
                    &&fish.getAir()==air,"Lurefin lost air or health underwater");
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
            trial.spines(origin,false);
            trial.spines(origin,true);
            trial.flock(origin);
        }
        var abyss=server.getWorld(Deepwell.ABYSS);
        require(abyss!=null,"Missing Abyss dimension");
        long seed=dev.deepwell.ruins.Surveyor.seed(abyss);
        var site=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.SEA);
        int side=player.squaredDistanceTo(Vec3d.ofCenter(site.point(18,-2,0)))<24*24?-18:18;
        var from=site.point(side,-2,-3);
        require(abyss.getClosestPlayer(from.getX()+.5,from.getY(),from.getZ()+.5,14,false)==null,
                "Keep players out of the observation tank");
        try(var trial=new SpeciesTrial(abyss)){
            trial.pool(from,site.point(side,-2,3));
        }
        Deepwell.LOG.info("[PLAYTEST] fauna passed: spine prediction, poison, dodge, call, dive, submersion, dry target, decoy and darkness");
    }
