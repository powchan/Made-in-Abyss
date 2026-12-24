package dev.deepwell;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.deepwell.explore.Relic;
import dev.deepwell.world.Landform;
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
        assertEquals(32767,seen | Relic.ABYSS_CROWN.bit);
    }

    @Test void sevenLandmarkPlansAreLocalReproducibleAndAccessible() {
        for (Stratum s:Stratum.values()) {
            int count=0;
            Set<Integer> turns=new HashSet<>();
            for(long seed:new long[]{0,750714,Long.MAX_VALUE,-423125}) {
                Landform land=new Landform(seed);
                for(int cx=-24;cx<24;cx++)for(int cz=-24;cz<24;cz++) {
                    var site = Prospect.plan(seed,land,cx,cz,s);
                    assertEquals(site,Prospect.plan(seed,land,cx,cz,s));
                    if (site==null) continue;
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
            }
            assertEquals(4,turns.size());
            assertTrue(count>250 && count<=2304,"Sparse or colliding sites in "+s);
        }
    }

    @Test void oldWorldIdentityAndNonlethalDefault() throws Exception {
        var metadata=json(ROOT.resolve("fabric.mod.json"));
        assertEquals("Made in Abyss（来自深渊）",metadata.get("name").getAsString());
        assertEquals("deepwell",metadata.get("id").getAsString());
        assertFalse(new Tuning().strictLastDive);
        var cfg=new com.google.gson.Gson().fromJson("{\"restTicks\":45}",Tuning.class);
        assertTrue(cfg.valid());
        assertFalse(cfg.strictLastDive);
        assertEquals(45,cfg.restTicks);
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
                if(state.has("variants"))state.getAsJsonObject("variants").entrySet().forEach(e->values.add(e.getValue().getAsJsonObject()));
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
