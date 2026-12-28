package com.voranix.lapobla.addiction;

import com.voranix.lapobla.LaPobla;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Envia al jugador su nivel de dependencia y su estado (0 normal, 1 ansias, 2 abstinencia) para dibujar la barra. */
public final class AddictionNet {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LaPobla.MODID, "addiction"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private AddictionNet() {
    }

    public static void init() {
        CHANNEL.registerMessage(0, Sync.class, Sync::encode, Sync::decode, Sync::handle);
    }

    public static void send(ServerPlayer p, float level, int state) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Sync(level, state));
    }

    public record Sync(float level, int state) {
        static void encode(Sync m, FriendlyByteBuf b) {
            b.writeFloat(m.level);
            b.writeByte(m.state);
        }

        static Sync decode(FriendlyByteBuf b) {
            return new Sync(b.readFloat(), b.readByte());
        }

        static void handle(Sync m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.voranix.lapobla.addiction.client.AddictionHud.set(m.level, m.state)));
            c.setPacketHandled(true);
        }
    }
}
