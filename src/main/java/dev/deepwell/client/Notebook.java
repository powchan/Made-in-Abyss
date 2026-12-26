package dev.deepwell.client;

import dev.deepwell.Content;
import dev.deepwell.depth.Band;
import dev.deepwell.wild.FieldJournal;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Relic;
import dev.deepwell.world.Stratum;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Field notes are optional and local to the reader. No story or reward gates. */
public final class Notebook extends Screen {
    private static final int W = 306, H = 216, PAGES = 19;
    private static final int[] CHAPTERS={0,5,9,13,15};
    private static final String[] LANDMARK_ICONS={"rune","workshop","prize","token","wild_heart","arm","trophy"};
    private static final int PAPER = 0xFFEAE1C6, INK = 0x182B30, TEAL = 0x145C5F, GOLD = 0xA45D30;
    private final float grace, limit, seconds;
    private final int known, visited, mail;
    private final boolean strict;
    private int page, x, y;
    private ItemStack hover;
    private ButtonWidget prev, next;

    public Notebook(float grace, float limit, float seconds) {
        this(grace,limit,seconds,0,0,0,false);
    }

    public Notebook(float grace, float limit, float seconds, int known, int visited, int mail, boolean strict) {
        super(Text.translatable("deepwell.book"));
        this.grace = grace;
        this.limit = limit;
        this.seconds = seconds;
        this.known=known;
        this.visited=visited;
        this.mail=mail;
        this.strict=strict;
    }

    @Override protected void init() {
        x = (width - W) / 2;
        y = (height - H) / 2;
        prev = addDrawableChild(ButtonWidget.builder(Text.translatable("deepwell.book.prev"), b -> turn(-1))
                .dimensions(x+10,y+H-26,70,18).build());
        next = addDrawableChild(ButtonWidget.builder(Text.translatable("deepwell.book.next"), b -> turn(1))
                .dimensions(x+W-80,y+H-26,70,18).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
                .dimensions(x+W/2-28,y+H-26,56,18).build());
        turn(0);
    }

    private void turn(int delta) {
        page = Math.max(0,Math.min(PAGES-1,page+delta));
        prev.active = page > 0;
        next.active = page < PAGES-1;
    }

