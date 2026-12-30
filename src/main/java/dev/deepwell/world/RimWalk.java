package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.RopeBlock;
import dev.deepwell.explore.VibrationLamp;
import net.minecraft.block.Block;
import net.minecraft.block.FluidBlock;
import net.minecraft.state.property.Properties;

import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/**
 * A second way out of Orth. Local u increases to the left of someone facing
 * the shaft. There is no generated path outside the single rim reservation.
 * The player can walk every link despite a broken winch or a missed ride.
 */
final class RimWalk {
    private RimWalk(){}

    static int bridgeV(int x){return -70+max(0,x-30)*2/3;}
    static int bridgeY(int x){return 253-min(3,max(0,x-41)/5);}

    static void build(SiteBuilder b,long seed){
        if(!b.intersects(7,-73,73,-39))return;
        hillside(b,seed);
        causeway(b);
        mill(b);
        cataract(b);
        shelter(b);
        steps(b);
        cable(b);
        hilltop(b);
    }

    // Keep the original trail and its air space below this one.
    private static void hillside(SiteBuilder b,long seed){
        for(int x=max(21,b.left);x<=min(73,b.right);x++){
            int street=Orth.lip(x);
            for(int v=max(b.front,street+2);v<=min(-39,b.back);v++){
                double edge=min(min(x-21,73-x),min(v-street-2,-39-v));
                double noise=Noise.n(seed+853,x*.142,v*.173);
                long r=Noise.hash(seed+711,x,7,v);
                double hill=1-hypot((x-63)/12.0,(v+47)/11.0);
                double mill=1-hypot((x-47)/10.5,(v+48)/10.0);
                double lip=1-hypot((x-35)/14.0,(v+73)/10.0);
                int top=224+(int)round(noise*3+max(max(hill*34,mill*19),max(0,lip*34)));
                top=min(250,top);
                if(x<=30)top=min(top,225);
                if(x<=43&&v<=-52)top=min(top,v<=-65?249:225);
                if(x>=55&&x<=70&&hypot(x-63,v+47)<=7.3)top=250;
                if(x>=43&&x<=51&&v>=-52&&v<=-44)top=236;
                // Meet the natural forest with broken spurs instead of a straight cut.
                // Keep every spur inside the rim reservation and clear of the path.
                if(x>=43&&v>=-42&&x<=72){
                    double reach=(v+43)*.23;
                    top=max(top,222+(int)round(reach*(23+noise*7)+((r>>7)&3)));
                    if(v==-39&&noise>.19)continue;
                    if(v==-42&&x>=53)top=min(top,244);
                    if(v==-41&&x>=53)top=min(top,244);
                }
                // Nothing on the upper trail cuts into the mine or the switchback.
                int low=(int)max(218,top-10-edge-(r&3));
                int foot=(int)min(low,226+edge*.8);
                if(x<=31 && abs(v-Transect.hoistV(x))<=3){
                    int clear=Transect.hoistY(x)+5;
                    foot=max(foot,clear+1);
                    top=max(top,foot);
                }
                b.fill(x,foot,v,x,top-1,v,(r&15)<2?ANDESITE:TUFF);
                b.set(x,top,v,(r&15)==3?ROOTED_DIRT:MOSS_BLOCK);
                b.fill(x,top+1,v,x,276,v,AIR);
                if(x>=55&&x<=60&&v>=-50&&v<=-43)continue;
                if((r&63)==1)b.set(x,top+1,v,FLOWERING_AZALEA);
                else if((r&15)==0)b.set(x,top+1,v,FERN);
                else if((r&31)==6)b.set(x,top+1,v,AZURE_BLUET);
            }
        }
    }
    private static void light(SiteBuilder b,int x,int y,int z){
        b.fill(x,y,z,x,y+1,z,STRIPPED_SPRUCE_WOOD);
        b.set(x,y+2,z,Catalog.LAMP);
        b.set(x,y+3,z,OXIDIZED_CUT_COPPER_SLAB);
    }

