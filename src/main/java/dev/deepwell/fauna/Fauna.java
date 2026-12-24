package dev.deepwell.fauna;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.explore.BalloonEntity;
import dev.deepwell.explore.Catalog;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;

public final class Fauna {
    private Fauna() {}
    public static final EntityType<LeafearEntity> LEAFEAR = register("leafear",
            FabricEntityTypeBuilder.create(SpawnGroup.CREATURE,LeafearEntity::new)
                    .dimensions(EntityDimensions.changing(.7f,.77f)).trackRangeChunks(8));
    public static final EntityType<CarapaceEntity> SPINEBACK = beast("spineback",1.32f,1.4f);
    public static final EntityType<CarapaceEntity> LANTERN_CLAW = beast("lantern_claw",1.7f,1.15f);
    public static final EntityType<CarapaceEntity> EMPEROR = beast("abyss_emperor",2.8f,2.35f);
    public static final EntityType<SpineEntity> SPINE = register("flying_spine", FabricEntityTypeBuilder.create(SpawnGroup.MISC,
            SpineEntity::new).dimensions(EntityDimensions.fixed(.2f,.2f)).trackRangeChunks(5).trackedUpdateRate(3));
    public static final EntityType<BalloonEntity> BALLOON = register("balloon", FabricEntityTypeBuilder.create(SpawnGroup.MISC,
            BalloonEntity::new).dimensions(EntityDimensions.fixed(.45f,.65f)).trackRangeChunks(5).trackedUpdateRate(4).disableSaving().disableSummon());

    private static <T extends Entity> EntityType<T> register(String name, FabricEntityTypeBuilder<T> builder) {
        var id = Deepwell.id(name);
        return Registry.register(Registries.ENTITY_TYPE,id,builder.build());
    }
    private static EntityType<CarapaceEntity> beast(String name, float width, float height) {
        return register(name,FabricEntityTypeBuilder.create(SpawnGroup.MONSTER,CarapaceEntity::new)
                .dimensions(EntityDimensions.changing(width,height)).trackRangeChunks(9));
    }
    private static void species(EntityType<CarapaceEntity> type, double hp, double speed, double damage, double armor) {
        FabricDefaultAttributeRegistry.register(type, HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH,hp).add(EntityAttributes.GENERIC_MOVEMENT_SPEED,speed)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,damage).add(EntityAttributes.GENERIC_ARMOR,armor)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE,type == EMPEROR ? .85 : .18)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE,type == EMPEROR ? 32 : 22));
        if (type != EMPEROR) SpawnRestriction.register(type,SpawnRestriction.Location.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                (t,w,r,p,rng) -> Deepwell.inside(w.toServerWorld()) && HostileEntity.canSpawnIgnoreLightLevel(t,w,r,p,rng)
                        && w.getLightLevel(net.minecraft.world.LightType.BLOCK,p) < 9);
    }
    public static void init() {
        FabricDefaultAttributeRegistry.register(LEAFEAR, MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH,12)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED,.26));
        SpawnRestriction.register(LEAFEAR,SpawnRestriction.Location.ON_GROUND,Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                (t,w,r,p,rng) -> Deepwell.inside(w.toServerWorld()) && MobEntity.canMobSpawn(t,w,r,p,rng));
        species(SPINEBACK,30,.255,5,3);
        species(LANTERN_CLAW,44,.21,7,8);
        species(EMPEROR,180,.235,9,10);
        egg(LEAFEAR,0xb5cc7c,0x6a513e);
        egg(SPINEBACK,0x7c4957,0xffcfb2);
        egg(LANTERN_CLAW,0x316b83,0xf2bb69);
    }

    private static void egg(EntityType<? extends MobEntity> type, int base, int flecks) {
        Catalog.item(Registries.ENTITY_TYPE.getId(type).getPath()+"_spawn_egg",new SpawnEggItem(type,base,flecks,new Item.Settings()));
    }

    /** A second habitat for the rare passive creature in the very tall dimension. */
    public static void forage(ServerWorld world, BlockPos pos) {
        if (!Deepwell.inside(world) || Stratum.at(pos.getY()) != Stratum.FOREST
                || !world.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING) || world.random.nextInt(4) != 0) return;
        if (!world.getEntitiesByType(LEAFEAR,new Box(pos).expand(24),Entity::isAlive).isEmpty()) return;
        for (Direction d : Direction.Type.HORIZONTAL) {
            BlockPos p = pos.offset(d);
            if (!world.isChunkLoaded(p) || !world.isAir(p) || !world.getBlockState(p.down()).isSideSolidFullSquare(world,p.down(),Direction.UP)) continue;
            if (!world.isSpaceEmpty(LEAFEAR.createSimpleBoundingBox(p.getX()+.5,p.getY(),p.getZ()+.5))) continue;
            LEAFEAR.spawn(world,p,SpawnReason.NATURAL);
            return;
        }
    }

    public static void call(ServerPlayerEntity player, int rank) {
        var world=player.getServerWorld();
        for (var mob : world.getEntitiesByClass(MobEntity.class,player.getBoundingBox().expand(22),
                m -> m instanceof CarapaceEntity || m instanceof LeafearEntity || m instanceof dev.deepwell.wild.Resident || m instanceof dev.deepwell.wild.Hunter)) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING,120,0,false,false));
            if (rank >= 3 && mob instanceof CarapaceEntity shell && shell.squaredDistanceTo(player) < 16*16 && player.canSee(shell))
                shell.interrupt(rank == 4);
            if(rank>=3 && mob instanceof dev.deepwell.wild.Hunter hunter && hunter.squaredDistanceTo(player)<256 && player.canSee(hunter))
                hunter.interrupt(rank==4);
        }
    }

    public static boolean summon(ServerPlayerEntity player, BlockPos pos) {
        ServerWorld world=player.getServerWorld();
        var stack=player.getMainHandStack();
        String reason;
        if (!Deepwell.inside(world) || Stratum.at(pos.getY()) != Stratum.VORTEX) reason="depth";
        else if (world.getDifficulty()==Difficulty.PEACEFUL) reason="peace";
        else if (!stack.isOf(Content.STAR)) reason="star";
        else if (!world.getEntitiesByType(EMPEROR,new Box(pos).expand(72),Entity::isAlive).isEmpty()) reason="alive";
        else if (!world.isSpaceEmpty(EMPEROR.createSimpleBoundingBox(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5))) reason="room";
        else {
            CarapaceEntity boss = EMPEROR.create(world);
            if (boss == null) return false;
            boss.refreshPositionAndAngles(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,player.getYaw()+180,0);
            boss.setPersistent();
            if (!world.spawnEntity(boss)) return false;
            if (!player.isCreative()) stack.decrement(1);
            return true;
        }
        player.sendMessage(Text.translatable("deepwell.bell."+reason),true);
        return false;
    }
}
