package dev.deepwell.wild;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.Catalog;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.control.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.*;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

import java.util.*;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** 7 food webs. Each identity is registered once on both sides, before any world is opened. */
public final class Species {
    private static final Map<EntityType<?>,Species> INDEX=new IdentityHashMap<>();
    private static final Species[][] FAUNA=new Species[7][9];
    private static final Gson GSON=new Gson();
    public static final int SITE_COUNT=31;
    private static final Species[] SITES=new Species[SITE_COUNT];
    private static final JsonArray EXTRAS=extraDefinitions();
    private static JsonArray extraDefinitions() {
        try(var input=Species.class.getResourceAsStream("/deepwell-site-fauna.json");
            var reader=new InputStreamReader(Objects.requireNonNull(input),StandardCharsets.UTF_8)) {
            var list=JsonParser.parseReader(reader).getAsJsonArray();
            if(list.size()!=SITE_COUNT)throw new IllegalStateException("Wrong number of site species");
            return list;
        }catch(IOException e){throw new IllegalStateException("Cannot read site species",e);}
    }
    public record Definition(String id, int slot, String rig, String skill, String motion, int health,
                             int armor,int damage,float width,float height,float scale,String tint,String reward,String food) {}
    public final Band band;
    public final Definition data;
    public final boolean hunter,flier,swimmer,boss,trader,aerial,background;
    public final String skill;
    public final EntityType<? extends PathAwareEntity> type;

