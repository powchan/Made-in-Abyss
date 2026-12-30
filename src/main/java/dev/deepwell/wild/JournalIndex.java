package dev.deepwell.wild;

import java.util.Arrays;
import java.util.stream.IntStream;

/**
 * Reading order is independent of the saved observation numbers. The splitjaw
 * keeps its original registry name but is filed in its usual home, the Fault.
 */
public final class JournalIndex {
    private JournalIndex() {}
    private static final int[][] CHAPTERS={
        {75,76,77,92}, {78,79,80,67}, {82,93,81,73}, {83,84,68,85,97},
        {87,94,86}, {70,71,95,88,90,91,74,72}, {89,96}
    };
    private static final int ROWS=9;
    private static final int[] OLD=IntStream.range(0,FieldJournal.COUNT)
            .filter(JournalIndex::archived).toArray();

    public record Location(boolean archive,int chapter,int row) {}

    public static boolean archived(int key){return key<67||key==69;}
    public static int last(boolean archive){return archive?(OLD.length-1)/ROWS:CHAPTERS.length-1;}
    public static int rows(boolean archive,int chapter){
        return archive?Math.min(ROWS,OLD.length-chapter*ROWS):CHAPTERS[chapter].length;
    }
    public static int key(boolean archive,int chapter,int row){
        return archive?OLD[chapter*ROWS+row]:CHAPTERS[chapter][row];
    }
    public static Location locate(int key){
        if(key<0||key>=FieldJournal.COUNT)throw new IllegalArgumentException("No such page "+key);
        if(archived(key)){
            int at=Arrays.binarySearch(OLD,key);
            return new Location(true,at/ROWS,at%ROWS);
        }
        for(int i=0;i<CHAPTERS.length;i++)for(int j=0;j<CHAPTERS[i].length;j++)
            if(CHAPTERS[i][j]==key)return new Location(false,i,j);
        throw new IllegalStateException("Unlisted field entry "+key);
    }
}
