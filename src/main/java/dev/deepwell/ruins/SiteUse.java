package dev.deepwell.ruins;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Relic;
import dev.deepwell.explore.Reparation;
import dev.deepwell.explore.StationBlock;
import dev.deepwell.explore.WhistleItem;
import dev.deepwell.field.FieldModel;
import dev.deepwell.world.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import static dev.deepwell.ruins.Mechanism.tell;

/** Optional landmarks. Everything is evaluated on interaction, except for
 * the bounded field query performed as part of an ordinary survey. */
public final class SiteUse {
    private SiteUse(){}
    // A packed position below the height limits, distinct from every reachable vault.
    private static final long DEBT=new BlockPos(0,-1500,0).asLong();
    public static boolean intact(ServerWorld world,BlockPos pos,Stratum layer) {
        var loaded=world.getChunkManager().getWorldChunk(pos.getX()>>4,pos.getZ()>>4);
        return loaded!=null && loaded.getBlockState(pos).isOf(Band.of(layer).block("landmark"));
    }
    public static List<FieldModel.Shelter> shelters(ServerWorld world,BlockPos center,int radius) {
        Stratum layer=Stratum.at(center.getY());
        boolean hut=layer==Stratum.GOBLETS;
        if(!hut && layer!=Stratum.CITY)return List.of();
        int y=center.getY();
        if(hut?(y < -60 || y > -37):(y < -260 || y > -214))return List.of();
        if(!Deepwell.inside(world))return List.of();
        long seed=Surveyor.seed(world);
        Landform land=new Landform(seed);
        int r=hut?9:29, range=r+radius;
        int x=center.getX(),z=center.getZ();
        var list=new ArrayList<FieldModel.Shelter>(1);
        for(int i=land.cellX(x-range);i<=land.cellX(x+range);i++)
            for(int j=land.cellZ(z-range);j<=land.cellZ(z+range);j++){
                Landmark site=Landmark.historical(seed,land,i,j,layer);
                if(!site.present() || Math.abs(site.cx()-x)>range || Math.abs(site.cz()-z)>range)continue;
                if(intact(world,site.marker(),layer))
                    list.add(new FieldModel.Shelter(site.cx(),site.y(),site.cz(),r,hut?12:23,hut?3:(dev.deepwell.world.UnderMarket.exists(world,site)?15:9),hut?null:site));
            }
        return list;
    }
    /** Paper and imprints always refer to the one central landmark. Keep the
     * old signature for callers that send the sneak flag. No chunk tickets. */
    public static Landmark closest(ServerWorld w,BlockPos from,Stratum layer,boolean next) {
        long seed=Surveyor.seed(w);
        Landform land=new Landform(seed);
        Landmark site=Landmark.forCell(seed,land,0,0,layer);
        if(!site.present() || !w.getWorldBorder().contains(site.threshold())
                || !w.getWorldBorder().contains(site.marker()))return null;
        return w.isChunkLoaded(site.marker()) && !intact(w,site.marker(),layer) ? null : site;
    }
    private static void locate(ServerPlayerEntity p,Stratum layer,boolean next,boolean trace) {
        var w=p.getServerWorld();
        var site=closest(w,p.getBlockPos(),layer,next);
        if(site==null){tell(p,"gap");return;}
        var pos=site.threshold();
        if(trace && !w.isChunkLoaded(site.marker()))tell(p,"hint");
        tell(p,"chart",Text.translatable("deepwell.land."+layer.id),pos.toShortString(),
                (int)Math.ceil(Math.sqrt(pos.getSquaredDistance(p.getBlockPos()))));
        if(trace)Surveyor.trace(p,pos);
    }
    public static boolean navigate(ServerPlayerEntity p,boolean next) {
        ItemStack hand=p.getOffHandStack();
        if(hand.isOf(Items.PAPER)){
            locate(p,Stratum.at(p.getBlockY()),next,true);return true;
        }
        for(Stratum s:Stratum.values())if(hand.isOf(Band.of(s).item("imprint"))){
            locate(p,s,next,true);return true;
        }
        return false;
    }
    public static void atlas(ServerPlayerEntity p) {
        if(!Deepwell.inside(p.getServerWorld())){tell(p,"mapoutside");return;}
        if(navigate(p,p.isSneaking()))return;
        tell(p,"maptitle");
        for(Stratum s:Stratum.values())locate(p,s,false,false);
    }
    public static int balance(ServerPlayerEntity p) {
        int raw=TrialLedger.get(p.getServerWorld()).read(p.getUuid(),DEBT).bits();
        // Read old one-bit and 2..33 accounts once. The trial puzzle mask
        // is only six bits wide and must never truncate a village invoice.
        var ledger=Reparation.get(p.getServerWorld());
        if(raw!=0){
            ledger.add(p.getUuid(),null,raw==1?2:Math.min(32,raw-1));
            TrialLedger.get(p.getServerWorld()).put(p.getUuid(),DEBT,TrialLedger.Entry.EMPTY);
        }
        return ledger.owed(p.getUuid());
    }
    public static void owe(ServerPlayerEntity p,BlockPos victim,float wound) {
        var w=p.getServerWorld();
        if(!Deepwell.inside(w) || p.isCreative() || p.isSpectator() || !(wound>0))return;
        long seed=Surveyor.seed(w);
        var site=Landmark.at(seed,new Landform(seed),victim.getX(),victim.getZ(),Stratum.CITY);
        if(!site.overlaps(victim.getX(),victim.getY(),victim.getZ())||
                !intact(w,site.marker(),Stratum.CITY))return;
        int charge=Math.min(8,Math.max(2,(int)Math.ceil(wound/2)));
        balance(p);
        int owed=Reparation.get(w).add(p.getUuid(),null,charge);
        Reparation.trace(w,victim,p);
        w.spawnParticles(ParticleTypes.SQUID_INK,victim.getX()+.5,victim.getY()+.8,victim.getZ()+.5,15,.3,.5,.3,.025);
        tell(p,"dues",owed);
    }
    public static boolean settled(ServerPlayerEntity p) {
        int due=balance(p);
        if(due==0)return true;
        tell(p,"dues",due);return false;
    }
    private static boolean makeGood(ServerPlayerEntity p,ItemStack held,int due){
        var quote=VillageValue.compensate(held);
        if(quote==null||held.getCount()<quote.cost()){tell(p,"dues",due);return false;}
        int batches=Math.min(held.getCount()/quote.cost(),(due+quote.count()-1)/quote.count());
        int credit=batches*quote.count();
        pay(p,held,batches*quote.cost());
        // Give change when a single prized object is worth more than the remaining debt.
        if(credit>due)p.getInventory().offerOrDrop(new ItemStack(Catalog.PEARL,credit-due));
        int left=Math.max(0,due-credit);
        Reparation.get(p.getServerWorld()).settle(p.getUuid(),Math.min(credit,due),!p.isCreative());
        if(left==0)tell(p,"settled");
        else tell(p,"paid",credit,left);
        return true;
    }
    private static void pay(ServerPlayerEntity p,ItemStack stack,int count) {
        if(!p.isCreative())stack.decrement(count);
    }
    /** Use only the actual fittings. Moving one to a base cannot create
     * another settlement or change the owner's debt or spawn point. */
    public static void room(ServerWorld w,BlockPos pos,ServerPlayerEntity p) {
        long seed=Surveyor.seed(w);
        Landmark site=Landmark.at(seed,new Landform(seed),pos.getX(),pos.getZ(),Stratum.CITY);
        var block=w.getBlockState(pos).getBlock();
        boolean rightPlace=block==Catalog.LAP&&pos.equals(site.point(17,4,9))
                ||block==Catalog.COCOON&&pos.equals(site.point(-16,1,-11))
                ||block==Catalog.DARK_EYE&&pos.equals(site.point(8,-9,9));
        if(!rightPlace||!site.present()||!intact(w,site.marker(),Stratum.CITY)){tell(p,"lostsite");return;}
        var held=p.getMainHandStack();
        if(block==Catalog.DARK_EYE){
            int due=balance(p);
            if(due==0){
                if(held.isEmpty()||held.isOf(Items.PAPER)){
                    dev.deepwell.explore.VillageLives.bargain(p,pos);
                }else tell(p,"clear_eye");
                return;
            }
            if(held.isEmpty()){Reparation.desk(p,pos);return;}
            if(!makeGood(p,held,due))return;
            w.spawnParticles(ParticleTypes.SQUID_INK,pos.getX()+.5,pos.getY()+1.15,pos.getZ()+.5,22,.61,.2,.42,.028);
            w.playSound(null,pos,SoundEvents.BLOCK_SCULK_SPREAD,SoundCategory.BLOCKS,.85f,.75f);
        }else if(block==Catalog.COCOON&&dev.deepwell.explore.VillageLives.resident(p)&&!held.isOf(Catalog.PEARL)){
            dev.deepwell.explore.VillageWork.open(p,pos);
        }else if(settled(p)){
            if(block==Catalog.LAP){
                if(!(held.getItem() instanceof WhistleItem)&&!held.isOf(Catalog.relic(Relic.LIFE_STONE))){
                    tell(p,"lap");return;
                }
                visit(Band.of(Stratum.CITY),w,site.marker(),p);
            }else{
                if(p.getHealth()>=p.getMaxHealth()){tell(p,"rested");return;}
                if(!held.isOf(Catalog.PEARL)){tell(p,"lodging");return;}
                pay(p,held,1);
                p.heal(6);
                w.spawnParticles(ParticleTypes.HAPPY_VILLAGER,pos.getX()+.5,pos.getY()+1.1,pos.getZ()+.5,8,.31,.09,.36,.02);
                w.playSound(null,pos,SoundEvents.BLOCK_WOOL_PLACE,SoundCategory.BLOCKS,1,.84f);
                tell(p,"sleep");
            }
        }
    }