    private static void causeway(SiteBuilder b){
        if(!b.intersects(7,-73,61,-47))return;
        // Cut the old railing here. Its nearest tall timber is at v=-68.
        b.fill(8,254,-72,8,257,-69,AIR);
        for(int x=max(b.left-3,8);x<=min(b.right+3,60);x++){
            int v=bridgeV(x),y=bridgeY(x);
            int half=x<30?2:3;
            for(int n=-half;n<=half;n++){
                int z=v+n;
                if(x==8&&z==-68)continue;
                boolean side=abs(n)==half;
                b.fill(x,y+1,z,x,y+5,z,AIR);
                b.set(x,y,z,side?STRIPPED_SPRUCE_WOOD:n==0&&x%3==0?WAXED_OXIDIZED_COPPER:SPRUCE_PLANKS);
                if(side && (x<24||x>28||n<0) && x<56){
                    b.set(x,y+1,z,b.rail(false));
                    if(x%9==3)light(b,x,y,z);
                }
            }
            if(x>10&&x%7==0){
                for(int dir:new int[]{1,-1}){
                    int z=v+dir*half;
                    // Stone at the foot and a diagonal brace at the open lip.
                    b.fill(x,x<21?239:226,z,x,y-1,z,STRIPPED_DARK_OAK_WOOD);
                    b.line(x-3,y-1,z,x,y-4,z,0,DARK_OAK_WOOD.getDefaultState());
                    b.line(x+3,y-1,z,x,y-4,z,0,DARK_OAK_WOOD.getDefaultState());
                }
            }
        }
        b.fill(10,252,-72,23,252,-72,OXIDIZED_COPPER);
        b.fill(10,252,-68,23,252,-68,OXIDIZED_COPPER);
        // A red windsock over the first pair of lamps marks the turn.
        b.fill(10,253,-68,10,260,-68,DARK_OAK_LOG);
        b.fill(11,260,-68,15,260,-68,SPRUCE_WOOD);
        b.fill(11,258,-68,12,259,-68,RED_WOOL);
        b.fill(13,258,-68,13,259,-68,WHITE_WOOL);
        b.fill(14,258,-68,14,259,-68,RED_WOOL);
        b.set(15,259,-68,RED_WOOL);
    }

    private static void cable(SiteBuilder b){
        if(!b.intersects(21,-73,31,-59))return;
        b.fill(23,226,-66,29,226,-60,SPRUCE_PLANKS);
        b.fill(23,227,-66,29,231,-60,AIR);
        b.fill(23,253,-68,29,253,-65,SPRUCE_PLANKS);
        b.fill(24,254,-70,28,257,-65,AIR);
        for(int side:new int[]{-1,1}){
            int x=26+side*3;
            b.fill(x,226,-64,x,257,-64,STRIPPED_DARK_OAK_WOOD);
            b.fill(x,226,-62,x,257,-62,STRIPPED_DARK_OAK_WOOD);
            if(side<0)b.fill(x,227,-62,x,228,-62,AIR);
            b.fill(x,257,-72,x,258,-61,DARK_OAK_WOOD);
            b.fill(x,254,-69,x,258,-69,STRIPPED_SPRUCE_WOOD);
            b.fill(x,254,-68,x,254,-65,b.rail(true));
            b.fill(x,229,-64,x,229,-62,CUT_COPPER);
            for(int h=232;h<=248;h+=8){
                b.line(x,h,-64,x,h+2,-62,0,OXIDIZED_COPPER.getDefaultState());
                b.set(x,h+3,-63,Catalog.LAMP);
            }
            b.set(x,256,-69,Catalog.LAMP);
            b.fill(26+side*2,230,-64,26+side*2,257,-64,CHAIN);
            b.set(26+side*2,229,-64,Catalog.LAMP);
            b.set(26+side,226,-63,CUT_COPPER);
            b.set(26+side,253,-67,CUT_COPPER);
        }
        b.fill(23,258,-70,29,258,-69,OXIDIZED_CUT_COPPER);
        b.fill(23,257,-64,29,258,-62,DARK_OAK_WOOD);
        b.fill(22,259,-70,30,259,-61,WEATHERED_CUT_COPPER_SLAB);
        // Leave a window down the middle of the east truss to see the
        // waterfall. The corner posts and stone feet carry the weight.
        b.fill(29,231,-64,29,252,-62,AIR);
        b.fill(29,231,-61,29,257,-61,STRIPPED_DARK_OAK_WOOD);
        b.fill(29,226,-61,29,230,-61,ANDESITE);
        b.fill(29,227,-61,29,229,-61,AIR);
        b.fill(29,230,-65,29,257,-65,STRIPPED_DARK_OAK_WOOD);
        b.fill(29,226,-65,29,229,-65,STONE_BRICKS);
        b.fill(29,230,-65,29,230,-61,DARK_OAK_WOOD);
        b.fill(25,227,-64,27,256,-62,AIR);
        b.fill(26,229,-64,26,256,-63,Catalog.ROPE.getDefaultState().with(RopeBlock.GUIDED,true));
        b.set(26,226,-63,Catalog.HOIST);
        b.set(26,253,-67,Catalog.HOIST);
        b.set(26,258,-61,Catalog.LAMP);
        b.fill(23,227,-66,29,227,-66,b.rail(false));
        // A narrow safety apron at either side of the car.
        b.fill(24,253,-64,24,253,-62,SPRUCE_PLANKS);
        b.fill(28,253,-64,28,253,-62,SPRUCE_PLANKS);
        b.fill(24,254,-64,24,254,-62,b.rail(true));
        b.fill(28,254,-64,28,254,-62,b.rail(true));
    }

