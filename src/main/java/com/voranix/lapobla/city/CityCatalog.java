package com.voranix.lapobla.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.voranix.lapobla.LaPobla;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Catalogo de bloques de ciudad (calles, veredas, huecos, señales, letreros y mobiliario). Se lee de
 * {@code data/lapobla/city/blocks.json}, que genera {@code tools/gen_city.py}: asi texturas, modelos,
 * formas de colision y registro salen todos de la misma fuente y no se pueden desincronizar.
 */
public final class CityCatalog {
    public record Entry(String id, String kind, float hardness, String sound, int light, boolean wall, boolean full,
                        double[][] boxes) {
    }

    private static List<Entry> entries;

    private CityCatalog() {
    }

    public static synchronized List<Entry> entries() {
        if (entries == null) {
            entries = load();
        }
        return entries;
    }

    private static List<Entry> load() {
        List<Entry> out = new ArrayList<>();
        try (InputStream in = CityCatalog.class.getResourceAsStream("/data/lapobla/city/blocks.json")) {
            if (in == null) {
                LaPobla.LOGGER.error("Falta data/lapobla/city/blocks.json: no se registran bloques de ciudad");
                return out;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement el : root.getAsJsonArray("blocks")) {
                JsonObject o = el.getAsJsonObject();
                // Señales y letreros salen de La Pobla: ya existe otro mod con unas mas bonitas. Quedan calles, huecos y mobiliario.
                String k0 = o.get("kind").getAsString();
                if (k0.equals("post") || k0.equals("plaque")) continue;
                JsonArray bx = o.getAsJsonArray("boxes");
                double[][] boxes = new double[bx.size()][6];
                for (int i = 0; i < bx.size(); i++) {
                    JsonArray b = bx.get(i).getAsJsonArray();
                    for (int j = 0; j < 6; j++) {
                        boxes[i][j] = b.get(j).getAsDouble();
                    }
                }
                out.add(new Entry(o.get("id").getAsString(), o.get("kind").getAsString(), o.get("hard").getAsFloat(),
                        o.get("sound").getAsString(), o.get("light").getAsInt(), o.get("wall").getAsBoolean(),
                        o.get("full").getAsBoolean(), boxes));
            }
        } catch (Exception e) {
            LaPobla.LOGGER.error("No se pudo leer el catalogo de ciudad", e);
        }
        return out;
    }
}
