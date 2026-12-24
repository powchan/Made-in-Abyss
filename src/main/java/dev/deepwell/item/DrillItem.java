package dev.deepwell.item;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorBlock;
import dev.deepwell.block.AnchorEntity;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class DrillItem extends ExplorerItem {
    public DrillItem(Settings settings) { super(settings); }

    @Override public ActionResult useOnBlock(ItemUsageContext ctx) {
        World world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        var user = ctx.getPlayer();
        if (user == null) return ActionResult.PASS;
        boolean seal = world.getBlockState(pos).isOf(Content.GATE) && user.isSneaking();
        if (!world.getRegistryKey().equals(World.OVERWORLD) || (!seal && !world.getBlockState(pos).isOf(Blocks.BEDROCK))) {
            if (!world.isClient) user.sendMessage(Text.translatable("deepwell.drill.target"), true);
            return ActionResult.FAIL;
        }
        if (!(world instanceof ServerWorld server) || !(user instanceof ServerPlayerEntity player)) return ActionResult.SUCCESS;
        if (!player.canModifyBlocks() || !player.canModifyAt(world, pos) || !world.getWorldBorder().contains(pos))
            return ActionResult.FAIL;
        if (seal) return AnchorBlock.seal(server, pos, player);
        if (server.getServer().getWorld(Deepwell.ABYSS) == null) {
            user.sendMessage(Text.translatable("deepwell.gate.unavailable"), false);
            return ActionResult.FAIL;
        }
        // Replace in one operation. No mining action, loot roll or air gap to the void.
        if (!server.setBlockState(pos, Content.GATE.getDefaultState(), Block.NOTIFY_ALL)) return ActionResult.FAIL;
        if (!(server.getBlockEntity(pos) instanceof AnchorEntity gate)) {
            server.setBlockState(pos, Blocks.BEDROCK.getDefaultState(), Block.NOTIFY_ALL);
            return ActionResult.FAIL;
        }
        gate.pair(null, player.getUuid());
        ctx.getStack().damage(1, player, p -> p.sendToolBreakStatus(ctx.getHand()));
        server.playSound(null, pos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 0.4f, 0.75f);
        server.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX()+.5,pos.getY()+1.1,pos.getZ()+.5,26,.4,.2,.4,.15);
        player.sendMessage(Text.translatable("deepwell.gate.ready"), true);
        return ActionResult.CONSUME;
    }
}
