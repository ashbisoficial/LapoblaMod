package com.voranix.lapobla.economy;

import java.text.NumberFormat;
import java.util.Locale;

/** Formato de montos para mostrar al jugador: {@code $1.234}. */
public final class Money {
    private static final Locale CL = new Locale("es", "CL");

    private Money() {
    }

    public static String format(long amount) {
        return "$" + NumberFormat.getIntegerInstance(CL).format(amount);
    }
}
