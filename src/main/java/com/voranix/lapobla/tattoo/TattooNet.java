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
        CHANNEL.registerMessage(1, Open.class, Open::encode, Open::decode, Open::handle);
        CHANNEL.registerMessage(2, Choose.class, Choose::encode, Choose::decode, Choose::handle);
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

    /** Servidor -> cliente: abre el selector de zona del cuerpo para un diseño. taken = nombres de zonas ya tatuadas. */
    public record Open(net.minecraft.core.BlockPos pos, String design, long price, List<String> taken) {
        static void encode(Open m, FriendlyByteBuf b) {
            b.writeBlockPos(m.pos);
            b.writeUtf(m.design, 32);
            b.writeLong(m.price);
            b.writeVarInt(m.taken.size());
            for (String t : m.taken) b.writeUtf(t, 32);
        }

        static Open decode(FriendlyByteBuf b) {
            net.minecraft.core.BlockPos pos = b.readBlockPos();
            String design = b.readUtf(32);
            long price = b.readLong();
            int n = Math.min(16, b.readVarInt());
            List<String> l = new ArrayList<>();
            for (int i = 0; i < n; i++) l.add(b.readUtf(32));
            return new Open(pos, design, price, l);
        }

        static void handle(Open m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.voranix.lapobla.tattoo.client.TattooScreen.open(m.pos, m.design, m.price, m.taken)));
            c.setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: tatuar el diseño en esa zona. */
    public record Choose(net.minecraft.core.BlockPos pos, String design, String part) {
        static void encode(Choose m, FriendlyByteBuf b) {
            b.writeBlockPos(m.pos);
            b.writeUtf(m.design, 32);
            b.writeUtf(m.part, 32);
        }

        static Choose decode(FriendlyByteBuf b) {
            return new Choose(b.readBlockPos(), b.readUtf(32), b.readUtf(32));
        }

        static void handle(Choose m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            ServerPlayer sp = c.getSender();
            c.enqueueWork(() -> {
                if (sp != null) TattooMachineBlock.apply(sp, m.pos, m.design, m.part);
            });
            c.setPacketHandled(true);
        }
    }
}
