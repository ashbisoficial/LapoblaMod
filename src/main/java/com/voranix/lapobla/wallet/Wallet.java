package com.voranix.lapobla.wallet;

import com.voranix.lapobla.economy.Cash;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** Contenido de una billetera: 9 espacios guardados en el NBT del item. */
public final class Wallet {
    public static final int SLOTS = 9;
    private static final String KEY = "WalletItems";

    private Wallet() {
    }

    public static SimpleContainer read(ItemStack wallet) {
        SimpleContainer container = new SimpleContainer(SLOTS);
        CompoundTag tag = wallet.getTag();
        if (tag != null && tag.contains(KEY)) {
            NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag.getCompound(KEY), items);
            for (int i = 0; i < SLOTS; i++) {
                container.setItem(i, items.get(i));
            }
        }
        return container;
    }

    public static void write(ItemStack wallet, Container container) {
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < SLOTS; i++) {
            items.set(i, container.getItem(i));
        }
        CompoundTag content = new CompoundTag();
        ContainerHelper.saveAllItems(content, items);
        wallet.getOrCreateTag().put(KEY, content);
    }

    /** Valor de las monedas guardadas, en unidades de cuenta. */
    public static long value(ItemStack wallet) {
        return Cash.countIn(read(wallet));
    }
}
