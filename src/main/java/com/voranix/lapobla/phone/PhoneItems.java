package com.voranix.lapobla.phone;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Items del telefono MRPhone 2 (mod {@code newphone}), buscados por id para no depender de su codigo.
 * Si MRPhone no esta instalado, o un id no existe, simplemente no aparecen.
 */
public final class PhoneItems {
    public static final String MOD = "newphone";
    public static final String PHONE = "mikasrevs_phone_2";
    public static final List<String> CASE_STYLES =
            List.of("bunny_block", "bunny_blush", "carbon_guard", "forest_leather", "midnight_cyber");

    private PhoneItems() {
    }

    public static Item find(String path) {
        ResourceLocation id = new ResourceLocation(MOD, path);
        return ForgeRegistries.ITEMS.containsKey(id) ? ForgeRegistries.ITEMS.getValue(id) : null;
    }

    /** El telefono y sus carcasas, solo los que existan. */
    public static List<Item> all() {
        List<Item> out = new ArrayList<>();
        Item phone = find(PHONE);
        if (phone != null) {
            out.add(phone);
        }
        for (String style : CASE_STYLES) {
            Item c = find(style + "_phone_case");
            if (c != null) {
                out.add(c);
            }
        }
        return out;
    }
}
