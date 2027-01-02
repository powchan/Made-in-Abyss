package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.field.Survey;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.joml.Vector3f;

/** Short-lived, north-up snapshot. Markers and particles never affect other players. */
final class SurveyOverlay {
    private static final int[] COLORS = {0x53E9CD,0x99CF7F,0xF1BB62,0xEB7957,0xF44065};
    private static final DustParticleEffect[] DUST = new DustParticleEffect[COLORS.length];
    private static final int TTL = 120;
    private static SurveyOverlay active;

    private final BlockPos center;
    private final byte[] field;
    private final float[] profile;
    private int ticks;

    private SurveyOverlay(BlockPos center, byte[] field, float[] profile) {
        this.center=center;
        this.field=field;
        this.profile=profile;
    }

    static void init() {
        dev.deepwell.explore.FieldBlock.vapour=BasinMist::emit;
        dev.deepwell.explore.FieldBlock.drift=CurrentHaze::emit;
        dev.deepwell.explore.RelicItem.immerse=()->MinecraftClient.getInstance().setScreen(new CompassView());
        dev.deepwell.explore.VillageMap.open=(site,lower)->MinecraftClient.getInstance().setScreen(new VillageSheet(site,lower));
        for (int i=0;i<COLORS.length;i++) {
            int col=COLORS[i];
            DUST[i]=new DustParticleEffect(new Vector3f((col>>16&255)/255f,(col>>8&255)/255f,(col&255)/255f),1.05f);
        }
        ClientPlayNetworking.registerGlobalReceiver(Deepwell.SCAN,(mc,handler,buf,sender)->{
            BlockPos center=buf.readBlockPos();
            if(buf.readBoolean()){buf.readBlockPos();buf.readEnumConstant(Direction.class);} // Reserved packet fields.
            byte[] data=buf.readBoolean() ? new byte[Survey.WIDTH*Survey.WIDTH] : null;
            float[] profile=new float[3];
            if (data!=null) {
                buf.readBytes(data);
                for(int i=0;i<profile.length;i++)profile[i]=buf.readFloat();
            }
            mc.execute(()->active=new SurveyOverlay(center,data,profile));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->active=null);
        ClientTickEvents.END_CLIENT_TICK.register(FaultVision::tick);
        ClientTickEvents.END_CLIENT_TICK.register(LedgerScreen::observe);
        ClientTickEvents.END_CLIENT_TICK.register(HeadLight::tick);
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if (active==null || mc.isPaused()) return;
            if (mc.world==null || !Deepwell.inside(mc.world) || ++active.ticks>TTL) active=null;
            else active.particles(mc);
        });
        HudRenderCallback.EVENT.register((draw,delta)->{
            var client=MinecraftClient.getInstance();
            eyepiece(client,draw);
            if(active!=null)active.render(client,draw);
        });
    }

    private static void eyepiece(MinecraftClient mc,DrawContext d){
        var p=mc.player;
        if(p==null||!p.isUsingItem()||!p.getActiveItem().isOf(net.minecraft.item.Items.SPYGLASS)
                ||!p.getOffHandStack().isOf(dev.deepwell.explore.Catalog.LENS)||mc.options.hudHidden||mc.currentScreen!=null
                ||p.isSpectator()||mc.world==null||!Deepwell.inside(mc.world)
                ||p.hasStatusEffect(dev.deepwell.explore.Catalog.NUMB)
                ||p.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS))return;
        int x=mc.getWindow().getScaledWidth()/2,y=mc.getWindow().getScaledHeight()/2;
        int r=Math.min(x,y)/2;
        for(int k:new int[]{-1,1}){
            int x1=x+k*4,y1=y+k*4;
            int x2=x+k*r,y2=y+k*r;
            d.fill(Math.min(x1,x2),y,Math.max(x1,x2)+1,y+1,0x99ffecc5);
            d.fill(x,Math.min(y1,y2),x+1,Math.max(y1,y2)+1,0x99ffecc5);
            for(int i=1;i<=5;i++){
                int delta=k*i*r/5,span=(i&1)==1?2:3;
                d.fill(x+delta,y-span,x+delta+1,y+span+1,0xeaffdf9c);
                d.fill(x-span,y+delta,x+span+1,y+delta+1,0xeaffdf9c);
            }
        }
        d.fill(x,y,x+1,y+1,0xfff5643b);
    }

    private void particles(MinecraftClient mc) {
        if(field!=null && ticks<=13) {
            int row=ticks-1;
            for(int i=0;i<Survey.WIDTH;i++) {
                var p=center.add(i*Survey.STEP-Survey.RANGE,0,row*Survey.STEP-Survey.RANGE);
                mc.world.addParticle(DUST[category(row*Survey.WIDTH+i)],p.getX()+.5,p.getY()+.5,p.getZ()+.5,0,.04,0);
            }
        }
    }

    private int category(int index) {
        int id=field[index];
        return id>=0 && id<COLORS.length ? id : 3;
    }

    private void render(MinecraftClient mc,DrawContext d) {
        if (mc.player==null || field==null || !Survey.instrument(mc.player) || mc.player.isSpectator()
                || mc.player.hasStatusEffect(dev.deepwell.explore.Catalog.NUMB)
                || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud() || mc.currentScreen!=null) return;
        int x=8,y=88,step=5;
        var font=mc.textRenderer;
        d.fill(x,y,x+146,y+88,0xDE101A24);
        d.fill(x,y,x+2,y+88,0xFF62BDBB);
        d.drawText(font,Text.translatable("deepwell.map",center.getY()),x+8,y+5,0xE3DCBB,false);
        int left=x+8,top=y+18;
        for(int u=0;u<Survey.WIDTH;u++) for(int v=0;v<Survey.WIDTH;v++) {
            int col=COLORS[category(v*Survey.WIDTH+u)];
            int px=left+u*step,py=top+v*step;
            d.fill(px,py,px+step-1,py+step-1,0xFF000000|col);
        }
        int u=Math.round((mc.player.getBlockX()-center.getX())/(float)Survey.STEP)+Survey.WIDTH/2;
        int v=Math.round((mc.player.getBlockZ()-center.getZ())/(float)Survey.STEP)+Survey.WIDTH/2;
        if(u>=0 && u<Survey.WIDTH && v>=0 && v<Survey.WIDTH) {
            d.drawBorder(left+u*step-1,top+v*step-1,6,6,0xFFFFFFFF);
            d.fill(left+u*step+1,top+v*step+1,left+u*step+3,top+v*step+3,0xFF101A24);
        }
        d.drawText(font,Text.translatable("deepwell.profile"),x+81,y+19,0xE4E3CF,false);
        for(int i=0;i<3;i++) {
            String line="+"+i*6+"  "+Survey.number(profile[i]);
            int color=profile[i]<.001 ? COLORS[0] : profile[i]<1.2? COLORS[1]:profile[i]<2 ? COLORS[2] : COLORS[3];
            d.drawText(font,line,x+81,y+35+i*14,color,false);
        }
        d.fill(x,y+87,x+(TTL-ticks)*146/TTL,y+88,0xFF86C2BB);
    }
}
