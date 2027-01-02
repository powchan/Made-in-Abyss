package dev.deepwell.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.client.gui.screen.ingame.BookScreen;
import net.minecraft.text.TranslatableTextContent;

import static dev.deepwell.explore.ChoiceBoard.label;

/**
 * Field-book presentation for the server's four-row choice panels. Use the
 * vanilla button packet. No client inventory prediction or cursor stack.
 * Chests with literal names, even identical Chinese names, are left alone.
 */
public final class LedgerScreen extends Screen {
    private static final int W=312,H=222,INK=0xff263845,BLUE=0xff38576a,
            WATER=0xff608398,PALE=0xffc4d5d7,PAPER=0xfff8f2e2,IVORY=0xfffff9ed,
            LINE=0xffc9c0aa,BRASS=0xffb18a4f,RED=0xff993d30;
    private final GenericContainerScreenHandler menu;
    private final String page;
    private final List<Integer> visible=new ArrayList<>(24);
    private int focus=-1,delay;
    private boolean confirming;
    private static final String PREFIX="deepwell.life.";
    private LedgerScreen(GenericContainerScreen view,String page){
        super(view.getTitle());
        this.menu=view.getScreenHandler();
        this.page=page;
    }
    private static String key(Text text){
        if(text.getContent() instanceof TranslatableTextContent c&&c.getKey().startsWith(PREFIX))
            return c.getKey().substring(PREFIX.length());
        return "";
    }
    public static void observe(MinecraftClient mc){
        if(mc.player==null||!(mc.currentScreen instanceof GenericContainerScreen view))return;
        var handler=view.getScreenHandler();
        if(handler!=mc.player.currentScreenHandler||handler.getRows()!=4)return;
        String key=key(view.getTitle());
        switch(key){
            case "name.1","name.2","name.3","name.4","name.5","name.6","name.7","name.8","name.9","name.10","name.11","name.12",
                    "engrave","eye","town","settle","shelves","old","reunion","request","requests","delivery"->mc.setScreen(new LedgerScreen(view,key));
            default->{}
        }
    }
    private ItemStack stack(int slot){return menu.getSlot(slot).getStack();}
    private boolean confirm(){
        return stack(24).isOf(Items.RED_CONCRETE)&&stack(20).isOf(Items.LIME_CONCRETE)
                &&key(stack(24).getName()).equals("yes");
    }
    private int columns(){return visible.size()>14?3:2;}
    private int widthOf(){return 192/columns();}
    private int left(){return (width-W)/2;}
    private int top(){return (height-H)/2;}
    private int hit(double mx,double my){
        int x=(int)Math.floor(mx)-left(),y=(int)Math.floor(my)-top();
        if(confirming){
            if(y>=157&&y<185){
                if(x>=16&&x<145)return 20;
                if(x>=166&&x<296)return 24;
            }
            return -1;
        }
        x-=9;y-=34;
        if(x<0||y<0||x>=192||y>=161)return -1;
        int n=y/23*columns()+x/widthOf();
        return n<visible.size()?visible.get(n):-1;
    }
    @Override public void tick(){
        if(client==null||client.player==null||client.player.currentScreenHandler!=menu||!client.player.isAlive()){
            if(client!=null)client.setScreen(null);
            return;
        }
        refresh();
        if(delay>0)delay--;
    }
    private void refresh(){
        boolean now=confirm();
        if(now!=confirming){focus=-1;confirming=now;delay=now?41:0;}
        visible.clear();
        if(!confirming)for(int i=0;i<36;i++)if(!stack(i).isEmpty())visible.add(i);
    }
    /** A public copy of a donated diary. Keep Minecraft's own text filtering
     * and page navigation. No interactive text, commands, links or hover events.
     * The book stays in the village, including when the reader disconnects. */
    private static final class ReadingCopy extends BookScreen {
        ReadingCopy(ItemStack item){super(BookScreen.Contents.create(item.copy()));}
        @Override public net.minecraft.text.Style getTextStyleAt(double x,double y){return null;}
        @Override public boolean handleTextClick(net.minecraft.text.Style style){return false;}
    }
    private void send(int slot,int button){
        if(client==null||client.player==null||client.interactionManager==null||client.player.currentScreenHandler!=menu
                ||slot<0||slot>=36||stack(slot).isEmpty())return;
        if(!confirming&&button==0&&object(slot)){
            if(page.equals("shelves")&&stack(slot).isOf(Items.WRITTEN_BOOK)){
                var reader=new ReadingCopy(stack(slot));
                close();client.setScreen(reader);return;
            }
            var photo=dev.deepwell.explore.MemoryItem.read(stack(slot));
            if(photo!=null){close();client.setScreen(new MemoryView(photo));return;}
        }
        if(confirming){
            if(slot==24&&(delay>0||button!=1))return;
            if(slot!=20&&slot!=24)return;
        }
        client.interactionManager.clickButton(menu.syncId,slot+36*button);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button!=0&&button!=1)return false;
        refresh();
        if(mx>=left()+W-28&&mx<left()+W-4&&my>=top()&&my<top()+26){close();return true;}
        int target=hit(mx,my);
        if(target>=0){focus=target;send(target,button);}
        return true;
    }
    @Override public boolean keyPressed(int code,int scan,int mods){
        if(code==256||client!=null&&client.options.inventoryKey.matchesKey(code,scan)){close();return true;}
        if(confirming)return true;
        int n=visible.size();if(n==0)return true;
        int step=switch(code){case 262,258->1;case 263->-1;case 264->columns();case 265->-columns();default->0;};
        if(step!=0){
            focus=visible.get(focus<0?0:Math.floorMod(visible.indexOf(focus)+step,n));return true;
        }
        if(code==257||code==32){send(focus,0);return true;}
        return super.keyPressed(code,scan,mods);
    }
    @Override public void close(){
        if(client!=null&&client.player!=null&&client.player.currentScreenHandler==menu)client.player.closeHandledScreen();
        else super.close();
    }
    @Override public boolean shouldPause(){return false;}

    private void write(DrawContext d,Text text,int x,int y,int w,int color){
        String raw=text.getString();
        if(textRenderer.getWidth(raw)>w)raw=textRenderer.trimToWidth(raw,w-8)+"…";
        d.drawText(textRenderer,raw,x,y,color,false);
    }
    private int wrap(DrawContext d,Text text,int x,int y,int w,int color,int lines){
        String raw=text.getString();
        // Keep closing marks off the left margin of the narrow detail column.
        if(raw.codePoints().anyMatch(c->c>=0x3400&&c<=0x9fff)&&!raw.contains("\n")){
            while(!raw.isEmpty()&&lines-->0){
                String row=textRenderer.trimToWidth(raw,w);
                if(row.isEmpty())break;
                int i=row.length();
                while(i>1&&i<raw.length()&&("。，！？；：、）’”》」】…".indexOf(raw.charAt(i))>=0||
                    "（‘“《「【".indexOf(raw.charAt(i-1))>=0)){
                    i=raw.offsetByCodePoints(i,-1);
                    if(i==0){i=row.length();break;}
                }
                String part=raw.substring(0,i);
                if(lines==0&&i<raw.length())part=textRenderer.trimToWidth(part,w-8)+"…";
                d.drawText(textRenderer,part,x,y,color,false);y+=12;
                raw=raw.substring(i).stripLeading();
            }
            return y;
        }
        for(var row:textRenderer.wrapLines(Text.literal(raw),w)){
            if(lines--<=0)break;
            d.drawText(textRenderer,row,x,y,color,false);y+=12;
        }
        return y;
    }
    private void star(DrawContext d,int x,int y,int color){
        d.fill(x-5,y,x+6,y+1,color);d.fill(x,y-6,x+1,y+7,color);
        d.fill(x-1,y-2,x+2,y+3,color);d.fill(x-2,y-1,x+3,y+2,color);
    }
    private void frame(DrawContext d,int x,int y){
        d.fill(0,0,width,height,0x7e152331);
        d.fill(x+3,y+4,x+W+4,y+H+4,0x8313212c);
        d.fill(x,y,x+W,y+H,INK);d.fill(x+1,y+1,x+W-1,y+H-1,PAPER);
        d.fill(x+1,y+1,x+W-1,y+25,BLUE);
        d.fill(x+1,y+25,x+W-1,y+27,BRASS);
        d.fill(x+9,y,x+23,y+30,RED);
        star(d,x+16,y+13,IVORY);
        write(d,title,x+31,y+9,248,IVORY);
        d.drawText(textRenderer,"×",x+W-17,y+9,IVORY,false);
        d.fill(x+10,y+198,x+W-10,y+199,LINE);
        write(d,label(confirming?"ui.cancel":"ui.keys"),x+12,y+206,287,BLUE);
    }
    private void choice(DrawContext d,int x,int y,int hover){
        var icon=stack(4);
        d.fill(x+14,y+40,x+W-14,y+76,0xffe9debf);
        d.drawItem(icon,x+23,y+50);
        wrap(d,icon.getName(),x+48,y+48,242,INK,2);
        star(d,x+21,y+94,RED);
        write(d,label("ui.cost"),x+33,y+90,248,RED);
        wrap(d,stack(13).getName(),x+20,y+106,W-40,INK,4);
        d.fill(x+16,y+157,x+145,y+185,hover==20?WATER:BLUE);
        d.fill(x+166,y+157,x+296,y+185,delay>0?0xff937f70:hover==24?0xffb04735:RED);
        write(d,label("ui.leave"),x+27,y+167,112,IVORY);
        if(delay>0){
            write(d,label("ui.delay",(delay+19)/20),x+176,y+167,113,IVORY);
            d.fill(x+166,y+183,x+166+130*(41-delay)/41,y+185,0xffffd174);
        }else write(d,label("ui.agree"),x+176,y+167,113,IVORY);
    }
    private Text caption(int slot,ItemStack item){
        if(page.equals("engrave")){
            if(slot==11)return label("ui.engrave");
            if(slot==6)return label("ui.look");
        }
        if(page.equals("eye")&&slot==8||page.equals("town")&&slot==6||page.equals("settle")&&slot==22)
            return label("ui.repay");
        if(page.equals("settle")){
            String k=switch(slot){
                case 4->"due";case 10->"pay";case 13->"sorry";case 16->"sweep";default->"";};
            if(!k.isEmpty())return label("ui."+k);
        }
        if(page.equals("eye")){
            if(slot==4)return label("ui.note");
            if(slot==15)return label("ui.knowledge");
            if(slot>=11&&slot<=15)return label("loss."+(1<<(slot-11)));
            if(slot==22)return label("ui.bind");
            if(slot>=28&&slot<=33)return label("ui.body."+(slot-27));
        }
        if(page.equals("town")){
            String key=switch(slot){
                case 0->"body";case 1->"trait";case 4->"produce";case 7->"bag";case 8->"years";
                case 10->"home";case 13->"craft";case 16->"wish";case 17->"orders";case 22->"heir";case 34->"end";default->"";};
            if(!key.isEmpty())return label("ui."+key);
        }
        if(page.equals("reunion")||page.startsWith("name.")&&page.length()==6&&page.charAt(5)>='1'&&page.charAt(5)<='6'){
            String key=switch(slot){
                case 0->"want";case 1->"where";case 4->page.equals("reunion")?"prior":"talk";
                case 8->"keepsake";
                case 11->switch(key(item.getName())){
                    case "offerFor"->"offer";case "leaveFor"->"gift";case "kept"->"done";default->"noDeal";
                };
                case 13->"shelf";case 16->"roll";case 21->"role";
                case 18->switch(key(item.getName())){
                    case "private.swap"->"barter";case "private.gone"->"sold";default->"private";};
                case 19->"story";
                case 22->key(item.getName()).equals("unlock")?"locked":"ask";
                case 25->"orders";case 31->"how";default->"";
            };
            if(!key.isEmpty())return label("ui."+key);
        }
        if(page.equals("request")){
            if(slot==31)return label("ui.orders");
            if(slot>=9&&slot<=20&&key(item.getName()).equals("request.want"))return slot<=14?label("ui.need."+(slot-8)):item.getItem().getName();
        }
        if(page.equals("delivery")&&slot==11)
            return label(key(item.getName()).equals("request.send")?"ui.send":"ui.noDeal");
        if(page.equals("name.7")){
            String id=switch(slot){
                case 0->"whistle";case 1->"advice";case 4->"days";case 8->"gear";case 11->"water";case 13->"food";
                case 15->"shelter";case 19->"spar";case 22->"pause";case 25->"moves";
                case 31->switch(key(item.getName())){
                    case "practice.collect"->"claim";case "practice.apply"->"apply";default->"progress";};
                default->"";
            };
            if(!id.isEmpty())return label("ui."+id);
        }
        if(page.equals("name.9")||page.equals("name.10")||page.equals("name.11")||page.equals("name.12")){
            if(slot==0)return label("ui.talk");
            if(slot==25)return label("ui.orders");
            if(slot==7)return label("ui.reserve");
            if(slot==20)return label(switch(key(item.getName())){
                case "loan.bound"->"ui.bound";
                case "loan.bring"->"ui.bring";
                default->"ui.loan";
            });
            if(slot==5)return label(page.equals("name.12")?"ui.roll":page.equals("name.10")?"ui.kettle":"ui.weaver");
            if(slot==16)return label(switch(key(item.getName())){
                case "arcade.eat" -> "ui.eat";
                case "arcade.feed" -> "ui.feed";
                case "arcade.weave" -> "ui.weave";
                default -> "ui.picture";
            });
            if(slot==18)return label("ui.recent");
        }
        if(page.equals("name.8")){
            String key=switch(slot){
                case 4->"route";case 6->"trace";case 8->"exit";case 18->"compare";case 26->"glassA";case 27->"glassB";case 11->"sample";case 15->"bout";
                case 20->"return";case 22->"scan";case 24->"evade";case 31->"choice";default->"";};
            if(!key.isEmpty())return label("ui."+key);
        }
        return item.getName();
    }
    private boolean object(int slot){
        if(page.equals("request")||page.equals("engrave"))return slot==4;
        if(page.equals("delivery"))return slot==4||slot==10;
        if(page.equals("town"))return slot==19||slot==20;
        if(page.equals("shelves"))return slot>=9&&slot<27;
        if(page.equals("reunion")&&(slot==6||slot==7))return true;
        return slot==10&&(page.equals("reunion")||page.startsWith("name."));
    }
    private boolean danger(int slot){
        return page.equals("engrave")&&slot==11||slot==18&&key(stack(slot).getName()).equals("private.swap")
            ||page.equals("name.11")&&slot==20&&key(stack(slot).getName()).equals("loan.ask")
            ||page.equals("request")&&slot>=9&&slot<=20&&key(stack(slot).getName()).equals("request.want")
                ||page.equals("delivery")&&slot==11&&key(stack(slot).getName()).equals("request.send")
                ||page.equals("town")&&slot==34||page.equals("eye")&&slot>=11&&slot!=22
                ||page.equals("name.8")&&(slot==11||slot==15||slot==18)
                ||slot==11&&(key(stack(slot).getName()).equals("offerFor")||key(stack(slot).getName()).equals("leaveFor"));
    }
    private void journal(DrawContext d,int x,int y,int hover,int mx,int my){
        int selected=hover>=0?hover:visible.contains(focus)?focus:visible.isEmpty()?-1:
                page.equals("reunion")&&visible.contains(4)?4:visible.get(0);
        int cols=columns(),cw=widthOf();
        for(int i=0;i<visible.size();i++){
            int slot=visible.get(i),px=x+9+i%cols*cw,py=y+34+i/cols*23;
            ItemStack item=stack(slot);
            boolean mark=slot==selected;
            d.fill(px,py,px+cw-3,py+21,mark?BLUE:object(slot)?0xffe3d7bb:IVORY);
            d.fill(px,py,px+2,py+21,danger(slot)?RED:mark?BRASS:PALE);
            d.drawItem(item,px+4,py+2);
            write(d,caption(slot,item),px+22,py+6,cw-27,mark?IVORY:danger(slot)?RED:INK);
        }
        d.fill(x+205,y+34,x+302,y+193,0xffe4e9e2);
        d.fill(x+205,y+34,x+302,y+36,WATER);
        if(selected>=0){
            ItemStack item=stack(selected);
            d.drawItem(item,x+245,y+43);
            int end=wrap(d,item.getName(),x+212,y+67,83,danger(selected)?RED:INK,page.equals("eye")?6:10);
            if(page.equals("eye")&&selected>=28&&selected<=33){
                d.fill(x+212,end+1,x+295,end+2,LINE);
                wrap(d,label("trait."+(selected-27)),x+212,end+7,83,BLUE,Math.max(1,(y+188-end)/12));
            }else if(page.equals("eye")&&selected>=11&&selected<=15){
                d.fill(x+212,end+1,x+295,end+2,LINE);
                wrap(d,label("result."+(1<<(selected-11))),x+212,end+7,83,RED,Math.max(1,(y+188-end)/12));
            }else if(page.equals("shelves")&&object(selected)&&item.isOf(Items.WRITTEN_BOOK)&&end<=y+156){
                wrap(d,label("ui.read"),x+212,y+156,83,BLUE,3);
            }else if(danger(selected)&&end<=y+156)wrap(d,label("ui.preview"),x+212,y+156,83,RED,3);
            if(hover>=0&&object(hover))d.drawItemTooltip(textRenderer,item,mx,my);
        }
    }
    @Override public void render(DrawContext d,int mx,int my,float dt){
        refresh();int x=left(),y=top(),hover=hit(mx,my);
        frame(d,x,y);
        if(confirming)choice(d,x,y,hover);
        else journal(d,x,y,hover,mx,my);
    }
}
