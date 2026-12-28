package dev.deepwell.world;

import dev.deepwell.depth.*;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.CavePlant;
import dev.deepwell.ruins.Mechanism;
import net.minecraft.block.*;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.*;
import static net.minecraft.block.Blocks.*;
import static java.lang.Math.*;

/** Surface shrines, ring chambers and workshops. World-aligned integer local coordinates
 * are clipped before filling a volume. The generator never requests a second chunk.
 * u = across, h = vertical, v = inwards, away from the central shaft.
 */
public final class Monuments {
    private final Hall plan;
    private final Band b;
    private final int left,right,front,back;
    private final ChunkSection[] sections;
    private final BlockState tile,brick,trim,planks,log,pillar,ash,glyph,light,window,air=AIR.getDefaultState(),water=WATER.getDefaultState();
    private Monuments(Chunk chunk,Hall p,int u1,int u2,int v1,int v2) {
        sections=chunk.getSectionArray();plan=p;b=Band.of(p.layer());
        left=u1;right=u2;front=v1;back=v2;
        tile=b.state("tiles");brick=b.state("bricks");trim=b.state("mosaic");planks=b.state("planks");log=b.state("log");
        pillar=b.state("pillar");ash=b.state("ashlar");glyph=b.state("glyph");light=b.state("lamp");window=b.state("glass");
    }
    /** Recreate isolated old structures solely for compatibility tests. */
    public static void generate(Chunk chunk,Landform land,long seed) {
        int x=chunk.getPos().getStartX(),z=chunk.getPos().getStartZ();
        if(Math.abs(x+7-land.centreX(2))>100||Math.abs(z+7-land.centreZ(0))>100)return;
        for(Stratum layer:Stratum.values()) {
                Hall p=Hall.forCell(seed,land,2,0,layer);
                int a=p.u(x,z),c=p.u(x+15,z+15),d=p.v(x,z),e=p.v(x+15,z+15);
                int u1=min(a,c),u2=max(a,c),v1=min(d,e),v2=max(d,e);
                if(u1>22||u2<-22)continue;
                if(v1<=50&&v2>=-8)new Monuments(chunk,p,u1,u2,v1,v2).build();
                else if(v1<=-71&&v2>=-87&&u1<=8&&u2>=-8)new Monuments(chunk,p,u1,u2,v1,v2).camp();
            }
    }
    private void raw(int u,int h,int v,BlockState state){
        int y=plan.y()+h;
        sections[(y-Stratum.MIN_Y)>>4].setBlockState(plan.x(u,v)&15,y&15,plan.z(u,v)&15,state,false);
    }
    private void set(int u,int h,int v,BlockState state){
        if(u>=left&&u<=right&&v>=front&&v<=back)raw(u,h,v,state);
    }
    private void fill(int x,int y,int z,int X,int Y,int Z,BlockState state) {
        int hi=min(X,right),far=min(Z,back);
        for(int u=max(x,left);u<=hi;u++)for(int v=max(z,front);v<=far;v++)
            for(int h=y;h<=Y;h++)raw(u,h,v,state);
    }
    private void deck(int u,int h,int v,int r,int d,BlockState state) {
        fill(u-r,h-1,v-d,u+r,h-1,v+d,brick);
        fill(u-r,h,v-d,u+r,h,v+d,state);
    }
    private void post(int u,int base,int v,int size,BlockState state) {
        fill(u,base,v,u,base+size,v,state);
        set(u,base,v,glyph);set(u,base+size-1,v,light);set(u,base+size,v,trim);
    }
    private void arch(int x,int y,int z,int width,int height,BlockState state) {
        post(x-width,y,z,height,state);post(x+width,y,z,height,state);
        for(int i=0;i<3;i++){
            fill(x-width-1+i,y+height+i,z,x+width+1-i,y+height+i,z,state);
            if(i==0)fill(x-width+2,y+height,z,x+width-2,y+height,z,air);
        }
        set(x,y+height+1,z,glyph);set(x,y+height,z,light);
    }
    private void disc(int x,int y,int z,int radius,BlockState inner,BlockState edge) {
        for(int u=max(left,x-radius);u<=min(right,x+radius);u++)for(int v=max(front,z-radius);v<=min(back,z+radius);v++) {
            int rr=(u-x)*(u-x)+(v-z)*(v-z);
            if(rr<=radius*radius+radius/2)raw(u,y,v,rr>=(radius-1)*(radius-1)?edge:inner);
        }
    }
    private void ring(int x,int y,int z,int radius,BlockState material) {
        for(int u=max(left,x-radius);u<=min(right,x+radius);u++)for(int v=max(front,z-radius);v<=min(back,z+radius);v++)
            if(abs((u-x)*(u-x)+(v-z)*(v-z)-radius*radius)<=radius)raw(u,y,v,material);
    }
    private void walkway(int x1,int h1,int v1,int x2,int h2,int v2,int w,BlockState surface) {
        int n=max(abs(x1-x2),abs(v1-v2));
        for(int i=0;i<=n;i++) {
            double q=n==0?0:(double)i/n;
            int u=(int)round(x1+(x2-x1)*q),v=(int)round(v1+(v2-v1)*q),h=(int)round(h1+(h2-h1)*q);
            fill(u-w,h-1,v-w,u+w,h-1,v+w,brick);
            fill(u-w,h,v-w,u+w,h,v+w,surface);
        }
    }
    private void column(int x,int h,int z,int width,BlockState material) {
        fill(x-width,h-9,z-width,x+width,h-1,z+width,material);
    }
    private void build() {
        // Individual halls have their own elevations and floor plans. Corners are left in rock.
        for(int u=max(left,-22);u<=min(right,22);u++)for(int v=max(front,-8);v<=min(back,50);v++) {
            int margin=v<0?5:v<6?8+v*2:v>31?max(6,20-(v-31)/2):22;
            if(abs(u)>margin)continue;
            int floor=switch(plan.layer()) {
                case RIM -> v>16&&v<30?-5:0;
                case FOREST,FAULT,VORTEX -> -12;
                case SEA -> -9;
                case CITY -> -2;
                case GOBLETS -> -4;
            };
            int ceiling=switch(plan.layer()) {
                case RIM -> 11;
                case FOREST -> 18;
                case FAULT,VORTEX -> 17;
                case SEA -> 10;
                case GOBLETS,CITY -> 13;
            };
            ceiling-=max(0,(abs(u)-12)/3);
            for(int h=floor;h<=ceiling;h++)raw(u,h,v,air);
        }
        fringe();
        switch(plan.layer()){
            case RIM -> crypt();
            case FOREST -> canopy();
            case FAULT -> towers();
            case GOBLETS -> aqueduct();
            case SEA -> diving();
            case CITY -> market();
            case VORTEX -> orrery();
        }
        // Main entry, vault and dais have clear headroom even when a seed puts a ridge here.
        walkway(0,0,-8,0,0,5,1,trim);
        arch(0,0,1,3,5,plan.layer()==Stratum.FOREST?log:pillar);
        deck(0,0,2,2,1,tile);
        set(0,1,2,b.state("guide"));
        if(plan.layer()==Stratum.FAULT)set(0,0,5,b.state("jet"));
        for(int i=0;i<3;i++) {
            int u=plan.stopU(i),h=plan.stopH(i),v=plan.stopV(i);
            deck(u,h,v,2,2,trim);
            if(plan.layer()!=Stratum.SEA)fill(u-1,h+1,v-1,u+1,h+3,v+1,air);
            set(u,h+1,v,b.state("rune").with(Mechanism.MARK,i));
            set(u,h,v,light);
            set(u+1,h+1,v+1,b.state("cache"));
            if(plan.layer()!=Stratum.SEA)set(u-1,h,v-2,b.state("trap"));
            if(plan.layer()==Stratum.GOBLETS) {
                set(u-2,h+1,v,b.state("herb").with(Garden.RIPE,true));
                set(u+2,h+1,v,Catalog.BULB.getDefaultState().with(CavePlant.RIPE,true));
            }
        }
        apse();
    }
    private void apse(){
        for(int u=max(left,-10);u<=min(right,10);u++)for(int v=max(front,31);v<=min(back,50);v++){
            int r=u*u+(v-41)*(v-41);
            if(r>106)continue;
            for(int h=1;h<=9;h++)raw(u,h,v,air);
            raw(u,0,v,r>=81||abs(r-36)<5?trim:tile);
            raw(u,-1,v,brick);
            if((u==0||v==41)&&r>5&&r<81)raw(u,0,v,r%4==0?light:glyph);
            if(r>78&&r<=95&&v>33&&((abs(u)+v)%3==0))post(u,1,v,5+((u+v)&1),pillar);
        }
        deck(0,0,32,3,2,trim);
        arch(0,0,32,3,6,pillar);
        for(int u:new int[]{-7,7})for(int v:new int[]{35,47})post(u,0,v,7,pillar);
        for(int y=0;y<3;y++)ring(0,9+y,41,9-y,y==1?trim:brick);
        set(0,1,34,b.state("vault"));
        set(0,1,41,b.state("lamp"));
        for(int i=-2;i<=2;i++)set(i,0,41,i==0?light:trim);
        arena();
    }
    private void arena(){
        for(int d:new int[]{-1,1}){
            for(int side:new int[]{-1,1}){
                int x=side*5,z=41+d*4;
                switch(plan.layer()){
                    case RIM -> {
                        // Low hurdles to jump when the chimes sound.
                        fill(x-1,1,z,x+1,1,z,Catalog.PRAYER.getDefaultState());
                        set(x,2,z,Catalog.FLOWER.getDefaultState().with(CavePlant.RIPE,true));
                        set(x,0,z-d,b.state("jet"));
                    }
                    case FOREST -> {
                        post(x,0,z,8,log);
                        fill(x-1,6,z-1,x+1,7,z+1,b.state("leaves").with(LeavesBlock.PERSISTENT,true));
                        fill(x-side,3,z,x-side,5,z,Catalog.ROPE.getDefaultState());
                        set(x+side,0,z,b.state("thorn"));
                    }
                    case FAULT -> {
                        // Fans, two guard rails, two exposed flanks.
                        set(x,0,z,b.state("jet"));set(x+side,0,z,b.state("jet"));
                        fill(x,1,41+d*6,x+1,1,41+d*6,brick);
                        post(x,1,41+d*6,4,log);
                    }
                    case GOBLETS -> {
                        disc(x,0,z,2,MOSS_BLOCK.getDefaultState(),trim);
                        set(x,0,z,b.state(d>0?"jet":"thorn"));
                        for(int a:new int[]{-1,1}){
                            set(x+a,1,z+d,Catalog.BULB.getDefaultState().with(CavePlant.RIPE,true));
                            set(x+a,0,z-d,b.state("thorn"));
                        }
                    }
                    case SEA -> {
                        fill(x-1,0,z-1,x+1,0,z+1,PACKED_ICE.getDefaultState());
                        post(x,1,z,5,window);
                        set(x+side,0,z,b.state("jet"));
                    }
                    case CITY -> {
                        fill(x-side,1,z,x-side,4,z,ash);
                        post(x,0,z,7,pillar);
                        fill(x-1,5,z,x+1,5,z,trim);
                        set(x-side,3,z,b.state("metal"));
                        set(x,0,z-d,b.state("thorn"));
                    }
                    case VORTEX -> {
                        set(x,0,z,b.state(side==d?"jet":"thorn"));
                        for(int y=0;y<5;y++)set(x,y+4,z+y*d/2,y==2?light:trim);
                    }
                }
            }
            if(plan.layer()==Stratum.FAULT)fill(-3,1,41+d*8,3,1,41+d*8,brick);
            if(plan.layer()==Stratum.SEA)fill(d*7,0,38,d*7,0,44,BLUE_ICE.getDefaultState());
        }
        if(plan.layer()==Stratum.VORTEX){
            for(int y:new int[]{0,6,8})ring(0,y,41,y==0?7:10-y,y==0?glyph:light);
        }
    }
    /** Alternate eroded ribs and endemic plants on the edges of the excavated halls. */
    private void fringe() {
        for(int side:new int[]{-1,1})for(int z=max(front,6);z<=min(back,31);z++){
            int bits=(int)Noise.hash(plan.key(),side,z/3,53);
            int height=(bits&3)+1+((z+(bits>>>9))&1);
            for(int k=0;k<2;k++) {
                int x=(22-k)*side;
                if(x<left||x>right)continue;
                int h=height-2*k;
                switch(plan.layer()){
                    case RIM -> {
                        fill(x,-2,z,x,h,z,b.state("crag"));set(x,h,z,MOSS_BLOCK.getDefaultState());
                        if((bits&4)>0)set(x,h+1,z,z%2==1?b.state("berry").with(Garden.RIPE,true):Catalog.FLOWER.getDefaultState().with(CavePlant.RIPE,true));
                    }
                    case FOREST -> {
                        if((z+3)%7==0)fill(x,-8,z,x,15,z,log);
                        else{
                            fill(x,10-h,z,x,15,z,b.state("leaves").with(LeavesBlock.PERSISTENT,true));
                            if((bits&4)>0){set(x,9-h,z,log);fill(x,2-h,z,x,8-h,z,Catalog.ROPE.getDefaultState());}
                        }
                    }
                    case FAULT -> {
                        fill(x,-12,z,x,h*2-3,z,(bits&8)==0?b.state("crag"):b.state("rubble"));
                        if(z%5==2)set(x,h*2-2,z,b.state("ore"));
                        if((bits&4)>0)fill(x,14-h,z,x,16,z,DRIPSTONE_BLOCK.getDefaultState());
                    }
                    case GOBLETS -> {
                        fill(x,-4,z,x,h,z,PINK_TERRACOTTA.getDefaultState());
                        if(z%4==1)set(x,h+1,z,Catalog.BULB.getDefaultState().with(CavePlant.RIPE,true));
                        else if(z%3==2)set(x,h+1,z,b.state("cap").with(Garden.RIPE,true));
                    }
                    case SEA -> {
                        if(k==0){fill(x,-9,z,x,h,z,PACKED_ICE.getDefaultState());set(x,h,z,Catalog.SALT_ROCK.getDefaultState());}
                        if((bits&4)>0)fill(x,9-h,z,x,11,z,PACKED_ICE.getDefaultState());
                    }
                    case CITY -> {
                        if(k==0){
                            fill(x,-2,z,x,9,z,z%5==2?pillar:brick);
                            if(z%5==0){set(x,3,z,glyph);set(x,6,z,light);}
                        }
                    }
                    case VORTEX -> {
                        if(z%4<2){
                            fill(x,-12,z,x,h,z,BLACKSTONE.getDefaultState());
                            fill(x,14-h,z,x,16,z,CRYING_OBSIDIAN.getDefaultState());
                            set(x,13-h,z,b.state("lamp"));
                        }
                    }
                }
            }
        }
    }

