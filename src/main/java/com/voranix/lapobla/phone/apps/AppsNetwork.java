package com.voranix.lapobla.phone.apps;

import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.addiction.Addiction;
import com.voranix.lapobla.addiction.AddictionData;
import com.voranix.lapobla.economy.BankData;
import com.voranix.lapobla.phone.lock.PhoneLock;
import com.voranix.lapobla.phone.lock.PhoneLockData;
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
    private static final String VERSION = "2";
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

    /** Servidor -> cliente: el telefono que intentas usar es de otra persona. */
    public record Locked(String owner, String message, boolean open, long balance,
                         List<BankData.Movement> movements) {
        static void encode(Locked l, FriendlyByteBuf buf) {
            buf.writeUtf(l.owner, 64);
            buf.writeUtf(l.message, 128);
            buf.writeBoolean(l.open);
            Data.encode(new Data(l.balance, l.movements, ""), buf);
        }

        static Locked decode(FriendlyByteBuf buf) {
            String owner = buf.readUtf(64);
            String message = buf.readUtf(128);
            boolean open = buf.readBoolean();
            Data data = Data.decode(buf);
            return new Locked(owner, message, open, data.balance(), data.movements());
        }
    }

    /** Cliente -> servidor: intento de clave para el telefono que se tiene en la mano. */
    public record Unlock(String key) {
    }

    public static void showLock(ServerPlayer player, String owner) {
        send(player, new Locked(owner, "", false, 0L, List.of()));
    }

    private static void send(ServerPlayer player, Locked locked) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), locked);
    }

    public static void unlock(String key) {
        CHANNEL.sendToServer(new Unlock(key));
    }

    private static void onUnlock(Unlock msg, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }
            // el servidor revisa que de verdad tenga en la mano un telefono ajeno
            for (var hand : net.minecraft.world.InteractionHand.values()) {
                var stack = player.getItemInHand(hand);
                var owner = PhoneLock.owner(stack);
                if (!PhoneLock.isPhone(stack) || owner == null || owner.equals(player.getUUID())) {
                    continue;
                }
                String name = PhoneLock.ownerName(stack);
                var check = PhoneLockData.get(player.server).check(owner, msg.key());
                if (check == PhoneLockData.Check.OK) {
                    BankData bank = BankData.get(player.server);
                    LaPobla.LOGGER.info("[telefono] {} abrio el telefono de {}",
                            player.getGameProfile().getName(), name);
                    send(player, new Locked(name, "", true, bank.balance(owner), bank.history(owner)));
                } else {
                    String text = switch (check) {
                        case NO_KEY -> "El dueño no tiene clave: no se puede abrir.";
                        case LOCKED -> "Bloqueado. Espera 5 minutos.";
                        default -> "Clave incorrecta.";
                    };
                    send(player, new Locked(name, text, false, 0L, List.of()));
                }
                return;
            }
        });
        context.get().setPacketHandled(true);
    }

    private static void onLocked(Locked locked, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.voranix.lapobla.phone.client.LockScreen.receive(locked)));
        context.get().setPacketHandled(true);
    }

    public static void register() {
        CHANNEL.registerMessage(0, Request.class, (msg, buf) -> { }, buf -> new Request(),
                AppsNetwork::onRequest, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, Data.class, Data::encode, Data::decode,
                AppsNetwork::onData, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, Locked.class, Locked::encode, Locked::decode,
                AppsNetwork::onLocked, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3, Unlock.class, (msg, buf) -> buf.writeUtf(msg.key(), 8),
                buf -> new Unlock(buf.readUtf(8)), AppsNetwork::onUnlock,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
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
