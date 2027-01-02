package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/**
 * A second, lower street under the front of the village. It fits between
 * the existing eye chamber, entrance collar and the hollow of the shell.
 * Local coordinates follow the same quarter turns as the inn and workshop.
 */
public final class UnderMarket {
    private UnderMarket(){}
    public static final int FLOOR=-16;
    public static final int FEET=FLOOR+1;
    private static final int[] BAY={-12,0,12};

    // The shell in beta.6 has no lower membrane. Its marker column is always
    // in the same chunk as this buried joint, even at a chunk boundary.
    public static boolean exists(ServerWorld world,Landmark site){
        var joint=site.point(0,FLOOR-2,3);
        var chunk=world.getChunkManager().getWorldChunk(joint.getX()>>4,joint.getZ()>>4);
        return chunk!=null && chunk.getBlockState(joint).isOf(GILDED_BLACKSTONE)
                && chunk.getBlockState(joint.up()).isOf(WAXED_OXIDIZED_COPPER);
    }
    public static BlockPos rack(Landmark site,int house){
        int i=house-1;
        return site.point(BAY[i%3],FEET,i<3?-10:-2);
    }
    static boolean contains(int u,int h,int v){
        if(h<FEET||h>0)return false;
        int x=abs(u);
        if(v>=-17&&v<=-15&&x>=5&&x<=21){
            int floor=max(FLOOR,4-x);
            return h>floor&&h<=floor+5;
        }
        if(h> -4)return false;
        if(x>=18&&x<=21&&v==-14)return h<=-9;
        if(x<=21&&v>=-13&&v<=1)return h<=roof(u,v);
        return u>=-20&&u<=-4&&v>=2&&v<=12&&h<=roof(u,v);
    }
    /** Crown of the two vaults, one sheltered area under real architecture. */
    private static int roof(int u,int v){
        return v<=1?-5-abs(v+6)/3-(abs(u)>18?1:0):-6-abs(u+12)/3;
    }
    private static final BlockState AIR_STATE=AIR.getDefaultState();
    private static BlockState state(Block block){return block.getDefaultState();}
    static void build(SiteBuilder b){
        if(!b.intersects(-23,-19,23,14))return;
        var brick=b.mat("bricks");var road=b.mat("tiles");var ivory=state(BONE_BLOCK);
        var terra=state(RED_TERRACOTTA);var lamp=b.mat("lamp");var edging=b.mat("mosaic");
        var shell=state(BROWN_TERRACOTTA);var honey=state(OCHRE_FROGLIGHT);
        // Two perpendicular barrel vaults. Paint one column once so open
        // corners cannot accidentally be filled from a neighbouring chunk.
        for(int u=max(-23,b.left);u<=min(23,b.right);u++)
            for(int v=max(-15,b.front);v<=min(14,b.back);v++){
                int x=abs(u);
                boolean hall=x<=21&&v>=-13&&v<=1;
                boolean court=u>=-20&&u<=-4&&v>=2&&v<=12;
                if(!hall&&!court){
                    if(v<=3||u>=-22&&u<=-2)b.fill(u,FLOOR-1,v,u,-6,v,(u+v)%5==0?terra:shell);
                    continue;
                }
                int top=roof(u,v);
                boolean rib=hall?(u+24)%6==0:(v+1)%4==0;
                b.fill(u,FLOOR-2,v,u,FLOOR-1,v,shell);
                b.fill(u,FLOOR+1,v,u,top,v,AIR_STATE);
                b.set(u,FLOOR,v,abs(v+6)==2||court&&abs(u+12)==3?edging:road);
                b.fill(u,top+1,v,u,top+2,v,rib?ivory:terra);
                if(rib&&(v==-6||u==-12&&court)){
                    b.set(u,top+1,v,honey);b.set(u,FLOOR,v,edging);
                }
                if(hall&&x==21&&v%4==0||court&&v==12&&u%4==0)b.set(u,FEET+2,v,lamp);
            }
        b.set(0,FLOOR-2,3,GILDED_BLACKSTONE);
        b.set(0,FLOOR-1,3,WAXED_OXIDIZED_COPPER);
        for(int side:new int[]{-1,1}){
            stairs(b,side,road,brick,edging,lamp);
            for(int i=0;i<3;i++)booth(b,BAY[i],side,i+(side<0?1:4));
        }
        court(b);
        dress(b);
    }
    /** A procession of lanterns, a stack of bowls and a rack of skeins
     * break up the long sight line without blocking either three-wide lane. */
    private static void dress(SiteBuilder b){
        var cream=state(WHITE_TERRACOTTA);var honey=state(ORANGE_STAINED_GLASS);
        var coral=state(RED_WOOL);var timber=b.mat("log");var inlay=b.mat("mosaic");
        var lantern=b.mat("lamp");var cloth=b.mat("weave");
        var thread=state(CHAIN);var copper=state(WAXED_WEATHERED_COPPER);
        // Patchwork awnings, with the longer side facing the traffic.
        for(int i=0;i<6;i++){
            int s=i<3?-1:1, x=BAY[i%3],z=-6+4*s;
            if(!b.intersects(x-5,z-3,x+5,z+3))continue;
            int side=(i&1)==0?-1:1;
            for(int n=-3;n<=3;n++){
                int h=FEET+5+(n+4)%3/2;
                if((i+n)%4!=0)b.set(x+n,h,z-2*s,(n+i)%2==0?cloth:i%3==1?coral:cream);
                if((n+2*i)%5==0)b.set(x+n,h-1,z-2*s,i%2==0?honey:coral);
            }
            for(int k=0;k<=2;k++){
                int px=x+side*(k+2),pz=z+2*s;
                int h=FEET+1+(k*(i+2)+i)%3;
                b.fill(px,FEET,pz,px,h-1,pz,k==2?timber:i%3==0?copper:i%3==1?state(BOOKSHELF):cloth);
                b.set(px,h,pz,k==1?lantern:inlay);
            }
            for(int k=0;k<3;k++){
                int h=FEET+2+k;
                b.set(x-3*side,h,z+3*s,k==1?inlay:state(SPRUCE_PLANKS));
                b.set(x-2*side,h,z+3*s,k==2?lantern:i%2==0?cream:coral);
            }
            b.set(x+side*2,FEET,z-s,i<3?inlay:state(SPRUCE_SLAB));
        }
        for(int n=-3;n<=3;n++){
            int x=n*5,z=-6+((n+3)%3)-1;
            int stop=-9-Math.floorMod(n,2);
            b.fill(x,stop+1,z,x,roof(x,z),z,thread);
            b.set(x,stop,z,(n&1)==0?state(OCHRE_FROGLIGHT):lantern);
            b.set(x,stop-1,z,(n&1)==0?honey:state(RED_STAINED_GLASS));
            for(int k:new int[]{-1,1})b.set(x+k,stop,z,n%3==0?coral:honey);
        }
        for(int side:new int[]{-1,1}){
            for(int i=-3;i<=3;i++){
                int h=-8-Math.abs(i);
                b.fill(21*side,h,-6+i,21*side,-8,-6+i,i==0?lantern:cream);
                b.set(21*side,h-1,-6+i,(i&1)==0?coral:copper);
            }
            b.set(21*side,-10,-6,inlay);b.set(21*side,-11,-6,lantern);
        }
        // A low communal counter recessed into the courtyard.
        b.fill(-9,FEET,5,-8,FEET,9,timber);
        b.set(-8,FEET,6,Catalog.HEATER.getDefaultState().with(dev.deepwell.explore.HeatStone.ON,true));
        b.set(-8,FEET+1,6,Catalog.POT);
        b.set(-9,FEET+1,9,FLOWER_POT);
        for(int x:new int[]{-20,-4,-15})for(int v:new int[]{5,6,8,9}){
            b.set(x,FLOOR,v,v%2==0?TUFF:CLAY);
            b.set(x,FEET,v,Catalog.WATER_CAP.getDefaultState().with(dev.deepwell.explore.CavePlant.RIPE,true));
        }
        for(int k=0;k<=4;k++){
            int x=-19+k;
            b.fill(x,FEET,12,x,-11+(k%3),12,k==3?copper:k%2==0?cloth:coral);
            b.set(x,-10+k%3,12,k==4?lantern:timber);
        }
    }

