package dev.deepwell.field;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import java.util.Locale;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

public final class Survey {
    public static final int WIDTH = 13;
    public static final int STEP = 2;
    public static final int RANGE = WIDTH / 2 * STEP;
    private final FieldModel field;

    /** Historical blocks cannot change the field, even while loading an old world. */
    public Survey(ServerWorld world, BlockPos center, int radius) {
        field = new FieldModel(dev.deepwell.ruins.Surveyor.seed(world), Expeditions.config().stratumStrength,
                dev.deepwell.ruins.SiteUse.shelters(world,center,radius));
    }

    public FieldModel.Reading read(BlockPos at) {
        return new FieldModel.Reading(field.natural(at.getX(),at.getY(),at.getZ()),0,0);
    }

    public static boolean instrument(net.minecraft.entity.player.PlayerEntity p) {
        return p.isHolding(Content.METER) || p.isHolding(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.GHOST_SEEK));
    }
    public static String number(double n) { return String.format(Locale.ROOT,"%.2f",n); }

    /** One bounded snapshot instead of sending a particle packet for every sample. */
    private static Survey transmit(ServerPlayerEntity player, BlockPos center) {
        if (!ServerPlayNetworking.canSend(player,Deepwell.SCAN)) return null;
        var buf = PacketByteBufs.create();
        buf.writeBlockPos(center);
        buf.writeBoolean(false); // Reserved in the existing survey packet.
        boolean meter = instrument(player);
        buf.writeBoolean(meter);
        Survey survey = null;
        if (meter) {
            survey = new Survey(player.getServerWorld(),center,RANGE);
            for (int z=-RANGE; z<=RANGE; z+=STEP) for (int x=-RANGE; x<=RANGE; x+=STEP) {
                var sample = survey.read(center.add(x,0,z));
                int value = sample.clear() ? 0
                        : sample.strength() >= 2 ? 3 : sample.strength() >= 1.2 ? 2 : 1;
                buf.writeByte(value);
            }
            for (int h : new int[]{0,6,12}) buf.writeFloat((float)survey.read(center.up(h)).strength());
        }
        ServerPlayNetworking.send(player,Deepwell.SCAN,buf);
        return survey;
    }

    public static void scan(ServerPlayerEntity player, BlockPos pos) {
        ServerWorld world = player.getServerWorld();
        if (!Deepwell.inside(world)) {
            player.sendMessage(Text.translatable("deepwell.outside"), true);
            return;
        }
        if(player.hasStatusEffect(dev.deepwell.explore.Catalog.NUMB)) {
            player.sendMessage(Text.translatable("deepwell.power.numb"),true);
            return;
        }
        Survey survey = transmit(player,pos);
        if (survey==null) survey = new Survey(world,pos,RANGE);
        var here = survey.read(pos);
        player.sendMessage(Text.translatable("deepwell.scan",number(here.strength()),number(survey.read(pos.up(6)).strength()),
                number(survey.read(pos.up(12)).strength())).formatted(Formatting.AQUA),true);
    }
}
