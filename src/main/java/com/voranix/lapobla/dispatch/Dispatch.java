package com.voranix.lapobla.dispatch;

import com.voranix.lapobla.smartphone.PhoneData;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Logica comun de los computadores de despacho. */
public final class Dispatch {
    /** alerta (por su hora) -> nombre de quien la esta atendiendo. */
    public static final Map<Long, String> ATTENDED = new HashMap<>();

    private Dispatch() {
    }

    public static boolean allowed(ServerPlayer p, String kind) {
        return p.getTags().contains(kind) || p.hasPermissions(2);
    }

    public static String label(String kind) {
        return switch (kind) { case "ems" -> "Salud"; case "bomberos" -> "Bomberos"; default -> "Policía"; };
    }

    public static List<PhoneData.Alert> alertsOf(ServerPlayer p, String kind) {
        List<PhoneData.Alert> out = new ArrayList<>();
        List<PhoneData.Alert> all = PhoneData.get(p.server).alerts;
        for (int i = all.size() - 1; i >= 0 && out.size() < 12; i--) if (all.get(i).kind().equals(kind)) out.add(all.get(i));
        return out;
    }
}
