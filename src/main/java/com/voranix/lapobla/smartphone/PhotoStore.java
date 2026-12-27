package com.voranix.lapobla.smartphone;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Fotos compartidas del telefono (publicaciones y chats), guardadas como archivos pequenos en el mundo. */
public final class PhotoStore {
    public static final int MAX_BYTES = 36_000;
    public static final int MAX_FRAME = 16_000;

    private PhotoStore() {
    }

    public static boolean valid(byte[] b, int max) {
        if (b == null || b.length < 100 || b.length > max) return false;
        boolean jpg = (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8;
        boolean png = (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
        return jpg || png;
    }

    private static Path dir(MinecraftServer s) {
        return s.getWorldPath(LevelResource.ROOT).resolve("lapobla_photos");
    }

    private static boolean okId(String id) {
        return id != null && id.matches("[0-9a-f]{32}");
    }

    /** Guarda la foto y devuelve su id (o "" si no es valida). */
    public static String put(MinecraftServer s, byte[] b) {
        if (!valid(b, MAX_BYTES)) return "";
        String id = UUID.randomUUID().toString().replace("-", "");
        try {
            Files.createDirectories(dir(s));
            Files.write(dir(s).resolve(id + ".img"), b);
            return id;
        } catch (IOException e) {
            return "";
        }
    }

    public static byte[] get(MinecraftServer s, String id) {
        if (!okId(id)) return null;
        try {
            Path p = dir(s).resolve(id + ".img");
            return Files.exists(p) ? Files.readAllBytes(p) : null;
        } catch (IOException e) {
            return null;
        }
    }
}
