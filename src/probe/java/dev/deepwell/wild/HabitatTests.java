package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.probe.Explorer;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameRules;
import java.util.*;
import static dev.deepwell.wild.Ecology.*;
import static dev.deepwell.world.Stratum.*;

/** Two explorers, real generated terrain, natural spawn path only.
 * Each visit exercises the same lottery as a six-second server check. */
public final class HabitatTests implements FabricGameTest {
    private record Watch(Stratum layer, BlockPos feet, int[] targets){}
    private static void near(List<Watch> trail,Landmark a,int u,int h,int v,int...targets){
        trail.add(new Watch(a.layer(),a.point(u,h,v),targets));
    }
    private static BlockPos[] square(BlockPos q,int radius){
        var l=new ArrayList<BlockPos>();
        for(int i=-radius;i<=radius;i+=16)for(int j=-radius;j<=radius;j+=16)l.add(q.add(i,0,j));
        return l.toArray(BlockPos[]::new);
    }
    private static void visit(TestContext t,ServerWorld w,List<Watch> route,int i) {
        if(i==route.size()){t.complete();return;}
        var stop=route.get(i);
        Explorer.whenReady(t,w,()->{
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean original=rule.get();
            try(var e=new Explorer(t,"Scout");var f=new Explorer(t,"Naturalist")){
                e.visit(w,stop.feet);
                f.visit(w,stop.feet.east());
                var a=new Niches(w,e.player,stop.layer);
                var b=new Niches(w,f.player,stop.layer);
                var zone=new Box(stop.feet).expand(52);
                rule.set(false,w.getServer());
                for(int k=0;k<6;k++)t.assertTrue(!a.visit()&&!b.visit(),"Disabled "+stop);
                rule.set(true,w.getServer());
                boolean nest=Arrays.stream(stop.targets).anyMatch(j->j==CARRION);
                for(int k=0;k<42;k++){
                    a.visit();b.visit();
                    if(nest){a.roost();b.roost();}
                }
                var seen=new TreeMap<String,Integer>();
                for(int j=0;j<Species.SITE_COUNT;j++){
                    var s=Species.site(j);
                    var group=w.getEntitiesByType(s.type,zone,Entity::isAlive);
                    if(group.isEmpty())continue;
                    seen.put(s.skill,group.size());
                    int cap=switch(j){
                        case MONKEY,BEAR,ONI,FLOCK -> 2;
                        case HAMMER,MIZOU,YADONE -> 3;
                        case TROUT,ROHANA,MOUSE -> 4;
                        case HAMA -> 5;
                        case LOCAL -> VillageWalk.LIMIT;
                        default -> 1;
                    };
                    if(j==MOUSE){
                        // Count the mouth and the two burrows separately. The player's
                        // viewing volume can contain all three independent groups.
                        long seed=Surveyor.seed(w);
                        var a3=Transect.frame(seed,new Landform(seed),FAULT);
                        long fruit=group.stream().filter(m->a3.u(m.getBlockX(),m.getBlockZ())<0).count();
                        long mouth=group.stream().filter(m->a3.v(m.getBlockX(),m.getBlockZ())> -45).count();
                        t.assertTrue(fruit<=4&&mouth<=2&&group.size()-fruit-mouth<=3,
                                "Burrow caps "+fruit+"/"+(group.size()-fruit-mouth)+"/"+mouth);
                    }else t.assertTrue(group.size()<=cap,"Multiplayer exceeded "+s.skill+" "+group.size());
                    for(var animal:group){
                        t.assertTrue(w.isSpaceEmpty(animal.getBoundingBox()),"Suffocating "+s.skill);
                        if(j==MIST){
                            var hunter=(Hunter)animal;
                            var city=Landmark.forCell(Surveyor.seed(w),new Landform(Surveyor.seed(w)),0,0,CITY);
                            var horn=city.point(-3,1,-28);
                            t.assertTrue(!hunter.flight.raiding(),"Village entered without the hunt");
                            e.visit(w,horn.south());e.hands(null,null);e.click(horn);
                            t.assertTrue(hunter.flight.raiding(),"Village invitation failed");
                        }
                        animal.discard();
                    }
                }
                Deepwell.LOG.info("[HABITAT] {} {} {}",stop.layer,stop.feet,seen);
                for(int j:stop.targets)t.assertTrue(seen.containsKey(Species.site(j).skill),
                        "Missing "+Species.site(j).skill+" "+stop.feet+" saw "+seen);
            }finally{rule.set(original,w.getServer());}
            t.waitAndRun(1,()->visit(t,w,route,i+1));
        },square(stop.feet,48));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="camp-vessel",tickLimit=1000)
    public void whiteBox(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var land=new Landform(seed);
        var a=Landmark.forCell(seed,land,0,0,FOREST);
        var box=a.point(-3,21,-6);
        var axis=land.axis(0,0);
        var type=dev.deepwell.fauna.Fauna.REMNANT;
        var area=new Box(box).expand(14);
        Explorer.whenReady(t,w,()->{
            var cover=w.getBlockState(box.up());
            var initial=w.getBlockState(box);
            try(var cook=new Explorer(t,"Cook");var guest=new Explorer(t,"Guest")){
                cook.visit(w,a.point(-2,21,-6));guest.visit(w,a.point(-4,21,-6));
                t.assertTrue(initial.isOf(Catalog.VESSEL)&&cover.isAir(),"Buried or missing vessel "+box);
                cook.hands(null,null);cook.click(box);
                cook.hands(Catalog.CUT,null);
                w.setBlockState(box.up(),Blocks.STONE.getDefaultState());
                cook.click(box);
                t.assertTrue(cook.count(Catalog.CUT)==1&&w.getEntitiesByType(type,area,Entity::isAlive).isEmpty(),
                        "Blocked lid consumed food");
                w.setBlockState(box.up(),cover);
                // Turn the long axis away from the shaft. The crawling direction must be independent.
                w.setBlockState(box,initial.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_90));
                cook.click(box);
                guest.hands(Catalog.STEAK,null);guest.click(box);
                var live=w.getEntitiesByType(type,area,Entity::isAlive);
                t.assertTrue(live.size()==1&&cook.count(Catalog.CUT)==0&&guest.count(Catalog.STEAK)==1,
                        "Charged the wrong player or two simultaneous spawns");
                var piece=live.get(0);
                double begin=Math.hypot(piece.getX()-axis.x()-.5,piece.getZ()-axis.z()-.5);
                for(int tick=1;tick<=101;tick++){piece.age=tick;piece.tick();}
                double end=Math.hypot(piece.getX()-axis.x()-.5,piece.getZ()-axis.z()-.5);
                t.assertTrue(begin-end>6.3&&piece.isAlive()&&Math.abs(piece.getY()-box.getY())<.4,
                        "Stuck on furniture or crawled toward a false axis "+piece.getPos()+" "+(begin-end));
                for(int tick=102;tick<=123&&piece.isAlive();tick++){piece.age=tick;piece.tick();}
                t.assertTrue(piece.isRemoved()&&!type.isSaveable(),"Persistent sample");
                guest.click(box);
                t.assertTrue(guest.count(Catalog.STEAK)==0,"Box failed to reset");
                var next=w.getEntitiesByType(type,area,Entity::isAlive).get(0);
                for(int tick=1;tick<=90;tick++){next.age=tick;next.tick();}
                t.assertTrue(w.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,area,e->e.getStack().isOf(Catalog.CUT)
                        ||e.getStack().isOf(Catalog.STEAK)).isEmpty(),"Cook regained the meat");
                Deepwell.LOG.info("[VESSEL] White box, clearance, two users, {} blocks toward axis and expiry verified",begin-end);
            }finally{
                w.setBlockState(box,initial);w.setBlockState(box.up(),cover);
                for(var e:w.getEntitiesByType(type,area,Entity::isAlive))e.discard();
            }
            t.complete();
        },square(box,16));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="camp-lens",tickLimit=1000)
    public void throughGlass(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var a=Landmark.forCell(seed,new Landform(seed),0,0,FOREST);
        var lens=a.point(-3,22,-18);
        var wall=a.point(-3,22,-19);
        var roost=a.point(-20,19,-55);
        Explorer.whenReady(t,w,()->{
            var flag=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean was=flag.get();
            var saved=w.getBlockState(wall);
            var area=new Box(roost).expand(5);
            var species=Species.site(MONKEY);
            try(var first=new Explorer(t,"Watcher");var second=new Explorer(t,"Scribe")){
                first.visit(w,a.point(-3,21,-17));
                second.visit(w,a.point(-4,21,-17));
                var state=w.getBlockState(lens);
                t.assertTrue(state.isOf(Catalog.SCOPE),"No telescope on the high balcony "+lens);
                var facing=state.get(net.minecraft.state.property.Properties.HORIZONTAL_FACING);
                t.assertTrue(lens.offset(facing).equals(wall)&&saved.isAir(),"Blind eyepiece "+saved);
                for(int depth=1;depth<=6;depth++)for(int dy=-1;dy<=2;dy++)
                    t.assertTrue(w.isAir(lens.offset(facing,depth).up(dy)),"Overhang in the aperture");
                var n=new Niches(w,first.player,FOREST);
                flag.set(true,w.getServer());
                for(int i=0;i<6;i++)n.visit();
                var group=w.getEntitiesByType(species.type,area,Entity::isAlive);
                t.assertTrue(group.size()==2,"Perch not populated or cap missed "+group.size());
                for(var animal:group)t.assertTrue(animal.squaredDistanceTo(first.player)>33*33,"Too close for range test");
                var book=dev.deepwell.explore.Folio.get(w);
                var one=first.player.getUuid();var two=second.player.getUuid();
                first.hands(null,null);
                first.click(lens);
                t.assertTrue(book.sightings(one).isEmpty(),"Empty hand recorded a page");
                second.hands(FieldJournal.BOOK,null);
                w.setBlockState(wall,Blocks.STONE.getDefaultState());
                second.click(lens);
                t.assertTrue(book.sightings(two).isEmpty(),"Observed through rock");
                w.setBlockState(wall,saved);
                first.player.getItemCooldownManager().remove(Catalog.SCOPE.asItem());
                first.hands(FieldJournal.BOOK,null);
                first.click(lens);
                t.assertTrue(book.sightings(one).get(67+MONKEY)&&!book.studies(one).get(67+MONKEY)
                        &&book.sightings(two).isEmpty(),"Unclear sight line, journal leak or unearned study "+book.sightings(one));
                // The adjustable lens uses the saddle of the spyglass, not the fixed
                // scope. A look away or an opaque block must break the dwell.
                second.visit(w,lens.up());
                second.hands(net.minecraft.item.Items.SPYGLASS,Catalog.LENS);
                second.player.getInventory().offerOrDrop(new net.minecraft.item.ItemStack(FieldJournal.BOOK));
                var focus=new FieldJournal.Focus();
                var delta=group.get(0).getEyePos().subtract(second.player.getEyePos());
                second.player.setYaw((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
                float angle=(float)-Math.toDegrees(Math.atan2(delta.y,Math.hypot(delta.x,delta.z)));
                second.player.setPitch(angle);
                for(int i=0;i<4;i++)focus.sample(second.player);
                second.player.setPitch(-80);
                focus.sample(second.player);
                second.player.setPitch(angle);
                focus.sample(second.player);
                t.assertTrue(book.sightings(two).isEmpty(),"Journal wrote after broken focus");
                var obstruction=BlockPos.ofFloored(second.player.getEyePos().add(delta.normalize().multiply(2)));
                var old=w.getBlockState(obstruction);
                try{
                    w.setBlockState(obstruction,Blocks.STONE.getDefaultState());
                    for(int i=0;i<8;i++)focus.sample(second.player);
                    t.assertTrue(book.sightings(two).isEmpty(),"Spyglass recorded through rock");
                }finally{w.setBlockState(obstruction,old);}
                for(int i=0;i<5;i++)focus.sample(second.player);
                t.assertTrue(book.sightings(two).get(67+MONKEY)&&!book.studies(two).get(67+MONKEY),
                        "Spyglass failed on a steady target with clear sight "+book.sightings(two));
                second.player.getItemCooldownManager().remove(Catalog.SCOPE.asItem());
                second.hands(Catalog.LENS,null);
                second.click(lens);
                Deepwell.LOG.info("[LENS] Beyond 33 blocks. Two Inbyo, one sighting, no study. Blocked and independent observers passed.");
            }finally{
                w.setBlockState(wall,saved);
                flag.set(was,w.getServer());
                for(var animal:w.getEntitiesByType(species.type,area,Entity::isAlive))animal.discard();
            }
            t.complete();
        },square(a.point(-12,21,-36),32));
    }

    /** Isolate the contest branch of normal two-slot aerial generation.
     * No hit, motion, target or status effect is supplied by the test. */
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="city-rivals",tickLimit=900)
    public void territorialDragons(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var axis=new Landform(Surveyor.seed(w)).axis(0,0);
        var origin=new BlockPos(axis.x(),-273,axis.z());
        Explorer.whenHeld(t,w,release->{
            var flag=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean before=flag.get();
            var area=new Box(origin).expand(46);
            var species=Species.site(DRAGON);
            var witness=new Explorer(t,"Skylight");
            var hidden=new Explorer(t,"Roof");
            var blocks=new LinkedHashMap<BlockPos,net.minecraft.block.BlockState>();
            Runnable done=()->{
                for(var e:w.getEntitiesByType(species.type,area,Entity::isAlive))e.discard();
                blocks.forEach(w::setBlockState);
                witness.close();hidden.close();flag.set(before,w.getServer());release.run();
            };
            try{
                var first=(Hunter)species.spawn(w,origin,net.minecraft.entity.SpawnReason.NATURAL);
                t.assertTrue(first!=null,"No space for the first dragon "+origin);
                flag.set(false,w.getServer());
                t.assertTrue(!Habitat.challenge(w,first,origin),"Bypassed spawn rule");
                flag.set(true,w.getServer());
                witness.visit(w,origin.east(6));
                t.assertTrue(!Habitat.challenge(w,first,origin),"Started on top of observer");
                witness.visit(w,origin.south(30));
                t.assertTrue(Habitat.challenge(w,first,witness.player.getBlockPos()),"No clear flight corridor");
                t.assertTrue(!Habitat.challenge(w,first,origin),"Doubled natural pair");
                flag.set(false,w.getServer());
                var pair=w.getEntitiesByType(species.type,area,Entity::isAlive);
                t.assertTrue(pair.size()==2,"Too many dragons "+pair.size());
                var second=(Hunter)(pair.get(0)==first?pair.get(1):pair.get(0));
                var middle=first.getPos().lerp(second.getPos(),.5);
                var offset=first.getPos().subtract(second.getPos()).normalize();
                int x=(int)Math.round(offset.z*4),z=(int)Math.round(-offset.x*4);
                var p=BlockPos.ofFloored(middle).add(x,0,z);
                var q=BlockPos.ofFloored(middle).add(-x,0,-z);
                for(var floor:List.of(p.down(),q.down(),q.up(2))){
                    blocks.put(floor,w.getBlockState(floor));
                    w.setBlockState(floor,Blocks.STONE.getDefaultState());
                }
                witness.visit(w,p);hidden.visit(w,q);
                double gap=first.distanceTo(second);
                t.createTimedTaskRunner().expectMinDurationAndRun(87,()->{
                    try{
                        var tag=new net.minecraft.nbt.NbtCompound();second.flight.write(tag);
                        t.assertTrue(first.isAlive()&&second.isAlive()&&gap>14&&first.distanceTo(second)>3,
                                "Failed to separate "+gap+" now "+first.distanceTo(second));
                        t.assertTrue(tag.getInt("ScaleRecovery")>0&&tag.getInt("RivalryRest")>130,
                                "No scale burst on impact "+tag);
                        t.assertTrue(witness.player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON)
                                &&!hidden.player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON),
                                "Sky exposure mismatch "+witness.player.getPos()+" / "+hidden.player.getPos());
                        t.assertTrue(first.getTarget()==null&&second.getTarget()==null,"Switched to double pursuit");
                        var restored=(Hunter)species.type.create(w);
                        restored.flight.read(tag);
                        var saved=new net.minecraft.nbt.NbtCompound();restored.flight.write(saved);
                        t.assertTrue(!restored.flight.displaying()&&saved.getInt("RivalryRest")==tag.getInt("RivalryRest")
                                &&saved.getInt("ScaleRecovery")==tag.getInt("ScaleRecovery"),"Rival on reload "+saved);
                        restored.discard();
                        Deepwell.LOG.info("[RIVALS] {} initial gap. Paired pass, exposed witness poisoned, sheltered witness clear. Recovery persisted.",gap);
                    }finally{done.run();}
                    t.complete();
                });
            }catch(Throwable problem){done.run();throw problem;}
        },square(origin,32));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="cliff-nest",tickLimit=1200)
    public void theColonyClosesRanks(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=Transect.frame(seed,new Landform(seed),FAULT);
        int y=Transect.passY(7);
        var perch=f.point(7,y+3,-27);
        Explorer.whenHeld(t,w,release->{
            var left=(Resident)Species.site(MOUSE).type.create(w);
            var right=(Resident)Species.site(MOUSE).type.create(w);
            var bird=(Hunter)Species.site(JACK).type.create(w);
            Runnable done=()->{left.discard();right.discard();bird.discard();release.run();};
            try{
                int u=6;
                for(var a:List.of(left,right)){
                    var start=f.point(u,y+1,-33);u+=2;
                    a.refreshPositionAndAngles(start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
                    t.assertTrue(w.spawnEntity(a),"Failed to place mouse");
                }
                bird.refreshPositionAndAngles(perch.getX()+.5,perch.getY(),perch.getZ()+.5,0,0);
                bird.setAiDisabled(true);bird.setNoGravity(true);
                t.assertTrue(w.spawnEntity(bird),"Failed to place bird");
                t.assertTrue(bird.flight.canReach(w,left)&&bird.flight.canReach(w,right),"Prey hidden at start");
                t.createTimedTaskRunner().expectMinDurationAndRun(65,()->{
                    try{
                        Deepwell.LOG.info("[NEST] alarm {} and {}, at {} {}. Bird {}. Nearby vine {}",
                                left.special(),right.special(),left.getPos(),right.getPos(),bird.getPos(),
                                w.getBlockState(f.point(7,y+3,-37)));
                        t.assertTrue(left.special()&&right.special()&&left.distanceTo(right)<1.9f,"Nest did not bunch up");
                        t.assertTrue(!bird.flight.canReach(w,left)&&!bird.flight.canReach(w,right),"Ignored group protection");
                        var saved=new net.minecraft.nbt.NbtCompound();
                        right.writeCustomDataToNbt(saved);
                        t.assertTrue(!saved.getBoolean("Habit"),"Saved a temporary gesture");
                        left.setPersistent();
                    }catch(Throwable error){done.run();throw error;}
                }).expectMinDurationAndRun(5,()->{
                    try{
                        t.assertTrue(!left.special()&&!right.special(),"Alarm stuck after a mouse was fed");
                        t.assertTrue(!bird.flight.canReach(w,left)&&bird.flight.canReach(w,right),"Lonely wild animal was still sheltered");
                        Deepwell.LOG.info("[NEST] A lone wild animal was exposed again, fed companion spared");
                    }finally{done.run();}
                    t.complete();
                });
            }catch(Throwable failure){done.run();throw failure;}
        },square(perch,18));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="cliff-hunt",tickLimit=900)
    public void exposedPrey(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var a=Transect.frame(seed,new Landform(seed),FAULT);
        int y=Transect.passY(7);
        var perch=a.point(7,y+3,-28);
        Explorer.whenHeld(t,w,release->{
            var prey=(Resident)Species.site(MOUSE).type.create(w);
            var pet=(Resident)Species.site(MOUSE).type.create(w);
            var named=(Resident)Species.site(MOUSE).type.create(w);
            var animal=(Hunter)Species.site(JACK).type.create(w);
            var here=new ArrayList<Entity>();Collections.addAll(here,prey,pet,named,animal);
            Runnable done=()->{for(var e:here)e.discard();release.run();};
            try{
                int z=-35;
                // Immobile for this targeting test. Two of the mice are closer,
                // but they belong to players. Neither must be targeted or hit.
                for(var r:List.of(prey,pet,named)){
                    var foot=a.point(7,y+1,z++);
                    r.refreshPositionAndAngles(foot.getX()+.5,foot.getY(),foot.getZ()+.5,0,0);
                    r.setAiDisabled(true);
                    t.assertTrue(w.spawnEntity(r),"Failed to place prey");
                }
                pet.setPersistent();named.setCustomName(net.minecraft.text.Text.literal("Friend"));
                animal.refreshPositionAndAngles(perch.getX()+.5,perch.getY(),perch.getZ()+.5,0,0);
                t.assertTrue(w.spawnEntity(animal),"Failed to place predator");
                t.assertTrue(animal.flight.canReach(w,prey)&&!animal.flight.canReach(w,pet)
                        &&!animal.flight.canReach(w,named),"Protection or clear ray missing");
                t.createTimedTaskRunner().expectMinDurationAndRun(22,()->{
                    if(animal.getTarget()!=prey){done.run();throw new IllegalStateException("Wrong target "+animal.getTarget());}
                }).expectMinDurationAndRun(51,()->{
                    try{
                        t.assertTrue(prey.getHealth()<prey.getMaxHealth(),"No hunt in the clearing");
                        t.assertTrue(pet.getHealth()==pet.getMaxHealth()&&named.getHealth()==named.getMaxHealth(),"Owned animal injured");
                        Deepwell.LOG.info("[CLIFF] Madokajack hit wild prey and spared both protected animals");
                    }finally{done.run();}
                    t.complete();
                });
            }catch(Throwable err){done.run();throw err;}
        },square(perch,16));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="fauna",tickLimit=2200)
    public void sitesAndDoubleOccupancy(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);var land=new Landform(seed);
        var trail=new ArrayList<Watch>();
        near(trail,Transect.frame(seed,land,RIM),0,254,-81,SAKA);
        near(trail,Landmark.forCell(seed,land,0,0,RIM),0,1,-12,HAMMER,TROUT,SNARE);
        near(trail,Transect.frame(seed,land,FOREST),0,111,-51,ROHANA,OTTO,MONKEY);
        near(trail,Transect.frame(seed,land,FOREST),-28,157,-56,CARRION);
        var fault=Transect.frame(seed,land,FAULT);
        near(trail,fault,-15,Transect.passY(-15)+1,Transect.passV(-15),MOUSE);
        near(trail,fault,25,Transect.passY(25)+1,Transect.passV(25),MOUSE,AMA);
        near(trail,fault,7,Transect.passY(7)+1,-56,JACK,MOUSE);
        near(trail,Landmark.forCell(seed,land,0,0,FAULT),6,1,-10,JACK);
        visit(t,w,trail,0);
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="fauna-deep",tickLimit=2200)
    public void sitesBelowTheFault(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);var land=new Landform(seed);
        var trail=new ArrayList<Watch>();
        near(trail,Transect.frame(seed,land,GOBLETS),0,Transect.gardenY(0,-49)+1,-49,BEAR,ONI,ORB);
        var sea=Transect.frame(seed,land,SEA);
        near(trail,sea,0,-132,-53,HAMA,EDU);
        near(trail,sea,52,-169,-8,STINGER);
        var city=Transect.frame(seed,land,CITY);
        near(trail,city,59,-224,4,DAIO,MIZOU);
        near(trail,city,-63,-276,-7,YADONE,SAKA);
        near(trail,Landmark.forCell(seed,land,0,0,CITY),0,1,-25,MIST);
        near(trail,Transect.frame(seed,land,VORTEX),Transect.spiralX(19),Transect.spiralY(19)+1,
                Transect.spiralZ(19),GIANT);
        visit(t,w,trail,0);
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="meadow-swarm",tickLimit=2400)
    public void twoKindsOfFlower(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var a=Transect.frame(seed,new Landform(seed),CITY);
        var real=a.point(-58,-271,33);
        var fake=a.point(-58,-271,37);
        Explorer.whenReady(t,w,()->{
            var server=w.getServer();
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean enabled=rule.get();
            var previous=w.getDifficulty();
            var bugs=Species.site(SWARM).type;
            var area=new Box(fake).expand(27);
            var air=new dev.deepwell.field.ExpeditionWeather();
            var state=w.getBlockState(real);
            try(var e=new Explorer(t,"Botanist")){
                rule.set(true,server);
                server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
                var p=e.player;
                e.visit(w,a.point(-58,-271,31));
                e.click(real);
                t.assertTrue(e.count(Catalog.SPICE)==1,"No fruit from the road");
                e.visit(w,real);
                p.age=100;air.tick(p,CITY);
                t.assertTrue(w.getEntitiesByType(bugs,area,Entity::isAlive).isEmpty(),"Real flower woke bugs");
                e.visit(w,fake);
                server.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL,true);
                p.age=125;air.tick(p,CITY);
                t.assertTrue(w.getEntitiesByType(bugs,area,Entity::isAlive).isEmpty(),"Swarm in peaceful");
                server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
                p.age=610;air.tick(p,CITY);
                var first=w.getEntitiesByType(bugs,area,Entity::isAlive);
                t.assertTrue(first.size()==3,"First VI swarm size "+first.size());
                // Time is stepped by hand. Move the first three off their
                // birth cells, keeping them alive within the density sample.
                for(var b:first)b.setPosition(b.getX(),b.getY()+3,b.getZ());
                p.age=1085;air.tick(p,CITY);
                t.assertTrue(w.getEntitiesByType(bugs,area,Entity::isAlive).size()==3,"Early second VI swarm");
                p.age=1090;air.tick(p,CITY);
                var all=w.getEntitiesByType(bugs,area,Entity::isAlive);
                t.assertTrue(all.size()==5&&all.stream().allMatch(b->b.getTarget()==p),"Bad second VI swarm "+all.size());
                Deepwell.LOG.info("[MEADOW] real harvest, peaceful silence, 3 insects + 2 after 480 ticks");
            }finally{
                w.setBlockState(real,state,Block.NOTIFY_LISTENERS);
                for(var mob:w.getEntitiesByType(bugs,area,Entity::isAlive))mob.discard();
                rule.set(enabled,server);
                server.setDifficulty(previous,true);
            }
            t.complete();
        },square(fake,16));
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="fauna-removed",tickLimit=3200)
    public void lostNestAndDisturbedFlower(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var a=Transect.frame(seed,new Landform(seed),GOBLETS);
        var nest=a.point(-16,-38,-46);
        Explorer.whenReady(t,w,()->{
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean original=rule.get();
            Deepwell.LOG.info("[HABITAT] nest chunks ready, starting removal and disturbance assertions");
            var state=w.getBlockState(nest);
            t.assertTrue(state.isOf(Catalog.NEST),"Nest absent");
            // This scenario rolls the full habitat lottery sixty times.
            // Despawn only the wildlife it added to this shared test world.
            var patchArea=new Box(Transect.destination(a)).expand(60);
            var prior=new HashSet<>(w.getEntitiesByClass(net.minecraft.entity.mob.PathAwareEntity.class,patchArea,Entity::isAlive));
            try(var e=new Explorer(t,"Gardener")){
                rule.set(true,w.getServer());
                e.visit(w,Transect.destination(a));
                var area=new Box(nest).expand(40);
                w.setBlockState(nest,Blocks.AIR.getDefaultState(),Block.NOTIFY_LISTENERS);
                var actual=new Niches(w,e.player,GOBLETS);
                for(int j=0;j<60;j++)actual.visit();
                t.assertTrue(w.getEntitiesByType(Species.site(ONI).type,area,Entity::isAlive).isEmpty(),
                             "Birds appeared after the nest was removed");
                var f=findBloom(w,a);
                var insects=Species.site(SWARM).type;
                var patch=new Box(f).expand(28);
                rule.set(false,w.getServer());
                Ecology.disturb(w,e.player,f);
                t.assertTrue(w.getEntitiesByType(insects,patch,Entity::isAlive).isEmpty(),"Disabled swarm");
                rule.set(true,w.getServer());
                for(int j=0;j<4;j++)Ecology.disturb(w,e.player,f);
                var bugs=w.getEntitiesByType(insects,patch,Entity::isAlive);
                t.assertTrue(!bugs.isEmpty()&&bugs.size()<=5,"Bad swarm size "+bugs.size());
                for(var bug:bugs){
                    t.assertTrue(bug.getTarget()==e.player,"Insects forgot their target");
                    bug.discard();
                }
            }finally{
                for(var mob:w.getEntitiesByClass(net.minecraft.entity.mob.PathAwareEntity.class,patchArea,Entity::isAlive))
                    if((mob instanceof Hunter||mob instanceof Resident)&&!prior.contains(mob))mob.discard();
                w.setBlockState(nest,state,Block.NOTIFY_LISTENERS);
                rule.set(original,w.getServer());
            }
            t.complete();
        },square(Transect.destination(a),32));
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="burrow",tickLimit=2100)
    public void foragingAtTheLip(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var a=Transect.frame(seed,new Landform(seed),FAULT);
        var entrance=a.point(25,Transect.passY(25)+1,Transect.passV(25)-8);
        var mouth=a.point(25,Transect.passY(25)+1,Transect.passV(25)-9);
        var edges=square(entrance,16);
        Explorer.whenReady(t,w,()->{
            var keeper=new Explorer(t,"FruitPicker");
            keeper.visit(w,a.point(25,Transect.passY(25)+1,Transect.passV(25)-2));
            keeper.hands(Catalog.FRUIT,null);
            var snail=(Resident)Species.site(AMA).spawn(w,entrance,net.minecraft.entity.SpawnReason.NATURAL);
            t.assertTrue(snail!=null&&!snail.special(),"Missing young animal");
            t.waitAndRun(1,()->{
                for(var q:edges)w.setChunkForced(q.getX()>>4,q.getZ()>>4,true);
            });
            t.waitAndRun(155,()->{
                var pos=snail.getBlockPos();
                Deepwell.LOG.info("[ROOTS] juvenile position {} supporting block {} target {} age={} settled={}",
                        snail.getPos(),w.getBlockState(pos.down()),w.getBlockState(mouth.down()),snail.age,snail.special());
                if(!snail.special()){
                    keeper.close();snail.discard();
                    for(var q:edges)w.setChunkForced(q.getX()>>4,q.getZ()>>4,false);
                }
                t.assertTrue(snail.special()&&w.getBlockState(pos.down()).isOf(Catalog.PITCHER)
                    &&!entrance.equals(pos),"Did not crawl to a lip "+pos+" age="+snail.age+" start="+entrance);
                var record=new net.minecraft.nbt.NbtCompound();
                snail.writeCustomDataToNbt(record);
                var restored=(Resident)Species.site(AMA).type.create(w);
                restored.readCustomDataFromNbt(record);
                t.assertTrue(restored.special(),"Lost adult state on reload");
                var candidates=new BlockPos[]{pos.north(),pos.east(),pos.south(),pos.west()};
                var mice=new ArrayList<Resident>();
                for(var p:candidates)if(!p.equals(pos)&&w.getBlockState(p.down()).isOf(Catalog.PITCHER)
                        &&p.getSquaredDistance(pos)==1){
                    var mouse=(Resident)Species.site(MOUSE).spawn(w,p,net.minecraft.entity.SpawnReason.NATURAL);
                    if(mouse==null)continue;
                    mouse.setAiDisabled(true);
                    mice.add(mouse);
                    if(mice.size()==2)break;
                }
                t.assertTrue(mice.size()==2,"No room for a pair of mice "+pos+" or "+mouth);
                var wild=mice.get(0);var tame=mice.get(1);
                keeper.visit(w,a.point(25,Transect.passY(25)+1,Transect.passV(25)-6));
                tame.interact(keeper.player,net.minecraft.util.Hand.MAIN_HAND);
                t.assertTrue(tame.isPersistent(),"Feeding failed");
                keeper.hands(Catalog.FRUIT,null);
                t.waitAndRun(45,()->{
                    t.assertTrue(wild.isAlive()&&tame.isAlive(),"Fruit failed to distract");
                    keeper.hands(null,null);
                    t.waitAndRun(58,()->{
                        t.assertTrue(tame.isAlive()&&!wild.isAlive(),"Predation chose the wrong mouse "+
                                tame.isAlive()+"/"+wild.isAlive()+" distances "+snail.squaredDistanceTo(wild));
                        t.assertTrue(pos.equals(snail.getBlockPos()),"Mature animal wandered");
                        Deepwell.LOG.info("[ROOTS] Young animal crawled from {} to {}. Adult saved, fed mouse spared",entrance,pos);
                        snail.discard();tame.discard();keeper.close();
                        for(var q:edges)w.setChunkForced(q.getX()>>4,q.getZ()>>4,false);
                        t.complete();
                    });
                });
            });
        },edges);
    }

    /** A raid must travel through the real gateway. An invitation applies
     * to one specific animal only, even while another explorer tries the horn. */
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="invitation",tickLimit=2900)
    public void followTheMistThroughTheGate(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var city=Landmark.forCell(seed,new Landform(seed),0,0,CITY);
        var horn=city.point(-3,1,-28);
        var start=city.point(0,2,-52);
        Explorer.whenReady(t,w,()->{
            var flag=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean was=flag.get();
            var host=new Explorer(t,"Watchman");
            var guest=new Explorer(t,"Ranger");
            host.visit(w,city.point(-2,1,-28));guest.visit(w,city.point(-2,1,-29));
            var mist=(Hunter)Species.site(MIST).spawn(w,start,net.minecraft.entity.SpawnReason.NATURAL);
            t.assertTrue(mist!=null,"Spawn point blocked on the village approach "+start);
            try{
                flag.set(true,w.getServer());
                host.hands(null,null);host.click(horn);
                t.assertTrue(mist.flight.raiding() && HuntingGround.sheltered(w,horn),"Hunt failed or disabled global shelter");
                var second=(Hunter)Species.site(MIST).spawn(w,city.point(1,2,-56),net.minecraft.entity.SpawnReason.NATURAL);
                t.assertTrue(second!=null,"The second mist could not enter the test");
                guest.hands(null,null);guest.click(horn);
                boolean duplicate=second.flight.raiding();second.discard();
                t.assertTrue(!duplicate,"Another player admitted a second mist");
                flag.set(was,w.getServer());
                mist.setPersistent();
                // GameTest releases the warm-up area as soon as this callback
                // returns. Hold the flight corridor for the full measured trip.
                t.waitAndRun(1,()->{
                    for(int at=-56;at<=-14;at+=6){
                        var q=city.point(0,2,at);
                        w.setChunkForced(q.getX()>>4,q.getZ()>>4,true);
                    }
                    trackMist(t,w,city,mist,host,guest,0);
                });
            }catch(Throwable error){
                flag.set(was,w.getServer());host.close();guest.close();mist.discard();throw error;
            }
        },square(city.point(0,1,-36),32));
    }
    private static void trackMist(TestContext t,ServerWorld w,Landmark city,Hunter mist,Explorer host,Explorer guest,int step) {
        t.waitAndRun(5,()->{
            int depth=city.v(mist.getBlockX(),mist.getBlockZ());
            if(step%12==0){
                var record=new net.minecraft.nbt.NbtCompound();
                mist.flight.write(record);
                Deepwell.LOG.info("[HUNT] time={} age={} pos={} velocity={} following={} tick={}",step,mist.age,
                        mist.getPos(),mist.getVelocity(),record.getInt("GateCall"),w.shouldTick(mist.getBlockPos()));
            }
            if(depth>=-24||step>=78||!mist.isAlive()){
                for(int at=-56;at<=-14;at+=6){
                    var q=city.point(0,2,at);
                    w.setChunkForced(q.getX()>>4,q.getZ()>>4,false);
                }
                boolean through=depth>=-24 && mist.isAlive() && mist.flight.raiding() && HuntingGround.sheltered(w,mist.getBlockPos());
                Deepwell.LOG.info("[HUNT] movement after {} ticks to {} (depth {}); inside={}",(step+1)*5,mist.getBlockPos(),depth,through);
                mist.discard();host.close();guest.close();
                t.assertTrue(through,"Hunt never crossed the village entrance "+depth);t.complete();return;
            }
            if(step==16){
                var save=new net.minecraft.nbt.NbtCompound();
                mist.writeCustomDataToNbt(save);mist.readCustomDataFromNbt(save);
                t.assertTrue(mist.flight.raiding(),"Lost the active hunt on NBT round trip");
            }
            trackMist(t,w,city,mist,host,guest,step+1);
        });
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="basin-hunt",tickLimit=1300)
    public void onlyAWetLip(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var a=Transect.frame(seed,new Landform(seed),GOBLETS);
        var wet=CupBasin.garden(a,1);
        var far=CupBasin.garden(a,-1);
        var vantage=a.point(0,-43,-49);
        Explorer.whenReady(t,w,()->{
            var flag=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean was=flag.get();
            var s=Species.site(ORB);
            var area=new Box(vantage).expand(64);
            var water=wet.pore().up();
            var state=w.getBlockState(water);
            try(var e=new Explorer(t,"Taster");var f=new Explorer(t,"Lookout")){
                flag.set(true,w.getServer());
                t.assertTrue(state.isOf(Blocks.WATER)&&w.getBlockState(wet.lip().down()).isOf(Catalog.CUP_SKIN),
                        "Missing generated basin");
                e.visit(w,vantage);
                f.visit(w,wet.lip().up(3));
                var left=new Niches(w,e.player,GOBLETS);
                t.assertTrue(w.getEntitiesByType(s.type,area,Entity::isAlive).isEmpty(),"Basin already occupied before test");
                t.assertTrue(!left.guard(wet),"Spawned on top of another explorer");
                f.visit(w,vantage.east());
                var right=new Niches(w,f.player,GOBLETS);
                flag.set(false,w.getServer());
                t.assertTrue(!left.guard(wet),"Spawned with mob spawning disabled");
                flag.set(true,w.getServer());
                w.setBlockState(water,Blocks.AIR.getDefaultState(),Block.NOTIFY_LISTENERS);
                t.assertTrue(!left.guard(wet)&&!right.guard(wet),"Spawned over a dry pore");
                w.setBlockState(water,state,Block.NOTIFY_LISTENERS);
                t.assertTrue(left.guard(wet),"No animal arrived at the restored basin");
                t.assertTrue(!right.guard(wet)&&!right.guard(far),"Two explorers spawned a duplicate");
                var group=w.getEntitiesByType(s.type,area,Entity::isAlive);
                t.assertTrue(group.size()==1,"Wrong number of guardians "+group.size());
                var beast=(Hunter)group.get(0);
                t.assertTrue(beast.getBlockPos().equals(wet.lip())&&w.isSpaceEmpty(beast.getBoundingBox()),
                        "Animal embedded in the cup");
                beast.setTarget(e.player);
                t.assertTrue(beast.getTarget()==null,"A walker across the valley was engaged");
                e.visit(w,wet.lip().north(5));
                beast.setTarget(e.player);
                t.assertTrue(beast.getTarget()==e.player,"A nearby explorer did not draw its attention");
                var tag=new net.minecraft.nbt.NbtCompound();
                beast.writeCustomDataToNbt(tag);
                var restored=(Hunter)s.type.create(w);
                restored.refreshPositionAndAngles(beast.getX(),beast.getY(),beast.getZ(),0,0);
                restored.readCustomDataFromNbt(tag);
                t.assertTrue(restored.getPositionTarget().equals(wet.lip())&&restored.withinBasin(e.player)
                        &&!restored.withinBasin(f.player),"Reload lost the hunting ground");
                restored.discard();
                e.visit(w,vantage);
                beast.tick();
                t.assertTrue(beast.getTarget()==null&&!beast.charging(),"Pursued an explorer out of the territory");
                Deepwell.LOG.info("[HABITAT] Two explorers, wet basin only, shared territory, saved home and broken pursuit");
            }finally{
                w.setBlockState(water,state,Block.NOTIFY_LISTENERS);
                for(var hunter:w.getEntitiesByType(s.type,area,Entity::isAlive))hunter.discard();
                flag.set(was,w.getServer());
            }
            t.complete();
        },square(vantage,48));
    }

    private static BlockPos findBloom(ServerWorld w,Landmark a){
        for(int u=9;u<=19;u++)for(int v=-68;v<=-58;v++){
            var p=a.point(u,Transect.gardenY(u,v)+1,v);
            if(w.getBlockState(p).isOf(Catalog.FALSE_BLOOM))return p;
        }
        throw new IllegalStateException("No imitation flower in generated garden");
    }
}