    private void crypt() {
        // A partially collapsed cemetery above a recessed crypt.
        deck(0,0,10,20,7,b.state("rubble"));
        deck(0,-4,24,13,7,tile);
        walkway(0,0,4,0,0,17,2,trim);
        walkway(-15,0,13,15,0,13,1,tile);
        walkway(0,0,17,0,-4,22,1,ash);
        walkway(0,-4,24,0,0,30,1,ash);
        for(int u:new int[]{-18,-14,-10,-6,6,10,14,18})for(int v:new int[]{8,16}) {
            boolean old=(Noise.hash(plan.key(),u,0,v)&3)==0;
            fill(u-1,0,v-1,u+1,0,v+1,MOSS_BLOCK.getDefaultState());
            post(u,0,v,old?2:4,Catalog.PRAYER.getDefaultState());
            set(u+1,1,v,Catalog.FLOWER.getDefaultState().with(CavePlant.RIPE,true));
        }
        for(int u:new int[]{-14,14}){
            arch(u,0,10,3,5,pillar);
            fill(u-4,7,10,u+4,7,16,ash);
            fill(u-3,8,11,u+3,8,15,trim);
            set(u,9,13,light);
        }
        for(int z:new int[]{19,23,27})arch(0,-4,z,5,6,brick);
        for(int u:new int[]{-9,9}){
            fill(u-2,-4,18,u+2,0,29,brick);
            for(int z=19;z<=28;z+=3){
                set(u,-1,z,light);set(u,0,z,glyph);set(u,1,z,b.state("thorn"));
            }
        }
    }
    private void canopy() {
        // Small hanging towers. Each timber bridge is a path, but dropping to the low nest is quicker.
        fill(-20,15,6,20,16,29,planks);
        for(int i=0;i<3;i++){
            int x=plan.stopU(i),h=plan.stopH(i),z=plan.stopV(i);
            disc(x,h-1,z,6,log,brick);disc(x,h,z,6,planks,log);
            for(int side:new int[]{-1,1})for(int dz:new int[]{-3,3}){
                int u=x+side*4,v=z+dz;
                fill(u,h-1,v,u,16,v,log);
                set(u,h+3,v,light);set(u,h+4,v,glyph);
                fill(u,17,v,u,18,v,b.state("leaves").with(LeavesBlock.PERSISTENT,true));
                set(u,h-2,v,log);
                fill(u,h-5,v,u,h-3,v,Catalog.ROPE.getDefaultState());
            }
            ring(x,h+6,z,5,log);ring(x,h+7,z,4,planks);
        }
        for(int x:new int[]{-18,-10,-4,4,10,18}) {
            int bottom=2+(int)(Noise.hash(plan.key(),x,2,8)&7);
            if(abs(x)>8)continue;
            fill(x,bottom,9,x,15,9,Catalog.ROPE.getDefaultState());
            set(x,15,9,log);
        }
        walkway(0,0,5,-14,5,12,1,planks);walkway(0,0,5,14,-4,13,1,planks);
        walkway(-14,5,12,0,8,24,1,planks);
        walkway(14,-4,13,7,1,22,1,planks);walkway(7,1,22,0,0,31,1,planks);
        walkway(0,8,24,-7,4,28,1,planks);walkway(-7,4,28,0,0,31,1,planks);
    }

