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
    private static final int W = 306, H = 234;
    // Text ids are stable. Each optional field exercise sits next to
    // the route that leads to it, also for readers jumping from the map.
    private static final int[] TRAIL={19,20,44,33,34,35,36,37, 21,22,38,45, 23,24,39, 25,26,40,
            27,41,28,46, 29,42,47,48,49,50,51,52,53,30, 31,43,32};
    public static final int PAGES=19+TRAIL.length;
    private int textId(){return page<19?page:TRAIL[page-19];}
    private int landing(int layer){
        for(int i=0;i<TRAIL.length;i++)if(TRAIL[i]==19+layer*2)return 19+i;
        return 18;
    }
    public static final int AREA_X=40, DEPTH_X=151, NOTE_X=219;
    private static final int[] CHAPTERS={0,5,9,13,15,18};
    private final ButtonWidget[] route=new ButtonWidget[7], chapters=new ButtonWidget[6];
    private static final int PAPER = 0xFFF3EEE4, INK = 0x243744, TEAL = 0x31546A, GOLD = 0x963D32;
    private final float grace, limit, seconds;
    private final int known, visited, mail;
    private final boolean strict;
    private int page, x, y, top;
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
        top = (height - H) / 2;
        y = top + 18;
        for(int i=0;i<chapters.length;i++){
            final int index=i;
            chapters[i]=addDrawableChild(ButtonWidget.builder(Text.translatable("deepwell.book.tab."+i),
                    b -> turn(CHAPTERS[index]-page)).dimensions(x+10+i*48,top+28,46,18).build());
        }
        for(int i=0;i<route.length;i++){
            final int index=i;
            route[i]=addDrawableChild(ButtonWidget.builder(Text.translatable("deepwell.book.go"),
                    b -> turn(landing(index)-page)).dimensions(x+250,y+36+21*i,45,17).build());
        }
        prev = addDrawableChild(ButtonWidget.builder(Text.translatable("deepwell.book.prev"), b -> turn(-1))
                .dimensions(x+10,top+H-26,70,18).build());
        next = addDrawableChild(ButtonWidget.builder(Text.translatable("deepwell.book.next"), b -> turn(1))
                .dimensions(x+W-80,top+H-26,70,18).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
                .dimensions(x+W/2-28,top+H-26,56,18).build());
        turn(0);
    }

    private void turn(int delta) {
        page = Math.max(0,Math.min(PAGES-1,page+delta));
        for(var button:route)button.visible=page==18;
        prev.active = page > 0;
        next.active = page < PAGES-1;
    }

    @Override public boolean keyPressed(int key, int scancode, int mods) {
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_LEFT) {
            turn(key == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
            return true;
        }
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_6) {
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
        int y=top;
        d.fill(x+3,y+4,x+W+3,y+H+4,0x990A1017);
        d.fill(x-2,y-2,x+W+2,y+H+2,0xFF283A48);
        d.fill(x,y,x+W,y+H,PAPER);
        d.drawBorder(x+3,y+3,W-6,H-6,0xFFA9B3B5);
        d.fill(x+4,y+4,x+W-4,y+29,0xFF405A6B);
        d.drawText(textRenderer,Text.translatable("deepwell.book." + textId()),x+12,y+12,0xFFFBED,false);
        String count=(page+1)+" / "+PAGES;
        d.drawText(textRenderer,count,x+W-12-textRenderer.getWidth(count),y+12,0xEAD6AE,false);
        d.fill(x+10,y+201,x+W-10,y+202,0xFFA9B3B5);
        d.fill(x+4,y+4,x+8,y+28,0xFFBA594B);
        int tab=0;
        for(int i=1;i<CHAPTERS.length;i++)if(page>=CHAPTERS[i])tab=i;
        d.fill(x+10+48*tab,y+47,x+56+48*tab,y+49,0xFFB04739);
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
                note(d,mx,my,39,Content.METER,"route");
                note(d,mx,my,86,Band.at(3).item("imprint"),"refuge");
                note(d,mx,my,133,Band.at(5).item("imprint"),"village");
            }
            case 3 -> {
                recipe(d,mx,my,13,37,Catalog.ROPE.asItem(),8, null,Items.STRING,null,null,Items.STRING,null,null,Items.STRING,null);
                recipe(d,mx,my,163,37,Catalog.HEATER.asItem(),1,null,Content.ECHO,null,
                        Items.BRICK,Catalog.SHARD,Items.BRICK,null,Items.COPPER_INGOT,null);
                paragraph(d,111,Text.translatable("deepwell.book.advanced"),INK);
            }
            case 4 -> {
                int row = y + 36;
                for (var band : Stratum.values()) {
                    d.fill(x+10,row,x+W-10,row+18,band.ordinal()%2==0 ? 0xFFE2E5E2 : 0xFFF3EEE4);
                    d.fill(x+10,row,x+13,row+18,0xFF000000|band.color);
                    boolean seen = (visited & 1<<band.ordinal()) != 0;
                    d.drawText(textRenderer,band.numeral,x+17,row+5,seen ? TEAL : GOLD,false);
                    if (seen) d.fill(x+15,row+15,x+34,row+16,0xFF954238);
                    d.drawText(textRenderer,Text.translatable(band==Stratum.CITY?"deepwell.book.city_short":band.key()),x+AREA_X,row+5,TEAL,false);
                    d.drawText(textRenderer,band.top()+" ~ "+band.bottom(),x+DEPTH_X,row+5,INK,false);
                    d.drawText(textRenderer,Text.translatable("deepwell.note."+band.id),x+NOTE_X,row+5,INK,false);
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
                recipe(d,mx,my,163,37,Catalog.STONE_LIGHT.asItem(),2,null,null,null,Content.ECHO,Items.GLOWSTONE_DUST,Items.AMETHYST_SHARD,null,null,null);
                paragraph(d,111,Text.translatable("deepwell.book.cook"),INK);
            }
            case 9 -> {
                note(d,mx,my,39,Catalog.MIST_BUD.asItem(),"forest");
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
                note(d,mx,my,39,Band.CHART,"cities");
                note(d,mx,my,86,Items.SHIELD,"ambush");
                note(d,mx,my,133,Items.PAPER,"depth");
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
                note(d,mx,my,39,Band.CHART,"runestone");
                note(d,mx,my,86,Catalog.RIM_SEAL.asItem(),"chest");
                note(d,mx,my,133,Band.at(0).item("imprint"),"map");
            }
            case 18 -> {
                for (var layer : Stratum.values()) {
                    var band=Band.of(layer);
                    int yy=y+35+21*band.index();
                    if(band.index()%2==0)d.fill(x+10,yy,x+247,yy+19,0xFFE2E5E2);
                    d.fill(x+10,yy,x+13,yy+19,0xFF000000|layer.color);
                    d.drawText(textRenderer,layer.numeral,x+17,yy+5,TEAL,false);
                    d.drawText(textRenderer,Text.translatable("deepwell.book.area."+layer.id),x+39,yy+5,INK,false);
                    d.drawText(textRenderer,"Y "+layer.top()+" / "+layer.bottom(),x+163,yy+5,TEAL,false);
                }
            }
            default -> {
                for(int i=0;i<3;i++){
                    int row=37+i*48;
                    if(i==1)d.fill(x+10,y+row-3,x+W-10,y+row+42,0xFFE0E7E8);
                    note(d,mx,my,row,travelIcon(textId()-19,i),"page."+textId()+"."+i);
                }
            }
        }
        if (!hover.isEmpty()) d.drawItemTooltip(textRenderer, hover, mx, my);
    }

    private Item travelIcon(int leaf,int row) {
        if(leaf>=14)return switch(leaf+19){
            case 33 -> row==0?Catalog.HOIST.asItem():row==1?Catalog.MILL.asItem():Band.LAMP_HAT;
            case 34 -> row==0?Catalog.relic(Relic.STAR_COMPASS):row==1?Catalog.ROPE.asItem():Catalog.BAIT;
            case 35 -> row==0?Items.GOLD_NUGGET:row==1?Catalog.BEAK_NEST.asItem():Catalog.QUILL;
            case 36 -> row==0?Catalog.BEAK_SKULL.asItem():row==1?Catalog.FRIED_TROUT:Catalog.SASHIMI;
            case 37 -> row==0?Catalog.SPICE:row==1?Catalog.MISO:Catalog.STORED_LIVER;
            case 38 -> row==0?Catalog.LENS:row==1?Items.SPYGLASS:FieldJournal.BOOK;
            case 39 -> row==0?Catalog.FRUIT:row==1?Catalog.ROPE.asItem():Catalog.ROOT.asItem();
            case 40 -> row==0?Catalog.STEAM.asItem():row==1?Items.KELP:Band.at(3).item("leaf");
            case 41 -> row==0?Catalog.HAMA:row==1?Catalog.PAVING.asItem():Catalog.PRISM.asItem();
            case 42 -> row==0?Items.PAPER:row==1?Catalog.PLAN:Items.GLASS_BOTTLE;
            case 43 -> row==0?Catalog.WISP.asItem():row==1?Items.WATER_BUCKET:Catalog.DRESSING;
            case 44 -> row==0?Items.WATER_BUCKET:row==1?Items.TORCH:Content.ECHO;
            case 45 -> row==0?Items.WOODEN_SWORD:row==1?Items.GLASS_BOTTLE:Catalog.WHISTLES.get(2);
            case 46 -> row==0?Catalog.CRADLE.asItem():row==1?Catalog.SEALED:Items.PAPER;
            case 47 -> row==0?Items.WRITTEN_BOOK:row==1?Catalog.relic(Relic.GHOST_SEEK):Catalog.STAND.asItem();
            case 48 -> row==0?Items.SHEARS:row==1?Catalog.PEARL:Catalog.BENCH.asItem();
            case 49 -> row==0?Catalog.DARK_EYE.asItem():row==1?Items.ENDER_EYE:Items.HEART_OF_THE_SEA;
            case 50 -> row==0?Catalog.COCOON.asItem():row==1?Catalog.SILK:Items.SHIELD;
            case 51 -> row==0?Items.PUFFERFISH:row==1?Items.MAP:Catalog.RECORDER;
            case 52 -> row==0?Items.CHEST:row==1?Band.LAMP_HAT:Items.WRITABLE_BOOK;
            case 53 -> row==0?Catalog.relic(Relic.STAR_COMPASS):row==1?Items.NAME_TAG:Catalog.RECORDER;
            default -> throw new IllegalStateException("Unknown page "+leaf);
        };
        var layer=Stratum.values()[leaf/2];
        if((leaf&1)==0 && row==0)return Band.of(layer).item("landmark");
        if((leaf&1)==0 && row==1)return Band.CHART;
        return switch(leaf){
            case 0 -> Catalog.ROPE.asItem();
            case 1 -> row==0?Catalog.WHISTLES.get(0):row==1?Catalog.SEALED:Catalog.SILK_LINE.asItem();
            case 2 -> Catalog.UPSTREAM.asItem();
            case 3 -> row==0?Catalog.SCOPE.asItem():row==1?Catalog.FLUFF:FieldJournal.BOOK;
            case 4 -> Catalog.ROOT.asItem();
            case 5 -> row==0?Catalog.FRUIT:row==1?Catalog.PITCHER.asItem():Items.SHIELD;
            case 6 -> Band.of(layer).item("leaf");
            case 7 -> row==0?Catalog.SPINE:row==1?Catalog.WATER_CAP.asItem():Catalog.NEST.asItem();
            case 8 -> Catalog.relic(Relic.LIFE_STONE);
            case 9 -> row==0?Catalog.WHISTLES.get(3):row==1?Catalog.WHISTLES.get(4):Catalog.CRADLE.asItem();
            case 10 -> Catalog.IRON_RAIN.asItem();
            case 11 -> row==0?Catalog.SAMPLE:row==1?Catalog.SPRING_EGG:Catalog.TOLL.asItem();
            case 12 -> Catalog.RIB.asItem();
            default -> row==0?Catalog.ORGAN.asItem():row==1?Catalog.BOAT:Catalog.relic(Relic.IRON_SHEARS);
        };
    }

    private static String format(float n) {
        return String.format(Locale.ROOT,"%.2f",n).replaceFirst("\\.?0+$","");
    }

    private void paragraph(DrawContext d,int dy,Text t,int color) {
        paragraph(d,dy,t,color,14);
    }

    private void note(DrawContext d,int mx,int my,int dy,Item item,String name) {
        slot(d,mx,my,x+14,y+dy+4,item);
        paragraph(d,dy,Text.translatable("deepwell.book."+name),dy==86||dy==85 ? TEAL:INK,38);
    }

    private void catalogue(DrawContext d,int mx,int my,int start) {
        var all=Relic.JOURNAL;
        paragraph(d,38,Text.translatable("deepwell.book.index",Relic.counted(known),Integer.bitCount(visited)),TEAL);
        for (int i=start; i<Math.min(all.size(),start+8); i++) {
            var relic=all.get(i);
            boolean found=(known & relic.bit)!=0;
            int xx=x+13+(i%2)*142, yy=y+60+((i-start)/2)*26;
            d.fill(xx,yy,xx+138,yy+21,found ? 0xFFCDDFDD:0xFFE3DED2);
            slot(d,mx,my,xx+2,yy+2,Catalog.relic(relic));
            String label=Catalog.relic(relic).getName().getString();
            if(textRenderer.getWidth(label)>90)label=textRenderer.trimToWidth(label,81)+"…";
            d.drawText(textRenderer,label,xx+23,yy+7,found ? TEAL:INK,false);
            d.drawText(textRenderer,Stratum.values()[i/2].numeral,xx+116,yy+7,GOLD,false);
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
