package com.voranix.lapobla.phone.apps;

import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.addiction.Addiction;
import com.voranix.lapobla.addiction.AddictionData;
import com.voranix.lapobla.economy.BankData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** El cliente pide los datos de las apps y el servidor responde solo con los del propio jugador. */
public final class AppsNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LaPobla.MODID, "apps"), () -> VERSION, VERSION::equals, VERSION::equals);

    private AppsNetwork() {
    }

    public record Request() {
    }

    public record Data(long balance, List<BankData.Movement> movements, String health) {
        static void encode(Data data, FriendlyByteBuf buf) {
            buf.writeLong(data.balance);
            buf.writeCollection(data.movements, (b, m) -> {
                b.writeLong(m.time());
                b.writeLong(m.amount());
                b.writeUtf(m.label(), 64);
            });
            buf.writeUtf(data.health, 256);
        }

        static Data decode(FriendlyByteBuf buf) {
            long balance = buf.readLong();
            List<BankData.Movement> movements = buf.readList(
                    b -> new BankData.Movement(b.readLong(), b.readLong(), b.readUtf(64)));
            return new Data(balance, movements, buf.readUtf(256));
        }
    }

    public static void register() {
        CHANNEL.registerMessage(0, Request.class, (msg, buf) -> { }, buf -> new Request(),
                AppsNetwork::onRequest, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, Data.class, Data::encode, Data::decode,
                AppsNetwork::onData, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void request() {
        CHANNEL.sendToServer(new Request());
    }

    private static void onRequest(Request msg, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }
            BankData bank = BankData.get(player.server);
            var addiction = AddictionData.get(player.server).peek(player.getUUID());
            Data data = new Data(bank.balance(player.getUUID()), bank.history(player.getUUID()),
                    Addiction.describe(addiction == null ? 0 : addiction.level));
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), data);
        });
        context.get().setPacketHandled(true);
    }

    private static void onData(Data data, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.voranix.lapobla.phone.client.AppsScreen.receive(data)));
        context.get().setPacketHandled(true);
    }
}