    private void towers() {
        // Staggered jumps. A catch basin and a full-height rope allow repeated attempts.
        deck(0,-11,18,20,12,brick);
        fill(-19,-10,7,19,-10,29,water);
        for(int i=0;i<3;i++) {
            int u=plan.stopU(i),h=plan.stopH(i),v=plan.stopV(i);
            fill(u-2,-11,v-2,u+2,h-1,v+2,brick);
            for(int n=-9;n<h;n+=3)fill(u-3,n,v-3,u+3,n,v+3,n%2==0?trim:ash);
            deck(u,h,v,4,4,planks);
            post(u,h,v+4,8,log);
            for(int d=-3;d<=3;d++) {
                set(u+d,h+5+d,v+4,trim);set(u+d,h+5-d,v+4,glyph);
            }
            set(u,h+5,v+4,light);
        }
        for(int u:new int[]{-7,7}) {
            deck(u,1,9,2,2,ash);column(u,1,9,1,pillar);
            set(u,1,9,b.state("jet"));
            deck(u,5,22,2,2,ash);column(u,5,22,1,pillar);
            set(u,5,22,b.state("jet"));
        }
        walkway(-14,2,15,-12,4,21,1,planks);
        walkway(14,4,20,10,5,22,1,planks);
        set(0,7,29,b.state("jet"));
        fill(-2,0,5,2,0,6,log);
        fill(1,-10,6,1,-1,6,Catalog.ROPE.getDefaultState());
        fill(0,-10,30,0,-2,30,Catalog.ROPE.getDefaultState());
        fill(-1,0,30,1,0,32,planks);
    }

