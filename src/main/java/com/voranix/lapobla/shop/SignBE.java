package com.voranix.lapobla.shop;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** Texto de un cartel de precio (hasta 3 lineas). */
public class SignBE extends BlockEntity {
    public final String[] lines = {"", "", ""};
    public UUID owner;

    public SignBE(BlockPos pos, BlockState state) {
        super(ShopRegistry.SIGN_BE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) ShopPrices.SHELVES.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        ShopPrices.SHELVES.remove(this);
    }

    public void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) tag.putUUID("owner", owner);
        for (int i = 0; i < 3; i++) tag.putString("l" + i, lines[i]);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        for (int i = 0; i < 3; i++) lines[i] = tag.getString("l" + i);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
