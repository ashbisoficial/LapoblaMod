package com.voranix.lapobla.shop;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** Contenido de un estante: hasta 16 ranuras con cualquier item, cada una con su precio. */
public class ShelfBE extends BlockEntity {
    public static final int MAX = 16;
    public final ItemStack[] items = new ItemStack[MAX];
    public final long[] prices = new long[MAX];
    public UUID owner;
    public String ownerName = "";
    /** Estante de tienda del servidor: el stock nunca se acaba (lo arma el staff). */
    public boolean infinite;

    public ShelfBE(BlockPos pos, BlockState state) {
        super(ShopRegistry.SHELF_BE.get(), pos, state);
        for (int i = 0; i < MAX; i++) items[i] = ItemStack.EMPTY;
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
        tag.putString("ownerName", ownerName);
        tag.putBoolean("infinite", infinite);
        ListTag list = new ListTag();
        for (int i = 0; i < MAX; i++) {
            if (items[i].isEmpty()) continue;
            CompoundTag c = new CompoundTag();
            c.putInt("Slot", i);
            c.put("Item", items[i].save(new CompoundTag()));
            c.putLong("Price", prices[i]);
            list.add(c);
        }
        tag.put("Stock", list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        ownerName = tag.getString("ownerName");
        infinite = tag.getBoolean("infinite");
        for (int i = 0; i < MAX; i++) {
            items[i] = ItemStack.EMPTY;
            prices[i] = 0;
        }
        ListTag list = tag.getList("Stock", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            int s = c.getInt("Slot");
            if (s < 0 || s >= MAX) continue;
            items[s] = ItemStack.of(c.getCompound("Item"));
            prices[s] = c.getLong("Price");
        }
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition).expandTowards(0, 1, 0);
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
