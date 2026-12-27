package com.voranix.lapobla.smartphone;

import net.minecraft.world.item.ItemStack;

/** Carcasas del telefono. El indice (ordinal) es el valor del predicado de modelo "lapobla:case".
 *  Orden: 8 colores lisos, 8 con orejitas y colgante, 8 con brillos. */
public enum PhoneCase {
    CLASICA("clasica", "Clásica negra", 0x1c1c22, 0x3a3a44, 0, "clasica"),
    ROSA("rosa", "Rosa", 0xe86aa0, 0xffa6c9, 0, "rosa"),
    AZUL("azul", "Azul", 0x2b6fd6, 0x7fb0ff, 0, "azul"),
    VERDE("verde", "Verde", 0x2f9e5b, 0x8be0aa, 0, "verde"),
    ROJA("roja", "Roja", 0xc9302c, 0xff8a80, 0, "roja"),
    DORADA("dorada", "Dorada", 0xc9a227, 0xffe27a, 0, "dorada"),
    MORADA("morada", "Morada", 0x7a3fc4, 0xc59bff, 0, "morada"),
    BLANCA("blanca", "Blanca", 0xe8e8ee, 0xffffff, 0, "blanca"),
    CLASICA_OREJAS("clasica_orejas", "Clásica negra con orejitas", 0x1c1c22, 0x3a3a44, 1, "clasica"),
    ROSA_OREJAS("rosa_orejas", "Rosa con orejitas", 0xe86aa0, 0xffa6c9, 1, "rosa"),
    AZUL_OREJAS("azul_orejas", "Azul con orejitas", 0x2b6fd6, 0x7fb0ff, 1, "azul"),
    VERDE_OREJAS("verde_orejas", "Verde con orejitas", 0x2f9e5b, 0x8be0aa, 1, "verde"),
    ROJA_OREJAS("roja_orejas", "Roja con orejitas", 0xc9302c, 0xff8a80, 1, "roja"),
    DORADA_OREJAS("dorada_orejas", "Dorada con orejitas", 0xc9a227, 0xffe27a, 1, "dorada"),
    MORADA_OREJAS("morada_orejas", "Morada con orejitas", 0x7a3fc4, 0xc59bff, 1, "morada"),
    BLANCA_OREJAS("blanca_orejas", "Blanca con orejitas", 0xe8e8ee, 0xffffff, 1, "blanca"),
    CLASICA_BRILLOS("clasica_brillos", "Clásica negra con brillos", 0x1c1c22, 0x3a3a44, 2, "clasica"),
    ROSA_BRILLOS("rosa_brillos", "Rosa con brillos", 0xe86aa0, 0xffa6c9, 2, "rosa"),
    AZUL_BRILLOS("azul_brillos", "Azul con brillos", 0x2b6fd6, 0x7fb0ff, 2, "azul"),
    VERDE_BRILLOS("verde_brillos", "Verde con brillos", 0x2f9e5b, 0x8be0aa, 2, "verde"),
    ROJA_BRILLOS("roja_brillos", "Roja con brillos", 0xc9302c, 0xff8a80, 2, "roja"),
    DORADA_BRILLOS("dorada_brillos", "Dorada con brillos", 0xc9a227, 0xffe27a, 2, "dorada"),
    MORADA_BRILLOS("morada_brillos", "Morada con brillos", 0x7a3fc4, 0xc59bff, 2, "morada"),
    BLANCA_BRILLOS("blanca_brillos", "Blanca con brillos", 0xe8e8ee, 0xffffff, 2, "blanca");

    public static final String TAG = "LaPoblaCase";

    public final String id;
    public final String label;
    public final int body;
    public final int accent;
    /** 0 = lisa, 1 = con orejitas y colgante, 2 = con brillos */
    public final int finish;
    /** color base (clasica, rosa, ...) */
    public final String base;

    PhoneCase(String id, String label, int body, int accent, int finish, String base) {
        this.id = id;
        this.label = label;
        this.body = body;
        this.accent = accent;
        this.finish = finish;
        this.base = base;
    }

    public boolean ears() { return finish == 1; }
    public boolean glitter() { return finish == 2; }

    /** Forma de las orejas segun el color base: gato / oso / conejo. */
    public String earKind() {
        return switch (base) { case "azul", "dorada", "blanca" -> "oso"; case "verde", "morada" -> "conejo"; default -> "gato"; };
    }

    /** Colgante segun el color base. */
    public String charmKind() {
        return switch (base) {
            case "rosa" -> "corazon"; case "azul" -> "estrella"; case "verde", "blanca" -> "pompon";
            case "roja" -> "cereza"; case "dorada" -> "moneda"; case "morada" -> "luna"; default -> "luna";
        };
    }

    public int charmColor() {
        return switch (base) {
            case "rosa" -> 0xFF4678; case "azul" -> 0xFFD746; case "verde" -> 0xFAFAFA; case "roja" -> 0xE11E32;
            case "dorada" -> 0xFFD650; case "morada" -> 0xF5EB96; case "blanca" -> 0xFFAFC8; default -> 0xDCDCE6;
        };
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
