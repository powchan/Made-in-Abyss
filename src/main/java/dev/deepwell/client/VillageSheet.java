package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.world.Landmark;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** One paper sheet, always oriented from the gate. Plot against the surveyed
 * origin instead of asking the client to reproduce world generation. */
public final class VillageSheet extends Screen {
    private static final dev.deepwell.explore.VillageMap.Stop[] ORIGINAL=
            dev.deepwell.explore.VillageMap.STOPS.toArray(dev.deepwell.explore.VillageMap.Stop[]::new);
    private static final dev.deepwell.explore.VillageMap.Stop[] LOWER=
            dev.deepwell.explore.VillageMap.LOWER.toArray(dev.deepwell.explore.VillageMap.Stop[]::new);
    private dev.deepwell.explore.VillageMap.Stop[] stops=ORIGINAL;
    private final boolean market;
    private boolean downstairs;
    private static final Identifier SHEET=Deepwell.id("textures/gui/village_sheet.png");
    private static final int W=308,H=220;
    private static final int INK=0xff293942,RED=0xffa03f31,TEAL=0xff186a6f,CREAM=0xfffff3d9;
    private final Landmark site;
    private final Text[] names=new Text[stops.length], tips=new Text[stops.length];
    private int selected=3;

    public VillageSheet(Landmark place,boolean market){
        super(Text.translatable("item.deepwell.village_map"));
        site=place;this.market=market;
        page(false);
    }
    private void page(boolean lower){
        downstairs=lower;stops=lower?LOWER:ORIGINAL;
        selected=lower?0:3;
        for(int i=0;i<stops.length;i++){
            names[i]=text(stops[i].key());
            tips[i]=text(stops[i].key()+".tip");
        }
    }
    private static Text text(String key){return Text.translatable("deepwell.plan."+key);}
    private static int x(int u){return 85-Math.round(u*2.125f);}
    private static int y(int v){return 100-Math.round(v*2.125f);}
    private int hit(double mx,double my){
        double u=mx-(width-W)/2,v=my-(height-H)/2;
        if(u>=169&&u<298&&v>=28&&v<172)return (int)((v-28)/16);
        for(int i=0;i<stops.length;i++){
            var stop=stops[i];
            if(Math.abs(u-x(stop.u()))<=6&&Math.abs(v-y(stop.v()))<=6)return i;
        }
        return -1;
    }
    @Override public boolean mouseClicked(double mx,double my,int key){
        int a=(int)mx-(width-W)/2,b=(int)my-(height-H)/2;
        if(market&&key==0&&a>=159&&a<=300&&b>4&&b<24){page(!downstairs);return true;}
        int row=hit(mx,my);
        if(key==0&&row>=0){selected=row;return true;}
        return super.mouseClicked(mx,my,key);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(market&&(key==258||key==266||key==267)){page(!downstairs);return true;}
        if(key==264||key==265){
            selected=Math.floorMod(selected+(key==264?1:-1),stops.length);
            return true;
        }
        if(key>=49&&key<=57){selected=key-49;return true;}
        return super.keyPressed(key,scan,mods);
    }

