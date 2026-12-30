package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.Folio;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.probe.Explorer;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.Difficulty;

public final class JournalTests implements FabricGameTest {
    /** Read an old, full journal directly instead of asking the current writer to build it. */
    private static void checkOldJournal(TestContext c,UUID reader) {
        var tag=new NbtCompound();
        tag.putUuid("Explorer",reader);
        tag.putLongArray("Sightings",new long[]{-1L,0xffL}); // exactly bits 0..71
        tag.putLongArray("Studies",new long[]{Long.MIN_VALUE,0x84L}); // 63, 66 and 71
        var pages=new NbtList();
        pages.add(tag);
        var root=new NbtCompound();
        root.put("Pages",pages);
        var book=Folio.read(root);
        var seen=new BitSet();
        seen.set(0,72);
        var studied=new BitSet();
        for(int bit:new int[]{63,66,71})studied.set(bit);
        c.assertTrue(seen.equals(book.sightings(reader)) && studied.equals(book.studies(reader)),
                "Lost old journal bits or discovered a new species while upgrading");
        for(int bit=72;bit<FieldJournal.COUNT;bit++) {
            c.assertTrue(book.observe(reader,bit,false) && !book.observe(reader,bit,true),
                    "New observation or repeat study failed at "+bit);
            seen.set(bit);
            studied.set(bit);
        }
        c.assertTrue(!book.observe(reader,FieldJournal.COUNT,true),"Accepted an out-of-range journal entry");
        var restored=Folio.read(book.writeNbt(new NbtCompound()));
        c.assertTrue(seen.equals(restored.sightings(reader)) && studied.equals(restored.studies(reader)),
                "New studies displaced existing entries");
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=450)
    public void lookThroughAirNotWalls(TestContext c) {
        var w=c.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var q=new BlockPos(-70,263,69);
        Explorer.whenReady(c,w,()->{
            w.getServer().setDifficulty(Difficulty.NORMAL,true);
            for(int x=-1;x<=1;x++)for(int y=-1;y<=3;y++)for(int z=0;z<=11;z++)
                w.setBlockState(q.add(x,y,z),(y<0?Blocks.STONE:Blocks.AIR).getDefaultState(),Block.NOTIFY_LISTENERS);
            try(var a=new Explorer(c,"SurveyorOne");var b=new Explorer(c,"SurveyorTwo")){
                a.visit(w,q);b.visit(w,q.east());
                var f=Folio.get(w);var id=a.player.getUuid();
                var animal=(Resident)Species.get(Band.at(0),3).type.create(w);
                animal.refreshPositionAndAngles(q.getX()+.5,q.getY(),q.getZ()+8.5,0,0);
                animal.setAiDisabled(true);
                c.assertTrue(w.spawnEntity(animal),"Spawn failed");
                a.hands(FieldJournal.BOOK,null);
                a.player.setSneaking(true);a.player.setPitch(4);
                var cover=q.south(4);
                w.setBlockState(cover,Blocks.STONE.getDefaultState());w.setBlockState(cover.up(),Blocks.STONE.getDefaultState());
                a.use();
                c.assertTrue(f.sightings(id).isEmpty()&&FieldJournal.target(a.player)==null,"Occlusion bypass");
                w.setBlockState(cover,Blocks.AIR.getDefaultState());w.setBlockState(cover.up(),Blocks.AIR.getDefaultState());
                c.assertTrue(FieldJournal.target(a.player)==animal,"Cannot focus visible stag");
                a.player.getItemCooldownManager().remove(FieldJournal.BOOK);
                a.use();
                c.assertTrue(f.sightings(id).get(3)&&!f.studies(id).get(3),"No observation");
                a.hands(animal.kind().food(),null);a.player.setSneaking(false);
                a.visit(w,q.south(7));animal.interact(a.player,Hand.MAIN_HAND);
                c.assertTrue(f.studies(id).get(3),"Feeding not recorded");
                animal.discard();
                var enemy=Species.get(Band.at(0),4).type.create(w);
                enemy.refreshPositionAndAngles(q.getX()+.5,q.getY(),q.getZ()+9.5,0,0);
                c.assertTrue(w.spawnEntity(enemy),"Hunter spawn failed");
                enemy.damage(a.player.getDamageSources().playerAttack(a.player),1000f);
                c.assertTrue(f.studies(id).get(4),"Kill not recorded");
                var bId=b.player.getUuid();
                c.assertTrue(f.sightings(bId).isEmpty(),"Cross-player discovery leak");
                c.assertTrue(FieldJournal.COUNT==98 && Species.SITE_COUNT==31,"Expected 98 journal entries");
                checkOldJournal(c,bId);
                var types=new HashSet<EntityType<?>>();
                for(int i=0;i<FieldJournal.COUNT;i++){
                    var v=FieldJournal.page(i);types.add(v.type());
                    c.assertTrue(v.index()==i&&v.product()!=null,"Missing profile "+i);
                    if(i<63)c.assertTrue(v.type()==Species.get(Band.at(i/9),i%9).type,"Changed band entry "+i);
                    f.observe(bId,i,i%2==0);
                }
                c.assertTrue(types.size()==FieldJournal.COUNT,"Duplicate book entry");
                c.assertTrue(FieldJournal.page(63).type()==Fauna.LEAFEAR && FieldJournal.page(64).type()==Fauna.SPINEBACK
                        &&FieldJournal.page(65).type()==Fauna.LANTERN_CLAW && FieldJournal.page(66).type()==Fauna.EMPEROR,
                        "Pre-expansion entries must keep their saved bit positions");
                var ids=List.of("forest_carrion","goblets_orbpiercer","sea_lurefin","city_weaver","city_cook",
                        "city_turbinid","rim_crimsonjaw","city_mist",
                "rim_hammerbeak","rim_gankimasu","rim_gokouge","forest_rohana",
                "forest_ottobasu","forest_inbyo","fault_madokajack","fault_neritantan",
                "goblets_takeguma","goblets_onitsuchibashi","goblets_kuongatari","sea_kassyogashira",
                "sea_hamashirama","city_mizoujack","vortex_abductor","city_yadone",
                "city_daiokaburi","rim_sakawatari","fault_amakagame","sea_edusan","city_local","vortex_tidebird","goblets_springfish");
                for(int i=0;i<Species.SITE_COUNT;i++) {
                    var entry=FieldJournal.page(67+i);
                    var kind=Species.site(i);
                    c.assertTrue(kind.data.id().equals(ids.get(i)) && kind.data.slot()==i+9,"Changed site entry "+(67+i));
                    c.assertTrue(entry.type()==kind.type&&entry.product()==kind.reward()
                            &&entry.role().equals(kind.trader?"trader":kind.hunter?"hostile":i==Ecology.DAIO?"neutral":"friend"),"Wrong site profile "+i);
                }
                var save=Folio.read(f.writeNbt(new NbtCompound()));
                c.assertTrue(save.sightings(bId).cardinality()==FieldJournal.COUNT
                        &&save.studies(bId).cardinality()==(FieldJournal.COUNT+1)/2
                        &&save.studies(id).cardinality()==2,"Journal progress not durable");
                for(int i=0;i<FieldJournal.COUNT;i++)
                    c.assertTrue(save.sightings(bId).get(i)&&save.studies(bId).get(i)==(i%2==0),
                            "Study bit changed after reload at "+i);
            }
            c.complete();
        },q,q.south(11));
    }
}
