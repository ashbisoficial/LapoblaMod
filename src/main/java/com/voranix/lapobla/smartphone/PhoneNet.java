package com.voranix.lapobla.smartphone;

import com.voranix.lapobla.LaPobla;
import net.minecraft.nbt.CompoundTag;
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

/** Dos paquetes genericos: accion del cliente al servidor y estado del servidor al cliente. */
public final class PhoneNet {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LaPobla.MODID, "phone"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private PhoneNet() {
    }

    public static void init() {
        CHANNEL.registerMessage(0, Action.class, Action::encode, Action::decode, Action::handle);
        CHANNEL.registerMessage(1, State.class, State::encode, State::decode, State::handle);
    }

    public static void sendState(ServerPlayer player, CompoundTag state) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new State(state));
    }

    public static void sendAction(String action, CompoundTag args) {
        CHANNEL.sendToServer(new Action(action, args));
    }

    public record Action(String action, CompoundTag args) {
        static void encode(Action m, FriendlyByteBuf buf) {
            buf.writeUtf(m.action, 64);
            buf.writeNbt(m.args);
        }

        static Action decode(FriendlyByteBuf buf) {
            String a = buf.readUtf(64);
            CompoundTag t = buf.readNbt();
            return new Action(a, t == null ? new CompoundTag() : t);
        }

        static void handle(Action m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer sender = c.getSender();
                if (sender != null) PhoneServer.handle(sender, m.action, m.args);
            });
            c.setPacketHandled(true);
        }
    }

    public record State(CompoundTag tag) {
        static void encode(State m, FriendlyByteBuf buf) {
            buf.writeNbt(m.tag);
        }

        static State decode(FriendlyByteBuf buf) {
            CompoundTag t = buf.readNbt();
            return new State(t == null ? new CompoundTag() : t);
        }

        static void handle(State m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            CompoundTag tag = m.tag;
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.voranix.lapobla.smartphone.client.ClientPhone.receive(tag)));
            c.setPacketHandled(true);
        }
    }
}
