package dev.deepwell.client;

import dev.deepwell.Deepwell;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Independent axes: rotate the case or change the water line.
 * Nothing is sent back to the server. An observation never spends a relic. */
public final class CompassView extends Screen {
    private static final Identifier PLATE=Deepwell.id("textures/gui/compass_study.png");
    private static final int W=298,H=187;
    private static final int INK=0xff233942,RUST=0xff963d31,MOSS=0xff33666b,CREAM=0xfffaf0d3;
    private int turn,depth,clock;
    private boolean lowering,wet,rotated;
    private double dragged;

    public CompassView(){super(label("title"));}
    private static Text label(String name){return Text.translatable("deepwell.study."+name);}
    @Override public void tick(){
        clock++;
        depth=Math.max(0,Math.min(128,depth+(lowering?8:-8)));
        if(depth==128)wet=true;
        if(client==null||client.player==null||client.world==null||!Deepwell.inside(client.world)||
                !client.player.getMainHandStack().isOf(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.STAR_COMPASS)))close();
    }
    private void rotate(int sign){turn=Math.floorMod(turn+sign,16);rotated=true;}
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key==263||key==262){rotate(key==263?-1:1);return true;}
        if(key==32){lowering=!lowering;return true;}
        return super.keyPressed(key,scan,mods);
    }
    private int button(double mx,double my){
        double x=mx-(width-W)/2,y=my-(height-H)/2;
        if(y>=159&&y<177){
            if(x>=10&&x<72)return 1;
            if(x>=76&&x<138)return 2;
            if(x>=147&&x<288)return 3;
        }
        return 0;
    }
    @Override public boolean mouseClicked(double mx,double my,int key){
        int action=button(mx,my);
        if(key==0&&action!=0){
            if(action==3)lowering=!lowering;
            else rotate(action==1?-1:1);
            return true;
        }
        return super.mouseClicked(mx,my,key);
    }
    @Override public boolean mouseDragged(double mx,double my,int key,double dx,double dy){
        int l=(width-W)/2,t=(height-H)/2;
        if(key==0&&mx>=l+10&&mx<l+138&&my>=t+26&&my<t+154){
            dragged+=dx;
            if(Math.abs(dragged)>8){rotate(dragged<0?-1:1);dragged=0;}
            return true;
        }
        return super.mouseDragged(mx,my,key,dx,dy);
    }
    private void note(DrawContext d,int x,int y,boolean seen,String name){
        d.fill(x,y,x+3,y+9,seen?MOSS:RUST);
        d.drawText(textRenderer,label(name),x+7,y,seen?MOSS:RUST,false);
        int row=y+14;
        for(var line:textRenderer.wrapLines(label(name+(seen?".seen":".ask")),136)){
            d.drawText(textRenderer,line,x,row,INK,false);
            row+=10;
        }
    }
    private void drawButton(DrawContext d,Text name,int x,int y,int w,boolean hot){
        d.fill(x,y,x+w,y+17,hot?RUST:INK);
        d.drawText(textRenderer,name,x+(w-textRenderer.getWidth(name))/2,y+4,CREAM,false);
    }
    @Override public void render(DrawContext d,int mx,int my,float dt){
        super.render(d,mx,my,dt);
        int l=(width-W)/2,t=(height-H)/2;
        d.fill(0,0,width,height,0x77131e29);
        d.fill(l,t,l+W,t+H,INK);
        d.fill(l+2,t+2,l+W-2,t+H-2,0xffc59969);
        d.fill(l+4,t+4,l+W-4,t+H-4,CREAM);
        d.fill(l+7,t+7,l+W-7,t+22,INK);
        d.fill(l+7,t+7,l+14,t+22,RUST);
        d.drawText(textRenderer,title,l+18,t+10,CREAM,false);
        var keys=label("keys");
        d.drawText(textRenderer,keys,l+285-textRenderer.getWidth(keys),t+10,CREAM,false);
        int x=l+10,y=t+26;
        d.drawTexture(PLATE,x,y,(turn%4)*128f,(turn/4)*128f,128,128,512,512);
        if(depth>0){
            int level=y+128-depth;
            d.fill(x,level,x+128,y+128,0x462591ba);
            d.fill(x,level,x+128,level+2,0xb5c6efeb);
            for(int i=0;i<10;i++){
                int p=x+3+Math.floorMod(i*47+clock/2,109);
                int q=level+4+(i*23+clock/3)%125;
                if(q<y+127)d.fill(p,q,p+5+i%6,q+1,0x7789d7df);
            }
        }
        note(d,l+148,t+30,rotated,"turn");
        d.fill(l+147,t+88,l+288,t+89,0xffc5ad86);
        note(d,l+148,t+95,wet,"water");
        int hit=button(mx,my);
        drawButton(d,label("left"),l+10,t+159,62,hit==1);
        drawButton(d,label("right"),l+76,t+159,62,hit==2);
        drawButton(d,label(lowering?"raise":"lower"),l+147,t+159,141,hit==3);
    }
    @Override public boolean shouldPause(){return false;}
}
