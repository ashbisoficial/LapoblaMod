package com.voranix.lapobla.smartphone;

import net.minecraft.world.item.ItemStack;

/** Carcasas del telefono de La Pobla. El indice es el valor del predicado de modelo "lapobla:case". */
public enum PhoneCase {
    CLASICA("clasica", "Clásica negra", 0x1c1c22, 0x3a3a44),
    ROSA("rosa", "Rosa", 0xe86aa0, 0xffa6c9),
    AZUL("azul", "Azul", 0x2b6fd6, 0x7fb0ff),
    VERDE("verde", "Verde", 0x2f9e5b, 0x8be0aa),
    ROJA("roja", "Roja", 0xc9302c, 0xff8a80),
    DORADA("dorada", "Dorada", 0xc9a227, 0xffe27a),
    MORADA("morada", "Morada", 0x7a3fc4, 0xc59bff),
    BLANCA("blanca", "Blanca", 0xe8e8ee, 0xffffff);

    public static final String TAG = "LaPoblaCase";

    public final String id;
    public final String label;
    public final int body;
    public final int accent;

    PhoneCase(String id, String label, int body, int accent) {
        this.id = id;
        this.label = label;
        this.body = body;
        this.accent = accent;
    }

    public static PhoneCase of(String id) {
        for (PhoneCase c : values()) if (c.id.equals(id)) return c;
        return CLASICA;
    }

    public static PhoneCase of(ItemStack stack) {
        return stack.hasTag() ? of(stack.getTag().getString(TAG)) : CLASICA;
    }

    public static void apply(ItemStack stack, PhoneCase c) {
        stack.getOrCreateTag().putString(TAG, c.id);
    }
}
