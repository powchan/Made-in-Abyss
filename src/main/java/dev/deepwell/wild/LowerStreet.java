package dev.deepwell.wild;

import dev.deepwell.explore.*;
import dev.deepwell.ruins.SiteUse;
import dev.deepwell.world.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;

import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageLives.*;
import static dev.deepwell.explore.VillageBook.get;

/** A small working market. Each route is a loop of adjacent stalls. No
 * permanent chunk tickets, village-wide searches or duplicate empty booths. */
public final class LowerStreet {
    private LowerStreet(){}
    private static final int[][][] WALK={
        {{-16,-6},{-10,-6},{-5,-7},{2,-6},{9,-7},{15,-6},{8,-5},{1,-5},{-7,-5}},
        {{-11,5},{-11,8},{-13,9},{-13,6},{-11,3},{-10,4}},
        {{-8,-4},{-4,-5},{3,-4},{10,-5},{13,-4},{8,-5},{2,-5},{-5,-4}},
        {{15,-7},{10,-8},{4,-8},{-3,-8},{-10,-8},{-16,-7},{-11,-8},{-5,-7},{6,-7}}
    };
    private static final UUID[] IDS=new UUID[4];
    static {
        for(int n=0;n<IDS.length;n++)IDS[n]=UUID.nameUUIDFromBytes(("deepwell:arcade/"+n).getBytes(StandardCharsets.UTF_8));
    }
    private static BlockPos waypoint(Landmark s,int who,int step){
        var points=WALK[who];
        var pair=points[Math.floorMod(step,points.length)];
        return s.point(pair[0],UnderMarket.FEET,pair[1]);
    }
    private static boolean ready(ServerWorld w,BlockPos pos){
        return w.getChunkManager().getWorldChunk(pos.getX()>>4,pos.getZ()>>4)!=null&&w.shouldTick(pos);
    }
    static boolean visit(ServerWorld w,Landmark site){
        if(!w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)||!UnderMarket.exists(w,site)||
                !SiteUse.intact(w,site.marker(),Stratum.CITY))return false;
        boolean added=false;
        var type=Species.site(Ecology.LOCAL);
        for(int i=0;i<4;i++){
            if(w.getEntity(IDS[i])!=null)continue;
            int n=i;
            for(int j=0;j<3;j++){
                var pos=waypoint(site,i,j);
                if(!ready(w,pos)||w.isPlayerInRange(pos.getX()+.5,pos.getY(),pos.getZ()+.5,2))continue;
                if(type.spawn(w,pos,SpawnReason.NATURAL,entity->{
                    Resident npc=(Resident)entity;
                    npc.setUuid(IDS[n]);
                    npc.person(9+n,null,label("name."+(n+9)));
                })!=null){added=true;break;}
            }
        }
        return added;
    }
    static void watch(ServerWorld w,Resident npc){
        int who=npc.shape()-9;
        if(who<0||who>=4||!npc.getUuid().equals(IDS[who])||!dev.deepwell.Deepwell.inside(w)){npc.discard();return;}
        var site=village(w);
        if(who==2)npc.special(Reparation.get(w).bound(w));
        if(!ready(w,site.marker())||!UnderMarket.exists(w,site))return;
        if(!inside(w,npc.getBlockPos())||npc.hasVehicle()){
            var back=waypoint(site,who,0);
            if(ready(w,back)&&npc.kind().fits(w,back)){
                npc.stopRiding();npc.getNavigation().stop();
                npc.refreshPositionAndAngles(back.getX()+.5,back.getY(),back.getZ()+.5,npc.getYaw(),0);
            }else npc.discard();
            return;
        }
        if(npc.greeting()||npc.conversing()||npc.age<45||!npc.getNavigation().isIdle())return;
        int step=(int)((w.getTime()/155+who*2)%WALK[who].length);
        var at=waypoint(site,who,step);
        if(npc.getBlockPos().getSquaredDistance(at)>2&&ready(w,at)&&w.isAir(at)&&w.isAir(at.up()))
            npc.getNavigation().startMovingTo(at.getX()+.5,at.getY(),at.getZ()+.5,who==1?.54:.75);
    }
    static void talk(Resident npc,ServerPlayerEntity p){
        if(!Market.here(npc,p))return;
        npc.waitFor(p);
        int role=npc.shape();
        var w=p.getServerWorld();var site=village(w);var book=get(w);
        var original=p.getMainHandStack().copy();
        ChoiceBoard.open(p,"name."+role,()->Market.here(npc,p),b->{
            b.hint(0,Items.NAME_TAG,label("greet."+role));
            if(role==9){
                for(int i=1;i<=6;i++){
                    int stall=i;
                    b.button(8+i,VillageWork.icon(i),label("name."+i),()->{
                        b.close();if(!Market.here(npc,p))return;
                        var pos=UnderMarket.rack(site,stall);
                        say(p,"arcade.go",label("name."+stall),pos.toShortString(),label("wish."+stall));
                        if(!ready(w,pos))return;
                        var a=p.getPos().add(0,.75,0);var v=net.minecraft.util.math.Vec3d.ofCenter(pos).add(0,1,0).subtract(a);
                        for(int j=1;j<=20;j++){
                            var q=a.add(v.multiply(j/20.0));
                            w.spawnParticles(ParticleTypes.END_ROD,q.x,q.y,q.z,1,.02,.04,.02,0);
                        }
                    });
                }
            }else if(role==10){
                int portions=book.kettle();boolean cooked=portions<0;
                b.hint(5,cooked?Items.BOWL:Catalog.MUSHROOM,label(cooked?"arcade.cooked":"arcade.brewing",Math.abs(portions)));
                b.button(16,cooked?Items.MUSHROOM_STEW:Catalog.MUSHROOM,label(cooked?"arcade.eat":"arcade.feed"),()->{
                    b.close();
                    if(!Market.here(npc,p)||!ItemStack.areEqual(p.getMainHandStack(),original))return;
                    if(!book.cook(p,cooked)){say(p,"arcade.pause");return;}
                    say(p,cooked?"arcade.fed":book.kettle()<0?"arcade.boil":"arcade.add");
                    w.spawnParticles(ParticleTypes.CLOUD,npc.getX(),npc.getEyeY()+.4,npc.getZ(),6,.18,.18,.18,.01);
                });
            }else if(role==11){
                var ledger=book.accounts;
                b.hint(5,Catalog.SILK,label("arcade.rest"));
                b.hint(7,Catalog.PEARL,label("loan.reserve",ledger.purse()));
                if(ledger.bound(w))b.hint(20,Items.STRING,label("loan.bound"));
                else if(original.isOf(Items.SHEARS)&&original.isDamageable()){
                    int loss=Reparation.snag(original);
                    b.choose(20,Items.SHEARS,label("loan.ask"),label(loss>0?"loan.risk":"loan.usual"),()->{
                        if(!Market.here(npc,p)||npc.sated(w)){say(p,"rest");return;}
                        if(ledger.lend(p,npc,original))npc.breakUntil(w.getTime()+1200);
                    });
                }else b.hint(20,Items.SHEARS,label("loan.bring"));
                b.button(16,Catalog.MUSHROOM,label("arcade.weave"),()->{
                    b.close();
                    if(!Market.here(npc,p)||p.isCreative()||!SiteUse.settled(p))return;
                    if(npc.sated(w)){say(p,"rest");return;}
                    var item=p.getMainHandStack();
                    var piece=new ItemStack(Catalog.SILK);
                    if(!item.isOf(Catalog.MUSHROOM)||!ItemStack.areEqual(item,original)||item.getCount()<4){
                        say(p,"arcade.weave");return;
                    }
                    if(!room(p,piece,4))return;
                    item.decrement(4);p.getInventory().offerOrDrop(piece);npc.breakUntil(w.getTime()+1200);
                    say(p,"arcade.woven");
                });
            }else {
                b.button(5,Items.WRITABLE_BOOK,label("roll",book.roll().size()),()->{b.close();Market.roll(npc,p,0);});
                var frames=book.shelf(1);
                if(!frames.isEmpty()){
                    int i=(int)Math.floorMod(w.getTimeOfDay()/6000L,frames.size());
                    b.put(10,frames.get(i));b.hint(16,Items.GLASS_PANE,label("arcade.play"));
                }else b.hint(16,Items.GLASS_PANE,label("arcade.noPhoto"));
                if(!book.roll().isEmpty()){
                    var latest=book.roll().get(book.roll().size()-1);
                    b.hint(18,VillageWork.icon(latest.shape()),label("arcade.latest",Town.name(latest),label("body."+latest.shape())));
                }
            }
            b.button(25,Items.MAP,label("request.read",book.errands.waiting()),()->{
                b.close();book.errands.browse(p,()->Market.here(npc,p),0);
            });
        });
    }
}
