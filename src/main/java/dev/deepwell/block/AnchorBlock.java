package dev.deepwell.block;

import com.mojang.serialization.MapCodec;
import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.field.Expeditions;
import dev.deepwell.world.AbyssGenerator;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Transect;
import dev.deepwell.explore.Catalog;
import dev.deepwell.world.Stratum;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class AnchorBlock extends Block implements BlockEntityProvider {
    // The former cell (0,0) already used this packed key. Keep old records
    // untouched, including the individual returns of explorers still below.
    private static final long MAIN_LANDING=0L;
    private static final MapCodec<AnchorBlock> CODEC = createCodec(AnchorBlock::new);
    public AnchorBlock(Settings settings) { super(settings); }
    @Override protected MapCodec<AnchorBlock> getCodec() { return CODEC; }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new AnchorEntity(pos, state); }

    /** No block is placed or changed in the Overworld. A well has one shared
     * landing, while each traveller has a different journey back. */
    public static boolean descend(ServerPlayerEntity player) {
        ServerWorld source = player.getServerWorld();
        if (!source.getRegistryKey().equals(World.OVERWORLD) || !player.isAlive() || player.isSpectator()) return false;
        ServerWorld target = source.getServer().getWorld(Deepwell.ABYSS);
        if (target == null) { warn(player, "unavailable"); return false; }
        BlockPos origin = player.getBlockPos().toImmutable();
        if (!source.getWorldBorder().contains(origin) || player.hasVehicle()
                || (!safe(source, origin) && landing(source, origin.down()) == null)) {
            warn(player, "compass_fail"); return false;
        }
        ReturnLedger ledger = ReturnLedger.get(target);
        BlockPos dest = ledger.landing(MAIN_LANDING);
        // Some old departures on the edge of cell zero wrapped to a different
        // shaft. Reject those before requesting any of their chunks.
        if(dest!=null){
            var axis=AbyssGenerator.land(target.getChunkManager().getNoiseConfig()).axis(0,0);
            double radius=Math.hypot((double)dest.getX()-axis.x(),(double)dest.getZ()-axis.z());
            if(radius<50 || radius>85 || dest.getY()<Stratum.RIM.bottom()+36)dest=null;
        }
        if (dest != null && (!target.isInBuildLimit(dest) || !target.getWorldBorder().contains(dest)
                || !(target.getBlockEntity(dest) instanceof AnchorEntity existing) || !existing.compass())) dest = null;
        // A buried shared landing must not lock every other explorer out.
        // Retain both the old block and any personal return reservations.
        BlockPos feet=dest!=null && safe(target,dest.up())?dest.up():null;
        if (feet == null) {
            dest = findRim(target);
            if (dest == null || !target.isAir(dest)
                    || !target.setBlockState(dest, Content.GATE.getDefaultState(), Block.NOTIFY_ALL)) {
                warn(player,"blocked"); return false;
            }
            if (!(target.getBlockEntity(dest) instanceof AnchorEntity placed)) {
                target.removeBlock(dest,false);
                warn(player,"unavailable"); return false;
            }
            placed.makeCompassLanding();
            feet = landing(target,dest);
        }
        if (feet == null) { warn(player,"blocked"); return false; }
        ledger.rememberCompass(player.getUuid(), dest, origin, MAIN_LANDING);
        transfer(player, source, target, feet, dest, true);
        return true;
    }

    // Sneaking with a held item bypasses Block.onUse on vanilla clients.
    // Let old gate owners close a legacy pair, never create another one.
    public static ActionResult compassOnBlock(net.minecraft.item.ItemUsageContext context) {
        World world = context.getWorld();
        var user = context.getPlayer();
        var pos = context.getBlockPos();
        if (user == null || !user.isSneaking() || !world.getRegistryKey().equals(World.OVERWORLD)
                || !world.getBlockState(pos).isOf(Content.GATE)) return ActionResult.PASS;
        if (world.isClient) return ActionResult.SUCCESS;
        if (!(world instanceof ServerWorld source) || !(user instanceof ServerPlayerEntity player)
                || !player.isAlive() || player.isSpectator() || !player.canModifyBlocks()
                || !player.canModifyAt(source,pos) || !source.getWorldBorder().contains(pos)) return ActionResult.FAIL;
        return seal(source,pos,player);
    }

    private static boolean isCompass(net.minecraft.item.ItemStack stack) {
        return stack.isOf(Content.LEGACY_COMPASS) ||
                stack.isOf(dev.deepwell.explore.Catalog.relic(dev.deepwell.explore.Relic.STAR_COMPASS));
    }

    static boolean holdingCompass(ServerPlayerEntity player) {
        return isCompass(player.getMainHandStack()) || isCompass(player.getOffHandStack());
    }

    static BlockPos destination(ServerPlayerEntity player, ServerWorld source, AnchorEntity gate) {
        if (!gate.compass()) return gate.partner();
        if (!Deepwell.inside(source)) return null;
        ReturnLedger ledger = ReturnLedger.get(source);
        return gate.getPos().equals(ledger.arrival(player.getUuid())) ? ledger.origin(player.getUuid()) : null;
    }

    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity user, Hand hand, BlockHitResult hit) {
        if (world.isClient) return ActionResult.SUCCESS;
        if (!(world instanceof ServerWorld source) || !(user instanceof ServerPlayerEntity player)
                || player.isSpectator() || !player.isAlive()) return ActionResult.FAIL;
        if (!(source.getBlockEntity(pos) instanceof AnchorEntity gate)) return warn(player, "unavailable");
        boolean goingDown = source.getRegistryKey().equals(World.OVERWORLD);
        if (goingDown && player.isSneaking() && isCompass(user.getStackInHand(hand))) {
            if (!player.canModifyBlocks() || !player.canModifyAt(source, pos) || !source.getWorldBorder().contains(pos))
                return ActionResult.FAIL;
            return seal(source, pos, player);
        }
        if (!goingDown && !Deepwell.inside(source)) return warn(player, "unavailable");
        ServerWorld target = source.getServer().getWorld(goingDown ? Deepwell.ABYSS : World.OVERWORLD);
        if (target == null) return warn(player, "unavailable");
        if (GateTransfers.defer(player, source, gate, target, GateTransfers.Action.TRAVEL)) return ActionResult.CONSUME;
        return travel(player, source, gate, target, player.isSneaking());
    }

    static ActionResult travel(ServerPlayerEntity player, ServerWorld source, AnchorEntity gate,
                               ServerWorld target, boolean emergency) {
        BlockPos pos = gate.getPos();
        boolean goingDown = source.getRegistryKey().equals(World.OVERWORLD);
        // Never send the player into a shaft whose top already has no usable exit.
        if (dev.deepwell.explore.VillageLives.resident(player))return warn(player,"bound");
        if (goingDown && landing(source, pos) == null) return warn(player, "blocked");
        BlockPos dest = destination(player, source, gate);
        if (gate.compass() && dest == null && (!emergency || ReturnLedger.get(source).arrival(player.getUuid()) != null))
            return warn(player, "no_origin");
        boolean paired = !gate.compass() && matches(target, dest, pos);
        if (gate.compass() && goingDown) return warn(player, "unavailable");
        if (!paired && goingDown) {
            dest = findRim(target);
            if (dest == null || !target.setBlockState(dest, Content.GATE.getDefaultState(), Block.NOTIFY_ALL)) return warn(player, "blocked");
            if (!(target.getBlockEntity(dest) instanceof AnchorEntity other)) {
                target.removeBlock(dest, false);
                return warn(player, "unavailable");
            }
            other.pair(pos, gate.driller());
            gate.pair(dest, gate.driller());
            paired = true;
        }
        BlockPos feet = paired ? landing(target, dest) : null;
        if (gate.compass() && dest != null && target.isInBuildLimit(dest) && target.getWorldBorder().contains(dest))
            feet = landing(target, dest.down());
        if (feet == null) {
            // A missing or obstructed exit (e.g. after operator edits) must not
            // strand an explorer. Require a deliberate second, sneaking use.
            if (goingDown) return warn(player, "blocked");
            if (!emergency) return warn(player, "emergency");
            feet = surfaceNear(target, target.getSpawnPos(), target.getBottomY(), false);
            if (feet == null) return warn(player, "blocked");
        }
        if (goingDown) ReturnLedger.get(target).remember(player.getUuid(), dest);
        return transfer(player, source, target, feet, dest, goingDown);
    }

    private static ActionResult transfer(ServerPlayerEntity player, ServerWorld source, ServerWorld target,
                                         BlockPos feet, BlockPos dest, boolean goingDown) {
        Expeditions.reset(player);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
        float yaw = player.getYaw();
        if (goingDown) {
            var land = AbyssGenerator.land(target.getChunkManager().getNoiseConfig());
            yaw = land.axis(0,0).yawFrom(feet.getX(),feet.getZ());
            var dock=Transect.frame(AbyssGenerator.seed(target.getChunkManager().getNoiseConfig()),land,Stratum.RIM);
            int v=dock.v(feet.getX(),feet.getZ());
            if(feet.getY()==255 && Math.abs(dock.u(feet.getX(),feet.getZ()))<=3 && v>=-76 && v<=-67)
                yaw=(float)Math.toDegrees(Math.atan2(-dock.dx(),dock.dz()));
        }
        player.teleport(target, feet.getX()+.5, feet.getY(), feet.getZ()+.5, yaw, goingDown ? 18 : 0);
        if (!goingDown) ReturnLedger.get(source).forget(player.getUuid());
        target.playSound(null, feet, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 1, .72f);
        target.spawnParticles(ParticleTypes.REVERSE_PORTAL, feet.getX()+.5, feet.getY()+.8, feet.getZ()+.5, 30,.45,.7,.45,.03);
        if (goingDown) player.sendMessage(Text.translatable("deepwell.gate.position", dest.getX(),dest.getY(),dest.getZ()), false);
        return ActionResult.CONSUME;
    }

    private static boolean matches(ServerWorld target, BlockPos dest, BlockPos source) {
        return dest != null && target.isInBuildLimit(dest) && target.getWorldBorder().contains(dest)
                && target.getBlockEntity(dest) instanceof AnchorEntity gate && source.equals(gate.partner());
    }

    private static BlockPos findRim(ServerWorld target) {
        Landform land = AbyssGenerator.land(target.getChunkManager().getNoiseConfig());
        var axis=land.axis(0,0);
        // New terrain has a staffed-looking quay. A legacy world or a modified
        // quay can always fall back to an unmodified natural rim ledge.
        var dock=Transect.frame(AbyssGenerator.seed(target.getChunkManager().getNoiseConfig()),land,Stratum.RIM);
        var seal=dock.point(-2,254,-78);
        if(target.getWorldBorder().contains(seal) && target.getBlockState(seal).isOf(Catalog.RIM_SEAL)) {
            for(int v:new int[]{-73,-70,-67,-76})for(int u:new int[]{0,2,-2,3,-3}) {
                BlockPos p=dock.point(u,254,v);
                double radius=Math.hypot(p.getX()-axis.x(),p.getZ()-axis.z());
                if(radius<50 || radius>85 || !safe(target,p) || !target.isAir(p.up(2)))continue;
                var floor=target.getBlockState(p.down());
                if(!floor.isOf(Blocks.STONE_BRICKS) && !floor.isOf(Blocks.SPRUCE_PLANKS))continue;
                boolean clear=true;
                for(int d=1;d<=3;d++) {
                    var next=dock.point(u,254,v+d);
                    if(!safe(target,next)){clear=false;break;}
                }
                if(clear)return p;
            }
        }
        // Search all quadrants before widening. Each candidate can move one
        // column to either side and stays within the 50..85 block rim band.
        // Never use the Overworld departure as an Abyss chunk coordinate.
        for(int radius:new int[]{64,74,53,82})for(int i=0;i<16;i++){
            double angle=i*5*Math.PI/8;
            var lip=new BlockPos(axis.x()+(int)Math.round(radius*Math.cos(angle)),0,
                    axis.z()+(int)Math.round(radius*Math.sin(angle)));
            var perch=surfaceNear(target,lip,Stratum.RIM.bottom()+36,true);
            if(perch!=null)return perch;
        }
        return null;
    }

    /** Choose an existing ledge rather than removing the player's ceiling or paving the pit. */
    private static BlockPos surfaceNear(ServerWorld world, BlockPos origin, int minY, boolean placing) {
        int limit=placing?1:60;
        for (int r = 0; r <= limit; r += (r < 4 ? 1 : 4)) {
            int step = Math.max(1, r / 4);
            for (int dx = -r; dx <= r; dx += step) {
                for (int dz = -r; dz <= r; dz += step) {
                    if (Math.max(Math.abs(dx),Math.abs(dz)) != r) continue;
                    int x = origin.getX()+dx, z = origin.getZ()+dz;
                    if (!world.getWorldBorder().contains(new BlockPos(x,0,z))) continue;
                    var manager = world.getChunkManager();
                    // World.getTopY reports the dimension minimum for unloaded chunks.
                    // Predict obvious void columns before materialising a destination.
                    if (placing && manager.getWorldChunk(x >> 4,z >> 4) == null &&
                            manager.getChunkGenerator().getHeight(x,z,Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                                    world,manager.getNoiseConfig()) < minY) continue;
                    int y = world.getChunk(x >> 4,z >> 4).sampleHeightmap(
                            Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x & 15,z & 15) + 1;
                    if (y < minY || y + 2 >= world.getTopY()) continue;
                    BlockPos p = new BlockPos(x,y,z);
                    if (!safe(world, p)) continue;
                    if (placing && (world.getBlockState(p.down()).isOf(Content.GATE) || !world.isAir(p.up(2)))) continue;
                    return p;
                }
            }
        }
        return null;
    }

    public static BlockPos landing(ServerWorld target, BlockPos gate) {
        for (BlockPos feet : BlockPos.iterateOutwards(gate.up(), 5, 5, 5)) {
            if (safe(target, feet)) return feet.toImmutable();
        }
        return null;
    }

    public static BlockPos successorStart(ServerWorld surface) {
        return surfaceNear(surface,surface.getSpawnPos(),surface.getBottomY(),false);
    }
    public static boolean safe(ServerWorld world, BlockPos feet) {
        if (!world.isInBuildLimit(feet.down()) || !world.isInBuildLimit(feet.up())
                || !world.getWorldBorder().contains(feet) || !world.isAir(feet) || !world.isAir(feet.up())) return false;
        BlockPos below = feet.down();
        BlockState floor = world.getBlockState(below);
        return floor.isSideSolidFullSquare(world, below, Direction.UP)
                && !floor.isOf(Blocks.MAGMA_BLOCK) && !floor.isOf(Blocks.CACTUS)
                && !floor.isOf(Blocks.POWDER_SNOW) && floor.getFluidState().isEmpty();
    }

    public static ActionResult seal(ServerWorld source, BlockPos pos, ServerPlayerEntity player) {
        if (!source.getRegistryKey().equals(World.OVERWORLD) || !(source.getBlockEntity(pos) instanceof AnchorEntity gate)
                || gate.driller() == null || (!player.getUuid().equals(gate.driller()) && !player.hasPermissionLevel(2)))
            return warn(player, "owner");
        ServerWorld abyss = source.getServer().getWorld(Deepwell.ABYSS);
        if (abyss == null) return warn(player, "unavailable");
        var ledger = ReturnLedger.get(abyss);
        ledger.forget(player.getUuid());
        if (ledger.inUse(gate.partner()) || (!abyss.getPlayers().isEmpty() && gate.partner()!=null
                && abyss.getPlayers().stream().anyMatch(p -> ledger.arrival(p.getUuid())==null)))
            return warn(player, "occupied");
        if (GateTransfers.defer(player, source, gate, abyss, GateTransfers.Action.SEAL)) return ActionResult.CONSUME;
        if (matches(abyss, gate.partner(), pos)) abyss.removeBlock(gate.partner(), false);
        source.setBlockState(pos, Blocks.BEDROCK.getDefaultState(), Block.NOTIFY_ALL);
        source.playSound(null, pos, SoundEvents.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, .5f, .65f);
        player.sendMessage(Text.translatable("deepwell.gate.sealed"), true);
        return ActionResult.CONSUME;
    }

    static ActionResult warn(PlayerEntity user, String key) {
        user.sendMessage(Text.translatable("deepwell.gate." + key), false);
        return ActionResult.FAIL;
    }
}