    public static Species of(EntityType<?> type) {return Objects.requireNonNull(INDEX.get(type),"Unregistered wild animal");}
    public static Species get(Band b,int slot) {return FAUNA[b.index()][slot];}
    public static Species site(int index) {return Objects.requireNonNull(SITES[index],"Unregistered site species");}
    public static void register(Band band,JsonArray list) {
        if(list.size()!=9)throw new IllegalStateException("Invalid species count");
        for(var element:list) {
            Definition d=GSON.fromJson(element,Definition.class);
            var animal=new Species(band,d);
            FAUNA[band.index()][d.slot()]=animal;
            INDEX.put(animal.type,animal);
        }
        for(var element:EXTRAS) {
            if(!element.getAsJsonObject().get("layer").getAsString().equals(band.layer.id))continue;
            Definition d=GSON.fromJson(element,Definition.class);
            int i=d.slot()-9;
            if(i<0||i>=SITE_COUNT||SITES[i]!=null||!d.id().equals(band.layer.id+"_"+d.skill()))
                throw new IllegalStateException("Invalid site animal "+d.id());
            var animal=new Species(band,d);
            SITES[i]=animal;
            INDEX.put(animal.type,animal);
        }
    }
    public boolean current() {return data.slot()>=9&&!skill.equals("lurefin");}
    public int siteIndex() {return data.slot()-9;}
    public Item reward() {
        return switch(skill){
            case "carrion" -> Items.FEATHER;
            case "orbpiercer" -> Catalog.SPINE;
            case "lurefin" -> Catalog.SALT;
            case "weaver" -> Catalog.SILK;
            case "cook" -> Catalog.HERB_SOUP;
            case "turbinid" -> Catalog.SPINE;
            case "crimsonjaw" -> Items.RABBIT;
            case "mist","gokouge","kuongatari","abductor" -> Catalog.SILK;
            case "hammerbeak" -> Catalog.QUILL;
            case "onitsuchibashi" -> Items.FLINT;
            case "springfish" -> Items.BONE_MEAL;
            case "gankimasu" -> Catalog.TROUT;
            case "rohana" -> Catalog.PLUME;
            case "ottobasu" -> Catalog.STEAK;
            case "inbyo" -> Items.STICK;
            case "madokajack","sakawatari","tidebird" -> Items.FEATHER;
            case "neritantan" -> Catalog.CUT;
            case "amakagame" -> Catalog.FRUIT;
            case "edusan" -> Catalog.SALT;
            case "local" -> Catalog.ROAST_EGG;
            case "takeguma" -> Catalog.MUSHROOM;
            case "kassyogashira" -> Catalog.SPINE;
            case "hamashirama" -> Catalog.HAMA;
            case "mizoujack" -> Catalog.SPRING_EGG;
            case "yadone" -> Catalog.FLUFF;
            case "daiokaburi" -> Catalog.SHELL;
            default -> band.item(data.reward);
        };
    }
    public Item food() {
        if(trader)return Catalog.PEARL;
        if(hunter)return Items.AIR;
        return switch(skill){
            case "hammerbeak","onitsuchibashi" -> Items.WHEAT_SEEDS;
            case "gankimasu","hamashirama","edusan","springfish" -> Items.KELP;
            case "amakagame" -> Catalog.CUT;
            case "rohana" -> Items.SUGAR;
            case "inbyo","neritantan","mizoujack" -> Catalog.FRUIT;
            case "takeguma" -> Items.BAMBOO;
            case "yadone" -> Items.BOWL;
            case "daiokaburi" -> Catalog.MUSHROOM;
            case "sakawatari","tidebird" -> Catalog.TROUT;
            default -> band.item(data.food);
        };
    }
    private Species(Band b,Definition d) {
        band=b;data=d;skill=d.skill();
        trader=skill.equals("weaver")||skill.equals("cook")||skill.equals("local");
        hunter=d.slot>=9?d.damage()>0&&!skill.equals("daiokaburi"):d.slot>=4; boss=d.slot==8;
        flier=d.motion.equals("flier");swimmer=d.motion.equals("swimmer");
        aerial=skill.equals("turbinid")||skill.equals("crimsonjaw")||skill.equals("mist")
                ||skill.equals("madokajack")||skill.equals("abductor");
        // Surface heightmaps cannot describe a stack of habitats. Eligibility
        // for the small ledge sampler is separate from marker-based spawning.
        background=switch(skill){
            case "hammerbeak","gankimasu","takeguma","hamashirama","yadone" -> true;
            default -> false;
        };
        var group=hunter?SpawnGroup.MONSTER:swimmer?SpawnGroup.WATER_CREATURE:SpawnGroup.CREATURE;
        var id=Deepwell.id(d.id);
        var dims=EntityDimensions.fixed(d.width,d.height);
        if(hunter) type=Registry.register(Registries.ENTITY_TYPE,id,
                FabricEntityTypeBuilder.create(group,Hunter::new).dimensions(dims).trackRangeChunks(boss?10:6).build());
        else if(skill.equals("daiokaburi"))type=Registry.register(Registries.ENTITY_TYPE,id,
                FabricEntityTypeBuilder.create(group,ShellLizard::new).dimensions(dims).trackRangeChunks(6).build());
        else type=Registry.register(Registries.ENTITY_TYPE,id,
                FabricEntityTypeBuilder.create(group,Resident::new).dimensions(dims).trackRangeChunks(6).build());
        boolean bird=skill.equals("carrion");
        double speed=bird?.22:boss?.23:Math.max(.18,.305-.008*d.armor);
        var attributes=MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,Math.max(1,d.damage))
                .add(EntityAttributes.GENERIC_MAX_HEALTH,d.health)
                .add(EntityAttributes.GENERIC_ARMOR,d.armor)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE,boss?.8:Math.min(.42,d.armor*.035))
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE,bird?Shallows.BIRD_RANGE:boss||aerial?36:hunter?21:15)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED,speed)
                .add(EntityAttributes.GENERIC_FLYING_SPEED,bird?.30:boss?.33:.39);
        FabricDefaultAttributeRegistry.register(type,attributes);
        if(boss)return;
        int tint=Integer.parseInt(d.tint,16);
        b.registerItem(skill+"_spawn_egg",new SpawnEggItem(type,tint,b.layer.color,new Item.Settings()));
        SpawnRestriction.register(type,swimmer?SpawnRestriction.Location.IN_WATER:SpawnRestriction.Location.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,(t,w,reason,pos,random)->
                    Deepwell.inside(w.toServerWorld())&&Stratum.at(pos.getY())==b.layer
                    &&(background||reason!=SpawnReason.NATURAL&&reason!=SpawnReason.CHUNK_GENERATION)
                    &&(!hunter||w.getDifficulty()!=Difficulty.PEACEFUL&&w.getLightLevel(LightType.BLOCK,pos)<10)
                    &&(swimmer?w.getFluidState(pos).isIn(FluidTags.WATER):MobEntity.canMobSpawn(t,w,reason,pos,random)));
    }
    public static EntityNavigation navigation(MobEntity mob,World w) {
        Species s=of(mob.getType());
        if(s.swimmer)return new SwimNavigation(mob,w);
        if(s.flier){
            var n=new BirdNavigation(mob,w);
            n.setCanEnterOpenDoors(false);n.setCanPathThroughDoors(true);n.setCanSwim(true);
            return n;
        }
        return new MobNavigation(mob,w);
    }
    public MoveControl movement(MobEntity mob, MoveControl vanilla) {
        if(flier) {mob.setNoGravity(true);return new FlightMoveControl(mob,24,true);}
        if(swimmer) return new AquaticMoveControl(mob,65,12,.045f,.09f,false);
        return vanilla;
    }
    public void wander(PathAwareEntity mob,GoalSelector goals) {
        if(!swimmer)goals.add(0,new SwimGoal(mob));
        goals.add(6,flier?new FlyGoal(mob,.9):swimmer?new SwimAroundGoal(mob,1,36):new WanderAroundFarGoal(mob,.85));
        goals.add(7,new LookAtEntityGoal(mob,net.minecraft.entity.player.PlayerEntity.class,9));
        goals.add(8,new LookAroundGoal(mob));
    }
    /** Only use active chunks. No extra tickets when exploring or tending a nest. */
    public boolean fits(ServerWorld w,BlockPos p) {
        if(!w.isChunkLoaded(p)||w.isOutOfHeightLimit(p)||w.isOutOfHeightLimit(p.up((int)Math.ceil(data.height)-1)))return false;
        if(aerial || flier&&current()&&!skill.equals("carrion")) {
            if(!w.isAir(p)||hunter&&HuntingGround.sheltered(w,p))return false;
        } else if(swimmer) {
            if(!w.getFluidState(p).isIn(FluidTags.WATER)||!w.getFluidState(p.up()).isIn(FluidTags.WATER))return false;
        } else {
            if(!w.getFluidState(p).isEmpty()||!w.getBlockState(p.down()).isSideSolidFullSquare(w,p.down(),net.minecraft.util.math.Direction.UP))return false;
        }
        var box=type.createSimpleBoundingBox(p.getX()+.5,p.getY(),p.getZ()+.5);
        for(int x=(int)Math.floor(box.minX)>>4;x<=((int)Math.floor(box.maxX)>>4);x++)
            for(int z=(int)Math.floor(box.minZ)>>4;z<=((int)Math.floor(box.maxZ)>>4);z++)
                if(w.getChunkManager().getWorldChunk(x,z)==null)return false;
        return w.getWorldBorder().contains(box)&&w.isSpaceEmpty(box)&&w.getOtherEntities(null,box,e->e instanceof LivingEntity).isEmpty();
    }
    public PathAwareEntity spawn(ServerWorld w,BlockPos p,SpawnReason why) {
        return spawn(w,p,why,null);
    }
    PathAwareEntity spawn(ServerWorld w,BlockPos p,SpawnReason why,java.util.function.Consumer<PathAwareEntity> prepare) {
        if(why==SpawnReason.NATURAL&&!current())return null;
        if(hunter&&Deepwell.inside(w)&&p.getY()>=Stratum.FOREST.bottom()){
            if(why==SpawnReason.TRIGGERED)return null;
            if(why==SpawnReason.NATURAL){
                boolean rim=p.getY()>=Stratum.RIM.bottom();
                if(rim){
                    if(skill.equals("gokouge")){
                        if(!Ecology.byThreads(w,p))return null;
                    }else if(!skill.equals("crimsonjaw")||!Shallows.clearOfLanding(w,p))return null;
                }else if(!skill.equals("carrion")&&!skill.equals("ottobasu"))return null;
                int gap=skill.equals("ottobasu")?11:skill.equals("gokouge")?8:rim?30:24;
                if(w.isPlayerInRange(p.getX()+.5,p.getY(),p.getZ()+.5,gap))return null;
                if(!w.getEntitiesByType(type,new net.minecraft.util.math.Box(p).expand(64,48,64),Entity::isAlive).isEmpty())return null;
            }
        }
        if(boss||(hunter&&w.getDifficulty()==Difficulty.PEACEFUL)||!fits(w,p))return null;
        var entity=type.create(w);
        if(entity==null)return null;
        entity.refreshPositionAndAngles(p.getX()+.5,p.getY(),p.getZ()+.5,w.random.nextFloat()*360,0);
        entity.initialize(w,w.getLocalDifficulty(p),why,null,null);
        if(prepare!=null)prepare.accept(entity);
        return w.spawnEntity(entity)?entity:null;
    }
}