    private static void cataract(SiteBuilder b){
        if(!b.intersects(29,-70,41,-62))return;
        // A short waterfall set into a solid cliff with a closed catch basin.
        b.fill(30,223,-69,41,226,-62,ANDESITE);
        b.fill(31,225,-68,40,225,-63,PRISMARINE);
        b.fill(31,226,-68,40,246,-63,AIR);
        b.fill(31,226,-68,40,226,-63,WATER);
        b.fill(31,227,-69,40,248,-68,TUFF);
        b.fill(33,227,-68,37,247,-68,MOSSY_COBBLESTONE);
        for(int x:new int[]{31,32,38,39}){
            int y=248-abs(35-x)*2;
            b.fill(x,227,-67,x,y,-66,ANDESITE);
            b.set(x,y+1,-66,MOSS_BLOCK);
            b.set(x,y+2,-66,FLOWERING_AZALEA);
        }
        b.fill(32,248,-69,38,248,-67,MOSS_BLOCK);
        b.fill(32,248,-66,38,248,-66,WAXED_OXIDIZED_COPPER);
        b.fill(33,247,-66,37,247,-66,PRISMARINE);
        b.fill(33,248,-66,37,248,-66,WATER);
        b.fill(33,227,-65,37,248,-65,WATER.getDefaultState().with(FluidBlock.LEVEL,8));
        for(int x:new int[]{33,35,37})b.set(x,225,-65,SEA_LANTERN);
        for(int x:new int[]{30,40})light(b,x,226,-62);
        for(int x:new int[]{32,33,34,38,39}){
            b.set(x,226,-62,MOSS_BLOCK);
            b.set(x,227,-62,(x==33||x==38?Catalog.FLOWER:Catalog.SAINONA).getDefaultState()
                    .with(dev.deepwell.explore.CavePlant.RIPE,true));
        }
    }

    private static void shelter(SiteBuilder b){
        if(!b.intersects(32,-61,43,-51))return;
        // Open side towards the water. Cooking facilities, no bed or provisions.
        b.fill(33,221,-60,41,225,-52,STONE_BRICKS);
        b.fill(33,226,-60,41,226,-52,SPRUCE_PLANKS);
        b.fill(33,227,-60,41,233,-52,AIR);
        b.fill(33,227,-52,41,230,-52,WHITE_TERRACOTTA);
        for(int x:new int[]{33,41}){
            for(int z:new int[]{-60,-56,-52})
                b.fill(x,225,z,x,231,z,STRIPPED_DARK_OAK_WOOD);
            b.fill(x,227,-59,x,227,-57,b.rail(true));
            b.fill(x,227,-55,x,227,-53,b.rail(true));
        }
        for(int x=32;x<=42;x++){
            int y=234-abs(37-x)*2/3;
            b.fill(x,y,-61,x,y,-51,RED_TERRACOTTA);
            if(x>33&&x<41)b.fill(x,230,-52,x,y-1,-52,WHITE_TERRACOTTA);
            b.set(x,230,-60,SPRUCE_WOOD);
        }
        b.fill(37,235,-61,37,235,-51,OXIDIZED_CUT_COPPER_SLAB);
        b.fill(36,228,-52,38,229,-52,LIGHT_BLUE_STAINED_GLASS);
        b.fill(34,227,-57,34,227,-54,SPRUCE_SLAB);
        b.fill(36,227,-55,39,227,-55,SPRUCE_SLAB);
        b.set(39,227,-53,CRAFTING_TABLE);
        b.appliance(40,227,-53,SMOKER.getDefaultState().with(Properties.HORIZONTAL_FACING,b.outward()));
        b.appliance(35,227,-53,CAMPFIRE.getDefaultState().with(Properties.LIT,false));
        b.set(35,228,-53,Catalog.BEAK_SKULL.getDefaultState().with(dev.deepwell.explore.BeakSkull.RACK,true));
        b.set(40,227,-57,Catalog.HEATER);
        b.set(40,228,-57,Catalog.POT);
        b.set(39,227,-57,SMOOTH_STONE);
        b.set(39,228,-57,Catalog.STONE_LIGHT.getDefaultState().with(VibrationLamp.ON,true));
        b.set(35,229,-60,Catalog.LAMP);
        b.set(39,229,-60,Catalog.LAMP);
    }

