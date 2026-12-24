package com.voranix.lapobla.phone;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.economy.Cash;
import com.voranix.lapobla.phone.lock.PhoneLock;
import com.voranix.lapobla.phone.lock.PhoneLockData;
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
                .then(Commands.literal("clave")
                        .then(Commands.argument("numeros", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .executes(PhoneCommands::setKey)))
                .then(Commands.literal("liberar")
                        .requires(src -> src.hasPermission(2))
                        .executes(PhoneCommands::release))
                .then(Commands.literal("dar")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> give(ctx, ctx.getSource().getPlayerOrException(), false))
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> give(ctx, EntityArgument.getPlayer(ctx, "jugador"), false))))
                .then(Commands.literal("ids").requires(src -> src.hasPermission(2)).executes(PhoneCommands::ids))
                .then(Commands.literal("carcasas")
                        .requires(src -> src.hasPermission(2))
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
            var stack = new net.minecraft.world.item.ItemStack(item);
            if (PhoneLock.isPhone(stack)) {
                PhoneLock.claim(stack, target); // el telefono entregado ya es de quien lo recibe
                if (!target.getInventory().add(stack)) {
                    target.drop(stack, false);
                }
            } else {
                Cash.giveItem(target, item, 1);
            }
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

    private static int setKey(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String key = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "numeros");
        if (!key.matches("[0-9]{4,8}")) {
            ctx.getSource().sendFailure(Component.literal("La clave son de 4 a 8 números."));
            return 0;
        }
        PhoneLockData.get(player.server).set(player.getUUID(), key);
        ctx.getSource().sendSuccess(() -> Component.literal("Clave del teléfono guardada."), false);
        return 1;
    }

    private static int release(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var stack = ctx.getSource().getPlayerOrException().getMainHandItem();
        if (!PhoneLock.isPhone(stack)) {
            ctx.getSource().sendFailure(Component.literal("Sostén el teléfono en la mano."));
            return 0;
        }
        PhoneLock.release(stack);
        ctx.getSource().sendSuccess(() -> Component.literal("Teléfono liberado: será del próximo que lo use."), true);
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
