package dev.deepwell.world;

import dev.deepwell.Content;
import dev.deepwell.explore.Catalog;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CaveVines;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import static dev.deepwell.world.Noise.*;
import static dev.deepwell.world.Stratum.*;
import static net.minecraft.block.Blocks.*;

/**
 * Each formation is rooted at a seed-derived point in a coarse cell. Any chunk
 * touched by that formation reconstructs it and writes only its own intersection.
 */
final class Scenery {
    private static final int MARGIN = 12;
    private static final int[] SPACING = {12, 14, 13, CupBasin.SPACING, 23, 21, 17};
    private final ChunkSection[] sections;
    private final int left, front;
    private final Landform land;
    private final long seed;

    Scenery(Chunk chunk, Landform land, long seed) {
        sections = chunk.getSectionArray();
        left = chunk.getPos().getStartX();
        front = chunk.getPos().getStartZ();
        this.land = land;
        this.seed = seed;
    }

    void decorate() {
        for (Stratum band : Stratum.values()) {
            int step = SPACING[band.ordinal()];
            for (int gx = Math.floorDiv(left - MARGIN, step); gx <= Math.floorDiv(left + 15 + MARGIN, step); gx++) {
                for (int gz = Math.floorDiv(front - MARGIN, step); gz <= Math.floorDiv(front + 15 + MARGIN, step); gz++) {
                    long h = hash(seed + 125, gx, band.ordinal(), gz);
                    int x = gx * step + (int)(unit(h) * step);
                    int z = gz * step + (int)(unit(mix(h + 9)) * step);
                    if (x < left - MARGIN || x > left + 15 + MARGIN || z < front - MARGIN || z > front + 15 + MARGIN) continue;
                    var c = land.column(x, z);
                    int n = (int)(mix(h) & 0x7fff);
                    switch (band) {
                        case RIM -> {
                            int y = c.perch(band, false, 10);
                            if (y != Integer.MIN_VALUE && n % 4 != 0) tree(x, y, z, n, 1);
                        }
                        case FOREST -> {
                            int y = c.perch(band, true, 18);
                            if (y != Integer.MIN_VALUE) tree(x, y, z, n, -1);
                            int bottom = c.perch(band, false, 13);
                            if (bottom != Integer.MIN_VALUE && n % 3 == 1) tree(x, bottom, z, n, 1);
                        }
                        case FAULT -> {
                            int sign = (n & 1) == 0 ? 1 : -1;
                            int y = c.perch(band, sign == -1, 12);
                            if (y != Integer.MIN_VALUE) needle(x, y, z, sign, n, false);
                        }
                        case GOBLETS -> {
                            int y = c.perch(band, false, 22);
                            if (y != Integer.MIN_VALUE) cup(x, y, z, n);
                        }
                        case SEA -> {
                            if (c.basin() && n%5!=1) ribs(x, Landform.SEA_Y, z, n);
                            else {
                                int y = c.perch(band, false, 12);
                                if (y != Integer.MIN_VALUE) needle(x, y, z, 1, n, true);
                            }
                        }
                        case CITY -> {
                            int y = c.perch(band, false, 17);
                            if (y != Integer.MIN_VALUE) ruins(x, y, z, n);
                        }
                        case VORTEX -> {
                            int y = c.perch(band, false, 11);
                            if (y != Integer.MIN_VALUE && c.radius>19) crystals(x, y, z, n);
                        }
                    }
                }
            }
        }
    }

    private void put(int x, int y, int z, Block block) { put(x, y, z, block.getDefaultState()); }

    private void put(int x, int y, int z, BlockState state) {
        int u = x - left, v = z - front;
        if ((u | v) < 0 || u > 15 || v > 15 || y <= MIN_Y || y >= TOP) return;
        var section = sections[(y - MIN_Y) >> 4];
        BlockState existing = section.getBlockState(u, y & 15, v);
        if (existing.isAir() || existing.isReplaceable() || existing.isOf(WATER) || existing.getBlock() instanceof LeavesBlock)
            section.setBlockState(u, y & 15, v, state, false);
    }

