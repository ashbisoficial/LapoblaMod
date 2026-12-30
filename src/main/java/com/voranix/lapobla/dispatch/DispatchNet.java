package com.voranix.lapobla.dispatch;

import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.smartphone.PhoneData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class DispatchNet {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LaPobla.MODID, "dispatch"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private DispatchNet() {
    }

    public static void init() {
        CHANNEL.registerMessage(0, Open.class, Open::encode, Open::decode, Open::handle);
        CHANNEL.registerMessage(1, Attend.class, Attend::encode, Attend::decode, Attend::handle);
    }

    public record Entry(long time, String player, int x, int y, int z, String note, String by, long age) {
    }

    public static void open(ServerPlayer p, BlockPos pos, String kind) {
        long now = System.currentTimeMillis();
        List<Entry> l = new ArrayList<>();
        for (PhoneData.Alert a : Dispatch.alertsOf(p, kind))
            l.add(new Entry(a.time(), a.player(), a.x(), a.y(), a.z(), a.note(), Dispatch.ATTENDED.getOrDefault(a.time(), ""), Math.max(0, (now - a.time()) / 1000)));
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Open(pos, kind, l));
    }

    public record Open(BlockPos pos, String kind, List<Entry> list) {
        static void encode(Open m, FriendlyByteBuf b) {
            b.writeBlockPos(m.pos); b.writeUtf(m.kind); b.writeVarInt(m.list.size());
            for (Entry e : m.list) {
                b.writeLong(e.time); b.writeUtf(e.player); b.writeInt(e.x); b.writeInt(e.y); b.writeInt(e.z); b.writeUtf(e.note, 200); b.writeUtf(e.by); b.writeLong(e.age);
            }
        }

        static Open decode(FriendlyByteBuf b) {
            BlockPos pos = b.readBlockPos(); String kind = b.readUtf(); int n = b.readVarInt(); List<Entry> l = new ArrayList<>();
            for (int i = 0; i < n; i++) l.add(new Entry(b.readLong(), b.readUtf(), b.readInt(), b.readInt(), b.readInt(), b.readUtf(200), b.readUtf(), b.readLong()));
            return new Open(pos, kind, l);
        }

        static void handle(Open m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.voranix.lapobla.dispatch.client.DispatchScreen.open(m.pos, m.kind, m.list)));
            c.setPacketHandled(true);
        }
    }

    public record Attend(BlockPos pos, String kind, long time) {
        static void encode(Attend m, FriendlyByteBuf b) {
            b.writeBlockPos(m.pos); b.writeUtf(m.kind); b.writeLong(m.time);
        }

        static Attend decode(FriendlyByteBuf b) {
            return new Attend(b.readBlockPos(), b.readUtf(), b.readLong());
        }

        static void handle(Attend m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            ServerPlayer sp = c.getSender();
            c.enqueueWork(() -> {
                if (sp == null || !(sp.level().getBlockState(m.pos).getBlock() instanceof DispatchBlock db) || !db.kind.equals(m.kind)) return;
                if (sp.distanceToSqr(m.pos.getX() + .5, m.pos.getY() + .5, m.pos.getZ() + .5) > 100 || !Dispatch.allowed(sp, m.kind)) return;
                PhoneData.Alert al = null;
                for (PhoneData.Alert a : PhoneData.get(sp.server).alerts) if (a.time() == m.time && a.kind().equals(m.kind)) al = a;
                if (al == null) return;
                String by = sp.getGameProfile().getName();
                if (Dispatch.ATTENDED.putIfAbsent(m.time, by) == null) {
                    ServerPlayer caller = sp.server.getPlayerList().getPlayerByName(al.player());
                    if (caller != null) caller.sendSystemMessage(Component.literal("[" + Dispatch.label(m.kind) + "] " + by + " va en camino a tu ubicación.").withStyle(ChatFormatting.GREEN));
                    for (ServerPlayer o : sp.server.getPlayerList().getPlayers())
                        if (o != sp && o.getTags().contains(m.kind)) o.sendSystemMessage(Component.literal("[Despacho] " + by + " atiende la alerta de " + al.player() + ".").withStyle(ChatFormatting.GRAY));
                }
                open(sp, m.pos, m.kind);
            });
            c.setPacketHandled(true);
        }
    }
}
