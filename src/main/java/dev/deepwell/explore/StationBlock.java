package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.world.Stratum;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class StationBlock extends Block {
    private static final MapCodec<StationBlock> CODEC = createCodec(StationBlock::new);
    public StationBlock(Settings settings) { super(settings); }
    @Override public MapCodec<StationBlock> getCodec() { return CODEC; }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        if (this == Catalog.BOX) return createCuboidShape(1,0,2,15,15,14);
        if (this == Catalog.BELL) return createCuboidShape(0,0,0,16,16,16);
        return createCuboidShape(0,0,0,16,14,16);
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity user, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND || !user.canModifyBlocks()) return ActionResult.PASS;
        if (!(user instanceof ServerPlayerEntity player)) return ActionResult.SUCCESS;
        boolean success;
        if (this == Catalog.BENCH && player.getMainHandStack().isDamageable()){
            examine(player,pos.toImmutable());
            return ActionResult.CONSUME;
        }
        if (this == Catalog.BENCH) success = appraise(player);
        else if (this == Catalog.SCALE) success = player.getMainHandStack().isOf(Items.PAPER)
                ? VillageMap.copy(player,pos,true) : barter(player);
        else if (this == Catalog.BOX) success = receive(player);
        else return ActionResult.CONSUME; // An old calling bell is inert.
        if (success) {
            var server = player.getServerWorld();
            server.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                    SoundCategory.BLOCKS, 1.3f, 1.1f);
            server.spawnParticles(ParticleTypes.END_ROD, pos.getX()+.5, pos.getY()+1.15, pos.getZ()+.5, 15,.26,.25,.26,.04);
        }
        return ActionResult.CONSUME;
    }

    /** Sneak-using a held item skips the block in vanilla. Keep appraisal
     * a regular use, then get consent before marking an ordinary tool. */
    private static void examine(ServerPlayerEntity p,BlockPos at){
        var held=p.getMainHandStack();
        if(ItemTrail.seal(held)!=null){
            ItemTrail.touch(p,held);
            var lines=new java.util.ArrayList<Text>();
            ItemTrail.tooltip(held,lines);
            for(var line:lines)p.sendMessage(line,false);
            return;
        }
        if(p.isCreative()||held.getCount()!=1){hint(p,"bench");return;}
        var w=p.getServerWorld();var expected=held.copy();
        ChoiceBoard.open(p,"engrave",()->p.getBlockPos().getSquaredDistance(at)<=36
                &&w.getBlockState(at).isOf(Catalog.BENCH)&&p.canModifyBlocks()&&w.canPlayerModifyAt(p,at),b->{
            b.put(4,expected);
            b.hint(6,Items.PAPER,ChoiceBoard.label("ink.where"));
            b.choose(11,Items.FEATHER,ChoiceBoard.label("ink.ask",expected.getName()),ChoiceBoard.label("ink.name"),()->{
                if(!ItemStack.areEqual(expected,p.getMainHandStack())||!ItemTrail.inscribe(p,p.getMainHandStack())){
                    VillageLives.say(p,"moved");return;
                }
                p.getInventory().markDirty();
                VillageLives.say(p,"signed");
                w.playSound(null,at,SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.BLOCKS,.7f,1.15f);
            });
        });
    }
    private static boolean hint(ServerPlayerEntity player, String key, Object... args) {
        player.sendMessage(Text.translatable("deepwell.station." + key, args), true);
        return false;
    }
    private static void consume(ServerPlayerEntity player, ItemStack stack, int count) {
        if (!player.isCreative()) stack.decrement(count);
    }

    public static boolean appraise(ServerPlayerEntity player) {
        var stack = player.getMainHandStack();
        var off = player.getOffHandStack();
        Relic relic;
        if (stack.isOf(Catalog.SEALED)) {
            boolean invert = off.isOf(Content.ECHO);
            relic = FindItem.result(stack,invert);

        } else if (stack.isOf(Catalog.relic(Relic.LIFE_STONE))) {
            if (!off.isOf(Catalog.WHISTLES.get(3))) return hint(player, "black");
            if(!WhistleItem.answers(stack,player))return hint(player,"owner");
            var whistle=WhistleItem.attune(player);
            if(!VillageLives.room(player,whistle,1))return false;
            ItemTrail.carry(player,stack,whistle);
            Folio.get(player.getServerWorld()).identify(player.getUuid(),Relic.LIFE_STONE);
            consume(player, stack, 1);
            player.getInventory().offerOrDrop(whistle);
            hint(player, "bound", player.getName());
            return true;
        } else if (stack.getItem() instanceof RelicItem found && found.relic != Relic.ABYSS_CROWN) {
            if(VillageBook.of(player).lost(VillageBook.MEMORY)){
                VillageLives.say(player,"result.16");return false;
            }
            boolean fresh = Folio.get(player.getServerWorld()).identify(player.getUuid(), found.relic);
            hint(player, fresh ? "new" : "known", stack.getName());
            return fresh;

        } else return hint(player, "bench");
        ItemStack output = relic==Relic.LIFE_STONE ? WhistleItem.stone(player) : new ItemStack(Catalog.relic(relic));
        if(!VillageLives.room(player,output,1))return false;
        ItemTrail.carry(player,stack,output);
        if(off.isOf(Content.ECHO))consume(player,off,1);
        consume(player, stack, 1);
        boolean fresh = Folio.get(player.getServerWorld()).identify(player.getUuid(), relic);
        if(VillageBook.of(player).lost(VillageBook.MEMORY))VillageLives.say(player,"result.16");
        else hint(player, fresh ? "new" : "known", output.getName());
        player.getInventory().offerOrDrop(output);
        return true;
    }

    public static boolean barter(ServerPlayerEntity player) {
        if (!Deepwell.inside(player.getWorld()) || Stratum.at(player.getBlockY()) != Stratum.CITY) return hint(player,"city");
        if(!dev.deepwell.ruins.SiteUse.settled(player))return false;
        ItemStack stack = player.getMainHandStack();
        if(stack.isOf(Catalog.relic(Relic.LIFE_STONE)))return hint(player,"personal");
        if (stack.getItem() instanceof RelicItem relic && relic.relic != Relic.ABYSS_CROWN) {
            if (!player.getOffHandStack().isEmpty()) return hint(player, "empty");
            consume(player, stack, 1);
            int count = relic.relic.worth();
            player.getInventory().offerOrDrop(new ItemStack(Catalog.PEARL, count));
            hint(player, "sold", count);
            return true;
        }
        if (!stack.isOf(Catalog.PEARL)) return hint(player, "scale");
        ItemStack token = player.getOffHandStack();
        int cost;
        Item goods;
        if (token.isOf(Items.STRING)) { cost = 1; goods = Catalog.SILK; }
        else if (token.isOf(Items.GLASS_BOTTLE)) { cost = 1; goods = Catalog.DEW; }
        else if (token.isOf(Items.BONE)) { cost = 2; goods = Catalog.SHELL; }
        else if (token.isEmpty()) { cost = 1; goods = Content.ECHO; }
        else return hint(player, "prices");
        if (stack.getCount() < cost) return hint(player, "cost", cost);
        consume(player, stack, cost);
        player.getInventory().offerOrDrop(new ItemStack(goods));
        hint(player, "bought", goods.getName(), cost);
        return true;
    }

    public static boolean receive(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        if (!world.getRegistryKey().equals(World.OVERWORLD)) return hint(player, "surface");
        if (!player.getMainHandStack().isEmpty()) return hint(player, "free");
        Folio book = Folio.get(world);
        long wait = book.waitTime(player.getUuid(), world.getTime());
        if (wait < 0) return hint(player, "none");
        if (wait > 0) return hint(player, "wait", (wait + 19) / 20);
        if (player.getInventory().getEmptySlot() < 0) return hint(player, "full");
        ItemStack cargo = book.collect(player.getUuid(), world.getTime());
        hint(player, "received", cargo.getName(), cargo.getCount(), book.pending(player.getUuid()));
        player.getInventory().offerOrDrop(cargo);
        return true;
    }
}
