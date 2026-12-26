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

/** /telefono propio [jugador] (telefono de La Pobla) y /telefono dar [jugador] - el staff le entrega un telefono MRPhone (y /telefono carcasas las entrega todas). */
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
                .then(Commands.literal("propio")
                        .executes(ctx -> giveOwn(ctx.getSource().getPlayerOrException(), ctx))
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> giveOwn(EntityArgument.getPlayer(ctx, "jugador"), ctx))))
                .then(Commands.literal("ids").executes(PhoneCommands::ids))
                .then(Commands.literal("carcasas")
                        .executes(ctx -> give(ctx, ctx.getSource().getPlayerOrException(), true))
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> give(ctx, EntityArgument.getPlayer(ctx, "jugador"), true)))));
    }

    private static int give(CommandContext<CommandSourceStack> ctx, ServerPlayer target, boolean cases)
            throws CommandSyntaxException {
        int n = 0;
        java.util.List<Item> list = cases ? PhoneItems.cases() : PhoneItems.phones();
        if (list.isEmpty()) {
            list = PhoneItems.allOfMod();
        }
        for (Item item : list) {
            Cash.giveItem(target, item, 1);
            n++;
        }
        if (n == 0) {
            ctx.getSource().sendFailure(Component.literal(
                    "No hay ningún ítem del mod newphone registrado. ¿Está instalado MikasRevs Phone 2 en el servidor? Usa /telefono ids para ver qué hay."));
            return 0;
        }
        int count = n;
        ctx.getSource().sendSuccess(() -> Component.literal("Entregado a " + target.getGameProfile().getName()
                + ": " + count + " ítem(s) de MRPhone."), true);
        return n;
    }

    private static int giveOwn(ServerPlayer target, CommandContext<CommandSourceStack> ctx) {
        net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(com.voranix.lapobla.ModItems.PHONE.get());
        com.voranix.lapobla.smartphone.PhoneItem.setFull(st);
        if (!target.getInventory().add(st)) target.drop(st, false);
        ctx.getSource().sendSuccess(() -> Component.literal("Teléfono completo de La Pobla entregado a " + target.getGameProfile().getName() + "."), true);
        return 1;
    }

    private static int ids(CommandContext<CommandSourceStack> ctx) {
        java.util.List<Item> all = PhoneItems.allOfMod();
        if (all.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("No encontré ítems de teléfono (namespace con phone/mikas). Mods cargados: " + net.minecraftforge.fml.ModList.get().getMods().stream().map(m -> m.getModId()).filter(m -> m.contains("phone") || m.contains("mikas")).toList()));
            return 0;
        }
        for (Item i : all) {
            ctx.getSource().sendSuccess(() -> Component.literal(String.valueOf(
                    net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(i))), false);
        }
        return all.size();
    }
}
