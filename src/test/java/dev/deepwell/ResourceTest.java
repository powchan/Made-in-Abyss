package dev.deepwell;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.deepwell.world.Stratum;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** The same paths are verified a second time on the remapped release jar. */
class ResourceTest {
    private static final String ASSETS = "/assets/deepwell/";
    private static final String DATA = "/data/deepwell/";

    private InputStream stream(String path) {
        var input = getClass().getResourceAsStream(path);
        assertNotNull(input, "Missing resource " + path);
        return input;
    }

    private JsonObject json(String path) throws IOException {
        try (var reader = new InputStreamReader(stream(path+".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test void positionalCuesHaveAudioAndCaptions() throws IOException {
        var index=json(ASSETS+"sounds");
        var zh=json(ASSETS+"lang/zh_cn");
        var en=json(ASSETS+"lang/en_us");
        assertEquals(Set.of("peep","signal","resonance","bellow","quills","shell","talons","wings"),index.keySet());
        for(String name:index.keySet()){
            var event=index.getAsJsonObject(name);
            String key=event.get("subtitle").getAsString();
            assertTrue(zh.has(key)&&en.has(key),key);
            assertEquals("deepwell:"+name,event.getAsJsonArray("sounds").get(0).getAsString());
            try(var clip=stream(ASSETS+"sounds/"+name+".ogg")){
                byte[] header=clip.readNBytes(65);
                assertEquals("OggS",new String(header,0,4,StandardCharsets.US_ASCII));
                assertEquals("vorbis",new String(header,29,6,StandardCharsets.US_ASCII));
                assertEquals(1,header[39],"Positional cues must be mono");
                assertTrue(clip.readAllBytes().length>3600,"Short clip "+name);
            }
        }
    }

    @Test void worldDataAndCodeAgree() throws IOException {
        var type = json(DATA+"dimension_type/abyss");
        assertEquals(Stratum.MIN_Y, type.get("min_y").getAsInt());
        assertEquals(Stratum.HEIGHT,type.get("height").getAsInt());
        assertEquals(Stratum.HEIGHT,type.get("logical_height").getAsInt());
        var strata = json(DATA+"dimension/abyss").getAsJsonObject("generator")
                .getAsJsonObject("biome_source").getAsJsonArray("strata");
        assertEquals(7,strata.size());
        for (var band : Stratum.values()) {
            assertEquals("deepwell:"+band.id,strata.get(band.ordinal()).getAsString());
            assertTrue(json(DATA+"worldgen/biome/"+band.id).has("effects"));
        }
    }

    @Test void translationsHaveMatchingFormatArguments() throws IOException {
        JsonObject zh = json(ASSETS+"lang/zh_cn"), en = json(ASSETS+"lang/en_us");
        assertEquals(zh.keySet(),en.keySet());
        for (String key : zh.keySet()) {
            String a = zh.get(key).getAsString(), b = en.get(key).getAsString();
            assertFalse(a.isBlank() || b.isBlank(),key);
            assertEquals(a.split("%s",-1).length,b.split("%s",-1).length,key);
        }
        for (var band : Stratum.values()) {
            assertTrue(zh.has(band.key()));
            assertTrue(zh.has("deepwell.curse."+band.id));
            assertTrue(zh.has("deepwell.note."+band.id));
        }
    }

    @Test void allFacingsAndSignalStatesHaveWorkingModels() throws IOException {
        for (String id : List.of("relay","deep_relay","gate","echo_ore","prism_ore","star_ore")) {
            var variants = json(ASSETS+"blockstates/"+id).getAsJsonObject("variants");
            if (id.contains("relay")) {
                assertEquals(8,variants.size());
                for (String direction : List.of("north","east","south","west")) {
                    for (boolean on : List.of(false,true))
                        assertTrue(variants.has("facing="+direction+",powered="+on));
                }
            }
            for (var entry : variants.entrySet()) {
                String model=entry.getValue().getAsJsonObject().get("model").getAsString().substring("deepwell:".length());
                checkModel(model);
            }
            if (!id.equals("gate")) checkModel("item/"+id);
        }
        for(String item : List.of("star_compass","bedrock_drill","field_meter","echo_flake","prism","wellstar","star_chime"))
            checkModel("item/"+item);
    }

    private void checkCompassRecipe() throws IOException {
        String id="deepwell:star_compass";
        var recipe=json(DATA+"recipes/star_compass");
        assertEquals("minecraft:crafting_shaped",recipe.get("type").getAsString());
        assertEquals(JsonParser.parseString("[\" D \",\"CPC\",\" R \"]"),recipe.get("pattern"));
        var key=recipe.getAsJsonObject("key");
        assertEquals("minecraft:diamond",key.getAsJsonObject("D").get("item").getAsString());
        assertEquals("minecraft:copper_ingot",key.getAsJsonObject("C").get("item").getAsString());
        assertEquals("minecraft:compass",key.getAsJsonObject("P").get("item").getAsString());
        assertEquals("minecraft:redstone",key.getAsJsonObject("R").get("item").getAsString());
        assertEquals(id,recipe.getAsJsonObject("result").get("item").getAsString());
        assertEquals(1,recipe.getAsJsonObject("result").get("count").getAsInt());
        var unlock=json(DATA+"advancements/recipes/star_compass");
        assertEquals(id,unlock.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());
        var conditions=unlock.getAsJsonObject("criteria").getAsJsonObject("have").getAsJsonObject("conditions");
        assertEquals("minecraft:diamond",conditions.getAsJsonArray("items").get(0).getAsJsonObject()
                .getAsJsonArray("items").get(0).getAsString());
        assertNull(getClass().getResource(DATA+"recipes/bedrock_drill.json"));
        assertNull(getClass().getResource(DATA+"advancements/recipes/bedrock_drill.json"));
    }

    private void checkModel(String path) throws IOException {
        JsonObject model=json(ASSETS+"models/"+path);
        if (!model.has("textures")) {
            String parent=model.get("parent").getAsString();
            if(parent.startsWith("deepwell:"))checkModel(parent.substring("deepwell:".length()));
            return;
        }
        for(var element : model.getAsJsonObject("textures").entrySet()) {
            String value=element.getValue().getAsString();
            if (!value.startsWith("deepwell:")) continue;
            try(var in=stream(ASSETS+"textures/"+value.substring("deepwell:".length())+".png")) {
                var im=ImageIO.read(in);
                assertNotNull(im);
                assertEquals(0,im.getHeight()%im.getWidth(),value);
                assertTrue(im.getWidth()==16 || im.getWidth()==32);
            }
        }
    }

    @Test void releaseCodeUsesIsolatedDataPaths() throws Exception {
        checkCompassRecipe();
        var meta=json("/fabric.mod");
        assertEquals("deepwell",meta.get("id").getAsString());
        var entrypoints=meta.getAsJsonObject("entrypoints");
        assertEquals(Set.of("main","client","server"),entrypoints.keySet());
        assertEquals(1,entrypoints.getAsJsonArray("server").size());
        assertEquals(RegistryPreparation.class.getName(), entrypoints.getAsJsonArray("server").get(0).getAsString());
        assertTrue(net.fabricmc.api.DedicatedServerModInitializer.class.isAssignableFrom(RegistryPreparation.class));
        assertFalse(meta.toString().contains("probe"));
        assertFalse(meta.get("version").getAsString().contains("$"));
        // Vanilla itself ships a flat preset on the test classpath. Check the
        // mod's own processed resource directory instead of that entire classpath.
        Path root = Path.of(getClass().getResource("/fabric.mod.json").toURI()).getParent();
        assertTrue(Files.isRegularFile(root.resolve("data/deepwell/dimension/abyss.json")));
        assertFalse(Files.exists(root.resolve("data/minecraft/worldgen")));
        assertFalse(Files.exists(root.resolve("data/minecraft/dimension")));
    }
}
