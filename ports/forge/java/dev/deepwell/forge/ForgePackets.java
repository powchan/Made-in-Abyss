package dev.deepwell.forge;

import dev.deepwell.Deepwell;
import io.netty.buffer.Unpooled;
import java.util.function.BiConsumer;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** All four displays use bounded server-to-client messages. No gameplay requests. */
public final class ForgePackets {
    private ForgePackets() {}
    private static final String VERSION="1";
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(Deepwell.id("display"),
            ()->VERSION,VERSION::equals,VERSION::equals);
    private static BiConsumer<Identifier,PacketByteBuf> receiver;
    private static final int LIMIT=1024;
    private record Display(Identifier id,byte[] data) {
        static void encode(Display m,PacketByteBuf buf) {
            buf.writeIdentifier(m.id);
            buf.writeByteArray(m.data);
        }
        static Display decode(PacketByteBuf buf) {
            return new Display(buf.readIdentifier(),buf.readByteArray(LIMIT));
        }
        void deliver() {
            if (receiver==null) return;
            var buf=new PacketByteBuf(Unpooled.wrappedBuffer(data));
            try { receiver.accept(id,buf); } finally { buf.release(); }
        }
    }
    public static void init() {
        CHANNEL.messageBuilder(Display.class,0,NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Display::encode).decoder(Display::decode)
                .consumerMainThread((m,ctx)->m.deliver()).add();
    }
    public static void listen(BiConsumer<Identifier,PacketByteBuf> listener) { receiver=listener; }
    public static PacketByteBuf create() { return new PacketByteBuf(Unpooled.buffer(64,LIMIT)); }
    public static boolean canSend(ServerPlayerEntity p,Identifier id) {
        return !(p instanceof FakePlayer) && p.networkHandler!=null && !p.isDisconnected();
    }
    public static void send(ServerPlayerEntity player,Identifier id,PacketByteBuf buf) {
        try {
            if (!canSend(player,id)) return;
            byte[] data=new byte[buf.readableBytes()];
            buf.readBytes(data);
            CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new Display(id,data));
        } finally { buf.release(); }
    }
}
