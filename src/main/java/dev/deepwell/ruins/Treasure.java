package dev.deepwell.ruins;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.wild.Hunter;
import dev.deepwell.world.Stratum;
import net.minecraft.block.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import java.util.*;
import static dev.deepwell.ruins.Mechanism.tell;

/** Ruin rewards operate on the server using the same item cooldowns as the hotbar. */
public final class Treasure extends ExplorerItem {
    private final Stratum layer;
    private final boolean arm;
    private static final int[] GIFT={1,30,14,9,8,1,11}, ELDER={10,22,4,22,12,18,13};
    public Treasure(Band b,boolean elder) {
        super(new Settings().maxCount(1).rarity(elder?Rarity.EPIC:Rarity.RARE));
        this.arm=elder;this.layer=b.layer;
    }
    public int delay(){return 20*(arm?ELDER:GIFT)[layer.ordinal()];}
    private void used(ServerPlayerEntity p,ServerWorld w){
        p.getItemCooldownManager().set(this,delay());
        w.playSound(null,p.getBlockPos(),arm?SoundEvents.BLOCK_BEACON_ACTIVATE:SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.PLAYERS,.78f,.92f+.05f*layer.ordinal());
        w.spawnParticles(arm?ParticleTypes.CRIT:ParticleTypes.END_ROD,p.getX(),p.getY()+1,p.getZ(),16,.42,.55,.42,.07);
    }
    private static boolean stone(BlockState s){
        if(s.isOf(Blocks.STONE)||s.isOf(Blocks.TUFF)||s.isOf(Blocks.DRIPSTONE_BLOCK)||s.isOf(Blocks.CALCITE)||s.isOf(Blocks.DEEPSLATE)
                ||s.isOf(Blocks.TERRACOTTA)||s.isOf(Blocks.BLACKSTONE)||s.isOf(Blocks.GRANITE)||s.isOf(Blocks.DIORITE)
                ||s.isOf(Blocks.ANDESITE)||s.isOf(Blocks.PINK_TERRACOTTA)||s.isOf(Blocks.BROWN_TERRACOTTA))return true;
        for(int i=0;i<7;i++)if(s.isOf(Band.at(i).block("crag")))return true;
        return false;
    }
    @Override public boolean isSuitableFor(BlockState s){return arm&&layer==Stratum.FAULT&&stone(s);}
    @Override public ActionResult useOnBlock(ItemUsageContext ctx){
        if(!arm||layer!=Stratum.FAULT)return ActionResult.PASS;
        if(ctx.getHand()!=Hand.MAIN_HAND)return ActionResult.FAIL;
        if(ctx.getWorld().isClient)return ActionResult.SUCCESS;
        if(!(ctx.getPlayer() instanceof ServerPlayerEntity p)||!p.canModifyBlocks()||p.getItemCooldownManager().isCoolingDown(this))return ActionResult.FAIL;
        ServerWorld w=p.getServerWorld();
        if(!Deepwell.inside(w)){tell(p,"here");return ActionResult.FAIL;}
        var center=ctx.getBlockPos();var axis=ctx.getSide().getAxis();
        if(!stone(w.getBlockState(center))||!w.canPlayerModifyAt(p,center)||!w.getWorldBorder().contains(center))return ActionResult.FAIL;
        // The clicked block is tried first. A denied central break cancels the whole drill.
        int count=0;
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
            int u=i,v=j;
            if(i==-1&&j==-1){u=0;v=0;}
            if(i==0&&j==0){u=-1;v=-1;}
            BlockPos q=switch(axis){case X->center.add(0,u,v);case Y->center.add(u,0,v);case Z->center.add(u,v,0);};
            if(!w.isChunkLoaded(q)||p.getEyePos().squaredDistanceTo(q.toCenterPos())>36||!w.getWorldBorder().contains(q)
                    ||!w.canPlayerModifyAt(p,q)||!stone(w.getBlockState(q))||!p.getMainHandStack().isOf(this)
                    ||!p.interactionManager.tryBreakBlock(q)){
                if(q.equals(center))return ActionResult.FAIL;
                continue;
            }
            count++;
        }
        if(count==0)return ActionResult.FAIL;
        used(p,w);return ActionResult.CONSUME;
    }
    @Override public TypedActionResult<ItemStack> use(World level,PlayerEntity user,Hand hand){
        var item=user.getStackInHand(hand);
        if(!(user instanceof ServerPlayerEntity p))return TypedActionResult.success(item,true);
        if(p.getItemCooldownManager().isCoolingDown(this)||p.isSpectator())return TypedActionResult.fail(item);
        var w=p.getServerWorld();
        boolean success=arm?weapon(p,w):gift(p,w,item);
        if(!success)return TypedActionResult.fail(item);
        used(p,w);return TypedActionResult.consume(item);
    }
    private boolean gift(ServerPlayerEntity p,ServerWorld w,ItemStack item){
        var from=p.getBlockPos();
        switch(layer) {
            case RIM -> {
                var tag=item.getOrCreateNbt();
                String id=w.getRegistryKey().getValue().toString();
                if(p.isSneaking()||!tag.contains("Trail")){
                    tag.putLong("Trail",from.asLong());tag.putString("Realm",id);
                    tell(p,"remember",from.toShortString());
                } else {
                    if(!id.equals(tag.getString("Realm"))){tell(p,"world",tag.getString("Realm"));return false;}
                    BlockPos pos=BlockPos.fromLong(tag.getLong("Trail"));
                    Surveyor.trace(p,pos);
                    tell(p,"chart",item.getName(),pos.toShortString(),(int)Math.ceil(Math.sqrt(pos.getSquaredDistance(from))));
                }
            }
            case FOREST -> {
                for(var hunter:w.getEntitiesByClass(Hunter.class,p.getBoundingBox().expand(18),e->!e.kind().boss&&e.getTarget()==p))
                    hunter.distract(null,120);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY,120,0));
            }
            case FAULT -> {
                var dir=p.getRotationVector().multiply(1,0,1).normalize();
                p.setVelocity(dir.x*1.18,.6,dir.z*1.18);p.velocityModified=true;
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING,85,0));
            }
            case GOBLETS -> {
                int n=0;
                for(var ally:w.getPlayers(a->a.squaredDistanceTo(p)<=64&&!a.isSpectator())) {
                    if(ally.removeStatusEffect(StatusEffects.POISON))n++;
                    if(ally.removeStatusEffect(StatusEffects.NAUSEA))n++;
                }
                if(n==0){tell(p,"cold");return false;}
            }
            case SEA -> {
                if(!p.isSubmergedInWater()){tell(p,"swim");return false;}
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE,110,0));
                p.setVelocity(p.getRotationVector().multiply(1.26));p.velocityModified=true;
            }
            case CITY -> {p.sendMessage(Text.translatable(getTranslationKey()+".tip"),false);return false;}
            case VORTEX -> {
                Vec3d v=p.getVelocity();
                p.setVelocity(.4*v.x,0,.4*v.z);p.fallDistance=0;p.velocityModified=true;
                p.removeStatusEffect(StatusEffects.LEVITATION);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING,80,0));
            }
        }
        return true;
    }
    private boolean weapon(ServerPlayerEntity p,ServerWorld w) {
        if(layer==Stratum.FAULT){p.sendMessage(Text.translatable(getTranslationKey()+".tip"),false);return false;}
        if(layer==Stratum.GOBLETS){
            for(var ally:w.getPlayers(a->a.squaredDistanceTo(p)<=81&&!a.isSpectator())) {
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,130,1));
                w.spawnParticles(ParticleTypes.HEART,ally.getX(),ally.getEyeY(),ally.getZ(),4,.42,.5,.42,.03);
            }
            return true;
        }
        int radius=switch(layer){case RIM->6;case FOREST->14;case SEA->18;case VORTEX->10;default->8;};
        int n=0;
        var foes=w.getEntitiesByClass(HostileEntity.class,p.getBoundingBox().expand(radius),
                f->f.isAlive()&&p.squaredDistanceTo(f)<=(radius*radius)&&p.canSee(f));
        foes.sort(Comparator.comparingDouble(p::squaredDistanceTo));
        for(var enemy:foes){
            if(n>=12)break;
            switch(layer){
                case RIM -> {
                    enemy.damage(p.getDamageSources().playerAttack(p),5);
                    enemy.takeKnockback(1.65,p.getX()-enemy.getX(),p.getZ()-enemy.getZ());
                }
                case FOREST -> {
                    if(!(enemy instanceof Hunter h))continue;
                    if(h.kind().boss){if(!h.interrupt(false))continue;}
                    else h.distract(null,95);
                }
                case SEA -> {
                    var aim=enemy.getEyePos().subtract(p.getEyePos());
                    if(p.getRotationVector().dotProduct(aim.normalize())<.965)continue;
                    for(int k=1;k<=20;k++){
                        Vec3d pt=p.getEyePos().add(aim.multiply(k*.05));
                        w.spawnParticles(ParticleTypes.SNOWFLAKE,pt.x,pt.y,pt.z,1,.08,.08,.08,.025);
                    }
                    enemy.damage(p.getDamageSources().playerAttack(p),10);
                    enemy.setFrozenTicks(200);enemy.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,90,2));
                    return true;
                }
                case CITY -> {
                    enemy.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,125,3));
                    enemy.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS,125,1));
                }
                case VORTEX -> {
                    var v=enemy.getPos().subtract(p.getPos()).multiply(1,0,1).normalize().multiply(p.isSneaking()?-1.25:1.65);
                    if(enemy instanceof Hunter h&&h.kind().boss)v=v.multiply(.35);
                    enemy.addVelocity(v.x,.42,v.z);enemy.velocityModified=true;
                    enemy.damage(p.getDamageSources().playerAttack(p),7);
                }
                default -> throw new IllegalStateException();
            }
            n++;
        }
        if(n==0){tell(p,"cold");return false;}
        return true;
    }
}