    private static void stairs(SiteBuilder b,int side,BlockState road,BlockState brick,BlockState edge,BlockState lamp){
        // A pair of staircases seen from the vestibule, mirrored but lit in
        // different colours. Nothing cuts across the old route to the inn.
        for(int i=5;i<=21;i++){
            int x=side*i, h=max(FLOOR,4-i);
            b.fill(x,h-2,-17,x,h-1,-15,brick);
            b.fill(x,h,-17,x,h,-15,road);
            b.fill(x,h+1,-17,x,h+5,-15,AIR_STATE);
            b.set(x,h,-16,(i&3)==0?lamp:edge);
            for(int z:new int[]{-18,-14}){
                if(z==-14&&i>=18)continue;
                b.fill(x,h,z,x,min(h+6,0),z,brick);
                if(i%4==2)b.set(x,h+2,z,lamp);
            }
            if(i>=10)b.fill(x,h+6,-17,x,0,-15,brick);
            if(i>5&&i<11){
                b.set(x,1,-14,edge);b.set(x,1,-18,edge);
                if(i==6){b.set(x,2,-14,lamp);b.set(x,2,-18,lamp);}
            }
        }
        // End wall and the landing at each turn.
        b.fill(side*22,FLOOR-1,-18,side*22,-8,-14,brick);
        b.set(side*22,FEET+2,-16,lamp);
        for(int i=18;i<=21;i++){
            int x=side*i;
            b.fill(x,FLOOR-1,-14,x,FLOOR,-14,road);
            b.fill(x,FEET,-14,x,-9,-14,AIR_STATE);
            b.set(x,-8,-14,brick);
        }
    }
    private static void booth(SiteBuilder b,int u,int side,int role){
        int v=-6+4*side;
        if(!b.intersects(u-4,v-3,u+4,v+3))return;
        var wood=b.mat("planks");var rafter=b.mat("log");var ivory=state(BONE_BLOCK);
        var color=state(switch(role){
            case 1->YELLOW_WOOL;case 2->RED_WOOL;case 3->CYAN_WOOL;
            case 4->LIGHT_GRAY_WOOL;case 5->GREEN_WOOL;default->PURPLE_WOOL;
        });
        var counter=state(switch(role){
            case 1->YELLOW_TERRACOTTA;case 2->BOOKSHELF;case 3->NOTE_BLOCK;
            case 4->SPRUCE_PLANKS;case 5->MOSS_BLOCK;default->AMETHYST_BLOCK;
        });
        for(int dx=-4;dx<=4;dx++){
            int x=u+dx;
            int height=FEET+4+(4-abs(dx))/2;
            if(abs(dx)==4){
                b.fill(x,FEET,v,x,height,v,rafter);
                b.set(x,height-1,v-side,b.mat("lamp"));
                b.set(x,FEET,v+side,wood);
            }
            // A fabric valance, chipped at the hem and patched in cream.
            for(int k=-1;k<=2;k++)b.set(x,height+(k>0?1:0),v+k*side,(dx+4)%3==0?ivory:color);
            if((dx+role)%3==0)b.set(x,height-1,v-side,color);
            if(abs(dx)<=2)b.set(x,FEET,v,abs(dx)==2?counter:wood);
            if(abs(dx)<=2)b.set(x,FEET,v+3*side,counter);
        }
        b.set(u,FEET-1,v,b.mat("glyph"));
        // One read-only display per inhabitant. A normal stand away from these
        // coordinates remains a normal stand. Only the ledger owns a donation.
        b.gallery(u,FEET,v,role);
        b.set(u-2,FEET+1,v,switch(role){
            case 1->OCHRE_FROGLIGHT;case 2->BOOKSHELF;case 3->AMETHYST_BLOCK;
            case 4->GRINDSTONE;case 5->MOSS_CARPET;default->CALCITE;
        });
        b.set(u+2,FEET+1,v,switch(role){
            case 1->ORANGE_STAINED_GLASS;case 2->FLOWER_POT;case 3->SMALL_AMETHYST_BUD;
            case 4->CUT_COPPER_SLAB;case 5->PUMPKIN;default->CRYING_OBSIDIAN;
        });
    }

