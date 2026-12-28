package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.probe.Explorer;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.Difficulty;

/** Only the sky clock and age samples are varied. A real survival player,
 * natural vents, collision shapes and the game's data tracker are used. */
public final class ShellTests implements FabricGameTest {
    private static ShellLizard newLizard(ServerWorld w,BlockPos origin){
        var e=(ShellLizard)Species.site(Ecology.DAIO).type.create(w);
        e.refreshPositionAndAngles(origin.getX()+.5,origin.getY(),origin.getZ()+.5,0,0);
        return e;
    }
    private static void tick(ServerWorld w,ShellLizard e,int count,long sky){
        for(int i=0;i<count;i++){e.age++;e.defend(w,sky+i);}
    }
    private static void waitForWarning(TestContext t,ServerWorld w,ShellLizard e){
        for(int i=0;i<140&&!e.isAttacking();i++)tick(w,e,1,1000);
        t.assertTrue(e.isAttacking()&&!e.special(),"Expected raised head before bite");
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="shell-growth",tickLimit=800)
    public void eggAndCeiling(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=Transect.frame(seed,new Landform(seed),Stratum.CITY);
        var pos=f.point(57,-224,-4);
        Explorer.whenReady(t,w,()->{
            var e=newLizard(w,pos);
            var ceiling=pos.up(2);
            var saved=w.getBlockState(ceiling);
            try{
                t.assertTrue(w.spawnEntity(e),"Lizard spawn");
                // Load the last moment of an interval. The animal must
                // acquire the next size by itself, only when it fits.
                for(int tier=1;tier<=3;tier++){
                    var state=e.writeNbt(new NbtCompound());
                    state.putInt("ShellTime",12000*tier-1);
                    e.readNbt(state);
                    if(tier==2){
                        w.setBlockState(ceiling,Blocks.STONE.getDefaultState());
                        tick(w,e,100,1000);
                        t.assertTrue(e.stage()==1&&e.getHeight()<=2,"Expanded through a stone ceiling");
                        w.setBlockState(ceiling,saved);
                    }
                    tick(w,e,100,1100);
                    double factor=1+.25*tier;
                    t.assertTrue(e.stage()==tier&&Math.abs(e.getWidth()-1.52*factor)<.002
                            &&Math.abs(e.getHeight()-1.38*factor)<.002,"Collision box at tier "+tier+" width="+e.getWidth());
                }
                var tag=e.writeNbt(new NbtCompound());
                var loaded=newLizard(w,pos);
                loaded.readNbt(tag);
                t.assertTrue(loaded.stage()==3&&loaded.getHeight()==e.getHeight()&&loaded.getWidth()==e.getWidth(),"Reloaded size");
                tag.remove("ShellStage");tag.remove("ShellTime");
                loaded.readNbt(tag);
                t.assertTrue(loaded.stage()==0&&Math.abs(loaded.getWidth()-1.52)<.001,"Old save should load as a small lizard");
                Deepwell.LOG.info("[SHELL] Three stages. Mature width={} height={}. Low ceiling blocked, reload and legacy defaults passed",e.getWidth(),e.getHeight());
            }finally{w.setBlockState(ceiling,saved);e.discard();}
            t.complete();
        },pos,f.point(66,-226,-8));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="shell-defense",tickLimit=800)
    public void warningAndStorm(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=Transect.frame(seed,new Landform(seed),Stratum.CITY);
        var pos=f.point(57,-224,-4);
        var wall=pos.east();
        Explorer.whenReady(t,w,()->{
            var mob=newLizard(w,pos);
            var low=w.getBlockState(wall);var high=w.getBlockState(wall.up());
            var previous=w.getDifficulty();
            try(var visitor=new Explorer(t,"Taster")){
                w.getServer().setDifficulty(Difficulty.NORMAL,true);
                visitor.visit(w,pos.east(2));
                var p=visitor.player;
                for(int i=0;i<65;i++)p.tick();
                p.setHealth(20);p.timeUntilRegen=0;
                t.assertTrue(w.spawnEntity(mob),"Shell spawn");
                waitForWarning(t,w,mob);
                tick(w,mob,19,1100);
                t.assertTrue(p.getHealth()==20&&mob.isAttacking(),"No room to back out");
                tick(w,mob,1,1119);
                t.assertTrue(p.getHealth()==16&&!mob.isAttacking(),"Expected single bite, health "+p.getHealth());
                p.setHealth(20);p.timeUntilRegen=0;
                waitForWarning(t,w,mob);
                visitor.visit(w,pos.east(5));
                tick(w,mob,22,1000);
                t.assertTrue(!mob.isAttacking()&&p.getHealth()==20,"Reach exceeded");
                visitor.visit(w,pos.east(2));
                waitForWarning(t,w,mob);
                w.setBlockState(wall,Blocks.STONE.getDefaultState());
                w.setBlockState(wall.up(),Blocks.STONE.getDefaultState());
                tick(w,mob,22,1000);
                t.assertTrue(p.getHealth()==20&&!mob.isAttacking(),"Bite went through a wall");
                w.setBlockState(wall,low);w.setBlockState(wall.up(),high);
                waitForWarning(t,w,mob);
                tick(w,mob,19,1000);
                tick(w,mob,1,182);
                t.assertTrue(mob.special()&&!mob.isAttacking()&&p.getHealth()==20,"Rain failed to interrupt strike");
                waitForWarning(t,w,mob);
                visitor.hands(Catalog.MUSHROOM,null);
                t.assertTrue(mob.interact(p,Hand.MAIN_HAND).isAccepted()&&visitor.count(Catalog.MUSHROOM)==0,"No feeding");
                tick(w,mob,100,1000);
                t.assertTrue(!mob.isAttacking()&&p.getHealth()==20,"Bite after feeding");
                tick(w,mob,12,200);
                t.assertTrue(mob.special(),"A fed animal ignored iron rain");
                Deepwell.LOG.info("[SHELL] Raised head, 20 ticks, one bite. Retreat, barrier, rain, feeding protected the visitor");
            }finally{
                w.setBlockState(wall,low);w.setBlockState(wall.up(),high);
                mob.discard();w.getServer().setDifficulty(previous,true);
            }
            t.complete();
        },pos,wall,pos.east(5),f.point(66,-226,-8));
    }
}
