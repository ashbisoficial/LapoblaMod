package com.voranix.lapobla.tattoo.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Tatuajes de los jugadores conocidos por este cliente. */
public final class ClientTattoos {
    private static final Map<UUID, List<String>> MAP = new HashMap<>();

    private ClientTattoos() {
    }

    public static void set(UUID id, List<String> list) {
        if (list.isEmpty()) MAP.remove(id);
        else MAP.put(id, list);
    }

    public static List<String> get(UUID id) {
        return MAP.getOrDefault(id, List.of());
    }
}
