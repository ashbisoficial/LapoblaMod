package com.voranix.lapobla.shop;

import com.voranix.lapobla.smartphone.PhoneData;
import com.voranix.lapobla.tattoo.Tattoos;
import net.minecraft.server.MinecraftServer;

import java.util.LinkedHashMap;
import java.util.Map;

/** Precios de maquinas y tatuajes, editables desde la app Admin del telefono (se guardan en PhoneData.prices). */
public final class ShopPrices {
    /** clave -> {etiqueta, precio por defecto}. */
    public static final Map<String, Object[]> ALL = new LinkedHashMap<>();

    static {
        for (VendingBlock.Product p : VendingBlock.PRODUCTS) ALL.put("vend_" + p.id().replace(':', '_'), new Object[]{"vend:" + p.id(), p.price()});
        for (Tattoos.Design d : Tattoos.ALL) ALL.put("tattoo_" + d.id(), new Object[]{"tattoo:" + d.id(), d.price()});
        for (Tattoos.Design d : Tattoos.ALL) ALL.put("stencil_" + d.id(), new Object[]{"plantilla:" + d.id(), Math.max(1000L, d.price() / 5)});
        String[] cn = {"Café", "Café con leche", "Capuchino", "Té de menta", "Chocolate caliente"};
        for (int i = 0; i < cn.length; i++) ALL.put("cafe_" + i, new Object[]{"Cafetera: " + cn[i], 0L});
        ALL.put("cabina_llamada", new Object[]{"Cabina telefónica (5 min)", 300L});
        ALL.put("tattoo_remove", new Object[]{"Quitar tatuaje (láser)", Tattoos.REMOVE_COST});
    }

    public static final java.util.Set<net.minecraft.world.level.block.entity.BlockEntity> SHELVES = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private ShopPrices() {
    }

    public static boolean has(String key) {
        return ALL.containsKey(key);
    }

    public static long defaultOf(String key) {
        Object[] o = ALL.get(key);
        return o == null ? 0L : (Long) o[1];
    }

    public static long price(MinecraftServer server, String key) {
        return PhoneData.get(server).price(key);
    }

    public static String vendKey(String productId) {
        return "vend_" + productId.replace(':', '_');
    }
}