    private void aqueduct() {
        deck(0,-3,18,20,12,ash);
        for(int i=0;i<3;i++){
            int u=plan.stopU(i),h=plan.stopH(i),z=plan.stopV(i);
            for(int y=-4;y<h;y++){
                int r=max(2,6-h+y);
                disc(u,y,z,r,brick,y%2==0?PINK_TERRACOTTA.getDefaultState():glyph);
            }
            disc(u,h-1,z,7,ash,trim);disc(u,h,z,7,water,trim);
            for(int n=0;n<12;n++){
                double a=n*Math.PI/6;
                int x=u+(int)round(6*cos(a)),v=z+(int)round(6*sin(a));
                post(x,h,v,2+n%2,PINK_CONCRETE.getDefaultState());
                set(x,h+3+n%2,v,Catalog.BULB.getDefaultState().with(CavePlant.RIPE,true));
            }
        }
        for(int x:new int[]{-10,10}) {
            for(int z=18;z<=28;z++) {
                fill(x-2,-3,z,x+2,-1,z,b.state("crag"));
                set(x+(z%3)-1,0,z,b.state(z%2==0?"herb":"berry").with(Garden.RIPE,true));
                if(z%3==0)set(x+2,0,z,b.state("thorn"));
            }
        }
        walkway(0,0,4,0,2,12,2,ash);
        walkway(-14,2,12,14,2,12,1,tile);
        walkway(0,2,12,0,4,24,1,tile);
        walkway(0,4,24,0,0,32,1,tile);
        for(int x:new int[]{-2,2}) {
            fill(x,0,7,x,2,17,trim);fill(x,2,8,x,2,16,water);
            for(int z:new int[]{7,17})set(x,2,z,light);
        }
    }
    private void diving() {
        // Continuous flooded T gallery. Keep landings, a glass roof and distinct air pockets.
        for(int u=max(-21,left);u<=min(21,right);u++)for(int v=max(6,front);v<=min(30,back);v++){
            int edge=min(21-abs(u),min(v-6,30-v));
            boolean path=abs(u)<=2&&v<=10||abs(u)<=2&&v>=27;
            raw(u,-9,v,brick);
            raw(u,-8,v,(v%6==0&&u%5==0)?light:tile);
            for(int y=-7;y<0;y++)raw(u,y,v,edge==0?window:water);
            raw(u,0,v,path?trim:edge==0?brick:(v%5==0||u%6==0)?window:water);
        }
        for(int i=0;i<3;i++){
            int u=plan.stopU(i),h=plan.stopH(i),v=plan.stopV(i);
            for(int y=h;y<=0;y++)ring(u,y,v,5,y==h||y==0?trim:window);
            fill(u-1,h+1,v-5,u+1,-1,v-4,water);
            fill(u-1,h+1,v+4,u+1,-1,v+5,water);
            fill(u-1,h+1,v-1,u+1,0,v+1,water);
            for(int n:new int[]{-3,3}){
                set(u+n,h,v,b.state("jet"));set(u+n,h-1,v,glyph);
                set(u+n,h,v+1,light);
            }
            set(u,1,v+4,light);
        }
        for(int u:new int[]{-6,6}){
            fill(u-1,-2,17,u+1,0,19,window);
            fill(u,-2,18,u,-1,18,air);
            set(u,-3,18,b.state("jet"));
            // Entry from below into the dry observation niche.
            set(u,-1,17,air);set(u,-2,17,air);
        }
        for(int x:new int[]{-19,19})for(int z=8;z<=28;z+=4)post(x,0,z,5,PACKED_ICE.getDefaultState());
        for(int v:new int[]{8,18,28})arch(0,0,v,5,6,window);
    }

