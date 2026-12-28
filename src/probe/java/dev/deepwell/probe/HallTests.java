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
import net.minecraft.world.GameRules;
import static net.minecraft.state.property.Properties.LIT;

public final class HallTests implements FabricGameTest {
    private static ServerWorld abyss(TestContext c){return c.getWorld().getServer().getWorld(Deepwell.ABYSS);}
    private static Hall hall(ServerWorld w,Band b){
        long seed=Surveyor.seed(w);
        return Hall.forCell(seed,new Landform(seed),2,0,b.layer);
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
    public void retiredHallsInAnIsolatedLegacyCell(TestContext c){
        var w=abyss(c);
        // MC's fluid update samples a box one block wider than the
        // player. Wait for *both* sides even if a valve is on a chunk seam.
        var edges=new java.util.HashSet<BlockPos>();
        var dive=hall(w,Band.of(Stratum.SEA));
        for(int station=0;station<3;station++)for(int x:new int[]{-2,2})for(int z:new int[]{-2,2}){
            var corner=dive.node(station).add(x,0,z);
            edges.add(new BlockPos(corner.getX() & ~15,corner.getY(),corner.getZ() & ~15));
        }
        Explorer.whenReady(c,w,()->verifyHalls(c,w),edges.toArray(BlockPos[]::new));
    }
    private void verifyHalls(TestContext c,ServerWorld w){
        long seed=Surveyor.seed(w);
        var land=new Landform(seed);
        Set<Long> prepared=new HashSet<>();
        for(int i=0;i<7;i++){
            var h=hall(w,Band.at(i));
            for(var p:List.of(h.sign(),h.vault(),h.altar(),h.workbench(),h.node(0),h.node(1),h.node(2))){
                var chunk=w.getChunk(p);
                if(prepared.add(chunk.getPos().toLong())){
                    // The compatibility fixture writes sections directly. Mark the
                    // test chunks dirty so player travel cannot lose a room.
                    Monuments.generate(chunk,land,seed);
                    chunk.setNeedsSaving(true);
                }
            }
        }
        for(int i=0;i<7;i++){
            var b=Band.at(i);var h=hall(w,b);
            eq(c,w,h.sign(),b,"guide");eq(c,w,h.vault(),b,"vault");c.assertTrue(!w.getBlockState(h.altar()).isOf(b.block("altar")),"Generated retired altar "+b.layer);eq(c,w,h.workbench(),b,"workshop");
            var distant=new BlockPos(2_321_123,h.sign().getY(),-1_321_852);
            var site=Landmark.forCell(seed,land,0,0,b.layer);
            var trail=Transect.destination(Transect.frame(seed,land,b.layer));
            c.assertTrue(site.threshold().equals(Surveyor.nearest(w,distant,false))
                    &&trail.equals(Surveyor.nearest(w,distant,true)),"Distant chart "+b.layer);
            var original=Hall.forCell(seed,land,0,0,b.layer);
            c.assertTrue(!w.getBlockState(original.sign()).isOf(b.block("guide"))
                    &&!w.getBlockState(original.vault()).isOf(b.block("vault"))
                    &&!w.getBlockState(original.workbench()).isOf(b.block("workshop")),
                    "Old fantasy structure generated in a new chasm "+b.layer);
            c.assertTrue(site.equals(SiteUse.closest(w,distant,b.layer,false))
                    && site.equals(SiteUse.closest(w,distant,b.layer,true)),"Distant landmark "+b.layer);
            c.assertTrue(w.getChunkManager().getWorldChunk(distant.getX()>>4,distant.getZ()>>4)==null,
                    "Chart loaded distant chunks");
            var old=Hall.forCell(seed,land,1,-1,b.layer);
            c.assertTrue(old.equals(Surveyor.plan(w,old.vault())),"Legacy vault key "+b.layer);
            w.getChunk(old.vault());
            c.assertTrue(!w.getBlockState(old.vault()).isOf(b.block("vault")),"Duplicate hall "+b.layer);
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
        if(h.layer()==Stratum.SEA){
            if(w.getFluidState(pos.up(2)).isEmpty())
                throw new IllegalStateException("Missing water in legacy fixture "+pos+" "+
                        w.getBlockState(pos)+" "+w.getBlockState(pos.up())+" "+w.getBlockState(pos.up(2)));
            e.player.baseTick();e.player.baseTick();
        }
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
                int wrong=(h.real()+1)%3;
                var area=new Box(h.node(wrong)).expand(5);
                int before=w.getEntitiesByClass(Hunter.class,area,Hunter::isAlive).size();
                touch(w,e,h,wrong,Catalog.WHISTLES.get(0));
                c.assertTrue(!entry(w,h,e).solved()&&e.player.getItemCooldownManager().isCoolingDown(Catalog.WHISTLES.get(0))
                        &&w.getEntitiesByClass(Hunter.class,area,Hunter::isAlive).size()==before,"False call created a hunter");
                for(var whistle:Catalog.WHISTLES)e.player.getItemCooldownManager().remove(whistle);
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
                for(int n=0;n<3;n++){touch(w,e,h,n,null);c.assertTrue(e.player.isSubmergedInWater(),"Dry station "+n+" pos="+e.player.getPos()+" eye="+e.player.getEyePos()+" wet="+e.player.isTouchingWater());}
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
    private static void step(ServerWorld w,Explorer e,BlockPos pos,Block block){
        place(w,pos,block);
        block.onSteppedOn(w,pos,w.getBlockState(pos),e.player);
    }
    private static void shallowAlarms(TestContext c,ServerWorld w,BlockPos start,Explorer e){
        var spawning=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
        boolean previous=spawning.get();
        var birds=new ArrayList<Hunter>();
        try{
            spawning.set(true,w.getServer());
            var rim=Band.of(Stratum.RIM);
            var forest=Band.of(Stratum.FOREST);
            float health=e.player.getHealth();
            // Leave two blocks of clear space around each trap for the old spawn
            // path. An obstructed or unloaded room would mask a regression.
            for(var b:List.of(rim,forest)){
                var q=start.withY(b.layer.bottom()+34);
                for(int x=-3;x<=3;x++)for(int y=-1;y<=3;y++)for(int z=-3;z<=12;z++)
                    place(w,q.add(x,y,z),y==-1?Blocks.STONE:Blocks.AIR);
                e.visit(w,q);
                e.player.setSneaking(true);
                step(w,e,q.down(),b.block("trap"));
                eq(c,w,q.down(),b,"trap");
                e.player.setSneaking(false);
                var room=new Box(q).expand(6);
                int before=w.getEntitiesByClass(Hunter.class,room,Hunter::isAlive).size();
                for(int n=0;n<3;n++){
                    step(w,e,q.down(),b.block("trap"));
                    eq(c,w,q.down(),b,"tiles");
                }
                c.assertTrue(w.getEntitiesByClass(Hunter.class,room,Hunter::isAlive).size()==before
                        &&e.player.getHealth()==health,"Shallow alarm spawned a wave or injured the explorer: "+b.layer);
            }
            var q=e.player.getBlockPos();
            for(int distance:new int[]{3,6,11}){
                var bird=(Hunter)Species.site(0).type.create(w);
                bird.refreshPositionAndAngles(q.getX()+.5,q.getY(),q.getZ()+distance+.5,0,0);
                bird.setAiDisabled(true);
                c.assertTrue(w.spawnEntity(bird),"Missing carrion bird fixture");
                birds.add(bird);
            }
            for(int y=0;y<=3;y++)place(w,q.south().up(y),Blocks.STONE);
            step(w,e,q.down(),forest.block("trap"));
            c.assertTrue(birds.stream().allMatch(h->h.getTarget()==null),"Alarm alerted a bird through stone");
            for(int y=0;y<=3;y++)place(w,q.south().up(y),Blocks.AIR);
            for(int i=0;i<3;i++)step(w,e,q.down(),forest.block("trap"));
            c.assertTrue(birds.get(0).getTarget()==e.player&&birds.get(1).getTarget()==null
                    &&birds.get(2).getTarget()==null,"Repeated alarms pulled a flock or missed the nearest bird");
            place(w,q.north(2),forest.block("workshop"));
            e.hands(null,null);
            e.click(q.north(2));
            birds.get(0).setTarget(e.player);
            c.assertTrue(birds.get(0).getTarget()==null,"Forest workshop did not distract the alarmed bird");
            birds.get(0).discard();birds.get(1).discard();
            step(w,e,q.down(),forest.block("trap"));
            c.assertTrue(birds.get(2).getTarget()==null,"Alarm drew a distant bird");

            e.visit(w,start);
            e.player.setOnGround(true);
            e.player.setVelocity(Vec3d.ZERO);
            step(w,e,start.down(),rim.block("jet"));
            var hop=e.player.getVelocity();
            c.assertTrue(hop.horizontalLengthSquared()==0&&hop.y>.4&&hop.y<=.5,"Unsafe rim launch");
            e.player.setVelocity(Vec3d.ZERO);
            for(int i=0;i<4;i++){
                e.player.timeUntilRegen=0;
                step(w,e,start.down(),rim.block("thorn"));
            }
            c.assertTrue(e.player.getHealth()==health&&e.player.hasStatusEffect(StatusEffects.SLOWNESS),
                    "Rim thorns should briefly slow the explorer without draining health");
            e.player.removeStatusEffect(StatusEffects.SLOWNESS);
            e.player.setSneaking(true);
            step(w,e,start.down(),rim.block("thorn"));
            step(w,e,start.down(),rim.block("jet"));
            c.assertTrue(!e.player.hasStatusEffect(StatusEffects.SLOWNESS)&&e.player.getVelocity().equals(Vec3d.ZERO),
                    "Sneaking did not bypass rim terrain");
            e.player.setSneaking(false);
            step(w,e,start.down(),Band.of(Stratum.FAULT).block("jet"));
            c.assertTrue(e.player.getVelocity().horizontalLengthSquared()>1,"Fault fan lost its horizontal push");
            e.player.setVelocity(Vec3d.ZERO);
        }finally{
            birds.forEach(h->{if(!h.isRemoved())h.discard();});
            spawning.set(previous,w.getServer());
        }
    }
    private void work(TestContext c,ServerWorld w,BlockPos p) {
        try(var e=new Explorer(c,"FieldEngineer")){
            w.getServer().setDifficulty(Difficulty.NORMAL,true);
            shallowAlarms(c,w,p.west(5),e);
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
                    case FOREST -> c.assertTrue(e.player.getItemCooldownManager().isCoolingDown(b.item("workshop")),
                            "Forest workshop cooldown missing");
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
                        e.hands(Catalog.CURED,b.item("prize"));e.click(p);
                        c.assertTrue(e.count(Catalog.PEARL)==0&&e.count(Catalog.CURED)==1,"Price check sold an item");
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
