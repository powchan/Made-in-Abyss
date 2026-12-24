    // The two trials take place in different server processes. No world is reused outside this test.
    private static final BlockPos CENTER=new BlockPos(80,275,80);
    private static final int SAMPLES=160;
    private static final long[][] TICKS=new long[2][SAMPLES];
    private static final long[] WORK=new long[SAMPLES];
    private static ServerWorld measured;
    private static int counter,cycle;
    private static long start;
    private static volatile double checksum;

    private static void setupLoad(ServerWorld w,int run) {
        var expected=new java.util.ArrayList<dev.deepwell.field.FieldModel.Relay>();
        for (int cx=4;cx<=5;cx++) for(int cz=4;cz<=5;cz++) {
            w.setChunkForced(cx,cz,true);
            w.getChunk(cx,cz);
        }
        Direction[] directions={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
        var bearings=dev.deepwell.field.FieldModel.Bearing.values();
        for (int y=270;y<=273;y++) for (int x=64;x<96;x++) for(int z=64;z<96;z++) {
            int facing=(x+y+z*3)&3;
            boolean tall=((x+y)&1)==1;
            var pos=new BlockPos(x,y,z);
            var state=(tall?Content.DEEP_RELAY:Content.RELAY).getDefaultState().with(RelayBlock.FACING,directions[facing]);
            if (run==1) w.setBlockState(pos,state,net.minecraft.block.Block.NOTIFY_LISTENERS);
            check(w.getBlockState(pos)==state && w.getBlockEntity(pos) instanceof RelayEntity,"Missing relay "+pos);
            expected.add(new dev.deepwell.field.FieldModel.Relay(x,y,z,bearings[facing],tall));
        }
        long t=System.nanoTime();
        var survey=new Survey(w,CENTER,Survey.RANGE);
        long cold=System.nanoTime()-t;
        var ref=new dev.deepwell.field.FieldModel(w.getSeed(),dev.deepwell.field.Expeditions.config().stratumStrength);
        double sum=0;
        for(int z=-12;z<=12;z+=2)for(int x=-12;x<=12;x+=2) {
            var p=CENTER.add(x,0,z);
            var direct=ref.sample(p.getX(),p.getY(),p.getZ(),expected);
            var sample=survey.read(p);
            check(Math.abs(sample.strength()-direct.strength())<1e-9,"Grid after chunk reload "+p);
            sum+=sample.strength();
        }
        Deepwell.LOG.info("MATRIX dense round={} relays={} firstScanNs={} referenceSum={}",run,expected.size(),cold,sum);
        cycle=run;
        measured=w;
    }

    private static void beginTick() { if (measured!=null) start=System.nanoTime(); }

    private static void endTick() {
        if (measured==null || start==0) return;
        try {
            // Ignore startup. Alternate active and control windows to reduce drift.
            int n=counter++;
            if (n<80) { if(n>=20) query(n); return; }
            n-=80;
            int block=n/40,which=block&1,slot=(block/2)*40+n%40;
            if (which!=0) {
                long t=System.nanoTime();
                query(slot);
                WORK[slot]=System.nanoTime()-t;
            }
            TICKS[which][slot]=System.nanoTime()-start;
            if(n+1==2*SAMPLES) {
                java.util.Arrays.sort(WORK);
                for (var timings:TICKS)java.util.Arrays.sort(timings);
                Deepwell.LOG.info("MATRIX tick round={} n={} idle50ns={} idle95ns={} active50ns={} active95ns={} query50ns={} query95ns={} queryMaxNs={}",
                        cycle,SAMPLES,TICKS[0][SAMPLES/2],TICKS[0][SAMPLES*95/100],
                        TICKS[1][SAMPLES/2],TICKS[1][SAMPLES*95/100],WORK[SAMPLES/2],WORK[SAMPLES*95/100],WORK[SAMPLES-1]);
                Deepwell.LOG.info("MATRIX PASS round={} dense-checksum={}",cycle,checksum);
                measured=null;
            }
        } catch(Throwable problem) {
            measured=null;
            Deepwell.LOG.error("MATRIX FAIL",problem);
        }
    }

    private static void query(int n) {
        double sum=0;
        for(int i=0;i<8;i++) {
            var p=CENTER.add((n+i*5)%17-8,(n+i*3)%7-3,(n+i*7)%13-6);
            sum+=new Survey(measured,p,0).read(p).strength();
            if (i==0 && n%10==0) {
                var plane=new Survey(measured,p,12);
                for(int x=-12;x<=12;x+=2)for(int z=-12;z<=12;z+=2)sum+=plane.read(p.add(x,0,z)).strength();
                sum+=plane.read(p.up(6)).strength()+plane.read(p.up(12)).strength();
            }
        }
        checksum+=sum;
    }
