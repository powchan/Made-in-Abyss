package dev.deepwell.client;

import dev.deepwell.wild.FieldJournal;
import dev.deepwell.world.Stratum;
import java.util.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.*;
import net.minecraft.text.*;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;
import static dev.deepwell.wild.FieldJournal.text;

/** The preview is a detached client model. No entity is added to the active world. */
public final class JournalScreen extends Screen {
    private static final int W=312,H=224;
    // These are saved profile keys. Never sort the underlying BitSets when
    // arranging the book by habitat. The splitjaw is filed in its usual home.
    private static final int[][] CHAPTERS={
        {75,76,77,92}, {78,79,80,67}, {82,93,81,73}, {83,84,68,85},
        {87,94,86}, {70,71,95,88,90,91,74,72}, {89}
    };
    private static final int[] OLD=java.util.stream.IntStream.range(0,FieldJournal.COUNT)
            .filter(i->i<67||i==69).toArray();
    private static final int LAST_CHAPTER=CHAPTERS.length-1;
    private static final int DARK=0xff243744,PAPER=0xfff7f3e6,TEAL=0xff395868,GOLD=0xff983e37,MUTED=0xff645d53;
    private boolean archive;
    private int focus;
    private ButtonWidget toggle;
    private final BitSet seen,studied;
    private int layer,slot,x,y;
    private ItemStack hover=ItemStack.EMPTY;
    private MobEntity model;
    public JournalScreen(int layer,BitSet seen,BitSet studied){
        super(text("title"));
        this.layer=MathHelper.clamp(layer,0,LAST_CHAPTER);this.seen=seen;this.studied=studied;
    }
    @Override protected void init(){
        x=(width-W)/2;y=(height-H)/2;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"),b->changeLayer(-1)).dimensions(x+6,y+24,15,17).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"),b->changeLayer(1)).dimensions(x+101,y+24,15,17).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"),b->close()).dimensions(x+259,y+202,47,17).build());
        toggle=addDrawableChild(ButtonWidget.builder(text("old"),b->toggle()).dimensions(x+195,y+202,61,17).build());
        select(layer,slot);
    }
    private static int activeCount(BitSet bits) {
        int total=0;
        for(int i=bits.nextSetBit(0);i>=0 && i<FieldJournal.COUNT;i=bits.nextSetBit(i+1))
            if(!FieldJournal.page(i).archived())total++;
        return total;
    }
    private int count(){return archive?Math.min(9,OLD.length-layer*9):CHAPTERS[layer].length;}
    private int entry(int row){return archive?OLD[layer*9+row]:CHAPTERS[layer][row];}
    public int index(){return entry(slot);}
    private int last(){return archive?(OLD.length-1)/9:LAST_CHAPTER;}
    private void changeLayer(int d){select(Math.floorMod(layer+d,last()+1),0);}
    private void row(int d){select(layer,Math.floorMod(slot+d,count()));}
    private void toggle(){
        if(!archive)focus=layer;
        archive=!archive;select(archive?0:focus,0);
    }
    public void openEntry(int key){
        if(key<0||key>=FieldJournal.COUNT)throw new IllegalArgumentException("No such page "+key);
        archive=FieldJournal.page(key).archived();
        if(archive){
            int k=Arrays.binarySearch(OLD,key);
            select(k/9,k%9);
        }else for(int i=0;i<CHAPTERS.length;i++)for(int j=0;j<CHAPTERS[i].length;j++)
            if(CHAPTERS[i][j]==key){select(i,j);return;}
    }
    public void select(int chapter,int page){
        layer=MathHelper.clamp(chapter,0,last());
        slot=MathHelper.clamp(page,0,count()-1);
        if(toggle!=null)toggle.setMessage(text(archive?"active":"old"));
        if(client!=null&&client.world!=null)model=FieldJournal.page(index()).type().create(client.world);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        switch(key) {
            case GLFW.GLFW_KEY_LEFT,GLFW.GLFW_KEY_A -> changeLayer(-1);
            case GLFW.GLFW_KEY_RIGHT,GLFW.GLFW_KEY_D -> changeLayer(1);
            case GLFW.GLFW_KEY_UP,GLFW.GLFW_KEY_W -> row(-1);
            case GLFW.GLFW_KEY_DOWN,GLFW.GLFW_KEY_S -> row(1);
            default -> {return super.keyPressed(key,scan,mods);}
        }
        return true;
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button==0&&mx>=x+6&&mx<x+115&&my>=y+44&&my<y+44+count()*17){
            select(layer,(int)((my-y-44)/17));return true;
        }
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseScrolled(double mx,double my,double hx,double vy){
        if(vy==0)return false;
        row(vy>0?-1:1);return true;
    }
    private void line(DrawContext d,Text t,int left,int top,int w,int color){
        var rows=textRenderer.wrapLines(t,w);
        if(rows.isEmpty())return;
        d.drawText(textRenderer,rows.get(0),x+left,y+top,color,false);
    }
    private void scaleLine(DrawContext d,Text t,int left,int top,int w,int color){
        float size=Math.min(1,w/(float)Math.max(1,textRenderer.getWidth(t)));
        var m=d.getMatrices();m.push();m.translate(x+left,y+top+(1-size)*4,0);m.scale(size,size,1);
        d.drawText(textRenderer,t,0,0,color,false);m.pop();
    }
    private void icon(DrawContext d,Item item,int left,int top,int mx,int my){
        var s=item.getDefaultStack();d.drawItem(s,x+left,y+top);
        if(mx>=x+left&&mx<x+left+16&&my>=y+top&&my<y+top+16)hover=s;
    }
    @Override public void renderBackground(DrawContext d,int mx,int my,float tick){
        super.renderBackground(d,mx,my,tick);
        d.fill(x-2,y-2,x+W+2,y+H+2,0xff211e1a);
        d.fill(x-1,y-1,x+W+1,y+H+1,0xffc59452);
        d.fill(x,y,x+W,y+H,PAPER);d.fill(x,y,x+W,y+21,DARK);
        d.fill(x,y+21,x+120,y+200,0xffe2e5df);
        d.fill(x+119,y+21,x+120,y+199,0xffb5986e);
        d.fill(x+4,y+199,x+W-4,y+200,0xffc0a571);
    }
    @Override public void render(DrawContext d,int mx,int my,float tick){
        super.render(d,mx,my,tick);
        hover=ItemStack.EMPTY;
        scaleLine(d,title,9,6,98,0xffffe9b5);
        var progress=text("progress",activeCount(seen),activeCount(studied));
        int len=Math.min(186,textRenderer.getWidth(progress));
        scaleLine(d,progress,W-len-8,6,len,0xffc2e3f0);
        var s=archive?null:Stratum.values()[layer];
        Text titleLayer=s==null?text("appendix",layer+1,last()+1):Text.literal(s.numeral+" ").append(Text.translatable(s.key()));
        scaleLine(d,titleLayer,25,29,72,TEAL);
        for(int i=0;i<count();i++){
            int top=y+44+i*17,j=entry(i);
            boolean hot=mx>=x+6&&mx<x+115&&my>=top&&my<top+16;
            if(i==slot||hot)d.fill(x+5,top,x+115,top+16,i==slot?TEAL:0xfff8eed4);
            int c=studied.get(j)?0xffcc693f:seen.get(j)?0xff659cb3:0xffa3947b;
            d.fill(x+9,top+6,x+13,top+10,c);
            scaleLine(d,FieldJournal.page(j).type().getName(),17,top-y+4,95,i==slot?PAPER:DARK);
        }
        int id=index();var a=FieldJournal.page(id);
        scaleLine(d,a.type().getName(),127,27,114,TEAL);
        // The original seven elder slots and the Emperor stay at their saved indices.
        boolean legacy=a.archived();
        boolean trader=a.role().equals("trader");
        Text mark=text(studied.get(id)?trader?"traded":a.friendly()?"interacted":"won":seen.get(id)?"stamp":"blank");
        if(!legacy)scaleLine(d,mark,248,27,55,studied.get(id)?GOLD:MUTED);
        d.fill(x+127,y+41,x+224,y+122,0xffb99e70);
        d.fill(x+128,y+42,x+223,y+121,0xffc7d6c2);
        d.fill(x+130,y+113,x+221,y+119,0xffacbfa8);
        if(model!=null){
            float span=Math.max(.8f,Math.max(model.getHeight()*1.27f,model.getWidth()*1.4f));
            int size=MathHelper.clamp((int)(69/span),12,67);
            int pointerX=mx,pointerY=my;
            // The field sketches have different proportions to hitboxes.
            // Limit pitch and yaw so wings and long arms stay inside the page.
            if(id>=67) {
                size=switch(id) {
                    case 67,84 -> (int)(size*.73f);
                    case 75 -> (int)(size*.69f);
                    case 77,80,83,90 -> (int)(size*.86f);
                    case 72,86 -> 17;
                    case 73 -> 24;
                    case 74 -> 21;
                    case 78,85 -> (int)(size*1.19f);
                    case 81 -> 18;
                    case 89 -> 9;
                    case 92 -> 10;
                    case 93 -> 49;
                    case 94 -> 19;
                    default -> size;
                };
                mx=x+90+MathHelper.clamp((mx-x-175)/4,-32,32);
                my=y+80+MathHelper.clamp((my-y-80)/6,-12,12);
            }
            InventoryScreen.drawEntity(d,x+128,y+42,x+223,y+121,size,.015f,mx,my,model);
            mx=pointerX;my=pointerY;
        }
        int j=231;
        scaleLine(d,text(a.role()),j,43,71,a.friendly()?TEAL:GOLD);
        scaleLine(d,text(a.habitat()),j,57,71,MUTED);
        line(d,text("health",a.hp()),j,76,74,DARK);
        line(d,text("armor",a.armor()),j,90,74,DARK);
        line(d,text("attack",a.damage()),j,104,74,DARK);
        if(legacy){
            scaleLine(d,text("legacy"),127,129,175,GOLD);
        }else{
            Item shown=a.friendly()?a.food():a.elder()?a.seal():null;
            if(shown!=null){
                scaleLine(d,text(trader?"price":a.friendly()?"food":"altar"),127,129,27,MUTED);
                icon(d,shown,154,125,mx,my);scaleLine(d,shown.getName(),171,129,47,TEAL);
            }
            int l=shown==null?127:220;
            scaleLine(d,text(trader?"goods":"drop"),l,129,25,MUTED);
            icon(d,a.product(),l+24,125,mx,my);
            scaleLine(d,a.product().getName(),l+41,129,303-l-41,TEAL);
        }
        d.fill(x+127,y+143,x+304,y+144,0xffc0a571);
        int top=149;
        for(var row:textRenderer.wrapLines(legacy?text("legacy_note"):a.notes(),175)){
            if(top>189)break;
            d.drawText(textRenderer,row,x+127,y+top,DARK,false);top+=11;
        }
        scaleLine(d,text("hint"),7,207,183,MUTED);
        if(!hover.isEmpty())d.drawItemTooltip(textRenderer,hover,mx,my);
    }
}
