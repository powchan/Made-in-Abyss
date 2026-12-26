package dev.deepwell.ruins;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Relic;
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
    private static boolean intact(ServerWorld world,BlockPos pos,Stratum layer) {
        var loaded=world.getChunkManager().getWorldChunk(pos.getX()>>4,pos.getZ()>>4);
        return loaded!=null && loaded.getBlockState(pos).isOf(Band.of(layer).block("landmark"));
    }
    public static List<FieldModel.Shelter> shelters(ServerWorld world,BlockPos center,int radius) {
        Stratum layer=Stratum.at(center.getY());
        boolean hut=layer==Stratum.GOBLETS;
        if(!hut && layer!=Stratum.CITY)return List.of();
        int y=center.getY();
        if(hut?(y < -60 || y > -37):(y < -249 || y > -220))return List.of();
        if(!Deepwell.inside(world))return List.of();
        long seed=Surveyor.seed(world);
        Landform land=new Landform(seed);
        int r=hut?9:22, range=r+radius+FieldModel.REACH;
        int x=center.getX(),z=center.getZ();
        var list=new ArrayList<FieldModel.Shelter>(1);
        for(int i=land.cellX(x-range);i<=land.cellX(x+range);i++)
            for(int j=land.cellZ(z-range);j<=land.cellZ(z+range);j++){
                Landmark site=Landmark.forCell(seed,land,i,j,layer);
                if(!site.present() || Math.abs(site.cx()-x)>range || Math.abs(site.cz()-z)>range)continue;
                if(intact(world,site.marker(),layer))
                    list.add(new FieldModel.Shelter(site.cx(),site.y(),site.cz(),r,hut?12:17,hut?3:4));
            }
        return list;
    }
    /** Look through the closest districts without loading the destination.
     * The second result lets explorers skip a legacy area even at its boundary. */
    public static Landmark closest(ServerWorld w,BlockPos from,Stratum layer,boolean next) {
        long seed=Surveyor.seed(w);
        Landform land=new Landform(seed);
        int x=land.cellX(from.getX()),z=land.cellZ(from.getZ());
        Landmark first=null,second=null;
        double best=Double.MAX_VALUE,other=Double.MAX_VALUE;
        for(int i=x-4;i<=x+4;i++)for(int j=z-4;j<=z+4;j++) {
            Landmark site=Landmark.forCell(seed,land,i,j,layer);
            if(!site.present())continue;
            BlockPos pos=site.threshold();
            if(!w.getWorldBorder().contains(pos) || !w.getWorldBorder().contains(site.marker()))continue;
            double dist=pos.getSquaredDistance(from);
            if(dist>=other)continue;
            var mid=site.marker();
            if(w.isChunkLoaded(mid) && !intact(w,mid,layer))continue;
            if(dist<best) {
                second=first;other=best;first=site;best=dist;
            } else {second=site;other=dist;}
        }
        return next?second:first;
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
    public static void owe(ServerPlayerEntity p) {
        var w=p.getServerWorld();
        if(!Deepwell.inside(w) || p.isCreative() || p.isSpectator())return;
        var book=TrialLedger.get(w);
        if(book.read(p.getUuid(),DEBT).bits()!=0)return;
        book.put(p.getUuid(),DEBT,new TrialLedger.Entry(1,0,false,false));
        tell(p,"settle");
    }
    public static boolean settled(ServerPlayerEntity p) {
        if(TrialLedger.get(p.getServerWorld()).read(p.getUuid(),DEBT).bits()==0)return true;
        tell(p,"settle");return false;
    }
    private static void pay(ServerPlayerEntity p,ItemStack stack,int count) {
        if(!p.isCreative())stack.decrement(count);
    }
    public static void visit(Band b,ServerWorld w,BlockPos pos,ServerPlayerEntity p) {
        if(!Deepwell.inside(w)){tell(p,"mapoutside");return;}
        long seed=Surveyor.seed(w);
        var site=Landmark.at(seed,new Landform(seed),pos.getX(),pos.getZ(),b.layer);
        if(!site.present() || !site.marker().equals(pos)){tell(p,"lostsite");return;}
        var hand=p.getMainHandStack();var off=p.getOffHandStack();
        var machine=b.item("landmark");
        if(hand.isEmpty()){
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
                if(!hand.isOf(Items.BONE)){tell(p,"site.rim");return;}
                pay(p,hand,1);p.getInventory().offerOrDrop(new ItemStack(Catalog.FLOWER,2));
                tell(p,"bouquet");
            }
            case FOREST -> {
                if(!hand.isOf(Items.SPYGLASS) && !hand.isOf(Band.CHART)){tell(p,"site.forest");return;}
                var hosts=w.getEntitiesByClass(HostileEntity.class,new Box(pos).expand(32),
                        e->e.isAlive() && e.squaredDistanceTo(pos.toCenterPos())<=1024);
                for(var e:hosts)e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING,200));
                tell(p,"echoes",hosts.size());cooldown=240;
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
                int count=0;
                for(var other:w.getPlayers()) {
                    if(other.isSpectator() || other.squaredDistanceTo(pos.toCenterPos())>144)continue;
                    if(other!=p && !named)continue;
                    other.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING,1800));
                    other.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING,900));
                    count++;
                }
                tell(p,"lastdive",count);
                locate(p,Stratum.CITY,false,true);cooldown=1800;
            }
            case CITY -> {
                var book=TrialLedger.get(w);
                if(book.read(p.getUuid(),DEBT).bits()!=0) {
                    if(!hand.isOf(Catalog.PEARL)||hand.getCount()<2){tell(p,"settle");return;}
                    pay(p,hand,2);book.put(p.getUuid(),DEBT,TrialLedger.Entry.EMPTY);tell(p,"settled");
                } else if(hand.isOf(Catalog.relic(Relic.LIFE_STONE)) && off.isOf(Catalog.WHISTLES.get(3))) {
                    if(!StationBlock.appraise(p))return;
                } else if(WhistleItem.recognizes(hand,p) && off.isOf(Catalog.PEARL)){
                    pay(p,off,1);
                    p.addStatusEffect(new StatusEffectInstance(Catalog.BLESSING,1200));
                    tell(p,"polish");cooldown=1200;
                } else {tell(p,"site.city");return;}
            }
            case VORTEX -> {
                if(!WhistleItem.recognizes(hand,p)){tell(p,"site.vortex");return;}
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,1800));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING,600));
                tell(p,"abysslight");cooldown=1800;
            }
        }
        p.getItemCooldownManager().set(machine,cooldown);
        w.playSound(null,pos,SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.BLOCKS,1f,1.2f);
        w.spawnParticles(ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+1.2,pos.getZ()+.5,14,.28,.25,.28,.025);
    }
}
