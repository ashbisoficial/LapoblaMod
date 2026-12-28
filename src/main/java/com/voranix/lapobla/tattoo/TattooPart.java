package com.voranix.lapobla.tattoo;

/** Zonas del cuerpo donde se puede tatuar. */
public enum TattooPart {
    ARM_R("brazo_der", "limb", 40, 16), ARM_L("brazo_izq", "limb", 32, 48),
    LEG_R("pierna_der", "limb", 0, 16), LEG_L("pierna_izq", "limb", 16, 48),
    CHEST("pecho", "torso", 20, 20), BACK("espalda", "torso", 32, 20),
    CHEEK_R("mejilla_der", "head", 8, 8), CHEEK_L("mejilla_izq", "head", 8, 8);

    public final String id;
    public final String zone;
    /** Origen (u,v) de su region en la textura de piel de 64x64. */
    public final int u, v;

    TattooPart(String id, String zone, int u, int v) {
        this.id = id;
        this.zone = zone;
        this.u = u;
        this.v = v;
    }

    public static TattooPart byId(String id) {
        for (TattooPart p : values()) if (p.id.equals(id)) return p;
        return null;
    }

    /** Zona y parte original con que fue dibujado cada diseño. */
    public static String zoneOf(String design) {
        return switch (design) {
            case "calavera", "pobla", "alas" -> "torso";
            case "lagrima" -> "head";
            default -> "limb";
        };
    }

    public static TattooPart nativeOf(String design) {
        return switch (design) {
            case "dragon", "tribal" -> ARM_R;
            case "rosa", "ancla" -> ARM_L;
            case "serpiente" -> LEG_R;
            case "calavera", "pobla" -> CHEST;
            case "alas" -> BACK;
            default -> CHEEK_R;
        };
    }

    public static boolean allowed(String design, TattooPart p) {
        return p.zone.equals(zoneOf(design));
    }

    /** Entrada guardada: "diseno@parte". Sin parte (datos viejos) = la parte original. */
    public static String entry(String design, TattooPart p) {
        return design + "@" + p.id;
    }

    public static String designOf(String entry) {
        int i = entry.indexOf('@');
        return i < 0 ? entry : entry.substring(0, i);
    }

    public static TattooPart partOf(String entry) {
        int i = entry.indexOf('@');
        TattooPart p = i < 0 ? null : byId(entry.substring(i + 1));
        return p != null ? p : nativeOf(designOf(entry));
    }
}