    public static void visit(Band b,ServerWorld w,BlockPos pos,ServerPlayerEntity p) {
        if(!Deepwell.inside(w)){tell(p,"mapoutside");return;}
        long seed=Surveyor.seed(w);
        var site=Landmark.at(seed,new Landform(seed),pos.getX(),pos.getZ(),b.layer);
        if(!site.present() || !site.marker().equals(pos)){tell(p,"lostsite");return;}
        var hand=p.getMainHandStack();var off=p.getOffHandStack();
        var machine=b.item("landmark");
        if(hand.isEmpty()){
            if((b.layer==Stratum.FOREST||b.layer==Stratum.SEA)&&dev.deepwell.wild.WhitePost.find(p,site))return;
            tell(p,"site."+b.layer.id);
            tell(p,"takeprint",b.item("imprint").getName());
            if(b.layer==Stratum.CITY)settled(p);
            return;
        }
        if(p.getItemCooldownManager().isCoolingDown(machine)){tell(p,"tired");return;}
        int cooldown=12;
        if(hand.isOf(Items.PAPER)) {
            pay(p,hand,1);p.getInventory().offerOrDrop(b.stack("imprint",1));
            tell(p,"printready",b.item("imprint").getName());
        } else switch(b.layer) {
            case RIM -> {
                if(hand.isOf(Items.BONE)){tell(p,"prayer");return;}
                if(!hand.isOf(Catalog.FLOWER.asItem())){tell(p,"site.rim");return;}
                pay(p,hand,1);
                w.spawnParticles(ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,21,.65,.1,.65,.12);
                tell(p,"bouquet");
            }
            case FOREST -> {
                if(!hand.isOf(Items.SPYGLASS) && !hand.isOf(Band.CHART)){tell(p,"site.forest");return;}
                var hosts=w.getEntitiesByClass(HostileEntity.class,new Box(pos).expand(32),
                        e->e.isAlive() && e.squaredDistanceTo(pos.toCenterPos())<=1024 && p.canSee(e));
                tell(p,"echoes",hosts.size());cooldown=40;
            }
            case FAULT -> {
                if(!hand.isOf(Catalog.SILK)){tell(p,"site.fault");return;}
                pay(p,hand,1);p.getInventory().offerOrDrop(new ItemStack(Catalog.ROPE,16));
                tell(p,"rigging");
            }
            case GOBLETS -> {
                if(!hand.isOf(b.item("leaf"))){tell(p,"site.goblets");return;}
                pay(p,hand,1);p.removeStatusEffect(StatusEffects.POISON);
                p.removeStatusEffect(StatusEffects.NAUSEA);
                p.heal(6.0f);p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,160));
                tell(p,"remedy");cooldown=160;
            }
            case SEA -> {
                boolean named=WhistleItem.recognizes(hand,p);
                if(!named && !hand.isOf(Catalog.WHISTLES.get(3))){tell(p,"site.sea");return;}
                var well=site.point(0,0,17);
                if(!named){
                    tell(p,"blackdive");
                }else if(!w.getBlockState(well).isOf(Catalog.CRADLE)){
                    tell(p,"oldbase");
                }else {
                    tell(p,"lastdive",well.getX(),well.getY(),well.getZ());
                    w.spawnParticles(ParticleTypes.END_ROD,well.getX()+.5,well.getY()+1,well.getZ()+.5,
                            24,.31,.93,.31,.018);
                }
                cooldown=36;
            }
            case CITY -> {
                int due=balance(p);
                if(due!=0) {
                    if(!makeGood(p,hand,due))return;
                } else if(hand.isOf(Catalog.relic(Relic.LIFE_STONE)) && off.isOf(Catalog.WHISTLES.get(3))) {
                    if(!StationBlock.appraise(p))return;
                } else if(WhistleItem.recognizes(hand,p) && off.isOf(Catalog.PEARL)){
                    if(WhistleItem.polished(hand,p)){tell(p,"finished");return;}
                    WhistleItem.polish(hand,p);
                    pay(p,off,1);
                    tell(p,"polish");cooldown=40;
                } else {tell(p,"site.city");return;}
            }
            case VORTEX -> {
                if(!hand.isOf(Band.CHART)){tell(p,"site.vortex");return;}
                locate(p,Stratum.CITY,false,true);
                cooldown=40;
            }
        }
        p.getItemCooldownManager().set(machine,cooldown);
        w.playSound(null,pos,SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.BLOCKS,1f,1.2f);
        w.spawnParticles(ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+1.2,pos.getZ()+.5,14,.28,.25,.28,.025);
    }
}
