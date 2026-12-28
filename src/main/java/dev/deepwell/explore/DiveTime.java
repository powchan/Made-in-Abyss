package dev.deepwell.explore;

import dev.deepwell.world.Stratum;
import java.util.Arrays;

/** Counts online survival time only. A subjective scale for field notes,
 * never a change to server ticks, day length, combat, crops or mail. */
public final class DiveTime {
    private static final int[] FELT={100,97,88,76,58,36,24};
    private static final long LIMIT=1_000_000_000_000L;
    private final long[] ticks=new long[7];
    private int relics,animals;
    private boolean finished;

    public DiveTime(int relics,int animals){this.relics=relics;this.animals=animals;}

    public void step(Stratum layer){
        int i=layer.ordinal();
        if(!finished&&ticks[i]<LIMIT)ticks[i]++;
    }
    public boolean finished(){return finished;}
    public int finds(int count){return finished?relics:Math.max(0,count-relics);}
    public int observations(int count){return finished?animals:Math.max(0,count-animals);}
    public void close(int known,int seen){
        if(finished)return;
        relics=finds(known);
        animals=observations(seen);
        finished=true;
    }
    public Stratum deepest(){
        for(int i=6;i>0;i--)if(ticks[i]>0)return Stratum.values()[i];
        return Stratum.RIM;
    }
    public long surface(){
        long sum=0;
        for(long t:ticks)sum+=t;
        return sum;
    }
    public long subjective(){
        long sum=0;
        for(int i=0;i<ticks.length;i++)sum+=FELT[i]*ticks[i];
        return sum/100;
    }
    public long[] save(){
        long[] data=Arrays.copyOf(ticks,10);
        data[7]=relics;data[8]=animals;data[9]=finished?1:0;
        return data;
    }
    public static DiveTime read(long[] data){
        if(data.length!=10||data[7]<0||data[7]>32||data[8]<0||data[8]>1024||
                (data[9]!=0&&data[9]!=1))return null;
        var trip=new DiveTime((int)data[7],(int)data[8]);
        for(int i=0;i<7;i++){
            if(data[i]<0||data[i]>LIMIT)return null;
            trip.ticks[i]=data[i];
        }
        trip.finished=data[9]==1;
        return trip;
    }
}
