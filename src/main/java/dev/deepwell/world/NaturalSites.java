package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.CavePlant;
import net.minecraft.block.Block;
import net.minecraft.block.LeavesBlock;
import net.minecraft.world.chunk.Chunk;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/** Secondary locations are geology and habitat. There is no tiled structure
 * grid or world lookup. Every operation is clipped to this chunk's sections. */
final class NaturalSites {
    private NaturalSites() {}
    static void generate(Chunk chunk,Landform land,long seed) {
        int x=chunk.getPos().getStartX(),z=chunk.getPos().getStartZ();
        if(abs(x+7-land.centreX(0))>157||abs(z+7-land.centreZ(0))>157)return;
        for(Stratum layer:Stratum.values()) {
            Landmark t=Transect.frame(seed,land,layer);
            SiteBuilder b=new SiteBuilder(chunk,t,x,z);
            switch(layer) {
                case RIM -> Orth.build(b,seed);
                case FOREST -> {skyfall(b,seed);WindForest.build(b,seed);}
                case FAULT -> {passage(b,seed);RootShaft.build(b,seed);}
                case GOBLETS -> flowers(b,seed);
                case SEA -> lake(b,seed);
                case CITY -> {
                    springs(b,seed);
                    int mouth=Landmark.forCell(seed,land,0,0,Stratum.CITY).y();
                    CrownWalk.build(b,Transect.frame(seed,land,Stratum.SEA),t,mouth,seed);
                    ClockMeadow.build(b,mouth,seed);
                }
                case VORTEX -> spiral(b,seed);
            }
            BeakRoost.build(b,layer);
        }
    }

