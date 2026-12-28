package com.voranix.lapobla.tattoo;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Tatuajes de cada jugador (persistentes). */
public class TattooData extends SavedData {
    private static final String NAME = "lapobla_tattoos";
    private final Map<UUID, List<String>> map = new HashMap<>();

    public static TattooData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TattooData::load, TattooData::new, NAME);
    }

    public static TattooData load(CompoundTag tag) {
        TattooData d = new TattooData();
        CompoundTag players = tag.getCompound("players");
        for (String k : players.getAllKeys()) {
            try {
                List<String> l = new ArrayList<>();
                ListTag lt = players.getList(k, Tag.TAG_STRING);
                for (int i = 0; i < lt.size(); i++) l.add(lt.getString(i));
                d.map.put(UUID.fromString(k), l);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag players = new CompoundTag();
        for (Map.Entry<UUID, List<String>> e : map.entrySet()) {
            ListTag lt = new ListTag();
            for (String s : e.getValue()) lt.add(StringTag.valueOf(s));
            players.put(e.getKey().toString(), lt);
        }
        tag.put("players", players);
        return tag;
    }

    public List<String> of(UUID id) {
        return map.getOrDefault(id, List.of());
    }

    public Map<UUID, List<String>> all() {
        return map;
    }

    public boolean add(UUID id, String design) {
        List<String> l = map.computeIfAbsent(id, k -> new ArrayList<>());
        if (l.contains(design) || l.size() >= Tattoos.MAX_PER_PLAYER) return false;
        l.add(design);
        setDirty();
        return true;
    }

    public boolean remove(UUID id, String design) {
        List<String> l = map.get(id);
        boolean ok = l != null && l.remove(design);
        if (ok) setDirty();
        return ok;
    }

    public void clear(UUID id) {
        if (map.remove(id) != null) setDirty();
    }
}
