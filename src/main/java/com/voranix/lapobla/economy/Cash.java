package com.voranix.lapobla.economy;

import com.voranix.lapobla.cash.CashItems;
import com.voranix.lapobla.wallet.Wallet;
import com.voranix.lapobla.wallet.WalletItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Efectivo fisico: las monedas que el jugador lleva en el inventario o dentro de una billetera
 * ({@link WalletItem}). Es lo que se puede robar, perder o esconder; lo que esta en el banco
 * ({@link BankData}) es dinero digital.
 */
public final class Cash {
    private Cash() {
    }

    /** Valor de las monedas que hay dentro de un contenedor (inventario o billetera). */
    public static long countIn(Container container) {
        long total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            total += CashItems.valueOf(stack) * stack.getCount();
        }
        return total;
    }

    /** Valor total de las monedas sueltas y las guardadas en billeteras, en unidades de cuenta. */
    public static long count(ServerPlayer player) {
        Inventory inv = player.getInventory();
        long total = countIn(inv);
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.getItem() instanceof WalletItem) {
                total += Wallet.value(stack);
            }
        }
        return total;
    }

    /**
     * Quita monedas de un contenedor, de las chicas a las grandes, hasta cubrir {@code remaining}.
     * Devuelve lo que aun falta por cubrir; si es negativo, se paso y hay que dar vuelto.
     */
    private static long removeFrom(Container container, long remaining) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (CashItems.valueOf(container.getItem(i)) > 0) {
                slots.add(i);
            }
        }
        slots.sort(Comparator.comparingLong(i -> CashItems.valueOf(container.getItem(i))));
        for (int i : slots) {
            if (remaining <= 0) {
                break;
            }
            ItemStack stack = container.getItem(i);
            long unit = CashItems.valueOf(stack);
            long needed = (remaining + unit - 1) / unit;
            int take = (int) Math.min(stack.getCount(), needed);
            stack.shrink(take);
            if (stack.isEmpty()) {
                container.setItem(i, ItemStack.EMPTY);
            }
            remaining -= (long) take * unit;
        }
        return remaining;
    }

    /**
     * Cobra {@code amount} en efectivo: primero las monedas sueltas y luego las de las billeteras,
     * siempre de las chicas a las grandes. Si se pasa, devuelve el vuelto en monedas sueltas.
     * Devuelve {@code false} (sin tocar nada) si no alcanza el efectivo.
     */
    public static boolean pay(ServerPlayer player, long amount) {
        if (amount <= 0) {
            return true;
        }
        if (count(player) < amount) {
            return false;
        }
        Inventory inv = player.getInventory();
        long remaining = removeFrom(inv, amount);
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.getItem() instanceof WalletItem) {
                SimpleContainer wallet = Wallet.read(stack);
                remaining = removeFrom(wallet, remaining);
                Wallet.write(stack, wallet);
            }
        }
        inv.setChanged();
        player.containerMenu.broadcastChanges();
        if (remaining < 0) {
            give(player, -remaining);
        }
        return true;
    }

    /** Entrega {@code count} unidades de un item al jugador; lo que no cabe cae al suelo. */
    public static void giveItem(ServerPlayer player, Item item, int count) {
        int left = count;
        while (left > 0) {
            int n = Math.min(left, item.getMaxStackSize());
            ItemStack stack = new ItemStack(item, n);
            player.getInventory().add(stack);
            if (!stack.isEmpty()) {
                player.drop(stack, false);
            }
            left -= n;
        }
        player.containerMenu.broadcastChanges();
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
