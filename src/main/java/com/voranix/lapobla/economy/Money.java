package com.voranix.lapobla.economy;

import java.text.NumberFormat;
import java.util.Locale;

/** Formato de montos para mostrar al jugador: {@code $1.234}. */
public final class Money {
    private static final Locale CL = new Locale("es", "CL");

    /** Billetes de La Pobla (pesos chilenos). */
    public static final long[] NOTE_VALUES = {1_000L, 2_000L, 5_000L, 10_000L, 20_000L};

    private Money() {
    }

    public static String format(long amount) {
        return "$" + NumberFormat.getIntegerInstance(CL).format(amount);
    }

    /** Igual que {@link #format} pero con "pesos", para no confundirlo con dolares. */
    public static String pesos(long amount) {
        return format(amount) + " pesos";
    }
}
