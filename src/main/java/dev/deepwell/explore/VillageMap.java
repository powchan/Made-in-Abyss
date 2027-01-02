package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.ruins.SiteUse;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.HollowVillage;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Landmark;
import dev.deepwell.world.Stratum;
import java.util.function.BiConsumer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A village survey. Carries just the origin and the turn of the street, never a world seed.
 * The marker is a condition for *making* a sketch, not for viewing it. */
public final class VillageMap extends ExplorerItem {
    public record Stop(String key,int u,int h,int v){}
    public static final java.util.List<Stop> STOPS=java.util.List.of(
        new Stop("gate",-3,1,-28),
        new Stop("inn",-16,1,-11),
        new Stop("kitchen",16,2,-11),
        new Stop("cook",7,1,-2),
        new Stop("stall",-7,1,-2),
        new Stop("square",0,1,3),
        new Stop("lap",17,4,9),
        new Stop("loom",-18,4,12),
        new Stop("eye",8,-9,9)
    );
    public static final java.util.List<Stop> LOWER=java.util.List.of(
        new Stop("stepsNear",-5,0,-16),
        new Stop("stepsFar",5,0,-16),
        new Stop("windows",-12,-15,-10),
        new Stop("pages",0,-15,-10),
        new Stop("pipes",12,-15,-10),
        new Stop("bowls",-12,-15,-2),
        new Stop("seeds",0,-15,-2),
        new Stop("balance",12,-15,-2),
        new Stop("yard",-12,-15,7)
    );
    public static BiConsumer<Landmark,Boolean> open=(site,lower)->{};
    private static final String KEY="DeepwellVillage";
    public VillageMap(){super(new Settings().maxCount(1));}

    public static Landmark read(ItemStack stack) {
        if(!stack.isOf(Catalog.PLAN)||!stack.hasNbt())return null;
        var mark=stack.getNbt().getCompound(KEY);
        if(!mark.contains("Origin",4))return null;
        var c=BlockPos.fromLong(mark.getLong("Origin"));
        int dx=mark.getByte("DX"),dz=mark.getByte("DZ");
        if(Math.abs(dx)+Math.abs(dz)!=1||c.getY()<-249||c.getY()>-233||
                Math.abs(c.getX())>30000000||Math.abs(c.getZ())>30000000)return null;
        return new Landmark(Stratum.CITY,c.getX(),c.getY(),c.getZ(),dx,dz,true);
    }

    public static ItemStack sketch(Landmark site){return sketch(site,false);}
    public static ItemStack sketch(Landmark site,boolean market){
        var paper=new ItemStack(Catalog.PLAN);
        var mark=new NbtCompound();
        if(market)mark.putBoolean("Lower",true);
        mark.putLong("Origin",site.point(0,0,0).asLong());
        mark.putByte("DX",(byte)site.dx());
        mark.putByte("DZ",(byte)site.dz());
        paper.getOrCreateNbt().put(KEY,mark);
        return paper;
    }

    public static boolean copy(ServerPlayerEntity p,BlockPos pos,boolean stall){
        var paper=p.getMainHandStack();
        if(p.isSpectator()||!paper.isOf(Items.PAPER))return false;
        var w=p.getServerWorld();
        long seed=Surveyor.seed(w);
        var site=Landmark.at(seed,new Landform(seed),pos.getX(),pos.getZ(),Stratum.CITY);
        boolean here=stall?pos.equals(site.point(7,1,-2))&&w.getBlockState(pos).isOf(Catalog.SCALE):
                HollowVillage.indoors(site,pos.getX(),pos.getY(),pos.getZ(),dev.deepwell.world.UnderMarket.exists(w,site));
        if(!Deepwell.inside(w)||!here||!site.present()||!SiteUse.intact(w,site.marker(),Stratum.CITY)){
            p.sendMessage(Text.translatable("deepwell.plan.where"),true);
            return false;
        }
        var plan=sketch(site,dev.deepwell.world.UnderMarket.exists(w,site));
        if(!VillageLives.room(p,plan,1))return true;
        if(!p.isCreative())paper.decrement(1);
        p.getInventory().offerOrDrop(plan);
        p.sendMessage(Text.translatable("deepwell.plan.drawn"),true);
        return true;
    }

    @Override public TypedActionResult<ItemStack> use(World world,PlayerEntity user,Hand hand){
        var stack=user.getStackInHand(hand);
        var place=read(stack);
        if(world.isClient){
            if(place!=null)open.accept(place,stack.getNbt().getCompound(KEY).getBoolean("Lower"));
        }else if(place==null)user.sendMessage(Text.translatable("deepwell.plan.where"),true);
        return TypedActionResult.success(stack,world.isClient);
    }
}
