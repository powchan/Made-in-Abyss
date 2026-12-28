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
        int items=0,blockItems=0,eggs=0,retired=0;
        for(var id:Registries.ITEM.getIds()) {
            if(!ours(id))continue;
            items++;
            var item=Registries.ITEM.get(id);
            if(item instanceof BlockItem)blockItems++;
            if(item instanceof SpawnEggItem)eggs++;
            if(dev.deepwell.explore.LegacyRituals.hidden(item))retired++;
        }
        var living=new TreeSet<Identifier>();
        var objects=new TreeSet<String>();
        for(var id:Registries.ENTITY_TYPE.getIds()) {
            if(!ours(id))continue;
            var e=Registries.ENTITY_TYPE.get(id).create(world);
            if(e instanceof LivingEntity)living.add(id);
            else if(e!=null)objects.add(id.getPath());
            if(e!=null)e.discard();
        }
        Deepwell.LOG.info("[REGISTRY] blocks={} items={} block_items={} eggs={} other_items={} living={}",
                blocks,items,blockItems,eggs,items-blockItems-eggs,living.size());
        t.assertTrue(blocks==531 && items==918 && eggs==88 && living.size()==96 && FieldJournal.COUNT==96,
                "Registry counts "+blocks+" / "+items+" / "+eggs+" / "+living.size());
        t.assertTrue(objects.equals(java.util.Set.of("balloon","seeker_gondola","diving_bell","remnant","flying_spine")),
                "Nonliving object mismatch "+objects);
        t.assertTrue(retired==245,"Unexpected number of compatibility items "+retired);
        var book=new TreeSet<Identifier>();
        for(int i=0;i<FieldJournal.COUNT;i++) {
            var page=FieldJournal.page(i);
            var id=Registries.ENTITY_TYPE.getId(page.type());
            t.assertTrue(book.add(id),"Duplicate journal entry "+id);
            var egg=SpawnEggItem.forEntity(page.type());
            if(page.elder()) t.assertTrue(egg==null,"Unexpected boss egg "+id);
            else t.assertTrue(egg!=null && Deepwell.id(id.getPath()+"_spawn_egg").equals(Registries.ITEM.getId(egg)),
                    "Missing egg or egg bound to the wrong species "+id);
        }
        t.assertTrue(book.equals(living),"Field guide and registered living entities differ");
        t.complete();
    }
}
