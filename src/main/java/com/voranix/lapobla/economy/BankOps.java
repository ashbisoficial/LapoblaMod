package com.voranix.lapobla.economy;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/**
 * Operaciones del banco que comparten los comandos y el cajero, para que ambos se comporten igual.
 * Cada operacion devuelve un {@link Result} con el mensaje listo para mostrar al jugador.
 */
public final class BankOps {
    private BankOps() {
    }

    public record Result(boolean ok, String message) {
        static Result ok(String message) {
            return new Result(true, message);
        }

        static Result fail(String message) {
            return new Result(false, message);
        }
    }

    /** Pasa efectivo al banco. {@code requested < 0} significa "todo el efectivo". */
    public static Result deposit(ServerPlayer player, long requested) {
        BankData bank = BankData.get(player.server);
        long amount = requested < 0 ? Cash.count(player) : requested;
        if (amount <= 0) {
            return Result.fail("No llevas efectivo para depositar.");
        }
        if (bank.balance(player.getUUID()) + amount > BankData.MAX_BALANCE) {
            return Result.fail("Tu cuenta no puede guardar tanto dinero.");
        }
        if (!Cash.pay(player, amount)) {
            return Result.fail("No tienes tanto efectivo. Llevas " + Money.pesos(Cash.count(player)) + ".");
        }
        bank.deposit(player.getUUID(), amount);
        return Result.ok("Depositaste " + Money.pesos(amount) + ". Saldo: " + Money.pesos(bank.balance(player.getUUID())));
    }

    /** Pasa saldo del banco a monedas en el inventario. */
    public static Result withdraw(ServerPlayer player, long amount) {
        BankData bank = BankData.get(player.server);
        if (!bank.withdraw(player.getUUID(), amount)) {
            return Result.fail("Saldo insuficiente. Tienes " + Money.pesos(bank.balance(player.getUUID())) + ".");
        }
        Cash.give(player, amount);
        return Result.ok("Retiraste " + Money.pesos(amount) + ". Saldo: " + Money.pesos(bank.balance(player.getUUID())));
    }

    /** Retira {@code count} unidades de un item que vale {@code unitValue} cada una (billetes, fajos). */
    public static Result withdrawItem(ServerPlayer player, Item item, long unitValue, int count) {
        BankData bank = BankData.get(player.server);
        long amount = unitValue * count;
        if (!bank.withdraw(player.getUUID(), amount)) {
            return Result.fail("Saldo insuficiente. Tienes " + Money.pesos(bank.balance(player.getUUID())) + ".");
        }
        Cash.giveItem(player, item, count);
        return Result.ok("Retiraste " + Money.pesos(amount) + ". Saldo: " + Money.pesos(bank.balance(player.getUUID())));
    }
}