    private static void mill(SiteBuilder b){
        if(!b.intersects(39,-55,54,-40))return;
        // The windmill sits between the cataract path and the high meadow.
        // The open lower storey faces the path. Above it the axle faces the hill.
        int cx=47,z=-48;
        for(int x=-4;x<=4;x++)for(int v=-4;v<=4;v++){
            int n=x*x+v*v;
            if(n>18)continue;
            b.fill(cx+x,227,z+v,cx+x,235,z+v,TUFF);
            b.set(cx+x,236,z+v,SPRUCE_PLANKS);
            for(int h=1;h<=20;h++){
                int outer=h<=3?18:h<=11?13:10;
                Block wall=h==3||h==8||h==12||h==16||h==20?DARK_OAK_PLANKS:SMOOTH_SANDSTONE;
                if(h==1||h==2)wall=STONE_BRICKS;
                if(n<=outer)b.set(cx+x,236+h,z+v,n<=outer-6?AIR:wall);
                if(n<=4&&(h==4||h==9||h==13||h==17))b.set(cx+x,236+h,z+v,SPRUCE_PLANKS);
            }
        }
        for(int h=0;h<5;h++)b.disc(cx,257+h,z,4-h,OXIDIZED_CUT_COPPER.getDefaultState());
        b.set(cx,262,z,Catalog.LAMP);
        b.fill(cx-1,237,-52,cx+1,239,-50,AIR);
        for(int side:new int[]{-1,1}){
            b.fill(cx+3*side,241,z,cx+3*side,242,z,CYAN_STAINED_GLASS);
            b.fill(cx+2*side,238,z,cx+2*side,238,z,STRIPPED_SPRUCE_WOOD);
            b.set(cx+2*side,239,z,Catalog.LAMP);
        }
        b.fill(cx-1,237,z+2,cx+1,237,z+2,SMOOTH_STONE);
        b.set(cx,238,z+2,Catalog.STONE_LIGHT);
        for(int side:new int[]{-1,1}){
            b.fill(cx,246,z+side*3,cx,247,z+side*3,CYAN_STAINED_GLASS);
            b.fill(cx+side*2,245,z+2,cx+side*2,248,z+2,STRIPPED_DARK_OAK_WOOD);
            b.fill(cx+side*2,245,z-2,cx+side*2,248,z-2,STRIPPED_DARK_OAK_WOOD);
        }
        b.set(cx,246,z,Catalog.LAMP);
        // The rotor is one block wide. Keep the path on the adjoining
        // column and keep the underside of the bridge clear of its rim.
        b.fill(52,250,-52,52,260,-42,AIR);
        // The back of the shaft can be reached from the upper gallery.
        b.fill(cx-2,237,z,cx-2,253,z,STRIPPED_SPRUCE_WOOD);
        b.fill(cx-1,237,z,cx-1,253,z,LADDER.getDefaultState()
                .with(Properties.HORIZONTAL_FACING,b.outward().rotateYClockwise()));
        b.fill(cx-1,254,z,cx-1,255,z,AIR);
        b.fill(cx,253,z,51,253,z+2,SPRUCE_PLANKS);
        b.fill(cx,254,z+1,51,255,z+1,AIR);
        b.fill(cx,256,z+1,51,256,z+1,STRIPPED_DARK_OAK_WOOD);
        b.fill(50,254,z,51,255,z,CUT_COPPER);
        b.fill(50,254,z+2,51,255,z+2,CUT_COPPER);
        b.set(51,254,z+1,WEATHERED_CUT_COPPER);
        b.set(cx+1,256,z,Catalog.LAMP);
        b.mill(52,255,-47);
    }