    @Override public boolean keyPressed(int key, int scancode, int mods) {
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_LEFT) {
            turn(key == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
            return true;
        }
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_5) {
            turn(CHAPTERS[key-GLFW.GLFW_KEY_1]-page);
            return true;
        }
        if (key == GLFW.GLFW_KEY_HOME || key == GLFW.GLFW_KEY_END) {
            turn(key == GLFW.GLFW_KEY_HOME ? -PAGES : PAGES);
            return true;
        }
        return super.keyPressed(key,scancode,mods);
    }

    @Override public void renderBackground(DrawContext d,int mx,int my,float dt) {
        super.renderBackground(d,mx,my,dt);
        d.fill(x+3,y+4,x+W+3,y+H+4,0x990A1017);
        d.fill(x-2,y-2,x+W+2,y+H+2,0xFF372D2C);
        d.fill(x,y,x+W,y+H,PAPER);
        d.drawBorder(x+3,y+3,W-6,H-6,0xFFB69F79);
        d.fill(x+4,y+4,x+W-4,y+29,0xFF14383D);
        d.drawText(textRenderer,Text.translatable("deepwell.book." + page),x+12,y+12,0xF9E8BF,false);
        String count=(page+1)+" / "+PAGES;
        d.drawText(textRenderer,count,x+W-12-textRenderer.getWidth(count),y+12,0x7CE9D5,false);
        d.fill(x+10,y+183,x+W-10,y+184,0xFFB69F79);
    }

    @Override public void render(DrawContext d,int mx,int my,float dt) {
        super.render(d,mx,my,dt);
        hover = ItemStack.EMPTY;
        switch (page) {
            case 0 -> {
                recipe(d,mx,my,13,38,Catalog.relic(Relic.STAR_COMPASS),1,
                        null,Items.DIAMOND,null, Items.COPPER_INGOT,Items.COMPASS,Items.COPPER_INGOT, null,Items.REDSTONE,null);
                recipe(d,mx,my,163,38,Content.METER,1,
                        null,Items.GLASS,null, Items.COPPER_INGOT,Items.COMPASS,Items.COPPER_INGOT, null,Items.REDSTONE,null);
                paragraph(d,111,Text.translatable("deepwell.book.start"),INK);
            }
            case 1 -> {
                paragraph(d,39,Text.translatable("deepwell.book.measure"),INK);
                d.fill(x+13,y+88,x+W-13,y+89,0xFFBFAB88);
                paragraph(d,99,Text.translatable("deepwell.book.rise",format(grace),format(limit),format(seconds)),TEAL);
                paragraph(d,151,Text.translatable("deepwell.book.rest"),GOLD);
            }
            case 2 -> {
                recipe(d,mx,my,13,37,Content.RELAY.asItem(),3,
                        null,Content.ECHO,null,Items.COPPER_INGOT,Items.REDSTONE,Items.COPPER_INGOT,null,Content.ECHO,null);
                ring(d,x+185,y+63,0xFF227678);
                ring(d,x+264,y+63,0xFFB04437);
                d.fill(x+201,y+62,x+245,y+64,0xFF725C40);
                for (int i=0;i<6;i++) d.fill(x+241+i,y+58+i,x+242+i,y+69-i,0xFF725C40);
                centered(d,"deepwell.book.safe",185,87,TEAL);
                centered(d,"deepwell.book.spill",264,87,GOLD);
                paragraph(d,111,Text.translatable("deepwell.book.relay"),INK);
            }
            case 3 -> {
                recipe(d,mx,my,13,37,Content.DEEP_RELAY.asItem(),1, null,null,null,
                        Content.RELAY.asItem(),Content.PRISM,Items.GOLD_INGOT,null,null,null);
                recipe(d,mx,my,163,37,Content.CHIME,1, null,Content.STAR,null,
                        Items.GOLD_INGOT,Content.PRISM,Items.GOLD_INGOT, null,Items.FEATHER,null);
                paragraph(d,111,Text.translatable("deepwell.book.advanced"),INK);
            }
            case 4 -> {
                int row = y + 36;
                for (var band : Stratum.values()) {
                    d.fill(x+10,row,x+W-10,row+18,band.ordinal()%2==0 ? 0xFFDCD3B9 : 0xFFEAE1C6);
                    d.fill(x+10,row,x+13,row+18,0xFF000000|band.color);
                    boolean seen = (visited & 1<<band.ordinal()) != 0;
                    d.drawText(textRenderer,band.numeral,x+17,row+5,seen ? TEAL : GOLD,false);
                    if (seen) d.fill(x+15,row+15,x+34,row+16,0xFF1A7760);
                    d.drawText(textRenderer,Text.translatable(band.key()),x+40,row+5,TEAL,false);
                    d.drawText(textRenderer,band.top()+" ~ "+band.bottom(),x+135,row+5,INK,false);
                    d.drawText(textRenderer,Text.translatable("deepwell.note."+band.id),x+219,row+5,INK,false);
                    row+=21;
                }
            }
            case 5 -> {
                recipe(d,mx,my,13,37,Catalog.WHISTLES.get(0),1, null,Items.STRING,null,
                        null,Items.COPPER_INGOT,Items.REDSTONE,null,Items.COPPER_INGOT,null);
                recipe(d,mx,my,163,37,Catalog.BENCH.asItem(),1, Items.COPPER_INGOT,Items.GLASS,Items.COPPER_INGOT,
                        Items.OAK_PLANKS,Items.CRAFTING_TABLE,Items.OAK_PLANKS,null,null,null);
                paragraph(d,111,Text.translatable("deepwell.book.dig"),INK);
            }
            case 6 -> {
                for (int i=0;i<5;i++) {
                    int yy=38+28*i;
                    slot(d,mx,my,x+14,y+yy,Catalog.WHISTLES.get(i));
                    paragraph(d,yy+2,Text.translatable("deepwell.book.rank"+i),i%2==0 ? INK : TEAL,38);
                }
            }
            case 7 -> {
                recipe(d,mx,my,13,37,Catalog.BOAT,2, Items.PAPER,Items.PAPER,Items.PAPER,
                        Items.STRING,Catalog.FLUFF,Items.STRING,null,Items.CHEST,null);
                recipe(d,mx,my,163,37,Catalog.BOX.asItem(),1, null,Items.PAPER,null,
                        Items.COPPER_INGOT,Items.CHEST,Items.COPPER_INGOT,null,null,null);
                paragraph(d,111,Text.translatable("deepwell.book.mail",mail),INK);
            }
            case 8 -> {
                recipe(d,mx,my,13,37,Catalog.POT.asItem(),1, null,null,null,Items.IRON_INGOT,null,Items.IRON_INGOT,
                        null,Items.COPPER_INGOT,null);
                recipe(d,mx,my,163,37,Catalog.ROPE.asItem(),8, null,Items.STRING,null,null,Items.STRING,null,null,Items.STRING,null);
                paragraph(d,111,Text.translatable("deepwell.book.cook"),INK);
            }
            case 9 -> {
                note(d,mx,my,39,Catalog.BERRY,"forest");
                note(d,mx,my,86,Catalog.SPINE,"spines");
                note(d,mx,my,133,Catalog.SHELL,"shell");
            }
            case 10 -> {
                note(d,mx,my,39,Catalog.SCALE.asItem(),"scale");
                note(d,mx,my,86,Catalog.PEARL,"price");
                note(d,mx,my,133,Catalog.STAND.asItem(),"display");
            }
            case 11 -> {
                paragraph(d,40,Text.translatable("deepwell.book.ascent"),INK);
                paragraph(d,103,Text.translatable(strict?"deepwell.book.strict":"deepwell.book.normal"),GOLD);
                paragraph(d,151,Text.translatable("deepwell.book.cleanse"),TEAL);
            }
            case 12 -> {
                note(d,mx,my,39,Catalog.BELL.asItem(),"summon");
                note(d,mx,my,86,Catalog.WHISTLES.get(3),"combat");
                note(d,mx,my,133,Catalog.HEART,"reward");
            }
            case 13,14 -> catalogue(d,mx,my,page==13 ? 0 : 8);
            case 15 -> {
                recipe(d,mx,my,13,37,Band.CHART,1,null,Items.PAPER,null,
                        Catalog.SHARD,Items.COMPASS,Catalog.SHARD,null,Content.ECHO,null);
                recipe(d,mx,my,163,37,FieldJournal.BOOK,1,null,null,null,
                        Items.BOOK,Items.FEATHER,Content.ECHO,null,null,null);
                paragraph(d,111,Text.translatable("deepwell.book.instruments"),INK);
            }
            case 16 -> {
                note(d,mx,my,39,Band.at(0).item("berry"),"farm");
                note(d,mx,my,86,Band.at(0).item("binding"),"tame");
                note(d,mx,my,133,Band.at(0).item("helmet"),"suit");
            }
            case 17 -> {
                note(d,mx,my,39,Band.at(0).item("guide"),"runestone");
                note(d,mx,my,86,Band.at(0).item("vault"),"chest");
                note(d,mx,my,133,Band.at(0).item("token"),"call");
            }
            case 18 -> {
                for (var layer : Stratum.values()) {
                    var band=Band.of(layer);
                    int yy=y+35+21*band.index();
                    if(band.index()%2==0)d.fill(x+10,yy,x+W-10,yy+19,0xFFDCD3B9);
                    d.fill(x+10,yy,x+13,yy+19,0xFF000000|layer.color);
                    d.drawText(textRenderer,layer.numeral,x+17,yy+5,TEAL,false);
                    d.drawText(textRenderer,Text.translatable("deepwell.hall."+layer.id),x+39,yy+5,INK,false);
                    int xx=x+157;
                    for(String name : LANDMARK_ICONS) {
                        slot(d,mx,my,xx,yy+1,band.item(name));
                        xx+=20;
                    }
                }
            }
        }
        if (!hover.isEmpty()) d.drawItemTooltip(textRenderer, hover, mx, my);
    }

    private static String format(float n) {
        return String.format(Locale.ROOT,"%.2f",n).replaceFirst("\\.?0+$","");
    }

    private void paragraph(DrawContext d,int dy,Text t,int color) {
        paragraph(d,dy,t,color,14);
    }

    private void note(DrawContext d,int mx,int my,int dy,Item item,String name) {
        slot(d,mx,my,x+14,y+dy+4,item);
        paragraph(d,dy,Text.translatable("deepwell.book."+name),dy==86 ? TEAL:INK,38);
    }

    private void catalogue(DrawContext d,int mx,int my,int start) {
        var all=Relic.values();
        paragraph(d,38,Text.translatable("deepwell.book.index",Integer.bitCount(known),Integer.bitCount(visited)),TEAL);
        for (int i=start; i<Math.min(all.length,start+8); i++) {
            var relic=all[i];
            boolean found=(known & relic.bit)!=0;
            int xx=x+13+(i%2)*142, yy=y+60+((i-start)/2)*26;
            d.fill(xx,yy,xx+138,yy+21,found ? 0xFFC9D8BB:0xFFE2D6B8);
            slot(d,mx,my,xx+2,yy+2,Catalog.relic(relic));
            d.drawText(textRenderer,Catalog.relic(relic).getName(),xx+23,yy+7,found ? TEAL:INK,false);
            d.drawText(textRenderer,i==14 ? "*" : Stratum.values()[i/2].numeral,xx+116,yy+7,GOLD,false);
        }
        paragraph(d,167,Text.translatable("deepwell.book.hover"),GOLD);
    }

    private void paragraph(DrawContext d,int dy,Text t,int color,int dx) {
        for (var line : textRenderer.wrapLines(t,W-dx-14)) {
            d.drawText(textRenderer,line,x+dx,y+dy,color,false);
            dy+=11;
        }
    }

    private void centered(DrawContext d,String key,int dx,int dy,int color) {
        Text text=Text.translatable(key);
        d.drawText(textRenderer,text,x+dx-textRenderer.getWidth(text)/2,y+dy,color,false);
    }

    private void ring(DrawContext d,int px,int py,int color) {
        for(int u=-16;u<=16;u++) for(int v=-16;v<=16;v++) {
            int r2=u*u+v*v;
            if(r2<=256 && (r2>=196 || r2<18)) d.fill(px+u,py+v,px+u+1,py+v+1,color);
        }
    }

    private void recipe(DrawContext d,int mx,int my,int dx,int dy,Item out,int count,Item... items) {
        int bx=x+dx, by=y+dy;
        for(int i=0;i<items.length;i++) {
            slot(d,mx,my,bx+(i%3)*18,by+(i/3)*18,items[i]);
        }
        d.drawText(textRenderer,">",bx+62,by+23,GOLD,false);
        slot(d,mx,my,bx+78,by+18,out);
        if(count>1)d.drawText(textRenderer,"x"+count,bx+99,by+23,TEAL,false);
        d.drawText(textRenderer,out.getName(),bx,by+59,TEAL,false);
    }

    private void slot(DrawContext d,int mx,int my,int left,int top,Item item) {
        d.fill(left,top,left+17,top+17,0xFFC4B797);
        d.fill(left+1,top+1,left+17,top+17,0xFFDCD2B8);
        if(item==null)return;
        ItemStack stack=new ItemStack(item);
        d.drawItem(stack,left+1,top+1);
        if(mx>=left && my>=top && mx<left+17 && my<top+17)hover=stack;
    }
}
