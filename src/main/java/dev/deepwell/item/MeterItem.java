package dev.deepwell.item;

import dev.deepwell.Deepwell;
import dev.deepwell.field.Survey;
import dev.deepwell.field.Expeditions;
import dev.deepwell.explore.Folio;
import dev.deepwell.explore.Catalog;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class MeterItem extends ExplorerItem {
    public MeterItem(Settings settings) { super(settings); }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        if (player instanceof ServerPlayerEntity server) operate(server, null, null);
        return TypedActionResult.success(player.getStackInHand(hand), world.isClient);
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getPlayer() instanceof ServerPlayerEntity player)
            operate(player, context.getBlockPos(), context.getBlockPos().offset(context.getSide()));
        return ActionResult.success(context.getWorld().isClient);
    }

    private void operate(ServerPlayerEntity player, BlockPos pos, BlockPos sample) {
        if (player.isSneaking()) {
            var buf = PacketByteBufs.create();
            var cfg = Expeditions.config();
            buf.writeFloat((float)cfg.freeRise);
            buf.writeFloat((float)cfg.strainPerPulse);
            buf.writeFloat(cfg.restTicks / 20f);
            var folio = Folio.get(player.getServerWorld());
            buf.writeInt(folio.known(player.getUuid()));
            buf.writeInt(folio.visited(player.getUuid()));
            buf.writeInt(folio.pending(player.getUuid()));
            buf.writeBoolean(true);
            ServerPlayNetworking.send(player, Deepwell.GUIDE, buf);
            return;
        }
        if (player.hasStatusEffect(Catalog.NUMB)) {
            player.sendMessage(Text.translatable("deepwell.curse.sea"),true);
            return;
        }
        player.getItemCooldownManager().set(this, 8);
        if(player.getMainHandStack().isOf(this)&&player.getOffHandStack().isOf(net.minecraft.item.Items.CLOCK)){
            var book=Folio.get(player.getServerWorld());
            player.sendMessage(book.report(player.getUuid()),false);
            return;
        }
        Survey.scan(player, sample == null ? player.getBlockPos() : sample);
    }
}
