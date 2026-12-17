package com.voranix.lapobla.economy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Saldos del banco, guardados con el mundo (data/lapobla_bank.dat). Una cuenta por jugador,
 * identificada por UUID, en unidades de cuenta (ver {@link Coin}). Nunca hay saldo negativo.
 */
public class BankData extends SavedData {
    private static final String NAME = "lapobla_bank";

    /** Tope por cuenta: evita desbordes y valores absurdos. */
    public static final long MAX_BALANCE = 1_000_000_000_000L;

    private final Map<UUID, Long> balances = new HashMap<>();

    public static BankData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(BankData::load, BankData::new, NAME);
    }

    public static BankData load(CompoundTag tag) {
        BankData data = new BankData();
        ListTag list = tag.getList("accounts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            try {
                data.balances.put(UUID.fromString(entry.getString("id")), Math.max(0L, entry.getLong("balance")));
            } catch (IllegalArgumentException ignored) {
                // cuenta con UUID corrupto: se omite
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Long> e : balances.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", e.getKey().toString());
            entry.putLong("balance", e.getValue());
            list.add(entry);
        }
        tag.put("accounts", list);
        return tag;
    }

    public long balance(UUID id) {
        return balances.getOrDefault(id, 0L);
    }

    /** Suma saldo. Devuelve {@code false} si superaria el tope. */
    public boolean deposit(UUID id, long amount) {
        long next = balance(id) + amount;
        if (amount < 0 || next > MAX_BALANCE) {
            return false;
        }
        balances.put(id, next);
        setDirty();
        return true;
    }

    /** Resta saldo. Devuelve {@code false} (sin tocar nada) si no alcanza. */
    public boolean withdraw(UUID id, long amount) {
        long current = balance(id);
        if (amount < 0 || current < amount) {
            return false;
        }
        balances.put(id, current - amount);
        setDirty();
        return true;
    }

    /** Deja el saldo exactamente en {@code amount} (uso de admin). */
    public void set(UUID id, long amount) {
        balances.put(id, Math.max(0L, Math.min(amount, MAX_BALANCE)));
        setDirty();
    }

    /** Mueve dinero entre cuentas de forma atomica. */
    public boolean transfer(UUID from, UUID to, long amount) {
        if (amount <= 0 || balance(from) < amount || balance(to) + amount > MAX_BALANCE) {
            return false;
        }
        withdraw(from, amount);
        deposit(to, amount);
        return true;
    }
}
