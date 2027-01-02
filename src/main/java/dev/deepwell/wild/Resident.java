package dev.deepwell.wild;

import dev.deepwell.Content;
import dev.deepwell.depth.Garden;
import dev.deepwell.explore.Catalog;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.Ingredient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public class Resident extends PathAwareEntity {
    private static final TrackedData<Boolean> SPECIAL=DataTracker.registerData(Resident.class,TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> SHAPE=DataTracker.registerData(Resident.class,TrackedDataHandlerRegistry.INTEGER);
    private java.util.UUID former;
    PressureBout bout;
    Footwork lesson;
    private long ready;
    private Swoop swoop;
    Angling angling;
    public boolean atLine(net.minecraft.entity.projectile.FishingBobberEntity bobber){
        return angling!=null&&angling.atHook(bobber);
    }
    BeakFlight beak;
    void breakUntil(long due){ready=due;}
    final boolean sated(ServerWorld w){return ready>w.getTime();}
    @Override protected void initDataTracker() {
        super.initDataTracker();dataTracker.startTracking(SPECIAL,false);
        dataTracker.startTracking(SHAPE,0);
    }
    public int shape(){return dataTracker.get(SHAPE)&15;}
    public int appearance(){return dataTracker.get(SHAPE);}
    void attire(ItemStack hat,ItemStack token){
        // Send a few material and silhouette bits, never another copy of the
        // items. All real possessions stay in the server's village book.
        int crown=hat.isEmpty()?0:hat.isOf(Items.LEATHER_HELMET)?1:
                hat.isOf(Items.IRON_HELMET)||hat.isOf(Items.CHAINMAIL_HELMET)?2:
                hat.isOf(Items.GOLDEN_HELMET)?3:hat.isOf(Items.DIAMOND_HELMET)?4:
                hat.isOf(Items.NETHERITE_HELMET)?5:6;
        int crest=token.isEmpty()?0:token.isOf(Catalog.WHISTLES.get(4))?1:
                token.isOf(Catalog.relic(dev.deepwell.explore.Relic.STAR_COMPASS))?2:
                token.isOf(Catalog.relic(dev.deepwell.explore.Relic.SUN_SPHERE))?3:
                token.isOf(Catalog.RECORDER)?4:5;
        dataTracker.set(SHAPE,shape()|(crown<<4)|(crest<<7));
    }
    public java.util.UUID former(){return former;}
    // A visitor may need a long time to read a permanent offer. Stop the
    // current walk immediately, and only resume after the last reader leaves.
    private java.util.Set<ServerPlayerEntity> readers;
    void waitFor(ServerPlayerEntity p){
        if(readers==null)readers=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
        readers.add(p);
        getNavigation().stop();
        getLookControl().lookAt(p,45,40);
    }
    private int noticeAt,listenUntil,visitor=-1;
    private void face(PlayerEntity who){
        double x=who.getX()-getX(),z=who.getZ()-getZ();
        if(x*x+z*z>.025){
            float target=(float)(Math.atan2(-x,z)*180/Math.PI);
            float yaw=getYaw()+Math.max(-32f,Math.min(32f,net.minecraft.util.math.MathHelper.wrapDegrees(target-getYaw())));
            setYaw(yaw);setBodyYaw(yaw);
        }
        getLookControl().lookAt(who,45,35);
    }
    /** Notice a visitor looking at us. Stop briefly, then continue the route.
     * No new path search and no reference to the player after they leave. */
    private void greet(ServerWorld w){
        if(age>=noticeAt&&(age+getId())%7==0){
            var p=w.getClosestPlayer(this,4.75);
            if(p!=null&&!p.isSpectator()&&p.isAlive()&&p.getRotationVec(1).dotProduct(
                getEyePos().subtract(p.getEyePos()).normalize())>.89&&canSee(p)){
                visitor=p.getId();listenUntil=age+44;noticeAt=age+130;
                getNavigation().stop();
            }
        }
        if(visitor>=0){
            if(age<listenUntil&&w.getEntityById(visitor) instanceof PlayerEntity p&&p.isAlive()&&squaredDistanceTo(p)<=29){
                face(p);return;
            }
            visitor=-1;
        }
    }
    boolean greeting(){return age<listenUntil&&visitor>=0;}
    boolean conversing(){
        if(readers==null)return false;
        readers.removeIf(p->p.isRemoved()||!p.isAlive()||getWorld()!=p.getWorld()
                ||squaredDistanceTo(p)>36||!(p.currentScreenHandler instanceof dev.deepwell.explore.ChoiceBoard));
        if(readers.isEmpty()){readers=null;return false;}
        return true;
    }
    void person(int role,java.util.UUID id,Text name){
        dataTracker.set(SHAPE,role);former=id;
        setCustomName(name);setPersistent();setCustomNameVisible(true);
        setCanPickUpLoot(false);
    }
    public boolean special(){return dataTracker.get(SPECIAL);}
    public void bindFingers(){if(shape()==11)special(true);}
    void special(boolean value){if(value!=special())dataTracker.set(SPECIAL,value);}

    public Resident(EntityType<? extends Resident> type,World w) {
        super(type,w);
        moveControl=kind().movement(this,moveControl);
    }
    public Species kind(){return Species.of(getType());}
    @Override protected EntityNavigation createNavigation(World w) {return Species.navigation(this,w);}
    @Override public boolean handleFallDamage(float f,float multiplier,DamageSource d) {
        return !kind().flier&&super.handleFallDamage(f,multiplier,d);
    }
    @Override public boolean canSpawn(WorldView w) {return kind().swimmer?w.doesNotIntersectEntities(this):super.canSpawn(w);}
    @Override public void travel(Vec3d v) {
        if(beak!=null&&getWorld() instanceof ServerWorld w&&beak.fly(w))return;
        if(kind().swimmer&&isTouchingWater()&&canMoveVoluntarily()){
            updateVelocity(getMovementSpeed(),v);move(MovementType.SELF,getVelocity());setVelocity(getVelocity().multiply(.9));
        }else super.travel(v);
    }
    @Override protected void initGoals() {
        Species s=kind();
        if(s.trader){
            if(s.skill.equals("local"))goalSelector.add(1,new VillageWalk(this));
            goalSelector.add(0,new SwimGoal(this));
            goalSelector.add(1,new LookAtEntityGoal(this,PlayerEntity.class,9));
            goalSelector.add(2,new LookAroundGoal(this));
            return;
        }
        if(s.skill.equals("amakagame")){
            goalSelector.add(0,new Burrow(this));
            goalSelector.add(2,new SwimGoal(this));
            goalSelector.add(4,new LookAroundGoal(this));
            goalSelector.add(5,new TemptGoal(this,.85,Ingredient.ofItems(s.food()),false));
            return;
        }
        s.wander(this,goalSelector);
        if(s.skill.equals("hammerbeak")){
            beak=new BeakFlight(this);
            goalSelector.add(3,new TemptGoal(this,1.08,Ingredient.ofItems(Items.GOLD_NUGGET),false));
        }
        if(s.skill.equals("neritantan"))goalSelector.add(1,new NestGuard(this));
        if(s.skill.equals("gankimasu")||s.skill.equals("hamashirama")){
            angling=new Angling(this);
            goalSelector.add(2,angling);
        }
        if(s.skill.equals("springfish"))goalSelector.add(2,new SpringSchool(this));
        if(s.skill.equals("tidebird"))goalSelector.add(2,new TideFlock(this));
        if(s.skill.equals("sakawatari")){
            swoop=new Swoop(this);
            goalSelector.add(4,swoop);
        }
        if(s.data.damage()>0){
            goalSelector.add(1,new MeleeAttackGoal(this,1.1,false));
            targetSelector.add(1,new RevengeGoal(this));
        }else goalSelector.add(s.skill.equals("neritantan")?2:1,new FleeEntityGoal<>(this,Hunter.class,8,1.1,1.25));
        goalSelector.add(3,new TemptGoal(this,1.12,Ingredient.ofItems(s.food()),false));
    }
    @Override public boolean damage(DamageSource src,float amount) {
        if(shape()==7||shape()==8){
            if(shape()==8&&bout==null&&src.getSource() instanceof ServerPlayerEntity attacker&&amount>0
                &&!src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS))WhitePost.challenge(this,attacker);
            if(lesson!=null&&src.getSource() instanceof ServerPlayerEntity trainee
                &&!src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS))lesson.touch(this,trainee);
            if(bout!=null&&src.getAttacker() instanceof ServerPlayerEntity player
                    &&!src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS))bout.hit(this,player,amount);
            return false;
        }
        if(former!=null){
            if(former!=null&&src.getAttacker() instanceof ServerPlayerEntity p
                    &&!src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS)&&timeUntilRegen<=0){
                timeUntilRegen=10;
                dev.deepwell.ruins.SiteUse.owe(p,getBlockPos(),Math.min(amount,8));
            }
            return false;
        }
        if(special()&&kind().skill.equals("daiokaburi"))amount*=.35f;
        float before=getHealth();
        boolean hit=super.damage(src,amount);
        if(hit&&amount>0&&kind().skill.equals("hamashirama")&&src.getAttacker() instanceof LivingEntity a
                &&squaredDistanceTo(a)<16&&getWorld() instanceof ServerWorld server){
            server.spawnParticles(ParticleTypes.SQUID_INK,getX(),getEyeY(),getZ(),16,.4,.24,.4,.08);
            if(a.isTouchingWater())effect(a,StatusEffects.SLOWNESS,44);
        }
        if(hit&&getHealth()<before&&kind().trader&&src.getAttacker() instanceof ServerPlayerEntity p
                &&!src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS))
            dev.deepwell.ruins.SiteUse.owe(p,getBlockPos(),before-getHealth());
        return hit;
    }
    @Override protected SoundEvent getAmbientSound() {
        if(kind().trader)return SoundEvents.ENTITY_VILLAGER_AMBIENT;
        if(kind().skill.equals("rohana")||kind().skill.equals("amakagame"))return null;
        if(kind().swimmer)return SoundEvents.ENTITY_COD_AMBIENT;
        if(kind().current())return switch(kind().skill){
            case "neritantan","yadone" -> SoundEvents.ENTITY_RABBIT_AMBIENT;
            case "takeguma" -> SoundEvents.ENTITY_PANDA_AMBIENT;
            case "daiokaburi","mizoujack" -> SoundEvents.ENTITY_TURTLE_AMBIENT_LAND;
            case "inbyo" -> SoundEvents.ENTITY_FOX_AMBIENT;
            case "sakawatari","tidebird" -> SoundEvents.ENTITY_PHANTOM_FLAP;
            default -> SoundEvents.ENTITY_PARROT_AMBIENT;
        };
        if(kind().flier)return SoundEvents.ENTITY_PARROT_AMBIENT;
        return switch(kind().data.slot()) {
            case 0 -> SoundEvents.ENTITY_RABBIT_AMBIENT;
            case 1 -> SoundEvents.ENTITY_FOX_AMBIENT;
            case 2 -> SoundEvents.ENTITY_TURTLE_AMBIENT_LAND;
            default -> SoundEvents.ENTITY_GOAT_AMBIENT;
        };
    }
    @Override public void onStoppedTrackingBy(ServerPlayerEntity p){
        super.onStoppedTrackingBy(p);
        if(lesson!=null&&lesson.fighter(p))lesson.end(this);
        if(bout!=null&&bout.fighter(p)&&getWorld() instanceof ServerWorld w)bout.end(this,w,false);
    }
    @Override public int getLimitPerChunk(){return 3;}
    @Override protected void mobTick(){
        super.mobTick();
        if(readers!=null&&conversing()){
            getNavigation().stop();
            face(readers.iterator().next());
        }else if(shape()!=0&&lesson==null&&bout==null&&getWorld() instanceof ServerWorld street)greet(street);
        if(lesson!=null&&getWorld() instanceof ServerWorld pod)lesson.tick(pod,this);
        if(bout!=null&&getWorld() instanceof ServerWorld chamber)bout.tick(chamber,this);
        if(shape()!=0 && getWorld() instanceof ServerWorld town && (age+getId())%40==0)
            Town.watch(town,this);
        if(kind().current() && getWorld() instanceof ServerWorld world && !kind().trader){
            observe(world);return;
        }
        if(!isPersistent()&&!kind().hunter&&(age+getId())%140==0&&kind().skill.equals("bloom")&&random.nextInt(4)==0)
            cultivate((ServerWorld)getWorld(),2,1);
    }
    private void observe(ServerWorld w){
        int time=age+getId();
        if(beak!=null){beak.observe(w,time);return;}
        switch(kind().skill) {
            case "rohana" -> {
                if(time%15==0) {
                    w.spawnParticles(ParticleTypes.GLOW,getX(),getY()+.15,getZ(),2,.13,.03,.13,.004);
                    if(!isPersistent()&&getNavigation().isIdle()){
                        BlockPos p=getBlockPos();
                        for(int i=0;i<5;i++){
                            BlockPos q=p.add(random.nextInt(9)-4,random.nextInt(5)-3,random.nextInt(9)-4);
                            if(!w.isChunkLoaded(q)||!w.getBlockState(q).isOf(Blocks.WATER)||!w.isAir(q.up()))continue;
                            getMoveControl().moveTo(q.getX()+.5,q.getY()+1.35,q.getZ()+.5,.73);
                            break;
                        }
                    }
                }
            }
            case "takeguma" -> {
                if(time%80!=0)return;
                if(special()&&ready<=w.getTime())special(false);
                if(!special()&&getHealth()<=getMaxHealth()*.55f) {
                    heal(6);special(true);ready=w.getTime()+1200;
                    w.spawnParticles(ParticleTypes.HAPPY_VILLAGER,getX(),getEyeY(),getZ(),7,.4,.1,.4,.01);
                }
            }
            case "inbyo" -> {
                if(time%127!=0||ready>w.getTime())return;
                var p=w.getClosestPlayer(this,12);
                if(!(p instanceof ServerPlayerEntity player)||p.isSpectator()||p.isCreative()||
                        p.getY()>=getY()-.5||p.isHolding(kind().food())||!canSee(p))return;
                // A nuisance in the canopy. It can startle an explorer on
                // a ledge but never knocks them into the shaft.
                var v=p.getEyePos().subtract(getEyePos());
                for(int i=0;i<9;i++){
                    var pt=getEyePos().add(v.multiply(.115*i)).add(0,.8*Math.sin(i*.36),0);
                    w.spawnParticles(ParticleTypes.CRIT,pt.x,pt.y,pt.z,1,.02,.01,.02,.004);
                }
                w.playSound(null,p.getBlockPos(),SoundEvents.BLOCK_WOOD_HIT,SoundCategory.NEUTRAL,.63f,1.2f);
                dev.deepwell.explore.FieldBlock.say(player,"canopy");
            }
            case "neritantan" -> {
                if(time%77!=0||special()||isPersistent()||hasCustomName()||!getNavigation().isIdle())return;
                for(var a:w.getEntitiesByType(getType(),getBoundingBox().expand(7),e->e!=this&&e.isAlive())){
                    if(a.getId()>=getId()||squaredDistanceTo(a)<2)continue;
                    getNavigation().startMovingTo(a,.83);break;
                }
            }
        }
    }
    private void cultivate(ServerWorld w,int radius,int limit) {
        for(var p:BlockPos.iterateOutwards(getBlockPos(),radius,2,radius)) {
            if(!w.isChunkLoaded(p))continue;
            var state=w.getBlockState(p);
            if(state.getBlock() instanceof Garden g && !state.get(Garden.RIPE)) {
                g.grow(w,random,p,state);
                w.spawnParticles(ParticleTypes.HAPPY_VILLAGER,p.getX()+.5,p.getY()+.8,p.getZ()+.5,6,.23,.18,.23,.01);
                if(--limit==0)return;
            }
        }
    }
    private void light(ServerWorld w,PlayerEntity p,boolean all) {
        for(var mob:w.getEntitiesByClass(HostileEntity.class,getBoundingBox().expand(20),
                e->all||e instanceof Hunter h&&h.kind().skill.equals("mimic")))effect(mob,StatusEffects.GLOWING,180);
    }
    private void find(ServerWorld w) {
        for(var p:BlockPos.iterateOutwards(getBlockPos(),6,4,6)) {
            if(!w.isChunkLoaded(p))continue;
            var s=w.getBlockState(p);
            if(s.isOf(kind().band.block("ore"))||s.isOf(Content.STAR_ORE)) {
                Vec3d v=p.toCenterPos().subtract(getEyePos());
                for(int i=1;i<=16;i++){
                    Vec3d a=getEyePos().add(v.multiply(i/16.0));
                    w.spawnParticles(ParticleTypes.END_ROD,a.x,a.y,a.z,1,0,0,0,0);
                }
                return;
            }
        }
    }
    private static void effect(LivingEntity e,StatusEffect type,int ticks) {
        e.addStatusEffect(new StatusEffectInstance(type,ticks,0));
    }
    private void feed(ServerWorld w,PlayerEntity p){
        boolean gift=switch(kind().skill){
            case "yadone" -> {special(!special());yield true;}
            case "inbyo","rohana","sakawatari","tidebird" -> true;
            case "takeguma" -> {boolean ripe=!special();special(true);yield ripe;}
            default -> false;
        };
        if(beak!=null){
            p.getInventory().offerOrDrop(new ItemStack(Catalog.QUILL));
            p.sendMessage(Text.translatable("deepwell.beak.quill"),true);
        }else if(gift){
            p.getInventory().offerOrDrop(new ItemStack(kind().reward()));
            p.sendMessage(Text.translatable("deepwell.wild.gift",getDisplayName(),kind().reward().getName()),true);
        }else p.sendMessage(Text.translatable("deepwell.wild.fed",getDisplayName()),true);
    }
    private void share(ServerWorld w,PlayerEntity p) {
        switch(kind().skill) {
            case "bloom" -> cultivate(w,5,6);
            case "glow" -> light(w,p,true);
            case "dig" -> p.getInventory().offerOrDrop(new ItemStack(random.nextInt(4)==0?Content.ECHO:random.nextBoolean()?Items.CLAY_BALL:Items.FLINT));
            case "ward" -> effect(p,StatusEffects.ABSORPTION,600);
            case "quiet" -> effect(p,StatusEffects.INVISIBILITY,400);
            case "honey" -> {p.getInventory().offerOrDrop(new ItemStack(Items.SUGAR,2));cultivate(w,4,3);}
            case "feather" -> effect(p,StatusEffects.SLOW_FALLING,430);
            case "reveal" -> light(w,p,false);
            case "twine" -> p.getInventory().offerOrDrop(new ItemStack(Catalog.ROPE,4));
            case "leap" -> {effect(p,StatusEffects.JUMP_BOOST,300);effect(p,StatusEffects.SLOW_FALLING,400);}
            case "find" -> find(w);
            case "steadfast" -> effect(p,StatusEffects.RESISTANCE,320);
            case "cleanse" -> {p.removeStatusEffect(StatusEffects.POISON);p.removeStatusEffect(StatusEffects.WITHER);}
            case "mend" -> p.heal(6);
            case "nectar" -> p.getInventory().offerOrDrop(new ItemStack(Catalog.DEW));
            case "aura" -> {
                for(var ally:w.getPlayers())if(!ally.isSpectator()&&squaredDistanceTo(ally)<81)effect(ally,StatusEffects.REGENERATION,200);
            }
            case "air" -> {p.setAir(p.getMaxAir());effect(p,StatusEffects.WATER_BREATHING,600);}
            case "swim" -> effect(p,StatusEffects.DOLPHINS_GRACE,360);
            case "night" -> effect(p,StatusEffects.NIGHT_VISION,1200);
            case "warm" -> {p.setFrozenTicks(0);p.removeStatusEffect(StatusEffects.SLOWNESS);effect(p,StatusEffects.REGENERATION,160);}
            case "barter" -> p.getInventory().offerOrDrop(new ItemStack(Items.GOLD_NUGGET,1+random.nextInt(3)));
            case "lucky" -> effect(p,StatusEffects.LUCK,1400);
            case "value" -> p.getInventory().offerOrDrop(new ItemStack(random.nextInt(4)==0?Catalog.PEARL:Catalog.SHARD));
            case "watch" -> {
                for(var mob:w.getEntitiesByClass(Hunter.class,getBoundingBox().expand(12),e->!e.kind().boss&&e.getTarget()==p))
                    if(mob.canSee(this))mob.setTarget(this);
                effect(this,StatusEffects.RESISTANCE,220);
            }
            case "light" -> p.getInventory().offerOrDrop(new ItemStack(Items.TORCH,5));
            case "survey" -> {find(w);light(w,p,true);}
            case "salvage" -> p.getInventory().offerOrDrop(new ItemStack(random.nextInt(6)==0?Content.STAR:Items.AMETHYST_SHARD));
            case "anchor" -> {p.removeStatusEffect(StatusEffects.LEVITATION);effect(p,StatusEffects.SLOW_FALLING,360);}
            default -> throw new IllegalStateException(kind().skill);
        }
    }
    /** Shop offers are one-way and explicit. Empty hand only asks the price.
     * Reuse the per-entity saved restock tick, so relogging cannot refill a stall. */
    private ActionResult trade(PlayerEntity p,Hand hand,Species s) {
        var held=p.getStackInHand(hand);
        boolean weaver=s.skill.equals("weaver");
        boolean local=s.skill.equals("local");
        if(local&&hand==Hand.MAIN_HAND&&held.isOf(Items.PAPER)){
            if(p instanceof ServerPlayerEntity guest&&dev.deepwell.explore.VillageMap.copy(guest,getBlockPos(),false)){
                FieldJournal.study(p,this);
                playSound(SoundEvents.ITEM_BOOK_PAGE_TURN,.8f,1);
            }
            return ActionResult.success(getWorld().isClient);
        }
        var bottle=p.getOffHandStack();
        boolean supplies=hand==Hand.MAIN_HAND&&s.skill.equals("cook")&&held.isOf(Catalog.PEARL)&&bottle.isOf(Items.GLASS_BOTTLE);
        var offer=supplies?new dev.deepwell.ruins.VillageValue.Offer(1,Catalog.FRUIT,2):local?(held.isOf(Catalog.PEARL)?new dev.deepwell.ruins.VillageValue.Offer(1,Catalog.ROAST_EGG,1):null)
                :dev.deepwell.ruins.VillageValue.buy(weaver,held);
        if(offer==null&&!held.isEmpty())return super.interactMob(p,hand);
        if(getWorld() instanceof ServerWorld w) {
            if(offer==null||held.getCount()<offer.cost()) {
                int path=local?Math.floorMod(getUuid().hashCode(),4):0;
                p.sendMessage(Text.translatable("deepwell.wild."+s.skill+(path==0?"":path)),false);
            } else if(!(p instanceof ServerPlayerEntity customer)||!dev.deepwell.ruins.SiteUse.settled(customer)){
                return ActionResult.success(false);
            } else if(ready>w.getTime()){
                p.sendMessage(Text.translatable("deepwell.wild.restock",(ready-w.getTime()+19)/20),true);
            } else {
                Item payment=held.getItem();
                Item output=offer.output();
                int cost=offer.cost(),count=offer.count();
                ready=w.getTime()+100;
                if(!p.isCreative())held.decrement(cost);
                p.getInventory().offerOrDrop(new ItemStack(output,count));
                FieldJournal.study(p,this);
                if(supplies){
                    var water=PotionUtil.setPotion(new ItemStack(Items.POTION),Potions.WATER);
                    if(!p.isCreative())bottle.decrement(1);
                    if(bottle.isEmpty())p.setStackInHand(Hand.OFF_HAND,water);
                    else p.getInventory().offerOrDrop(water);
                    p.sendMessage(Text.translatable("deepwell.plan.water"),true);
                }else p.sendMessage(Text.translatable("deepwell.wild.deal",payment.getName(),cost,output.getName(),count),true);
                w.spawnParticles(ParticleTypes.HAPPY_VILLAGER,getX(),getEyeY(),getZ(),4,.28,.14,.28,.02);
                playSound(SoundEvents.ENTITY_VILLAGER_YES,.75f,weaver?1.35f:.78f);
            }
        }
        return ActionResult.success(getWorld().isClient);
    }
    // A whole shoal brushing against both legs can otherwise slide a
    // stationary bather off the shelf. Ignore the two symmetric player
    // shoves only. Block, mob and fluid collisions are still handled.
    private boolean brush(Entity other){return other instanceof PlayerEntity&&kind().skill.equals("springfish");}
    @Override protected void pushAway(Entity other){if(!brush(other))super.pushAway(other);}
    @Override public void pushAwayFrom(Entity other){if(!brush(other))super.pushAwayFrom(other);}

    @Override public boolean isPushable(){return !kind().trader&&!(special()&&kind().skill.equals("amakagame"))&&super.isPushable();}
    @Override protected ActionResult interactMob(PlayerEntity p,Hand hand) {
        var s=kind();
        if(s.trader&&shape()!=0&&hand==Hand.MAIN_HAND&&Town.talk(this,p))return ActionResult.success(getWorld().isClient);
        if(s.trader)return trade(p,hand,s);
        var food=p.getStackInHand(hand);
        // Clients do not initialise server AI. Accept the main hand on both
        // sides or the following empty off-hand packet recalls the gift.
        if(s.skill.equals("hammerbeak")&&(food.isEmpty()||food.isOf(Items.GOLD_NUGGET))){
            if(getWorld() instanceof ServerWorld w)beak.offer(w,p,food);
            return ActionResult.success(getWorld().isClient);
        }
        if(!food.isOf(s.food())) {
            if(food.isEmpty()&&!getWorld().isClient)p.sendMessage(Text.translatable("deepwell.wild.prefers",s.food().getName()),true);
            return super.interactMob(p,hand);
        }
        if(getWorld() instanceof ServerWorld w) {
            long wait=ready-w.getTime();
            if(wait>0)p.sendMessage(Text.translatable("deepwell.wild.cool",(wait+19)/20),true);
            else {
                ready=w.getTime()+1200;
                setPersistent();heal(6);
                if(!p.isCreative())food.decrement(1);
                if(s.current())feed(w,p);
                else {
                    share(w,p);
                    p.getInventory().offerOrDrop(new ItemStack(s.reward()));
                    p.sendMessage(Text.translatable("deepwell.wild.gift",getDisplayName(),s.reward().getName()),true);
                }
                FieldJournal.study(p,this);
                w.spawnParticles(ParticleTypes.HEART,getX(),getEyeY(),getZ(),5,.26,.13,.26,.03);
                playSound(SoundEvents.ENTITY_FOX_EAT,.8f,1.18f);
            }
        }
        return ActionResult.success(getWorld().isClient);
    }
    private boolean transientGesture(){
        return switch(kind().skill){case "neritantan","springfish","tidebird" -> true;default -> false;};
    }
    @Override public void writeCustomDataToNbt(NbtCompound tag){
        super.writeCustomDataToNbt(tag);
        tag.putLong("DepthsMeal",ready);
        if(shape()!=0)tag.putInt("VillageShape",shape());
        if(former!=null){
            tag.putUuid("FormerExplorer",former);
            tag.putInt("VillageStyle",appearance()&0x3f0);
        }
        if(beak!=null)beak.write(tag);
        else if(swoop==null){if(!transientGesture())tag.putBoolean("Habit",special());}
        else tag.putLong("SwoopAfter",swoop.next());
    }
    @Override public void readCustomDataFromNbt(NbtCompound tag){
        super.readCustomDataFromNbt(tag);
        ready=tag.getLong("DepthsMeal");
        if(kind().trader){
            int role=tag.getInt("VillageShape");
            dataTracker.set(SHAPE,role>0&&role<=12?role:0);
            former=tag.containsUuid("FormerExplorer")?tag.getUuid("FormerExplorer"):null;
            if(former!=null)dataTracker.set(SHAPE,shape()|(tag.getInt("VillageStyle")&0x3f0));
        }
        if(beak!=null)beak.read(tag);
        else if(swoop==null)special(shape()<7&&!transientGesture()&&tag.getBoolean("Habit"));
        else swoop.restore(tag.getLong("SwoopAfter"));
    }
}
