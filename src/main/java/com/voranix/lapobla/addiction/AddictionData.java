package com.voranix.lapobla.addiction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Datos de adiccion guardados con el mundo (data/lapobla_addiction.dat):
 * <ul>
 *   <li>que items cuentan como "sustancia" y su potencia (los define el staff con comandos), y</li>
 *   <li>por jugador: nivel de dependencia (0-100), tick de la ultima dosis y dosis recientes.</li>
 * </ul>
 * El sistema no depende de ningun mod de drogas en particular: sirve con cualquier item.
 */
public class AddictionData extends SavedData {
    private static final String NAME = "lapobla_addiction";

    public static final class Player {
        public double level;
        public long lastDose = Long.MIN_VALUE / 2;
        public int recentDoses;
        public boolean inWithdrawal;
        public long calmUntil = Long.MIN_VALUE / 2;
    }

    private final Map<String, Integer> substances = new HashMap<>();
    private final Map<UUID, Player> players = new HashMap<>();

    public static AddictionData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(AddictionData::load, AddictionData::new, NAME);
    }

    public static AddictionData load(CompoundTag tag) {
        AddictionData data = new AddictionData();
        ListTag subs = tag.getList("substances", Tag.TAG_COMPOUND);
        for (int i = 0; i < subs.size(); i++) {
            CompoundTag e = subs.getCompound(i);
            data.substances.put(e.getString("item"), e.getInt("potency"));
        }
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            try {
                Player p = new Player();
                p.level = Math.max(0, Math.min(100, e.getDouble("level")));
                p.lastDose = e.getLong("lastDose");
                p.recentDoses = e.getInt("recentDoses");
                p.inWithdrawal = e.getBoolean("withdrawal");
                p.calmUntil = e.contains("calmUntil") ? e.getLong("calmUntil") : p.calmUntil;
                data.players.put(UUID.fromString(e.getString("id")), p);
            } catch (IllegalArgumentException ignored) {
                // UUID corrupto: se omite
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag subs = new ListTag();
        substances.forEach((item, potency) -> {
            CompoundTag e = new CompoundTag();
            e.putString("item", item);
            e.putInt("potency", potency);
            subs.add(e);
        });
        tag.put("substances", subs);
        ListTag list = new ListTag();
        players.forEach((id, p) -> {
            if (p.level <= 0 && p.recentDoses == 0) {
                return;
            }
            CompoundTag e = new CompoundTag();
            e.putString("id", id.toString());
            e.putDouble("level", p.level);
            e.putLong("lastDose", p.lastDose);
            e.putInt("recentDoses", p.recentDoses);
            e.putBoolean("withdrawal", p.inWithdrawal);
            e.putLong("calmUntil", p.calmUntil);
            list.add(e);
        });
        tag.put("players", list);
        return tag;
    }

    // ------------------------------------------------------------------ sustancias

    /** Potencia de un item (0 si no es sustancia). */
    public int potency(String itemId) {
        return substances.getOrDefault(itemId, 0);
    }

    public void setSubstance(String itemId, int potency) {
        substances.put(itemId, potency);
        setDirty();
    }

    public boolean removeSubstance(String itemId) {
        boolean removed = substances.remove(itemId) != null;
        if (removed) {
            setDirty();
        }
        return removed;
    }

    public Map<String, Integer> substances() {
        return Map.copyOf(substances);
    }

    // -------------------------------------------------------------------- jugadores

    public Player player(UUID id) {
        return players.computeIfAbsent(id, k -> new Player());
    }

    public Player peek(UUID id) {
        return players.get(id);
    }
}
