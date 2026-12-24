package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.world.Stratum;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public final class BalloonItem extends ExplorerItem {
    public BalloonItem() { super(new Settings().maxCount(8)); }

    @Override public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        if (!(entity instanceof PlayerEntity recipient) || hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (!user.getWorld().isClient) {
            if (!recipient.isSneaking() || recipient.isSpectator()) {
                user.sendMessage(Text.translatable("deepwell.mail.consent"), true);
            } else {
                stack.getOrCreateNbt().putUuid("To", recipient.getUuid());
                stack.getOrCreateNbt().putString("Addressee", recipient.getName().getString());
                user.sendMessage(Text.translatable("deepwell.mail.address", recipient.getName()), true);
                recipient.sendMessage(Text.translatable("deepwell.mail.accepted", user.getName()), true);
            }
        }
        return ActionResult.success(user.getWorld().isClient);
    }
    @Override public void appendTooltip(ItemStack stack, World world, List<Text> lines, TooltipContext context) {
        super.appendTooltip(stack,world,lines,context);
        if (stack.hasNbt() && stack.getNbt().containsUuid("To"))
            lines.add(Text.translatable("deepwell.mail.address",stack.getNbt().getString("Addressee")).formatted(Formatting.AQUA));
    }
    private static TypedActionResult<ItemStack> reject(PlayerEntity user, String reason) {
        user.sendMessage(Text.translatable("deepwell.mail." + reason), true);
        return TypedActionResult.fail(user.getMainHandStack());
    }

    @Override public TypedActionResult<ItemStack> use(World level, PlayerEntity user, Hand hand) {
        ItemStack boat = user.getStackInHand(hand);
        if (hand != Hand.MAIN_HAND) return TypedActionResult.pass(boat);
        if (!(user instanceof ServerPlayerEntity player)) return TypedActionResult.success(boat, true);
        if (player.isSneaking()) {
            boat.removeSubNbt("To");
            boat.removeSubNbt("Addressee");
            player.sendMessage(Text.translatable("deepwell.mail.self"),true);
            return TypedActionResult.consume(boat);
        }
        ServerWorld world = player.getServerWorld();
        if (!Deepwell.inside(world)) return reject(player, "abyss");
        ItemStack cargo = player.getOffHandStack();
        if (cargo.isEmpty() || !cargo.getItem().canBeNested() || cargo.isOf(Items.BUNDLE) || cargo.isOf(this)
                || cargo.hasNbt() && (cargo.getNbt().contains("BlockEntityTag") || cargo.getNbt().getSizeInBytes() > 8192))
            return reject(player, "payload");
        for (int i = 1; i <= 6; i++) {
            var pos = player.getBlockPos().up(i);
            if (!world.isOutOfHeightLimit(pos) && !world.isAir(pos)) return reject(player, "roof");
        }
        UUID to = boat.hasNbt() && boat.getNbt().containsUuid("To") ? boat.getNbt().getUuid("To") : player.getUuid();
        int count = Math.min(16, cargo.getCount());
        int seconds = (Stratum.at(player.getBlockY()).ordinal() + 1) * 10;
        long delivery = world.getServer().getOverworld().getTime() + seconds * 20L;
        if (!Folio.get(world).post(to, cargo.copyWithCount(count), delivery)) return reject(player, "busy");
        player.sendMessage(Text.translatable("deepwell.mail.posted",cargo.getName(),count,seconds), true);
        if (!player.isCreative()) {
            cargo.decrement(count);
            boat.decrement(1);
        }
        player.getItemCooldownManager().set(this, 30);
        var effect = new BalloonEntity(Fauna.BALLOON,world);
        effect.setPosition(player.getX(), player.getY() + 1.7, player.getZ());
        world.spawnEntity(effect);
        world.playSound(null,player.getBlockPos(),SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH,SoundCategory.PLAYERS,.6f,.7f);
        return TypedActionResult.consume(boat);
    }
}
