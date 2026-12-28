package com.voranix.lapobla.tattoo;

import com.voranix.lapobla.LaPobla;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Sincroniza los tatuajes de un jugador con todos los clientes. */
public final class TattooNet {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LaPobla.MODID, "tattoo"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private TattooNet() {
    }

    public static void init() {
        CHANNEL.registerMessage(0, Sync.class, Sync::encode, Sync::decode, Sync::handle);
    }

    public static void broadcast(MinecraftServer server, UUID id) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), new Sync(id, new ArrayList<>(TattooData.get(server).of(id))));
    }

    public static void sendAllTo(ServerPlayer to) {
        TattooData.get(to.server).all().forEach((id, list) -> CHANNEL.send(PacketDistributor.PLAYER.with(() -> to), new Sync(id, new ArrayList<>(list))));
    }

    public record Sync(UUID id, List<String> list) {
        static void encode(Sync m, FriendlyByteBuf b) {
            b.writeUUID(m.id);
            b.writeVarInt(m.list.size());
            for (String s : m.list) b.writeUtf(s, 32);
        }

        static Sync decode(FriendlyByteBuf b) {
            UUID id = b.readUUID();
            int n = Math.min(32, b.readVarInt());
            List<String> l = new ArrayList<>();
            for (int i = 0; i < n; i++) l.add(b.readUtf(32));
            return new Sync(id, l);
        }

        static void handle(Sync m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.voranix.lapobla.tattoo.client.ClientTattoos.set(m.id, m.list)));
            c.setPacketHandled(true);
        }
    }
}
