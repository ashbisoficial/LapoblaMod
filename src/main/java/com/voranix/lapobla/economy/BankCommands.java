package com.voranix.lapobla.economy;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.voranix.lapobla.LaPobla;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * /banco - saldo, depositar, retirar y transferir. Subcomando {@code admin} (permiso 2) para que
 * el staff entregue, quite o fije saldo.
 * <p>
 * Los cajeros (bloques) llegaran despues y usaran exactamente las mismas operaciones de
 * {@link BankData} y {@link Cash}.
 */
@Mod.EventBusSubscriber(modid = LaPobla.MODID)
public final class BankCommands {
    private BankCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        LiteralArgumentBuilder<CommandSourceStack> banco = Commands.literal("banco")
                .executes(BankCommands::balance)
                .then(Commands.literal("saldo").executes(BankCommands::balance))
                .then(Commands.literal("depositar")
                        .then(Commands.literal("todo").executes(ctx -> deposit(ctx, -1L)))
                        .then(Commands.argument("monto", amountArg())
                                .executes(ctx -> deposit(ctx, LongArgumentType.getLong(ctx, "monto")))))
                .then(Commands.literal("retirar")
                        .then(Commands.argument("monto", amountArg())
                                .executes(ctx -> withdraw(ctx, LongArgumentType.getLong(ctx, "monto")))))
                .then(Commands.literal("transferir")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .then(Commands.argument("monto", amountArg())
                                        .executes(BankCommands::transfer))))
                .then(Commands.literal("admin")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("ver")
                                .then(Commands.argument("jugador", EntityArgument.player())
                                        .executes(BankCommands::adminView)))
                        .then(Commands.literal("dar")
                                .then(Commands.argument("jugador", EntityArgument.player())
                                        .then(Commands.argument("monto", amountArg())
                                                .executes(ctx -> adminChange(ctx, Op.GIVE)))))
                        .then(Commands.literal("quitar")
                                .then(Commands.argument("jugador", EntityArgument.player())
                                        .then(Commands.argument("monto", amountArg())
                                                .executes(ctx -> adminChange(ctx, Op.TAKE)))))
                        .then(Commands.literal("fijar")
                                .then(Commands.argument("jugador", EntityArgument.player())
                                        .then(Commands.argument("monto", LongArgumentType.longArg(0, BankData.MAX_BALANCE))
                                                .executes(ctx -> adminChange(ctx, Op.SET))))));

        dispatcher.register(banco);
    }

    private static LongArgumentType amountArg() {
        return LongArgumentType.longArg(1, BankData.MAX_BALANCE);
    }

    // ------------------------------------------------------------------ jugador

    private static int balance(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        BankData bank = BankData.get(ctx.getSource().getServer());
        ok(ctx, "Banco: " + Money.format(bank.balance(player.getUUID()))
                + "   |   Efectivo: " + Money.format(Cash.count(player)));
        return Command.SINGLE_SUCCESS;
    }

    private static int deposit(CommandContext<CommandSourceStack> ctx, long requested) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        BankData bank = BankData.get(ctx.getSource().getServer());
        long amount = requested < 0 ? Cash.count(player) : requested;
        if (amount <= 0) {
            fail(ctx, "No llevas efectivo para depositar.");
            return 0;
        }
        if (bank.balance(player.getUUID()) + amount > BankData.MAX_BALANCE) {
            fail(ctx, "Tu cuenta no puede guardar tanto dinero.");
            return 0;
        }
        if (!Cash.pay(player, amount)) {
            fail(ctx, "No tienes tanto efectivo. Llevas " + Money.format(Cash.count(player)) + ".");
            return 0;
        }
        bank.deposit(player.getUUID(), amount);
        ok(ctx, "Depositaste " + Money.format(amount) + ". Saldo: " + Money.format(bank.balance(player.getUUID())));
        return Command.SINGLE_SUCCESS;
    }

    private static int withdraw(CommandContext<CommandSourceStack> ctx, long amount) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        BankData bank = BankData.get(ctx.getSource().getServer());
        if (!bank.withdraw(player.getUUID(), amount)) {
            fail(ctx, "Saldo insuficiente. Tienes " + Money.format(bank.balance(player.getUUID())) + ".");
            return 0;
        }
        Cash.give(player, amount);
        ok(ctx, "Retiraste " + Money.format(amount) + ". Saldo: " + Money.format(bank.balance(player.getUUID())));
        return Command.SINGLE_SUCCESS;
    }

    private static int transfer(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer from = ctx.getSource().getPlayerOrException();
        ServerPlayer to = EntityArgument.getPlayer(ctx, "jugador");
        long amount = LongArgumentType.getLong(ctx, "monto");
        if (from.getUUID().equals(to.getUUID())) {
            fail(ctx, "No puedes transferirte a ti mismo.");
            return 0;
        }
        BankData bank = BankData.get(ctx.getSource().getServer());
        if (bank.balance(from.getUUID()) < amount) {
            fail(ctx, "Saldo insuficiente. Tienes " + Money.format(bank.balance(from.getUUID())) + ".");
            return 0;
        }
        if (!bank.transfer(from.getUUID(), to.getUUID(), amount)) {
            fail(ctx, "La cuenta de " + to.getGameProfile().getName() + " no puede recibir tanto dinero.");
            return 0;
        }
        LaPobla.LOGGER.info("[banco] {} -> {}: {}", from.getGameProfile().getName(), to.getGameProfile().getName(), amount);
        ok(ctx, "Transferiste " + Money.format(amount) + " a " + to.getGameProfile().getName()
                + ". Saldo: " + Money.format(bank.balance(from.getUUID())));
        to.sendSystemMessage(Component.literal("Recibiste " + Money.format(amount) + " de "
                + from.getGameProfile().getName() + ".").withStyle(ChatFormatting.GREEN));
        return Command.SINGLE_SUCCESS;
    }

    // -------------------------------------------------------------------- admin

    private enum Op {GIVE, TAKE, SET}

    private static int adminView(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
        BankData bank = BankData.get(ctx.getSource().getServer());
        ok(ctx, target.getGameProfile().getName() + " -> Banco: " + Money.format(bank.balance(target.getUUID()))
                + "   |   Efectivo: " + Money.format(Cash.count(target)));
        return Command.SINGLE_SUCCESS;
    }

    private static int adminChange(CommandContext<CommandSourceStack> ctx, Op op) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
        long amount = LongArgumentType.getLong(ctx, "monto");
        BankData bank = BankData.get(ctx.getSource().getServer());
        boolean done = switch (op) {
            case GIVE -> bank.deposit(target.getUUID(), amount);
            case TAKE -> bank.withdraw(target.getUUID(), amount);
            case SET -> {
                bank.set(target.getUUID(), amount);
                yield true;
            }
        };
        if (!done) {
            fail(ctx, op == Op.TAKE ? "Esa cuenta no tiene tanto saldo." : "La cuenta no puede guardar tanto dinero.");
            return 0;
        }
        LaPobla.LOGGER.info("[banco-admin] {} {} {} a {}", ctx.getSource().getTextName(), op, amount, target.getGameProfile().getName());
        ok(ctx, target.getGameProfile().getName() + " ahora tiene " + Money.format(bank.balance(target.getUUID())) + " en el banco.");
        return Command.SINGLE_SUCCESS;
    }

    // ------------------------------------------------------------------ mensajes

    private static void ok(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text).withStyle(ChatFormatting.GREEN), false);
    }

    private static void fail(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendFailure(Component.literal(text));
    }
}
