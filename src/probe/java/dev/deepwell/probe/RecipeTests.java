package dev.deepwell.probe;

import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.*;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;

/** Exercise the loaded recipe manager, including vanilla candidates. Merely
 * counting JSON files cannot detect disabled recipes or shadowed outputs. */
public final class RecipeTests implements FabricGameTest {
    private static boolean ours(RecipeEntry<?> entry) {
        return entry.id().getNamespace().equals("deepwell");
    }
    private static ItemStack sample(TestContext t, Ingredient ingredient, Identifier key) {
        if (ingredient.isEmpty()) return ItemStack.EMPTY;
        var options = ingredient.getMatchingStacks();
        t.assertTrue(options.length > 0, "No available item for " + key);
        t.assertTrue(java.util.Arrays.stream(options).anyMatch(stack->!dev.deepwell.explore.LegacyRituals.hidden(stack.getItem())),
                "Recipe requires legacy items "+key);
        return options[0].copy();
    }

    @GameTest(templateName=EMPTY_STRUCTURE, tickLimit=300)
    public void allWorkbenches(TestContext t) {
        var w = t.getWorld();
        var manager = w.getRecipeManager();
        var input = new CraftingInventory(new CraftingScreenHandler(0,t.createMockSurvivalPlayer().getInventory()),3,3);
        int shaped=0, shapeless=0;
        var errors = new ArrayList<String>();
        for (var entry : manager.listAllOfType(RecipeType.CRAFTING)) {
            if (!ours(entry)) continue;
            var r = entry.value();
            int width = 3;
            if (r instanceof ShapedRecipe pattern) {
                width=pattern.getWidth();
                shaped++;
            } else shapeless++;
            input.clear();
            var ingredients = r.getIngredients();
            for (int i=0;i<ingredients.size();i++) {
                input.setStack((i/width)*3+i%width, sample(t,ingredients.get(i),entry.id()));
            }
            var expected = r.getResult(w.getRegistryManager());
            t.assertTrue(!dev.deepwell.explore.LegacyRituals.hidden(expected.getItem()),"Retired recipe output "+entry.id());
            var matches = manager.getAllMatches(RecipeType.CRAFTING,input,w);
            if (expected.isEmpty() || matches.stream().noneMatch(e->e.id().equals(entry.id()))) {
                errors.add("Unavailable " + entry.id());
            }
            for (var found : matches) {
                var actual = found.value().craft(input,w.getRegistryManager());
                if (!ItemStack.areEqual(expected,actual)) errors.add(entry.id()+" conflicts with "+found.id());
            }
        }
        t.assertTrue(errors.isEmpty(), "Unusable crafts: " + errors);
        t.assertTrue(shaped==403 && shapeless==100, "Craft coverage "+shaped+" / "+shapeless);
        t.complete();
    }

    private static <T extends Recipe<Inventory>> void machine(TestContext t, RecipeType<T> type,
                                                            int expectedCount, boolean selectable) {
        var w=t.getWorld();
        var manager=w.getRecipeManager();
        int count=0;
        for(var entry : manager.listAllOfType(type)) {
            if (!ours(entry)) continue;
            count++;
            var r=entry.value();
            var in = new SimpleInventory(sample(t,r.getIngredients().get(0),entry.id()));
            var expected=r.getResult(w.getRegistryManager());
            var matches=manager.getAllMatches(type,in,w);
            t.assertTrue(!expected.isEmpty() && matches.stream().anyMatch(e->e.id().equals(entry.id())),
                         "Unavailable in "+type+" "+entry.id());
            for(var output : matches) {
                if (selectable && !output.id().equals(entry.id())) continue;
                t.assertTrue(ItemStack.areEqual(expected,output.value().craft(in,w.getRegistryManager())),
                             "Mismatch "+entry.id()+" vs "+output.id());
            }
        }
        t.assertTrue(count==expectedCount, "Machine coverage "+type+" "+count);
    }

    @GameTest(templateName=EMPTY_STRUCTURE, tickLimit=300)
    public void allStoneAndHeatRecipes(TestContext t) {
        machine(t,RecipeType.STONECUTTING,280,true);
        machine(t,RecipeType.SMELTING,21,false);
        machine(t,RecipeType.BLASTING,14,false);
        machine(t,RecipeType.SMOKING,7,false);
        machine(t,RecipeType.CAMPFIRE_COOKING,7,false);
        t.complete();
    }
}
