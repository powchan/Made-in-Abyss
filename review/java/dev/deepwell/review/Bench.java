package dev.deepwell.review;

import com.sun.management.ThreadMXBean;
import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.RelayBlock;
import dev.deepwell.block.RelayEntity;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.field.Expeditions;
import dev.deepwell.field.FieldModel;
import dev.deepwell.field.Survey;
import java.io.BufferedWriter;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.WorldChunk;

import static dev.deepwell.review.Audit.*;

/** Fixed, shuffled four-chunk matrix. Setup, chunk turnover and warm-up are
 * excluded from the steady-state windows. A double scan uses both connections. */
final class Bench {
    private static final BlockPos CENTER=new BlockPos(-16,225,-16);
    private static final boolean COLD=SCOPE.equals("cold");
    private static final int[] LEVELS=COLD?new int[]{0,4096}:new int[]{0,64,512,2048,4096};
    private static final int WARM=96, WINDOW=320;
    private static final Direction[] DIRS={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
    private final Audit driver;
    private final BlockPos gate,bed;
    private final Guest guest;
    private final ThreadMXBean alloc=(ThreadMXBean)ManagementFactory.getThreadMXBean();
    private final long threadId=Thread.currentThread().getId();
    private final BufferedWriter table,change;
    private final List<BlockPos> sites=new ArrayList<>();
    private int step,ticks,run,level,placed,loads,unloads,cycles,spawnEvents,observed;
    private long started,previousStart;
    private int arrivalTicks;
    private double sink;
    private boolean reload;

    Bench(Audit driver,BlockPos gate,BlockPos bed,Guest guest)throws Exception{
        this.driver=driver;this.gate=gate;this.bed=bed;this.guest=guest;
        table=Files.newBufferedWriter(OUT.resolve("steady.csv"));
        table.write("round,anchors,index,kind,server_tick,players,pre_probe_ns,point2_ns,scan1_ns,scan2_ns,total_ns,probe_alloc_B\n");
        change=Files.newBufferedWriter(OUT.resolve("turnover.csv"));
        change.write("round,anchors,cycle,stage,tick,pre_probe_ns,total_ns,unloaded_mask,loaded_mask,interval_ns,since_click_ns\n");
        for(int y=220;y<=223;y++)for(int x=-32;x<0;x++)for(int z=-32;z<0;z++)sites.add(new BlockPos(x,y,z));
        Collections.shuffle(sites,new Random(246810L));
        verify(alloc.isThreadAllocatedMemorySupported() && alloc.isThreadAllocatedMemoryEnabled(),"Allocation monitoring unavailable");
    }
    private int target(){return LEVELS[run%2==0?level:LEVELS.length-1-level];}
    private int bit(WorldChunk c){
        int x=c.getPos().x+2,z=c.getPos().z+2;
        return x<0||z<0||x>1||z>1 ? 0 : 1<<(2*x+z);
    }
    void onChunk(WorldChunk c,boolean load){
        int bit=bit(c);if(!reload||bit==0)return;
        if(load){
            loads|=bit;
            spawnEvents++;
            if(target()==4096 || target()==0)
                log("chunk LOAD {} marker count={} stage={}",c.getPos(),c.getBlockEntities().values().stream().filter(RelayEntity.class::isInstance).count(),step);
        }else unloads|=bit;
    }
    private void advance(int phase){step=phase;ticks=0;}
    private void reset(ServerWorld w,ServerPlayerEntity host){
        for(int dx=-1;dx<=4;dx++)for(int dz=-2;dz<=1;dz++){
            var p=CENTER.add(dx,0,dz);
            w.setBlockState(p.down(),Blocks.DEEPSLATE_TILES.getDefaultState());
            w.setBlockState(p,Blocks.AIR.getDefaultState());w.setBlockState(p.up(),Blocks.AIR.getDefaultState());
        }
        PairCase.place(host,w,CENTER,25);PairCase.place(guest.player,w,CENTER.east(3),25);
        guest.drain();
    }
    private void setSize(ServerWorld w,int amount){
        int budget=128;
        while(placed!=amount && budget-->0){
            boolean add=amount>placed;
            int i=add?placed++:--placed;
            var state=add?(((i&1)==0?Content.DEEP_RELAY:Content.RELAY).getDefaultState()
                    .with(RelayBlock.FACING,DIRS[(i/2)%4])):Blocks.DEEPSLATE.getDefaultState();
            w.setBlockState(sites.get(i),state,Block.NOTIFY_LISTENERS|Block.FORCE_STATE);
        }
    }

    private int countMarkers(ServerWorld w){
        int markers=0;
        for(int x=-2;x<=-1;x++)for(int z=-2;z<=-1;z++){
            var chunk=w.getChunkManager().getWorldChunk(x,z);
            if(chunk==null)return -1;
            for(var block:chunk.getBlockEntities().values())if(block instanceof RelayEntity)markers++;
        }
        return markers;
    }
    /** Retired blocks must not affect the natural field, even after eviction. */
    private void validate(ServerWorld w){
        verify(countMarkers(w)==placed,"Reloaded "+countMarkers(w)+" markers, expected "+placed);
        for(int i=0;i<placed;i++){
            var pos=sites.get(i);
            verify(w.getBlockState(pos).isOf((i&1)==0?Content.DEEP_RELAY:Content.RELAY)
                    && w.getBlockEntity(pos) instanceof RelayEntity,"Wrong historical block "+pos);
        }
        var direct=new FieldModel(dev.deepwell.ruins.Surveyor.seed(w),Expeditions.config().stratumStrength);
        var actual=new Survey(w,CENTER,Survey.RANGE);
        int n=0;
        for(int z=-12;z<=12;z+=2)for(int x=-12;x<=12;x+=2){
            var p=CENTER.add(x,0,z);
            compare(new FieldModel.Reading(direct.natural(p.getX(),p.getY(),p.getZ()),0,0),actual.read(p));n++;
        }
        for(int y:new int[]{0,6,12}){
            var p=CENTER.up(y);
            compare(new FieldModel.Reading(direct.natural(p.getX(),p.getY(),p.getZ()),0,0),actual.read(p));
            compare(actual.read(p),new Survey(w,p,0).read(p));n++;
        }
        log("layout verified, round={} count={} grid={} center={}",run+1,placed,n,actual.read(CENTER));
    }
    private static void compare(FieldModel.Reading a,FieldModel.Reading b){
        verify(Math.abs(a.natural()-b.natural())<1.e-8&&Math.abs(a.imported()-b.imported())<1.e-8
                &&Math.abs(a.exported()-b.exported())<1.e-8,"Wrong local reading "+a+" vs "+b);
    }
    private void measure(MinecraftServer s,ServerWorld w,ServerPlayerEntity host,int j,long start,boolean record)throws Exception {
        var b=guest.player;
        int players=w.getPlayers().size();
        verify(players==2&&host.getBlockPos().equals(CENTER)&&b.getBlockPos().equals(CENTER.east(3)),"Players shifted during measurement");
        String kind;
        long pt=0,first=0,second=0;
        long mem=alloc.getThreadAllocatedBytes(threadId);
        long pre=System.nanoTime();
        if(j%8==0){
            boolean dual=j%16==8;
            kind=dual?"pair":"solo";
            long t=System.nanoTime();
            Content.METER.use(w,host,Hand.OFF_HAND);
            long t2=System.nanoTime();
            first=t2-t;
            if(dual){
                Content.METER.use(w,b,Hand.OFF_HAND);
                second=System.nanoTime()-t2;
            }
        }else if(j%4==2){
            kind="two_points";
            long t=System.nanoTime();
            var a0=host.getBlockPos();var b0=b.getBlockPos();
            sink+=new Survey(w,a0,0).read(a0).strength()+new Survey(w,b0,0).read(b0).strength();
            pt=System.nanoTime()-t;
        }else kind="passive";
        long end=System.nanoTime(),allocated=alloc.getThreadAllocatedBytes(threadId)-mem;
        if(record){
            table.write((run+1)+","+placed+","+j+","+kind+","+s.getTicks()+","+players+","+(pre-start)+","+pt+","+first+","+second+","+(end-start)+","+allocated+"\n");
            observed++;
        }
    }
    private void recordChange(String action,int tick,long begin,long pre)throws Exception{
        long total=System.nanoTime()-begin;
        long gap=previousStart==0?0:begin-previousStart;
        change.write((run+1)+","+placed+","+(cycles+1)+","+action+","+tick+","+(pre-begin)+","+total+","+unloads+","+loads+","+gap+","+(started==0?0:begin+total-started)+"\n");
        previousStart=begin;
    }
    private void nextLevel(){
        if(++level==LEVELS.length){run++;level=0;}
        cycles=0;
        advance(run==REPETITIONS?8:1);
    }

    boolean step(MinecraftServer s,ServerPlayerEntity host,long start)throws Exception{
        ServerWorld w=s.getWorld(Deepwell.ABYSS);
        var other=guest.player;
        if(++ticks>1250)throw new IllegalStateException("Bench timeout stage "+step+" unload="+unloads+" load="+loads);
        switch(step){
            case 0 -> {
                verify(guest.receivesMap() && ServerPlayNetworking.canSend(host,Deepwell.SCAN),"Both clients must actually receive scans");
                verify(host.isHolding(Content.METER) && other.isHolding(Content.METER),"Missing meter");
                reset(w,host);
                if(COLD)log("cold-load check, two registered players, no repeated steady benchmark");
                else log("timing start, two registered players, 4 chunks, {} warm ticks, {} measured ticks per level",WARM,WINDOW);
                advance(1);
            }
            case 1 -> {
                if(ticks<=5)return false;
                if(placed!=target()){setSize(w,target());return false;}
                if(ticks<37||countMarkers(w)!=placed)return false;
                validate(w);advance(COLD?3:2);
            }
            case 2 -> {
                if(ticks<=WARM){measure(s,w,host,ticks-1,start,false);return false;}
                int j=ticks-1-WARM;
                measure(s,w,host,j,start,true);
                if(j+1==WINDOW){
                    table.flush();
                    log("timing complete round={} anchors={} tickRows={} readingChecksum={}",run+1,placed,observed,sink);
                    if(placed==4096 || placed==0)advance(3);else nextLevel();
                }
            }
            case 3 -> {
                // Both leave the dimension. Resident chunks are allowed to
                // expire via ordinary player tickets, with no force-load calls.
                if(ticks==1){
                    started=previousStart=0;
                    reload=true;unloads=loads=spawnEvents=0;
                    PairCase.place(host,w,gate.up().south(2),35);
                    PairCase.place(other,w,gate.up(),88);
                    guest.use(gate);
                    verify(other.getWorld()==s.getOverworld(),"Benchmark guest stuck");
                    PairCase.place(other,s.getOverworld(),bed.up().north(2),35);
                }
                if(ticks==26){driver.use(gate);advance(4);}
            }
            case 4 -> {
                long pre=System.nanoTime();
                if(host.getWorld()!=s.getOverworld())return false;
                recordChange("evict",ticks,start,pre);
                if(unloads!=15||countMarkers(w)!=-1||ticks<26)return false;
                if(COLD && w.getChunkManager().getWorldChunk(gate.getX()>>4,gate.getZ()>>4)!=null)return false;
                var empty=new Survey(w,CENTER,Survey.RANGE).read(CENTER);
                verify(empty.exported()==0&&empty.imported()==0,"Stale unloaded field");
                verify(loads==0 && countMarkers(w)==-1,"Survey loaded a retired chunk");
                log("all four chunks naturally evicted after {} ticks, no stale or forced field",ticks);
                advance(5);
            }
            case 5 -> {
                // Measure re-entry separately from steady-state scans.
                long pre=System.nanoTime();
                started=pre;
                guest.use(bed);
                boolean pending=other.getWorld()!=w;
                if(!pending)PairCase.place(other,w,gate.up().south(3),0);
                recordChange("guest_entry",ticks,start,pre);
                if(COLD)verify(pending,"Cold destination forced synchronous load");
                arrivalTicks=0;
                advance(pending?9:6);
            }
            case 9 -> {
                long pre=System.nanoTime();
                verify(ticks<=205,"Pending entry timed out");
                if(other.getWorld()!=w) {
                    verify(ReturnLedger.get(w).arrival(Guest.ID)==null,"Premature reservation");
                    recordChange("waiting",ticks,start,pre);
                    return false;
                }
                verify(gate.up().equals(other.getBlockPos()) && gate.equals(ReturnLedger.get(w).arrival(Guest.ID)),"Wrong cold arrival");
                arrivalTicks=ticks;
                PairCase.place(other,w,gate.up().south(3),0);
                recordChange("arrival",ticks,start,pre);
                log("verified cold arrival count={} cycle={} waitTicks={} elapsedMs={}",placed,cycles+1,ticks,(System.nanoTime()-started)/1.e6);
                advance(6);
            }
            case 6 -> {
                long pre=System.nanoTime();
                if(ticks==12)driver.use(bed);
                recordChange("reloading",ticks,start,pre);
                if(loads!=15 || host.getWorld()!=w || countMarkers(w)!=placed || ticks<24)return false;
                verify(spawnEvents>=4 && gate.equals(ReturnLedger.get(w).arrival(host.getUuid())),"Missing load events or host ledger");
                if(COLD)verify(arrivalTicks>0,"Missing gate wait");
                log("reloaded four chunks, count={} cycle={} observedTicks={} elapsedMs={} mask={}",placed,cycles+1,ticks,(System.nanoTime()-started)/1.e6,loads);
                validate(w);
                reset(w,host);
                reload=false;
                change.flush();
                advance(7);
            }
            case 7 -> {
                if(ticks<28)return false;
                if(++cycles<(COLD?4:2))advance(3);else nextLevel();
            }
            case 8 -> {
                verify(observed==(COLD?0:WINDOW*LEVELS.length*REPETITIONS),"Lost tick samples");
                verify(COLD || (Double.isFinite(sink)&&sink>0),"Empty probe");
                table.close();change.close();
                log("bench PASS, {} measured steady ticks; chunk throughput recorded separately",observed);
                return true;
            }
            default -> throw new IllegalStateException("Invalid benchmark stage");
        }
        return false;
    }
}
