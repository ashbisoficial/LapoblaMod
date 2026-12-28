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

    /** Zonas del cuerpo ya tatuadas (una sola por zona). */
    public boolean partTaken(UUID id, TattooPart part) {
        for (String e : of(id)) if (TattooPart.partOf(e) == part) return true;
        return false;
    }

    public boolean add(UUID id, String design, TattooPart part) {
        List<String> l = map.computeIfAbsent(id, k -> new ArrayList<>());
        if (l.size() >= Tattoos.MAX_PER_PLAYER || partTaken(id, part)) return false;
        l.add(TattooPart.entry(design, part));
        setDirty();
        return true;
    }

    /** Quita por nombre de diseño ("dragon") o entrada completa ("dragon@brazo_der"). */
    public boolean remove(UUID id, String key) {
        List<String> l = map.get(id);
        if (l == null) return false;
        for (int i = 0; i < l.size(); i++) {
            String e = l.get(i);
            if (e.equals(key) || TattooPart.designOf(e).equals(key) || TattooPart.partOf(e).id.equals(key)) {
                l.remove(i);
                setDirty();
                return true;
            }
        }
        return false;
    }

    public void clear(UUID id) {
        if (map.remove(id) != null) setDirty();
    }
}
