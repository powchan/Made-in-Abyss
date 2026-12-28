package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.explore.*;
import dev.deepwell.fauna.Fauna;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

public final class PowerTests implements FabricGameTest {
    private static ServerWorld world(TestContext t){return t.getWorld().getServer().getWorld(Deepwell.ABYSS);}
    private static void cast(TestContext ctx, Explorer e, Relic r) {
        var item=Catalog.relic(r);
        e.hands(item,null);
        ctx.assertTrue(e.use() && e.player.getItemCooldownManager().isCoolingDown(item),"Activation failed for " + r);
        ctx.assertTrue(!e.use(),"Cooldown bypass "+r);
    }
    private static void clear(ServerWorld world,BlockPos pos) {
        for(int i=-2;i<=2;i++)for(int z=-2;z<=10;z++) {
            world.setBlockState(pos.add(i,-1,z),Blocks.STONE.getDefaultState());
            for(int j=0;j<=4;j++)world.setBlockState(pos.add(i,j,z),Blocks.AIR.getDefaultState());
        }
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=400)
    public void surveyAndMobilityRelics(TestContext t) {
        var w=world(t);
        var pos=new BlockPos(-362,126,422);
        clear(w,pos);
        try (var e=new Explorer(t,"Explorer")) {
            e.hands(Catalog.relic(Relic.WIND_MANTLE),null);
            t.assertTrue(!e.use(),"Activated outside Abyss");
            e.visit(w,pos);
            var p=e.player;
            p.setHeadYaw(90); // Deliberately stale pose immediately after turning to face south.
            cast(t,e,Relic.STAR_COMPASS);
            var wall=pos.south(7).up();
            w.setBlockState(wall,Content.PRISM_ORE.getDefaultState());
            cast(t,e,Relic.STAR_THREAD);
            t.assertTrue(p.getVelocity().z>1 && !p.hasStatusEffect(StatusEffects.SLOW_FALLING),"Line did not pull toward target");
            cast(t,e,Relic.FROST_WEAVE);
            cast(t,e,Relic.GHOST_SEEK);
            cast(t,e,Relic.WEATHER_VANE);
            cast(t,e,Relic.SUN_SPHERE);
            t.assertTrue(p.hasStatusEffect(StatusEffects.NIGHT_VISION),"No light");
            var stand=pos.east();
            w.setBlockState(stand,Catalog.STAND.getDefaultState());
            p.getItemCooldownManager().remove(Catalog.relic(Relic.SUN_SPHERE));
            e.click(stand);
            t.assertTrue(w.getBlockState(stand).getLuminance()==15&&p.getMainHandStack().isEmpty(),"Dark stand");
            e.click(stand);
            t.assertTrue(w.getBlockState(stand).getLuminance()==0&&p.getMainHandStack().isOf(Catalog.relic(Relic.SUN_SPHERE)),"Sun Sphere recovery");
            e.hands(Catalog.relic(Relic.GOLD_SHAKER),Items.GRAVEL);
            t.assertTrue(e.use()&&e.count(Items.GRAVEL)==0&&e.count(Items.GOLD_NUGGET)+e.count(Items.IRON_NUGGET)
                    +e.count(Items.FLINT)+e.count(Items.SAND)==1,"Sifting failed");
            e.hands(Catalog.relic(Relic.IRON_SHEARS),Items.IRON_INGOT);
            int iron=e.count(Items.IRON_NUGGET);
            t.assertTrue(e.use()&&e.count(Items.IRON_INGOT)==0&&e.count(Items.IRON_NUGGET)==iron+9,"Lost metal");
            e.hands(Catalog.relic(Relic.WATER_CUP),Items.GLASS_BOTTLE);
            t.assertTrue(e.use()&&e.count(Items.POTION)==1&&e.count(Items.GLASS_BOTTLE)==0,"Cup did not fill bottle");
            p.getItemCooldownManager().remove(Catalog.relic(Relic.WATER_CUP));
            e.hands(Catalog.relic(Relic.WATER_CUP),Items.BUCKET);
            t.assertTrue(e.use()&&e.count(Items.WATER_BUCKET)==1&&e.count(Items.BUCKET)==0,"Cup did not fill bucket");
            cast(t,e,Relic.THOUSAND_WEDGE);
            t.assertTrue(p.hasStatusEffect(StatusEffects.STRENGTH)&&p.hasStatusEffect(StatusEffects.HASTE),"Wedge");
        }
        t.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void defensePartyAndWhiteCooldown(TestContext t) {
        var w=world(t);
        var pos=new BlockPos(0,-52,19);
        try(var e=new Explorer(t,"Healer");var ally=new Explorer(t,"Wanderer")) {
            e.visit(w,pos);
            ally.visit(w,pos.east(2));
            var p=e.player;
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON,120));
            p.setHealth(5);
            for(var relic:Relic.values()){
                if(relic.current())continue;
                e.hands(Catalog.relic(relic),null);
                t.assertTrue(!e.use() && e.count(Catalog.relic(relic))==1,"Retired power activated: "+relic);
            }
            e.hands(Catalog.relic(Relic.LIFE_STONE),null);
            t.assertTrue(!e.use() && !ally.player.hasStatusEffect(StatusEffects.REGENERATION)
                    && p.hasStatusEffect(StatusEffects.POISON)&&p.getHealth()==5,"Magic healing survived");
            e.hands(null,Catalog.relic(Relic.SCALE_UMBRELLA));
            t.assertTrue(!RelicItem.sheltered(p),"Folded umbrella");
            p.setSneaking(true);
            t.assertTrue(RelicItem.sheltered(p),"No overhead cover");
            p.setSneaking(false);
            var white=WhistleItem.attune(p);
            t.assertTrue(!WhistleItem.polished(white,p),"Free polish");
            WhistleItem.polish(white,ally.player);
            t.assertTrue(!WhistleItem.polished(white,p),"Stranger carved it");
            WhistleItem.polish(white,p);
            t.assertTrue(WhistleItem.polished(white,p)&&!WhistleItem.polished(white,ally.player),"Polish not bound");
            ally.player.setStackInHand(Hand.MAIN_HAND,white.copy());
            t.assertTrue(!ally.use(),"Unowned whistle");
            var compass=Catalog.relic(Relic.STAR_COMPASS);
            e.hands(compass,null);
            p.setStackInHand(Hand.OFF_HAND,white);
            t.assertTrue(e.use(),"Compass with white whistle");
            for (int tick=0;tick<64;tick++)p.getItemCooldownManager().update();
            t.assertTrue(p.getItemCooldownManager().isCoolingDown(compass),"Too much reduction");
            p.getItemCooldownManager().update();
            t.assertTrue(!p.getItemCooldownManager().isCoolingDown(compass),"Missing cooldown reduction");
        }
        t.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void combatRaysStopAtWalls(TestContext t) {
        var w=world(t);
        var pos=new BlockPos(422,54,423);
        Explorer.whenReady(t,w,()->combat(t,w,pos),pos,pos.south(6));
    }

