            case 5 -> {
                if(!ready)return;
                if(mealIndex==MEAL_TICKS.length) {
                    Files.writeString(results.resolve("PASS.txt"),
                            "Six full-hunger meals. One bowl and a timed effect per serving, checked on both sides.");
                    stop=true;mc.scheduleStop();
                    return;
                }
                mc.options.useKey.setPressed(false);
                server(mc,player->{
                    require(!player.isCreative()&&!player.isSpectator(),"Not in survival");
                    player.clearStatusEffects();
                    player.getHungerManager().setFoodLevel(20);
                    player.getInventory().clear();
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(meal()));
                    player.playerScreenHandler.sendContentUpdates();
                });
                p.setPitch(-55);
                next(14);
            }
            case 6 -> {
                if(!ready||!p.getMainHandStack().isOf(meal()))return;
                require(p.getHungerManager().getFoodLevel()==20&&activeMeal(p)==null
                        &&p.getInventory().count(net.minecraft.item.Items.BOWL)==0,"Bad precondition "+mealIndex);
                mc.options.useKey.setPressed(true);
                mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                next(0);
            }
            case 7 -> {
                if(!ready)return;
                if(frame==12&&mealIndex<2)photo(mc,"meal-"+mealIndex);
                require(frame<=100,"Meal did not finish "+mealIndex+" "+p.getMainHandStack());
                if(activeMeal(p)==null||!p.getMainHandStack().isOf(net.minecraft.item.Items.BOWL))return;
                mc.options.useKey.setPressed(false);
                next(7);
            }
            case 8 -> {
                if(!ready)return;
                int remaining=checkServing(p);
                server(mc,player->{
                    int ticks=checkServing(player);
                    Deepwell.LOG.info("[PLAYTEST] Meal index={} ticks={} client={} server={} bowls=1",
                            mealIndex,MEAL_TICKS[mealIndex],remaining,ticks);
                });
                next(3);
            }
            case 9 -> {
                mealIndex++;
                phase=5;
                frame=0;
            }
        }
    }
    private int mealIndex;
    private static final int[] MEAL_TICKS={1100,180,160,1800,1200,900};
    private Item meal() {
        return switch (mealIndex) {
            case 0 -> Catalog.FISH_SOUP;
            case 1 -> Catalog.STEW;
            case 2 -> Catalog.HERB_SOUP;
            case 3 -> Catalog.SALT_STEW;
            case 4 -> Catalog.CRAB_POT;
            default -> Catalog.HOT_POT;
        };
    }
    private StatusEffectInstance activeMeal(net.minecraft.entity.player.PlayerEntity p) {
        return p.getStatusEffect(switch(mealIndex){
            case 0 -> StatusEffects.WATER_BREATHING;
            case 1,2 -> StatusEffects.REGENERATION;
            case 3 -> StatusEffects.HASTE;
            default -> StatusEffects.RESISTANCE;
        });
    }
    private int checkServing(net.minecraft.entity.player.PlayerEntity p) {
        var active=activeMeal(p);
        int total=MEAL_TICKS[mealIndex];
        require(active!=null&&active.getAmplifier()==0&&active.getDuration()<=total
                &&active.getDuration()>=total-55,"Effect "+mealIndex+" "+active);
        require(!p.isUsingItem()&&p.getInventory().count(meal())==0
                &&p.getInventory().count(net.minecraft.item.Items.BOWL)==1
                &&p.getMainHandStack().isOf(net.minecraft.item.Items.BOWL),"Bowl "+mealIndex);
        return active.getDuration();
    }
    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }
}
