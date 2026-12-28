package dev.deepwell.probe;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.*;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;

/** GameTest's built-in server mock forces isCreative(). These tests need survival consumption. */
public final class Explorer implements AutoCloseable {
    private final TestContext test;
    private final ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
    private final EmbeddedChannel channel = new EmbeddedChannel(connection);
    public final ServerPlayerEntity player;

    public Explorer(TestContext ctx,String nick) { this(ctx,nick,UUID.randomUUID()); }
    public Explorer(TestContext ctx,String nick,UUID id) {
        test=ctx;
        ServerWorld w=ctx.getWorld();
        var data=ConnectedClientData.createDefault(new GameProfile(id,nick));
        player=new ServerPlayerEntity(w.getServer(),w,data.gameProfile(),data.syncedOptions());
        channel.attr(ClientConnection.SERVERBOUND_PROTOCOL_KEY).set(NetworkState.PLAY.getHandler(NetworkSide.SERVERBOUND));
        channel.attr(ClientConnection.CLIENTBOUND_PROTOCOL_KEY).set(NetworkState.PLAY.getHandler(NetworkSide.CLIENTBOUND));
        w.getServer().getPlayerManager().onPlayerConnect(connection,player,data);
        player.changeGameMode(GameMode.SURVIVAL);
        ctx.assertTrue(!player.isCreative() && player.canModifyBlocks(),"Survival mock missing");
    }

    public void visit(ServerWorld world,BlockPos pos) {
        world.getChunk(pos);
        player.teleport(world,pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
        player.onTeleportationDone();
    }
    public void hands(Item main,Item off) {
        player.setStackInHand(Hand.MAIN_HAND,main==null?ItemStack.EMPTY:new ItemStack(main));
        player.setStackInHand(Hand.OFF_HAND,off==null?ItemStack.EMPTY:new ItemStack(off));
    }
    public boolean use() {
        return player.interactionManager.interactItem(player,player.getServerWorld(),player.getMainHandStack(),Hand.MAIN_HAND).isAccepted();
    }
    public void click(BlockPos pos) {
        var hit=new BlockHitResult(pos.toCenterPos().add(0,.5,0),Direction.UP,pos,false);
        var result=player.interactionManager.interactBlock(player,player.getServerWorld(),player.getMainHandStack(),Hand.MAIN_HAND,hit);
        test.assertTrue(result.isAccepted(),"Interaction rejected at "+pos+" with "+player.getMainHandStack());
    }
    public int count(Item item) { return player.getInventory().count(item); }

    /** GameTest runs faster than async chunk status transitions. Wait for the entity index too. */
    public static void whenReady(TestContext t,ServerWorld w,Runnable action,BlockPos... places) {
        whenHeld(t,w,release->{
            try{action.run();}finally{release.run();}
        },places);
    }
    /** For observations that span several ticks the owner releases the
     * tickets in its last callback, after all entity ages have been read. */
    public static void whenHeld(TestContext t,ServerWorld w,java.util.function.Consumer<Runnable> action,BlockPos... places) {
        for (BlockPos pos:places) {
            w.setChunkForced(pos.getX()>>4,pos.getZ()>>4,true);
            w.getChunk(pos);
        }
        ready(t,w,action,places);
    }

    private static void ready(TestContext t,ServerWorld w,java.util.function.Consumer<Runnable> action,BlockPos[] places) {
        for(BlockPos pos:places) {
            if (!w.shouldTick(pos) || !w.isChunkLoaded(ChunkPos.toLong(pos))) {
                // The action may queue more test steps. Never mutate GameTestState's
                // runAtTick map while its iterator is still executing this poll.
                t.createTimedTaskRunner().expectMinDurationAndRun(1,()->ready(t,w,action,places));
                return;
            }
        }
        Runnable release=()->{for(BlockPos pos:places) w.setChunkForced(pos.getX()>>4,pos.getZ()>>4,false);};
        try{action.accept(release);}catch(Throwable error){release.run();throw error;}
    }
    @Override public void close() {
        connection.disconnect(Text.literal("Probe done"));
        connection.handleDisconnection();
        channel.finishAndReleaseAll();
    }
}
