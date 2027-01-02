package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.util.function.Consumer;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A recording travels with the item. Only an explicit use
 * samples terrain. Playback has no dependencies on the original dimension.
 */
public final class MemoryItem extends ExplorerItem {
    public static Consumer<Frame> playback=frame->{};
    public record Frame(BlockPos at,byte[] pixels,boolean surface){}
    private static final String KEY="DeepwellExposure";
    public MemoryItem(){super(new Settings().maxCount(1).rarity(Rarity.RARE));}

    private static void say(ServerPlayerEntity p,String key,Object... args){
        p.sendMessage(Text.translatable("deepwell.memory."+key,args),true);
    }
    public static BlockPos pack(Landmark frame){return frame.point(-54,-276,12);}
    public static void readCase(ServerWorld w,ServerPlayerEntity p,BlockPos pos) {
        if(Stratum.at(pos.getY())==Stratum.CITY){
            long seed=Surveyor.seed(w);
            var f=Transect.frame(seed,new Landform(seed),Stratum.CITY);
            int mouth=Landmark.forCell(seed,new Landform(seed),0,0,Stratum.CITY).y();
            if(pos.equals(ClockMeadow.fork(f,mouth))){
                say(p,"towers",ClockMeadow.first(f).toShortString());
                return;
            }
            if(pos.equals(ClockMeadow.first(f))){
                say(p,"further",ClockMeadow.second(f).toShortString());
                return;
            }
            if(pos.equals(ClockMeadow.second(f))){
                say(p,"meadow",f.point(-63,-276,0).toShortString());
                return;
            }
            if(pos.equals(f.point(52,-224,8))){
                say(p,"directions",f.point(-63,-276,0).toShortString());
                return;
            }
            if(pos.equals(f.point(-63,-276,0))){
                say(p,"trail",pack(f).toShortString());
                return;
            }
            if(pos.equals(pack(f))){
                if(!p.canModifyBlocks() || !w.canPlayerModifyAt(p,pos))return;
                if(!Folio.get(w).recoverMemory(p.getUuid())){say(p,"empty");return;}
                p.getInventory().offerOrDrop(new ItemStack(Catalog.RECORDER));
                w.playSound(null,pos,SoundEvents.ITEM_BOOK_PAGE_TURN,SoundCategory.BLOCKS,.74f,.58f);
                say(p,"find");
                return;
            }
        }
        p.sendMessage(Text.translatable("deepwell.expedition."+
                (Stratum.at(pos.getY())==Stratum.GOBLETS?"garden":pos.getY()<-254?"camp":"ruins")),true);
    }

    public static Frame read(ItemStack stack){
        if(!stack.isOf(Catalog.RECORDER) || !stack.hasNbt())return null;
        var data=stack.getNbt().getCompound(KEY);
        byte[] pixels=data.getByteArray("View");
        if(pixels.length!=Pinhole.SIZE || !data.contains("Origin",4))return null;
        BlockPos at=BlockPos.fromLong(data.getLong("Origin"));
        boolean top=data.getBoolean("Surface");
        if(top?at.getY()<-2032||at.getY()>2031:at.getY()<Stratum.MIN_Y||at.getY()>=Stratum.TOP)return null;
        return new Frame(at,pixels,top);
    }
    public static boolean surface(ItemStack item){
        var frame=read(item);return frame!=null&&frame.surface();
    }
    /** Copy the exposure, not the donor's components. A matching historical
     * seal means a single memory cannot be sold twice as a new discovery. */
    static boolean remember(ServerPlayerEntity p,ItemStack picture,ItemStack blank){
        var f=read(picture);
        if(f==null||!blank.isOf(Catalog.RECORDER)||read(blank)!=null||blank==picture)return false;
        ItemTrail.touch(p,picture);
        ItemTrail.carry(p,picture,blank);
        save(blank,f.at(),f.pixels().clone(),f.surface());
        return true;
    }
    private static void save(ItemStack stack,BlockPos pos,byte[] pixels,boolean surface) {
        var frame=new NbtCompound();
        frame.putLong("Origin",pos.asLong());
        frame.putByteArray("View",pixels);
        if(surface)frame.putBoolean("Surface",true);
        stack.getOrCreateNbt().put(KEY,frame);
    }

