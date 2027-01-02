package dev.deepwell.wild;

import dev.deepwell.explore.*;
import dev.deepwell.ruins.SiteUse;
import dev.deepwell.world.UnderMarket;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import static dev.deepwell.explore.VillageLives.*;
import static dev.deepwell.explore.ChoiceBoard.label;

/** The shelves are real places, but never inventories. A client may inspect
 * a small page of the collection. There is no network path to withdraw it. */
public final class Gallery {
    private Gallery(){}
    public static void refresh(ServerWorld w,int latest){
        var site=village(w);
        if(!UnderMarket.exists(w,site))return;
        for(int house=1;house<=6;house++){
            if(latest!=0&&latest!=house)continue;
            var pos=UnderMarket.rack(site,house);
            var chunk=w.getChunkManager().getWorldChunk(pos.getX()>>4,pos.getZ()>>4);
            if(chunk==null||!(chunk.getBlockEntity(pos) instanceof StandEntity stand)||stand.house()!=house)continue;
            var list=VillageBook.get(w).shelf(house);
            if(list.isEmpty()){stand.project(ItemStack.EMPTY,0);continue;}
            int n=latest==house?list.size()-1:Math.min(list.size()-1,stand.position());
            stand.project(list.get(n),n);
        }
    }
    private static boolean near(StandEntity stand,ServerPlayerEntity p){
        var w=p.getServerWorld();
        return stand.getWorld()==w&&!stand.isRemoved()&&p.getBlockPos().getSquaredDistance(stand.getPos())<=36
               &&inside(w,p.getBlockPos())&&p.isAlive()&&!p.isSpectator();
    }
    /** A replacement must be empty and deliberately installed on the original mark. */
    public static boolean repair(StandEntity stand,ServerPlayerEntity p){
        if(!p.isSneaking()||!p.getMainHandStack().isEmpty()||!stand.display().isEmpty()||!near(stand,p))return false;
        var w=p.getServerWorld();var site=village(w);
        if(!UnderMarket.exists(w,site))return false;
        for(int k=1;k<=6;k++)if(stand.getPos().equals(UnderMarket.rack(site,k))){
            stand.assign(k);
            refresh(w,k);
            say(p,"rack.fixed",label("name."+k));return true;
        }
        return false;
    }
    public static void read(StandEntity stand,ServerPlayerEntity p){
        if(!near(stand,p)||stand.house()==0)return;
        int key=stand.house();
        var list=VillageBook.get(p.getServerWorld()).shelf(key);
        if(list.isEmpty()){say(p,"rack.empty",label("name."+key),label("wish."+key));return;}
        if(p.isSneaking()){
            int n=(stand.position()+1)%list.size();
            stand.project(list.get(n),n);say(p,"rack.view",n+1,list.size(),list.get(n).getName());return;
        }
        page(stand,p,Math.min(stand.position(),list.size()-1)/16);
    }
    static void page(StandEntity stand,ServerPlayerEntity p,int page){
        int key=stand.house();
        var list=VillageBook.get(p.getServerWorld()).shelf(key);
        ChoiceBoard.open(p,"shelves",()->near(stand,p)&&stand.house()==key,b->{
            b.hint(4,Items.GLASS_PANE,label("rack.help",label("name."+key)));
            for(int n=page*16;n<Math.min(list.size(),page*16+16);n++)b.put(9+n%16,list.get(n));
            if(page>0)b.button(27,Items.ARROW,label("left"),()->{b.close();page(stand,p,page-1);});
            if(list.size()>(page+1)*16)b.button(35,Items.ARROW,label("right"),()->{b.close();page(stand,p,page+1);});
        });
    }
    public static void broken(StandEntity stand,ServerPlayerEntity p,BlockPos at){
        int house=stand.house();
        if(house<1||p.isCreative()||p.isSpectator())return;
        var w=p.getServerWorld();
        if(!UnderMarket.rack(village(w),house).equals(at))return;
        int price=VillageBook.get(w).shelf(house).isEmpty()?1:8;
        SiteUse.owe(p,at,price);
        say(p,"rack.broken",label("name."+house));
    }
}
