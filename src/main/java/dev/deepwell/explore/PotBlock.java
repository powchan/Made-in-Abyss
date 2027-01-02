package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

public final class PotBlock extends Block {
    public static final IntProperty MEAL = IntProperty.of("meal", 0, 10);
    private static final MapCodec<PotBlock> CODEC = createCodec(PotBlock::new);
    public PotBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(MEAL, 0));
    }
    @Override public MapCodec<PotBlock> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) { builder.add(MEAL); }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return createCuboidShape(1,0,1,15,12,15);
    }

    private static int recipe(ItemStack stack) {
        if (stack.isOf(Catalog.FLOWER.asItem())) return 1;
        if (stack.isOf(Catalog.SALT)) return 2;
        if (stack.isOf(Catalog.SHELL)) return 3;
        return 0;
    }
    private static Item side(int meal) {
        return switch (meal) { case 1 -> Catalog.DEW; case 2 -> Items.BEEF; default -> Catalog.BERRY; };
    }
    private static Item result(int meal) {
        return switch (meal) { case 4 -> Catalog.HERB_SOUP; case 5 -> Catalog.SALT_STEW; default -> Catalog.CRAB_POT; };
    }
    private static boolean heated(WorldView world, BlockPos pos) {
        return HeatStone.heated(world.getBlockState(pos.down()));
    }

    // IDs 0..6 are persistent in old saves. The sequential fish soup uses
    // one new ID per step. It has no attached inventory or background ticker.
    static final int STOCK=7, SIMMER=8, MISO=9, SOUP=10;
    private static boolean cooking(int meal){return meal>0&&meal<4||meal==STOCK;}
    private static boolean ready(int meal){return meal>=4&&meal<=6||meal==SOUP;}
    private static void hint(PlayerEntity p,String key){
        p.sendMessage(Text.translatable("deepwell.pot."+key),true);
    }
    private String start(World w, BlockPos pos, BlockState state, PlayerEntity p, int meal){
        if(!w.setBlockState(pos,state.with(MEAL,meal)))return "wait";
        if(!p.isCreative()){
            p.getMainHandStack().decrement(1);
            p.getOffHandStack().decrement(1);
        }
        w.scheduleBlockTick(pos,this,160);
        w.playSound(null,pos,SoundEvents.ITEM_BUCKET_EMPTY,SoundCategory.BLOCKS,.65f,1f);
        return meal==STOCK?"stock":"start";
    }
    private static String season(World w, BlockPos pos, BlockState state, PlayerEntity p, boolean hot){
        int meal=state.get(MEAL);
        var stack=p.getMainHandStack();
        if(meal==SIMMER&&!hot)return "rewarm";
        if(meal==MISO&&hot)return "put_out";
        if(!stack.isOf(meal==SIMMER?Catalog.MISO:Catalog.SAINONA.asItem()))return meal==SIMMER?"dissolve":"green";
        if(!w.setBlockState(pos,state.with(MEAL,meal+1)))return "wait";
        if(!p.isCreative())stack.decrement(1);
        w.playSound(null,pos,SoundEvents.BLOCK_BREWING_STAND_BREW,SoundCategory.BLOCKS,.7f,meal==SIMMER?.85f:1.35f);
        return meal==SIMMER?"put_out":"serve";
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if(hand!=Hand.MAIN_HAND||!player.canModifyBlocks()||!world.canPlayerModifyAt(player,pos))return ActionResult.PASS;
        if(world.isClient)return ActionResult.SUCCESS;
        var stack=player.getMainHandStack();
        int meal=state.get(MEAL);
        if(ready(meal)){
            if(stack.isOf(Items.BOWL)){
                if(world.setBlockState(pos,state.with(MEAL,0))){
                    if(!player.isCreative())stack.decrement(1);
                    player.getInventory().offerOrDrop(new ItemStack(meal==SOUP?Catalog.RIKO_SOUP:result(meal)));
                    if(player instanceof net.minecraft.server.network.ServerPlayerEntity pupil)
                        dev.deepwell.wild.FieldPractice.lesson(pupil,2);
                    if(meal==SOUP){
                        player.getInventory().offerOrDrop(new ItemStack(Catalog.LIVER));
                        hint(player,"liver");
                    }
                }
            }else hint(player,meal==SOUP?"serve":"ready");
            return ActionResult.CONSUME;
        }
        boolean hot=heated(world,pos);
        String message;
        if(meal==SIMMER||meal==MISO)message=season(world,pos,state,player,hot);
        else if(!hot)message="cold";
        else if(meal!=0)message=meal==STOCK?"stock":"wait";
        else if(stack.isOf(Catalog.TROUT))message=player.getOffHandStack().isOf(Catalog.SPICE)?
                start(world,pos,state,player,STOCK):"fruit";
        else{
            int dish=recipe(stack);
            message=dish!=0&&player.getOffHandStack().isOf(side(dish))?start(world,pos,state,player,dish):"recipe";
        }
        hint(player,message);
        return ActionResult.CONSUME;
    }

    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        if (direction == Direction.DOWN && cooking(state.get(MEAL)) && HeatStone.heated(neighbor))
            world.scheduleBlockTick(pos, this, 160);
        return state;
    }
    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int meal = state.get(MEAL);
        if (cooking(meal) && heated(world, pos)) {
            world.setBlockState(pos, state.with(MEAL, meal==STOCK?SIMMER:meal + 3));
            world.playSound(null, pos, SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, .7f, 1.35f);
            world.spawnParticles(ParticleTypes.CLOUD, pos.getX()+.5, pos.getY()+1, pos.getZ()+.5, 8, .13,.15,.13,.02);
        }
    }
    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        int meal = state.get(MEAL);
        if (ready(meal) || meal > 0 && heated(world,pos))
            world.addParticle(ready(meal) ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.CLOUD, pos.getX()+.5,
                    pos.getY()+.95, pos.getZ()+.5, 0,.035,0);
    }
    @Override public boolean hasComparatorOutput(BlockState state) { return true; }
    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        int meal=state.get(MEAL);
        return ready(meal)?15:meal==SIMMER?8:meal==MISO?12:meal==0?0:4;
    }
}
