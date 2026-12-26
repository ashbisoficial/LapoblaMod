package com.voranix.lapobla.smartphone;

import net.minecraft.world.item.ItemStack;

/** Modelos de telefono (distinta forma en la mano). El indice es el valor del predicado "lapobla:model". */
public enum PhoneModel {
    LITE("lite", "Voranix Lite", 0),
    AIR("air", "Motoro Edge", 60_000),
    MINI("mini", "Pomelo Mini", 90_000),
    PRO("pro", "Pomelo Pro", 150_000),
    MAX("max", "Pomelo Max", 220_000),
    DUO("duo", "Pomelo Duo (2 pantallas)", 320_000),
    FOLD("fold", "Galax Fold (plegable)", 380_000),
    FLIP("flip", "Galax Flip (tapa)", 260_000);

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
