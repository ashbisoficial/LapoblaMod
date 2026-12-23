package com.voranix.lapobla.addiction;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.economy.BankData;
import com.voranix.lapobla.economy.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

/**
 * /adiccion - para jugadores: {@code estado} y {@code tratamiento} (se paga desde el banco).
 * Para el staff (permiso 2): {@code sustancia agregar|quitar|lista} define que items son drogas;
 * {@code admin ver|poner|limpiar} maneja el nivel de un jugador.
 */
@Mod.EventBusSubscriber(modid = LaPobla.MODID)
public final class AddictionCommands {
    private AddictionCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("adiccion")
                .executes(AddictionCommands::status)
                .then(Commands.literal("estado").executes(AddictionCommands::status))
                .then(Commands.literal("tratamiento").executes(AddictionCommands::treatment))
                .then(Commands.literal("sustancia")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("agregar")
                                .then(Commands.argument("potencia", IntegerArgumentType.integer(1, 100))
                                        .executes(ctx -> addSubstance(ctx, null))
                                        .then(Commands.argument("item", StringArgumentType.string())
                                                .executes(ctx -> addSubstance(ctx, StringArgumentType.getString(ctx, "item"))))))
                        .then(Commands.literal("quitar")
                                .executes(ctx -> removeSubstance(ctx, null))
                                .then(Commands.argument("item", StringArgumentType.string())
                                        .executes(ctx -> removeSubstance(ctx, StringArgumentType.getString(ctx, "item")))))
                        .then(Commands.literal("lista").executes(AddictionCommands::listSubstances)))
                .then(Commands.literal("admin")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("ver")
                                .then(Commands.argument("jugador", EntityArgument.player())
                                        .executes(AddictionCommands::adminView)))
                        .then(Commands.literal("poner")
                                .then(Commands.argument("jugador", EntityArgument.player())
                                        .then(Commands.argument("nivel", IntegerArgumentType.integer(0, 100))
                                                .executes(AddictionCommands::adminSet))))
                        .then(Commands.literal("limpiar")
                                .then(Commands.argument("jugador", EntityArgument.player())
                                        .executes(ctx -> adminClear(ctx))))));
    }

    private static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        var p = AddictionData.get(player.server).peek(player.getUUID());
        double level = p == null ? 0 : p.level;
        ctx.getSource().sendSuccess(() -> Component.literal("Tu estado: " + Addiction.describe(level) + ".")
                .withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int treatment(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        AddictionData data = AddictionData.get(player.server);
        var p = data.peek(player.getUUID());
        if (p == null || p.level < 1) {
            ctx.getSource().sendFailure(Component.literal("No necesitas tratamiento."));
            return 0;
        }
        if (!BankData.get(player.server).withdraw(player.getUUID(), Addiction.TREATMENT_COST)) {
            ctx.getSource().sendFailure(Component.literal("El tratamiento cuesta "
                    + Money.pesos(Addiction.TREATMENT_COST) + " y no te alcanza en el banco."));
            return 0;
        }
        p.level = 0;
        p.inWithdrawal = false;
        p.recentDoses = 0;
        data.setDirty();
        Addiction.clearWithdrawal(player);
        ctx.getSource().sendSuccess(() -> Component.literal("Tratamiento completo (" + Money.pesos(Addiction.TREATMENT_COST)
                + "). Estás limpio.").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int addSubstance(CommandContext<CommandSourceStack> ctx, String id) throws CommandSyntaxException {
        int potency = IntegerArgumentType.getInteger(ctx, "potencia");
        if (id == null) {
            ItemStack held = ctx.getSource().getPlayerOrException().getMainHandItem();
            var key = held.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(held.getItem());
            if (key == null) {
                ctx.getSource().sendFailure(Component.literal("Sostén el item en la mano o escribe su id."));
                return 0;
            }
            id = key.toString();
        }
        AddictionData.get(ctx.getSource().getServer()).setSubstance(id, potency);
        String shown = id;
        ctx.getSource().sendSuccess(() -> Component.literal(shown + " ahora es sustancia (potencia " + potency + ")."), true);
        return 1;
    }

    private static int removeSubstance(CommandContext<CommandSourceStack> ctx, String id) throws CommandSyntaxException {
        if (id == null) {
            ItemStack held = ctx.getSource().getPlayerOrException().getMainHandItem();
            var key = held.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(held.getItem());
            if (key == null) {
                ctx.getSource().sendFailure(Component.literal("Sostén el item en la mano o escribe su id."));
                return 0;
            }
            id = key.toString();
        }
        boolean ok = AddictionData.get(ctx.getSource().getServer()).removeSubstance(id);
        String shown = id;
        if (ok) {
            ctx.getSource().sendSuccess(() -> Component.literal(shown + " ya no es sustancia."), true);
        } else {
            ctx.getSource().sendFailure(Component.literal(shown + " no estaba en la lista."));
        }
        return ok ? 1 : 0;
    }

    private static int listSubstances(CommandContext<CommandSourceStack> ctx) {
        Map<String, Integer> subs = AddictionData.get(ctx.getSource().getServer()).substances();
        if (subs.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.literal("No hay sustancias. Usa /adiccion sustancia agregar <potencia> con el item en la mano."), false);
        } else {
            subs.forEach((item, potency) ->
                    ctx.getSource().sendSuccess(() -> Component.literal(item + "  potencia " + potency), false));
        }
        return subs.size();
    }

    private static int adminView(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
        var p = AddictionData.get(ctx.getSource().getServer()).peek(target.getUUID());
        double level = p == null ? 0 : p.level;
        ctx.getSource().sendSuccess(() -> Component.literal(target.getGameProfile().getName() + ": nivel "
                + Math.round(level) + " (" + Addiction.describe(level) + ")"
                + (p != null && p.inWithdrawal ? ", en abstinencia" : "")), false);
        return 1;
    }

    private static int adminSet(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
        int level = IntegerArgumentType.getInteger(ctx, "nivel");
        AddictionData data = AddictionData.get(ctx.getSource().getServer());
        var p = data.player(target.getUUID());
        p.level = level;
        p.lastDose = target.serverLevel().getGameTime();
        p.inWithdrawal = false;
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.literal("Nivel de " + target.getGameProfile().getName() + " fijado en " + level + "."), true);
        return 1;
    }

    private static int adminClear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
        AddictionData data = AddictionData.get(ctx.getSource().getServer());
        var p = data.player(target.getUUID());
        p.level = 0;
        p.recentDoses = 0;
        p.inWithdrawal = false;
        data.setDirty();
        Addiction.clearWithdrawal(target);
        ctx.getSource().sendSuccess(() -> Component.literal(target.getGameProfile().getName() + " quedó limpio."), true);
        return 1;
    }
}
