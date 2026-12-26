package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.*;
import dev.deepwell.probe.Explorer;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.Difficulty;
import java.util.*;

public class WildTests implements FabricGameTest {
    private static final BlockPos ROOT=new BlockPos(73,249,71);
    private static ServerWorld stage(TestContext c,BlockPos p) {
        ServerWorld w=c.getWorld().getServer().getWorld(Deepwell.ABYSS);
        w.getChunk(p);
        w.getServer().setDifficulty(Difficulty.NORMAL,true);
        for(int x=-4;x<=4;x++)for(int z=-3;z<=3;z++)for(int y=-1;y<=4;y++)
            w.setBlockState(p.add(x,y,z),(y<0?Blocks.STONE:Blocks.AIR).getDefaultState(),Block.NOTIFY_LISTENERS);
        return w;
    }
    @GameTest(templateName=EMPTY_STRUCTURE)
    public void livingRegistryAndGifts(TestContext c) {
        var w=stage(c,ROOT);
        Set<String> all=new HashSet<>();
        try(Explorer e=new Explorer(c,"FieldBiologist")) {
            e.visit(w,ROOT.east(3));
            for(Species s:allSpecies()) {
                c.assertTrue(all.add(s.skill),"Duplicate species skill "+s.skill);
                var animal=s.type.create(w);
                c.assertTrue(animal.getMaxHealth()==s.data.health()&&animal.getArmor()==s.data.armor(),"Attributes "+s.skill);
                animal.refreshPositionAndAngles(ROOT.getX()+.5,ROOT.getY(),ROOT.getZ()+.5,0,0);
                c.assertTrue(w.spawnEntity(animal),"Spawn "+s.skill);
                if(s.swimmer)c.assertTrue(animal.canBreatheInWater(),"Drowning "+s.skill);
                c.assertTrue(s.hunter==(animal instanceof Hunter),"Classification "+s.skill);
                if(animal instanceof Resident r) {
                    e.player.clearStatusEffects();
                    e.player.getInventory().clear();
                    e.hands(s.food(),null);
                    e.player.getMainHandStack().increment(1);
                    int amount=s.skill.equals("weaver")?2:1;
                    c.assertTrue(r.interact(e.player,Hand.MAIN_HAND).isAccepted()&&e.count(s.reward())==amount&&e.count(s.food())==1,"Feeding or trading "+s.skill);
                    var tag=r.writeNbt(new NbtCompound());
                    var restored=(Resident)s.type.create(w);
                    restored.readNbt(tag);
                    restored.interact(e.player,Hand.MAIN_HAND);
                    c.assertTrue((s.trader||restored.isPersistent())&&e.count(s.reward())==amount&&e.count(s.food())==1,"Harvest or restock lock "+s.skill);
                }
                animal.discard();
            }
        }
        c.assertTrue(all.size()==Stratum.values().length*9+Species.SITE_COUNT,"Missing species");
        c.complete();
    }
    private static List<Species> allSpecies() {
        var result=new ArrayList<Species>();
        for(Stratum layer:Stratum.values())for(int i=0;i<9;i++)result.add(Species.get(Band.of(layer),i));
        for(int i=0;i<Species.SITE_COUNT;i++)result.add(Species.site(i));
        return result;
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void everyHunterTelegraph(TestContext c) {
        var pos=ROOT.add(0,-12,0);
        var w=stage(c,pos);
        Explorer.whenReady(c,w,()->telegraphs(c,pos,w),pos);
    }
    private static void telegraphs(TestContext c,BlockPos pos,ServerWorld w) {
        try(Explorer e=new Explorer(c,"NightWatch")) {
            e.visit(w,pos.east(3));
            Set<Hunter.Move> attacks=new HashSet<>();
            for(Species s:allSpecies()){
                if(!s.hunter)continue;
                for(int q=0;q<12;q++)attacks.add(Hunter.pattern(s,q,q>=6));
                var a=(Hunter)s.type.create(w);
                a.refreshPositionAndAngles(pos.getX()+.5,pos.getY(),pos.getZ()+.5,-90,0);
                c.assertTrue(w.spawnEntity(a),"Spawn "+s.skill);
                a.setTarget(e.player);
                c.assertTrue(!a.interrupt(true),"Blind interruption "+s.skill);
                for(int n=0;n<41&&!a.charging();n++)a.mobTick();
                c.assertTrue(a.charging(),"No visible charge "+s.skill);
                if(a.currentMove().shape!=Hunter.Shape.SELF)c.assertTrue(a.touches(e.player.getPos()),"Centre missed "+s.skill);
                c.assertTrue(!a.touches(e.player.getPos().add(0,0,26)),"Hit outside telegraph "+s.skill);
                Fauna.call(e.player,3);
                c.assertTrue(a.staggered()&&!a.charging()&&!a.interrupt(true),"Stagger window "+s.skill);
                for(int n=0;n<40;n++)a.mobTick();
                c.assertTrue(!a.staggered(),"Permanent stun "+s.skill);
                a.discard();
            }
            c.assertTrue(attacks.size()==Hunter.Move.values().length,"Unreachable attack pattern");
        }
        c.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE)
    public void noHitThroughWall(TestContext c) {
        var pos=ROOT.add(0,-25,0);
        var w=stage(c,pos);
        try(Explorer e=new Explorer(c,"DodgeTest")) {
            e.visit(w,pos.east(3));
            for(int tick=0;tick<65;tick++)e.player.tick(); // Spawn protection must actually expire.
            for(int n=0;n<3;n++) {
                var a=(Hunter)Species.get(Band.of(Stratum.RIM),4).type.create(w);
                a.refreshPositionAndAngles(pos.getX()+.5,pos.getY(),pos.getZ()+.5,-90,0);
                a.setTarget(e.player);w.spawnEntity(a);
                e.player.refreshPositionAndAngles(pos.east(3),0,0);
                e.player.setHealth(20);e.player.timeUntilRegen=0;
                for(int t=0;t<35&&!a.charging();t++)a.mobTick();
                c.assertTrue(a.charging(),"Ram idle");
                if(n==0)e.player.refreshPositionAndAngles(pos.south(3),0,0);
                if(n==1)for(int y=0;y<3;y++)w.setBlockState(pos.east().up(y),Blocks.STONE.getDefaultState());
                for(int t=0;t<35&&a.charging();t++)a.mobTick();
                c.assertTrue((e.player.getHealth()<20)==(n==2),"Expected dodge, wall, hit in order. Stage "+n);
                if(n==1)for(int y=0;y<3;y++)w.setBlockState(pos.east().up(y),Blocks.AIR.getDefaultState());
                a.discard();
            }
        }
        c.complete();
    }
}
