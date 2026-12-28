package com.voranix.lapobla.tattoo;

import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.economy.Money;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Sincronizacion al entrar y comandos /tatuaje. */
@Mod.EventBusSubscriber(modid = LaPobla.MODID)
public final class TattooEvents {
    private TattooEvents() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            TattooNet.sendAllTo(sp);
            TattooNet.broadcast(sp.server, sp.getUUID());
        }
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tatuaje")
                .then(Commands.literal("lista").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    List<String> l = TattooData.get(p.server).of(p.getUUID());
                    if (l.isEmpty()) ctx.getSource().sendSuccess(() -> Component.translatable("lapobla.tattoo.none"), false);
                    else ctx.getSource().sendSuccess(() -> Component.translatable("lapobla.tattoo.list", String.join(", ", l)), false);
                    return 1;
                }))
                .then(Commands.literal("quitar")
                        .then(Commands.literal("todo").executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            TattooData d = TattooData.get(p.server);
                            int n = d.of(p.getUUID()).size();
                            if (n == 0) { ctx.getSource().sendFailure(Component.translatable("lapobla.tattoo.none")); return 0; }
                            long cost = com.voranix.lapobla.shop.ShopPrices.price(p.server, "tattoo_remove") * n;
                            if (com.voranix.lapobla.shop.Pay.charge(p, cost, null) == null) { ctx.getSource().sendFailure(Component.translatable("lapobla.shop.no_money", Money.pesos(cost))); return 0; }
                            d.clear(p.getUUID());
                            TattooNet.broadcast(p.server, p.getUUID());
                            ctx.getSource().sendSuccess(() -> Component.translatable("lapobla.tattoo.remove_all", Money.pesos(cost)), false);
                            return 1;
                        }))
                        .then(Commands.argument("diseno", StringArgumentType.word()).executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String id = StringArgumentType.getString(ctx, "diseno");
                            TattooData d = TattooData.get(p.server);
                            if (d.of(p.getUUID()).stream().noneMatch(e -> e.equals(id) || TattooPart.designOf(e).equals(id) || TattooPart.partOf(e).id.equals(id))) { ctx.getSource().sendFailure(Component.translatable("lapobla.tattoo.unknown")); return 0; }
                            if (com.voranix.lapobla.shop.Pay.charge(p, com.voranix.lapobla.shop.ShopPrices.price(p.server, "tattoo_remove"), null) == null) { ctx.getSource().sendFailure(Component.translatable("lapobla.shop.no_money", Money.pesos(com.voranix.lapobla.shop.ShopPrices.price(p.server, "tattoo_remove")))); return 0; }
                            d.remove(p.getUUID(), id);
                            TattooNet.broadcast(p.server, p.getUUID());
                            ctx.getSource().sendSuccess(() -> Component.translatable("lapobla.tattoo.removed", id, Money.pesos(com.voranix.lapobla.shop.ShopPrices.price(p.server, "tattoo_remove"))), false);
                            return 1;
                        })))
                .then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("borrar").then(Commands.argument("jugador", EntityArgument.player()).executes(ctx -> {
                            ServerPlayer t = EntityArgument.getPlayer(ctx, "jugador");
                            TattooData.get(t.server).clear(t.getUUID());
                            TattooNet.broadcast(t.server, t.getUUID());
                            ctx.getSource().sendSuccess(() -> Component.translatable("lapobla.tattoo.cleared", t.getGameProfile().getName()), true);
                            return 1;
                        })))
                        .then(Commands.literal("dar").then(Commands.argument("jugador", EntityArgument.player()).then(Commands.argument("diseno", StringArgumentType.word()).executes(ctx -> {
                            ServerPlayer t = EntityArgument.getPlayer(ctx, "jugador");
                            String id = StringArgumentType.getString(ctx, "diseno");
                            if (Tattoos.find(id) == null || !TattooData.get(t.server).add(t.getUUID(), id, TattooPart.nativeOf(id))) { ctx.getSource().sendFailure(Component.translatable("lapobla.tattoo.have")); return 0; }
                            TattooNet.broadcast(t.server, t.getUUID());
                            return 1;
                        }))))));
    }
}
