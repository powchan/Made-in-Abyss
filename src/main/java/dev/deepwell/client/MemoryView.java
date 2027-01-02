package dev.deepwell.client;

import dev.deepwell.explore.MemoryItem;
import dev.deepwell.explore.Pinhole;
import dev.deepwell.world.Stratum;
import java.util.ArrayList;
import net.minecraft.block.MapColor;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Draw bands of matching pixels once per row. No texture or native resource to leak. */
public final class MemoryView extends Screen {
    private static final int PAPER=0xfff4edda, SLATE=0xff273945, RUST=0xff963f34, GOLD=0xffc19462;
    private final ArrayList<Band> bands=new ArrayList<>();
    private final Text where;
    private final String at;
    private record Band(int x,int y,int end,int tint) {}
    public MemoryView(MemoryItem.Frame frame){
        super(Text.translatable("item.deepwell.recollection"));
        var layer=frame.surface()?Stratum.RIM:Stratum.at(frame.at().getY());
        where=frame.surface()?Text.translatable("deepwell.life.surface"):Text.literal(layer.numeral+"   ").append(Text.translatable(layer.key()));
        at=frame.at().toShortString();
        byte[] pixels=frame.pixels();
        for(int y=0;y<Pinhole.H;y++){
            for(int x=0;x<Pinhole.W;){
                int i=y*Pinhole.W+x,end=x+1;
                while(end<Pinhole.W&&pixels[y*Pinhole.W+end]==pixels[i])end++;
                bands.add(new Band(x,y,end,color(pixels[i]&255,y,layer)));
                x=end;
            }
        }
    }
    private static int color(int cell,int y,Stratum layer) {
        if(cell<4){
            int fog=switch(layer){
                case RIM->0xff8ca9b9;
                case FOREST->0xff54746b;
                case FAULT->0xff38424b;
                case GOBLETS->0xff706e7c;
                case SEA->0xff334658;
                case CITY->0xff382532;
                case VORTEX->0xff1d1a2f;
            };
            return fog+(y*32/Pinhole.H)*0x020201;
        }
        int c=MapColor.get(cell>>>2).color,shade=cell&3;
        int mult=116+shade*42;
        int r=15+(c>>16&255)*mult/256;
        int g=15+(c>>8&255)*mult/262;
        int b=20+(c&255)*mult/274;
        return 0xff000000|(r<<16)|(g<<8)|b;
    }
    @Override public void render(DrawContext d,int mx,int my,float dt){
        super.render(d,mx,my,dt);
        int k=Math.max(1,Math.min(9,Math.min((width-44)/Pinhole.W,(height-69)/Pinhole.H)));
        int w=Pinhole.W*k,h=Pinhole.H*k,x=(width-w)/2,y=(height-h)/2;
        d.fill(0,0,width,height,0x99242d36);
        d.fill(x-10,y-24,x+w+10,y+h+24,SLATE);
        d.fill(x-8,y-22,x+w+8,y+h+22,PAPER);
        d.fill(x-2,y-2,x+w+2,y+h+2,GOLD);
        d.fill(x-1,y-1,x+w+1,y+h+1,SLATE);
        d.fill(x,y-16,x+3,y-7,RUST);
        d.drawText(textRenderer,title,x+7,y-16,SLATE,false);
        d.drawText(textRenderer,where,x+w-textRenderer.getWidth(where),y-16,RUST,false);
        for(var band:bands){
            d.fill(x+band.x()*k,y+band.y()*k,x+band.end()*k,y+(band.y()+1)*k,band.tint());
        }
        d.drawText(textRenderer,at,x,y+h+7,SLATE,false);
        var footer=Text.translatable("deepwell.memory.close");
        d.drawText(textRenderer,footer,x+w-textRenderer.getWidth(footer),y+h+7,RUST,false);
    }
    @Override public boolean shouldPause(){return false;}
}
