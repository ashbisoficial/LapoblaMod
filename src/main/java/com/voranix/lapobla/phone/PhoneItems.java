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

    /** El namespace real puede no ser "newphone": vale cualquier mod con phone/mikas en el id, o items con "phone" en el nombre. */
    public static boolean isPhoneId(ResourceLocation id) {
        String ns = id.getNamespace();
        if ("minecraft".equals(ns) || "lapobla".equals(ns)) {
            return false;
        }
        return MOD.equals(ns) || ns.contains("phone") || ns.contains("mikas") || id.getPath().contains("phone");
    }

    /** Todos los items registrados por newphone, ordenados por id. */
    public static List<Item> allOfMod() {
        List<Item> out = new ArrayList<>();
        for (ResourceLocation id : ForgeRegistries.ITEMS.getKeys()) {
            if (isPhoneId(id)) {
                out.add(ForgeRegistries.ITEMS.getValue(id));
            }
        }
        out.sort(java.util.Comparator.comparing(i -> String.valueOf(ForgeRegistries.ITEMS.getKey(i))));
        return out;
    }

    private static boolean has(Item i, String part) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(i);
        return id != null && id.getPath().contains(part);
    }

    /** Items del telefono: ids conocidos y, si no, los de newphone que digan phone/case; si no, todos los de newphone. */
    public static List<Item> phones() {
        Item known = find(PHONE);
        if (known != null) {
            return List.of(known);
        }
        for (Item i : allOfMod()) {
            if (has(i, "mikasrevs")) {
                return List.of(i);
            }
        }
        List<Item> out = new ArrayList<>();
        for (Item i : allOfMod()) {
            if (has(i, "phone") && !has(i, "case")) {
                out.add(i);
            }
        }
        return out;
    }

    public static List<Item> cases() {
        List<Item> out = new ArrayList<>();
        for (Item i : allOfMod()) {
            if (has(i, "case")) {
                out.add(i);
            }
        }
        return out;
    }

    /** El telefono y sus carcasas (o todo lo de newphone si los nombres no coinciden). */
    public static List<Item> all() {
        List<Item> out = new ArrayList<>(phones());
        for (Item i : cases()) {
            if (!out.contains(i)) {
                out.add(i);
            }
        }
        return out.isEmpty() ? allOfMod() : out;
    }
}
