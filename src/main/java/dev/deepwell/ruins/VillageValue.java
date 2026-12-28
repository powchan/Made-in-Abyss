package dev.deepwell.ruins;

import dev.deepwell.explore.Catalog;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * A price belongs to a particular villager. Only the village as a whole
 * accepts either profession's favourite materials as compensation. Never
 * infer a value for personal relics, containers or other player equipment.
 */
public final class VillageValue {
    private VillageValue() {}

    public record Offer(int cost,Item output,int count) {}

    public static Offer buy(boolean weaver,ItemStack held) {
        if(held.isOf(Catalog.PEARL))return weaver
                ?new Offer(1,Catalog.SILK,2):new Offer(1,Catalog.HERB_SOUP,1);
        if(weaver){
            if(held.isOf(Catalog.SILK))return new Offer(4,Catalog.GEBURO,1);
            if(held.isOf(Catalog.FLUFF))return new Offer(4,Catalog.PEARL,1);
            if(held.isOf(Catalog.PLUME))return new Offer(2,Catalog.PEARL,1);
            if(held.isOf(Catalog.SPINE))return new Offer(1,Catalog.PEARL,2);
        }else{
            if(held.isOf(Catalog.SALT))return new Offer(2,Catalog.PEARL,1);
            if(held.isOf(Catalog.FRUIT))return new Offer(3,Catalog.PEARL,1);
            if(held.isOf(Catalog.EGG))return new Offer(1,Catalog.PEARL,2);
            if(held.isOf(Catalog.ROAST_EGG))return new Offer(1,Catalog.PEARL,1);
            if(held.isOf(Catalog.CURED))return new Offer(1,Catalog.PEARL,2);
        }
        return null;
    }

    static Offer compensate(ItemStack held){
        if(held.isOf(Catalog.PEARL))return new Offer(1,Catalog.PEARL,1);
        Offer favourite=buy(false,held);
        if(favourite==null)favourite=buy(true,held);
        return favourite!=null&&favourite.output()==Catalog.PEARL?favourite:null;
    }
}
