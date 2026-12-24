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
        var pos=new BlockPos(12,127,-11);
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
            cast(t,e,Relic.SOUNDING_PICK);
            cast(t,e,Relic.CLIFF_HOOK);
            t.assertTrue(p.getVelocity().z>1 && p.hasStatusEffect(StatusEffects.SLOW_FALLING),"Hook did not pull toward target");
            cast(t,e,Relic.EMBER_LENS);
            var glow=wall.north();
            t.assertTrue(w.getBlockState(glow).isOf(Catalog.GLOW) && w.getBlockState(glow).getLuminance()==14,"No light at wall");
            w.getBlockState(glow).scheduledTick(w,glow,w.random);
            t.assertTrue(w.isAir(glow),"Expired light survived");
            cast(t,e,Relic.WIND_MANTLE);
            t.assertTrue(p.getVelocity().y>0 && p.getVelocity().z>0 && p.hasStatusEffect(StatusEffects.SLOW_FALLING),"Wind mantle");
            e.hands(Catalog.relic(Relic.SILK_SPINDLE),null);
            t.assertTrue(!e.use(),"Free ropes without string");
            p.getInventory().setStack(5,new ItemStack(Items.STRING));
            cast(t,e,Relic.SILK_SPINDLE);
            t.assertTrue(e.count(Items.STRING)==0 && e.count(Catalog.ROPE.asItem())==8,"Spindle yield");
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
            cast(t,e,Relic.THORN_SALVE);
            t.assertTrue(!p.hasStatusEffect(StatusEffects.POISON)&&p.getHealth()==12,"Poison treatment");
            cast(t,e,Relic.WARD_SHELL);
            t.assertTrue(p.hasStatusEffect(StatusEffects.RESISTANCE),"Missing protection");
            cast(t,e,Relic.TIDE_LUNG);
            t.assertTrue(p.hasStatusEffect(StatusEffects.NIGHT_VISION) && p.hasStatusEffect(StatusEffects.WATER_BREATHING),"Diving");
            cast(t,e,Relic.LIFE_STONE);
            t.assertTrue(ally.player.hasStatusEffect(StatusEffects.REGENERATION),"Group heal missing");
            cast(t,e,Relic.ABYSS_CROWN);
            t.assertTrue(ally.player.hasStatusEffect(Catalog.BLESSING) && p.hasStatusEffect(Catalog.BLESSING),"Group blessing missing");
            var white=WhistleItem.attune(p);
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
        var pos=new BlockPos(-10,47,-4);
        Explorer.whenReady(t,w,()->combat(t,w,pos),pos,pos.south(6));
    }

    private void combat(TestContext t,ServerWorld w,BlockPos pos) {
        clear(w,pos);
        try(var e=new Explorer(t,"Hunter")) {
            e.visit(w,pos);
            var enemy=net.minecraft.entity.EntityType.ZOMBIE.create(w);
            enemy.setPosition(Vec3d.ofBottomCenter(pos.south(6)));
            enemy.setAiDisabled(true);
            t.assertTrue(w.spawnEntity(enemy),"Failed to spawn ray target");
            t.assertTrue(w.getEntity(enemy.getUuid())==enemy,"Target not tracked");
            t.assertTrue(w.getEntitiesByClass(HostileEntity.class,new Box(pos).expand(9),HostileEntity::isAlive).contains(enemy),"Target not spatially indexed");
            var wall=pos.south(3).up();
            w.setBlockState(wall,Blocks.STONE.getDefaultState());
            e.hands(Catalog.relic(Relic.FROST_EYE),null);
            t.assertTrue(!e.use() && enemy.getHealth()==enemy.getMaxHealth(),"Shot through a wall");
            w.removeBlock(wall,false);
            e.player.setHeadYaw(-90);
            t.assertTrue(Math.abs(e.player.getRotationVec(1).x)>.9 && e.player.getRotationVector().z>.9,
                    "Regression fixture needs a stale head pose and current south-facing look");
            cast(t,e,Relic.FROST_EYE);
            t.assertTrue(enemy.hasStatusEffect(StatusEffects.SLOWNESS) && enemy.getHealth()<enemy.getMaxHealth(),"Frost ray");
            enemy.timeUntilRegen=0;
            cast(t,e,Relic.SUN_CANNON);
            t.assertTrue(!enemy.isAlive() && e.player.getVelocity().z<0,"Cannon recoil or damage");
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
            t.assertTrue(pet.hasStatusEffect(StatusEffects.GLOWING),"Pet not outlined");
            t.assertTrue(claw.exposed(),"Whistle did not stun claw");
            t.assertTrue(!claw.interrupt(true),"Chain stun despite refractory period");
            e.hands(Content.STAR,null);
            w.setBlockState(bell.up(),Blocks.STONE.getDefaultState());
            e.click(bell);
            t.assertTrue(e.count(Content.STAR)==1,"Consumed offering with obstructed bell");
            w.removeBlock(bell.up(),false);
            e.click(bell);
            t.assertTrue(e.count(Content.STAR)==0,"Offering was not consumed");
            var list=w.getEntitiesByType(Fauna.EMPEROR,new Box(bell).expand(15),HostileEntity::isAlive);
            t.assertTrue(list.size()==1,"Wrong count of emperors");
            var boss=list.get(0);
            t.assertTrue(boss.isPersistent() && !boss.interrupt(false),"Emperor should be immune outside telegraph");
            e.hands(Content.STAR,null);
            e.click(bell);
            t.assertTrue(e.count(Content.STAR)==1,"Duplicate summon");
            claw.discard();
            pet.discard();
            boss.setTarget(e.player);
            boss.setPosition(Vec3d.ofBottomCenter(bell.up()));
            for(int tick=0;tick<48 && !boss.charging();tick++) boss.tick();
            t.assertTrue(boss.charging() && boss.interrupt(false) && boss.exposed(),"No boss wind-up or interrupt");
            boss.damage(e.player.getDamageSources().playerAttack(e.player),1000);
            t.assertTrue(!boss.isAlive(),"Emperor immune to lethal blow");
            var items=w.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,new Box(bell).expand(13),it->it.getStack().isOf(Catalog.HEART));
            t.assertTrue(items.size()==1,"Expected one resonant heart");
            boss.discard();
        } finally {
            w.getServer().setDifficulty(old,true);
        }
        t.complete();
    }
}