    private static void step(SiteBuilder b,int x,int y,int v,boolean edge){
        b.fill(x,y-4,v,x,y-1,v,dark(x,v)?ANDESITE:TUFF);
        b.set(x,y,v,edge?MOSSY_COBBLESTONE:dark(x,v)?COBBLESTONE:STONE_BRICKS);
        b.fill(x,y+1,v,x,y+3,v,AIR);
    }
    private static boolean dark(int x,int z){return (x*13+z*7&3)==0;}
    private static void steps(SiteBuilder b){
        if(!b.intersects(16,-63,61,-40))return;
        // West spur returns to the old excavation without touching either deposit.
        for(int x=16;x<=23;x++)for(int z=-63;z<=-61;z++)
            step(b,x,230-max(0,x-19),z,z!=-62);
        for(int x=29;x<=44;x++){
            step(b,x,226,-61,false);
            if(x<=33||x>41)step(b,x,226,-60,true);
        }
        for(int v=-60;v<=-54;v++)for(int u=42;u<=44;u++)
            step(b,u,226+v+60,v,u!=43);
        for(int u=44;u<=54;u++)for(int v=-55;v<=-53;v++)
            step(b,u,232+min(4,u-43),v,v!=-54);
        for(int v=-53;v<=-42;v++)for(int u=53;u<=55;u++)
            step(b,u,236+max(0,v+51),v,u!=54);
        for(int u=55;u<=60;u++)for(int v=-42;v<=-41;v++)
            step(b,u,min(250,245+u-54),v,v==-41);
        // Stones on the drops, with the middle of each flight kept open.
        for(int v=-58;v<=-55;v++)b.set(44,227+v+60,v,MOSSY_COBBLESTONE);
        for(int v=-51;v<=-43;v++)b.set(53,237+v+51,v,MOSSY_COBBLESTONE);
        light(b,42,228,-58);
        light(b,51,236,-55);
        light(b,54,245,-41);
        b.fill(46,236,-52,48,236,-52,SPRUCE_PLANKS);
    }

    private static void hilltop(SiteBuilder b){
        if(!b.intersects(56,-55,73,-39))return;
        // Star-shaped inlay. The watch scope works here just as it does in the
        // forest. Its cone looks over the mill rather than through the hillside.
        for(int u=57;u<=69;u++)for(int v=-53;v<=-41;v++){
            int x=u-63,z=v+47;
            if(x*x+z*z>40)continue;
            b.fill(u,243,v,u,249,v,TUFF);
            b.set(u,250,v,MOSS_BLOCK);
            b.fill(u,251,v,u,259,v,AIR);
            if(x*x+z*z<=16){
                if(x==0||z==0)b.set(u,250,v,CUT_COPPER);
                else if(abs(x)==abs(z))b.set(u,250,v,CALCITE);
                else if(x*x+z*z<=5)b.set(u,250,v,WAXED_OXIDIZED_COPPER);
            }else if(x>0 && (x*7+z*5)%4==0)b.set(u,251,v,x>3?AZURE_BLUET:WHITE_TULIP);
        }
        b.set(63,250,-47,Catalog.LAMP);
        b.set(58,251,-49,STRIPPED_DARK_OAK_LOG);
        b.set(58,252,-49,Catalog.SCOPE.getDefaultState().with(Properties.HORIZONTAL_FACING,
                b.outward().rotateYCounterclockwise()));
        light(b,63,250,-41);
        for(int x:new int[]{61,67}){
            b.fill(x,250,-52,x,256,-52,STRIPPED_SPRUCE_WOOD);
            b.set(x,257,-52,Catalog.LAMP);
        }
        b.fill(61,256,-52,67,256,-52,SPRUCE_WOOD);
        b.fill(64,254,-52,64,255,-52,CHAIN);
        b.set(64,253,-52,Catalog.LAMP);
        b.fill(64,251,-51,66,251,-51,SPRUCE_SLAB);
    }
}