    private void market() {
        deck(0,0,18,21,12,tile);
        fill(-2,0,5,2,0,30,trim);fill(-17,0,11,17,0,13,trim);
        for(int d:new int[]{-1,1}) {
            for(int z=7;z<=29;z+=5){
                post(d*7,0,z,8,pillar);post(d*20,0,z,8,pillar);
                if(z==12)continue;
                int u=d*14;
                fill(u-4,1,z,u+4,1,z,planks);
                fill(u-4,2,z+1,u+4,4,z+1,brick);
                for(int x=-4;x<=4;x++) {
                    fill(u+x,5,z-1,u+x,5,z+1,(x&1)==0?b.state("weave"):YELLOW_WOOL.getDefaultState());
                    if(x%3==0)set(u+x,2,z,b.state("lamp"));
                }
                set(u-1,2,z,Catalog.SCALE.getDefaultState());
                set(u+1,2,z,b.state("glyph"));
            }
            fill(min(7*d,20*d),8,7,max(7*d,20*d),8,29,brick);
            fill(min(8*d,19*d),9,7,max(8*d,19*d),9,29,trim);
            for(int v:new int[]{9,14,19,24})set(d*5,0,v,b.state("trap"));
        }
        for(int v:new int[]{7,17,28})arch(0,0,v,6,9,pillar);
        disc(0,1,24,6,brick,trim);disc(0,2,24,5,ash,glyph);disc(0,3,24,4,tile,trim);
        set(-3,4,24,Catalog.SCALE.getDefaultState());set(3,4,24,Catalog.SCALE.getDefaultState());
    }

