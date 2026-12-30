package dev.deepwell.explore;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** No inventory, no ticker and no per-frame sync. The rest pose and
 * orientation are ordinary block states. Clearance is a client cache. */
public final class MillSpindle extends BlockEntity {
    private boolean open;
    private long check;
    private BlockState facing;
    public MillSpindle(BlockPos pos,BlockState state){super(Catalog.MILL_TYPE,pos,state);}
    public boolean visibleSails(){
        if(world==null)return false;
        long now=world.getTime();
        var state=getCachedState();
        if(now>=check||now+20<check||facing!=state){
            facing=state;check=now+20;
            open=MillAxle.room(world,pos,state);
        }
        return open;
    }
}
