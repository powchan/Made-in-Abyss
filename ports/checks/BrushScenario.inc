    /** Validate the pre-archaeology port using the game's actual 3x3 matching rules. */
    private static void verifyBrush(ServerWorld w) {
        var sink=new net.minecraft.screen.ScreenHandler(null,0) {
            @Override public ItemStack quickMove(net.minecraft.entity.player.PlayerEntity p,int slot) {return ItemStack.EMPTY;}
            @Override public boolean canUse(net.minecraft.entity.player.PlayerEntity p) {return true;}
        };
        var manager=w.getRecipeManager();
        var type=net.minecraft.recipe.RecipeType.CRAFTING;
        var brush=Registries.ITEM.get(Deepwell.id("brush"));
        check(brush!=net.minecraft.item.Items.AIR,"Missing legacy brush");
        var feather=new ItemStack(net.minecraft.item.Items.FEATHER);
        var copper=new ItemStack(net.minecraft.item.Items.COPPER_INGOT);
        var stick=new ItemStack(net.minecraft.item.Items.STICK);
        for(int test=0;test<5;test++) {
            var grid=new net.minecraft.inventory.CraftingInventory(sink,3,3);
            if(test<3) {
                grid.setStack(test,feather.copy());
                grid.setStack(test+3,copper.copy());
                grid.setStack(test+6,stick.copy());
            } else {
                grid.setStack(0,test==3 ? feather.copy() : new ItemStack(Registries.ITEM.get(Deepwell.id("cliff_silk"))));
                grid.setStack(1,copper.copy());
                grid.setStack(2,stick.copy());
            }
            var hit=manager.getFirstMatch(type,grid,w);
            if(test==3) {
                check(hit.isEmpty(),"Feather recipe should require a column");
                continue;
            }
            var recipe=hit.orElseThrow();
            check(recipe.getId().equals(Deepwell.id(test==4?"brush_kit":"field_brush")),"Wrong brush recipe");
            var out=recipe.craft(grid);
            check(out.getCount()==1 && out.isOf(brush),"Brush crafting output");
        }
        Deepwell.LOG.info("MATRIX brush=feather+copper+stick columns=3 horizontal=rejected silk=ok");
    }
