package dev.deepwell.probe;

import dev.deepwell.*;
import dev.deepwell.depth.*;
import dev.deepwell.explore.*;
import dev.deepwell.ruins.*;
import dev.deepwell.wild.*;
import dev.deepwell.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.entity.effect.*;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.recipe.RecipeType;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.Difficulty;
import static net.minecraft.state.property.Properties.LIT;

public final class HallTests implements FabricGameTest {
    private static ServerWorld abyss(TestContext c){return c.getWorld().getServer().getWorld(Deepwell.ABYSS);}
    private static Hall hall(ServerWorld w,Band b){
        long seed=Surveyor.seed(w);
        return Hall.forCell(seed,new Landform(seed),1,0,b.layer);
    }
    private static void eq(TestContext c,ServerWorld w,BlockPos p,Band b,String key){
        w.getChunk(p);
        c.assertTrue(w.getBlockState(p).isOf(b.block(key)),b.layer+" expected "+key+" at "+p+" got "+w.getBlockState(p));
    }
    private static void place(ServerWorld w,BlockPos p,Block b){w.setBlockState(p,b.getDefaultState(),Block.NOTIFY_LISTENERS);}
    private static TrialLedger.Entry entry(ServerWorld w,Hall h,Explorer e){
        return TrialLedger.get(w).read(e.player.getUuid(),h.vault().asLong());
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=1300)
    public void sevenNaturalHallsAndCompanions(TestContext c){
        var w=abyss(c);
        for(int i=0;i<7;i++){
            var b=Band.at(i);var h=hall(w,b);
            eq(c,w,h.sign(),b,"guide");eq(c,w,h.vault(),b,"vault");c.assertTrue(!w.getBlockState(h.altar()).isOf(b.block("altar")),"Generated retired altar "+b.layer);eq(c,w,h.workbench(),b,"workshop");
            c.assertTrue(Surveyor.nearest(w,h.sign(),false).equals(h.sign())&&Surveyor.nearest(w,h.workbench(),true).equals(h.workbench()),"Ruin chart "+b.layer);
            for(int j=0;j<3;j++){
                var node=h.node(j);
                eq(c,w,node,b,"rune");
                c.assertTrue(w.getBlockState(node).get(Mechanism.MARK)==j&&w.getBlockState(node.up()).getCollisionShape(w,node.up()).isEmpty(),"Obstructed "+node);
                c.assertTrue(Surveyor.plan(w,node).equals(h),"Prediction mismatch");
                if(i==4)c.assertTrue(!w.getFluidState(node.up(2)).isEmpty(),"Dry diving valve "+node);
            }
        }
        try(Explorer a=new Explorer(c,"RopeLeader");Explorer d=new Explorer(c,"CavePartner")){
            for(int i=0;i<7;i++) {
                var b=Band.at(i);var h=hall(w,b);
                for(var e:new Explorer[]{a,d}){
                    e.player.getInventory().clear();
                    e.visit(w,h.sign().up());e.click(h.sign());
                    e.visit(w,h.vault().up());e.click(h.vault());
                    c.assertTrue(e.count(b.item("prize"))==0,"Unsolved prize "+b.layer);
                    solve(c,w,b,h,e);
                    c.assertTrue(entry(w,h,e).solved()&&!entry(w,h,e).claimed(),"Locked "+b.layer+" "+entry(w,h,e));
                    e.visit(w,h.vault().up());e.hands(null,null);e.click(h.vault());
                    c.assertTrue(entry(w,h,e).claimed()&&e.count(b.item("prize"))==1&&e.count(b.item("token"))==0,"First claim "+b.layer);
                    e.player.getInventory().selectedSlot=(e.player.getInventory().selectedSlot+5)%9;
                    e.click(h.vault());
                    c.assertTrue(e.count(b.item("prize"))==1&&e.count(b.item("token"))==0,"Duplicate claim "+b.layer);
                    var snap=TrialLedger.read(TrialLedger.get(w).writeNbt(new NbtCompound()));
                    c.assertTrue(snap.read(e.player.getUuid(),h.vault().asLong()).claimed(),"Lost claim on save");
                    if(e==a)c.assertTrue(!entry(w,h,d).solved(),"Shared progress");
                }
            }
        }
        c.complete();
    }
    private static void touch(ServerWorld w,Explorer e,Hall h,int j,Item offer){
        var pos=h.node(j);
        e.visit(w,pos.up());
        e.hands(offer,null);
        if(h.layer()==Stratum.SEA){e.player.baseTick();e.player.baseTick();}
        e.click(pos);
    }
    private static void solve(TestContext c,ServerWorld w,Band b,Hall h,Explorer e){
        e.hands(null,null);
        switch(b.layer) {
            case RIM -> {
                touch(w,e,h,h.pitch(0),null);touch(w,e,h,h.pitch(2),null);
                c.assertTrue(entry(w,h,e).bits()==0,"Failed to reset wrong sequence");
                for(int n=0;n<3;n++)touch(w,e,h,h.pitch(n),null);
            }
            case FOREST -> {
                e.player.setSneaking(true);
                for(int n=0;n<3;n++)touch(w,e,h,n,null);
                e.player.setSneaking(false);
                c.assertTrue(!entry(w,h,e).solved(),"Listening solved the whole tower");
                touch(w,e,h,h.real(),Catalog.WHISTLES.get(0));
            }
            case FAULT -> {
                touch(w,e,h,2,null);
                c.assertTrue(entry(w,h,e).deadline()==w.getTime()+1800,"Clock did not start");
                TrialLedger.get(w).put(e.player.getUuid(),h.vault().asLong(),new TrialLedger.Entry(4,w.getTime(),false,false));
                touch(w,e,h,0,null);
                c.assertTrue(entry(w,h,e).bits()==1,"Old timer should expire");
                touch(w,e,h,1,null);touch(w,e,h,2,null);
            }
            case GOBLETS -> {
                touch(w,e,h,0,Items.MILK_BUCKET);
                c.assertTrue(e.count(Items.MILK_BUCKET)==1&&entry(w,h,e).bits()==0,"Wrong item consumed");
                touch(w,e,h,0,Items.WATER_BUCKET);
                c.assertTrue(e.count(Items.BUCKET)==1&&e.count(Items.WATER_BUCKET)==0,"Bucket not returned");
                touch(w,e,h,1,b.item("leaf"));touch(w,e,h,2,Catalog.DEW);
                c.assertTrue(e.count(Catalog.DEW)==0&&e.count(b.item("leaf"))==0,"Missing cost");
            }
            case SEA -> {
                c.assertTrue(!e.player.isSubmergedInWater(),"Dry control in water");e.click(h.node(0));
                c.assertTrue(entry(w,h,e).bits()==0,"Opened while dry");
                for(int n=0;n<3;n++){touch(w,e,h,n,null);c.assertTrue(e.player.isSubmergedInWater(),"Dry station "+n);}
            }
            case CITY -> {
                touch(w,e,h,h.balance()==8?1:0,null);
                touch(w,e,h,h.balance()==5?1:2,null);
            }
            case VORTEX -> {
                for(int j=0;j<3;j++)for(int k=0;k<3&&((entry(w,h,e).bits()>>(j*2))&3)!=h.target(j);k++)
                    touch(w,e,h,j,null);
            }
        }
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=1000)
    public void retiredAltarsAndWorkingLamps(TestContext c) {
        var w=abyss(c);
        var places=new ArrayList<BlockPos>();
        for(int i=0;i<7;i++){
            var pos=hall(w,Band.at(i)).altar();
            for(int x:new int[]{-2,2})for(int z:new int[]{-2,2})places.add(pos.add(x,0,z));
        }
        Explorer.whenReady(c,w,()->{
            w.getServer().setDifficulty(Difficulty.NORMAL,true);
            try(var e=new Explorer(c,"BellKeeper")){
                for(int i=0;i<7;i++){
                    Band b=Band.at(i);var h=hall(w,b);var pos=h.altar();
                    var ward=h.point(2,1,42);
                    var gem=h.point(3,1,43);
                    place(w,ward,b.block("ward"));place(w,gem,b.block("trophy"));
                    e.visit(w,h.point(0,1,38));e.player.getInventory().clear();
                    e.click(gem);
                    c.assertTrue(!w.getBlockState(gem).get(LIT),"Legacy trophy toggled");
                    w.setBlockState(gem,w.getBlockState(gem).with(LIT,true));
                    c.assertTrue(w.getBlockState(gem).getWeakRedstonePower(w,gem,Direction.UP)==0,"Legacy trophy powered");
                    var old=w.getBlockState(pos);
                    place(w,pos,b.block("altar"));
                    e.hands(b.item("token"),null);
                    e.click(pos);
                    c.assertTrue(e.count(b.item("token"))==1,"Legacy altar consumed a token");
                    c.assertTrue(w.getEntitiesByClass(Hunter.class,new Box(pos).expand(12),
                            m->m.kind().boss&&m.kind().band==b).isEmpty(),"Legacy altar summoned an elder");
                    w.setBlockState(pos,old);
                    // A legacy mob can still load. Ordinary watch lamps must work even with an inert trophy nearby.
                    var boss=(Hunter)Species.get(b,8).type.create(w);
                    boss.refreshPositionAndAngles(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,0,0);
                    boss.setAiDisabled(true);
                    c.assertTrue(w.spawnEntity(boss),"Old entity registration missing "+b.layer);
                    e.click(ward);
                    c.assertTrue(w.getBlockState(ward).get(LIT)
                            &&w.getBlockState(ward).getWeakRedstonePower(w,ward,Direction.UP)==15,"Watch failed to detect hostile mob");
                    w.getBlockState(ward).scheduledTick(w,ward,w.random);
                    c.assertTrue(!w.getBlockState(ward).get(LIT),"Watch did not reset");
                    boss.damage(e.player.getDamageSources().playerAttack(e.player),10000);
                    c.assertTrue(!boss.isAlive()&&w.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,new Box(pos).expand(8),
                            it->it.getStack().isOf(b.item("wild_heart"))).isEmpty(),"Legacy elder core dropped "+b.layer);
                    boss.discard();
                }
            }
            c.complete();
        },places.toArray(BlockPos[]::new));
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=300)
    public void workstationsAndTools(TestContext c){
        var w=abyss(c);
        var p=new BlockPos(47,226,74);
        Explorer.whenReady(c,w,()->work(c,w,p),p,p.south(9));
    }
    private void work(TestContext c,ServerWorld w,BlockPos p) {
        try(var e=new Explorer(c,"FieldEngineer")){
            w.getServer().setDifficulty(Difficulty.NORMAL,true);
            for(int x=-2;x<=2;x++)for(int y=-1;y<=4;y++)for(int z=-3;z<=9;z++)
                place(w,p.add(x,y,z),y==-1?Blocks.STONE:Blocks.AIR);
            e.visit(w,p.north(2));
            for(int i=0;i<7;i++){
                var b=Band.at(i);e.player.getInventory().clear();place(w,p,b.block("workshop"));
                switch(b.layer){
                    case RIM -> {
                        place(w,p.east(),b.block("ore"));e.click(p);
                        c.assertTrue(e.player.getItemCooldownManager().isCoolingDown(b.item("workshop")),"Survey inactive");
                    }
                    case FOREST -> {
                        var m=(Hunter)Species.get(b,4).type.create(w);
                        m.refreshPositionAndAngles(p.getX()+.5,p.getY(),p.getZ()+3.5,0,0);
                        c.assertTrue(w.spawnEntity(m),"Test hunter");m.setTarget(e.player);
                        e.click(p);m.setTarget(e.player);
                        c.assertTrue(m.getTarget()==null,"Distractor failed");m.discard();
                    }
                    case FAULT -> {
                        e.hands(b.item("planks"),Catalog.ROPE.asItem());e.player.getMainHandStack().setCount(11);
                        var d=e.player.getHorizontalFacing();var dest=p.offset(d);
                        place(w,dest,Blocks.BEDROCK);e.click(p);
                        c.assertTrue(w.getBlockState(dest).isOf(Blocks.BEDROCK)&&e.count(b.item("planks"))==11&&e.count(Catalog.ROPE.asItem())==1,"Failed bridge billed");
                        place(w,dest,Blocks.AIR);place(w,p.offset(d,6),Blocks.GOLD_BLOCK);e.click(p);
                        c.assertTrue(e.count(b.item("planks"))==6&&e.count(Catalog.ROPE.asItem())==0&&w.getBlockState(p.offset(d,5)).isOf(b.block("planks"))
                                &&w.getBlockState(p.offset(d,6)).isOf(Blocks.GOLD_BLOCK),"Blocked bridge continuation");
                        for(int k=1;k<=6;k++)place(w,p.offset(d,k),Blocks.AIR);
                    }
                    case GOBLETS -> {
                        e.hands(b.item("leaf"),null);e.click(p);c.assertTrue(e.count(Catalog.DEW)==0,"Discount dew");
                        e.player.getMainHandStack().setCount(3);e.click(p);
                        c.assertTrue(e.count(Catalog.DEW)==1&&e.count(b.item("leaf"))==0,"Dew recipe");
                    }
                    case SEA -> {
                        e.hands(Items.WATER_BUCKET,Catalog.SALT);e.click(p);
                        c.assertTrue(e.count(Items.BUCKET)==1&&e.count(Catalog.SALT)==0&&e.count(Items.PACKED_ICE)==2,"Cold well");
                    }
                    case CITY -> {
                        e.hands(b.item("wild_pearl"),b.item("prize"));e.click(p);
                        c.assertTrue(e.count(Catalog.PEARL)==3&&e.count(b.item("wild_pearl"))==0,"Barter bonus");
                    }
                    case VORTEX -> {e.click(p);c.assertTrue(e.player.getItemCooldownManager().isCoolingDown(b.item("workshop")),"Survey inactive");}
                }
            }
            var drill=Band.at(2).item("arm");
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)place(w,p.add(x,0,z),Blocks.STONE);
            place(w,p.east(),Blocks.BEDROCK);place(w,p.west(),Blocks.DIAMOND_ORE);
            for(var layer:Stratum.values()){
                var weapon=Band.of(layer).item("arm");
                e.hands(weapon,null);
                c.assertTrue(!e.use() && e.count(weapon)==1 && !e.player.getItemCooldownManager().isCoolingDown(weapon),
                        "Old elder weapon activated "+layer);
            }
            e.hands(drill,null);
            var hit=new net.minecraft.util.hit.BlockHitResult(p.toCenterPos(),Direction.UP,p,false);
            c.assertTrue(!drill.useOnBlock(new ItemUsageContext(e.player,Hand.MAIN_HAND,hit)).isAccepted()
                    &&w.getBlockState(p).isOf(Blocks.STONE)&&w.getBlockState(p.south()).isOf(Blocks.STONE)
                    &&w.getBlockState(p.east()).isOf(Blocks.BEDROCK)&&w.getBlockState(p.west()).isOf(Blocks.DIAMOND_ORE),
                    "Old elder weapon mined blocks");
            e.hands(Band.at(0).item("prize"),null);
            c.assertTrue(e.use()&&e.player.getMainHandStack().getNbt().getLong("Trail")==e.player.getBlockPos().asLong(),"Save trail");
            e.hands(Band.at(3).item("prize"),null);
            e.player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON,160,0));
            c.assertTrue(e.use()&&!e.player.hasStatusEffect(StatusEffects.POISON),"Cure");
            e.hands(Band.at(6).item("prize"),null);e.player.fallDistance=40;e.player.setVelocity(0,-1.4,0);
            c.assertTrue(e.use()&&e.player.fallDistance==0&&e.player.getVelocity().y==0,"Failed brake");
        }
        c.complete();
    }
}
