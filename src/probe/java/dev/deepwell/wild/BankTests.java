package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.probe.Explorer;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.Entity;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameRules;

public final class BankTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="spring-school",tickLimit=1300)
    public void aShelteredPool(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=dev.deepwell.world.Landmark.forCell(seed,new Landform(seed),0,0,Stratum.GOBLETS);
        var skin=dev.deepwell.world.RefugeSpring.bath(f);
        var shore=dev.deepwell.world.RefugeSpring.edge(f);
        var deep=dev.deepwell.world.RefugeSpring.deep(f);
        var marker=dev.deepwell.world.RefugeSpring.vent(f);
        var region=new Box(marker).expand(14);
        var type=Species.site(Ecology.BATHER).type;
        var chunks=new java.util.ArrayList<BlockPos>();
        for(int u=-24;u<=0;u+=8)for(int v=0;v<=32;v+=8)chunks.add(f.point(u,1,v));
        Explorer.whenHeld(t,w,release->{
            var a=new Explorer(t,"Bather");
            var b=new Explorer(t,"DryStep");
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            var regen=w.getGameRules().get(GameRules.NATURAL_REGENERATION);
            boolean before=rule.get(),old=regen.get();
            Runnable reset=()->{
                for(var fish:w.getEntitiesByType(type,region,Entity::isAlive))fish.discard();
                rule.set(before,w.getServer());regen.set(old,w.getServer());a.close();b.close();release.run();
            };
            try{
                for(int v=0;v<=14;v++){
                    var floor=f.point(-12,v<9?0:v<12?-1:-2,v);
                    t.assertTrue(!w.isAir(floor)&&w.isAir(floor.up())&&w.isAir(floor.up(2)),"Blocked approach at "+floor);
                }
                for(int x=-18;x<=-4;x++)for(int v=11;v<=25;v++)for(int y=-4;y<=-2;y++){
                    var p=f.point(x,y,v);
                    if(!w.getBlockState(p).isOf(net.minecraft.block.Blocks.WATER))continue;
                    for(var side:Direction.values())if(side!=Direction.UP)
                        t.assertTrue(!w.isAir(p.offset(side)),"Water leaks at "+p+" "+side);
                }
                regen.set(false,w.getServer());rule.set(true,w.getServer());
                a.visit(w,f.point(-12,1,4));b.visit(w,shore);
                var habitat=new Niches(w,a.player,Stratum.GOBLETS);
                for(int i=0;i<14;i++)habitat.spring();
                var fish=w.getEntitiesByType(type,region,Entity::isAlive);
                t.assertTrue(!fish.isEmpty()&&fish.size()<=4,"Spring fish absent or over cap "+fish.size());
                rule.set(false,w.getServer());
                a.visit(w,skin);
                a.player.setHealth(10);b.player.setHealth(10);
                // Embedded connections don't supply the player tick that updates fluid contact.
                a.player.playerTick();b.player.playerTick();
                t.assertTrue(a.player.isTouchingWater()&&!b.player.isTouchingWater(),"Invalid bath control: "+skin+" "+w.getBlockState(skin));
                t.createTimedTaskRunner().expectMinDurationAndRun(240,()->{
                    try{
                        boolean helped=a.player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.REGENERATION)||a.player.getHealth()>10;
                        Deepwell.LOG.info("[SPRING] {} fish, wet={} dry={}, touching water={}, target={}, fish={}",
                                fish.size(),a.player.getHealth(),b.player.getHealth(),a.player.isTouchingWater(),a.player.getPos(),
                                fish.stream().map(e->e.getPos()+" "+((Resident)e).special()).toList());
                        t.assertTrue(helped,"Fish never reached the bather");
                        t.assertTrue(!b.player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.REGENERATION)
                                &&b.player.getHealth()==10,"Bath affected dry land");
                    }finally{reset.run();}
                    t.complete();
                });
            }catch(Throwable error){reset.run();throw error;}
        },chunks.toArray(BlockPos[]::new));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="kelp-bait",tickLimit=1300)
    public void oneBiteBetweenTwoRods(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.SEA);
        var p=f.point(-9,-133,-54);
        var lead=new java.util.ArrayList<BlockPos>();
        for(int u=-17;u<=5;u+=6)for(int v=-61;v<=-46;v+=6)lead.add(f.point(u,-132,v));
        Explorer.whenHeld(t,w,release->{
            var a=new Explorer(t,"Fisher");
            var b=new Explorer(t,"SecondRod");
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean before=rule.get();
            var group=new java.util.ArrayList<Entity>();
            Runnable reset=()->{
                group.forEach(Entity::discard);rule.set(before,w.getServer());a.close();b.close();release.run();
            };
            var kind=Species.site(Ecology.HAMA);
            var bait=dev.deepwell.explore.Catalog.BAIT;
            var item=dev.deepwell.explore.Catalog.HAMA;
            try{
                rule.set(false,w.getServer());
                for(var fish:w.getEntitiesByType(kind.type,new Box(p).expand(14),Entity::isAlive))fish.discard();
                int n=0;
                for(var user:java.util.List.of(a,b)){
                    int side=n++==0?-1:1;
                    user.visit(w,f.point(-3,-132,-54+side));
                    user.hands(bait,net.minecraft.item.Items.FISHING_ROD);
                    var line=new net.minecraft.entity.projectile.FishingBobberEntity(user.player,w,0,0);
                    line.refreshPositionAndAngles(p.getX()+.5+side*.41,p.getY()+.5,p.getZ()+.5,0,0);
                    line.setVelocity(Vec3d.ZERO);
                    group.add(line);
                    t.assertTrue(w.spawnEntity(line)&&user.player.fishHook==line,"Did not bind rod");
                }
                var one=(Resident)kind.spawn(w,p.down(2),net.minecraft.entity.SpawnReason.NATURAL);
                var other=(Resident)kind.spawn(w,p.down(3).east(),net.minecraft.entity.SpawnReason.NATURAL);
                t.assertTrue(one!=null&&other!=null,"No fish pocket");
                other.setPersistent();group.add(one);group.add(other);
                t.createTimedTaskRunner().expectMinDurationAndRun(52,()->{
                    try{
                        boolean aHas=one.atLine(a.player.fishHook),bHas=one.atLine(b.player.fishHook);
                        Deepwell.LOG.info("[BAIT] fish {} lines {} {}. Bites {} {}",one.getPos(),
                            a.player.fishHook==null?null:a.player.fishHook.getPos(),
                            b.player.fishHook==null?null:b.player.fishHook.getPos(),aHas,bHas);
                        t.assertTrue(aHas!=bHas,"One fish should bite one hook");
                        t.assertTrue(!other.atLine(a.player.fishHook)&&!other.atLine(b.player.fishHook),"Fed fish took bait");
                        var first=aHas?a:b;var empty=aHas?b:a;
                        t.assertTrue(empty.use()&&empty.count(item)==0&&empty.count(bait)==1&&one.isAlive(),"Lost bait or stole catch");
                        t.assertTrue(first.use()&&first.count(item)==1&&first.count(bait)==0&&one.isRemoved(),"Missing fish or bait not consumed");
                        t.assertTrue(other.isAlive()&&first.player.fishHook==null&&empty.player.fishHook==null,"Stale float or fed fish lost");
                        t.assertTrue(first.player.getOffHandStack().getDamage()==1&&empty.player.getOffHandStack().getDamage()==0,"Wrong rod wear");
                        Deepwell.LOG.info("[BAIT] One catch on the last bait. Second line and fed fish untouched.");
                    }finally{reset.run();}
                    t.complete();
                });
            }catch(Throwable ex){reset.run();throw ex;}
        },lead.toArray(BlockPos[]::new));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="stone-trout",tickLimit=1200)
    public void troutAtTheLowerBank(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.RIM);
        var bench=f.point(16,215,-44);
        var pond=f.point(19,213,-41);
        Explorer.whenReady(t,w,()->{
            var p=new Explorer(t,"Angler");
            var type=Species.site(Ecology.TROUT).type;
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            var area=new Box(pond).expand(27,18,27);
            boolean before=rule.get();
            try{
                p.visit(w,bench);
                var bank=new Niches(w,p.player,Stratum.RIM);
                for(var old:w.getEntitiesByType(type,area,Entity::isAlive))old.discard();
                rule.set(false,w.getServer());
                t.assertTrue(!bank.pool(),"Spawned with rule off");
                rule.set(true,w.getServer());
                for(int i=0;i<12;i++)bank.pool();
                int count=w.getEntitiesByType(type,area,Entity::isAlive).size();
                t.assertTrue(count>0&&count<=3,"Expected trout in the pool, got "+count);
                Deepwell.LOG.info("[BANK] {} trout below Stone Ark, rule checked",count);
            }finally{
                for(var fish:w.getEntitiesByType(type,area,Entity::isAlive))fish.discard();
                rule.set(before,w.getServer());
                p.close();
            }
            t.complete();
        },bench,pond,f.point(16,213,-42),f.point(22,213,-40));
    }
}