    private void combat(TestContext t,ServerWorld w,BlockPos pos) {
        clear(w,pos);
        try(var e=new Explorer(t,"Hunter")) {
            e.visit(w,pos);
            var enemy=(dev.deepwell.wild.Hunter)dev.deepwell.wild.Species.site(dev.deepwell.wild.Ecology.JACK).type.create(w);
            enemy.setPosition(Vec3d.ofBottomCenter(pos.south(5)));
            enemy.setAiDisabled(true);
            t.assertTrue(w.spawnEntity(enemy),"Failed to spawn ray target");
            t.assertTrue(w.getEntity(enemy.getUuid())==enemy,"Target not tracked");
            t.assertTrue(w.getEntitiesByClass(HostileEntity.class,new Box(pos).expand(9),HostileEntity::isAlive).contains(enemy),"Target not spatially indexed");
            var wall=pos.south(3).up();
            w.setBlockState(wall,Blocks.STONE.getDefaultState());
            e.player.setPitch(9); // Aim down at the body, not over the low flier.
            e.hands(Catalog.relic(Relic.BLAZE_REAP),Items.GUNPOWDER);
            t.assertTrue(!e.use() && enemy.getHealth()==enemy.getMaxHealth(),"Shot through a wall");
            t.assertTrue(e.count(Items.GUNPOWDER)==1,"Spent powder on wall");
            e.hands(Catalog.relic(Relic.UNHEARD_BELL),null);
            t.assertTrue(!e.use()&&!enemy.paused(),"Bell through wall");
            w.removeBlock(wall,false);
            e.player.setHeadYaw(-90);
            t.assertTrue(Math.abs(e.player.getRotationVec(1).x)>.9 && e.player.getRotationVector().z>.9,
                    "Regression fixture needs a stale head pose and current south-facing look");
            cast(t,e,Relic.UNHEARD_BELL);
            t.assertTrue(enemy.paused()&&!enemy.suspend(),"Local stasis not applied or stackable");
            e.hands(Catalog.relic(Relic.BLAZE_REAP),null);
            t.assertTrue(!e.use(),"No powder");
            e.hands(Catalog.relic(Relic.BLAZE_REAP),Items.GUNPOWDER);
            boolean fired=e.use();
            t.assertTrue(fired&&enemy.getHealth()<enemy.getMaxHealth()&&e.count(Items.GUNPOWDER)==0,
                "Burst failed: fired="+fired+", hp="+enemy.getHealth()+", powder="+e.count(Items.GUNPOWDER)+", target="+enemy.getBoundingBox());
            enemy.discard();
        }
        t.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void feedWhistleAndEmperor(TestContext t) {
        var w=world(t);
        var origin=new BlockPos(24,-312,20);
        Explorer.whenReady(t,w,()->fauna(t,w,origin),origin);
    }

    private void fauna(TestContext t,ServerWorld w,BlockPos origin) {
        clear(w,origin);
        var bell=origin.south(5);
        w.setBlockState(bell,Catalog.BELL.getDefaultState());
        Difficulty old=w.getDifficulty();
        try(var e=new Explorer(t,"Whistler")) {
            e.visit(w,origin);
            w.getServer().setDifficulty(Difficulty.NORMAL,true);
            var pet=Fauna.LEAFEAR.create(w);
            pet.setPosition(Vec3d.ofBottomCenter(origin.east()));
            t.assertTrue(w.spawnEntity(pet) && w.getEntity(pet.getUuid())==pet,"Leafear not tracked");
            e.hands(Catalog.BERRY,null);
            pet.interact(e.player,Hand.MAIN_HAND);
            t.assertTrue(e.count(Catalog.BERRY)==0 && e.count(Catalog.FLUFF)>0,"Did not feed");
            var tag=pet.writeNbt(new NbtCompound());
            var copy=Fauna.LEAFEAR.create(w);
            copy.readNbt(tag);
            e.hands(Catalog.BERRY,null);
            copy.interact(e.player,Hand.MAIN_HAND);
            t.assertTrue(e.count(Catalog.BERRY)==1,"Coat timer lost");
            var claw=Fauna.LANTERN_CLAW.create(w);
            claw.setPosition(Vec3d.ofBottomCenter(origin.south(2)));
            t.assertTrue(w.spawnEntity(claw) && w.getEntity(claw.getUuid())==claw,"Claw not tracked");
            t.assertTrue(e.player.canSee(claw),"No line of sight to claw");
            e.hands(Catalog.WHISTLES.get(3),null);
            t.assertTrue(e.use(),"Whistle refused to play");
            t.assertTrue(!pet.hasStatusEffect(StatusEffects.GLOWING)&&!claw.exposed(),"Black whistle kept magic effects");
            e.hands(Content.STAR,null);
            w.setBlockState(bell.up(),Blocks.STONE.getDefaultState());
            e.click(bell);
            t.assertTrue(e.count(Content.STAR)==1,"Consumed offering with obstructed bell");
            w.removeBlock(bell.up(),false);
            e.click(bell);
            t.assertTrue(e.count(Content.STAR)==1,"An old bell consumed a wellstar");
            t.assertTrue(w.getEntitiesByType(Fauna.EMPEROR,new Box(bell).expand(15),HostileEntity::isAlive).isEmpty(),
                    "An old bell summoned a retired boss");
            claw.discard();
            pet.discard();
            // Retain the entity type for loading previously saved mobs; no new heart can drop.
            var boss=Fauna.EMPEROR.create(w);
            boss.setPosition(Vec3d.ofBottomCenter(bell.up()));
            t.assertTrue(w.spawnEntity(boss),"Could not load a legacy entity");
            boss.damage(e.player.getDamageSources().playerAttack(e.player),1000);
            t.assertTrue(!boss.isAlive(),"Failed legacy drop fixture");
            var items=w.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,new Box(bell).expand(13),it->it.getStack().isOf(Catalog.HEART));
            t.assertTrue(items.isEmpty(),"Legacy heart dropped");
            boss.discard();
        } finally {
            w.getServer().setDifficulty(old,true);
        }
        t.complete();
    }
}
