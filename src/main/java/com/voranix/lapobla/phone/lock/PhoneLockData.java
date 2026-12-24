package com.voranix.lapobla.phone.lock;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

/** Claves de telefono de cada jugador (solo el hash) y bloqueo temporal tras varios intentos fallidos. */
public class PhoneLockData extends SavedData {
    private static final String NAME = "lapobla_phone_lock";
    private static final int MAX_TRIES = 3;
    private static final long LOCKOUT_MS = 5 * 60_000L;

    private final CompoundTag keys = new CompoundTag();
    private final Map<UUID, Integer> failures = new HashMap<>();
    private final Map<UUID, Long> lockedUntil = new HashMap<>();

    public enum Check {OK, WRONG, NO_KEY, LOCKED}

    public static PhoneLockData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PhoneLockData::load, PhoneLockData::new, NAME);
    }

    private static PhoneLockData load(CompoundTag tag) {
        PhoneLockData data = new PhoneLockData();
        data.keys.merge(tag.getCompound("keys"));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("keys", keys.copy());
        return tag;
    }

    public void set(UUID owner, String key) {
        keys.putString(owner.toString(), hash(owner, key));
        failures.remove(owner);
        lockedUntil.remove(owner);
        setDirty();
    }

    public Check check(UUID owner, String key) {
        if (System.currentTimeMillis() < lockedUntil.getOrDefault(owner, 0L)) {
            return Check.LOCKED;
        }
        String stored = keys.getString(owner.toString());
        if (stored.isEmpty()) {
            return Check.NO_KEY;
        }
        if (stored.equals(hash(owner, key))) {
            failures.remove(owner);
            return Check.OK;
        }
        if (failures.merge(owner, 1, Integer::sum) >= MAX_TRIES) {
            failures.remove(owner);
            lockedUntil.put(owner, System.currentTimeMillis() + LOCKOUT_MS);
            return Check.LOCKED;
        }
        return Check.WRONG;
    }

    private static String hash(UUID owner, String key) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest((owner + ":" + key).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