    // Hanging cocoons and a workshop, with an open lane to the main street.
    private static void court(SiteBuilder b){
        if(!b.intersects(-20,2,-4,13))return;
        var wood=b.mat("planks");var timber=b.mat("log");var braid=b.mat("mosaic");
        var light=b.mat("lamp");var rope=state(CHAIN);
        for(int x:new int[]{-18,-6}){
            b.fill(x,FEET,4,x,-8,4,timber);
            b.fill(x,FEET,10,x,-8,10,timber);
            b.fill(x,FEET+1,5,x,FEET+1,9,state(x==-18?PINK_WOOL:CYAN_WOOL));
            b.set(x,FEET+2,5,light);b.set(x,FEET+2,9,light);
            b.fill(x,-11,5,x,-8,5,rope);b.fill(x,-11,9,x,-8,9,rope);
        }
        b.fill(-15,FEET,11,-9,FEET,11,wood);
        b.set(-14,FEET+1,11,Catalog.BENCH);
        b.set(-12,FEET,11,CRAFTING_TABLE);
        b.set(-10,FEET,11,LOOM);
        b.set(-12,FEET+2,12,light);
        for(int k=-2;k<=2;k++){
            b.set(-12+k,FLOOR,7,braid);b.set(-12,FLOOR,7+k,braid);
            b.set(-12+k,-8,7,braid);b.set(-12,-8,7+k,braid);
        }
        b.fill(-12,-9,7,-12,-6,7,light);
        for(int x=-13;x<=-11;x+=2)for(int z=6;z<=8;z+=2)b.set(x,-9,z,HONEYCOMB_BLOCK);
    }
}