    private void tree(int x, int y, int z, int n, int sign) {
        boolean inverted = sign < 0;
        int h = inverted ? 12 + n % 11 : 4 + n % 5;
        Block trunk = inverted ? Catalog.LOG : (n%4==1 ? BIRCH_LOG : OAK_LOG);
        int radius = inverted ? 5 + n%2 : 3 + n%2;
        for (int i = 1; i <= h; i++) {
            put(x, y + i * sign, z, trunk);
            if (inverted) {
                put(x + 1, y - i, z, trunk);
                put(x, y - i, z + 1, trunk);
                if (i < h / 2) put(x + 1, y - i, z + 1, trunk);
            }
        }
        if (inverted) {
            int cx=land.centreX(0)-x,cz=land.centreZ(0)-z;
            double norm=Math.max(1,Math.max(Math.abs(cx),Math.abs(cz)));
            int height=y-h/2;
            for(int i=1;i<=11;i++){
                int u=x+(int)Math.round(i*cx/norm),v=z+(int)Math.round(i*cz/norm);
                put(u,height-i/5,v,Catalog.LOG);
                if(i%5==0)put(u,height-i/5+1,v,Catalog.LOG);
                if(i==11)put(u,height-i/5-1,v,SHROOMLIGHT);
            }
            for(int i=1;i<=4;i++)put(x,height+2,z-i,Catalog.LOG);
            put(x,height+3,z-4,Catalog.MIST_BUD);
        }
        for (int j = 0; j < 4; j++) {
            int dx = (j & 1) == 0 ? j - 1 : 0;
            int dz = (j & 1) != 0 ? j - 2 : 0;
            int length = radius - (int)(unit(hash(seed+j,x,y,z))*2) - 1;
            if(inverted)length=Math.min(2,length);
            for (int i = 1; i <= length; i++) {
                put(x + i * dx, y + sign * (h - 3 + i / 2), z + i * dz,
                        trunk.getDefaultState().with(PillarBlock.AXIS, dx == 0 ? Direction.Axis.Z : Direction.Axis.X));
            if (inverted) put(x + i * dx, y - 1 - (radius - i) / 2, z + i * dz, Catalog.LOG);
            }
            int branchY=y+sign*(h-3+length/2);
            int tipX=x+length*dx,tipZ=z+length*dz;
            for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++)for(int k=-1;k<=2;k++) {
                if (u*u+v*v+k*k>4+(n+j)%3)continue;
                var leaf = inverted ? JUNGLE_LEAVES : ((n+j)%4==0 ? FLOWERING_AZALEA_LEAVES : AZALEA_LEAVES);
                put(tipX+u,branchY+k*sign,tipZ+v,leaf.getDefaultState().with(LeavesBlock.PERSISTENT,true));
            }
        }
        int cy = y + sign * h;
        for (int u = -radius; u <= radius; u++) for (int v = -radius; v <= radius; v++) {
            long rnd = hash(seed, x + u, cy, z + v);
            int r2 = u * u + v * v + (int)((rnd >>> 9)&3)-1;
            if (r2 > radius * radius + (rnd & 3)) continue;
            int roof = Math.max(1, (int)Math.sqrt(radius * radius + 4 - r2) / 2);
            for (int j = -roof; j <= roof; j++) {
                if (r2 + j * j * 2 > radius * radius + (rnd & 3)) continue;
                Block leaf = (rnd & 15) == 1 ? FLOWERING_AZALEA_LEAVES : (inverted ? JUNGLE_LEAVES : AZALEA_LEAVES);
                put(x+u, cy+j, z+v, leaf.getDefaultState().with(LeavesBlock.PERSISTENT, true));
            }
            if (inverted && (rnd & 7) == 0) {
                int drop = 2 + (int)((rnd >>> 5) & 7);
                put(x+u,cy-roof,z+v,(rnd&16)==0 ? SHROOMLIGHT : DARK_OAK_WOOD);
                for (int j=1;j<=drop;j++) {
                    BlockState vine = (j==drop ? CAVE_VINES : CAVE_VINES_PLANT).getDefaultState();
                    put(x+u,cy-roof-j,z+v,vine.with(CaveVines.BERRIES,(j+(int)rnd)%3==0 || j==drop));
                }
            } else if(!inverted && (rnd & 31)==0) {
                put(x+u,cy-roof,z+v,FLOWERING_AZALEA_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT,true));
            }
        }
    }

    private void needle(int x, int y, int z, int sign, int n, boolean ice) {
        int h = (ice ? 6 : 10) + n % 12;
        for (int i = 0; i <= h; i++) {
            int r = (h - i) * (2+n%3) / h;
            for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) {
                if (a*a+b*b > r*r+1) continue;
                Block stone = ice ? (i % 6 == 3 ? BLUE_ICE : PACKED_ICE) : (i % 5 == 0 ? TUFF : BASALT);
                int bend = (n%3-1) * i/6;
                put(x+a+bend,y+i*sign,z+b,i == h ? (ice ? SEA_LANTERN : Content.ECHO_ORE) : stone);
            }
        }
    }

    private void cup(int x, int y, int z, int n) {
        int h = CupBasin.stem(n);
        int rim = CupBasin.radius(n);
        for (int i = 0; i < h; i++) {
            int r = i < 3 ? 3 : (i > h - 3 ? 2 : 1);
            for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) {
                if (a*a + b*b <= r*r + 1) put(x+a,y+i,z+b, a*a+b*b<i%3 ? MUSHROOM_STEM : Catalog.CUP_SKIN);
            }
        }
        for (int a = -rim; a <= rim; a++) for (int b = -rim; b <= rim; b++) {
            double distance = Math.sqrt(a*a + b*b);
            boolean lip=CupBasin.landing(n,a,b);
            if (!lip && distance > rim + .2) continue;
            int lift = lip?3:(int)(5.5 * distance * distance / (rim * rim));
            int surface = y + h + lift;
            double petal = Math.cos(Math.atan2(a,b)*(6+n%4) + (n%17));
            // A dark wet stem flares into a much thinner, pale membrane.
            int foot=surface-(lift<=1?2:1)-(petal>.62?1:0);
            for(int u=foot;u<surface;u++)
                put(x+a,u,z+b,petal>.62||lift<2?Catalog.CUP_SKIN:CYAN_TERRACOTTA);
            put(x+a,surface,z+b,Catalog.CUP_SKIN);
            if(lift>=4 && !lip && petal>.69) {
                put(x+a,surface+1,z+b,petal>.92?LIGHT_GRAY_TERRACOTTA:Catalog.CUP_SKIN);
                if(petal>.955 && (n&1)==0)
                    put(x+a,surface+2,z+b,AZALEA_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT,true));
            }
            if(lift<2) {
                put(x+a,y+h+1,z+b,(a==0&&b==0)?Catalog.STEAM:
                    distance<rim*.37 && petal>.9 ? SEA_LANTERN:Catalog.CUP_SKIN);
                put(x+a,y+h+2,z+b,WATER);
            }
        }
    }

    private void ribs(int x, int y, int z, int n) {
        boolean turn = (n & 1) != 0;
        int size = 4 + n%4;
        int spacing = 2 + n%2;
        for (int i = -8; i <= 8; i++) {
            int bend = (int)Math.round(1.4*Math.cos(i*.24+(n%5)));
            int bx = x + (turn ? i : bend), bz = z + (turn ? bend : i);
            int base = y - (i+7)/6 + (n%3);
            put(bx,base,bz,BONE_BLOCK.getDefaultState().with(PillarBlock.AXIS,turn?Direction.Axis.X:Direction.Axis.Z));
            if (i%spacing!=0) continue;
            int scale = Math.max(2,size - Math.abs(i+2)/3);
            put(bx,base+1,bz,CALCITE);
            for (int sign : new int[]{-1,1}) {
                double broken=unit(hash(seed+22,bx,sign,bz));
                int ribLength=(int)(scale*(broken<.24 ? 1.8 : 3.3+broken));
                for (int j = 0; j <= ribLength; j++) {
                    double t = .61*j/scale;
                    int offset = sign * (int)Math.round(Math.sin(t) * scale);
                    int up = (int)Math.round((1 - Math.cos(t)) * scale * .84);
                    int xx=bx+(turn?0:offset), zz=bz+(turn?offset:0);
                    put(xx,base+up,zz,BONE_BLOCK);
                    if(j<ribLength*.75) put(xx,base+up+1,zz, j%4==2 ? CALCITE : BONE_BLOCK);
                }
            }
        }
    }

    private void ruins(int x, int y, int z, int n) {
        int style = n%4;
        if(Math.abs(x-land.centreX(0))<=100&&Math.abs(z-land.centreZ(0))<=100){
            var frame=Transect.frame(seed,land,CITY);
            int reach=style==3?9:style==0?7:6;
            if(ClockMeadow.cutsRuins(frame.u(x,z),y,frame.v(x,z),reach))return;
        }
        if (style == 3) {
            // A broken colonnade. Its twin rows follow the local slope.
            for (int a=-8;a<=8;a+=4) for(int b : new int[]{-3,3}) {
                int u=x+((n&4)==0?a:b),v=z+((n&4)==0?b:a);
                int h=3+(int)(unit(hash(seed,u,3,v))*11);
                for(int j=-7;j<=h;j++){
                    put(u,y+j,v,j==h ? CHISELED_SANDSTONE : j%5==0 ? ORANGE_TERRACOTTA : CUT_SANDSTONE);
                    if(j<2) put(u+1,y+j,v,SANDSTONE);
                }
                if(h>10)put(u,y+h+1,v,OCHRE_FROGLIGHT);
            }
            return;
        }
        int radius = style==0 ? 6 : style==1 ? 4 : 5;
        int h = style==1 ? 16+(n/4)%6 : 7+(n/4)%4;
        for(int u=-radius-2;u<=radius+2;u++) for(int v=-radius-2;v<=radius+2;v++) {
            int a=Math.abs(u), b=Math.abs(v);
            double distance=style==0 ? Math.max(a,b) : Math.sqrt(u*u+v*v);
            int xx=x+u,zz=z+v;
            if (distance>radius+1.5)continue;
            double wear=unit(hash(seed+71,xx,0,zz));
            int base=(int)Math.min(15,3+3*(radius+1.5-distance));
            for (int j=-base;j<=1;j++) {
                Block rock=j<=-3?SANDSTONE: j<1?CUT_RED_SANDSTONE : (a+b)%4==0 ? CUT_SANDSTONE : SMOOTH_SANDSTONE;
                if(j==1 && Math.abs(distance-radius)<.7)rock=WEATHERED_CUT_COPPER;
                put(xx,y+j,zz,rock);
            }
            // Recessed arched doorways and a second tier of clerestory windows.
            if(Math.abs(distance-radius)<=.61) {
                boolean shattered=style==0 ? u>1 && v>0 : (style==2 && u+v>4);
                int top = shattered ? (int)(1+wear*(h-2)) : h;
                for(int j=2;j<=top;j++){
                    int side=Math.min(a,b);
                    int tier=(j-2)%8;
                    if (side<2 && tier<(side==0 ? 6 : 5))continue;
                    Block material;
                    if(j==h || tier==7) material=CUT_RED_SANDSTONE;
                    else if(tier==6)material=CHISELED_SANDSTONE;
                    else if(tier==0)material=ORANGE_TERRACOTTA;
                    else if(side==2 && tier==4)material=OCHRE_FROGLIGHT;
                    else material=wear<.24 ? SANDSTONE : SMOOTH_SANDSTONE;
                    put(xx,y+j,zz,material);
                }
                if(shattered)continue;
            }
            if(Math.abs(distance-radius-1)<.55 && style!=0){
                put(xx,y+h,zz,WEATHERED_CUT_COPPER);
                if(style==1)put(xx,y+9,zz,CUT_RED_SANDSTONE);
            }
            if(style==0) {
                if((a==radius || b==radius) && a+b<radius+5 && (u+v<4 || wear>.6))
                    put(xx,y+h+1,zz,WEATHERED_CUT_COPPER);
            } else if(distance<=radius+.5) {
                int slope=(int)Math.round(Math.sqrt(Math.max(0,radius*radius-distance*distance))*.85);
                if(style==2 && u+v>4 && wear<.7)continue;
                Block roof = (a==0 || b==0) ? YELLOW_TERRACOTTA :
                        wear>.6 ? OXIDIZED_CUT_COPPER : WEATHERED_CUT_COPPER;
                put(xx,y+h+1+slope,zz,roof);
                if(distance>radius-1.5 && slope>0) put(xx,y+h+slope,zz,roof);
                if(style==1 && a+b==0) {
                    put(xx,y+h+2+slope,zz,OCHRE_FROGLIGHT);
                    put(xx,y+h+3+slope,zz,LIGHTNING_ROD);
                }
            }
            if(style==1 && distance<radius-.5 && (a>1 || b>1)) put(xx,y+9,zz,CUT_SANDSTONE);
        }
        put(x,y+2,z,CHISELED_SANDSTONE);
        put(x,y+3,z,Content.PRISM_ORE);
    }

    private void crystals(int x, int y, int z, int n) {
        for (int arm = 0; arm < 4; arm++) {
            double a = arm * 2.09 + n;
            int h = arm == 0 ? 15 + n % 9 : 6 + (n + arm) % 6;
            for (int i = 0; i <= h; i++) {
                int tx = x + (int)Math.round(Math.cos(a) * (arm == 0 ? i * .16 : 2 + i * .42));
                int tz = z + (int)Math.round(Math.sin(a) * (arm == 0 ? i * .16 : 2 + i * .42));
                int r = i < h/2 && arm == 0 ? 2 : (i == h ? 0 : 1);
                for (int u = -r; u <= r; u++) for (int v = -r; v <= r; v++) {
                    if (Math.abs(u) + Math.abs(v) > r) continue;
                    Block block = i == h ? (arm == 0 ? Content.STAR_ORE : PEARLESCENT_FROGLIGHT)
                            : (i % 8 == 3 ? CRYING_OBSIDIAN : (u >= 0 ? AMETHYST_BLOCK : OBSIDIAN));
                    put(tx+u, y+i, tz+v, block);
                }
            }
        }
    }
}
