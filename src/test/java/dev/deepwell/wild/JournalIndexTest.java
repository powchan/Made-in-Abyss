package dev.deepwell.wild;

import com.google.gson.JsonParser;
import dev.deepwell.world.Stratum;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.BitSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JournalIndexTest {
    @Test void everySavedBitHasOneRowAndRoundTrips() {
        var keys=new BitSet();
        for(boolean archive : new boolean[]{false,true}) {
            int end=JournalIndex.last(archive);
            for(int i=0;i<=end;i++){
                int rows=JournalIndex.rows(archive,i);
                assertTrue(rows>0&&rows<=9,"Chapter must fit the navigation area");
                for(int j=0;j<rows;j++){
                    int key=JournalIndex.key(archive,i,j);
                    assertFalse(keys.get(key),"Duplicate observation "+key);
                    keys.set(key);
                    assertEquals(key<67||key==69,archive);
                    assertEquals(new JournalIndex.Location(archive,i,j),JournalIndex.locate(key));
                }
            }
        }
        assertEquals(FieldJournal.COUNT,keys.nextClearBit(0));
        assertEquals(FieldJournal.COUNT,keys.cardinality());
        assertThrows(IllegalArgumentException.class,()->JournalIndex.locate(-1));
        assertThrows(IllegalArgumentException.class,()->JournalIndex.locate(FieldJournal.COUNT));
    }

    @Test void eachCurrentSpeciesAppearsUnderItsHomeLayer() throws IOException {
        try(var in=getClass().getResourceAsStream("/deepwell-site-fauna.json")) {
            assertNotNull(in);
            var list=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonArray();
            assertEquals(FieldJournal.COUNT,67+list.size());
            assertEquals(Stratum.values().length,JournalIndex.last(false)+1);
            for(int i=0;i<list.size();i++){
                var record=list.get(i).getAsJsonObject();
                String id=record.get("id").getAsString();
                var place=JournalIndex.locate(67+i);
                if(id.equals("sea_lurefin")){assertTrue(place.archive());continue;}
                assertFalse(place.archive(),id);
                String home=id.equals("rim_crimsonjaw")?"fault":record.get("layer").getAsString();
                assertEquals(home,Stratum.values()[place.chapter()].id,id);
            }
        }
    }
}
