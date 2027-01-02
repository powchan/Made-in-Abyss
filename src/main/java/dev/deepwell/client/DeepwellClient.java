package dev.deepwell.client;

import dev.deepwell.Content;
import dev.deepwell.explore.Catalog;
import dev.deepwell.Deepwell;
import dev.deepwell.field.FieldModel;
import dev.deepwell.field.Survey;
import dev.deepwell.world.Stratum;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.DimensionEffects;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/** Optional instrument display. The server only sends telemetry while the meter is held. */
public final class DeepwellClient implements ClientModInitializer {
    private record Display(FieldModel.Reading field, float strain, float rise, BlockPos gate, int age,
                           Text number, Text ascent, String balance, Text home) {
        Display(FieldModel.Reading field, float strain, float rise, BlockPos gate, int age) {
            this(field, strain, rise, gate, age,
                    Text.translatable(field.clear() ? "deepwell.hud.clear" : "deepwell.hud.field",Survey.number(field.strength())),
                    Text.translatable("deepwell.hud.rise",(int)rise),
                    Text.translatable(field.clear()?"deepwell.hud.sheltered":"deepwell.hud.exposed").getString(),
                    gate==null ? null : Text.translatable("deepwell.hud.home",gate.getX(),gate.getY(),gate.getZ()));
        }
    }
    private Display display;

