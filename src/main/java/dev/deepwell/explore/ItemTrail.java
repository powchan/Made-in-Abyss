package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.world.Stratum;
import java.util.List;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import static dev.deepwell.explore.ChoiceBoard.label;

/** A bounded provenance label. The first explorer, first find, deepest visit
 * and one repair survive a change of owner. Selling or passing it back and
 * forth can never increase its worth without bound. */
public final class ItemTrail {
    private ItemTrail(){}
    private static final String KEY="DeepwellTrail";
    private static NbtCompound read(ItemStack stack){
        return stack.hasNbt()&&stack.getNbt().contains(KEY,10)?stack.getNbt().getCompound(KEY):null;
    }
    private static int depth(ServerPlayerEntity p){
        return Deepwell.inside(p.getWorld())?Stratum.at(p.getBlockY()).ordinal()+1:0;
    }
    private static NbtCompound birth(ServerPlayerEntity p){
        var tag=new NbtCompound();
        tag.putUuid("Seal",UUID.randomUUID());
        tag.putUuid("Bearer",VillageBook.identity(p));
        tag.putString("First",p.getName().getString());
        tag.putLong("Day",p.getWorld().getTime()/24000);
        tag.putInt("Depth",depth(p));
        return tag;
    }
    private static void write(ItemStack item,NbtCompound trail){
        item.getOrCreateNbt().put(KEY,trail);
    }
    /** The earth on an unexamined object records its source, but not a price. */
    public static ItemStack dug(ServerPlayerEntity who,ItemStack result,BlockPos pos,Stratum layer){
        var trail=birth(who);
        trail.putInt("Layer",layer.ordinal()+1);
        trail.putLong("Place",pos.asLong());
        write(result,trail);
        return result;
    }
    public static void carry(ServerPlayerEntity who,ItemStack old,ItemStack result){
        var orig=read(old);
        var trail=orig==null?birth(who):orig.copy();
        trail.putString("Worked",who.getName().getString());
        write(result,trail);
        touch(who,result);
    }
    public static UUID seal(ItemStack item){
        var tag=read(item);
        return tag!=null&&tag.containsUuid("Seal")?tag.getUuid("Seal"):null;
    }
    /** Ordinary tools are inscribed only by request at the workbench. */
    public static boolean inscribe(ServerPlayerEntity p,ItemStack item){
        if(item.isEmpty()||!item.isDamageable()||item.getCount()!=1||read(item)!=null||p.isCreative())return false;
        write(item,birth(p));touch(p,item);
        return true;
    }
    public static void touch(ServerPlayerEntity who,ItemStack item){
        if(item.isEmpty()||item.getCount()!=1||who.isCreative()||who.isSpectator())return;
        var type=item.getItem();
        if(!(type instanceof WhistleItem || type instanceof RelicItem || type instanceof MemoryItem || item.isDamageable()))return;
        var old=read(item);
        int layer=depth(who);
        if(old==null&&(layer==0||item.isDamageable()&&!(type instanceof RelicItem)))return;
        UUID id=VillageBook.identity(who);
        boolean given=old!=null&&old.containsUuid("Bearer")&&!id.equals(old.getUuid("Bearer"));
        int wear=item.isDamageable()?item.getDamage():0;
        if(old!=null&&!given&&layer<=old.getInt("Depth")&&(old.getBoolean("Mended")||
                wear==old.getInt("Wear")||wear>old.getInt("Wear")&&wear-old.getInt("Wear")<4))return;
        var trail=old==null?birth(who):old.copy();
        if(given){
            trail.putUuid("Bearer",id);trail.putBoolean("Passed",true);
            trail.putString("Next",who.getName().getString());
        }
        if(wear<trail.getInt("Wear"))trail.putBoolean("Mended",true);
        trail.putInt("Wear",wear);
        if(layer>trail.getInt("Depth"))trail.putInt("Depth",layer);
        write(item,trail);
    }
    static void repair(ServerPlayerEntity p,ItemStack item){
        var tag=read(item);
        if(tag==null)return;
        var trail=tag.copy();
        trail.putBoolean("Mended",true);trail.putInt("Wear",item.getDamage());
        trail.putString("Worked",p.getName().getString());
        write(item,trail);
    }
    static void sounded(ServerPlayerEntity p,ItemStack item){
        touch(p,item);
        if(depth(p)!=7||p.isCreative()||p.isSpectator()||!(item.getItem() instanceof WhistleItem))return;
        var prior=read(item);
        if(prior==null||prior.getBoolean("Sang"))return;
        var now=prior.copy();now.putBoolean("Sang",true);write(item,now);
    }
    static int restitution(ItemStack item){
        var tag=read(item);
        if(tag==null)return 2;
        if(tag.getBoolean("Snag"))return 0;
        return 2+(tag.getBoolean("Mended")?1:0)+(tag.getBoolean("Passed")?1:0);
    }
    static void snagged(ItemStack item){
        var tag=read(item).copy();tag.putBoolean("Snag",true);write(item,tag);
    }
    public static Relic privateRelic(int role){
        return switch(role){
            case 1->Relic.SUN_SPHERE;case 2->Relic.GHOST_SEEK;case 3->Relic.IRON_SHEARS;
            case 4->Relic.WATER_CUP;case 5->Relic.WEATHER_VANE;case 6->Relic.GOLD_SHAKER;
            default->throw new IllegalArgumentException("No house for "+role);
        };
    }
    public static ItemStack keepsake(int role,ServerPlayerEntity p){
        var stack=new ItemStack(Catalog.relic(privateRelic(role)));
        var trail=birth(p);
        trail.putInt("Stall",role);
        write(stack,trail);
        return stack;
    }
    public static boolean desires(int wish,ItemStack item){
        if(item.isEmpty())return false;
        var trail=read(item);
        return switch(wish){
            case 1->MemoryItem.surface(item);
            case 2->item.isOf(net.minecraft.item.Items.WRITTEN_BOOK);
            case 3->item.getItem() instanceof WhistleItem&&trail!=null&&trail.getInt("Depth")==7&&trail.getBoolean("Sang");
            case 4->trail!=null&&trail.getBoolean("Passed");
            case 5->item.isOf(Catalog.FRUIT);
            case 6->item.getItem() instanceof RelicItem&&trail!=null&&trail.contains("Place",4);
            default->false;
        };
    }
    public static int offer(int wish,ItemStack stack){
        if(!desires(wish,stack))return 0;
        var tag=read(stack);
        int base=switch(wish){case 1->10;case 2->7;case 3->18;case 4->9;case 5->5;default->11;};
        if(tag!=null){
            if(tag.getBoolean("Mended"))base+=4;
            if(tag.getBoolean("Passed")&&wish!=4)base+=2;
            if(tag.getInt("Depth")==7&&wish!=3)base+=3;
        }
        return base;
    }
    public static void tooltip(ItemStack item,List<Text> lines){
        var tag=read(item);if(tag==null)return;
        int layer=tag.getInt("Layer");
        if(layer>0&&layer<=7&&tag.contains("Place",4)){
            lines.add(label("origin",Stratum.values()[layer-1].numeral,BlockPos.fromLong(tag.getLong("Place")).toShortString()).copy().formatted(Formatting.DARK_AQUA));
        }
        int seller=tag.getInt("Stall");
        if(seller>0&&seller<=VillageBook.GUESTS){
            lines.add(label("private.from",label("name."+seller)).copy().formatted(Formatting.GOLD));
            lines.add(label("private.story."+seller).copy().formatted(Formatting.DARK_AQUA));
        }
        lines.add(label("first",tag.getString("First"),tag.getLong("Day")+1).copy().formatted(Formatting.GRAY));
        if(tag.contains("Worked"))lines.add(label("maker",tag.getString("Worked")).copy().formatted(Formatting.GRAY));
        if(tag.getBoolean("Passed"))lines.add(label("given",tag.getString("Next")).copy().formatted(Formatting.YELLOW));
        if(tag.getBoolean("Sang"))lines.add(label("sang").copy().formatted(Formatting.AQUA));
        if(tag.getBoolean("Snag"))lines.add(label("loan.mark").copy().formatted(Formatting.AQUA));
        if(tag.getBoolean("Mended"))lines.add(label("mended").copy().formatted(Formatting.YELLOW));
        int d=tag.getInt("Depth");
        if(d>0&&d<=7)lines.add(label("deep",Stratum.values()[d-1].numeral).copy().formatted(Formatting.AQUA));
    }
}
