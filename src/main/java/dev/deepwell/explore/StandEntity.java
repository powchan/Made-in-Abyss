package dev.deepwell.explore;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;

public final class StandEntity extends BlockEntity {
    private ItemStack stack = ItemStack.EMPTY;
    public StandEntity(BlockPos pos, BlockState state) { super(Catalog.STAND_TYPE, pos, state); }
    public ItemStack display() { return stack; }
    public void set(ItemStack value) {
        stack = value;
        markDirty();
        if(world!=null){
            boolean lit=value.isOf(Catalog.relic(Relic.SUN_SPHERE));
            var property=net.minecraft.state.property.Properties.LIT;
            if(!world.isClient && getCachedState().get(property)!=lit)
                world.setBlockState(pos,getCachedState().with(property,lit),3);
            else world.updateListeners(pos,getCachedState(),getCachedState(),3);
        }
    }
    @Override public void readNbt(NbtCompound tag) {
        super.readNbt(tag);
        stack = tag.contains("Relic") ? ItemStack.fromNbt(tag.getCompound("Relic")) : ItemStack.EMPTY;
    }
    @Override protected void writeNbt(NbtCompound tag) {
        super.writeNbt(tag);
        if (!stack.isEmpty()) tag.put("Relic", stack.writeNbt(new NbtCompound()));
    }
    @Override public NbtCompound toInitialChunkDataNbt() { return createNbt(); }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
