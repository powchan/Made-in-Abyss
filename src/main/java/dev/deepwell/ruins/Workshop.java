package dev.deepwell.ruins;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.Catalog;
import dev.deepwell.field.Survey;
import dev.deepwell.wild.*;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.util.math.*;
import net.minecraft.block.ShapeContext;
import static dev.deepwell.ruins.Mechanism.tell;

final class Workshop {
    private Workshop(){}
    private static BlockPos vein(ServerWorld w,BlockPos pos,Band b) {
        BlockPos hit=null;double best=101;
        // Query only existing chunks, and do not inspect sections without this ore.
        for(int x=(pos.getX()-10)>>4;x<=(pos.getX()+10)>>4;x++)
            for(int z=(pos.getZ()-10)>>4;z<=(pos.getZ()+10)>>4;z++){
                var chunk=w.getChunkManager().getWorldChunk(x,z);
                if(chunk==null)continue;
                for(int y=Math.max(w.getBottomY(),pos.getY()-10)>>4;y<=Math.min(w.getTopY()-1,pos.getY()+10)>>4;y++){
                    var sec=chunk.getSection(w.sectionCoordToIndex(y));
                    if(!sec.hasAny(s->s.isOf(b.block("ore"))))continue;
                    int X=x<<4,Y=y<<4,Z=z<<4;
                    for(BlockPos p:BlockPos.iterate(Math.max(X,pos.getX()-10),Math.max(Y,pos.getY()-10),Math.max(Z,pos.getZ()-10),
                            Math.min(X+15,pos.getX()+10),Math.min(Y+15,pos.getY()+10),Math.min(Z+15,pos.getZ()+10))){
                        double d=p.getSquaredDistance(pos);
                        if(d<best&&sec.getBlockState(p.getX()&15,p.getY()&15,p.getZ()&15).isOf(b.block("ore"))){
                            hit=p.toImmutable();best=d;
                        }
                    }
                }
            }
        return hit;
    }
    private static void consume(ServerPlayerEntity p,ItemStack s,int n){if(!p.isCreative())s.decrement(n);}
    static void use(Band b,ServerWorld w,BlockPos pos,ServerPlayerEntity p){
        var machine=b.item("workshop");
        if(p.getItemCooldownManager().isCoolingDown(machine)){tell(p,"tired");return;}
        var main=p.getMainHandStack();var off=p.getOffHandStack();
        boolean free=main.isEmpty();
        switch(b.layer){
            case RIM -> {
                if(!free){tell(p,"free");return;}
                p.getItemCooldownManager().set(machine,35);
                BlockPos hit=vein(w,pos,b);
                if(hit==null){tell(p,"cold");return;}
                Surveyor.trace(p,hit);
                tell(p,"chart",b.item("ore").getName(),hit.toShortString(),(int)Math.ceil(Math.sqrt(hit.getSquaredDistance(pos))));
            }
            case FOREST -> {
                if(!free){tell(p,"free");return;}
                int n=0;
                for(var hunter:w.getEntitiesByClass(Hunter.class,new Box(pos).expand(16),h->!h.kind().boss&&h.getTarget()==p)){
                    hunter.distract(pos,140);n++;
                }
                if(n==0){tell(p,"cold");return;}
                tell(p,"alarm",n);
                w.playSound(null,pos,SoundEvents.GOAT_HORN_SOUNDS.get(1).value(),SoundCategory.BLOCKS,.8f,1.2f);
            }
            case FAULT -> {
                Item plank=b.item("planks"),rope=Catalog.ROPE.asItem();
                if(!main.isOf(plank)||!off.isOf(rope)){tell(p,"hand",plank.getName(),rope.getName());return;}
                int n=0;Direction d=p.getHorizontalFacing();
                BlockState s=b.state("planks");
                for(int i=1;i<=8&&(p.isCreative()||!main.isEmpty());i++){
                    BlockPos dest=pos.offset(d,i);
                    if(!w.isChunkLoaded(dest)||!w.getWorldBorder().contains(dest)||!w.isAir(dest)||!w.canPlayerModifyAt(p,dest)
                            ||!p.canPlaceOn(dest,d,main)||!w.canPlace(s,dest,ShapeContext.of(p))||!w.setBlockState(dest,s,Block.NOTIFY_ALL))break;
                    n++;consume(p,main,1);
                }
                if(n==0){tell(p,"cold");return;}
                consume(p,off,1);tell(p,"built",n);
            }
            case GOBLETS -> {
                if(!main.isOf(b.item("leaf"))||main.getCount()<3){tell(p,"need",b.stack("leaf",3).getName().copy().append(" × 3"));return;}
                consume(p,main,3);p.getInventory().offerOrDrop(new ItemStack(Catalog.DEW));
            }
            case SEA -> {
                if(!main.isOf(Items.WATER_BUCKET)||!off.isOf(Catalog.SALT)){tell(p,"hand",Items.WATER_BUCKET.getName(),Catalog.SALT.getName());return;}
                if(!p.isCreative()){
                    main.decrement(1);off.decrement(1);
                    p.getInventory().offerOrDrop(new ItemStack(Items.BUCKET));
                }
                p.getInventory().offerOrDrop(new ItemStack(Items.PACKED_ICE,2));
            }
            case CITY -> {
                int value=0;
                for(int i=0;i<8;i++)if(main.isOf(Species.get(b,i).reward())){value=i<4?1:2;break;}
                if(value==0){tell(p,"need",Species.get(b,0).reward().getName());return;}
                if(off.isOf(b.item("prize")))value++;
                consume(p,main,1);p.getInventory().offerOrDrop(new ItemStack(Catalog.PEARL,value));
            }
            case VORTEX -> {
                if(!free){tell(p,"free");return;}
                if(!Deepwell.inside(w)){tell(p,"here");return;}
                var survey=new Survey(w,pos,6);
                double best=Double.MAX_VALUE;BlockPos dest=pos;
                for(Direction d:Direction.Type.HORIZONTAL){
                    BlockPos q=pos.offset(d,6);
                    var f=survey.read(q);
                    if(f.strength()<best){best=f.strength();dest=q;}
                }
                tell(p,"weak",Survey.number(best),dest.toShortString());Surveyor.trace(p,dest);
            }
        }
        p.getItemCooldownManager().set(machine,switch(b.layer){case FOREST->300;case RIM->35;default->10;});
        w.playSound(null,pos,SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.BLOCKS,.8f,1.1f);
    }
}
