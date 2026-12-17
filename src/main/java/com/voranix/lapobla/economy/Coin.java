package com.voranix.lapobla.economy;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Las 6 monedas de voranixmod, de menor a mayor valor. Cada una vale 10 de la anterior.
 * <p>
 * Se buscan por ID de item ({@code voranixmod:coin_estano}, ...) en vez de compilar contra el
 * codigo de voranixmod: asi voranixmod puede cambiar por dentro sin romper La Pobla, mientras los
 * IDs de las monedas no cambien.
 * <p>
 * Unidad de cuenta: 1 = valor de una moneda de estano. En pantalla se muestra como "$".
 */
public enum Coin {
    ESTANO("coin_estano", 1L),
    SILVER("coin_silver", 10L),
    GOLD("coin_gold", 100L),
    MITHRIL("coin_mithril", 1_000L),
    ORICALCO("coin_oricalco", 10_000L),
    AJNA("coin_ajna", 100_000L);

    public static final String NAMESPACE = "voranixmod";

    /** De mayor a menor valor (para dar vuelto y entregar dinero con las monedas mas grandes). */
    public static final Coin[] DESCENDING = {AJNA, ORICALCO, MITHRIL, GOLD, SILVER, ESTANO};

    private final String path;
    private final long units;

    Coin(String path, long units) {
        this.path = path;
        this.units = units;
    }

    public long units() {
        return units;
    }

    public ResourceLocation id() {
        return new ResourceLocation(NAMESPACE, path);
    }

    /** El item real, o {@code null} si voranixmod no esta cargado. */
    public Item item() {
        Item item = ForgeRegistries.ITEMS.getValue(id());
        return item == null || item == Items.AIR ? null : item;
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.getNamespace().equals(NAMESPACE) && key.getPath().equals(path);
    }
}
