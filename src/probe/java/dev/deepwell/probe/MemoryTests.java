package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.*;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class MemoryTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="recording",tickLimit=950)
    public void exchangeOnTheLastLedge(TestContext t) {
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var frame=Transect.frame(seed,new Landform(seed),Stratum.CITY);
        BlockPos pack=MemoryItem.pack(frame),floor=frame.point(-54,-276,10);
        Explorer.whenReady(t,w,()->{
            try(var a=new Explorer(t,"Scout");var b=new Explorer(t,"Reader")){
                var p=a.player;
                var q=b.player;
                t.assertTrue(w.getBlockState(pack).isOf(Catalog.CASE)&&w.isAir(floor)&&w.isAir(floor.up()),"Missing pack or blocked path");
                a.visit(w,floor);
                b.visit(w,frame.point(-53,-276,11));
                a.hands(null,null);b.hands(null,null);
                a.click(pack);
                t.assertTrue(a.count(Catalog.RECORDER)==1 && p.getMainHandStack().isOf(Catalog.RECORDER),"No recorder");
                var camp=frame.point(-63,-276,0);
                p.setYaw((float)Math.toDegrees(Math.atan2(floor.getX()-camp.getX(),camp.getZ()-floor.getZ())));
                p.setPitch(0);
                p.setSneaking(true);
                t.assertTrue(a.use(),"Failed to capture");
                var item=p.getMainHandStack();
                var image=MemoryItem.read(item);
                t.assertTrue(image!=null && image.at().equals(floor),"Missing origin");
                var colors=new HashSet<Byte>();
                for(byte value:image.pixels())colors.add(value);
                t.assertTrue(colors.size()>=5,"Blank camp image "+colors.size());
                var copy=ItemStack.fromNbt(item.writeNbt(new NbtCompound()));
                a.hands(null,null);p.setSneaking(false);a.click(pack);
                t.assertTrue(a.count(Catalog.RECORDER)==0,"Duplicated on repeat claim");
                var snapshot=Folio.read(Folio.get(w).writeNbt(new NbtCompound()));
                t.assertTrue(!snapshot.recoverMemory(p.getUuid()) && snapshot.recoverMemory(q.getUuid()),"Lost recovery or mixed ledgers");
                b.click(pack);
                t.assertTrue(b.count(Catalog.RECORDER)==1,"Second explorer denied");
                q.setStackInHand(Hand.MAIN_HAND,copy);q.setSneaking(true);q.setPitch(86);
                t.assertTrue(b.use() && Arrays.equals(image.pixels(),MemoryItem.read(copy).pixels()),"Overwrote a borrowed image");
                q.setStackInHand(Hand.OFF_HAND,new ItemStack(Items.PAPER));
                t.assertTrue(b.use() && !Arrays.equals(image.pixels(),MemoryItem.read(copy).pixels()),"New image did not replace old");
                t.assertTrue(Arrays.equals(image.pixels(),MemoryItem.read(item).pixels()) && b.count(Items.PAPER)==1,
                        "Image alias or lost paper");
                var broken=copy.copy();
                broken.getNbt().getCompound("DeepwellExposure").putByteArray("View",new byte[11]);
                t.assertTrue(MemoryItem.read(broken)==null,"Accepted partial image");
                var elsewhere=t.getWorld();
                b.visit(elsewhere,t.getAbsolutePos(BlockPos.ORIGIN).up(4));
                var before=MemoryItem.read(copy);
                for(int i=0;i<61;i++)q.getItemCooldownManager().update();
                q.setPitch(0);
                t.assertTrue(b.use() && Arrays.equals(before.pixels(),MemoryItem.read(copy).pixels()),"Overworld exposure");
                q.setSneaking(false);
                t.assertTrue(b.use() && MemoryItem.read(copy).at().equals(before.at()),"Lost on return");
            }
            t.complete();
        },pack,floor,frame.point(-63,-276,0));
    }
}
