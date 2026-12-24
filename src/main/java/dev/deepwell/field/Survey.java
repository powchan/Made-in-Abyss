package dev.deepwell.field;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.RelayBlock;
import dev.deepwell.block.RelayEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class Survey {
    public static final int WIDTH = 13;
    public static final int STEP = 2;
    public static final int RANGE = WIDTH / 2 * STEP;
    private final FieldModel field;
    private final List<FieldModel.Relay> relays = new ArrayList<>();
    private final FlowGrid grid;

    /** Chunk-local entities make placement, chunk reload and removal authoritative. */
    public Survey(ServerWorld world, BlockPos center, int radius) {
        field = new FieldModel(world.getSeed(), Expeditions.config().stratumStrength);
        int spread = radius + FieldModel.SEARCH;
        for (int x = (center.getX()-spread) >> 4; x <= (center.getX()+spread) >> 4; x++) {
            for (int z = (center.getZ()-spread) >> 4; z <= (center.getZ()+spread) >> 4; z++) {
                var chunk = world.getChunkManager().getWorldChunk(x,z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof RelayEntity marker && Math.abs(entity.getPos().getY()-center.getY())
                            <= FieldModel.TALL_HALF_HEIGHT + radius) {
                        int dx = Math.abs(entity.getPos().getX()-center.getX());
                        int dz = Math.abs(entity.getPos().getZ()-center.getZ());
                        // Outlets translate along one axis only. Keep every relay
                        // that could compete for a contributing source, regardless of bearing.
                        if (Math.max(dx,dz)>spread || Math.min(dx,dz)>radius+FieldModel.RADIUS) continue;
                        var relay = marker.describe();
                        if (relay != null) relays.add(relay);
                    }
                }
            }
        }
        grid = radius==RANGE && relays.size()>=24
                ? new FlowGrid(field,center.getX(),center.getY(),center.getZ(),RANGE,STEP,relays) : null;
    }

    public FieldModel.Reading read(BlockPos at) {
        if (grid!=null && grid.contains(at.getX(),at.getY(),at.getZ()))
            return grid.read(at.getX(),at.getZ());
        return field.sample(at.getX(),at.getY(),at.getZ(),relays);
    }
    public static String number(double n) { return String.format(Locale.ROOT,"%.2f",n); }

    /** One bounded snapshot instead of sending a particle packet for every sample. */
    private static Survey transmit(ServerPlayerEntity player, BlockPos center, BlockPos anchor, Direction dir) {
        if (!ServerPlayNetworking.canSend(player,Deepwell.SCAN)) return null;
        var buf = PacketByteBufs.create();
        buf.writeBlockPos(center);
        buf.writeBoolean(anchor != null);
        if (anchor != null) {
            buf.writeBlockPos(anchor);
            buf.writeEnumConstant(dir);
        }
        boolean meter = player.isHolding(Content.METER);
        buf.writeBoolean(meter);
        Survey survey = null;
        if (meter) {
            survey = new Survey(player.getServerWorld(),center,RANGE);
            for (int z=-RANGE; z<=RANGE; z+=STEP) for (int x=-RANGE; x<=RANGE; x+=STEP) {
                var sample = survey.read(center.add(x,0,z));
                int value = sample.clear() ? 0 : sample.imported() > .001 ? 4
                        : sample.strength() >= 2 ? 3 : sample.strength() >= 1.2 ? 2 : 1;
                buf.writeByte(value);
            }
            for (int h : new int[]{0,6,12}) buf.writeFloat((float)survey.read(center.up(h)).strength());
        }
        ServerPlayNetworking.send(player,Deepwell.SCAN,buf);
        return survey;
    }

    public static void outline(ServerPlayerEntity player, BlockPos pos, BlockState state) {
        if (!Deepwell.inside(player.getWorld())) {
            player.sendMessage(Text.translatable("deepwell.outside"),true);
            return;
        }
        if (state.get(RelayBlock.POWERED)) {
            player.sendMessage(Text.translatable("deepwell.relay.off"),true);
            return;
        }
        Direction dir = state.get(RelayBlock.FACING);
        BlockPos spill = pos.offset(dir, FieldModel.REACH);
        int h = ((RelayBlock)state.getBlock()).tall() ? FieldModel.TALL_HALF_HEIGHT : FieldModel.HALF_HEIGHT;
        transmit(player,pos.offset(dir,FieldModel.REACH/2),pos,dir);
        player.sendMessage(Text.translatable("deepwell.relay.direction",Text.translatable("deepwell."+dir.asString()),
                spill.getX(), spill.getZ(), pos.getY()-h, pos.getY()+h).formatted(Formatting.AQUA),true);
    }

    public static void scan(ServerPlayerEntity player, BlockPos pos) {
        ServerWorld world = player.getServerWorld();
        if (!Deepwell.inside(world)) {
            player.sendMessage(Text.translatable("deepwell.outside"), true);
            return;
        }
        Survey survey = transmit(player,pos,null,null);
        if (survey==null) survey = new Survey(world,pos,RANGE);
        var here = survey.read(pos);
        player.sendMessage(Text.translatable("deepwell.scan",number(here.natural()), number(here.exported()),
                number(here.imported()),number(here.strength()),number(survey.read(pos.up(6)).strength()),
                number(survey.read(pos.up(12)).strength())).formatted(Formatting.AQUA),true);
    }
}