    @Override public void onInitializeClient() {
        SurveyOverlay.init();
        FieldArt.init();
        HollowForm.install();
        dev.deepwell.explore.MemoryItem.playback=frame->{
            var mc=MinecraftClient.getInstance();
            if(mc.player!=null && mc.world!=null)mc.setScreen(new MemoryView(frame));
        };
        ClientPlayNetworking.registerGlobalReceiver(Deepwell.JOURNAL,(client,handler,buf,sender)->{
            int start=buf.readUnsignedByte();
            var seen=java.util.BitSet.valueOf(buf.readLongArray(null,2));
            var studied=java.util.BitSet.valueOf(buf.readLongArray(null,2));
            client.execute(()->{
                if(client.player!=null&&client.world!=null)client.setScreen(new JournalScreen(start,seen,studied));
            });
        });
        // Vanilla clouds would form a solid white sheet at the first boundary.
        DimensionRenderingRegistry.registerDimensionEffects(Deepwell.id("sky"),new DimensionEffects.Overworld() {
            @Override public float getCloudsHeight() { return Float.NaN; }
        });
        ClientPlayNetworking.registerGlobalReceiver(Deepwell.TELEMETRY, (client, net, buf, sender) -> {
            var point = new FieldModel.Reading(buf.readFloat(),buf.readFloat(),buf.readFloat());
            float strain = buf.readFloat(), rise = buf.readFloat();
            BlockPos gate = buf.readBoolean() ? buf.readBlockPos() : null;
            client.execute(() -> {
                if (client.player != null) display = new Display(point,strain,rise,gate,client.player.age);
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(Deepwell.GUIDE, (client,net,buf,sender) -> {
            float grace = buf.readFloat(), limit = buf.readFloat(), seconds = buf.readFloat();
            int known = buf.readInt(), visited = buf.readInt(), mail = buf.readInt();
            boolean strict = buf.readBoolean();
            client.execute(() -> client.setScreen(new Notebook(grace,limit,seconds,known,visited,mail,strict)));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client) -> display = null);
        HudRenderCallback.EVENT.register(this::render);
    }

    private void render(DrawContext draw, float tickDelta) {
        var mc = MinecraftClient.getInstance();
        var player = mc.player;
        if(player!=null && !player.isSpectator() && mc.currentScreen==null){
            var vow=player.getStatusEffect(dev.deepwell.explore.Catalog.PLEDGE);
            if(vow!=null&&(vow.getAmplifier()&1)!=0){
                int edge=mc.getWindow().getScaledWidth()/5,h=mc.getWindow().getScaledHeight();
                draw.fill(0,0,edge,h,0xEE150D16);
                for(int i=0;i<12;i++)draw.fill(edge+i,0,edge+i+1,h,(185-i*15)<<24|0x150D16);
            }
        }
        var d = display;
        if (player == null || d == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()
                || !Survey.instrument(player) || player.isSpectator() || !Deepwell.inside(player.getWorld())
                || Math.abs(player.age - d.age) > 28 || mc.currentScreen != null || player.hasStatusEffect(Catalog.NUMB)) return;
        var font = mc.textRenderer;
        var band = Stratum.at(player.getBlockY());
        double value = d.field.strength();
        int color = d.field.clear() ? 0x6AF8D1 : value >= 2 ? 0xFF8570
                : value >= 1.2 ? 0xFFCD73 : 0xC0ED89;
        Text heading = Text.literal(band.numeral + "  ").append(Text.translatable(band.key()));
        int height=player.getBlockY();
        String altitude = (band==Stratum.VORTEX?"≥15500":"~"+dev.deepwell.world.Transect.depth(height))+" m  ·  Y "+height;
        Text number=d.number, rise=d.ascent, home=d.home;
        String balance=d.balance;
        int width = Math.max(Math.max(146,font.getWidth(number)+font.getWidth(rise)+26), Math.max(font.getWidth(heading)+font.getWidth(altitude)+28,
                (home == null ? 0 : font.getWidth(home))+26));
        int x = 8, y = 8;
        draw.fill(x,y,x+width,y+(home == null ? 61 : 76),0xD0101A24);
        draw.fill(x,y,x+2,y+(home == null ? 61 : 76),0xFF000000|band.color);
        draw.drawText(font,heading,x+8,y+6,band.color,false);
        draw.drawText(font,altitude,x+width-7-font.getWidth(altitude),y+6,0xC0CFCF,false);
        draw.drawText(font,number,x+8,y+19,color,false);
        draw.drawText(font,rise,x+width-7-font.getWidth(rise),y+19,0xE4E3CF,false);
        draw.drawText(font,balance,x+8,y+32,0xA7BBBF,false);
        Text label=Text.translatable("deepwell.hud.strain");
        draw.drawText(font,label,x+8,y+45,0xDCDCD6,false);
        int start=x+font.getWidth(label)+14, end=x+width-7;
        draw.fill(start,y+47,end,y+52,0xFF3F4B54);
        draw.fill(start,y+47,start+Math.round((end-start)*MathHelper.clamp(d.strain,0,1)),y+52,
                d.strain >= .75 ? 0xFFFF7A6C : 0xFFF3BD69);
        if (home != null) {
            draw.fill(x+7,y+58,end,y+59,0x665B868F);
            draw.drawText(font,home,x+8,y+63,0xD7B672,false);
            double dx = d.gate.getX()+.5 - player.getX(), dz = d.gate.getZ()+.5 - player.getZ();
            if (dx*dx + dz*dz < 1.25) {
                draw.drawBorder(end-8,y+64,7,7,0xFFFFD981);
                draw.fill(end-6,y+66,end-3,y+69,0xFFFFD981);
                return;
            }
            double angle = Math.atan2(dx,dz) + Math.toRadians(player.getYaw());
            double ax = -Math.sin(angle), ay = -Math.cos(angle);
            for (int i=0;i<=6;i++) {
                int px = end-6+(int)Math.round(ax*i), py = y+67+(int)Math.round(ay*i);
                draw.fill(px,py,px+2,py+2,0xFFFFD981);
            }
            for (int side=-1;side<=1;side+=2) {
                for (int i=1;i<=3;i++) {
                    int px = end-6+(int)Math.round(ax*(6-i)+side*ay*i);
                    int py = y+67+(int)Math.round(ay*(6-i)-side*ax*i);
                    draw.fill(px,py,px+1,py+1,0xFFFFD981);
                }
            }
        }
    }
}
