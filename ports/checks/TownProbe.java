package dev.matrix;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.VillageBook;
import dev.deepwell.explore.VillageLives;
import dev.deepwell.wild.Resident;
import dev.deepwell.wild.Town;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameRules;

/** Dedicated, isolated Fabric 1.20.4 stress test. Never distributed in the game jar.
 * A simulated visitor performs one roll check every tick, deliberately more
 * frequently than ordinary play. No real account and no connected client. */
public final class TownProbe implements net.fabricmc.api.DedicatedServerModInitializer {
    private static final int WARM=100, SAMPLES=400;
    private static final UUID ACCOUNT=new UUID(0x06a9ea5170475cabL,0x9518ef1f02bced6cL);
    private ServerWorld world;
    private VillageBook book;
    private BlockPos centre;
    private Visitor guest;
    private int round,stage,age;
    private long start;
    private int[] counts;
    private boolean active;
    private final StringBuilder rows=new StringBuilder("entries,age,tick_ns,visit_ns\n");
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}

    // VISITOR

    public void onInitializeServer(){
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(this::begin);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.START_SERVER_TICK.register(server->start=System.nanoTime());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private void begin(MinecraftServer server){
        try{
            round=Integer.getInteger("deepwell.test.round",0);
            check(round==1||round==2,"Unexpected round");
            world=server.getWorld(Deepwell.ABYSS);
            check(world!=null&&server.getOverworld().getSeed()==750714L&&server.isOnThread(),"Expected a disposable server");
            world.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false,server);
            world.getGameRules().get(GameRules.DO_DAYLIGHT_CYCLE).set(false,server);
            var site=VillageLives.village(world);
            centre=site.marker();
            int x=centre.getX()>>4,z=centre.getZ()>>4;
            for(int i=x-2;i<=x+2;i++)for(int k=z-2;k<=z+2;k++){
                world.setChunkForced(i,k,true);
                world.getChunk(i,k);
            }
            book=VillageBook.get(world);
            counts=round==1?new int[]{0,12,256,4096}:new int[]{4096};
            check(book.roll().size()==counts[0],"Unexpected archive on startup");
            guest=new Visitor(world,55);
            guest.near(site.point(0,1,-4));
            check(VillageLives.inside(world,guest.player.getBlockPos()),"Outside village");
            inspect();
            active=true;
        }catch(Throwable e){fail(e);}
    }

    private void fill(){
        int total=counts[stage];
        while(book.roll().size()<total){
            int seat=book.roll().size();
            var key=book.life(ACCOUNT).id();
            book.bind(ACCOUNT,1+seat%6,centre,0);
            var entry=book.retire(ACCOUNT,key,"Guest"+seat,new ItemStack(Items.APPLE),new ItemStack(Items.GOLDEN_HELMET));
            check(entry!=null&&entry.seat()==seat&&entry.generation()==seat+1,"Retirement rejected");
        }
        inspect();
    }

    private void inspect(){
        check(book.roll().size()==counts[stage]&&book.archive().size()==counts[stage],"Archive size changed");
        check(book.life(ACCOUNT).generation()==counts[stage]+1,"Current identity wrong");
        var seen=new HashSet<UUID>();
        for(int i=0;i<counts[stage];i++){
            var f=book.roll().get(i);
            check(book.former(f.id())==f&&f.seat()==i&&f.generation()==i+1&&f.account().equals(ACCOUNT)
                &&f.shape()==1+i%6&&f.name().equals("Guest"+i)&&seen.add(f.id())
                &&f.hat().isOf(Items.GOLDEN_HELMET)&&f.token().isOf(Items.APPLE),"Changed record "+i);
        }
    }

    private int occupants(){
        var visible=world.getEntitiesByClass(Resident.class,new Box(centre).expand(44,30,44),e->e.isAlive()&&e.former()!=null);
        var seen=new HashSet<UUID>();
        for(var e:visible)check(seen.add(e.former())&&book.former(e.former())!=null
            &&Town.body(e.former()).equals(e.getUuid()),"Duplicate or unregistered former resident");
        check(visible.size()==Math.min(12,counts[stage]),"Unexpected visible population "+visible.size());
        return visible.size();
    }

    private boolean pending(){
        var site=VillageLives.village(world);
        for(int x=(site.cx()-28)>>4;x<=(site.cx()+28)>>4;x++)
            for(int z=(site.cz()-28)>>4;z<=(site.cz()+28)>>4;z++)
                if(!world.isChunkLoaded(net.minecraft.util.math.ChunkPos.toLong(x,z)))return true;
        return false;
    }
    private int known(){
        return world.getEntitiesByClass(Resident.class,new Box(centre).expand(44,30,44),
            e->e.isAlive()&&e.former()!=null).size();
    }
    private void tick(MinecraftServer server){
        if(!active)return;
        try{
            int initial=round==2&&age<WARM&&pending()?known():-1;
            long before=System.nanoTime();
            Town.visit(guest.player);
            long end=System.nanoTime();
            if(initial>=0){
                check(known()==initial,"A returning resident was created before its entity records loaded");
                Deepwell.LOG.info("MATRIX street deferred age={} prior={}",age,initial);
            }
            if(age>=WARM)rows.append(counts[stage]).append(',').append(age-WARM)
                .append(',').append(end-start).append(',').append(end-before).append('\n');
            if(++age==WARM)occupants();
            if(age<WARM+SAMPLES)return;
            inspect();
            Deepwell.LOG.info("MATRIX street round={} entries={} live={} samples={}",round,counts[stage],occupants(),SAMPLES);
            if(++stage!=counts.length){
                fill();
                age=0;
                return;
            }
            active=false;
            guest.close();
            Files.writeString(Path.of("street-"+round+".csv"),rows.toString(),java.nio.file.StandardOpenOption.CREATE_NEW);
            Deepwell.LOG.info("MATRIX PASS round={} records=4096",round);
        }catch(Throwable e){fail(e);}
    }
    private void fail(Throwable e){
        active=false;
        Deepwell.LOG.error("MATRIX FAIL",e);
    }
}
