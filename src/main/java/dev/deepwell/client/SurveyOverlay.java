package dev.deepwell.client;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.field.FieldModel;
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

    private final BlockPos center, anchor;
    private final Direction direction;
    private final byte[] field;
    private final float[] profile;
    private int ticks;

    private SurveyOverlay(BlockPos center, BlockPos anchor, Direction direction, byte[] field, float[] profile) {
        this.center=center;
        this.anchor=anchor;
        this.direction=direction;
        this.field=field;
        this.profile=profile;
    }

    static void init() {
        for (int i=0;i<COLORS.length;i++) {
            int col=COLORS[i];
            DUST[i]=new DustParticleEffect(new Vector3f((col>>16&255)/255f,(col>>8&255)/255f,(col&255)/255f),1.05f);
        }
        ClientPlayNetworking.registerGlobalReceiver(Deepwell.SCAN,(mc,handler,buf,sender)->{
            BlockPos center=buf.readBlockPos();
            BlockPos anchor=buf.readBoolean()?buf.readBlockPos():null;
            Direction dir=anchor==null ? null : buf.readEnumConstant(Direction.class);
            byte[] data=buf.readBoolean() ? new byte[Survey.WIDTH*Survey.WIDTH] : null;
            float[] profile=new float[3];
            if (data!=null) {
                buf.readBytes(data);
                for(int i=0;i<profile.length;i++)profile[i]=buf.readFloat();
            }
            mc.execute(()->active=new SurveyOverlay(center,anchor,dir,data,profile));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->active=null);
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if (active==null || mc.isPaused()) return;
            if (mc.world==null || !Deepwell.inside(mc.world) || ++active.ticks>TTL) active=null;
            else active.particles(mc);
        });
        HudRenderCallback.EVENT.register((draw,delta)->{
            if(active!=null)active.render(MinecraftClient.getInstance(),draw);
        });
    }

    private void particles(MinecraftClient mc) {
        if(anchor!=null && ticks<57 && ticks%5==1) {
            BlockPos spill=anchor.offset(direction,FieldModel.REACH);
            for(int i=0;i<20;i++) {
                double angle=i*Math.PI/10+ticks*.035;
                double dx=.5+FieldModel.RADIUS*Math.cos(angle);
                double dz=.5+FieldModel.RADIUS*Math.sin(angle);
                mc.world.addParticle(DUST[0],anchor.getX()+dx,center.getY()+1.08,anchor.getZ()+dz,0,.024,0);
                mc.world.addParticle(DUST[4],spill.getX()+dx,center.getY()+1.08,spill.getZ()+dz,0,.024,0);
            }
            for (int i=0;i<=FieldModel.REACH;i+=2) {
                BlockPos p=anchor.offset(direction,i);
                mc.world.addParticle(DUST[i<6?0:4],p.getX()+.5,p.getY()+1.24,p.getZ()+.5,
                        .12*direction.getOffsetX(),0,.12*direction.getOffsetZ());
            }
        } else if(anchor==null && field!=null && ticks<=13) {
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
        if (mc.player==null || field==null || !mc.player.isHolding(Content.METER) || mc.player.isSpectator()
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
        if(anchor!=null) {
            for(int i=0;i<COLORS.length;i++) {
                d.fill(x+81,y+20+i*13,x+86,y+25+i*13,0xFF000000|COLORS[i]);
                d.drawText(font,Text.translatable("deepwell.key."+i),x+90,y+18+i*13,0xE4E3CF,false);
            }
        } else {
            d.drawText(font,Text.translatable("deepwell.profile"),x+81,y+19,0xE4E3CF,false);
            for(int i=0;i<3;i++) {
                String line="+"+i*6+"  "+Survey.number(profile[i]);
                int color=profile[i]<.001 ? COLORS[0] : profile[i]<1.2? COLORS[1]:profile[i]<2 ? COLORS[2] : COLORS[3];
                d.drawText(font,line,x+81,y+35+i*14,color,false);
            }
        }
        d.fill(x,y+87,x+(TTL-ticks)*146/TTL,y+88,0xFF86C2BB);
    }
}