    private void orrery() {
        // The brass orbits are crossed by three stair ribbons. Ring shadows fall into a lower walk.
        disc(0,-10,18,15,BLACKSTONE.getDefaultState(),trim);
        for(int r:new int[]{5,9,13})ring(0,-9,18,r,light);
        for(int axis=0;axis<3;axis++)for(int j=0;j<160;j++) {
            double t=j*Math.PI/80;
            int x=(int)round((18-axis*2)*cos(t));
            int h=4+(int)round((axis==1?10:-9)*sin(t));
            int z=17+(int)round((axis==0?9:axis==1?0:-10)*sin(t));
            if(abs(x)<4||h<0)continue;
            set(x,h,z,j%8==0?light:axis==1?glyph:trim);
        }
        for(int i=0;i<3;i++){
            int x=plan.stopU(i),y=plan.stopH(i),v=plan.stopV(i);
            disc(x,y-1,v,5,brick,glyph);disc(x,y,v,5,tile,trim);
            fill(x,y-9,v,x,y-2,v,pillar);
            set(x,y-10,v,light);
            for(int a:new int[]{-3,3})post(x+a,y+1,v+3,4,CRYING_OBSIDIAN.getDefaultState());
        }
        walkway(0,0,4,-14,3,12,1,ash);
        walkway(0,0,4,14,6,12,1,ash);
        walkway(14,6,12,0,9,24,1,ash);
        walkway(-14,3,12,0,9,24,1,ash);
        walkway(0,9,24,9,5,30,1,ash);
        walkway(9,5,30,0,0,33,1,ash);
        for(int u:new int[]{-2,2}) {
            fill(u,-9,6,u,-1,6,Catalog.ROPE.getDefaultState());set(u,0,6,glyph);
            set(u,-10,7,b.state("jet"));
        }
    }
    /** The small sites all expose a craftable work block at their predicted centre,
     * but have different approach directions, raw materials and working spaces. */
    private void camp() {
        int y=plan.campHeight(),v=-79;
        fill(-8,y-3,v-8,8,y+10,v+8,air);
        for(int u:new int[]{-4,4})for(int d:new int[]{-4,4})
            fill(u,y-8,v+d,u,y-2,v+d,pillar);
        var herb=b.state("herb").with(Garden.RIPE,true);
        var leave=b.state("leaves").with(LeavesBlock.PERSISTENT,true);
        var bloom=Catalog.FLOWER.getDefaultState().with(CavePlant.RIPE,true);
        var dew=Catalog.BULB.getDefaultState().with(CavePlant.RIPE,true);
        var weave=b.state("weave");
        var rope=Catalog.ROPE.getDefaultState();
        var cache=b.state("cache");var ward=b.state("ward");
        var table=CRAFTING_TABLE.getDefaultState();
        switch(plan.layer()) {
            case RIM -> {
                // Open circular orchard with a stone arch and a core sample rack.
                disc(0,y-1,v,8,brick,ash);disc(0,y,v,8,MOSS_BLOCK.getDefaultState(),trim);
                for(int u=-1;u<=1;u++)fill(u,y,v-6,u,y,v+7,ash);
                arch(0,y,v-4,4,4,brick);
                for(int u:new int[]{-6,-4,4,6}) {
                    fill(u,y+1,v-3,u,y+1,v+3,(u&2)==0?herb:bloom);
                    post(u,y,v,2,log);
                    set(u,y+2,v,b.state("ore"));
                }
                for(int u:new int[]{-3,3}){
                    fill(u,y+1,v-2,u,y+1,v+2,planks);
                    for(int d:new int[]{-2,2})set(u,y+2,v+d,bloom);
                }
                set(3,y+2,v,table);set(-3,y+2,v,Catalog.BENCH.getDefaultState());
                set(-2,y+1,v-4,cache);set(2,y+1,v-4,ward);
                set(4,y,v+4,b.state("nest"));
            }
            case FOREST -> {
                // A suspended roost with a low-hanging roof and two cable ladders.
                disc(0,y-1,v,7,planks,log);disc(0,y,v,7,planks,log);
                for(int h=0;h<=3;h++) {
                    int r=7-h;
                    ring(0,y+6+h,v,r,leave);
                    if(h<3)ring(0,y+7+h,v,r,log);
                }
                disc(0,y+9,v,4,leave,log);
                for(int u:new int[]{-4,4}){
                    fill(u,y+2,v-4,u,y+7,v-4,rope);set(u,y+8,v-4,log);
                    post(u,y,v+3,8,log);
                    for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)set(u+x,y+6,v+3+z,leave);
                    for(int d:new int[]{-2,0,2}){set(u,y+1,v+d,b.state("nest"));set(u+Integer.signum(u),y+1,v+d,herb);}
                }
                set(-3,y+1,v-3,cache);set(2,y+1,v+2,ward);
                set(3,y+1,v-1,table);
                fill(-2,y,v-5,2,y,v-4,b.state("jet"));
                fill(-2,y+3,v-4,2,y+3,v-4,log);
                for(int u:new int[]{-2,2})set(u,y+2,v-4,light);
            }
            case FAULT -> {
                // A broken span faces an open trench. The machine can extend a replacement.
                deck(0,y,v-3,6,4,planks);
                for(int x:new int[]{-5,5}){
                    post(x,y,v-4,7,log);post(x,y,v,5,pillar);
                    fill(x,y+5,v-5,x,y+5,v+2,log);
                    fill(x,y+1,v+2,x,y+4,v+2,rope);
                    fill(x,y,v+1,x,y,v+6,trim);
                    set(x,y+1,v+6,light);
                }
                fill(-5,y+7,v-4,5,y+7,v-4,log);set(0,y+6,v-4,light);
                for(int x=-3;x<=3;x+=3)fill(x,y+2,v-4,x,y+6,v-4,rope);
                deck(0,y,v+7,4,1,ash);
                fill(-3,y+1,v-6,3,y+1,v-5,b.state("rubble"));
                for(int x:new int[]{-3,3})set(x,y+2,v-5,b.state("ore"));
                set(0,y,v+6,b.state("jet"));set(-3,y+1,v,cache);set(3,y+1,v,ward);
                set(-4,y+1,v-2,table);set(3,y+1,v-3,b.state("nest"));
            }
            case GOBLETS -> {
                // Three terraced irrigation beds and a flowering glasshouse.
                deck(0,y,v,7,6,tile);
                for(int x:new int[]{-6,-3,3,6}) {
                    fill(x,y,v-4,x,y,v+4,water);
                    fill(x-Integer.signum(x),y+1,v-3,x-Integer.signum(x),y+1,v+3,abs(x)==6?dew:herb);
                }
                for(int x:new int[]{-7,7})for(int d:new int[]{-5,0,5})post(x,y,v+d,4,log);
                for(int x=-7;x<=7;x++){
                    int h=y+7-abs(x)/2;
                    fill(x,h,v-5,x,h,v+5,window);
                    for(int d:new int[]{-5,0,5})set(x,h,v+d,(x&3)==0?light:trim);
                }
                ring(0,y+1,v-4,2,trim);
                disc(0,y+1,v-4,1,water,water);
                set(0,y+2,v-4,light);set(0,y+3,v-4,dew);
                set(-4,y+1,v,table);set(-4,y+1,v+2,cache);set(4,y+1,v-2,ward);set(4,y+1,v+1,b.state("nest"));
            }
            case SEA -> {
                // A glass air lock and an ice collar around a working dive pool.
                disc(0,y-3,v,8,brick,trim);disc(0,y-2,v,8,water,brick);
                disc(0,y-1,v,8,water,window);disc(0,y,v,8,water,PACKED_ICE.getDefaultState());
                for(int h=1;h<=5;h++){
                    ring(0,y+h,v,7,h%3==0?trim:window);
                    fill(-2,y+h,v+6,2,y+h,v+8,air);
                }
                for(int h=0;h<4;h++)ring(0,y+5+h,v,7-h,h==1?trim:window);
                disc(0,y+8,v,4,window,trim);
                fill(-2,y,v-6,2,y,v+7,trim);
                fill(-6,y,v-3,6,y,v-1,planks);
                for(int x:new int[]{-5,5}){
                    set(x,y-2,v+1,b.state("jet"));set(x,y-2,v+2,light);
                    set(x,y+1,v-1,Catalog.SALT_ROCK.getDefaultState());
                    set(x,y+1,v-2,PACKED_ICE.getDefaultState());
                }
                set(-4,y+1,v-2,cache);set(4,y+1,v-2,ward);
                set(-2,y+1,v+1,b.state("nest"));set(2,y+1,v-3,table);
                post(0,y,v-5,6,PACKED_ICE.getDefaultState());
            }
            case CITY -> {
                // A gilded storefront, a raised back room and a striped arcade.
                deck(0,y,v,7,7,ash);
                deck(0,y+1,v-4,6,2,tile);
                for(int x=-6;x<=6;x++){
                    fill(x,y+2,v-6,x,y+6,v-6,x%3==0?pillar:brick);
                    fill(x,y+6,v-5,x,y+6,v+2,x%2==0?weave:RED_WOOL.getDefaultState());
                    set(x,y+5,v+3,x%2==0?weave:YELLOW_WOOL.getDefaultState());
                    if(abs(x)>1)fill(x,y+1,v-1,x,y+1,v,planks);
                }
                for(int x:new int[]{-6,6}){
                    post(x,y,v+2,6,pillar);post(x,y+1,v-4,6,pillar);
                    set(x,y+3,v-5,glyph);set(x,y+1,v+4,light);
                }
                set(-3,y+2,v,cache);set(3,y+2,v,Catalog.SCALE.getDefaultState());
                set(-5,y+2,v,Catalog.BENCH.getDefaultState());set(5,y+2,v,ward);
                set(2,y+2,v-4,table);set(-4,y+2,v-5,b.state("nest"));
                for(int x=-3;x<=3;x++)set(x,y+3,v-6,x%3==0?light:glyph);
            }
            case VORTEX -> {
                // An open armillary, with a lower star ring visible through the floor.
                disc(0,y-3,v,8,BLACKSTONE.getDefaultState(),brick);
                ring(0,y-2,v,6,light);ring(0,y-2,v,3,glyph);
                disc(0,y,v,8,window,trim);disc(0,y,v,3,tile,glyph);
                for(int x:new int[]{-6,6})for(int d:new int[]{-3,3})post(x,y,v+d,4,CRYING_OBSIDIAN.getDefaultState());
                for(int a=0;a<80;a++){
                    double angle=a*Math.PI/80;
                    int x=(int)round(7*cos(angle)),h=(int)round(8*sin(angle));
                    set(x,y+h,v-3,a%8==0?light:trim);
                    set(x,y+h,v-4,a%8==0?glyph:CRYING_OBSIDIAN.getDefaultState());
                }
                for(int x:new int[]{-3,3})for(int d:new int[]{-3,3}){
                    set(x,y,v+d,ash);set(x,y+1,v+d,b.state("jet"));
                }
                set(-4,y+1,v,cache);set(4,y+1,v,ward);set(-1,y+1,v-2,table);set(1,y+1,v-2,b.state("nest"));
            }
        }
        set(0,y,v,glyph);
        set(0,y+1,v,b.state("workshop"));
    }
}
