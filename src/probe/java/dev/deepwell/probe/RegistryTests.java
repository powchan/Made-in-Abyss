package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.wild.FieldJournal;
import java.util.TreeSet;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;

/** Count actual server registries, not the number of resource files.
 * Non-living entities are deliberately excluded from the bestiary total. */
public final class RegistryTests implements FabricGameTest {
    private static boolean ours(Identifier id) {return id.getNamespace().equals("deepwell");}

    @GameTest(templateName=EMPTY_STRUCTURE)
    public void loadedRegistries(TestContext t) {
        var world=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long blocks=Registries.BLOCK.getIds().stream().filter(RegistryTests::ours).count();
        int items=0,blockItems=0,eggs=0;
        for(var id:Registries.ITEM.getIds()) {
            if(!ours(id))continue;
            items++;
            var item=Registries.ITEM.get(id);
            if(item instanceof BlockItem)blockItems++;
            if(item instanceof SpawnEggItem)eggs++;
        }
        var living=new TreeSet<Identifier>();
        for(var id:Registries.ENTITY_TYPE.getIds()) {
            if(!ours(id))continue;
            var e=Registries.ENTITY_TYPE.get(id).create(world);
            if(e instanceof LivingEntity)living.add(id);
            if(e!=null)e.discard();
        }
        Deepwell.LOG.info("[REGISTRY] blocks={} items={} block_items={} eggs={} other_items={} living={}",
                blocks,items,blockItems,eggs,items-blockItems-eggs,living.size());
        t.assertTrue(blocks==496 && items==825 && eggs==64 && living.size()==72,
                "Registry counts "+blocks+" / "+items+" / "+eggs+" / "+living.size());
        var book=new TreeSet<Identifier>();
        for(int i=0;i<FieldJournal.COUNT;i++)
            book.add(Registries.ENTITY_TYPE.getId(FieldJournal.page(i).type()));
        t.assertTrue(book.equals(living),"Field guide and registered living entities differ");
        t.complete();
    }
}
