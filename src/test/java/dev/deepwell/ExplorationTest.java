package dev.deepwell;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.deepwell.explore.Relic;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Landmark;
import dev.deepwell.world.Prospect;
import dev.deepwell.world.Stratum;
import java.nio.file.*;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExplorationTest {
    private static final Path ROOT = Path.of("src/main/resources");
    private static final Path ART = ROOT.resolve("assets/deepwell");
    private static JsonObject json(Path name) throws IOException { return JsonParser.parseString(Files.readString(name)).getAsJsonObject(); }

    @Test void pairedSignsAndCrownHaveUniquePersistentBits() {
        int seen=0;
        for (var s:Stratum.values()) {
            for (int side=0;side<2;side++) {
                var r=Relic.find(s,side==1);
                assertEquals(0,r.bit & seen);
                assertTrue(r.signal()>=3 && r.signal()<=15 && r.signal()%3==0);
                seen|=r.bit;
            }
        }
        assertEquals(0,seen & Relic.ABYSS_CROWN.bit);
        assertEquals(Relic.COLLECTION,seen);
        int all=0;
        for(var r:Relic.values()){
            assertEquals(0,all&r.bit);
            all|=r.bit;
            assertEquals(r.current(),(seen&r.bit)!=0);
        }
        assertEquals(14,Relic.counted(all));
        assertEquals(2,Relic.LIFE_STONE.grade);
        assertEquals(Relic.LIFE_STONE,Relic.find(Stratum.SEA,true));
        assertEquals(Relic.STAR_COMPASS.bit|Relic.LIFE_STONE.bit,seen&16383);
        assertEquals(1<<14,Relic.ABYSS_CROWN.bit);
    }

    @Test void digPlansAreLocalReproducibleAndClearOfLandmarks() {
        for (Stratum s:Stratum.values()) {
            int count=0;
            Set<Integer> turns=new HashSet<>();
            for(long seed:new long[]{0,750714,Long.MAX_VALUE,-423125}) {
                Landform land=new Landform(seed);
                int before=count;
                for(int cx=-24;cx<24;cx++)for(int cz=-24;cz<24;cz++) {
                    var site = Prospect.plan(seed,land,cx,cz,s);
                    assertEquals(site,Prospect.plan(seed,land,cx,cz,s));
                    if (site==null) continue;
                    var landmark=Landmark.forCell(seed,land,0,0,s);
                    assertFalse(landmark.overlaps(site.x(),site.y(),site.z()));
                    for(boolean moon:new boolean[]{false,true}){
                        int bx=site.bedX(moon),bz=site.bedZ(moon);
                        int u=Math.abs(landmark.u(bx,bz)),v=landmark.v(bx,bz);
                        assertTrue(u>35 || Math.abs(v)>37,"Digging under construction "+site);
                        assertTrue(u>6 || v< -46 || v> -31,"Digging under path "+site);
                    }
                    count++;
                    turns.add(site.turn());
                    assertTrue(site.y()>=s.bottom()+3 && site.y()<=s.top()-8);
                    assertTrue(land.column(site.x(),site.z()).radius>=22);
                    assertTrue(site.bedX(true)!=site.bedX(false)||site.bedZ(true)!=site.bedZ(false));
                    for(int x:new int[]{-5,5})for(int z:new int[]{-5,5}) {
                        assertEquals(cx,site.px(x,z)>>4);
                        assertEquals(cz,site.pz(x,z)>>4);
                    }
                }
                assertTrue(count-before>=6,"No viable dig circuit in "+s+" seed "+seed+" count "+(count-before));
            }
            assertEquals(4,turns.size());
            assertTrue(count>=24 && count<=1024,"Sparse or colliding sites in "+s);
        }
    }

    @Test void oldWorldIdentityAndLegacyConfiguration() throws Exception {
        var metadata=json(ROOT.resolve("fabric.mod.json"));
        assertEquals("Made in Abyss（来自深渊）",metadata.get("name").getAsString());
        assertEquals("deepwell",metadata.get("id").getAsString());
        var cfg=new com.google.gson.Gson().fromJson("{\"strictLastDive\":false,\"restTicks\":45}",Tuning.class);
        assertTrue(cfg.valid());
        assertFalse(new com.google.gson.Gson().toJson(cfg).contains("strictLastDive"));
        assertEquals(45,cfg.restTicks);
    }

    @Test void newJournalPagesKeepTheirSlotsAndHaveEggsAndNotes() throws IOException {
        var entries=JsonParser.parseString(Files.readString(ROOT.resolve("deepwell-site-fauna.json"))).getAsJsonArray();
        var expected=List.of("forest_carrion","goblets_orbpiercer","sea_lurefin","city_weaver","city_cook",
                "city_turbinid","rim_crimsonjaw","city_mist",
                "rim_hammerbeak","rim_gankimasu","rim_gokouge","forest_rohana",
                "forest_ottobasu","forest_inbyo","fault_madokajack","fault_neritantan",
                "goblets_takeguma","goblets_onitsuchibashi","goblets_kuongatari","sea_kassyogashira",
                "sea_hamashirama","city_mizoujack","vortex_abductor","city_yadone",
                "city_daiokaburi","rim_sakawatari","fault_amakagame","sea_edusan","city_local","vortex_tidebird","goblets_springfish");
        assertEquals(expected.size(),entries.size());
        var ids=new HashSet<String>();
        var zh=json(ART.resolve("lang/zh_cn.json"));
        var en=json(ART.resolve("lang/en_us.json"));
        for(var names:List.of(zh,en)) {
            var progress=names.get("deepwell.journal.progress").getAsString();
            assertTrue(progress.contains(Integer.toString(expected.size()-1)) && !progress.contains(Integer.toString(expected.size()+67)),progress);
        }
        for(var element:entries) {
            var profile=element.getAsJsonObject();
            var id=profile.get("id").getAsString();
            assertTrue(ids.add(id),id);
            int slot=profile.get("slot").getAsInt()-9;
            assertTrue(slot>=0 && slot<expected.size(),id);
            assertEquals(expected.get(slot),id,"Changed saved journal slot "+(slot+67));
            assertEquals(id,profile.get("layer").getAsString()+"_"+profile.get("skill").getAsString());
            var egg=json(ART.resolve("models/item/"+id+"_spawn_egg.json"));
            assertEquals("minecraft:item/template_spawn_egg",egg.get("parent").getAsString(),id);
            assertTrue(profile.get("tint").getAsString().matches("[0-9a-fA-F]{6}"),id);
            for(var names:List.of(zh,en)) {
                for(String key:List.of("entity.deepwell."+id,"item.deepwell."+id+"_spawn_egg","deepwell.journal.note."+id))
                    assertTrue(names.has(key) && !names.get(key).getAsString().isBlank(),key);
            }
            var skin=ImageIO.read(ART.resolve("textures/entity/"+id+".png").toFile());
            assertNotNull(skin,id);
            assertEquals(128,skin.getWidth(),id);
            assertEquals(128,skin.getHeight(),id);
        }
        assertEquals(Set.copyOf(expected),ids);
        var data=ROOT.resolve("data/deepwell");
        var retired=new HashSet<>(List.of("calling_bell","relay","deep_relay"));
        var bosses=new HashSet<>(List.of("abyss_emperor"));
        for(var entry:JsonParser.parseString(Files.readString(ROOT.resolve("deepwell-depths.json"))).getAsJsonArray()) {
            var band=entry.getAsJsonObject();
            for(String key:List.of("altar","arm","trophy","token_hunt","token_forage"))
                retired.add(band.get("id").getAsString()+"_"+key);
            for(var entity:band.getAsJsonArray("animals"))
                if(entity.getAsJsonObject().get("slot").getAsInt()==8)
                    bosses.add(entity.getAsJsonObject().get("id").getAsString());
        }
        assertEquals(38,retired.size());
        assertEquals(8,bosses.size());
        for(String id:retired) {
            assertFalse(Files.exists(data.resolve("recipes/"+id+".json")),id);
            assertFalse(Files.exists(data.resolve("advancements/recipes/"+id+".json")),id);
        }
        for(String id:bosses) {
            var loot=json(data.resolve("loot_tables/entities/"+id+".json"));
            assertEquals("minecraft:entity",loot.get("type").getAsString(),id);
            assertEquals(0,loot.getAsJsonArray("pools").size(),id);
        }
    }

    @Test void reliefMapUsesExactlyOneImprintFromEveryLayer() throws IOException {
        var recipe=json(ROOT.resolve("data/deepwell/recipes/vortex_atlas.json"));
        assertEquals("minecraft:crafting_shapeless",recipe.get("type").getAsString());
        assertEquals("deepwell:vortex_atlas",recipe.getAsJsonObject("result").get("item").getAsString());
        var expected=new HashSet<String>();
        expected.add("minecraft:compass");
        for(var layer:Stratum.values()) {
            var id=layer.id;
            expected.add("deepwell:"+id+"_imprint");
            assertTrue(Files.isRegularFile(ART.resolve("blockstates/"+id+"_landmark.json")),id);
            assertTrue(Files.isRegularFile(ART.resolve("models/item/"+id+"_imprint.json")),id);
        }
        for(var part:recipe.getAsJsonArray("ingredients")) {
            var item=part.getAsJsonObject().get("item").getAsString();
            assertTrue(expected.remove(item),"Unexpected or duplicate ingredient "+item);
        }
        assertTrue(expected.isEmpty(),"Missing atlas ingredients "+expected);
    }

    @Test void modelsTexturesTranslationsAndAllRecipeUnlocksResolve() throws Exception {
        var names=json(ART.resolve("lang/zh_cn.json"));
        int models=0;
        for(String folder:List.of("models/block","models/item")) {
            try(var stream=Files.list(ART.resolve(folder))) {
                for (Path f:stream.toList()) {
                    models++;
                    var model=json(f);
                    if(model.has("parent")) {
                        String parent=model.get("parent").getAsString();
                        if(parent.startsWith("deepwell:")) assertTrue(Files.exists(ART.resolve("models/"+parent.substring(9)+".json")),parent);
                    }
                    if(!model.has("textures"))continue;
                    for(var t:model.getAsJsonObject("textures").entrySet()) {
                        String token=t.getValue().getAsString();
                        if(!token.startsWith("deepwell:")) continue;
                        var png=ART.resolve("textures/"+token.substring(9)+".png");
                        assertTrue(Files.exists(png),png.toString());
                        var im=ImageIO.read(png.toFile());
                        assertNotNull(im);
                        assertTrue(im.getWidth()>0 && im.getHeight()%im.getWidth()==0);
                    }
                }
            }
        }
        assertTrue(models>140);
        try(var stream=Files.list(ART.resolve("blockstates"))) {
            for(Path f:stream.toList()) {
                assertTrue(names.has("block.deepwell."+f.getFileName().toString().replace(".json","")),f.toString());
                var state=json(f);
                var values=new java.util.ArrayList<JsonObject>();
                if(state.has("variants"))state.getAsJsonObject("variants").entrySet().forEach(e->{
                    var value=e.getValue();
                    if(value.isJsonArray())value.getAsJsonArray().forEach(m->values.add(m.getAsJsonObject()));
                    else values.add(value.getAsJsonObject());
                });
                else state.getAsJsonArray("multipart").forEach(e->values.add(e.getAsJsonObject().getAsJsonObject("apply")));
                assertFalse(values.isEmpty(),f.toString());
                for(var v:values) {
                    var id=v.get("model").getAsString();
                    assertTrue(Files.exists(ART.resolve("models/"+id.substring(9)+".json")),id);
                }
            }
        }
        for(var r:Relic.values()) {
            assertTrue(Files.exists(ART.resolve("models/item/"+r.id+".json")));
            assertTrue(names.has("item.deepwell."+r.id+".tip"));
            assertTrue(names.has("deepwell.grade."+r.grade));
        }
        for(String entity:List.of("leafear","spineback","lantern_claw","abyss_emperor")) {
            var skin=ImageIO.read(ART.resolve("textures/entity/"+entity+".png").toFile());
            assertEquals(128,skin.getWidth());
            assertEquals(128,skin.getHeight());
        }
        var data=ROOT.resolve("data/deepwell");
        try(var stream=Files.list(data.resolve("recipes"))) {
            for(Path recipe:stream.toList()) {
                var unlock=json(data.resolve("advancements/recipes").resolve(recipe.getFileName()));
                assertEquals("deepwell:"+recipe.getFileName().toString().replace(".json",""),
                        unlock.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());
                var obj=json(recipe).get("result");
                var out=obj.isJsonPrimitive()?obj.getAsString():obj.getAsJsonObject().get("item").getAsString();
                if (out.startsWith("deepwell:")) assertTrue(Files.exists(ART.resolve("models/item/"+out.substring(9)+".json")),out);
            }
        }
    }
}
