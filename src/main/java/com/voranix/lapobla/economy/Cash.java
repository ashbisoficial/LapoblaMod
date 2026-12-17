package com.voranix.lapobla.economy;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Efectivo fisico: las monedas que el jugador lleva en el inventario. Es lo que se puede robar,
 * perder al morir o esconder; lo que esta en el banco ({@link BankData}) es dinero digital.
 */
public final class Cash {
    private Cash() {
    }

    /** Valor total de las monedas en el inventario, en unidades de cuenta. */
    public static long count(ServerPlayer player) {
        Inventory inv = player.getInventory();
        long total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            for (Coin coin : Coin.values()) {
                if (coin.matches(stack)) {
                    total += coin.units() * stack.getCount();
                    break;
                }
            }
        }
        return total;
    }

    /**
     * Cobra {@code amount} en efectivo. Quita primero las monedas chicas y, si se pasa, devuelve el
     * vuelto en monedas. Devuelve {@code false} (sin tocar nada) si no alcanza el efectivo.
     */
    public static boolean pay(ServerPlayer player, long amount) {
        if (amount <= 0) {
            return true;
        }
        if (count(player) < amount) {
            return false;
        }
        long remaining = amount;
        Inventory inv = player.getInventory();
        for (Coin coin : Coin.values()) {
            if (remaining <= 0) {
                break;
            }
            for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
                ItemStack stack = inv.getItem(i);
                if (!coin.matches(stack)) {
                    continue;
                }
                long needed = (remaining + coin.units() - 1) / coin.units();
                int take = (int) Math.min(stack.getCount(), needed);
                stack.shrink(take);
                if (stack.isEmpty()) {
                    inv.setItem(i, ItemStack.EMPTY);
                }
                remaining -= (long) take * coin.units();
            }
        }
        inv.setChanged();
        player.containerMenu.broadcastChanges();
        if (remaining < 0) {
            give(player, -remaining);
        }
        return true;
    }

    /** Entrega {@code amount} en monedas (las mas grandes posibles). Lo que no cabe cae al suelo. */
    public static void give(ServerPlayer player, long amount) {
        long left = amount;
        for (Coin coin : Coin.DESCENDING) {
            Item item = coin.item();
            if (item == null) {
                continue;
            }
            long count = left / coin.units();
            left %= coin.units();
            while (count > 0) {
                int n = (int) Math.min(count, 64);
                ItemStack stack = new ItemStack(item, n);
                player.getInventory().add(stack);
                if (!stack.isEmpty()) {
                    player.drop(stack, false);
                }
                count -= n;
            }
        }
        player.containerMenu.broadcastChanges();
    }
}
