package dev.deepwell.review;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.NetworkState;
import net.minecraft.network.packet.c2s.common.KeepAliveC2SPacket;
import net.minecraft.network.packet.c2s.play.*;
import net.minecraft.network.packet.s2c.common.KeepAliveS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkSentS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import dev.deepwell.Deepwell;

/** A second, in-process PLAY endpoint, following the vanilla TestContext
 * connection setup. It has a real player file, player manager and server ticks.
 * No network socket, no external profile, no second rendering client.
 */
final class Guest {
    static final UUID ID = UUID.nameUUIDFromBytes("deepwell-isolated-companion".getBytes(StandardCharsets.UTF_8));
    private final MinecraftServer server;
    private final ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
    private final EmbeddedChannel channel = new EmbeddedChannel(connection);
    private int sequence;
    int teleports;
    int packets;
    final ServerPlayerEntity player;
    Guest(MinecraftServer server) {
        this.server=server;
        if (server.getPlayerManager().getPlayer(ID)!=null) throw new IllegalStateException("Guest already joined");
        var data=ConnectedClientData.createDefault(new GameProfile(ID,"WellGuestQA"));
        player=new ServerPlayerEntity(server,server.getOverworld(),data.gameProfile(),data.syncedOptions());
        channel.attr(ClientConnection.SERVERBOUND_PROTOCOL_KEY).set(NetworkState.PLAY.getHandler(NetworkSide.SERVERBOUND));
        channel.attr(ClientConnection.CLIENTBOUND_PROTOCOL_KEY).set(NetworkState.PLAY.getHandler(NetworkSide.CLIENTBOUND));
        server.getPlayerManager().onPlayerConnect(connection,player,data);
        server.getNetworkIo().getConnections().add(connection);
        drain();
        var buf=PacketByteBufs.create();
        buf.writeBytes((Deepwell.SCAN+"\0"+Deepwell.TELEMETRY+"\0"+Deepwell.GUIDE).getBytes(StandardCharsets.UTF_8));
        channel.writeInbound(ClientPlayNetworking.createC2SPacket(new Identifier("minecraft","register"),buf));
        drain();
    }
    void drain() {
        channel.runPendingTasks();
        for(Object message; (message=channel.readOutbound())!=null;) {
            try {
                packets++;
                if(message instanceof PlayerPositionLookS2CPacket p) {
                    teleports++;
                    channel.writeInbound(new TeleportConfirmC2SPacket(p.getTeleportId()));
                } else if(message instanceof KeepAliveS2CPacket p) {
                    channel.writeInbound(new KeepAliveC2SPacket(p.getId()));
                } else if(message instanceof ChunkSentS2CPacket) {
                    channel.writeInbound(new AcknowledgeChunksC2SPacket(6.0f));
                }
            } finally { ReferenceCountUtil.release(message); }
        }
        if(!connection.isOpen() || server.getPlayerManager().getPlayer(ID)!=player)
            throw new IllegalStateException("Guest connection closed unexpectedly");
    }
    boolean receivesMap() {return ServerPlayNetworking.canSend(player,Deepwell.SCAN);}
    void useItem() {
        drain();
        channel.writeInbound(new PlayerInteractItemC2SPacket(Hand.MAIN_HAND,++sequence));
        drain();
    }
    void use(BlockPos pos) {
        drain();
        channel.writeInbound(new PlayerInteractBlockC2SPacket(Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0), Direction.UP,pos,false),++sequence));
        drain();
    }
    void move(double y, boolean ground) {
        channel.writeInbound(new PlayerMoveC2SPacket.PositionAndOnGround(player.getX(),y,player.getZ(),ground));
        drain();
    }
    void leave() {
        drain();
        server.getNetworkIo().getConnections().remove(connection);
        connection.disconnect(Text.literal("QA save and quit"));
        connection.handleDisconnection();
        channel.finishAndReleaseAll();
        if (server.getPlayerManager().getPlayer(ID)!=null) throw new IllegalStateException("Guest still connected");
    }
}
