package com.voranix.lapobla.shop;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** Datos de una caja registradora: dueño, cobro pendiente y registro de ventas. */
public class CashRegisterBE extends BlockEntity {
    public UUID owner;
    public String ownerName = "";
    public long pending;
    public long total;
    public int sales;

    public CashRegisterBE(BlockPos pos, BlockState state) {
        super(ShopRegistry.REGISTER_BE.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) tag.putUUID("owner", owner);
        tag.putString("ownerName", ownerName);
        tag.putLong("pending", pending);
        tag.putLong("total", total);
        tag.putInt("sales", sales);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        ownerName = tag.getString("ownerName");
        pending = tag.getLong("pending");
        total = tag.getLong("total");
        sales = tag.getInt("sales");
    }
}
