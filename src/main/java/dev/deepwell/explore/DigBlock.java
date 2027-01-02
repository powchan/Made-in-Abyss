package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import dev.deepwell.Content;
import dev.deepwell.world.Stratum;
import net.minecraft.block.*;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Both brush progress and the vein's phase survive chunk unload without a block entity. */
public final class DigBlock extends Block {
    public static final IntProperty DUST = IntProperty.of("dust", 0, 2);
    // Zero is also the fallback when upgrading block states saved without this property.
    public static final IntProperty DEPOSIT = IntProperty.of("deposit", 0, 3);
    public static final BooleanProperty MOON = BooleanProperty.of("moon");
    private final Stratum layer;
    public DigBlock(Stratum layer) {
        this(Settings.create().strength(1.7f).sounds(BlockSoundGroup.SUSPICIOUS_GRAVEL)
                .pistonBehavior(PistonBehavior.BLOCK).luminance(s -> 3 + 3 * s.get(DUST)), layer);
    }
    private DigBlock(Settings settings, Stratum layer) {
        super(settings);
        this.layer = layer;
        setDefaultState(getDefaultState().with(DUST, 0).with(MOON, false).with(DEPOSIT,0));
    }
    @Override public MapCodec<DigBlock> getCodec() { return createCodec(s -> new DigBlock(s, layer)); }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) { builder.add(DUST, MOON, DEPOSIT); }

    public static Item byproduct(Stratum layer) {
        return switch (layer) {
            case RIM -> Catalog.SHARD;
            case FOREST -> Catalog.FLUFF;
            case FAULT -> Catalog.SILK;
            case GOBLETS -> Catalog.DEW;
            case SEA -> Catalog.SALT;
            case CITY -> Catalog.PEARL;
            case VORTEX -> Content.STAR;
        };
    }

    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack tool = player.getStackInHand(hand);
        if (!tool.isOf(Items.BRUSH)) {
            if (!tool.isEmpty()) return ActionResult.PASS;
            if (!world.isClient) player.sendMessage(Text.translatable("deepwell.dig.hint"), true);
            return ActionResult.success(world.isClient);
        }
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ActionResult.FAIL;
        if (!(world instanceof ServerWorld server)) return ActionResult.SUCCESS;
        if (player.getItemCooldownManager().isCoolingDown(Items.BRUSH)) return ActionResult.CONSUME;
        int step = state.get(DUST) + 1;
        if (!server.setBlockState(pos, step == 3 ? Blocks.GRAVEL.getDefaultState() : state.with(DUST, step))) return ActionResult.FAIL;
        player.getItemCooldownManager().set(Items.BRUSH, 7);
        var p = hit.getPos();
        server.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, state), p.x, p.y, p.z, 12, .18,.15,.18,.06);
        server.playSound(null, pos, step == 3 ? SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME : SoundEvents.ITEM_BRUSH_BRUSHING_GRAVEL,
                SoundCategory.BLOCKS, 1, .8f + step * .16f);
        if (step == 3) {
            tool.damage(1, player, who -> who.sendToolBreakStatus(hand));
            player.getInventory().offerOrDrop(ItemTrail.dug((net.minecraft.server.network.ServerPlayerEntity)player,FindItem.seal(layer, state.get(MOON), state.get(DEPOSIT)),pos,layer));
            player.getInventory().offerOrDrop(new ItemStack(byproduct(layer), layer == Stratum.VORTEX ? 1 : 2));
            server.spawnParticles(ParticleTypes.END_ROD, p.x, p.y+.2,p.z, 15,.25,.25,.25,.03);
        }
        player.sendMessage(step == 3 ? Text.translatable("deepwell.dig.finish", Text.translatable(layer.key()))
                : Text.translatable("deepwell.dig.step", step), true);
        return ActionResult.CONSUME;
    }
}
