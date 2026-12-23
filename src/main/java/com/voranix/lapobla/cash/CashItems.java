package com.voranix.lapobla.cash;

import com.voranix.lapobla.economy.Coin;
import net.minecraft.world.item.ItemStack;

/** Valor de efectivo de cualquier item: monedas de voranixmod, billetes y fajos de La Pobla. */
public final class CashItems {
    private CashItems() {
    }

    /** Items de La Pobla que valen plata (billetes y fajos). */
    public interface Valued {
        /** Valor de UN item, en unidades de cuenta (pesos). */
        long cashValue();
    }

    /** Valor de una unidad del item, o 0 si no es dinero. */
    public static long valueOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.getItem() instanceof Valued valued) {
            return valued.cashValue();
        }
        for (Coin coin : Coin.values()) {
            if (coin.matches(stack)) {
                return coin.units();
            }
        }
        return 0;
    }
}
