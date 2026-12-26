package dev.deepwell.field;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.RelayBlock;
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
    private final FieldModel.Relay[][] groups;
    private final FlowGrid grid;
    private int count;

    /** Keep only immutable snapshots of loaded chunks, even when a relay changes mid-scan. */
    public Survey(ServerWorld world, BlockPos center, int radius) {
        field = new FieldModel(world.getSeed(), Expeditions.config().stratumStrength,
                dev.deepwell.ruins.SiteUse.shelters(world,center,radius));
        int spread=radius+FieldModel.SEARCH;
        int x0=(center.getX()-spread)>>4, x1=(center.getX()+spread)>>4;
        int z0=(center.getZ()-spread)>>4, z1=(center.getZ()+spread)>>4;
        groups=new FieldModel.Relay[(x1-x0+1)*(z1-z0+1)][];
        int total=0;
        for (int x=x0;x<=x1;x++) for (int z=z0;z<=z1;z++) {
            var chunk=world.getChunkManager().getWorldChunk(x,z);
            if (chunk==null) continue;
            var active=RelayIndex.get(chunk);
            if (active.length==0) continue;
            groups[count++]=active;
            total+=active.length;
        }
        if (radius==RANGE && total>=24) {
            grid=new FlowGrid(field,center.getX(),center.getY(),center.getZ(),RANGE,STEP);
            for (int i=0;i<count;i++) for (var r:groups[i]) grid.add(r);
        } else grid=null;
    }

    public FieldModel.Reading read(BlockPos at) {
        int x=at.getX(),y=at.getY(),z=at.getZ();
        if (grid!=null && grid.contains(x,y,z)) return grid.read(x,z);
        if (count==0) return new FieldModel.Reading(field.natural(x,y,z),0,0);
        var point=new FlowPoint(x,y,z);
        for (int i=0;i<count;i++) for (var r:groups[i]) point.accept(r);
        return point.read(field);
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
