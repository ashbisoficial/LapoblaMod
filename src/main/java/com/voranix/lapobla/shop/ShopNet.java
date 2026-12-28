package com.voranix.lapobla.shop;

import com.voranix.lapobla.LaPobla;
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

/** Red de la maquina expendedora: el servidor abre la interfaz con los productos y el cliente pide comprar uno. */
public final class ShopNet {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LaPobla.MODID, "shop"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private ShopNet() {
    }

    public static void init() {
        CHANNEL.registerMessage(0, Open.class, Open::encode, Open::decode, Open::handle);
        CHANNEL.registerMessage(1, Buy.class, Buy::encode, Buy::decode, Buy::handle);
        CHANNEL.registerMessage(2, Toast.class, Toast::encode, Toast::decode, Toast::handle);
    }

    public static void open(ServerPlayer p, BlockPos pos) {
        List<String> ids = new ArrayList<>();
        List<Long> prices = new ArrayList<>();
        for (VendingBlock.Product pr : VendingBlock.PRODUCTS) {
            ids.add(pr.id());
            prices.add(ShopPrices.price(p.server, ShopPrices.vendKey(pr.id())));
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Open(pos, ids, prices));
    }

    public static void toast(ServerPlayer p, Component text, boolean ok) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Toast(text, ok));
    }

    public record Open(BlockPos pos, List<String> ids, List<Long> prices) {
        static void encode(Open m, FriendlyByteBuf b) {
            b.writeBlockPos(m.pos);
            b.writeVarInt(m.ids.size());
            for (int i = 0; i < m.ids.size(); i++) {
                b.writeUtf(m.ids.get(i));
                b.writeLong(m.prices.get(i));
            }
        }

        static Open decode(FriendlyByteBuf b) {
            BlockPos pos = b.readBlockPos();
            int n = b.readVarInt();
            List<String> ids = new ArrayList<>();
            List<Long> prices = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                ids.add(b.readUtf());
                prices.add(b.readLong());
            }
            return new Open(pos, ids, prices);
        }

        static void handle(Open m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.voranix.lapobla.shop.client.VendingScreen.open(m.pos, m.ids, m.prices)));
            c.setPacketHandled(true);
        }
    }

    public record Buy(BlockPos pos, int index) {
        static void encode(Buy m, FriendlyByteBuf b) {
            b.writeBlockPos(m.pos);
            b.writeVarInt(m.index);
        }

        static Buy decode(FriendlyByteBuf b) {
            return new Buy(b.readBlockPos(), b.readVarInt());
        }

        static void handle(Buy m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            ServerPlayer sp = c.getSender();
            c.enqueueWork(() -> {
                if (sp != null) VendingBlock.buy(sp, m.pos, m.index);
            });
            c.setPacketHandled(true);
        }
    }

    public record Toast(Component text, boolean ok) {
        static void encode(Toast m, FriendlyByteBuf b) {
            b.writeComponent(m.text);
            b.writeBoolean(m.ok);
        }

        static Toast decode(FriendlyByteBuf b) {
            return new Toast(b.readComponent(), b.readBoolean());
        }

        static void handle(Toast m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.voranix.lapobla.shop.client.VendingScreen.toast(m.text, m.ok)));
            c.setPacketHandled(true);
        }
    }
}
