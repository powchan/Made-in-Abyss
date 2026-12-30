package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import net.minecraft.block.Block;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/** The inhabited edge of Orth, on the Abyss side. No Overworld generation,
 * shop, free supplies, progression requirement or automated gate placement. */
final class Orth {
    private Orth(){}
    // Inclusive end of the lookout clearing. Both the placement test and
    // the actual clear operation have to cover the last row.
    static final int LOOKOUT_END=-39;
    private static final Block[] PLASTER={WHITE_TERRACOTTA,SMOOTH_SANDSTONE,CALCITE,STONE_BRICKS,BRICKS};
    private static final Block[] ROOF={OXIDIZED_CUT_COPPER,WEATHERED_CUT_COPPER,RED_TERRACOTTA,
            DEEPSLATE_TILES,DARK_PRISMARINE,CUT_COPPER};
    static void build(SiteBuilder b,long seed){
        if(!b.intersects(-88,-138,88,-31))return;
        // The inner street bends round the rim. Preserve an open spine for
        // the overlook, the waterworks and the steps to the highest street.
        for(int x=max(-82,b.left);x<=min(82,b.right);x++){
            int lip=lip(x);
            long v=Noise.hash(seed+523,x/5,1,0);
            for(int z=max(lip-48,b.front);z<=min(b.back,lip);z++) {
                int dist=lip-z, t=min(2,dist/16), y=253+6*t;
                int aisle=abs(x)%36;
                boolean stairs=aisle<=2||aisle>=34;
                if(stairs && t<2)y+=max(0,dist%16-9);
                int bottom=dist<4?229+(int)(v&7)-dist:239;
                boolean ledge=dist==0 || dist==16 || dist==32;
                b.fill(x,bottom,z,x,y-1,z,ledge?ANDESITE:TUFF);
                if(ledge){
                    for(int h=bottom;h<y;h++){
                        b.set(x,h,z,(abs(x)%7<=1||h%7==0)?STONE_BRICKS:h%3==0?MOSSY_STONE_BRICKS:ANDESITE);
                        if(aisle>2&&aisle<34&&h==y-3&&abs(x)%9==4)b.set(x,h,z,OXIDIZED_COPPER);
                    }
                    if(dist==0&&abs(x)>9&&abs(x)%7<=1)b.fill(x,bottom-6,z+1,x,252,z+1,ANDESITE);
                }
                b.fill(x,y+1,z,x,284,z,AIR);
                b.set(x,y,z,stairs?SMOOTH_STONE:dist%16==1?WAXED_OXIDIZED_COPPER:
                        (Noise.hash(seed,x,0,z)&7)==0?MOSSY_COBBLESTONE:STONE_BRICKS);
                if(dist==0 && abs(x)>9 && !stairs){
                    b.set(x,y+1,z,COBBLESTONE_WALL);
                    if(x%7==0){
                        b.set(x,y+2,z,DARK_OAK_LOG);b.set(x,y+3,z,Catalog.LAMP);
                        b.set(x,y+4,z,OXIDIZED_CUT_COPPER_SLAB);
                    }
                }
            }
        }
        for(int t=0;t<3;t++)for(int sign:new int[]{-1,1})for(int q=0;q<2;q++){
            for(int lane=0;lane<3;lane++) {
                int cx=sign*(8+lane*10+36*q);
                if(t==0&&abs(cx)<13||t==2&&cx==-8)continue;
                house(b,seed,cx,t,sign);
            }
        }
        FossilGrove.cutBank(b,seed);
        waterworks(b);
        lookout(b);
        switchback(b,seed);
        seam(b,seed);
        FossilGrove.build(b,seed);
        RimWalk.build(b,seed);
        StoneSteps.build(b,seed);
        b.fill(-2,253,-88,2,253,-71,STONE_BRICKS);
        b.fill(-2,254,-88,2,257,-71,AIR);
        b.set(-2,254,-78,Catalog.RIM_SEAL);
    }
    static int lip(int x){return -77+(int)floor((double)x*x/191);}
    private static void house(SiteBuilder b,long seed,int x,int t,int side){
        int z=lip(x)-t*16-10;
        if(!b.intersects(x-6,z-7,x+6,z+7))return;
        long h=Noise.hash(seed+605,x,t,41);
        int y=253+t*6;
        int storeys=1+(int)((h>>>7)%((t==2)?2:3));
        int top=y+4*storeys;
        Block wall=PLASTER[(int)((h>>>14)%PLASTER.length)];
        Block roof=ROOF[(int)((h>>>4)%ROOF.length)];
        Block beam=(h&1)==0?SPRUCE_LOG:DARK_OAK_LOG;
        // A building sits on its own stepped stone plinth where the road bends.
        b.fill(x-4,y-3,z-4,x+4,y,z+4,STONE_BRICKS);
        b.fill(x-4,y+1,z-4,x+4,top,z+4,wall);
        b.fill(x-3,y+1,z-3,x+3,top,z+3,AIR);
        for(int k=storeys-1;k>=0;k--){
            int level=y+k*4;
            b.fill(x-4,level,z-4,x+4,level,z+4,SPRUCE_PLANKS);
            for(int s:new int[]{1,-1}){
                for(int i=-4;i<=4;i+=4)b.fill(x+i,level,z+s*4,x+i,level+4,z+s*4,beam);
                for(int offset:new int[]{-3,1}){
                    int tx=x+offset;
                    Block glass=(((h>>>16)+k+offset)&4)==0?CYAN_STAINED_GLASS:LIGHT_BLUE_STAINED_GLASS;
                    b.fill(tx,level+2,z+4*s,tx+1,level+3,z+4*s,glass);
                    b.fill(tx,level+2,z+3*s,tx+1,level+3,z+3*s,AIR);
                }
                b.fill(x+s*4,level+2,z-1,x+s*4,level+3,z+1,LIGHT_BLUE_STAINED_GLASS);
                if(k>0){
                    b.fill(x-4,level,z+5,x+4,level,z+5,SPRUCE_SLAB);
                    b.fill(x+3*s,level-1,z+5,x+3*s,level,z+5,beam);
                }
            }
            if(k<storeys-1){
                for(int j=0;j<4;j++){
                    b.set(x-2+j,level+j+1,z-2,SPRUCE_PLANKS);
                    b.fill(x-2+j,level+j+2,z-2,x-2+j,level+j+4,z-2,AIR);
                }
            }
            b.set(x+3,level+3,z-3,Catalog.STONE_LIGHT.getDefaultState()
                    .with(dev.deepwell.explore.VibrationLamp.ON,true));
            // The crowded streets cook without exposed fires. Homes contain
            // working fixtures but never a chest, meal, or required stop.
            if(k==0){
                b.set(x-3,level+1,z+1,Catalog.HEATER);
                b.set(x-3,level+2,z+1,Catalog.POT);
                b.fill(x-3,level+1,z-1,x-3,level+1,z,SMOOTH_STONE);
                b.set(x-3,level+2,z-1,BRICK_SLAB);
            } else {
                b.fill(x-3,level+1,z+2,x-1,level+1,z+2,SPRUCE_SLAB);
                b.set(x-3,level+1,z,BOOKSHELF);
            }
            if((h&8)==0)b.set(x+3,level+1,z+2,DARK_OAK_SLAB);
        }
        // Open door, shaded awning, overhanging eaves and an attic vent.
        b.fill(x,y+1,z+4,x,y+2,z+4,AIR);
        b.fill(x-2,y+3,z+5,x+2,y+3,z+6,side<0?RED_WOOL:CYAN_WOOL);
        for(int i=-5;i<=5;i++){
            int a=4-abs(i);
            if(a>=0){
                b.fill(x+i,top,z-4,x+i,top+a,z+4,wall);
                if(a>1)b.fill(x+i,top+1,z-3,x+i,top+a-1,z+3,AIR);
            }
            b.fill(x+i,top+a+1,z-5,x+i,top+a+1,z+5,roof);
            if(i==0)b.fill(x,top+5,z-5,x,top+5,z+5,DARK_OAK_PLANKS);
        }
        b.fill(x-1,top+1,z+4,x+1,top+2,z+4,OXIDIZED_COPPER);
        b.set(x,top+2,z+4,Catalog.LAMP);
        b.fill(x+3*side,top+1,z-1,x+3*side,top+6,z-1,BRICKS);
        b.set(x+3*side,top+7,z-1,BRICK_SLAB);
    }

