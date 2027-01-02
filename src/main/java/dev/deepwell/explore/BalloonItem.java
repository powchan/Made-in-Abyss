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
        if(stack.hasNbt()&&stack.getNbt().containsUuid("Pilot"))
            lines.add(Text.translatable("deepwell.mail.special",stack.getNbt().getString("RiggedBy")).formatted(Formatting.GOLD));
        if (stack.hasNbt() && stack.getNbt().containsUuid("To"))
            lines.add(Text.translatable("deepwell.mail.address",stack.getNbt().getString("Addressee")).formatted(Formatting.AQUA));
    }
    private static TypedActionResult<ItemStack> reject(PlayerEntity user, String reason) {
        user.sendMessage(Text.translatable("deepwell.mail." + reason), true);
        return TypedActionResult.fail(user.getMainHandStack());
    }

    // Count the fixed framebuffer only for a valid exposure. Its provenance
    // and any other data still have the same budget as ordinary items.
    private static int budget(ItemStack cargo){
        return 8192+(MemoryItem.read(cargo)==null?0:Pinhole.SIZE);
    }
    public static boolean small(ServerWorld world,ItemStack cargo){
        if(cargo.isEmpty())return true;
        return cargo.getItem().canBeNested()&&!cargo.isOf(Items.BUNDLE)
                &&!(cargo.hasNbt() && (cargo.getNbt().contains("BlockEntityTag") || cargo.getNbt().getSizeInBytes() > budget(cargo)));
    }
    private static boolean report(ItemStack item) {
        if(item.isOf(Items.PAPER)||item.isOf(Items.WRITTEN_BOOK)||item.isOf(Items.WRITABLE_BOOK)
                ||item.isOf(Items.FILLED_MAP)||item.isOf(dev.deepwell.depth.Band.CHART))return true;
        for(var layer:Stratum.values())
            if(item.isOf(dev.deepwell.depth.Band.of(layer).item("imprint")))return true;
        return false;
    }

    // The route is checked before taking the parcel. Do not keep chunks loaded
    // along the way, or roll a hidden loss after accepting a player's letter.
    private static boolean hunted(ServerWorld world,ServerPlayerEntity p,int height) {
        var flight=p.getBoundingBox().stretch(0,height,0).expand(10,1,10);
        for(var h:world.getEntitiesByClass(dev.deepwell.wild.Hunter.class,flight,e->
                e.isAlive()&&e.kind().flier&&e.kind().current())){
            if(p.canSee(h))return true;
        }
        return false;
    }

    private static boolean rigged(ItemStack boat,PlayerEntity p) {
        return boat.hasNbt() && boat.getNbt().containsUuid("Pilot")
                && boat.getNbt().getUuid("Pilot").equals(p.getUuid());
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
        if (cargo.isOf(Catalog.WHISTLES.get(4))) {
            if(!WhistleItem.recognizes(cargo,player))return reject(player,"borrowed");
            if(boat.hasNbt()&&boat.getNbt().containsUuid("Pilot")&&!rigged(boat,player))return reject(player,"pilot");
            boat.getOrCreateNbt().putUuid("Pilot",player.getUuid());
            boat.getOrCreateNbt().putString("RiggedBy",player.getName().getString());
            player.sendMessage(Text.translatable("deepwell.mail.rigged"),false);
            world.playSound(null,player.getBlockPos(),SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.PLAYERS,.68f,1.53f);
            return TypedActionResult.consume(boat);
        }
        if (cargo.isEmpty() || cargo.isOf(this) || !small(world,cargo))
            return reject(player, "payload");
        var layer=Stratum.at(player.getBlockY());
        boolean deep=layer==Stratum.CITY||layer==Stratum.VORTEX;
        if(deep&&!rigged(boat,player))return reject(player,"pilot");
        if(deep&&!report(cargo))return reject(player,"letter");
        int height=switch(layer) {
            case RIM,FOREST -> 6;
            case FAULT -> 9;
            case GOBLETS -> 12;
            case SEA -> 15;
            case CITY,VORTEX -> 24;
        };
        for (int i = 1; i <= height; i++) {
            var pos = player.getBlockPos().up(i);
            if (!world.isOutOfHeightLimit(pos) && !world.isAir(pos)){
                player.sendMessage(Text.translatable("deepwell.mail.clearance",height,i),true);
                return TypedActionResult.fail(boat);
            }
        }
        if(layer!=Stratum.RIM&&hunted(world,player,height))return reject(player,"hunted");
        UUID to = boat.hasNbt() && boat.getNbt().containsUuid("To") ? boat.getNbt().getUuid("To") : player.getUuid();
        int capacity=switch(layer) {
            case RIM,FOREST -> 16;
            case FAULT -> 8;
            case GOBLETS -> 4;
            case SEA -> 2;
            case CITY,VORTEX -> 1;
        };
        int count = Math.min(capacity, cargo.getCount());
        int seconds = (layer.ordinal()+1)*10;
        long delivery = world.getServer().getOverworld().getTime() + seconds * 20L;
        if (!Folio.get(world).post(to, cargo.copyWithCount(count), delivery)) return reject(player, "busy");
        player.sendMessage(Text.translatable("deepwell.mail.posted",cargo.getName(),count,seconds), true);
        if (!player.isCreative()) {
            cargo.decrement(count);
            boat.decrement(1);
        }
        player.getItemCooldownManager().set(this, 30);
        var effect = new BalloonEntity(Fauna.BALLOON,world);
        effect.setPosition(player.getBlockX()+.5, player.getY()+2.11, player.getBlockZ()+.5);
        world.spawnEntity(effect);
        world.playSound(null,player.getBlockPos(),SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH,SoundCategory.PLAYERS,.6f,.7f);
        return TypedActionResult.consume(boat);
    }
}
