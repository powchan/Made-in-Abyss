package dev.deepwell.wild;

import dev.deepwell.explore.Catalog;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import static dev.deepwell.wild.Ecology.*;
import static java.lang.Math.*;

/**
 * Spawn near a live habitat, not just a matching Y. Each party shares a
 * local cap. Lookups use the already loaded WorldChunk, including marker
 * checks at the edge of a player's simulation distance.
 */
final class Niches {
    private final ServerWorld world;
    private final BlockPos here;
    private final Landmark a,site;
    private final Landform land;
    private final long seed;
    private final boolean safe;

    Niches(ServerWorld w,ServerPlayerEntity p,Stratum layer) {
        world=w;here=p.getBlockPos();
        seed=Surveyor.seed(w);
        land=new Landform(seed);
        a=Transect.frame(seed,land,layer);
        site=Landmark.forCell(seed,land,0,0,layer);
        safe=p.isCreative()||w.getDifficulty()==Difficulty.PEACEFUL;
    }
    private boolean near(BlockPos p,int radius){return p.getSquaredDistance(here)<=radius*radius;}
    private boolean marked(BlockPos p,Block b){
        if(!near(p,59))return false;
        var chunk=world.getChunkManager().getWorldChunk(p.getX()>>4,p.getZ()>>4);
        return chunk!=null&&chunk.getBlockState(p).isOf(b);
    }
    private boolean fauna(int index,int cap,int separation,BlockPos... points){
        Species s=Species.site(index);
        if(s.hunter&&safe)return false;
        int start=world.random.nextInt(points.length);
        for(int i=0;i<points.length;i++) {
            var pos=points[(i+start)%points.length];
            if(!near(pos,48)||!world.isChunkLoaded(pos)||Stratum.at(pos.getY())!=a.layer())continue;
            if(world.isPlayerInRange(pos.getX()+.5,pos.getY(),pos.getZ()+.5,separation))continue;
            var area=new Box(pos).expand(index==SAKA||index==GIANT?64:30,index==GIANT?50:22,index==SAKA||index==GIANT?64:30);
            if(world.getEntitiesByType(s.type,area,Entity::isAlive).size()>=cap)return false;
            if(s.hunter?world.getEntitiesByClass(HostileEntity.class,area,Entity::isAlive).size()>=5
                    :world.getEntitiesByClass(Resident.class,area,Entity::isAlive).size()>=11)return false;
            if(s.spawn(world,pos,SpawnReason.NATURAL)!=null)return true;
        }
        return false;
    }
    /** Returns after at most one animal, except for the two to four small
     * animals which naturally share a root. Check both sides of a room even
     * when the chart marker itself lies outside simulation distance. */
    boolean visit() {
        if(!world.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING))return false;
        int r=world.random.nextInt(10);
        if(r<4&&perch())return true;
        return switch(a.layer()){
            case RIM -> rim(r);
            case FOREST -> forest(r);
            case FAULT -> fault(r);
            case GOBLETS -> garden(r);
            case SEA -> lake(r);
            case CITY -> city(r);
            case VORTEX -> vortex();
        };
    }
    boolean perch(){
        var nest=BeakRoost.marker(a);
        return nest!=null&&marked(nest,Catalog.BEAK_NEST)
                &&world.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)
                &&fauna(HAMMER,3,4,nest.up(),nest.up(2));
    }
    boolean pool(){
        return a.layer()==Stratum.RIM&&world.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)
                &&marked(dev.deepwell.world.StoneSteps.tidePool(a),Blocks.SEA_LANTERN)
                &&fauna(TROUT,3,3,a.point(17,213,-41),a.point(20,213,-41),a.point(22,213,-41));
    }
    private boolean rim(int r){
        if(r>=6&&pool())return true;
        if(r<3 && marked(a.point(-2,254,-78),Catalog.RIM_SEAL)
                &&fauna(SAKA,1,15,a.point(7,262,-47),a.point(-14,258,-38),a.point(20,266,-53)))return true;
        if(!marked(site.point(0,1,3),dev.deepwell.depth.Band.of(Stratum.RIM).block("landmark")))return false;
        if((r&1)==0&&marked(site.point(10,1,1),Catalog.SILK_LINE)
                &&fauna(SNARE,1,8,site.point(10,1,2),site.point(11,1,1)))return true;
        if(r<7&&fauna(TROUT,4,4,site.point(-11,-1,-3),site.point(-13,-1,-4),
                site.point(-9,-2,-5),site.point(-11,-1,-1)))return true;
        return fauna(HAMMER,3,5,site.point(-11,4,-7),site.point(4,6,-13),site.point(-9,5,4));
    }
    // The regional cooldown and the outer 64-block density check in
    // Habitat.shallow apply to nesting birds as well as wanderers.
    boolean roost(){
        if(safe||a.layer()!=Stratum.FOREST||
                !world.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING))return false;
        for(int[] n:new int[][]{{-56,158,-34},{-58,166,-55},{-45,156,-59}}){
            var nest=a.point(n[0],n[1],n[2]);
            if(marked(nest,Blocks.HAY_BLOCK)&&marked(a.point(n[0]+2,n[1]+1,n[2]),Blocks.BONE_BLOCK)
                    &&fauna(CARRION,1,24,nest.up()))return true;
        }
        return false;
    }
    private boolean forest(int r){
        if(marked(site.point(-21,18,-55),Blocks.STRIPPED_SPRUCE_WOOD)
                &&marked(site.point(-20,18,-55),Blocks.MOSS_BLOCK)
                &&fauna(MONKEY,2,5,site.point(-19,19,-55),site.point(-21,19,-55)))return true;
        if(!marked(a.point(0,120,-70),Catalog.UPSTREAM))return false;
        if(r<4&&fauna(OTTO,1,11,a.point(7,108,-67),a.point(-8,108,-65)))return true;
        if(r>4&&fauna(MONKEY,2,5,a.point(8,139,-52),a.point(-8,139,-52),
                a.point(10,140,-60),a.point(-14,140,-62)))return true;
        for(int sign:new int[]{1,-1})for(int i=4;i<=10;i+=3) {
            var p=a.point(i*sign,111,-62+world.random.nextInt(7));
            if(marked(p.down(),Blocks.WATER)&&fauna(ROHANA,4,3,p))return true;
        }
        return false;
    }
    private boolean fault(int r){
        int u=25,hive=Transect.passY(u),mouth=Transect.passV(u)-10;
        if(marked(a.point(u,hive,mouth),Catalog.PITCHER)){
            if(r<5&&fauna(AMA,1,5,a.point(u,hive+1,mouth+2),a.point(u-1,hive+1,mouth+2)))return true;
            if(fauna(MOUSE,3,4,a.point(u-2,hive+1,mouth+2),a.point(u+2,hive+1,mouth+2),
                    a.point(u+1,hive+1,mouth+3)))return true;
        }
        int x=-15,y=Transect.passY(x),v=Transect.passV(x)-10;
        if(marked(a.point(x,y+5,v),Catalog.ROOT)){
            int n=0;
            for(int i:new int[]{-2,1,-1,2})if(fauna(MOUSE,4,5,a.point(x+i,y+1,v)))n++;
            if(n>0)return true;
        }
        int lip=Transect.passY(7);
        if(r>=5&&marked(a.point(7,lip+3,-37),Catalog.FRUIT_VINE)
                &&fauna(MOUSE,2,5,a.point(7,lip+1,-35),a.point(6,lip+1,-33),a.point(8,lip+1,-34)))return true;
        if(r<5&&marked(site.point(-14,1,1),Blocks.HAY_BLOCK)
                &&marked(site.point(-14,0,1),Blocks.DARK_OAK_WOOD)
                &&fauna(JACK,1,18,site.point(-14,3,1),site.point(-14,4,1)))return true;
        if(r<6)for(int j:new int[]{-32,7,41}){
            int h=Transect.passY(j);
            if(marked(a.point(j,h,-35),Blocks.DRIPSTONE_BLOCK)
                    &&fauna(JACK,1,18,a.point(j,h+3,-28),a.point(j,h+4,-17)))return true;
        }
        return false;
    }
    /** The whole party shares one guardian in the cluster. An intact wet
     * pore and an intact broad lip are required. Do not scan the chunks or
     * let a lamp in a distant house act as a substitute spawn marker. */
    boolean guard(CupBasin cup) {
        if(cup==null||safe||a.layer()!=Stratum.GOBLETS||
                !world.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING))return false;
        BlockPos p=cup.lip();
        if(!near(p,48)||Stratum.at(p.getY())!=Stratum.GOBLETS
                || !marked(cup.pore(),Catalog.STEAM)||!marked(cup.pore().up(),Blocks.WATER)
                || !marked(p.down(),Catalog.CUP_SKIN)
                || world.isPlayerInRange(p.getX()+.5,p.getY(),p.getZ()+.5,21))return false;
        var s=Species.site(ORB);
        var area=new Box(p).expand(64,44,64);
        if(!world.getEntitiesByType(s.type,area,Entity::isAlive).isEmpty()||
                world.getEntitiesByClass(HostileEntity.class,area,Entity::isAlive).size()>=7)return false;
        if(s.spawn(world,p,SpawnReason.NATURAL) instanceof Hunter h){
            h.guardBasin(p);
            return true;
        }
        return false;
    }
    private boolean basin(){
        int side=world.random.nextBoolean()?1:-1;
        if(guard(CupBasin.garden(a,side))||guard(CupBasin.garden(a,-side)))return true;
        // Try four candidates around the explorer. Reproduce only their
        // terrain columns, on at most four out of ten six-second visits.
        int gx=floorDiv(here.getX(),CupBasin.SPACING);
        int gz=floorDiv(here.getZ(),CupBasin.SPACING);
        int start=world.random.nextInt(25);
        for(int i=0;i<4;i++){
            int cell=(start+i*7)%25;
            if(guard(CupBasin.wild(seed,land,gx+cell%5-2,gz+cell/5-2)))return true;
        }
        return false;
    }
    boolean spring(){
        if(a.layer()!=Stratum.GOBLETS||!world.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)
                ||!marked(RefugeSpring.vent(site),Catalog.STEAM)||!marked(RefugeSpring.vent(site).down(),Catalog.TERRACE))
            return false;
        var q=RefugeSpring.deep(site);
        return fauna(BATHER,4,3,q,q.west(),q.east(),q.south(),q.north());
    }
    private boolean garden(int r){
        if(r>=6&&spring())return true;
        if(!safe&&r<4&&basin())return true;
        if(r<5&&marked(a.point(-16,-38,-46),Catalog.NEST)&&fauna(ONI,2,6,
                  a.point(-14,-35,-48),a.point(-18,-36,-46)))return true;
        if(r<7){
            for(int[] cup:new int[][]{{20,6,16},{-23,3,13},{15,2,-18}}){
                var p=site.point(cup[0],cup[1],cup[2]);
                if(marked(p,Catalog.STEAM)&&fauna(TROUT,2,4,p.up(),p.up().east()))return true;
            }
        }
        if(!marked(a.point(-12,Transect.gardenY(-12,-59)+1,-58),Catalog.CASE))return false;
        for(int i:new int[]{-16,-9,-20,-5}){
            int z=i%2==0?-62:-50;
            var p=a.point(i,Transect.gardenY(i,z)+1,z);
            if(marked(p.down(),Blocks.MOSS_BLOCK)&&fauna(BEAR,2,8,p))return true;
        }
        return false;
    }
    private boolean lake(int r){
        if(r<7&&marked(a.point(68,-169,0),Catalog.SCOUR)){
            for(int i:new int[]{68,66,71}){
                int y=-170+(int)round(1.1+1.4*sin(i*.37));
                var q=a.point(i,y+1,0);
                if(marked(q.down(),Catalog.SCOUR)&&fauna(STINGER,1,14,q))return true;
            }
        }
        if(r<4&&marked(site.point(0,0,17),Catalog.CRADLE)
                &&marked(site.point(0,-22,23),Blocks.WATER)
                &&fauna(EDU,1,6,site.point(0,-22,23),site.point(0,-24,11)))return true;
        if(r<4&&marked(a.point(0,-136,-58),Blocks.WATER)
                &&fauna(EDU,1,7,a.point(-8,-138,-61),a.point(9,-138,-56),a.point(0,-138,-65)))return true;
        for(int i:new int[]{-10,9,-4,6}) {
            var p=a.point(i,-136,-60+world.random.nextInt(16));
            if(marked(p,Blocks.WATER)&&fauna(HAMA,5,4,p))return true;
        }
        return false;
    }
    private boolean city(int r){
        if(r<4&&marked(site.point(-3,1,-28),Catalog.TOLL)
                &&fauna(MIST,1,20,site.point(0,2,-52),site.point(1,2,-55)))return true;
        if(marked(a.point(-63,-276,0),Catalog.CASE)){
            if(r<3&&fauna(SAKA,1,15,a.point(-63,-270,13),a.point(-47,-271,-6),a.point(-79,-271,-7)))return true;
            if(fauna(YADONE,3,4,a.point(-59,-276,3),a.point(-69,-276,-3),a.point(-62,-276,6),
                    a.point(-64,-276,-10),a.point(-49,-276,5),a.point(-70,-276,-10)))return true;
        }
        if(!marked(a.point(52,-224,8),Catalog.CASE))return false;
        // Keep the burrow mouths off the raised cornice. A visitor by the
        // cauldron may be within the separation radius of the first ledge.
        if(r>=6&&fauna(DAIO,1,5,a.point(60,-224,0),a.point(60,-224,-13),a.point(70,-224,-1)))return true;
        return fauna(MIZOU,3,4,a.point(72,-224,-10),a.point(68,-224,-14),a.point(66,-224,-2));
    }
    private boolean vortex(){
        if(TideFlock.here(world,a,here)&&world.random.nextInt(3)==0
                &&fauna(FLOCK,2,7,a.point(58,-340,-44),a.point(62,-342,-52),
                  a.point(50,-337,-56),a.point(60,-343,-33)))return true;
        if(safe||world.random.nextInt(3)!=0)return false;
        int closest=(int)round((-296-here.getY())*Transect.LAST_STEP/70.0);
        for(int d:new int[]{24,-24,30,-30}){
            int i=closest+d;
            if(i<0||i>Transect.LAST_STEP)continue;
            var q=a.point(Transect.spiralX(i),Transect.spiralY(i),Transect.spiralZ(i));
            if((marked(q,Catalog.RIB)||marked(q,Catalog.VEIN))&&fauna(GIANT,1,18,q.up(4),q.up(3)))return true;
        }
        return false;
    }
}