    private static void waterworks(SiteBuilder b){
        if(!b.intersects(-38,-79,-9,-42))return;
        // Sealed channels, built from local sources. No fluid ticks descend
        // into the shaft when an adjoining chunk is populated.
        b.fill(-32,232,-73,-14,250,-68,STONE_BRICKS);
        b.fill(-26,252,-74,-20,253,-66,DARK_PRISMARINE);
        b.fill(-25,253,-73,-21,253,-67,WATER);
        b.fill(-27,232,-67,-19,233,-61,DARK_PRISMARINE);
        b.fill(-26,233,-66,-20,233,-62,WATER);
        b.fill(-26,234,-68,-20,253,-66,OXIDIZED_COPPER);
        b.fill(-25,234,-67,-21,253,-67,WATER);
        b.fill(-25,234,-66,-21,252,-66,LIGHT_BLUE_STAINED_GLASS);
        b.fill(-25,253,-66,-21,253,-66,CUT_COPPER);
        // Two concentric timber rims and the paddles overlap the flume.
        for(int i=0;i<96;i++){
            double a=i*PI/48;
            int x=-23+(int)round(8*cos(a)),y=243+(int)round(8*sin(a));
            b.set(x,y,-64,SPRUCE_PLANKS);
            b.set(x,y,-61,SPRUCE_PLANKS);
            if(i%8==0){
                b.fill(x,y,-64,x,y,-61,STRIPPED_DARK_OAK_WOOD);
                b.line(-23,243,-61,x,y,-61,0,DARK_OAK_WOOD.getDefaultState());
                b.line(-23,243,-64,x,y,-64,0,DARK_OAK_WOOD.getDefaultState());
                b.set(x,y,-60,CUT_COPPER);
            }
        }
        for(int z:new int[]{-65,-59}){
            b.line(-29,230,z,-23,243,z,1,STRIPPED_SPRUCE_WOOD.getDefaultState());
            b.line(-17,230,z,-23,243,z,1,STRIPPED_SPRUCE_WOOD.getDefaultState());
        }
        b.fill(-24,242,-66,-22,244,-58,OXIDIZED_COPPER);
        b.set(-23,243,-57,Catalog.LAMP);
    }
    // The hoist itself is stationary. A climber can keep walking straight
    // from the quay into the rope, descend, turn around and step onto rock.
    private static void ladderway(SiteBuilder b){
        var along=b.rail(true);
        var across=b.rail(false);
        for(int s:new int[]{-1,1}){
            b.fill(8*s,254,-76,8*s,254,-64,along);
            b.fill(min(2*s,7*s),254,-64,max(2*s,7*s),254,-64,across);
            b.fill(2*s,231,-56,2*s,264,-56,CHAIN);
            b.set(2*s,254,-64,DARK_OAK_LOG);
            b.set(2*s,255,-64,Catalog.LAMP);
            b.fill(2*s,253,-63,2*s,253,-57,STRIPPED_SPRUCE_WOOD);
            b.fill(2*s,254,-63,2*s,254,-57,along);
            b.fill(s,237,-56,s,255,-56,STRIPPED_SPRUCE_WOOD);
            b.fill(s,254,-56,s,256,-55,WAXED_OXIDIZED_COPPER);
            b.set(s,257,-56,Catalog.LAMP);
        }
        b.fill(-1,253,-63,1,253,-57,SPRUCE_PLANKS);
        b.fill(-1,254,-63,1,257,-57,AIR);
        b.fill(-7,264,-57,7,265,-55,DARK_OAK_WOOD);
        b.fill(-3,230,-59,3,230,-53,SPRUCE_PLANKS);
        b.fill(-3,237,-59,3,237,-53,DARK_OAK_PLANKS);
        for(int i:new int[]{-3,3})for(int j:new int[]{-3,3})
            b.fill(i,230,j-56,i,237,j-56,STRIPPED_SPRUCE_WOOD);
        b.fill(-2,231,-59,2,231,-59,across);
        b.fill(-2,231,-53,2,231,-53,across);
        b.fill(-3,231,-58,-3,231,-54,along);
        b.fill(3,231,-55,3,231,-54,along);
        b.fill(0,231,-55,0,255,-55,STRIPPED_DARK_OAK_WOOD);
        b.fill(-1,256,-56,1,256,-56,STRIPPED_DARK_OAK_WOOD);
        b.fill(0,257,-56,0,263,-56,CHAIN);
        b.fill(0,231,-56,0,255,-56,Catalog.ROPE);
        b.set(2,235,-58,Catalog.LAMP);
    }
    // The first switchback ends on a grassy shelf. From here the player
    // chooses their own route. No extra gate or automatic descent.
    private static void switchback(SiteBuilder b,long seed) {
        if(!b.intersects(4,-67,42,-33))return;
        for(int u=max(4,b.left);u<=min(31,b.right);u++) {
            int z=Transect.hoistV(u), y=Transect.hoistY(u);
            for(int v=z-3;v<=z+3;v++) {
                long h=Noise.hash(seed,u,y,v);
                boolean edge=abs(v-z)==3;
                int drop=abs(v-z)==3?1:abs(v-z)==2?3:5;
                b.fill(u,y-drop-(int)(h&3),v,u,y-1,v,TUFF);
                b.fill(u,y+1,v,u,y+(u<=12?10:5),v,AIR);
                b.set(u,y,v,u<=8?SPRUCE_PLANKS:edge?MOSS_BLOCK:
                        (h&7)==2?GRAVEL:(h&2)==0?ANDESITE:MOSSY_COBBLESTONE);
                if(edge){
                    if(v>z)b.fill(u,y,v,u,y+1,v,COBBLESTONE);
                    else if(u%6==1) {
                        b.fill(u,y,v,u,y+1,v,STRIPPED_SPRUCE_WOOD);
                        b.set(u,y+2,v,Catalog.LAMP);
                    }else if((h&7)==0)b.set(u,y+1,v,FERN);
                }
                if(u>11 && v==z+3 && u%9!=2) {
                    // Broken windows in the cliff open onto the main chasm.
                    for(int k=1;k<=7;k++)b.fill(u,y+2,v+k,u,y+5,v+k,AIR);
                }
            }
        }
        for(int x=max(b.left,26);x<=min(b.right,42);x++)
            for(int z=max(b.front,-53);z<=min(b.back,-33);z++) {
                double r=hypot((x-34)*1.05,(z+43)*.85);
                if(r>7.8+Noise.n(seed+148,x*.29,z*.29) || x<=31&&z<=Transect.hoistV(x)+3)continue;
                int y=Transect.hoistY(31);
                long h=Noise.hash(seed,x,2,z);
                b.fill(x,y-9+(int)(r*.65),z,x,y-1,z,TUFF);
                b.set(x,y,z,(h&15)<4?ROOTED_DIRT:MOSS_BLOCK);
                b.fill(x,y+1,z,x,y+6,z,AIR);
                if((h&15)==8 && x>32)b.set(x,y+1,z,FERN);
                if(x>34&&z<=-44&&(h&31)==19)b.set(x,y+1,z,AZALEA);
            }
    }
    /** A seam at the level of the bottom of the hoist. The first trip
     * can end here without breaking into a house or descending the stair. */
    private static void seam(SiteBuilder b,long seed) {
        if(!b.intersects(4,-74,22,-58))return;
        for(int u=max(4,b.left);u<=min(22,b.right);u++)
            for(int v=max(-74,b.front);v<=min(-58,b.back);v++){
                long h=Noise.hash(seed+264,u,0,v);
                double r=hypot((u-13)*.84,v+65);
                boolean neck=u>=5&&u<=9&&v>=-65;
                if(!neck&&(v>=-59||r>7.25+Noise.n(seed+137,u*.28,v*.21)))continue;
                // The little timber bridge turns into a receding bank of roots.
                boolean path=neck&&v>=-62;
                int level=230;
                int wall=path?0:r>6.5?2:r>5.6?1:0;
                if(neck)wall=0;
                b.fill(u,level-6+(int)(r*.53),v,u,level-1,v,(h&7)==0?ANDESITE:TUFF);
                b.set(u,level,v,path?SPRUCE_PLANKS:(h&15)<6?ROOTED_DIRT:(h&31)==22?COARSE_DIRT:MOSS_BLOCK);
                b.fill(u,level+1,v,u,level+6,v,AIR);
                if(v<=-61){
                    int roof=238-(int)(r*.43)+(int)((h>>>6)&1);
                    b.fill(u,roof,v,u,240,v,(h&15)==5?TUFF:ROOTED_DIRT);
                    if((h&7)==0)b.set(u,roof-1,v,HANGING_ROOTS);
                }
                if(wall!=0&&!neck) {
                    b.fill(u,231,v,u,230+wall,v,(h&15)==0?CALCITE:(h&7)==2?MOSS_BLOCK:ANDESITE);
                    if((h&15)==5)b.set(u,231+wall,v,FERN);
                }
                if(!path&&!neck&&wall==0&&r>3.75&&(h&31)==3)b.set(u,231,v,AZALEA);
            }
        for(int u:new int[]{5,9}){
            b.fill(u,231,-62,u,231,-60,b.rail(true));
            b.fill(u,228,-60,u,232,-60,STRIPPED_SPRUCE_WOOD);
            b.set(u,233,-60,Catalog.LAMP);
        }
        // A weathered cut at eye height. The first compass chart still
        // calls for a pickaxe and brushing an actual deposit to completion.
        for(int i=0;i<4;i++){
            int v=-67+i;
            b.fill(18,228,v,19,232+(i&1),v,TUFF);
            b.fill(20,229,v,20,231,v,ANDESITE);
            b.set(18,233+(i&1),v,MOSS_BLOCK);
        }
        b.fill(18,232,-65,18,233,-65,AIR);
        b.set(18,232,-66,dev.deepwell.Content.ECHO_ORE);
        b.set(18,231,-65,dev.deepwell.Content.ECHO_ORE);
        for(boolean moon:new boolean[]{false,true}) {
            int u=Transect.seamU(moon),v=Transect.seamV(seed,moon);
            b.fill(u,228,v,u,229,v,ROOTED_DIRT);
            b.set(u,230,v,Catalog.bed(Stratum.RIM).getDefaultState()
                    .with(dev.deepwell.explore.DigBlock.MOON,moon));
            b.fill(u,231,v,u,233,v,AIR);
        }
    }
    private static void lookout(SiteBuilder b){
        if(!b.intersects(-15,-130,15,LOOKOUT_END))return;
        // An open promenade and a slung prospecting cage above the cliff.
        b.fill(-8,251,-81,8,253,-64,SPRUCE_PLANKS);
        b.fill(-8,254,-81,8,269,-64,AIR);
        for(int z=-63;z<=LOOKOUT_END;z++){
            int width=z<=-56?8:z<=-49?7:6;
            b.fill(-width,225+abs(z+56)/2,z,width,271,z,AIR);
        }
        for(int x:new int[]{-7,7}){
            b.line(x,232,-78,x,251,-64,1,DARK_OAK_WOOD.getDefaultState());
            b.fill(x-1,250,-68,x+1,264,-66,STRIPPED_DARK_OAK_WOOD);
            b.fill(x,263,-75,x,265,-54,DARK_OAK_WOOD);
            b.line(x,254,-67,x,264,-55,0,SPRUCE_WOOD.getDefaultState());
            b.set(x,261,-65,Catalog.LAMP);
        }
        b.fill(-7,264,-68,7,265,-66,SPRUCE_WOOD);
        ladderway(b);
        // Above the uppermost terrace, the belfry can be seen from the shaft.
        b.fill(-13,263,-124,-3,267,-114,STONE_BRICKS);
        b.fill(-12,267,-123,-4,277,-115,WHITE_TERRACOTTA);
        for(int s:new int[]{-1,1}){
            b.fill(-8+s*3,267,-114,-8+s*3,278,-114,BRICKS);
            b.fill(-8+s*3,267,-124,-8+s*3,278,-124,BRICKS);
        }
        b.fill(-10,270,-123,-6,275,-115,AIR);
        b.fill(-12,270,-121,-4,275,-117,AIR);
        for(int j=0;j<5;j++)b.disc(-8,277+j,-119,6-j,OXIDIZED_CUT_COPPER.getDefaultState());
        b.fill(-8,271,-119,-8,284,-119,CHAIN);
        b.disc(-8,271,-119,2,EXPOSED_COPPER.getDefaultState());
        b.fill(-9,272,-120,-7,274,-118,CUT_COPPER);
        b.set(-8,285,-119,Catalog.LAMP);
    }
}
