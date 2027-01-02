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
    // A market rack owns no transferable item. Only the visual item type
    // goes into its block data. Full history and ownership live in VillageBook.
    private int house,position;
    public int house(){return house;}
    public void assign(int owner){
        if(owner>=1&&owner<=6&&house==0&&stack.isEmpty()){house=owner;markDirty();}
    }
    public ItemStack display() { return stack; }
    public void project(ItemStack picture,int index){
        if(house<=0||index<0)return;
        if(index==position&&picture.getItem()==stack.getItem())return;
        position=index;
        update(picture.isEmpty()?ItemStack.EMPTY:new ItemStack(picture.getItem()));
    }
    public int position(){return position;}
    public void set(ItemStack value) {
        if(house==0)update(value);
    }
    private void update(ItemStack value){
        stack = value;
        markDirty();
        if(world!=null){
            boolean lit=value.isOf(Catalog.relic(Relic.SUN_SPHERE))||house>0&&value.isOf(Catalog.RECORDER);
            var property=net.minecraft.state.property.Properties.LIT;
            if(!world.isClient && getCachedState().get(property)!=lit)
                world.setBlockState(pos,getCachedState().with(property,lit),3);
            else world.updateListeners(pos,getCachedState(),getCachedState(),3);
        }
    }
    @Override public void readNbt(NbtCompound tag) {
        super.readNbt(tag);
        int role=tag.getInt("House");
        house=role>0&&role<=6?role:0;
        position=Math.max(0,tag.getInt("Case"));
        if(house!=0){
            stack=tag.contains("Preview")?ItemStack.fromNbt(tag.getCompound("Preview")):ItemStack.EMPTY;
            return;
        }
        stack = tag.contains("Relic") ? ItemStack.fromNbt(tag.getCompound("Relic")) : ItemStack.EMPTY;
    }
    @Override protected void writeNbt(NbtCompound tag) {
        super.writeNbt(tag);
        if(house!=0){
            tag.putInt("House",house);
            tag.putInt("Case",position);
            if(!stack.isEmpty())tag.put("Preview",stack.writeNbt(new NbtCompound()));
        }else if (!stack.isEmpty()) tag.put("Relic", stack.writeNbt(new NbtCompound()));
    }
    @Override public NbtCompound toInitialChunkDataNbt() { return createNbt(); }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
