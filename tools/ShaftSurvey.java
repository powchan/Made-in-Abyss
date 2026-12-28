import dev.deepwell.world.Landform;

/**
 * Independent of the compass lookup: find open vertical lines in a square
 * of raw terrain. Does not instantiate decorations, structures or players.
 * Use the same file against both the old and new generators.
 */
public final class ShaftSurvey {
    private static final int LIMIT=608, STEP=8, WIDTH=2*LIMIT/STEP+1;
    private static final int SEARCH=12, LOCAL=2*SEARCH+1;
    private static final int TOP=287, BASE=-360;
    private static final int CLEAR=Integer.MIN_VALUE;

    private static int firstSolid(Landform land,int x,int z) {
        var column=land.column(x,z);
        for(int y=TOP;y>=BASE;y--) if(column.rock(y)||column.wet(y))return y;
        return CLEAR;
    }

    // A narrow stone span can split a single opening. Connect samples up to
    // two grid steps apart in each direction, without using any known well centres.
    private static int connected(boolean[] samples,int[] queue) {
        int count=0;
        for(int k=0;k<samples.length;k++){
            if(!samples[k])continue;
            int used=1;
            queue[0]=k;
            samples[k]=false;
            count++;
            for(int i=0;i<used;i++){
                int x=queue[i]%WIDTH, z=queue[i]/WIDTH;
                for(int r=Math.max(0,z-2);r<=Math.min(WIDTH-1,z+2);r++){
                    for(int c=Math.max(0,x-2);c<=Math.min(WIDTH-1,x+2);c++){
                        int at=r*WIDTH+c;
                        if(samples[at]) {
                            queue[used++]=at;
                            samples[at]=false;
                        }
                    }
                }
            }
        }
        return count;
    }

    public static void main(String[] args) {
        int n=0,near=0,far=0,lo=Integer.MAX_VALUE,hi=0,obstructed=0,other=0;
        int minY=Integer.MAX_VALUE,maxY=Integer.MIN_VALUE,maxRadius=0,noSquare=0;
        boolean[] sample=new boolean[WIDTH*WIDTH],local=new boolean[LOCAL*LOCAL];
        int[] queue=new int[sample.length];
        for(int seed=-128;seed<128;seed++){
            var land=new Landform(seed);
            int k=0;
            for(int z=-LIMIT;z<=LIMIT;z+=STEP)for(int x=-LIMIT;x<=LIMIT;x+=STEP) {
                sample[k]=firstSolid(land,x,z)==CLEAR;
                if(sample[k++]){
                    if(x*x+z*z>80*80)far++;
                    else near++;
                }
            }
            n+=k;
            int groups=connected(sample,queue);
            lo=Math.min(groups,lo);
            hi=Math.max(groups,hi);

            // Separately check the line pointed to by a star compass. Report
            // any blocked line and how far away a 2 by 2 alternative starts.
            var axis=land.axis(0,0);
            int solid=firstSolid(land,axis.x(),axis.z());
            if(solid!=CLEAR) {
                obstructed++;
                minY=Math.min(minY,solid);
                maxY=Math.max(maxY,solid);
                if(solid<51||solid>61)other++;
            }
            k=0;
            for(int z=-SEARCH;z<=SEARCH;z++)for(int x=-SEARCH;x<=SEARCH;x++)
                local[k++]=firstSolid(land,x+axis.x(),z+axis.z())==CLEAR;
            int radius=Integer.MAX_VALUE;
            for(int z=0;z<LOCAL-1;z++)for(int x=0;x<LOCAL-1;x++){
                int i=z*LOCAL+x;
                if(!local[i]||!local[i+1]||!local[i+LOCAL]||!local[i+LOCAL+1])continue;
                int dx=Math.max(Math.abs(x-SEARCH),Math.abs(x+1-SEARCH));
                int dz=Math.max(Math.abs(z-SEARCH),Math.abs(z+1-SEARCH));
                radius=Math.min(radius,Math.max(dx,dz));
            }
            if(radius==Integer.MAX_VALUE)noSquare++;
            else maxRadius=Math.max(maxRadius,radius);
        }
        System.out.printf("{\"seeds\":256,\"gridLimit\":%d,\"stride\":%d,\"top\":%d,\"through\":%d,"
                +"\"probedColumns\":%d,\"clearWithin80\":%d,\"clearBeyond80\":%d,"
                +"\"minGroups\":%d,\"maxGroups\":%d,\"blockedAxis\":%d,\"firstYMin\":%d,"
                +"\"firstYMax\":%d,\"otherY\":%d,\"maxSquareRadius\":%d,\"noSquare\":%d}%n",
                LIMIT,STEP,TOP,BASE,n,near,far,lo,hi,obstructed,obstructed==0?0:minY,
                obstructed==0?0:maxY,other,maxRadius,noSquare);
    }
}
