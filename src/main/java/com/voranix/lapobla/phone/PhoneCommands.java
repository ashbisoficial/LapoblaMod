package com.voranix.lapobla.phone;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.economy.Cash;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** /telefono dar [jugador] - el staff le entrega un telefono MRPhone (y /telefono carcasas las entrega todas). */
@Mod.EventBusSubscriber(modid = LaPobla.MODID)
public final class PhoneCommands {
    private PhoneCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("telefono")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("dar")
                        .executes(ctx -> give(ctx, ctx.getSource().getPlayerOrException(), false))
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> give(ctx, EntityArgument.getPlayer(ctx, "jugador"), false))))
                .then(Commands.literal("carcasas")
                        .executes(ctx -> give(ctx, ctx.getSource().getPlayerOrException(), true))
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> give(ctx, EntityArgument.getPlayer(ctx, "jugador"), true)))));
    }

    private static int give(CommandContext<CommandSourceStack> ctx, ServerPlayer target, boolean cases)
            throws CommandSyntaxException {
        int n = 0;
        if (cases) {
            for (String style : PhoneItems.CASE_STYLES) {
                Item item = PhoneItems.find(style + "_phone_case");
                if (item != null) {
                    Cash.giveItem(target, item, 1);
                    n++;
                }
            }
        } else {
            Item phone = PhoneItems.find(PhoneItems.PHONE);
            if (phone != null) {
                Cash.giveItem(target, phone, 1);
                n = 1;
            }
        }
        if (n == 0) {
            ctx.getSource().sendFailure(Component.literal(
                    "No encontré esos items de MRPhone. ¿Está instalado MikasRevs Phone 2 (newphone)?"));
            return 0;
        }
        int count = n;
        ctx.getSource().sendSuccess(() -> Component.literal("Entregado a " + target.getGameProfile().getName()
                + ": " + count + (cases ? " carcasas." : " teléfono.")), true);
        return n;
    }
}
