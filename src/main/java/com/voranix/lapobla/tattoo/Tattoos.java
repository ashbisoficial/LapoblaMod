package com.voranix.lapobla.tattoo;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Catalogo de tatuajes (data/lapobla/tattoos.json, generado por tools/gen_tattoo.py). */
public final class Tattoos {
    public record Design(String id, long price) {
    }

    public static final List<Design> ALL = new ArrayList<>();
    public static final int MAX_PER_PLAYER = 6;
    /** Quitar un tatuaje con laser. */
    public static final long REMOVE_COST = 20_000L;

    static {
        try (Reader r = new InputStreamReader(Tattoos.class.getResourceAsStream("/data/lapobla/tattoos.json"), StandardCharsets.UTF_8)) {
            JsonArray arr = new Gson().fromJson(r, JsonArray.class);
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                ALL.add(new Design(o.get("id").getAsString(), o.get("price").getAsLong()));
            }
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer tattoos.json", e);
        }
    }

    private Tattoos() {
    }

    public static Design find(String id) {
        for (Design d : ALL) if (d.id().equals(id)) return d;
        return null;
    }
}
