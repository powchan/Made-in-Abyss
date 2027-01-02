package dev.deepwell.explore;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Read-only vanilla inventory protocol. The client supplies a button number,
 * never a price, a target, a stack to award or an explorer identity.
 */
public final class ChoiceBoard extends GenericContainerScreenHandler {
    private record Button(Runnable action,boolean confirm){}
    private final SimpleInventory board;
    private final Map<Integer,Button> keys=new HashMap<>();
    private final ServerPlayerEntity reader;
    private final ServerWorld world;
    private final BooleanSupplier near;
    private final UUID who;
    private int opened;
    private boolean ended;

    private ChoiceBoard(int id,PlayerInventory inv,ServerPlayerEntity player,SimpleInventory icons,BooleanSupplier near) {
        super(ScreenHandlerType.GENERIC_9X4,id,inv,icons,4);
        board=icons;reader=player;world=player.getServerWorld();who=VillageBook.identity(player);
        this.near=near;
        opened=player.age;
    }
    public static Text label(String key,Object... args){return Text.translatable("deepwell.life."+key,args);}
    public static void open(ServerPlayerEntity p,String key,BooleanSupplier near,Consumer<ChoiceBoard> build){
        if(!p.isAlive()||p.isSpectator()||!p.currentScreenHandler.getCursorStack().isEmpty()||!near.getAsBoolean())return;
        p.openHandledScreen(new SimpleNamedScreenHandlerFactory((id,inv,viewer)->{
            ChoiceBoard menu=new ChoiceBoard(id,inv,p,new SimpleInventory(36),near);
            build.accept(menu);
            return menu;
        },label(key)));
    }
    @Override public boolean canUse(PlayerEntity p){
        return !ended&&p==reader&&reader.isAlive()&&!reader.isRemoved()&&!reader.isSpectator()
                &&reader.getWorld()==world&&who.equals(VillageBook.identity(reader))&&near.getAsBoolean();
    }
    public void put(int slot,ItemStack icon){
        board.setStack(slot,icon.copy());
    }
    public void hint(int slot,ItemConvertible item,Text name){
        var icon=new ItemStack(item);
        icon.setCustomName(name);
        put(slot,icon);
    }
    public void button(int slot,ItemConvertible item,Text name,Runnable action){
        hint(slot,item,name);
        keys.put(slot,new Button(action,false));
    }
    public void choose(int slot,ItemConvertible icon,Text name,Text cost,Runnable action){
        button(slot,icon,name,()->confirm(icon,name,cost,action));
    }
    private void confirm(ItemConvertible icon,Text name,Text cost,Runnable action){
        keys.clear();board.clear();opened=reader.age;
        hint(4,icon,name.copy().formatted(Formatting.YELLOW));
        hint(13,Items.PAPER,cost.copy().formatted(Formatting.GOLD));
        hint(24,Items.RED_CONCRETE,label("yes").copy().formatted(Formatting.RED));
        button(20,Items.LIME_CONCRETE,label("no"),this::close);
        keys.put(24,new Button(()->{close();action.run();},true));
        reader.sendMessage(name.copy().append(" · ").append(cost).formatted(Formatting.GOLD),false);
        reader.sendMessage(label("confirm").copy().formatted(Formatting.RED),false);
    }
    public void close(){
        ended=true;
        if(reader.currentScreenHandler==this)reader.closeHandledScreen();
    }
    @Override public boolean onButtonClick(PlayerEntity p,int id){
        if(id<0||id>=72||!canUse(p)||reader.currentScreenHandler!=this)return false;
        onSlotClick(id%36,id/36,SlotActionType.PICKUP,p);
        return true;
    }
    @Override public void onSlotClick(int slot,int button,SlotActionType type,PlayerEntity p){
        if(!canUse(p)||reader.currentScreenHandler!=this)return;
        var key=keys.get(slot);
        if(key!=null && type==SlotActionType.PICKUP && getCursorStack().isEmpty()){
            // Confirm on a deliberately different slot and button, after a reading interval.
            if(key.confirm){
                if(button==1&&reader.age-opened>=40)key.action.run();
                else reader.sendMessage(label("confirm"),true);
            }else if(button==0)key.action.run();
        }
        if(!ended&&reader.currentScreenHandler==this)syncState();
    }
    @Override public ItemStack quickMove(PlayerEntity p,int index){return ItemStack.EMPTY;}
}