    /** A one-use, bounded cache. Each position is checked at most once.
     * A missing chunk terminates the ray rather than requesting a ticket. */
    private static final class Relief implements Pinhole.Scene {
        private static final int R=Pinhole.LIMIT, SIDE=2*R+1;
        final ServerWorld world;
        final BlockPos.Mutable cursor=new BlockPos.Mutable();
        final short[] samples=new short[SIDE*SIDE*SIDE];
        final int left,bottom,front;
        Relief(ServerWorld world,BlockPos eye){
            this.world=world;
            left=eye.getX()-R;bottom=eye.getY()-R;front=eye.getZ()-R;
        }
        @Override public int at(int x,int y,int z) {
            if(y<world.getBottomY()||y>=world.getTopY())return -1;
            int u=x-left,v=y-bottom,w=z-front;
            if(u<0||v<0||w<0||u>=SIDE||v>=SIDE||w>=SIDE)return -1;
            int idx=(v*SIDE+w)*SIDE+u;
            int cached=samples[idx];
            if(cached!=0)return cached-2;
            cursor.set(x,y,z);
            if(!world.isChunkLoaded(cursor)){samples[idx]=1;return -1;}
            var state=world.getBlockState(cursor);
            int color=0;
            if(!state.isAir() && !state.isOf(Blocks.GLASS) && !state.isOf(Blocks.GLASS_PANE)){
                color=state.getMapColor(world,cursor).id;
                if(color==0)color=6;
                if(state.isOf(Catalog.ROPE))color|=state.get(RopeBlock.GUIDED)?Pinhole.CABIN:Pinhole.ROPE;
                else if(state.isOf(Blocks.CHAIN))color|=Pinhole.CHAIN;
                else if(state.getBlock() instanceof net.minecraft.block.CarpetBlock)color|=Pinhole.CARPET;
                else if(state.getBlock() instanceof net.minecraft.block.SlabBlock)
                    color|=switch(state.get(net.minecraft.block.SlabBlock.TYPE)){
                        case BOTTOM->Pinhole.SLAB;
                        case TOP->Pinhole.TOP;
                        default->0;
                    };
            }
            samples[idx]=(short)(color+2);
            return color;
        }
    }

    @Override public TypedActionResult<ItemStack> use(World level, PlayerEntity user, Hand hand) {
        ItemStack stack=user.getStackInHand(hand);
        if(hand!=Hand.MAIN_HAND)return TypedActionResult.pass(stack);
        boolean record=user.isSneaking();
        var previous=read(stack);
        if(level.isClient){
            if(!record&&previous!=null)playback.accept(previous);
            return TypedActionResult.success(stack,true);
        }
        if(!(user instanceof ServerPlayerEntity p)||p.isSpectator())return TypedActionResult.fail(stack);
        if(!record){
            if(previous==null)say(p,"blank");
        }else if(!Deepwell.inside(level)&&!level.getRegistryKey().equals(World.OVERWORLD))say(p,"outside");
        else if(!Deepwell.inside(level)&&previous!=null&&!previous.surface())VillageLives.say(p,"borrowed");
        else if(previous!=null && !p.getOffHandStack().isOf(Items.PAPER))say(p,"protect");
        else if(p.hasStatusEffect(Catalog.NUMB))say(p,"blind");
        else if(!p.getItemCooldownManager().isCoolingDown(this)){
            var eye=p.getEyePos();
            var pos=p.getBlockPos();
            var w=p.getServerWorld();
            p.getItemCooldownManager().set(this,60);
            byte[] image=Pinhole.expose(new Relief(w,new BlockPos(pos.getX(),(int)Math.floor(eye.y),pos.getZ())),eye.x,eye.y,eye.z,p.getYaw(),p.getPitch());
            boolean scene=false;
            for(byte pixel:image)if(pixel!=0){scene=true;break;}
            if(!scene){say(p,"far");return TypedActionResult.consume(stack);}
            save(stack,pos,image,!Deepwell.inside(level));
            ItemTrail.touch(p,stack);
            w.playSound(null,pos,SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT,SoundCategory.PLAYERS,.7f,1.46f);
            say(p,"written",pos.toShortString());
        }
        return TypedActionResult.consume(stack);
    }
}
