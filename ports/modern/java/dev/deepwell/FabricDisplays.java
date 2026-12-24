package dev.deepwell;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** Bounded, read-only server-to-client displays. The server alone controls gameplay. */
public final class FabricDisplays {
    private static final int LIMIT=1024;
    private FabricDisplays() {}
    private record Display(CustomPayload.Id<Display> id,byte[] data) implements CustomPayload {
        @Override public CustomPayload.Id<Display> getId() { return id; }
    }

    public static void init() {
        for(var key:List.of(Deepwell.JOURNAL,Deepwell.TELEMETRY,Deepwell.GUIDE,Deepwell.SCAN)) {
            var id=new CustomPayload.Id<Display>(key);
            PayloadTypeRegistry.playS2C().register(id,new PacketCodec<RegistryByteBuf,Display>() {
                @Override public Display decode(RegistryByteBuf buf) {
                    return new Display(id,buf.readByteArray(LIMIT));
                }
                @Override public void encode(RegistryByteBuf buf,Display value) {
                    buf.writeByteArray(value.data);
                }
            });
        }
    }
    public static boolean canSend(ServerPlayerEntity player,Identifier key) {
        return ServerPlayNetworking.canSend(player,key);
    }
    public static void send(ServerPlayerEntity player,Identifier key,PacketByteBuf buf) {
        try {
            if (!canSend(player,key)) return;
            if (buf.readableBytes()>LIMIT) throw new IllegalArgumentException("Oversized deepwell display");
            byte[] data=new byte[buf.readableBytes()];
            buf.readBytes(data);
            ServerPlayNetworking.send(player,new Display(new CustomPayload.Id<>(key),data));
        } finally { buf.release(); }
    }

    public static final class Client {
        public static void receive(Identifier key,BiConsumer<net.minecraft.client.MinecraftClient,PacketByteBuf> onMessage) {
            var id=new CustomPayload.Id<Display>(key);
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(id,(message,ctx)->{
                var buf=new PacketByteBuf(Unpooled.wrappedBuffer(message.data));
                try { onMessage.accept(ctx.client(),buf); } finally { buf.release(); }
            });
        }
    }
}
