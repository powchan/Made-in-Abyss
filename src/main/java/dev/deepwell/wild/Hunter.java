package dev.deepwell.wild;

import dev.deepwell.explore.Catalog;
import dev.deepwell.ExpeditionSounds;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.boss.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/**
 * Actual hit geometry is shared with each warning. Attacks never teleport the animal to the
 * target or damage the world. Endpoints are sampled once at the beginning, not on release.
 */
public final class Hunter extends HostileEntity {
    private static final TrackedData<Byte> POSE=DataTracker.registerData(Hunter.class,TrackedDataHandlerRegistry.BYTE);
    private static final BossBar.Color[] COLORS={BossBar.Color.GREEN,BossBar.Color.YELLOW,BossBar.Color.WHITE,
            BossBar.Color.PINK,BossBar.Color.BLUE,BossBar.Color.YELLOW,BossBar.Color.PURPLE};
    private final ServerBossBar bar;
    final AerialHunt flight;
    private int pause=34,windup,dazed,resist,sequence;
    private int distracted;
    private BlockPos decoy,den;
    // Only wild Orb Piercers have a home. Existing mobs and creative eggs
    // keep their behaviour. This same Nest key is used by hair traps.
    void guardBasin(BlockPos lip){
        den=lip.toImmutable();
        setPositionTarget(den,11);
    }
    boolean withinBasin(Entity prey){
        if(den==null)return true;
        return den.getSquaredDistance(prey.getBlockPos())<=21*21
                && den.getSquaredDistance(getBlockPos())<=24*24;
    }
    private int snaredUntil;
    private java.util.UUID snared;
    /** Only an explorer who disturbs the active hairs can acquire this
     * hunter. Running off the web breaks pursuit, even in mid-windup. */
    boolean inSnare(Entity e) {
        if(!(getWorld() instanceof ServerWorld w)||e.isSneaking())return false;
        if(den==null)den=getBlockPos().toImmutable();
        if(den.getSquaredDistance(e.getBlockPos())>5*5||squaredDistanceTo(e)>6*6)return false;
        if(w.getBlockState(e.getBlockPos()).isOf(Catalog.SILK_LINE)) {
            snared=e.getUuid();snaredUntil=age+52;
        }
        return age<snaredUntil&&e.getUuid().equals(snared);
    }
    private boolean enraged,secondHit;
    private Vec3d origin=Vec3d.ZERO,aim=Vec3d.ZERO;
    private Vec3d quarrySample,lead=Vec3d.ZERO;
    private int sampledId=-1,sampledAge;
    private Move move;
    public Hunter(EntityType<? extends Hunter> type,World w) {
        super(type,w);
        var s=kind();
        flight=s.aerial&&!w.isClient?new AerialHunt(this):null;
        moveControl=s.movement(this,moveControl);
        experiencePoints=s.boss?45+5*s.band.index():4+s.band.index();
        bar=s.boss&&!w.isClient?new ServerBossBar(getDisplayName(),COLORS[s.band.index()],BossBar.Style.NOTCHED_10):null;
    }
    public Species kind() {return Species.of(getType());}
    private int suspended;
    /** Short local pause. Keep the intended attack and any telegraph so the
     * player sees the remaining wind-up once the bell wears off. */
    public boolean suspend() {
        if(suspended>0 || !isAlive())return false;
        suspended=64;
        getNavigation().stop();
        setVelocity(Vec3d.ZERO);
        return true;
    }
    public boolean paused(){return suspended>0;}
    public boolean charging() {return dataTracker.get(POSE)==1;}
    /** Pose 2 hides the animal only between attacks inside the inversion.
     * The full wind-up is visible and keeps its original collision geometry. */
    @Override public boolean isInvisible(){return super.isInvisible() || dataTracker.get(POSE)==2;}
    void shroud(ServerWorld w){
        if(windup>0||dazed>0||distracted>0||!kind().skill.equals("abductor"))return;
        boolean hidden=dev.deepwell.field.Inversion.zone(w,getBlockPos())==2&&!isOnFire()&&!isGlowing();
        if(hidden!=(dataTracker.get(POSE)==2))dataTracker.set(POSE,(byte)(hidden?2:0));
        if(hidden&&age%16==0)
            w.spawnParticles(ParticleTypes.ASH,getX(),getY()+.4,getZ(),5,.63,.28,.6,.03);
    }
    public boolean staggered() {return dataTracker.get(POSE)<0;}
    public void distract(BlockPos pos,int ticks){
        if(kind().boss)return;
        windup=0;secondHit=false;distracted=ticks;decoy=pos==null?null:pos.toImmutable();
        removeStatusEffect(StatusEffects.INVISIBILITY);
        dataTracker.set(POSE,(byte)0);
        setTarget(null);getNavigation().stop();
        if(pos!=null)getNavigation().startMovingTo(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,1d);
    }
    /** A masked trail discourages pursuit at a distance. This is deliberately
     * separate from damage checks. Crossing a strike, approaching the animal
     * or provoking it still has consequences. */
    boolean ignores(LivingEntity prey){
        if(!(prey instanceof PlayerEntity p)||!p.hasStatusEffect(Catalog.MASKED)||
                prey==getAttacker()||squaredDistanceTo(p)<=36||!dev.deepwell.Deepwell.inside(getWorld()))return false;
        return kind().skill.equals("orbpiercer")||kind().skill.equals("turbinid");
    }
    @Override public void setTarget(LivingEntity target){
        if(target==null||distracted==0&&Shallows.allows(this,target)&&!ignores(target))super.setTarget(target);
    }
    public boolean enraged() {return getHealth()<=.5f*getMaxHealth();}
    @Override public boolean handleFallDamage(float f,float m,DamageSource s) {return !kind().flier&&super.handleFallDamage(f,m,s);}
    @Override public boolean canSpawn(WorldView w) {return kind().swimmer?w.doesNotIntersectEntities(this):super.canSpawn(w);}
    @Override public void travel(Vec3d v) {
        if(paused()){setVelocity(Vec3d.ZERO);return;}
        if(flight!=null&&canMoveVoluntarily()&&getWorld() instanceof ServerWorld w){
            flight.travel(w);
        }else if(kind().swimmer&&isTouchingWater()&&canMoveVoluntarily()){
            updateVelocity(getMovementSpeed(),v);move(MovementType.SELF,getVelocity());setVelocity(getVelocity().multiply(.9));
        }else super.travel(v);
    }
    @Override public int getLimitPerChunk() {return 2;}
    @Override protected EntityNavigation createNavigation(World w) {return Species.navigation(this,w);}
    @Override protected void initDataTracker() {super.initDataTracker();dataTracker.startTracking(POSE,(byte)0);}
    @Override public void onStartedTrackingBy(ServerPlayerEntity p){super.onStartedTrackingBy(p);if(bar!=null)bar.addPlayer(p);}
    @Override public void onStoppedTrackingBy(ServerPlayerEntity p){super.onStoppedTrackingBy(p);if(bar!=null)bar.removePlayer(p);}
    @Override protected void initGoals() {
        var s=kind();
        if(s.aerial){
            // These predators use three-dimensional sight and a finite home
            // range, with no extra untelegraphed vanilla melee attack.
            targetSelector.add(1,new RevengeGoal(this));
            return;
        }
        if(!s.skill.equals("gokouge"))s.wander(this,goalSelector);
        goalSelector.add(2,new MeleeAttackGoal(this,1.03,false));
        targetSelector.add(1,new RevengeGoal(this));
        if(s.skill.equals("toll"))
            targetSelector.add(2,new ActiveTargetGoal<>(this,PlayerEntity.class,true,t->Shallows.allows(this,t)&&t.isHolding(Items.GOLD_INGOT)));
        targetSelector.add(3,new ActiveTargetGoal<>(this,PlayerEntity.class,true,t->
            Shallows.allows(this,t)&&!ignores(t)&&(!s.swimmer||t.isTouchingWater())&&(s.boss||!t.isSneaking()||squaredDistanceTo(t)<
                (dev.deepwell.depth.Gear.worn(t)==dev.deepwell.world.Stratum.FOREST?9:s.skill.equals("carrion")?16:49))));
        // Only hunt unbonded wildlife. A named or fed animal is never selected by this goal.
        if(s.skill.equals("ambush")||s.skill.equals("dive")||s.skill.equals("harpoon")||s.skill.equals("rend"))
            targetSelector.add(4,new ActiveTargetGoal<>(this,Resident.class,70,true,false,t->
                    t instanceof Resident r&&!r.isPersistent()&&!r.hasCustomName()&&r.kind().data.damage()==0&&squaredDistanceTo(r)<64));
    }
    // A bird's marked dive is its entire attack. MeleeAttackGoal can still
    // steer it, but must not add a second bite between warnings.
    @Override public boolean tryAttack(Entity t){
        return dazed==0&&windup==0&&!kind().current()&&Shallows.allows(this,t)&&super.tryAttack(t);
    }
    @Override public boolean damage(DamageSource src,float amount) {
        if(src.getAttacker() instanceof LivingEntity a&&a!=this){
            if(charging()&&move==Move.MIRROR&&src.getSource()==a&&a instanceof PlayerEntity
                    &&!src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS)) {
                if(!getWorld().isClient)a.damage(getDamageSources().thorns(this),3);
                amount*=.38f;
            } else if(charging()&&move==Move.CURL)amount*=.18f;
            else if(staggered())amount*=1.35f;
        }
        if(flight!=null&&src.getAttacker()!=null)amount=flight.absorb(amount);
        boolean hit=super.damage(src,amount);
        if(hit&&flight!=null&&src.getAttacker()!=null&&getWorld() instanceof ServerWorld w
                &&!src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS))flight.impact(w,amount);
        return hit;
    }
    @Override protected SoundEvent getAmbientSound() {
        if(kind().boss)return SoundEvents.ENTITY_WARDEN_AMBIENT;
        if(kind().flier)return SoundEvents.ENTITY_PHANTOM_AMBIENT;
        return kind().swimmer?SoundEvents.ENTITY_GUARDIAN_AMBIENT:SoundEvents.ENTITY_FOX_AGGRO;
    }
    @Override protected SoundEvent getHurtSound(DamageSource d){return SoundEvents.ENTITY_SPIDER_HURT;}
    @Override protected SoundEvent getDeathSound(){return kind().boss?SoundEvents.ENTITY_RAVAGER_DEATH:SoundEvents.ENTITY_SPIDER_DEATH;}
    public boolean interrupt(boolean white) {
        if(windup==0||resist>0||dazed>0)return false;
        windup=0;secondHit=false;dazed=white?61:37;pause=dazed+25;resist=120;
        dataTracker.set(POSE,(byte)-1);
        getNavigation().stop();
        removeStatusEffect(StatusEffects.INVISIBILITY);
        playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK,1.2f,.75f);
        if(getWorld() instanceof ServerWorld w)w.spawnParticles(ParticleTypes.CRIT,getX(),getEyeY(),getZ(),16,.5,.5,.5,.03);
        return true;
    }

    public enum Shape { RING, CIRCLE, CONE, LINE, SELF }
    public enum Move {
        CHARGE(Shape.LINE,10,20), DIVE(Shape.CIRCLE,15,19), LEECH(Shape.LINE,8,18), CURL(Shape.RING,4,34),
        MIMIC(Shape.CIRCLE,16,28), SNARE(Shape.CIRCLE,15,22), CLEAVE(Shape.CONE,5,18), AMBUSH(Shape.CIRCLE,11,20),
        GUST(Shape.CONE,10,25), HAMMER(Shape.CIRCLE,8,28), SPIT(Shape.LINE,14,17), TETHER(Shape.LINE,14,23),
        VENOM(Shape.CIRCLE,13,27), PIN(Shape.CIRCLE,11,23), POLLEN(Shape.RING,6,24), SIPHON(Shape.SELF,15,32),
        HARPOON(Shape.LINE,13,19), ICE(Shape.LINE,17,24), INK(Shape.CIRCLE,10,19), SURF(Shape.RING,8,25),
        TOLL(Shape.CONE,6,22), MIRROR(Shape.RING,6,36), TAX(Shape.LINE,12,19), REND(Shape.CIRCLE,10,18),
        MARK(Shape.LINE,17,27), LIFT(Shape.CIRCLE,12,25), COLLAPSE(Shape.CIRCLE,14,32), SILENCE(Shape.RING,9,24),
        CHIMES(Shape.RING,9,30), CHOIR(Shape.RING,12,32), CYCLONE(Shape.RING,12,34), BLOOMSTORM(Shape.SELF,20,44),
        UNDERTOW(Shape.CONE,13,32), BALANCE(Shape.CONE,9,29), ORBIT(Shape.RING,11,36),
        CARRION(Shape.CIRCLE,12,34), ORBPIERCER(Shape.CIRCLE,17,22), LUREFIN(Shape.LINE,11,24),
        TURBINID(Shape.LINE,17,23), PINCER(Shape.CONE,6,17),
        CRIMSONJAW(Shape.LINE,14,19), MIST(Shape.CIRCLE,12,29),
        GOKOUGE(Shape.CONE,5,28), OTTOBASU(Shape.LINE,9,33),
        MADOKAJACK(Shape.LINE,17,23), KUONGATARI(Shape.CIRCLE,6,25),
        KASSYOGASHIRA(Shape.CIRCLE,13,31), ABDUCTOR(Shape.CIRCLE,22,44);
        final Shape shape;
        final int reach,delay;
        Move(Shape shape,int reach,int delay){this.shape=shape;this.reach=reach;this.delay=delay;}
    }
    public static Move pattern(Species s,int step,boolean fury){
        if(s.skill.equals("turbinid"))return step%2==0?Move.TURBINID:Move.PINCER;
        if(!s.boss)return Move.valueOf(s.skill.toUpperCase(java.util.Locale.ROOT));
        return switch(s.band.layer){
            case RIM -> switch(step%3){case 1->Move.CHARGE;case 2->fury?Move.HAMMER:Move.CLEAVE;default->Move.CHIMES;};
            case FOREST -> switch(step%3){case 1->Move.DIVE;case 2->fury?Move.SNARE:Move.MIMIC;default->Move.CHOIR;};
            case FAULT -> switch(step%3){case 1->Move.GUST;case 2->fury?Move.COLLAPSE:Move.DIVE;default->Move.CYCLONE;};
            case GOBLETS -> switch(step%4){case 0->Move.POLLEN;case 1->Move.VENOM;case 2->fury?Move.PIN:Move.CLEAVE;default->Move.BLOOMSTORM;};
            case SEA -> switch(step%3){case 1->Move.ICE;case 2->fury?Move.COLLAPSE:Move.SURF;default->Move.UNDERTOW;};
            case CITY -> switch(step%3){case 1->Move.MIRROR;case 2->fury?Move.REND:Move.TOLL;default->Move.BALANCE;};
            case VORTEX -> switch(step%4){case 1->Move.CYCLONE;case 2->Move.COLLAPSE;case 3->fury?Move.LIFT:Move.SILENCE;default->Move.ORBIT;};
        };
    }
    public Move currentMove(){return move;}
    @Override protected void mobTick() {
        if(suspended>0){
            getNavigation().stop();
            if(suspended%8==0 && getWorld() instanceof ServerWorld w)
                w.spawnParticles(ParticleTypes.END_ROD,getX(),getEyeY(),getZ(),3,.55,.32,.55,0);
            setVelocity(Vec3d.ZERO);
            suspended--;return;
        }
        super.mobTick();
        if(!(getWorld() instanceof ServerWorld w))return;
        if(bar!=null){
            bar.setPercent(MathHelper.clamp(getHealth()/getMaxHealth(),0,1));
            if(enraged()&&!enraged) {
                enraged=true;pause=Math.min(pause,8);
                for(var p:bar.getPlayers())p.sendMessage(Text.translatable("deepwell.wild.boss",getDisplayName()),true);
                playSound(SoundEvents.ENTITY_RAVAGER_ROAR,1,.7f);
            }
        }
        if(kind().skill.equals("gokouge")){
            if(den==null)den=getBlockPos().toImmutable();
            if(getTarget()==null && den.getSquaredDistance(getBlockPos())>4 && (age+getId())%40==0 && w.isChunkLoaded(den))
                getNavigation().startMovingTo(den.getX()+.5,den.getY(),den.getZ()+.5,.9);
        }
        if(den!=null && kind().skill.equals("orbpiercer") && getTarget()==null &&
                distracted==0 && dazed==0 && (age+getId())%60==0 && den.getSquaredDistance(getBlockPos())>6*6
                && den.getSquaredDistance(getBlockPos())<=30*30 && w.isChunkLoaded(den)){
            getNavigation().startMovingTo(den.getX()+.5,den.getY(),den.getZ()+.5,.87);
        }
        if(resist>0)resist--;
        if(pause>0)pause--;
        if(getTarget()!=null&&(!Shallows.allows(this,getTarget())||windup==0&&!secondHit&&ignores(getTarget()))){
            setTarget(null);
            getNavigation().stop();
            windup=0;secondHit=false;
            if(dazed==0)dataTracker.set(POSE,(byte)0);
        }
        if((age+getId())%5==0)shroud(w);
        if(flight!=null)flight.update(w,distracted>0||dazed>0||windup>0,
                kind().skill.equals("turbinid")&&sequence%2==1);
        if(distracted>0) {
            if(decoy!=null&&distracted%30==0&&w.isChunkLoaded(decoy))
                getNavigation().startMovingTo(decoy.getX()+.5,decoy.getY()+1,decoy.getZ()+.5,1d);
            if(--distracted==0)decoy=null;
            return;
        }
        if(dazed>0){
            getNavigation().stop();
            if(--dazed==0)dataTracker.set(POSE,(byte)0);
            return;
        }
        if(windup>0) {
            getNavigation().stop();
            if(windup%5==0)warn(w,false);
            if(move==Move.CHIMES&&(windup==20||windup==10))playSound(SoundEvents.BLOCK_BELL_USE,1.2f,.8f);
            if(--windup==0) {
                release(w);
                dataTracker.set(POSE,(byte)0);
                pause=kind().boss?(enraged?34:54):68;
                if(move==Move.TURBINID)pause=27;
                if(move==Move.PINCER||move==Move.CRIMSONJAW)pause=Shallows.rimJaw(this)?120:46;
                if(move==Move.CARRION||move==Move.OTTOBASU||move==Move.GOKOUGE)pause=96;
                if(move==Move.ABDUCTOR)pause=160;
                if(move==Move.REND&&!secondHit){pause=4;secondHit=true;}
                else secondHit=false;
            }
            return;
        }
        var target=getTarget();
        if(kind().skill.equals("orbpiercer"))trackQuarry(target);
        if(kind().skill.equals("carrion")&&target==null&&(age+getId())%220==0){
            boolean heard=false;
            for(var p:w.getPlayers())if(!p.isCreative()&&!p.isSpectator()&&squaredDistanceTo(p)<32*32
                    &&p.getBlockY()<dev.deepwell.world.Stratum.RIM.bottom()){
                p.sendMessage(Text.translatable("deepwell.wild.carrion"),true);
                heard=true;
            }
            if(heard)playSound(SoundEvents.ENTITY_PLAYER_HURT,1.8f,1.14f);
        }
        if(kind().skill.equals("lurefin")&&isTouchingWater()){
            if(target!=null&&!target.isTouchingWater()){setTarget(null);return;}
            if((age+getId())%24==0&&w.getClosestPlayer(this,24)!=null)
                w.spawnParticles(ParticleTypes.END_ROD,getX(),getEyeY()+.22,getZ(),2,.08,.06,.08,.004);
        }
        if(target==null&&kind().skill.equals("mimic")&&(age+getId())%213==0&&w.getClosestPlayer(this,32)!=null){
            w.playSound(null,getBlockPos(),SoundEvents.GOAT_HORN_SOUNDS.get(2).value(),SoundCategory.HOSTILE,1.7f,1.46f);
            w.playSound(null,getBlockPos(),SoundEvents.ENTITY_CAT_HISS,SoundCategory.HOSTILE,.48f,1.3f);
        }
        if(pause>0||target==null||!target.isAlive()||
                !(flight==null?canSee(target):flight.canReach(w,target)))return;
        Move next=secondHit?Move.REND:pattern(kind(),sequence,enraged);
        if(squaredDistanceTo(target)>next.reach*next.reach){
            if(!kind().boss||squaredDistanceTo(target)>18*18)return;
            next=switch(kind().band.layer) {
                case RIM,CITY->Move.CHARGE;case FOREST->Move.MIMIC;case FAULT->Move.TETHER;
                case GOBLETS->Move.VENOM;case SEA->Move.ICE;case VORTEX->Move.LIFT;
            };
        }
        if(!secondHit)sequence=(sequence+1)%1200;
        begin(w,next,target);
    }
    /** Server players can report near-zero velocity even while moving. Sample
     * actual positions, limit the lead and freeze the ring for the windup. */
    private void trackQuarry(LivingEntity target) {
        if(target==null){
            sampledId=-1;quarrySample=null;lead=Vec3d.ZERO;
            return;
        }
        int elapsed=age-sampledAge;
        if(sampledId!=target.getId()||quarrySample==null||elapsed>12) {
            sampledId=target.getId();quarrySample=target.getPos();sampledAge=age;lead=Vec3d.ZERO;
        } else if(elapsed>=4) {
            Vec3d pos=target.getPos();
            Vec3d shift=pos.subtract(quarrySample).multiply(1,0,1);
            lead=shift.multiply(Math.min(16.0/elapsed,4.0/Math.max(.01,shift.length())));
            quarrySample=pos;sampledAge=age;
        }
    }
    private void begin(ServerWorld w,Move next,LivingEntity target) {
        move=next;origin=getPos();aim=target.getPos();
        if(move==Move.ORBPIERCER&&lead.lengthSquared()>.0001) {
            BlockPos at=target.getBlockPos();
            double field=new dev.deepwell.field.Survey(w,at,0).read(at).strength();
            aim=aim.add(lead.multiply(dev.deepwell.field.FieldModel.anticipation(field)));
        }
        windup=secondHit?12:next.delay+(kind().boss?4:0);
        if(Shallows.rimJaw(this))windup=36;
        dataTracker.set(POSE,(byte)1);
        getNavigation().stop();
        getLookControl().lookAt(target);
        if(move==Move.ABDUCTOR){
            if(target instanceof ServerPlayerEntity p)dev.deepwell.explore.FieldBlock.say(p,"whirl");
            playSound(ExpeditionSounds.BELLOW,1.8f,.87f);
        }else if(move==Move.OTTOBASU)playSound(SoundEvents.ENTITY_PLAYER_SPLASH,1,.75f);
        else if(move==Move.KASSYOGASHIRA)playSound(SoundEvents.ENTITY_SPIDER_HURT,1,.54f);
        else if(move==Move.MADOKAJACK)playSound(ExpeditionSounds.TALONS,1.24f,.92f);
        else if(move==Move.ORBPIERCER)playSound(ExpeditionSounds.QUILLS,1.23f,1.0f);
        else if(move==Move.TURBINID||move==Move.PINCER)
            playSound(ExpeditionSounds.SHELL,1.19f,move==Move.PINCER?1.28f:1.0f);
        else if(move==Move.GOKOUGE)playSound(SoundEvents.BLOCK_WOOL_BREAK,.9f,.85f);
        else if(move==Move.KUONGATARI)playSound(SoundEvents.ENTITY_BEE_HURT,.6f,1.6f);
        else if(move==Move.CARRION){
            playSound(SoundEvents.ENTITY_PLAYER_HURT,1.5f,1.14f);
            for(var ally:w.getEntitiesByType(kind().type,getBoundingBox().expand(10),Entity::isAlive)){
                if(!(ally instanceof Hunter bird)||bird==this||bird.getTarget()!=null||!bird.canSee(target))continue;
                bird.setTarget(target);
                if(bird.getTarget()==target){
                    bird.pause=Math.max(90,bird.pause);
                    break;
                }
            }
        }else if(move==Move.MIMIC) {
            w.playSound(null,getBlockPos(),SoundEvents.GOAT_HORN_SOUNDS.get(2).value(),SoundCategory.HOSTILE,.54f,1.44f);
            if(target instanceof PlayerEntity p)p.sendMessage(Text.translatable("deepwell.wild.echo"),true);
        }else playSound(move==Move.BLOOMSTORM?SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME:SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE,.77f,1.27f);
        if(move==Move.AMBUSH)addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY,windup));
        warn(w,false);
    }

    private double radius(){return (move==Move.KUONGATARI?1.2:move==Move.ABDUCTOR?3.25:move==Move.CARRION?1.5:move==Move.COLLAPSE?3.25:move==Move.HAMMER||move==Move.MIST?2.75:2.15)+(kind().boss?.6:0);}
    private double reach(){return Math.max(move.reach,move.shape==Shape.LINE?aim.distanceTo(origin)+.1:0);}
    private Vec3d forward(){
        Vec3d f=aim.subtract(origin).multiply(1,0,1);
        return f.lengthSquared()<.01?new Vec3d(0,0,1):f.normalize();
    }
    public boolean touches(Vec3d p) {
        if(move==Move.TURBINID||move==Move.CRIMSONJAW||move==Move.MADOKAJACK||move==Move.PINCER){
            Vec3d ray=aim.subtract(origin),offset=p.subtract(origin);
            double projection=offset.dotProduct(ray.normalize());
            if(move==Move.PINCER)return offset.lengthSquared()<=36&&projection>=offset.length()*.70;
            double width=move==Move.TURBINID?1.55:1.08;
            return projection>=-.25&&projection<=ray.length()+.25
                    &&offset.lengthSquared()-projection*projection<=width*width;
        }
        if(move==null||Math.abs(p.y-aim.y)>3.8&&Math.abs(p.y-origin.y)>4.5)return false;
        Vec3d to=p.subtract(origin);
        double dot=to.dotProduct(forward());
        return switch(move.shape) {
            case SELF -> false;
            case RING -> to.horizontalLengthSquared()<=reach()*reach()&&Math.abs(to.y)<4.5;
            case CIRCLE -> p.subtract(aim).horizontalLengthSquared()<=radius()*radius()&&Math.abs(p.y-aim.y)<3;
            case CONE -> dot>=to.horizontalLength()*.56&&to.horizontalLength()<=reach()&&Math.abs(to.y)<4.5;
            case LINE -> dot>=-.35&&dot<=reach()&&to.horizontalLengthSquared()-dot*dot<=(kind().boss?2.25:1.21)
                         &&Math.abs(to.y-(aim.y-origin.y)*MathHelper.clamp(dot/Math.max(.1,aim.subtract(origin).horizontalLength()),0,1))<2.8;
        };
    }
    private void warn(ServerWorld w,boolean hit) {
        ParticleEffect particle=hit?ParticleTypes.CLOUD:switch(move) {
            case SIPHON,BLOOMSTORM->ParticleTypes.HAPPY_VILLAGER;
            case VENOM,POLLEN,PIN,KASSYOGASHIRA,KUONGATARI->ParticleTypes.SPORE_BLOSSOM_AIR;
            case ICE,INK,SURF,UNDERTOW,LUREFIN->ParticleTypes.SNOWFLAKE;
            case CARRION->ParticleTypes.CLOUD;
            case CHARGE,CHIMES,MIRROR,CLEAVE,BALANCE,TOLL,TURBINID,CRIMSONJAW->ParticleTypes.FLAME;
            case GUST,SNARE,CYCLONE,TETHER,MIST->ParticleTypes.END_ROD;
            case PINCER,MADOKAJACK,GOKOUGE->ParticleTypes.CRIT;
            case OTTOBASU->ParticleTypes.BUBBLE;
            case ABDUCTOR->ParticleTypes.CRIMSON_SPORE;
            default->ParticleTypes.WITCH;
        };
        Vec3d f=forward(),side=new Vec3d(-f.z,0,f.x);
        if(move==Move.TURBINID||move==Move.CRIMSONJAW||move==Move.MADOKAJACK||move==Move.PINCER){
            Vec3d ray=aim.subtract(origin);
            for(int i=0;i<=8;i++)for(int edge:new int[]{-1,1}){
                double t=i/8.0;
                Vec3d offset;
                if(move==Move.PINCER)offset=ray.normalize().multiply(4.2*t).add(side.multiply(edge*4.2*t));
                else offset=ray.multiply(t).add(side.multiply(edge*(move==Move.TURBINID?1.55:1.08)));
                Vec3d p=origin.add(offset);
                w.spawnParticles(particle,p.x,p.y+.45,p.z,1,.02,.04,.02,0);
            }
            return;
        }
        if(move==Move.KASSYOGASHIRA){
            for(int i=-3;i<=3;i++){
                var tip=origin.add(f.multiply(.55)).add(side.multiply(.42*i)).add(0,2.1-.18*Math.abs(i),0);
                w.spawnParticles(ParticleTypes.CRIT,tip.x,tip.y,tip.z,1,0,0,0,0);
            }
        }
        int steps=kind().boss?28:move==Move.KUONGATARI?8:18;
        for(int i=0;i<steps;i++){
            double t=(double)i/steps;
            double a=t*Math.PI*2;
            Vec3d p=switch(move.shape) {
                case SELF -> origin.add(Math.cos(a)*1.2,.25+(i%3)*.4,Math.sin(a)*1.2);
                case RING -> origin.add(reach()*Math.cos(a),.14,reach()*Math.sin(a));
                case CIRCLE -> aim.add(radius()*Math.cos(a),.14,radius()*Math.sin(a));
                case CONE -> {
                    double angle=(t-.5)*1.95;
                    double r=i%4==0?.45*reach():reach();
                    yield origin.add(f.multiply(Math.cos(angle)*r)).add(side.multiply(Math.sin(angle)*r)).add(0,.24,0);
                }
                case LINE -> origin.add(f.multiply(reach()*t)).add(side.multiply((i%2==0?1:-1)*(kind().boss?1.5:1.1)))
                        .add(0,.3+(aim.y-origin.y)*Math.min(1,reach()*t/Math.max(.1,aim.subtract(origin).horizontalLength())),0);
            };
            w.spawnParticles(particle,p.x,p.y,p.z,1,.02,.06,.02,0);
        }
    }
    private static void give(LivingEntity victim,StatusEffect effect,int ticks,int level) {
        if(effect==StatusEffects.POISON)ticks=dev.deepwell.depth.Gear.venomTicks(victim,ticks);
        victim.addStatusEffect(new StatusEffectInstance(effect,ticks,level));
    }
    private void impulse(LivingEntity victim,double speed,double up) {
        Vec3d v=victim.getPos().subtract(origin).multiply(1,0,1).normalize().multiply(speed);
        victim.addVelocity(v.x,up,v.z);
        victim.velocityModified=true;
    }
    private void release(ServerWorld w) {
        warn(w,true);
        if(flight!=null&&(move==Move.TURBINID||move==Move.CRIMSONJAW||move==Move.MADOKAJACK)&&!Shallows.rimJaw(this))flight.launch(aim);
        if(move==Move.BLOOMSTORM) {heal(enraged?15:10);return;}
        if(move==Move.SIPHON) {
            for(var ally:w.getEntitiesByClass(Hunter.class,getBoundingBox().expand(7),e->e!=this&&!e.kind().boss&&e.getHealth()>4&&canSee(e))) {
                if(getHealth()>=getMaxHealth())break;
                ally.setHealth(ally.getHealth()-3);heal(3);
            }
            return;
        }
        if(move==Move.REND||move==Move.DIVE||move==Move.CHARGE||move==Move.AMBUSH||move==Move.TAX||
                move==Move.HARPOON||move==Move.CARRION||move==Move.LUREFIN||move==Move.OTTOBASU) {
            var v=aim.subtract(getPos()).normalize().multiply(move==Move.CHARGE?1.65:1.13);
            setVelocity(v.x,kind().flier||kind().swimmer?v.y:.32,v.z);
            velocityModified=true;
        }
        if(move==Move.MADOKAJACK||move==Move.CARRION)playSound(ExpeditionSounds.WINGS,.95f,move==Move.CARRION?1.3f:.85f);
        else if(kind().current())playSound(kind().flier?SoundEvents.ENTITY_PHANTOM_FLAP:
                kind().swimmer?SoundEvents.ENTITY_PLAYER_SPLASH:SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,.55f,.83f);
        else playSound(SoundEvents.ENTITY_GENERIC_EXPLODE,.55f,1.32f);
        for(PlayerEntity player:w.getPlayers())if(!player.isCreative()&&!player.isSpectator())strike(w,player);
        if(getTarget()!=null&&!(getTarget() instanceof PlayerEntity))strike(w,getTarget());
    }
    private void strike(ServerWorld w,LivingEntity victim) {
        if(!victim.isAlive()||victim.getWorld()!=w||!touches(victim.getPos())||!Shallows.allows(this,victim))return;
        if(!(flight==null?canSee(victim):flight.canReach(w,victim)))return;
        if((move==Move.LUREFIN||move==Move.OTTOBASU)&&!victim.isTouchingWater())return;
        if(move==Move.ABDUCTOR&&dev.deepwell.field.ExpeditionWeather.covered(w,victim.getBlockPos()))return;
        if(victim.isSneaking()&&(move==Move.GUST||move==Move.CYCLONE||move==Move.CHOIR))return;
        if(!victim.isOnGround()&&(move==Move.HAMMER||move==Move.CHIMES||move==Move.SURF&&!victim.isTouchingWater()))return;
        float amount=kind().data.damage()+(enraged?2:0);
        if(Shallows.rimJaw(this))amount=2;
        if(move==Move.MIMIC||move==Move.SNARE||move==Move.LIFT||move==Move.MARK)amount*=.5f;
        if(!victim.damage(getDamageSources().mobAttack(this),amount))return;
        switch(move){
            case CHARGE,CURL,CLEAVE,CHIMES -> impulse(victim,.65,.28);
            case LEECH -> heal(4);
            case MIMIC,INK -> give(victim,StatusEffects.BLINDNESS,44,0);
            case SNARE -> give(victim,StatusEffects.SLOWNESS,74,2);
            case GUST,ORBIT -> impulse(victim,1.05,.24);
            case HAMMER,COLLAPSE -> {give(victim,StatusEffects.SLOWNESS,40,1);impulse(victim,.13,.48);}
            case SPIT -> give(victim,StatusEffects.MINING_FATIGUE,120,1);
            case TETHER,HARPOON,CYCLONE,UNDERTOW -> impulse(victim,-.95,.22);
            case VENOM -> give(victim,StatusEffects.POISON,100,0);
            case ORBPIERCER -> give(victim,StatusEffects.POISON,140,1);
            case GOKOUGE -> give(victim,StatusEffects.SLOWNESS,28,0);
            case OTTOBASU -> impulse(victim,.24,.1);
            case MADOKAJACK -> give(victim,StatusEffects.WEAKNESS,50,0);
            case KUONGATARI -> give(victim,StatusEffects.POISON,46,0);
            case KASSYOGASHIRA -> {
                give(victim,StatusEffects.POISON,138,1);
                give(victim,StatusEffects.SLOWNESS,56,1);
            }
            case ABDUCTOR -> {
                // The grab stays horizontal. A scripted lift in VII would
                // consume an ascent or kill a victim before they could react.
                give(victim,StatusEffects.SLOWNESS,30,1);
                impulse(victim,-.7,0);
            }
            case LUREFIN -> give(victim,StatusEffects.DARKNESS,54,0);
            case TURBINID -> impulse(victim,.73,.15);
            case CRIMSONJAW -> {if(!Shallows.rimJaw(this))impulse(victim,.45,.11);}
            case PINCER -> give(victim,StatusEffects.SLOWNESS,34,3);
            case MIST -> {
                give(victim,StatusEffects.SLOWNESS,56,4);
                give(victim,StatusEffects.MINING_FATIGUE,56,1);
                impulse(victim,-.42,.08);heal(3);
            }
            case PIN -> give(victim,StatusEffects.SLOWNESS,32,5);
            case POLLEN -> {give(victim,StatusEffects.NAUSEA,140,0);give(victim,StatusEffects.WEAKNESS,100,0);}
            case ICE -> {victim.setFrozenTicks(220);give(victim,StatusEffects.SLOWNESS,80,1);}
            case SURF -> impulse(victim,.82,.46);
            case TOLL -> give(victim,StatusEffects.WEAKNESS,120,1);
            case TAX -> give(victim,StatusEffects.HUNGER,100,2);
            case MARK -> {
                give(victim,StatusEffects.GLOWING,160,0);
                for(var hunter:w.getEntitiesByClass(Hunter.class,getBoundingBox().expand(15),
                        h->!h.kind().boss&&h!=this&&h.getTarget()==null&&h.canSee(victim)))hunter.setTarget(victim);
            }
            case LIFT -> give(victim,StatusEffects.LEVITATION,28,1);
            case SILENCE -> {give(victim,Catalog.NUMB,72,0);if(victim instanceof PlayerEntity p)p.sendMessage(Text.translatable("deepwell.wild.mute"),true);}
            case CHOIR -> give(victim,StatusEffects.DARKNESS,65,0);
            case BALANCE -> {give(victim,StatusEffects.WEAKNESS,70,0);give(this,StatusEffects.RESISTANCE,60,0);}
            default -> {}
        }
    }
    @Override public void writeCustomDataToNbt(NbtCompound tag) {
        super.writeCustomDataToNbt(tag);
        tag.putInt("DepthsPhase",sequence);tag.putInt("DepthsResist",resist);tag.putInt("DepthsPause",pause);
        tag.putBoolean("DepthsFury",enraged);
        if(den!=null)tag.putLong("Nest",den.asLong());
        if(flight!=null)flight.write(tag);
    }
    @Override public void readCustomDataFromNbt(NbtCompound tag) {
        super.readCustomDataFromNbt(tag);
        sequence=Math.floorMod(tag.getInt("DepthsPhase"),1200);resist=MathHelper.clamp(tag.getInt("DepthsResist"),0,120);
        pause=MathHelper.clamp(tag.getInt("DepthsPause"),20,120);enraged=tag.getBoolean("DepthsFury");
        windup=0;dazed=0;secondHit=false;dataTracker.set(POSE,(byte)0);
        if(tag.contains("Nest",net.minecraft.nbt.NbtElement.LONG_TYPE))den=BlockPos.fromLong(tag.getLong("Nest"));
        if(den!=null&&kind().skill.equals("orbpiercer"))guardBasin(den);
        if(flight!=null)flight.read(tag);
        if(bar!=null)bar.setName(getDisplayName());
    }
}