    private static void zone(DrawContext d,int l,int t,int u,int v,int width,int depth,int ink){
        d.fill(l+x(u+width)-1,t+y(v+depth)-1,l+x(u)+2,t+y(v)+2,ink);
    }
    private void marketSheet(DrawContext d,int l,int t){
        int sepia=0xffbc9668,path=0xfff1dead;
        d.fill(l+9,t+27,l+161,t+172,0xffefe4c9);
        for(int i=-32;i<=32;i+=4){
            d.fill(l+x(i),t+30,l+x(i)+1,t+170,0x11bb7845);
            d.fill(l+13,t+y(i),l+158,t+y(i)+1,0x11bb7845);
        }
        zone(d,l,t,-22,-14,44,16,sepia);
        zone(d,l,t,-21,-13,42,14,path);
        zone(d,l,t,-21,1,18,12,sepia);
        zone(d,l,t,-20,0,16,12,path);
        zone(d,l,t,-20,-7,40,2,CREAM);
        zone(d,l,t,-7,-6,2,8,CREAM);
        zone(d,l,t,-13,1,8,2,CREAM);
        zone(d,l,t,-13,2,2,6,CREAM);
        for(int side:new int[]{-1,1}){
            int end=side<0?-21:5;
            zone(d,l,t,end,-17,16,2,sepia);
            for(int i=5;i<=20;i+=2)zone(d,l,t,i*side,-17,0,2,CREAM);
            zone(d,l,t,side*20,-16,1,10,CREAM);
            for(int i=-1;i<=1;i++){
                int u=i*12,v=-6+side*4;
                zone(d,l,t,u-4,v-1,8,2,0xff936555);
                zone(d,l,t,u-4,v+side,8,0,TEAL);
            }
        }
        for(int k=0;k<8;k++){
            int main=t+y(-19-k);d.fill(l+x(0)-1,main,l+x(0)+1,main+1,sepia);
        }
        var gate=text("entry");var court=text("under");
        d.drawText(textRenderer,gate,l+85-textRenderer.getWidth(gate)/2,t+160,INK,false);
        d.drawText(textRenderer,court,l+85-textRenderer.getWidth(court)/2,t+41,RED,false);
    }
    private boolean player(DrawContext d,int l,int t){
        if(client==null||client.player==null||client.world==null||!Deepwell.inside(client.world))return false;
        var p=client.player.getBlockPos();
        int u=site.u(p.getX(),p.getZ()),v=site.v(p.getX(),p.getZ());
        if(market&&downstairs!=(p.getY()<site.y()&&v<15&&!(v>=3&&u>=0)))return false;
        if(Math.abs(u)>31||Math.abs(v)>32||Math.abs(p.getY()-site.y())>26)return false;
        int a=l+x(u),b=t+y(v);
        double angle=Math.toRadians(client.player.getYaw());
        double dx=-Math.sin(angle),dz=Math.cos(angle);
        double along=dz*site.dx()-dx*site.dz(),up=-(dx*site.dx()+dz*site.dz());
        for(int i=3;i<=6;i++){
            int xx=a+(int)Math.round(i*along),yy=b+(int)Math.round(i*up);
            d.fill(xx-1,yy-1,xx+2,yy+2,TEAL);
        }
        d.fill(a-3,b-3,a+4,b+4,CREAM);
        d.fill(a-2,b-2,a+3,b+3,TEAL);
        d.fill(a,b,a+1,b+1,CREAM);
        return true;
    }

    @Override public void render(DrawContext d,int mx,int my,float dt){
        super.render(d,mx,my,dt);
        int l=(width-W)/2,t=(height-H)/2,hover=hit(mx,my);
        d.fill(0,0,width,height,0x8c172830);
        d.fill(l+3,t+3,l+W+4,t+H+4,0x881c2529);
        d.drawTexture(SHEET,l,t,0f,0f,W,H,W,H);
        d.drawText(textRenderer,downstairs?text("down"):title,l+21,t+11,CREAM,false);
        var keys=text(market?(downstairs?"toTop":"toBase"):"keys");
        d.drawText(textRenderer,keys,l+294-textRenderer.getWidth(keys),t+11,CREAM,false);
        if(downstairs)marketSheet(d,l,t);
        else if(selected==8){
            for(int i=0;i<19;i++){
                int u=i<4?0:i<9?(i-3)*8/5:8;
                int v=i<4?20+i*2:i<9?26:26-(i-8)*17/10;
                int a=l+x(u),b=t+y(v);
                d.fill(a-1,b-1,a+1,b+1,RED);
            }
        }
        for(int i=0;i<stops.length;i++){
            int row=t+28+16*i;
            var stop=stops[i];
            int a=l+x(stop.u()),b=t+y(stop.v());
            boolean active=i==selected;
            if(active||i==hover)d.fill(l+169,row,l+298,row+15,active?RED:0x3db56c50);
            int color=active?RED:i==hover?TEAL:INK;
            d.fill(a-6,b-6,a+6,b+6,CREAM);
            d.fill(a-5,b-5,a+5,b+5,color);
            String n=Integer.toString(i+1);
            d.drawText(textRenderer,n,a-3,b-4,CREAM,false);
            d.drawText(textRenderer,n,l+174,row+3,active?CREAM:RED,false);
            d.drawText(textRenderer,names[i],l+187,row+3,active?CREAM:INK,false);
        }
        boolean here=player(d,l,t);
        var stop=stops[selected];
        var location=site.point(stop.u(),stop.h(),stop.v());
        d.drawText(textRenderer,location.toShortString(),l+12,t+185,RED,false);
        var legend=text(here?"you":downstairs?"awayBase":"away");
        d.drawText(textRenderer,legend,l+294-textRenderer.getWidth(legend),t+185,here?TEAL:INK,false);
        int row=t+196;
        for(var line:textRenderer.wrapLines(tips[selected],283)){
            d.drawText(textRenderer,line,l+12,row,INK,false);
            row+=9;
        }
    }
    @Override public boolean shouldPause(){return false;}
}
