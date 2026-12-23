package com.voranix.lapobla.cash;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/** Billete o fajo: se lleva en el inventario como efectivo y se puede dejar sobre una superficie. */
public class CashBlockItem extends BlockItem implements CashItems.Valued {
    private final long value;

    public CashBlockItem(Block block, Properties properties, long value) {
        super(block, properties);
        this.value = value;
    }

    @Override
    public long cashValue() {
        return value;
    }
}
