package com.voranix.lapobla;

import com.voranix.lapobla.cash.CashBlockItem;
import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.wallet.WalletItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LaPobla.MODID);

    public static final RegistryObject<Item> ATM = ITEMS.register("atm",
            () -> new BlockItem(ModBlocks.ATM.get(), new Item.Properties()));
    public static final RegistryObject<Item> VENDING = ITEMS.register("maquina_expendedora",
            () -> new BlockItem(ModBlocks.VENDING.get(), new Item.Properties()));
    public static final RegistryObject<Item> COFFEE_MAKER = ITEMS.register("cafetera",
            () -> new BlockItem(ModBlocks.COFFEE_MAKER.get(), new Item.Properties()));
    public static final RegistryObject<Item> REPISA = ITEMS.register("repisa", () -> new BlockItem(ModBlocks.REPISA.get(), new Item.Properties()));
    public static final RegistryObject<Item> CAJON_EXH = ITEMS.register("cajon_exhibidor", () -> new BlockItem(ModBlocks.CAJON_EXH.get(), new Item.Properties()));
    public static final RegistryObject<Item> ESTANTE = ITEMS.register("estante", () -> new BlockItem(ModBlocks.ESTANTE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ESTANTE_GRANDE = ITEMS.register("estante_grande", () -> new BlockItem(ModBlocks.ESTANTE_GRANDE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CARTEL_PIZARRA = ITEMS.register("cartel_pizarra", () -> new BlockItem(ModBlocks.CARTEL_PIZARRA.get(), new Item.Properties()));
    public static final RegistryObject<Item> BOOTH = ITEMS.register("cabina_telefonica", () -> new BlockItem(ModBlocks.BOOTH.get(), new Item.Properties()));
    public static final RegistryObject<Item> DESPACHO_POLICIA = ITEMS.register("despacho_policia", () -> new BlockItem(ModBlocks.DESPACHO_POLICIA.get(), new Item.Properties()));
    public static final RegistryObject<Item> DESPACHO_EMS = ITEMS.register("despacho_ems", () -> new BlockItem(ModBlocks.DESPACHO_EMS.get(), new Item.Properties()));
    public static final RegistryObject<Item> DESPACHO_BOMBEROS = ITEMS.register("despacho_bomberos", () -> new BlockItem(ModBlocks.DESPACHO_BOMBEROS.get(), new Item.Properties()));
    public static final RegistryObject<Item> RADIO = ITEMS.register("radio", com.voranix.lapobla.dispatch.RadioItem::new);
    public static final RegistryObject<Item> SOS_POST = ITEMS.register("poste_sos", () -> new BlockItem(ModBlocks.SOS_POST.get(), new Item.Properties()));
    public static final RegistryObject<Item> CARTEL_ETIQUETA = ITEMS.register("cartel_etiqueta", () -> new BlockItem(ModBlocks.CARTEL_ETIQUETA.get(), new Item.Properties()));
    public static final RegistryObject<Item> CASH_REGISTER = ITEMS.register("caja_registradora",
            () -> new BlockItem(ModBlocks.CASH_REGISTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> PILL_CALM = ITEMS.register("pastilla_calmante", () -> new com.voranix.lapobla.addiction.PillItem(com.voranix.lapobla.addiction.PillItem.Kind.CALM));
    public static final RegistryObject<Item> PILL_RECOVERY = ITEMS.register("pastilla_recuperacion", () -> new com.voranix.lapobla.addiction.PillItem(com.voranix.lapobla.addiction.PillItem.Kind.RECOVERY));
    public static final RegistryObject<Item> PILL_SUBSTITUTE = ITEMS.register("pastilla_sustituto", () -> new com.voranix.lapobla.addiction.PillItem(com.voranix.lapobla.addiction.PillItem.Kind.SUBSTITUTE));
    public static final RegistryObject<Item> DRUG_TEST = ITEMS.register("test_drogas", com.voranix.lapobla.addiction.DrugTestItem::new);
    public static final RegistryObject<Item> COFFEE_BEANS = ITEMS.register("grano_cafe", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BOLETA = ITEMS.register("boleta",
            () -> new com.voranix.lapobla.shop.BoletaItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> TATTOO_MACHINE = ITEMS.register("maquina_tatuar",
            () -> new BlockItem(ModBlocks.TATTOO_MACHINE.get(), new Item.Properties()));
    public static final Map<String, RegistryObject<Item>> STENCILS = new LinkedHashMap<>();
    static {
        for (com.voranix.lapobla.tattoo.Tattoos.Design d : com.voranix.lapobla.tattoo.Tattoos.ALL) {
            STENCILS.put(d.id(), ITEMS.register("plantilla_" + d.id(), () -> new Item(new Item.Properties().stacksTo(16))));
        }
    }
    public static final RegistryObject<Item> WALLET = ITEMS.register("billetera",
            () -> new WalletItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> CARD = ITEMS.register("tarjeta",
            () -> new com.voranix.lapobla.atm.CardItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CASE = ITEMS.register("carcasa",
            () -> new com.voranix.lapobla.smartphone.CaseItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> PHONE = ITEMS.register("telefono",
            () -> new com.voranix.lapobla.smartphone.PhoneItem(new Item.Properties().stacksTo(1)));

    /** Billetes de 1.000, 2.000, 5.000, 10.000 y 20.000 pesos, por valor. */
    public static final Map<Long, RegistryObject<Item>> NOTES = new LinkedHashMap<>();
    /** Fajos de 10 billetes, por valor del billete. */
    public static final Map<Long, RegistryObject<Item>> BUNDLES = new LinkedHashMap<>();

    /** Items de los bloques de ciudad, por id. */
    public static final Map<String, RegistryObject<Item>> CITY = new LinkedHashMap<>();

    static {
        for (String id : ModBlocks.CITY.keySet()) {
            CITY.put(id, ITEMS.register(id, () -> new BlockItem(ModBlocks.CITY.get(id).get(), new Item.Properties())));
        }
        for (long value : Money.NOTE_VALUES) {
            NOTES.put(value, ITEMS.register("billete_" + value,
                    () -> new CashBlockItem(ModBlocks.NOTE_BLOCKS.get(value).get(), new Item.Properties().stacksTo(64), value)));
            BUNDLES.put(value, ITEMS.register("fajo_" + value,
                    () -> new CashBlockItem(ModBlocks.BUNDLE_BLOCKS.get(value).get(), new Item.Properties().stacksTo(16), value * 10)));
        }
    }

    private ModItems() {
    }
}
