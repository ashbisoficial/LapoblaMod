package com.voranix.lapobla.smartphone;

import net.minecraft.world.item.ItemStack;

/** Modelos de telefono (distinta forma en la mano). El indice es el valor del predicado "lapobla:model". */
public enum PhoneModel {
    LITE("lite", "Voranix Lite", 0),
    AIR("air", "Voranix Air", 60_000),
    MINI("mini", "Voranix Mini", 90_000),
    PRO("pro", "Voranix Pro", 150_000),
    MAX("max", "Voranix Max", 220_000),
    DUO("duo", "Voranix Duo (plegable)", 320_000);

    public static final String TAG = "LaPoblaModel";

    public final String id;
    public final String label;
    public final long defaultPrice;

    PhoneModel(String id, String label, long defaultPrice) {
        this.id = id;
        this.label = label;
        this.defaultPrice = defaultPrice;
    }

    public String priceKey() {
        return "model_" + id;
    }

    public static PhoneModel of(String id) {
        for (PhoneModel m : values()) if (m.id.equals(id)) return m;
        return LITE;
    }

    public static PhoneModel of(ItemStack stack) {
        return stack.hasTag() ? of(stack.getTag().getString(TAG)) : LITE;
    }

    public static void apply(ItemStack stack, PhoneModel m) {
        stack.getOrCreateTag().putString(TAG, m.id);
    }
}
