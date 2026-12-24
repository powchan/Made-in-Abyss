package dev.deepwell.probe;

import dev.deepwell.*;
import dev.deepwell.depth.*;
import dev.deepwell.explore.Catalog;
import dev.deepwell.wild.*;
import dev.deepwell.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.recipe.*;
import net.minecraft.registry.tag.*;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.Difficulty;
import net.minecraft.server.world.ServerWorld;

public final class GearTests implements FabricGameTest {
    private static void craft(TestContext c,CraftingInventory in,Item output,int count,Item... slots){
        in.clear();
        for(int i=0;i<slots.length;i++)if(slots[i]!=null)in.setStack(i,new ItemStack(slots[i]));
        var w=c.getWorld();
        var found=w.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,in,w);
        c.assertTrue(found.isPresent(),"No craft for "+output.getTranslationKey());
        var stack=found.get().value().craft(in,w.getRegistryManager());
        c.assertTrue(stack.isOf(output)&&stack.getCount()==count,"Expected "+output+" but crafted "+stack);
    }
    @GameTest(templateName=EMPTY_STRUCTURE)
    public void expeditionOutfitRecipes(TestContext c){
        var grid=new CraftingInventory(new CraftingScreenHandler(0,c.createMockSurvivalPlayer().getInventory()),3,3);
        var w=c.getWorld();
        for(var layer:Stratum.values()){
            Band b=Band.of(layer);
            var ing=b.item("ingot");var clasp=b.item("binding");var stick=Items.STICK;
            for(String part:List.of("wild_coat","wild_fang"))craft(c,grid,clasp,2,ing,ing,b.item("fiber"),b.item(part));
            craft(c,grid,b.item("sword"),1,ing,null,null,clasp,null,null,stick);
            craft(c,grid,b.item("axe"),1,ing,clasp,null,ing,stick,null,null,stick);
            craft(c,grid,b.item("pickaxe"),1,ing,clasp,ing,null,stick,null,null,stick);
            craft(c,grid,b.item("hoe"),1,ing,clasp,null,null,stick,null,null,stick);
            craft(c,grid,b.item("shovel"),1,clasp,null,null,stick,null,null,stick);
            craft(c,grid,b.item("helmet"),1,ing,clasp,ing,ing,null,ing);
            craft(c,grid,b.item("chestplate"),1,ing,null,ing,ing,clasp,ing,ing,ing,ing);
            craft(c,grid,b.item("leggings"),1,ing,clasp,ing,ing,null,ing,ing,null,ing);
            craft(c,grid,b.item("boots"),1,ing,null,ing,clasp,null,clasp);
            craft(c,grid,b.item("skewer"),1,b.item("fruit"),b.item("mushroom"),b.item("leaf"),stick);
            craft(c,grid,b.item("ration"),2,b.item("fruit"),b.item("fruit"),Items.WHEAT,Items.SUGAR);
            var inv=new SimpleInventory(b.stack("skewer",1));
            var manager=w.getRecipeManager();
            c.assertTrue(manager.getFirstMatch(RecipeType.CAMPFIRE_COOKING,inv,w).orElseThrow().value().craft(inv,w.getRegistryManager()).isOf(b.item("meal"))
                    &&manager.getFirstMatch(RecipeType.SMOKING,inv,w).isPresent()&&manager.getFirstMatch(RecipeType.SMELTING,inv,w).isPresent(),"Cook methods "+layer);
            c.assertTrue(b.stack("sword",1).isIn(ItemTags.SWORDS)&&b.stack("helmet",1).isIn(ItemTags.TRIMMABLE_ARMOR)
                    &&b.stack("pickaxe",1).isSuitableFor(b.state("ore")),"Wrong tool tags or mining level "+layer);
            craft(c,grid,b.item("token"),1,b.item("wild_coat"),b.item("wild_nectar"),b.item("wild_vane"),b.item("wild_plate"),ing);
            craft(c,grid,b.item("token"),1,b.item("wild_fang"),b.item("wild_shell"),b.item("wild_gland"),b.item("wild_pearl"),ing);
            craft(c,grid,b.item("arm"),1,b.item("wild_heart"),null,null,ing,null,null,b.item("fiber"));
            craft(c,grid,b.item("ward"),1,null,b.item("lamp"),null,Items.REDSTONE,Items.REDSTONE,Items.REDSTONE,null,b.item("glyph"));
        }
        craft(c,grid,Band.CHART,1,null,Items.PAPER,null,Catalog.SHARD,Items.COMPASS,Catalog.SHARD,null,Content.ECHO);
        c.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE)
    public void wearEatAndStrike(TestContext c) {
        var w=c.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var root=new BlockPos(-23,232,-46);
        w.getServer().setDifficulty(Difficulty.NORMAL,true);
        try(var e=new Explorer(c,"Outfitter")){
            e.visit(w,root);var p=e.player;
            for(var layer:Stratum.values()){
                Band b=Band.of(layer);
                p.clearStatusEffects();
                for(var type:ArmorItem.Type.values()){
                    var item=b.stack(type.name().toLowerCase(Locale.ROOT),1);
                    p.equipStack(type.getEquipmentSlot(),item);
                    c.assertTrue(item.getItem().canRepair(item,b.stack("ingot",1)), "No material repair "+item);
                }
                c.assertTrue(Gear.worn(p)==layer,"Set mismatch "+layer);
                p.equipStack(EquipmentSlot.FEET,Band.at((b.index()+1)%7).stack("boots",1));
                c.assertTrue(Gear.worn(p)==null,"Mixed pieces give bonus "+layer);
                p.equipStack(EquipmentSlot.FEET,b.stack("boots",1));e.hands(null,Catalog.PEARL);
                p.setOnGround(true);p.setSneaking(true);p.setVelocity(0,-1,0);p.setFrozenTicks(100);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON,80));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION,80));
                Gear.tick(p);
                c.assertTrue(switch(layer){
                    case RIM -> p.hasStatusEffect(StatusEffects.SPEED);
                    case FOREST -> Gear.worn(p)==Stratum.FOREST;
                    case FAULT -> p.hasStatusEffect(StatusEffects.SLOW_FALLING);
                    case GOBLETS -> !p.hasStatusEffect(StatusEffects.POISON);
                    case SEA -> p.getFrozenTicks()<100;
                    case CITY -> p.hasStatusEffect(StatusEffects.HASTE);
                    case VORTEX -> !p.hasStatusEffect(StatusEffects.LEVITATION);
                },"No armor bonus "+layer);
                p.clearStatusEffects();p.setSneaking(false);
                var result=b.stack("meal",1).finishUsing(w,p);
                c.assertTrue(result.isEmpty()&&!p.getStatusEffects().isEmpty(),"No meal effect "+layer);
                var target=(Hunter)Species.get(b,4).type.create(w);
                target.refreshPositionAndAngles(root.getX()+2,root.getY(),root.getZ(),0,0);
                var blade=b.stack("sword",1);
                p.setOnGround(false);p.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,blade);
                blade.postHit(target,p);
                c.assertTrue(blade.getDamage()==1&&switch(layer){
                    case RIM -> target.hasStatusEffect(StatusEffects.GLOWING);
                    case FOREST -> !target.charging();
                    case FAULT -> target.getVelocity().horizontalLength()>.01;
                    case GOBLETS -> target.hasStatusEffect(StatusEffects.POISON);
                    case SEA -> target.getFrozenTicks()>0&&target.hasStatusEffect(StatusEffects.SLOWNESS);
                    case CITY -> target.hasStatusEffect(StatusEffects.WEAKNESS);
                    case VORTEX -> target.hasStatusEffect(StatusEffects.LEVITATION);
                },"No blade effect "+layer);
            }
        }
        c.complete();
    }
}
