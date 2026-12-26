package com.voranix.lapobla.smartphone.client;

import net.minecraftforge.fml.loading.FMLPaths;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.Properties;

/** Preferencias del telefono (fondo, estilo de menu, bloqueo, PIN). Se guardan en config/lapobla_telefono.properties. */
public final class PhonePrefs {
    public static int wall = 0;
    public static int menu = 0;
    public static boolean lock = false;
    public static String pin = "";
    private static boolean loaded;

    private PhonePrefs() {
    }

    private static File file() {
        return FMLPaths.CONFIGDIR.get().resolve("lapobla_telefono.properties").toFile();
    }

    public static void load() {
        if (loaded) return;
        loaded = true;
        try (FileReader r = new FileReader(file())) {
            Properties p = new Properties();
            p.load(r);
            wall = Integer.parseInt(p.getProperty("wall", "0"));
            menu = Integer.parseInt(p.getProperty("menu", "0"));
            lock = Boolean.parseBoolean(p.getProperty("lock", "false"));
            pin = p.getProperty("pin", "");
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try (FileWriter w = new FileWriter(file())) {
            Properties p = new Properties();
            p.setProperty("wall", String.valueOf(wall));
            p.setProperty("menu", String.valueOf(menu));
            p.setProperty("lock", String.valueOf(lock));
            p.setProperty("pin", pin);
            p.store(w, "Telefono La Pobla");
        } catch (Exception ignored) {
        }
    }
}
