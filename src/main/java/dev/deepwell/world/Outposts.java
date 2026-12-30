package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import net.minecraft.block.BlockState;
import static net.minecraft.block.Blocks.*;
import static java.lang.Math.*;

/** The pilgrim shelf, hanging observatory, stranded vessel and a survey ledge
 * above the final maelstrom. Nothing here opens a gate or forces a player route. */
final class Outposts {
    private Outposts(){}
    private static final BlockState AIR=net.minecraft.block.Blocks.AIR.getDefaultState();
    private static void foot(SiteBuilder b,BlockState floor) {
        b.fill(-2,-1,-31,2,0,0,floor);
    }
    private static void altar(SiteBuilder b) {
        b.fill(-2,0,3,2,0,3,b.mat("mosaic"));
        b.set(0,1,3,b.trim());
        for(int s=-1;s<=1;s+=2) {
            b.set(s*2,1,3,b.mat("pillar"));b.set(s*2,2,3,b.mat("lamp"));
        }
    }
    static void burial(SiteBuilder b) {
        b.fill(-2,-2,-31,2,0,-16,Catalog.PRAYER);
        b.fill(-2,1,-31,2,4,-16,AIR);
        // The path runs between an eroding line of ossuaries and a spring.
        // The oldest silhouettes are exposed in a section of the bank.
        for(int x=max(-25,b.left);x<=min(25,b.right);x++)
            for(int z=max(-24,b.front);z<=min(24,b.back);z++){
                double d=hypot(.94*x,z)+1.6*sin(x*.33+z*.2)+cos(z*.49);
                if(d>22.8)continue;
                double pool=hypot((x+11)*.92,z+3);
                int bank=pool<7?0:max(0,(int)floor((d-14)*.7+cos(.6*x)*sin(.34*z)));
                if(abs(x)<=3&&z<10)bank=0;
                int y=pool<=4.7?pool<3.9?-3:-1:bank;
                b.fill(x,-15+(int)(d*.37),z,x,y,z,b.mat("crag"));
                b.set(x,y,z,pool<5.7?CLAY:MOSS_BLOCK);
                b.fill(x,y+1,z,x,max(y+5,6),z,AIR);
                if(y<0)b.fill(x,y+1,z,x,0,z,WATER);
                if(abs(x)<=1&&z<15){
                    b.set(x,0,z,(x+z)%4==0?Catalog.PRAYER:DIRT_PATH);
                    b.fill(x,1,z,x,6,z,AIR);
                }else if(abs(x)>3&&pool>6.1) {
                    long h=Noise.hash(44,x,1,z);
                    if((h&15)==0)b.set(x,y+1,z,FERN);
                    else if((h&31)==5)b.set(x,y+1,z,Catalog.SAINONA.getDefaultState()
                            .with(dev.deepwell.explore.CavePlant.RIPE,true));
                    else if((h&15)==2)b.set(x,y+1,z,Catalog.FLOWER.getDefaultState()
                            .with(dev.deepwell.explore.CavePlant.RIPE,true));
                    else if((h&63)==3)b.set(x,y+1,z,FLOWERING_AZALEA);
                }
            }
        for(int[] a:new int[][]{{-6,-12,0},{7,-11,1},{12,-7,2},{7,-3,1},{6,5,0},
                {-7,7,1},{-10,9,2},{-6,13,2},{7,12,1},{11,10,2}}){
            int x=a[0],z=a[1],buried=a[2];
            int side=x>0?-1:1;
            b.fill(x-1,-3,z-1,x+1,0,z+1,TUFF);
            b.set(x+side,1,z-1,SMOOTH_SANDSTONE_SLAB);
            b.set(x+side,1,z+1,SMOOTH_SANDSTONE_SLAB);
            b.set(x,1,z,buried==0?CALCITE:ROOTED_DIRT);
            BurialTower.figure(b,x,2,z,x<0?-1:1,buried==0);
            if(buried>0){
                b.fill(x-side,1,z-1,x-side,buried+2,z+1,DRIPSTONE_BLOCK);
                b.fill(x,1,z+1,x,buried,z+1,ROOTED_DIRT);
                b.set(x,buried+1,z+1,AZALEA);
                if(buried>1)b.set(x,1,z-1,MOSS_BLOCK);
            }
        }
        for(int[] a:new int[][]{{-17,5,10},{-12,-13,13},{12,3,14},{12,13,8}}){
            int x=a[0],z=a[1],h=a[2];
            b.fill(x-1,-2,z,x+1,1,z,CALCITE);
            b.fill(x,1,z,x,h,z,BONE_BLOCK);
            for(int s:new int[]{-1,1}) {
                b.line(x,h-4,z,x+s*3,h-1,z+s,0,CALCITE.getDefaultState());
                b.line(x,h-4,z,x-s,h-2,z+s*3,0,BONE_BLOCK.getDefaultState());
                b.set(x+s*3,h,z+s,AZALEA);
            }
            b.set(x,h-2,z,Catalog.STONE_LIGHT.getDefaultState()
                    .with(dev.deepwell.explore.VibrationLamp.ON,true));
        }
        // A lower branch from the pale tree over the spring.
        b.fill(-12,3,-13,-12,3,-8,BONE_BLOCK);
        b.fill(-12,4,-12,-12,4,-11,CALCITE);
        b.set(-12,4,-8,dev.deepwell.explore.BeakNest.wild());
        BurialTower.build(b);
        // The damp threads stop short of the central trail.
        b.fill(9,-1,0,15,0,3,MOSS_BLOCK);
        b.fill(9,1,0,11,2,2,AIR);
        b.fill(9,1,1,11,1,1,Catalog.SILK_LINE);
        b.set(12,1,2,Catalog.SILK_LINE);
        b.fill(1,-1,8,3,0,11,Catalog.ENGRAVED);
        b.set(2,1,10,b.mat("cache"));
        b.fill(-2,0,3,2,0,3,Catalog.PRAYER);
        b.set(0,1,3,b.trim());
        b.set(2,1,3,Catalog.STONE_LIGHT.getDefaultState().with(dev.deepwell.explore.VibrationLamp.ON,true));
    }
    static void camp(SiteBuilder b) {
        var bark=b.mat("log");var planks=b.mat("planks");
        var glass=b.mat("glass");var metal=WEATHERED_CUT_COPPER.getDefaultState();
        var chain=CHAIN.getDefaultState();var roof=DARK_PRISMARINE.getDefaultState();
        // Roots disappear upwards into the overhang. The pods hang from its branches.
        for(int r=0;r<7;r++)b.disc(0,18+r,1,18+r,b.mat("crag"));
        for(int s:new int[]{-1,1}) {
            b.line(0,19,3,14*s,12,-4,2,bark);
            b.line(0,20,6,14*s,14,14,2,bark);
            b.line(0,20,4,21*s,16,-13,2,bark);
            for(int u=7;u<=19;u+=4) {
                b.fill(u*s,8-u%5,-12,u*s,17,-12,chain);
                b.set(u*s,7-u%5,-12,b.mat("lamp"));
            }
        }
        b.fill(-2,5,2,2,20,6,bark);
        foot(b,planks);
        b.fill(-15,-1,-2,15,0,2,planks);b.fill(-1,-1,0,1,0,16,planks);
        for(int n=0;n<4;n++){
            int x=n==1?-15:n==2?15:0,z=n==3?15:0,r=n==0?8:5;
            if(!b.intersects(x-r-2,z-r-2,x+r+2,z+r+2))continue;
            for(int h=0;h<5;h++)b.disc(x,-h-1,z,r-h,metal);
            b.disc(x,0,z,r,planks);b.set(x,-6,z,b.mat("lamp"));
            for(int h=1;h<=5;h++){
                b.disc(x,h,z,r,h>=2 && h<=4?glass:bark);
                b.disc(x,h,z,r-1,AIR);
            }
            for(int h=0;h<4;h++)b.disc(x,6+h,z,r+1-h,h%2==0?roof:metal);
            for(int i:new int[]{-1,1})for(int j:new int[]{-1,1}){
                int u=x+i*(n==0?5:3),v=z+j*(n==0?5:3);
                b.fill(u,0,v,u,5,v,bark);b.fill(u,9,v,u,18,v,chain);
                b.set(u,4,v,b.mat("lamp"));
            }
            b.set(x,5,z,b.mat("lamp"));
            if(n!=3)b.fill(n==1?x:x-r,1,z-1,n==2?x:x+r,3,z+1,AIR);
            if(n==0||n==3)b.fill(x-1,1,z-r,x+1,3,z+(n==0?r:0),AIR);
        }
        b.fill(-1,1,1,1,4,6,AIR);
        for(int s:new int[]{-1,1}) {
            b.fill(s*2,1,-24,s*2,1,-10,bark);
            b.fill(s*2,1,8,s*2,1,10,bark);
            b.fill(min(s*8,s*10),1,-2,max(s*8,s*10),1,-2,bark);
        }
        b.set(-15,1,2,b.mat("ward"));b.set(15,1,2,CRAFTING_TABLE.getDefaultState());
        b.set(0,1,17,b.mat("cache"));b.fill(-3,1,14,-2,2,16,CALCITE.getDefaultState());
        b.set(-2,2,15,b.mat("glyph"));altar(b);
    }
    static void wreck(SiteBuilder b) {
        var keel=DARK_OAK_LOG.getDefaultState();var ribs=b.mat("log");var planks=b.mat("planks");
        var canvas=WHITE_WOOL.getDefaultState();var copper=OXIDIZED_COPPER.getDefaultState();
        foot(b,b.mat("tiles"));
        // A split boat wedged sideways into the cliff, with an open hold and two walkable decks.
        for(int x=max(-21,b.left);x<=min(21,b.right);x++) {
            int width=8-max(0,abs(x)-10)*6/11;
            for(int y=-7;y<=0;y++){
                int w=max(1,width-((y*y+4)/9));
                var material=x%4==0?keel:y==0?planks:y< -4?copper:ribs;
                if(y==-7 || y==0 || y==-4)b.fill(x,y,-w,x,y,w,material);
                else {b.set(x,y,-w,material);b.set(x,y,w,material);}
            }
            b.set(x,-8,0,keel);
            for(int s:new int[]{-1,1})if(abs(x)>2||s==1)b.set(x,1,s*width,keel);
            if(abs(x)==21)b.fill(x,-7,-2,x,2,2,keel);
            if(x%5==0)b.set(x,2,width,b.mat("lamp"));
        }
        for(int m:new int[]{-9,7}) {
            b.fill(m,-6,-1,m,15,-1,keel);
            b.fill(m-5,12,-1,m+5,12,-1,ribs);
            b.fill(m-4,8,-1,m+4,8,-1,ribs);
            for(int x=-4;x<=4;x++)for(int y=6;y<=11;y++)
                if(x!=0 && y>5+((x*x+abs(m))/3)%3 && (x+y+m)%8!=0)
                    b.set(m+x,y,y>8?-2:-3,x==1||x==2?b.mat("weave"):canvas);
            b.line(m-6,1,4,m,14,-1,0,ribs);
            b.fill(m+1,13,-1,m+3,14,-1,b.mat("weave"));
            b.set(m,15,-1,b.mat("lamp"));
        }
        b.fill(11,1,-4,17,4,4,planks);
        b.fill(12,1,-3,16,3,3,AIR);b.fill(11,1,-1,11,3,1,AIR);
        b.fill(12,2,-4,16,3,-4,b.mat("glass"));
        b.set(16,2,0,b.mat("lamp"));b.set(14,1,2,b.mat("cache"));
        b.fill(-7,0,2,-2,0,4,AIR);
        for(int k=0;k<4;k++)b.fill(-2-k,-k-1,2,-2-k,-k-1,4,planks);
        b.set(-8,-3,3,b.mat("cache"));b.set(-10,-1,0,b.mat("lamp"));b.set(4,-1,1,b.mat("lamp"));
        // Stones pin the stern to the wall; the bow projects into the
        // void. The deck nest is reachable along the forward railing.
        for(int x=17;x<=23;x++)for(int z=-8;z<=8;z++){
            int top=max(-4,x-18-abs(z)/2+(int)round(sin(.72*z+.53*x)*2));
            b.fill(x,-11,z,x,top,z,b.mat("crag"));
        }
        b.disc(-14,0,1,3,DARK_OAK_WOOD.getDefaultState());
        b.disc(-14,1,1,3,MANGROVE_ROOTS.getDefaultState());
        b.disc(-14,1,1,2,HAY_BLOCK.getDefaultState());
        b.fill(-15,2,0,-13,6,2,AIR);
        b.set(-12,2,1,BONE_BLOCK);
        b.set(-16,2,1,QUARTZ_BLOCK);
        b.set(-18,1,-1,WEATHERED_COPPER);
        b.fill(-16,-1,-2,-12,-1,0,AIR);
        altar(b);
    }
    static void eye(SiteBuilder b) {
        // A field sketch of the rim. The fall below the path is open to view.
        var rock=BLACKSTONE.getDefaultState();
        var ledge=POLISHED_BASALT.getDefaultState();
        foot(b,rock);
        for(int x=max(-24,b.left);x<=min(24,b.right);x++)
            for(int z=max(-21,b.front);z<=min(24,b.back);z++) {
                double d=hypot(x,z-6),a=atan2(z-6,x);
                double rim=d+sin(a*5)*1.3+cos(a*3);
                if(rim>20 || rim<8)continue;
                int h=(int)floor(2.8*sin(a*2)+d*.24-3);
                int top=abs(x)<5 && z<6?0:h;
                b.fill(x,-9,z,x,top,z,rock);
                if((x+3*z)%7==0)b.set(x,top,z,ledge);
                if(rim<9.5 && (x*x+z*z)%7==0)b.set(x,top,z,b.mat("lamp"));
            }
        for(int step=0;step<4;step++) {
            int r=9+step*3;
            for(int i=0;i<57;i++) {
                double a=i*.045+step*1.57;
                int x=(int)round(cos(a)*r),z=6+(int)round(sin(a)*r);
                if(abs(x)<5 && z<5)continue;
                int h=2+step*2-i/8;
                b.fill(x,-9,z,x,h,z,ledge);
                if(i%12==0)b.set(x,h+1,z,b.mat("lamp"));
            }
        }
        b.fill(-2,-3,-18,2,0,4,b.mat("tiles"));
        b.fill(-2,1,-18,2,4,4,AIR);
        for(int side:new int[]{-1,1})for(int z=-13;z<4;z+=5) {
            b.set(side*2,1,z,b.mat("pillar")); b.set(side*2,2,z,b.mat("lamp"));
        }
        altar(b);
    }
}
