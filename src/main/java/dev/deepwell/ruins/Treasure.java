package dev.deepwell.ruins;

import dev.deepwell.depth.Band;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.wild.Hunter;
import dev.deepwell.world.Stratum;
import net.minecraft.entity.effect.*;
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

import static dev.deepwell.ruins.Mechanism.tell;

/** Ruin rewards operate on the server using the same item cooldowns as the hotbar. */
public final class Treasure extends ExplorerItem {
    private final Stratum layer;
    private final boolean arm;
    private static final int[] GIFT={1,30,14,9,8,1,11};
    public Treasure(Band b,boolean elder) {
        super(new Settings().maxCount(1).rarity(elder?Rarity.EPIC:Rarity.RARE));
        this.arm=elder;this.layer=b.layer;
    }
    public int delay(){return arm?0:20*GIFT[layer.ordinal()];}
    private void used(ServerPlayerEntity p,ServerWorld w){
        p.getItemCooldownManager().set(this,delay());
        w.playSound(null,p.getBlockPos(),SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.PLAYERS,.78f,.92f+.05f*layer.ordinal());
        w.spawnParticles(ParticleTypes.END_ROD,p.getX(),p.getY()+1,p.getZ(),16,.42,.55,.42,.07);
    }
    @Override public TypedActionResult<ItemStack> use(World level,PlayerEntity user,Hand hand){
        var item=user.getStackInHand(hand);
        if(arm)return TypedActionResult.pass(item);
        if(!(user instanceof ServerPlayerEntity p))return TypedActionResult.success(item,true);
        if(p.getItemCooldownManager().isCoolingDown(this)||p.isSpectator())return TypedActionResult.fail(item);
        var w=p.getServerWorld();
        if(!gift(p,w,item))return TypedActionResult.fail(item);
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
}
