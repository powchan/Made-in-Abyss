package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.*;
import dev.deepwell.ruins.SiteUse;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;

import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageBook.*;
import static dev.deepwell.explore.VillageLives.say;
import static dev.deepwell.explore.VillageLives.room;

/** Two independent, optional white-whistle stations. Both depend on the real
 * building. They never take a chunk ticket and never control the descent. */
public final class WhitePost {
    private WhitePost(){}
    private record Address(Landmark site,UUID id){}
    private static final Map<ServerWorld,Address[]> PLACES=new WeakHashMap<>();
    private static Address address(ServerWorld w,boolean sea){
        var places=PLACES.computeIfAbsent(w,world->new Address[2]);int i=sea?1:0;
        if(places[i]==null){
            long seed=Surveyor.seed(w);
            Landmark s=Landmark.forCell(seed,new Landform(seed),0,0,sea?Stratum.SEA:Stratum.FOREST);
            places[i]=new Address(s,UUID.nameUUIDFromBytes(("deepwell:post/"+s.layer().id+"/"+seed).getBytes(StandardCharsets.UTF_8)));
        }
        return places[i];
    }
    static Landmark site(ServerWorld w,boolean sea){return address(w,sea).site();}
    static boolean intact(ServerWorld w,Landmark station){
        return station.present()&&Deepwell.inside(w)&&SiteUse.intact(w,station.marker(),station.layer());
    }
    static boolean near(Landmark site,BlockPos at,int width,int height){
        return Math.abs(at.getX()-site.cx())<=width&&Math.abs(at.getZ()-site.cz())<=width&&Math.abs(at.getY()-site.y())<=height;
    }
    public static void tick(ServerPlayerEntity p,Life l){
        var w=p.getServerWorld();var layer=Stratum.at(p.getBlockY());
        if(layer!=Stratum.FOREST&&layer!=Stratum.SEA)return;
        boolean sea=layer==Stratum.SEA;
        if(sea)Observation.tick(p,l);
        else if(l.training()>0)FieldPractice.tick(p,l);
        if((p.age+p.getId())%60!=0)return;
        var post=site(w,sea);
        if(near(post,p.getBlockPos(),36,28))attend(w,sea);
    }
    static Resident attend(ServerWorld w,boolean sea){
        var post=address(w,sea);var s=post.site();
        if(!intact(w,s)||!w.shouldTick(s.marker()))return null;
        if(w.getEntity(post.id()) instanceof Resident host)return host;
        if(!w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)||!Town.peopleLoaded(w,s,10))return null;
        int guise=sea?8:7;
        for(int x:new int[]{-3,3,-4,4,-2,2}){
            var place=s.point(x,1,-2);
            if(!w.isChunkLoaded(place)||!w.shouldTick(place))continue;
            var host=Species.site(Ecology.LOCAL).spawn(w,place,SpawnReason.EVENT,mob->{
                Resident person=(Resident)mob;
                person.setUuid(post.id());
                person.person(guise,null,label("name."+guise));
            });
            if(host instanceof Resident npc)return npc;
        }
        return null;
    }
    static void guard(ServerWorld w,Resident npc){
        if(!Deepwell.inside(w)){npc.discard();return;}
        var post=address(w,npc.shape()==8);
        if(!post.id().equals(npc.getUuid())||!near(post.site(),npc.getBlockPos(),10,5)||npc.hasVehicle()
                ||w.isChunkLoaded(post.site().marker())&&!intact(w,post.site())){
            if(npc.bout!=null)npc.bout.end(npc,w,false);
            if(npc.lesson!=null)npc.lesson.end(npc);
            npc.discard();
        }
    }
    public static boolean find(ServerPlayerEntity p,Landmark station){
        boolean sea=station.layer()==Stratum.SEA;
        if(!sea&&station.layer()!=Stratum.FOREST)return false;
        var npc=attend(p.getServerWorld(),sea);
        if(npc==null)return false;
        say(p,"atPost",npc.getName(),npc.getBlockPos().toShortString());
        return false; // Keep the original site hints and imprint tutorial.
    }
    static boolean here(Resident npc,ServerPlayerEntity p){
        var w=p.getServerWorld();
        if(p.isSpectator()||!p.isAlive()||!npc.isAlive()||npc.isRemoved()||npc.getWorld()!=w
                ||npc.squaredDistanceTo(p)>36||!Deepwell.inside(w))return false;
        var post=address(w,npc.shape()==8);
        return post.id().equals(npc.getUuid())&&intact(w,post.site());
    }
    static void talk(Resident npc,ServerPlayerEntity p){
        if(!here(npc,p))return;
        if(npc.shape()==7){
            if(npc.lesson!=null&&npc.lesson.fighter(p)){npc.lesson.end(npc);say(p,"spar.stop");}
            else FieldPractice.show(npc,p);
            return;
        }
        var w=p.getServerWorld();
        if(npc.bout!=null){
            if(npc.bout.fighter(p)){npc.bout.end(npc,w,false);say(p,"trial.stop");}
            else say(p,"trial.busy");
            return;
        }
        int path=of(p).research();
        var offer=p.getMainHandStack().copy();
        say(p,"trial.greet."+path);
        ChoiceBoard.open(p,"name.8",()->here(npc,p),b->{
            b.button(4,Catalog.CRADLE,label("trial.map"),()->{
                b.close();
                var well=site(w,true).point(0,1,17);
                say(p,"trial.bell",well.toShortString());
            });
            b.hint(8,Catalog.WHISTLES.get(4),label("trial.free"));
            if(path==0){
                Observation.board(b,npc,p);
                b.choose(11,Catalog.SEALED,label("trial.submit"),label("trial.fee"),()->{
                    if(!here(npc,p)||!ItemStack.areEqual(offer,p.getMainHandStack())){say(p,"moved");return;}
                    submit(npc,p);
                });
                if(!offer.isEmpty())b.put(10,offer);
                b.choose(15,Items.IRON_SWORD,label("trial.fight"),label("trial.risk"),()->PressureBout.begin(npc,p));
                b.hint(24,Items.SHIELD,label("trial.evade"));
                b.hint(20,Catalog.RECORDER,label("trial.offer"));
                b.hint(31,Items.OAK_SIGN,label("trial.pick"));
            }else{
                b.hint(20,path==1?Catalog.SEALED:path==2?Items.IRON_SWORD:Items.MAP,label("trial.result."+path));
                b.button(22,Catalog.BENCH,label("trial.inspect"),()->{
                    b.close();
                    if(here(npc,p))experiment(p);
                });
                b.hint(24,path==3?Items.PAPER:Catalog.RECORDER,label("trial.kept"));
                if(path==3){
                    b.hint(26,Items.WRITTEN_BOOK,label("glass.a"));
                    b.hint(27,Items.WRITTEN_BOOK,label("glass.b"));
                }
            }
        });
    }
    static void challenge(Resident npc,ServerPlayerEntity p){
        if(!here(npc,p)||p.isCreative()||of(p).research()!=0||p.currentScreenHandler!=p.playerScreenHandler)return;
        if(p.isSneaking()){
            say(p,"trial.warn");talk(npc,p);
        }else p.sendMessage(label("trial.alert"),true);
    }
    static boolean submit(Resident npc,ServerPlayerEntity p){
        var stack=p.getMainHandStack();
        if(!here(npc,p)||npc.shape()!=8||p.isCreative()||of(p).research()!=0||npc.bout!=null)return false;
        if(!stack.isOf(Catalog.SEALED)||FindItem.layer(stack).ordinal()<Stratum.SEA.ordinal()||ItemTrail.seal(stack)==null){
            say(p,"trial.need");return false;
        }
        if(!room(p,new ItemStack(Catalog.RECORDER),1))return false;
        stack.decrement(1);win(p,1);return true;
    }
    static void win(ServerPlayerEntity p,int path){
        if(of(p).research()!=0||p.isCreative()||p.isSpectator())return;
        get(p.getServerWorld()).research(p.getUuid(),path);
        var reward=new ItemStack(Catalog.RECORDER);
        ItemTrail.touch(p,reward);
        p.getInventory().offerOrDrop(reward);
        say(p,"trial.result."+path);
    }
    private static void experiment(ServerPlayerEntity p){
        var item=p.getMainHandStack();
        if(!item.isOf(Catalog.SEALED)){say(p,"trial.test");return;}
        var a=FindItem.result(item,false);var b=FindItem.result(item,true);
        say(p,"trial.reading",Catalog.relic(a).getName(),Catalog.relic(b).getName());
    }
}
