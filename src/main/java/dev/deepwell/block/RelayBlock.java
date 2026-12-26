package dev.deepwell.block;

import com.mojang.serialization.MapCodec;
import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.field.Survey;
import java.util.List;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class RelayBlock extends HorizontalFacingBlock implements BlockEntityProvider {
    public static final BooleanProperty POWERED = Properties.POWERED;
    private static final MapCodec<RelayBlock> REGULAR = createCodec(s -> new RelayBlock(s, false));
    private static final MapCodec<RelayBlock> TALL = createCodec(s -> new RelayBlock(s, true));
    private static final VoxelShape SHAPE = VoxelShapes.union(
            createCuboidShape(1, 0, 1, 15, 3, 15), createCuboidShape(3, 3, 3, 13, 12, 13),
            createCuboidShape(1, 12, 1, 15, 15, 15));
    private final boolean tall;

    public static Settings settings() {
        return Settings.create().nonOpaque().strength(1.25f, 6).sounds(BlockSoundGroup.COPPER)
                .pistonBehavior(PistonBehavior.BLOCK).luminance(s -> s.get(POWERED) ? 1 : 11);
    }

    public RelayBlock(Settings settings, boolean tall) {
        super(settings);
        this.tall = tall;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(POWERED, false));
    }

    public boolean tall() { return tall; }
    @Override protected MapCodec<RelayBlock> getCodec() { return tall ? TALL : REGULAR; }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new RelayEntity(pos, state); }

    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) {
        builder.add(FACING,POWERED);
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING,ctx.getHorizontalPlayerFacing())
                .with(POWERED,false);
    }

    @Override public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override public BlockState mirror(BlockState state, BlockMirror mirror) {
        return rotate(state, mirror.getRotation(state.get(FACING)));
    }

    @Override public void appendTooltip(ItemStack stack, BlockView view, List<Text> tip, TooltipContext context) {
        tip.add(Text.translatable(getTranslationKey()+".tip").formatted(Formatting.AQUA));
    }
}
