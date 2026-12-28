package dev.deepwell.world;

import dev.deepwell.depth.Band;
import dev.deepwell.depth.Garden;
import dev.deepwell.depth.Nursery;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;

/** Reuses the sampled columns. No feature may read from, or write to, a neighbouring chunk. */
final class Understory {
    private final ChunkSection[] sections;
    private final Landform.Column[] columns=new Landform.Column[256];
    private final long seed;
    private final int cx,cz;

    Understory(Chunk chunk,long seed) {
        this.sections=chunk.getSectionArray();
        this.cx=chunk.getPos().x;this.cz=chunk.getPos().z;this.seed=seed;
    }
    void remember(int x,int z,Landform.Column c) {columns[z*16+x]=c;}
    private BlockState get(int x,int y,int z) {
        return sections[(y-Stratum.MIN_Y)>>4].getBlockState(x,y&15,z);
    }
    private boolean set(int x,int y,int z,BlockState s) {
        sections[(y-Stratum.MIN_Y)>>4].setBlockState(x,y&15,z,s,false);
        return true;
    }
    private boolean solid(int x,int y,int z) {
        BlockState s=get(x,y,z);
        return !s.isAir()&&s.getFluidState().isEmpty()&&s.isOpaqueFullCube(net.minecraft.world.EmptyBlockView.INSTANCE,net.minecraft.util.math.BlockPos.ORIGIN);
    }
    void populate() {
        for(Stratum region:Stratum.values()) {
            Band b=Band.of(region);
            // Deep environments are shaped by the vents, rock and ice.
            // No orchard at the bottom of the sea or among the vortex ribs.
            int attempts=switch(region){
                case RIM,FOREST -> 17;
                case FAULT,GOBLETS -> 10;
                case SEA,CITY,VORTEX -> 0;
            };
            for(int attempt=0;attempt<attempts;attempt++) {
                long h=Noise.hash(seed+1277,cx,region.ordinal()*29+attempt,cz);
                boolean tree=attempt<2 && region==Stratum.RIM;
                int x=tree?2+(int)((h>>>8)%12):(int)(h&15);
                int z=tree?2+(int)((h>>>16)%12):(int)((h>>>4)&15);
                Landform.Column col=columns[z*16+x];
                if(col.radius<17||col.radius>214)continue;
                int t=(int)((h>>>24)%100);
                boolean hanging=tree&&region==Stratum.FOREST;
                int height=5+(int)((h>>>30)&1);
                int base=col.perch(region,hanging,tree?height+2:3);
                if(base<region.bottom()+1||base>region.top()-2||!solid(x,base,z))continue;
                if(tree) {
                    int sign=hanging?-1:1,start=base+sign;
                    if(Stratum.at(start+sign*height)!=region)continue;
                    if(!Nursery.tree(b,height,(u,v,w,s)->get(x+u,start+sign*v,z+w).isAir()))continue;
                    Nursery.tree(b,height,(u,v,w,s)->set(x+u,start+sign*v,z+w,s));
                } else if(get(x,base+1,z).isAir()) {
                    if(region==Stratum.FOREST && (h&0x3f000000L)==0){
                        set(x,base+1,z,dev.deepwell.explore.Catalog.BUSH.getDefaultState()
                                .with(dev.deepwell.explore.CavePlant.RIPE,true));
                    }else if(region==Stratum.GOBLETS && t<34){
                        set(x,base+1,z,dev.deepwell.explore.Catalog.WATER_CAP.getDefaultState()
                                .with(dev.deepwell.explore.CavePlant.RIPE,true));
                    }else if(region==Stratum.FAULT){
                        if(t<18)set(x,base+1,z,Blocks.RED_MUSHROOM.getDefaultState());
                    }else {
                        String plant=t<48?"berry":t<75?"herb":"cap";
                        set(x,base+1,z,b.state(plant).with(Garden.RIPE,true));
                    }
                }
            }
        }
    }
}
