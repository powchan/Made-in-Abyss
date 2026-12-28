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
            Item forage=dev.deepwell.explore.DigBlock.byproduct(layer);
            Item second=switch(layer) {
                case RIM -> Items.FLINT;
                case FOREST -> Catalog.PLUME;
                case FAULT -> Catalog.ROOT.asItem();
                case GOBLETS,SEA -> Catalog.SPINE;
                case CITY -> Catalog.SHELL;
                case VORTEX -> Catalog.SILK;
            };
            craft(c,grid,clasp,2,ing,ing,b.item("fiber"),forage);
            craft(c,grid,clasp,2,ing,ing,b.item("fiber"),second);
            craft(c,grid,b.item("log"),1,Items.OAK_LOG,b.item("fiber"));
            Item strands=switch(layer){
                case FAULT -> Catalog.ROOT.asItem();
                case SEA -> Catalog.SALT;
                case CITY -> Catalog.TERRACE.asItem();
                case VORTEX -> Catalog.VEIN.asItem();
                default -> null;
            };
            if(strands==null)craft(c,grid,b.item("fiber"),3,b.item("leaf"),b.item("mushroom"));
            else craft(c,grid,b.item("fiber"),3,strands,Items.STRING);
            craft(c,grid,b.item("sword"),1,ing,null,null,clasp,null,null,stick);
            craft(c,grid,b.item("axe"),1,ing,clasp,null,ing,stick,null,null,stick);
            craft(c,grid,b.item("pickaxe"),1,ing,clasp,ing,null,stick,null,null,stick);
            craft(c,grid,b.item("hoe"),1,ing,clasp,null,null,stick,null,null,stick);
            craft(c,grid,b.item("shovel"),1,clasp,null,null,stick,null,null,stick);
            craft(c,grid,b.item("helmet"),1,ing,clasp,ing,ing,null,ing);
            craft(c,grid,b.item("chestplate"),1,ing,null,ing,ing,clasp,ing,ing,ing,ing);
            craft(c,grid,b.item("leggings"),1,ing,clasp,ing,ing,null,ing,ing,null,ing);
            craft(c,grid,b.item("boots"),1,ing,null,ing,clasp,null,clasp);
            var manager=w.getRecipeManager();
            if(strands==null){
                craft(c,grid,b.item("skewer"),1,b.item("fruit"),b.item("mushroom"),b.item("leaf"),stick);
                craft(c,grid,b.item("ration"),2,b.item("fruit"),b.item("fruit"),Items.WHEAT,Items.SUGAR);
                var inv=new SimpleInventory(b.stack("skewer",1));
                c.assertTrue(manager.getFirstMatch(RecipeType.CAMPFIRE_COOKING,inv,w).orElseThrow().value().craft(inv,w.getRegistryManager()).isOf(b.item("meal"))
                        &&manager.getFirstMatch(RecipeType.SMOKING,inv,w).isPresent()&&manager.getFirstMatch(RecipeType.SMELTING,inv,w).isPresent(),"Cook methods "+layer);
            }else for(String old:List.of("tea","meal_smoker","meal_fire","meal_furnace","skewer","ration"))
                c.assertTrue(manager.get(Deepwell.id(layer.id+"_"+old)).isEmpty(),"Unavailable produce "+layer+" / "+old);
            c.assertTrue(b.stack("sword",1).isIn(ItemTags.SWORDS)&&b.stack("helmet",1).isIn(ItemTags.TRIMMABLE_ARMOR)
                    &&b.stack("pickaxe",1).isSuitableFor(b.state("ore")),"Wrong tool tags or mining level "+layer);
            for(String recipe:List.of("token_forage","token_hunt","altar","arm","trophy"))
                c.assertTrue(manager.get(Deepwell.id(layer.id+"_"+recipe)).isEmpty(),"Legacy craft "+layer+"/"+recipe);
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
                c.assertTrue(!p.hasStatusEffect(StatusEffects.SPEED)&&!p.hasStatusEffect(StatusEffects.HASTE)
                        &&p.hasStatusEffect(StatusEffects.POISON)&&p.hasStatusEffect(StatusEffects.LEVITATION)
                        &&!p.hasStatusEffect(StatusEffects.SLOW_FALLING),"Spontaneous effect from outfit "+layer);
                c.assertTrue(Gear.venomTicks(p,140)==(layer==Stratum.GOBLETS?70:140)
                        &&Gear.ironDamage(p)==(layer==Stratum.CITY?1.5f:3f)
                        &&Gear.echoTicks(p)==(layer==Stratum.VORTEX?48:96)
                        &&(p.getFrozenTicks()<100)==(layer==Stratum.SEA),"Lining mismatch "+layer);
                p.clearStatusEffects();p.setSneaking(false);
                p.getHungerManager().setFoodLevel(6);
                var result=b.stack("meal",1).finishUsing(w,p);
                c.assertTrue(result.isEmpty()&&p.getHungerManager().getFoodLevel()==15&&p.getStatusEffects().isEmpty(),
                        "Meal no longer feeds normally "+layer);
                var target=(Hunter)Species.get(b,4).type.create(w);
                target.refreshPositionAndAngles(root.getX()+2,root.getY(),root.getZ(),0,0);
                var blade=b.stack("sword",1);
                p.setOnGround(false);p.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,blade);
                blade.postHit(target,p);
                c.assertTrue(blade.getDamage()==1&&switch(layer){
                    case FOREST -> !target.charging();
                    case FAULT -> target.getVelocity().horizontalLength()>.01;
                    default -> target.getStatusEffects().isEmpty()&&target.getFrozenTicks()==0;
                },"Blade effects "+layer);
            }
        }
        c.complete();
    }
}