    private static void skyfall(SiteBuilder b,long seed){
        if(!b.intersects(-38,-100,38,-20))return;
        b.grotto(0,106,-64,30,70,29,2,seed+87);
        // The lower basin has deep water for a grazing animal, open shallows
        // for the glowing insects, and a dry promontory between them.
        for(int u=max(-28,b.left);u<=min(28,b.right);u++)
            for(int v=max(-92,b.front);v<=min(-36,b.back);v++) {
                double d=hypot(u,(v+65)*1.1)+2.2*Noise.n(seed+80,u*.13,v*.13);
                if(d>26)continue;
                int y=d<=19?110:110+(int)((d-18)*.48);
                int depth=d>15?0:d>12?1:d>9?3:5;
                b.fill(u,97+(int)(d*.32),v,u,y-depth,v,d>21?TUFF:MOSSY_COBBLESTONE);
                b.set(u,y-depth,v,depth==0?MOSS_BLOCK:CLAY);
                b.fill(u,y-depth+1,v,u,y,v,WATER);
                b.fill(u,y+1,v,u,Math.min(121,y+3),v,AIR);
                long h=Noise.hash(seed,u,2,v);
                if(depth==0&&d>=16&&(h&7)==0)b.set(u,y+1,v,FERN);
                if(depth==0&&d>=19&&(h&63)==2)b.set(u,y+1,v,AZALEA);
            }
        for(int z=-67;z<=-45;z++){
            int w=z<-61?1:z<-55?2:3;
            int lean=(int)round(sin((z+45)*.33)*1.1);
            for(int u=-w-2;u<=w+2;u++){
                long h=Noise.hash(seed+444,u,2,z);
                if(abs(u)>1&&abs(u-lean)>w+(h&1))continue;
                b.fill(u,106,z,u,109,z,ANDESITE);
                boolean edge=abs(u)>=w&&abs(u)>1;
                Block ground=(h&3)==0?ROOTED_DIRT:(h&3)==1?MOSSY_COBBLESTONE:MOSS_BLOCK;
                b.set(u,110,z,edge&&((h>>>3)&1)==1?MOSSY_COBBLESTONE:ground);
                b.fill(u,111,z,u,115,z,AIR);
                if(edge&&(h&7)==5)b.set(u,111,z,FERN);
                if(edge&&(h&7)==2)b.set(u,111,z,MOSS_CARPET);
            }
        }
        // Trunks under the canopy brace the exposed limbs over the pool.
        var leaves=JUNGLE_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT,true);
        for(int k:new int[]{-1,1}){
            b.line(k*23,109,-77,k*22,146,-75,1,Catalog.LOG.getDefaultState());
            b.line(k*22,147,-75,k*17,159,-68,1,Catalog.LOG.getDefaultState());
            b.line(k*17,159,-68,k*13,168,-65,1,Catalog.LOG.getDefaultState());
            for(int i=0;i<5;i++){
                int u=k*(19+i%3),v=-70-(i*7)%13;
                b.line(k*23,116,-76,u,108,v,1,Catalog.LOG.getDefaultState());
                b.line(u,108,v,u-k*5,108,v+3,0,Catalog.LOG.getDefaultState());
                if((i&1)==0)b.disc(u,112,v,3,leaves);
            }
            for(int h=118;h<=156;h+=10){
                int u=k*(14+(h%3));
                b.line(k*22,h+3,-75,u,h,-73,0,Catalog.LOG.getDefaultState());
                b.disc(u,h,-73,4,leaves);
                b.disc(u,h-1,-73,3,leaves);
                b.line(u-k*2,h-1,-73,u-k*2,h-5,-73,0,leaves);
                b.set(u,h-1,-71,SHROOMLIGHT);
            }
        }
        // Spray is a column of upward moving sheets. Breaking the rim does
        // not create an infinite waterfall of actual fluid down the shaft.
        for(int h=111;h<=167;h++) {
            int d=h-111;
            int w=3+(int)round(1.38*sin(d*.21));
            int dx=(int)round(sin(d*.16)*1.5);
            for(int i=-w;i<=w;i++) {
                int z=-70+(int)round(cos(i*1.3+d*.11));
                b.fill(i+dx,h,z-1,i+dx,h,z,Catalog.UPSTREAM);
            }
            b.fill(-1,h,-71,1,h,-69,Catalog.UPSTREAM);
            if(h%9==0){
                b.line(13,h,-75,22,h+3,-75,1,Catalog.LOG.getDefaultState());
                b.disc(13,h-2,-75,3,leaves);
                b.set(13,h-2,-75,SHROOMLIGHT);
            }
        }
        for(int j=-9;j<=9;j++){
            int bend=(int)round(2.5*cos(j*.26));
            b.fill(j,168,-70+bend,j,170,-61+bend,MOSS_BLOCK);
            b.fill(j,171,-70+bend,j,174,-61+bend,AIR);
            if(abs(j)<=4)b.fill(j,168,-73,j,169,-67,Catalog.UPSTREAM);
            if(abs(j)<=4)b.fill(j,170,-67,j,170,-63,PRISMARINE);
        }
        b.fill(-2,168,-72,2,171,-68,Catalog.UPSTREAM);
        b.fill(-2,172,-72,2,175,-65,AIR);
        b.fill(-2,170,-67,2,170,-63,PRISMARINE);
        b.fill(-2,171,-67,2,174,-63,AIR);
        for(int k:new int[]{-1,1}){
            for(int i=0;i<10;i++){
                b.disc(k*15,153+i,-60,9-i/2,i<4?MOSS_BLOCK.getDefaultState():TUFF.getDefaultState());
                b.disc(k*14,162+i,-60,5,TUFF.getDefaultState());
            }
            b.fill(k*16-1,132,-61,k*16+1,157,-59,Catalog.LOG);
            for(int s=0;s<10;s++)b.disc(k*16,129+s,-60,8-abs(s-5),
                JUNGLE_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT,true));
            b.line(k*17,141,-60,k*8,137,-52,1,Catalog.LOG.getDefaultState());
            b.northShoot(k*8,137,-52);
            b.set(k*15,128,-60,SHROOMLIGHT);
        }
        // The edible luminous shrubs mark the dry end of the lower promontory.
        for(int i=-5;i>=-8;i--) {
            int u=i+2,v=-52+(i&1);
            b.fill(u,107,v,u,109,v,ROOTED_DIRT);
            b.set(u,110,v,MOSS_BLOCK);
            b.set(u,111,v,Catalog.BUSH.getDefaultState().with(CavePlant.RIPE,true));
        }
        // A climbing line past the apex gives an alternative way back down.
        b.fill(-2,167,-66,2,168,-50,Catalog.PLANKS);
        b.fill(-1,169,-62,1,172,-50,AIR);
        b.fill(0,112,-50,0,166,-50,Catalog.ROPE);
        b.set(0,167,-50,Catalog.LOG);
        for(int h=111;h<=168;h++)b.fill(1,h,-51,2,h,-49,AIR);
    }

    /** One winding root gallery follows the back of the shaft. The open
     * overlooks are deliberate breaks in the wall, not breaks in the path. */
    static void passage(SiteBuilder b,long seed){
        if(!b.intersects(-75,-96,75,-11))return;
        for(int x=max(-66,b.left);x<=min(66,b.right);x++){
            int n=max(-60,min(60,x)), y=Transect.passY(n), v=Transect.passV(n);
            long h=Noise.hash(seed+705,x,0,v);
            int high=5+(int)((h>>>8)%3);
            boolean room=abs(x+15)<=8||abs(x-25)<=7;
            int wide=room?8:4;
            if(abs(x)>62)wide=max(2,wide-(abs(x)-62)/2);
            for(int z=max(b.front,v-wide-2);z<=min(v+wide+2,b.back);z++) {
                int l=abs(z-v);
                int roof=high+wide/2-(l*l)/(wide+1);
                b.fill(x,y-4,z,x,y-1,z,l==1&&x%8==0?BASALT:TUFF);
                b.set(x,y,z,l<=1?((h&7)==0?ROOTED_DIRT:COARSE_DIRT):DRIPSTONE_BLOCK);
                if(l<=wide) {
                    b.fill(x,y+1,z,x,y+roof,z,AIR);
                    b.fill(x,y+roof+1,z,x,y+roof+3,z,x%7==0?Catalog.ROOT:DRIPSTONE_BLOCK);
                    if(l>=3&&x%9==0)b.set(x,y+1,z,ROOTED_DIRT);
                    if(l==wide&&x%13==0)b.set(x,y+2,z,SHROOMLIGHT);
                }else b.fill(x,y,z,x,y+high+1,z,x%3==0?Catalog.ROOT:TUFF);
            }
            if(room && x%4==0){
                b.fill(x,y+1,v-7,x,y+5,v-7,Catalog.ROOT);
                b.fill(x,y+5,v-7,x,y+5,v-3,Catalog.ROOT);
                b.set(x,y+4,v-4,Catalog.FRUIT_VINE.getDefaultState().with(CavePlant.RIPE,true));
            }
            if(abs(x)>=55 && abs(x)<=65){
                // Same climbable grade at each end, but a fault in rock
                // breaks up the sills and the roof follows exposed roots.
                for(int z=max(v+2,b.front);z<=min(-24,b.back);z++){
                    double slope=Noise.n(seed+317,x*.25,z*.206);
                    double t=abs(abs(x)-60+.94*sin(.4*z));
                    double shoulder=3.8+.9*slope+.88*cos(z*.36);
                    if(t>shoulder+.8)continue;
                    int ceiling=3+(int)floor(max(0,3.1-t*.87+slope+.87*cos(.33*z)));
                    long h0=Noise.hash(seed+718,x,3,z);
                    boolean clear=abs(abs(x)-60)<=1;
                    if(!clear&&t>shoulder) {
                        b.fill(x,y-2,z,x,y+ceiling,z,(h0&1)==0?BASALT:TUFF);
                        continue;
                    }
                    b.fill(x,y-3,z,x,y-1,z,TUFF);
                    b.set(x,y,z,slope>.18?ROOTED_DIRT:(h0&3)==0?DRIPSTONE_BLOCK:TUFF);
                    b.fill(x,y+1,z,x,y+ceiling,z,AIR);
                    if(!clear && t>1.8&&(h0&3)==1)
                        b.fill(x,y+1,z,x,y+1+(int)((h0>>>4)&1),z,DRIPSTONE_BLOCK);
                    if(z< -31&&z>=v+7 && abs(z%11)<=1){
                        int bottom=y+ceiling;
                        b.fill(x,bottom,z,x,bottom+1,z,Catalog.ROOT);
                        if((h0&3)==0&&ceiling>=5)b.set(x,bottom-1,z,HANGING_ROOTS);
                        if(!clear&&(h0&7)==1)b.set(x,bottom-1,z,SHROOMLIGHT);
                    }
                }
                if(abs(x)==60)b.set(x,y,-25,SHROOMLIGHT);
            }
        }
        for(int at:new int[]{-32,7,41})FaultMouth.cut(b,seed,at);
        // Worn side hollows in the root mass. The ribs curve in around
        // the fruit and their lowest point always has a three-block opening.
        for(int x:new int[]{-15,25}) {
            int y=Transect.passY(x),v=Transect.passV(x)-10;
            if(!b.intersects(x-7,v-8,x+7,v+8))continue;
            for(int i=-6;i<=6;i++)for(int j=-7;j<=6;j++){
                int s=x+i,t=v+j;
                double d=hypot(i*.92+.45*sin(j*.75),j*.73)+.58*Noise.n(seed+51,s*.22,t*.27);
                if(d>5.69&&!(j>=0&&abs(i)<=2))continue;
                int roof=y+max(3,(int)round(5.7-d*d*.132+.6*cos(.65*j+.37*i)));
                boolean wall=d>=4.55&&!(j>0&&abs(i)<=2);
                long h=Noise.hash(seed+777,s,3,t);
                Block floor=(h&3)==0?MOSS_BLOCK:(h&1)!=0?ROOTED_DIRT:Catalog.ROOT;
                b.fill(s,y-2,t,s,y-1,t,ROOTED_DIRT);
                b.set(s,y,t,floor);
                if(wall) {
                    b.fill(s,y,t,s,roof+3,t,(h&3)==0?MUDDY_MANGROVE_ROOTS:Catalog.ROOT);
                    if((h&15)==8)b.set(s,y+2,t,SHROOMLIGHT);
                    continue;
                }
                b.fill(s,y+1,t,s,roof-1,t,AIR);
                b.fill(s,roof,t,s,roof+2,t,Catalog.ROOT);
                if(d>=3.4&&j<3){
                    b.set(s,y+1,t,(h&3)==1?MANGROVE_ROOTS:MOSS_CARPET);
                    if((h&3)==2)b.set(s,roof-1,t,HANGING_ROOTS);
                }
                if(x<0 && (h&3)==0 && roof>=y+4 && j<2)
                    b.set(s,roof-1,t,Catalog.FRUIT_VINE.getDefaultState().with(CavePlant.RIPE,true));
            }
            // No side wall can seal the way in, whichever way the main
            // gallery turns. Its floor follows the same grade as the path.
            for(int i=-1;i<=1;i++)for(int j=v+4;j<=Transect.passV(x+i)-2;j++){
                int h=j<=v+5?y:Transect.passY(x+i);
                b.fill(x+i,h-1,j,x+i,h,j,ROOTED_DIRT);
                b.fill(x+i,h+1,j,x+i,h+3,j,AIR);
            }
            b.fill(x-2,y+1,v,x+2,y+3,v,AIR);
            b.fill(x-2,y,v,x+2,y,v,Catalog.ROOT);
            b.fill(x-1,y+5,v,x+1,y+6,v,Catalog.ROOT);
            b.set(x-3,y+3,v-3,SHROOMLIGHT);
            b.set(x+3,y+2,v+2,SHROOMLIGHT);
            if(x<0) {
                for(int j=-1;j<=1;j++){
                    b.set(x+j,y+4,v,Catalog.FRUIT_VINE.getDefaultState().with(CavePlant.RIPE,true));
                    b.set(x+j,y+5,v-2,Catalog.ROOT);
                    b.set(x+j,y+4,v-2,Catalog.FRUIT_VINE.getDefaultState().with(CavePlant.RIPE,true));
                }
            }else{
                for(int i=-2;i<=2;i++)for(int j=-4;j<=1;j++)if(i*i+(j+1)*(j+1)<8){
                    b.set(x+i,y,v+j,Catalog.PITCHER);
                    if(i*i+(j+1)*(j+1)>4)b.set(x+i,y+1,v+j,CRIMSON_ROOTS);
                }
            }
        }
    }

    private static void flowers(SiteBuilder b,long seed){
        if(!b.intersects(-42,-96,42,-19))return;
        b.grotto(0,-52,-58,37,26,30,9,seed+843);
        for(int x=max(-36,b.left);x<=min(36,b.right);x++)
            for(int z=max(-88,b.front);z<=min(-31,b.back);z++) {
                double d=hypot(x*.77,z+59)+Noise.n(seed+1090,x*.12,z*.12)*3;
                if(d>=25)continue;
                int y=Transect.gardenY(x,z);
                int bottom=y-7-(int)((25-d)*.5);
                b.fill(x,bottom,z,x,y-2,z,d>20?DIORITE:CALCITE);
                b.fill(x,y-1,z,x,y,z,MOSS_BLOCK);
                b.fill(x,y+1,z,x,y+5,z,AIR);
                long h=Noise.hash(seed+93,x,4,z);
                double trail=x-2.2*sin(.26*z+.1)-1.65*cos(.47*z-.2);
                // A bend in the flowers points downhill; gaps widen at the
                // crest and in the lee of the giant cups. Not a paved path.
                double gust=Noise.n(seed+638,x*.145,z*.16);
                if(abs(x)<2&&abs(z+49)<3)continue;
                if(abs(trail)<1.1 && (h&7)<6 || d>23.5)continue;
                boolean falseLeaf=abs(x-14)<6 && abs(z+63)<6 && (h&3)==1;
                if(falseLeaf)b.set(x,y+1,z,Catalog.FALSE_BLOOM);
                else if((h&15)<2+gust*4 || (abs(trail)<2.8&&(h&3)==0)){
                    if((h&48)==16)b.set(x,y+1,z,MOSS_CARPET);
                    else if((h&48)==32)b.set(x,y+1,z,FERN);
                }else b.set(x,y+1,z,Catalog.FLOWER.getDefaultState().with(CavePlant.RIPE,(h&31)!=29));
                if((h&255)==4)b.set(x,y,z,PEARLESCENT_FROGLIGHT);
            }
        // The old, empty memorial: stones have slipped downhill. No remains
        // or legendary weapon are conjured from the marker.
        for(int i=-3;i<=3;i++)for(int j=-2;j<=2;j++){
            int u=-12+i,z=-59+j;
            int h=Transect.gardenY(u,z);
            if(hypot(.74*i,j)>2.1)continue;
            b.set(u,h,z,(i+j)%3==0?MOSSY_COBBLESTONE:ANDESITE);
            b.set(u,h+1,z,abs(j)==0&&abs(i)<2?MOSSY_COBBLESTONE:
                    (i*i+j*j)%3==0?MOSSY_COBBLESTONE_SLAB:MOSS_CARPET);
        }
        int y=Transect.gardenY(-12,-59);
        b.fill(-12,y,-59,-12,y+2,-59,WEATHERED_COPPER);
        b.set(-12,y+3,-59,OXIDIZED_CUT_COPPER);
        b.set(-13,y+3,-59,WEATHERED_CUT_COPPER_SLAB);
        b.set(-11,y+3,-59,WEATHERED_CUT_COPPER_SLAB);
        b.set(-12,y,-58,MOSS_BLOCK);
        b.set(-12,y+1,-58,Catalog.CASE);
        for(int side:new int[]{-1,1}){
            int x=side*27,z=side>0?-70:-77;
            for(int j=-71;j<=-49;j++)
                b.disc(x,j,z,j< -66?5:j>-52?4:2,Catalog.CUP_SKIN.getDefaultState());
            for(int i=-9;i<=9;i++)for(int k=-9;k<=9;k++){
                double d=hypot(i,k);
                if(d>9)continue;
                double a=atan2(i,k);
                double ridge=cos((side>0?7:9)*a + side*.93);
                int lip=(int)floor(d*d*.073+max(0,d-6)*ridge*.32);
                boolean landing=abs(x+i-side*20)<=1 && abs(k)<=1;
                if(landing)lip=3;
                int h=-48+lip;
                int base=h-2-(int)max(0,4-d*.6);
                if(ridge>.61)base-=2;
                b.fill(x+i,base,z+k,x+i,h-1,z+k,ridge<-.53?CYAN_TERRACOTTA:Catalog.CUP_SKIN);
                b.set(x+i,h,z+k,Catalog.CUP_SKIN);
                if(landing)b.fill(x+i,h+1,z+k,x+i,h+3,z+k,AIR);
                if(lip<=2){
                    if(d<2)b.set(x+i,-48,z+k,Catalog.STEAM);
                    else if(d<5 && ridge>.90)b.set(x+i,h,z+k,SEA_LANTERN);
                    b.fill(x+i,h+1,z+k,x+i,-46,z+k,WATER);
                }
                if(lip>4&&ridge>.82)b.set(x+i,h+1,z+k,Catalog.CUP_SKIN);
            }
        }
        // A branch over the approach used by the large hammerbeaks.
        b.fill(-23,-54,-47,-22,-39,-46,JUNGLE_WOOD);
        b.line(-23,-41,-47,-16,-40,-46,1,JUNGLE_WOOD.getDefaultState());
        b.set(-16,-38,-46,Catalog.NEST.getDefaultState().with(CavePlant.RIPE,true));
        b.fill(-21,-49,-47,-21,-40,-47,AIR);
        b.fill(-21,-50,-46,-21,-42,-46,Catalog.ROPE);
        b.set(-21,-41,-46,JUNGLE_WOOD);
    }

    /** Keep both the water and the void underneath the lake. A second
     * continuous sheet closes the jagged edge, including across chunk seams. */
    private static void suspendedSea(SiteBuilder b,long seed){
        b.grotto(0,-155,-57,40,48,34,3,seed+81);
        for(int x=max(-36,b.left);x<=min(36,b.right);x++)
            for(int z=max(-88,b.front);z<=min(-30,b.back);z++){
                double d=hypot(x*.78,z+59)+1.5*Noise.n(seed,x*.13,z*.11);
                if(d>27)continue;
                int depth=1+(int)floor(7*sqrt(max(0,1-d*d/625)));
                int edge=-133-depth;
                b.fill(x,-155,z,x,-126,z,AIR);
                b.fill(x,edge-1,z,x,edge,z,Catalog.FLOE);
                if(d<21)b.fill(x,edge+1,z,x,-134,z,WATER);
                else b.fill(x,edge+1,z,x,-133,z,PACKED_ICE);

                double seam=Noise.n(seed-581,x*.075,z*.106);
                double fluting=Noise.n(seed+927,x*.305,z*.275);
                // Open leads between fractured plates, with a solid strip
                // running from the survey point to the long axis of the lens.
                if(d<21){
                    double fracture=Noise.n(seed+4565,x*.11,z*.122);
                    double spine=1+2.1*sin((z+65)*.235)+seam;
                    boolean path=z>=-70&&(x==1||abs(x-spine)<2.32+fracture);
                    double sheet=fracture+.64*seam+.3*fluting+.24*cos(z*.43+x*.28);
                    if(path||d>=18.8||sheet>.19){
                        b.set(x,-133,z,path||sheet>.48||d>19.6?PACKED_ICE:Catalog.FLOE);
                        if(!path&&d>18&&seam>.21)b.set(x,-132,z,SNOW_BLOCK);
                    }
                }
                if(d<19&&abs(x)>4&&abs(seam)<.11&&(Noise.hash(seed+64,x,5,z)&7)==0)
                    b.set(x,edge,z,SEA_LANTERN);

                // The eroded front lip is thin. At the back, exposed ribs of
                // dark stone disappear into banded ice and a broken white shelf.
                double bank=min(1,max(0,(-z-51)/25.0));
                if(d>15.8&&bank>0){
                    double rise=Noise.n(seed+4871,x*.115,z*.124)+.39*cos(x*.35+z*.18);
                    double buttress=max(0,.73-abs(sin(x*.149+1.9*seam+z*.082)))*bank;
                    double lip=min(1,(d-15.8)*.3);
                    int h=(int)floor(lip*bank*((d-15)*1.12+rise*6+buttress*17+fluting*3));
                    if(h>0){
                        h=min(h,27);
                        b.fill(x,-132,z,x,-133+h+1,z,AIR);
                        for(int y=0;y<=h;y++){
                            int stripe=Math.floorMod(y+(int)floor(2*seam+.7*cos(x*.33)),7);
                            Block crust;
                            if(y>=h-(seam>.12?1:0))crust=SNOW_BLOCK;
                            else if(y>=h-2)crust=PACKED_ICE;
                            else if((buttress>.39||rise<-.42)&&h>8&&y<h-3&&stripe>=2)
                                crust=stripe==2?DEEPSLATE:BASALT;
                            else if(stripe<=1)crust=PACKED_ICE;
                            else if(fluting>.27&&stripe>=4)crust=Catalog.FLOE;
                            else crust=BLUE_ICE;
                            b.set(x,-133+y,z,crust);
                        }
                        if(h>5&&abs(seam)<.1&&fluting>.1)b.set(x,-132,z,SEA_LANTERN);
                    }
                    if(rise>.32||buttress>.36){
                        int length=min(13,2+(int)floor((rise+buttress)*7+fluting*2));
                        b.fill(x,edge-length,z,x,edge-2,z,fluting>.13?PACKED_ICE:BLUE_ICE);
                        b.set(x,edge-length-1,z,Catalog.FLOE);
                    }
                }
                if(d>21&&z>-58&&abs(x)>8&&seam+fluting*.48>.33){
                    b.fill(x,edge-4,z,x,edge-2,z,PACKED_ICE);
                    if(fluting>.44)b.set(x,edge-5,z,Catalog.FLOE);
                }
            }
        // One naturally open lead beside the main ice sheet has enough
        // sky above the water to cast from the scalloped, solid lip.
        for(int x=max(-14,b.left);x<=min(1,b.right);x++)for(int z=max(-59,b.front);z<=min(-49,b.back);z++){
            double r=hypot((x+9)*.94,z+54)+.45*cos(.92*x+z*.37);
            if(r>5.25&&!(x>=-5&&abs(z+54)<=1))continue;
            b.fill(x,-132,z,x,-129,z,AIR);
            b.set(x,-133,z,r<3.6&&x<=-6?WATER:r<4.3?Catalog.FLOE:PACKED_ICE);
            if(r<4.7)b.fill(x,-137,z,x,-134,z,WATER);
            if(x== -12&&z==-57||x== -7&&z== -58)b.set(x,-133,z,SEA_LANTERN);
        }
        // Broken bones lie in the side shelf instead of forming stacks of
        // identical bony fins above the swimmer's head.
        for(int i=0;i<4;i++){
            int z=-52+i*2,y=-141+i;
            b.line(25-i,y-4,z,24-i,y,z+1,0,BONE_BLOCK.getDefaultState());
            b.line(24-i,y,z+1,20-i,y+1,z+1,0,BONE_BLOCK.getDefaultState());
        }
    }

    private static void lake(SiteBuilder b,long seed){
        if(b.intersects(-45,-96,45,-18))suspendedSea(b,seed);
        if(b.intersects(40,-26,94,26)){
            b.grotto(68,-171,0,24,20,20,3,seed+845);
            for(int x=max(44,b.left);x<=min(91,b.right);x++)
                for(int z=max(-22,b.front);z<=min(22,b.back);z++){
                    double d=hypot((x-68)*.85,z);
                    if(d>19)continue;
                    int y=-170+(int)round(1.1*cos(z*.33)+1.4*sin(x*.37));
                    b.fill(x,-176,z,x,y,z,SANDSTONE);
                    b.set(x,y,z,d<5?Catalog.SCOUR:SMOOTH_SANDSTONE);
                    b.fill(x,y+1,z,x,y+5,z,AIR);
                    if(d>14 && (Noise.hash(seed,x,5,z)&15)==2)
                        b.set(x,y+1,z,BONE_BLOCK);
                }
        }
    }

    private static void springs(SiteBuilder b,long seed){
        if(b.intersects(31,-36,93,28)) {
            b.grotto(60,-226,-5,30,22,28,5,seed+389);
            for(int x=max(32,b.left);x<=min(88,b.right);x++)
                for(int z=max(-30,b.front);z<=min(21,b.back);z++){
                    double d=hypot(x-60,z+5)+1.75*Noise.n(seed+713,x*.21,z*.16);
                    if(d>24)continue;
                    int y=-225+(int)floor(max(0,d-14)*.4);
                    double a=hypot(x-66,z+8);
                    double m=hypot((x-49)*1.23,z+1)+.85*Noise.n(seed+17,x*.37,z*.36);
                    b.fill(x,y-10+(int)(.27*d),z,x,y-1,z,RED_SANDSTONE);
                    b.fill(x,y+1,z,x,y+7,z,AIR);
                    b.set(x,y,z,a<5?WATER:m<4?Catalog.MIMIC:Catalog.TERRACE);
                    if(a<=4)b.set(x,y-1,z,a<2?Catalog.STEAM:Catalog.TERRACE);
                    if(m<4){
                        double mineral=Noise.n(seed+667,x*.39,z*.39);
                        b.set(x,y-1,z,mineral>.46?CALCITE:mineral>.19?BONE_BLOCK:
                                mineral<-.45?TUFF:LIGHT_GRAY_TERRACOTTA);
                    }
                    // Bands of salt and iron follow the edge of the springs.
                    long h=Noise.hash(seed+65,x,6,z);
                    double ripples=Noise.n(seed+15,x*.32,z*.26);
                    double ring=min(a-5,m-4)+1.24*ripples;
                    if(a>=5&&m>=4){
                        if(ring<1.07)b.set(x,y,z,ring<.32?CALCITE:SMOOTH_SANDSTONE);
                        else if(ring<1.7)b.set(x,y,z,ripples<0?ORANGE_TERRACOTTA:YELLOW_TERRACOTTA);
                        else if(ring<2.5&&ripples>.4)b.set(x,y,z,WHITE_TERRACOTTA);
                        else if((h&15)==0)b.set(x,y,z,Catalog.IRON_RAIN);
                        if(d>15&&z<=3&&ripples>.18) {
                            int height=(int)floor((d-14)*(.25+ripples*.8));
                            if(height>=1){
                                b.fill(x,y,z,x,y+height-1,z,(h&1)==0?RED_TERRACOTTA:ORANGE_TERRACOTTA);
                                b.set(x,y+height,z,(h&15)==0?Catalog.IRON_RAIN:Catalog.TERRACE);
                                if(height>=3&&(h&7)==0)b.set(x,y+height+1,z,CALCITE);
                            }
                        }
                    }
                }
            SpringRuins.build(b,seed);
            b.set(72,-224,-9,Catalog.THERMAL.getDefaultState().with(CavePlant.RIPE,true));
            b.set(65,-224,-14,Catalog.THERMAL.getDefaultState().with(CavePlant.RIPE,true));
        }
        if(b.intersects(-96,-30,-30,32)){
            b.grotto(-63,-277,0,25,18,24,4,seed+726);
            for(int x=max(-87,b.left);x<=min(-39,b.right);x++)for(int z=max(-20,b.front);z<=min(20,b.back);z++){
                double d=hypot((x+63)*.82,z);
                if(d>18)continue;
                b.fill(x,-283+(int)(d/7),z,x,-278,z,CUT_RED_SANDSTONE);
                b.set(x,-277,z,d<12?RED_TERRACOTTA:SMOOTH_SANDSTONE);
                b.fill(x,-276,z,x,-269,z,AIR);
            }
            // A deep delvers' encampment, preserved before the last descent.
            for(int side:new int[]{-1,1}){
                int x=-63+side*8;
                b.fill(x-4,-277,-6,x+4,-277,6,DARK_OAK_PLANKS);
                for(int j=-4;j<=4;j++) {
                    int y=-270-abs(j);
                    b.fill(x+j,y,-6,x+j,y,6,j%3==0?BROWN_WOOL:LIGHT_GRAY_WOOL);
                    b.fill(x+j,-276,5,x+j,y-1,5,GRAY_WOOL);
                }
                for(int z:new int[]{-6,6}){
                    b.fill(x,-276,z,x,-269,z,DARK_OAK_LOG);
                    b.line(x,-270,z,x+side*6,-277,z,0,OAK_PLANKS.getDefaultState());
                }
                b.set(x,-276,3,SHROOMLIGHT);b.set(x+1,-276,1,CRAFTING_TABLE);
            }
            // Ribs of woven fabric hold up the tents and leave the front
            // flap open. A cooled hearth marks the sheltered side.
            for(int u:new int[]{-71,-55}) {
                for(int z:new int[]{-6,-2,3}){
                    b.line(u,-270,z,u-4,-274,z,0,SPRUCE_WOOD.getDefaultState());
                    b.line(u,-270,z,u+4,-274,z,0,SPRUCE_WOOD.getDefaultState());
                }
                b.fill(u,-270,-6,u,-270,6,DARK_OAK_WOOD);
                b.fill(u-1,-276,1,u,-276,2,BROWN_CARPET);
                b.fill(u+2,-276,-4,u+2,-276,2,RED_CARPET);
                b.set(u-2,-276,4,BOOKSHELF);
                b.set(u-2,-275,4,FLOWER_POT);
                b.set(u-3,-276,-1,RED_WOOL);
                b.set(u-3,-275,-1,GRAY_CARPET);
                b.set(u-1,-276,-5,Catalog.STONE_LIGHT);
            }
            b.set(-66,-276,-3,SMOOTH_STONE_SLAB);
            b.set(-64,-276,-3,STONE_SLAB);
            b.set(-65,-276,-4,ANDESITE_SLAB);
            b.set(-65,-276,-2,ANDESITE_SLAB);
            b.set(-65,-277,-3,BASALT);
            b.set(-62,-276,-4,MUD_BRICKS);
            b.set(-61,-276,-4,CUT_COPPER);
            b.set(-62,-275,-4,Catalog.STONE_LIGHT);
            b.fill(-66,-277,-1,-60,-277,1,DARK_OAK_PLANKS);
            b.set(-63,-276,0,Catalog.CASE);
            b.set(-62,-276,0,Catalog.LAMP);
            b.set(-64,-276,0,Catalog.BENCH);
            b.fill(-63,-289,8,-63,-267,8,Catalog.ROPE);
            b.set(-63,-266,8,Catalog.LOG);
            b.fill(-64,-291,9,-62,-274,10,AIR);
            // Torn bivouac, a short walk from the rope. At the edge of the
            // terrace stands one traveller's pack (MemoryItem.pack).
            b.fill(-60,-278,9,-51,-277,14,SMOOTH_SANDSTONE);
            b.fill(-60,-276,9,-51,-272,14,AIR);
            b.fill(-59,-277,10,-55,-277,10,CUT_RED_SANDSTONE);
            b.line(-58,-277,14,-58,-272,14,0,SPRUCE_WOOD.getDefaultState());
            b.line(-58,-272,14,-52,-275,14,0,RED_WOOL.getDefaultState());
            b.line(-58,-272,13,-55,-274,11,0,ORANGE_WOOL.getDefaultState());
            b.fill(-56,-276,12,-56,-276,14,GRAY_CARPET);
            b.set(-58,-276,13,Catalog.STONE_LIGHT);
            b.set(-57,-276,13,BONE_BLOCK);
            b.set(-56,-276,13,BONE_BLOCK);
            b.set(-55,-276,13,BROWN_CARPET);
            b.set(-54,-276,12,Catalog.CASE);
            b.set(-53,-276,12,SPRUCE_SLAB);
        }
    }

    static void spiral(SiteBuilder b,long seed) {
        if(!b.intersects(-93,-98,91,11))return;
        // Reconstruct only the samples that can reach this chunk. First carve
        // all headroom, then grow the ribs, then lay the continuous inner path.
        int[] path=new int[256];
        for(int pass=0;pass<3;pass++)for(int i=0;i<=Transect.LAST_STEP;i++) {
            int x=Transect.spiralX(i),z=Transect.spiralZ(i),h=Transect.spiralY(i);
            int r=pass==2?3:pass==1?17:7;
            if(!b.intersects(x-r,z-r,x+r,z+r))continue;
            if(pass==0) {
                b.disc(x,h+11,z,5,AIR.getDefaultState());
                b.fill(x-5,h+1,z-5,x+5,h+10,z+5,AIR);
            }else if(pass==1){
                if(i%8!=0)continue;
                double a=.12+(PI-.24)*i/Transect.LAST_STEP;
                int dx=(int)round(-cos(a)*7), dz=(int)round(-sin(a)*7);
                for(int sign:new int[]{-1,1}){
                    int u=x+sign*dx,v=z+sign*dz;
                    int p=x+sign*(int)round(-cos(a)*12),q=z+sign*(int)round(-sin(a)*12);
                    int top=h+7+(int)((Noise.hash(seed+121,x,7,z)>>>4)&7);
                    var bone=Catalog.RIB.getDefaultState();
                    b.line(x,h-6,z,u,h-3,v,1,bone);
                    b.line(u,h-3,v,p,h+4,q,1,bone);
                    b.line(p,h+4,q,u,top,v,1,bone);
                    b.line(u,top,v,x+sign*dx/2,top+2,z+sign*dz/2,0,bone);
                    b.set(u,top-1,v,Catalog.ORGAN);
                    if(i%24==0)b.line(u,top-1,v,x,top+2,z,1,Catalog.VEIN.getDefaultState());
                }
            }else {
                // Let the nearest centre line sample own a column, with the
                // earliest sample winning ties. Later discs cannot shave the
                // tread off a step, including along a chunk seam.
                for(int u=max(b.left,x-3);u<=min(b.right,x+3);u++)
                    for(int v=max(b.front,z-3);v<=min(b.back,z+3);v++){
                        int d=(x-u)*(x-u)+(z-v)*(z-v);
                        if(d>11)continue;
                        int slot=(u-b.left)*16+v-b.front;
                        int code=(d<<9)+i+1;
                        if(path[slot]==0||code<path[slot])path[slot]=code;
                    }
            }
        }
        LightTide.build(b,seed);
        Whorl.weave(b,seed);
        for(int slot=0;slot<path.length;slot++)if(path[slot]!=0){
            int i=(path[slot]&511)-1;
            int x=b.left+(slot>>4),z=b.front+(slot&15);
            int h=Transect.spiralY(i);
            if(path[slot]>=512 && Whorl.crossing(x,z))h=Whorl.shelf(x);
            if(path[slot]>=512)h=LightTide.aisle(x,z,h);
            b.fill(x,h-3,z,x,h-2,z,Catalog.VEIN);
            b.set(x,h-1,z,Catalog.RIB);
            b.set(x,h,z,i%11==0 && path[slot]<512?Catalog.ORGAN:i%8==0?Catalog.RIB:Catalog.VEIN);
            b.fill(x,h+1,z,x,h+5,z,AIR);
        }
    }
}
