package com.voranix.lapobla;

import com.voranix.lapobla.atm.AtmBlock;
import com.voranix.lapobla.cash.CashPileBlock;
import com.voranix.lapobla.city.CityBlock;
import com.voranix.lapobla.city.CityCatalog;
import com.voranix.lapobla.economy.Money;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, LaPobla.MODID);

    public static final RegistryObject<Block> ATM = BLOCKS.register("atm", AtmBlock::new);

    public static final RegistryObject<Block> VENDING = BLOCKS.register("maquina_expendedora", com.voranix.lapobla.shop.VendingBlock::new);
    public static final RegistryObject<Block> COFFEE_MAKER = BLOCKS.register("cafetera", com.voranix.lapobla.shop.CoffeeMakerBlock::new);
    public static final RegistryObject<Block> REPISA = BLOCKS.register("repisa", () -> new com.voranix.lapobla.shop.ShelfBlock(com.voranix.lapobla.shop.ShelfType.REPISA));
    public static final RegistryObject<Block> CAJON_EXH = BLOCKS.register("cajon_exhibidor", () -> new com.voranix.lapobla.shop.ShelfBlock(com.voranix.lapobla.shop.ShelfType.CAJON));
    public static final RegistryObject<Block> ESTANTE = BLOCKS.register("estante", () -> new com.voranix.lapobla.shop.ShelfBlock(com.voranix.lapobla.shop.ShelfType.ESTANTE));
    public static final RegistryObject<Block> ESTANTE_GRANDE = BLOCKS.register("estante_grande", () -> new com.voranix.lapobla.shop.ShelfBlock(com.voranix.lapobla.shop.ShelfType.GRANDE));
    public static final RegistryObject<Block> CARTEL_PIZARRA = BLOCKS.register("cartel_pizarra", () -> new com.voranix.lapobla.shop.PriceSignBlock(true));
    public static final RegistryObject<Block> BOOTH = BLOCKS.register("cabina_telefonica", com.voranix.lapobla.shop.PhoneBoothBlock::new);
    public static final RegistryObject<Block> DESPACHO_POLICIA = BLOCKS.register("despacho_policia", () -> new com.voranix.lapobla.dispatch.DispatchBlock("policia"));
    public static final RegistryObject<Block> DESPACHO_EMS = BLOCKS.register("despacho_ems", () -> new com.voranix.lapobla.dispatch.DispatchBlock("ems"));
    public static final RegistryObject<Block> DESPACHO_BOMBEROS = BLOCKS.register("despacho_bomberos", () -> new com.voranix.lapobla.dispatch.DispatchBlock("bomberos"));
    public static final RegistryObject<Block> SOS_POST = BLOCKS.register("poste_sos", com.voranix.lapobla.shop.SosPostBlock::new);
    public static final RegistryObject<Block> CARTEL_ETIQUETA = BLOCKS.register("cartel_etiqueta", () -> new com.voranix.lapobla.shop.PriceSignBlock(false));
    public static final RegistryObject<Block> CASH_REGISTER = BLOCKS.register("caja_registradora", com.voranix.lapobla.shop.CashRegisterBlock::new);

    public static final RegistryObject<Block> TATTOO_MACHINE = BLOCKS.register("maquina_tatuar", com.voranix.lapobla.tattoo.TattooMachineBlock::new);

    private static final VoxelShape NOTE_SHAPE = Block.box(2, 0, 5, 14, 1, 11);
    private static final VoxelShape BUNDLE_SHAPE = Block.box(3, 0, 4, 13, 4, 12);

    /** Billete suelto sobre una superficie, por valor ({@code billete_1000}, ...). */
    public static final Map<Long, RegistryObject<Block>> NOTE_BLOCKS = new LinkedHashMap<>();
    /** Fajo de 10 billetes sobre una superficie, por valor del billete ({@code fajo_1000}, ...). */
    public static final Map<Long, RegistryObject<Block>> BUNDLE_BLOCKS = new LinkedHashMap<>();

    /** Bloques de ciudad (calles, veredas, huecos, señales, letreros, mobiliario), por id. */
    public static final Map<String, RegistryObject<Block>> CITY = new LinkedHashMap<>();

    static {
        for (CityCatalog.Entry e : CityCatalog.entries()) {
            CITY.put(e.id(), BLOCKS.register(e.id(), () -> new CityBlock(e)));
        }
        for (long value : Money.NOTE_VALUES) {
            NOTE_BLOCKS.put(value, BLOCKS.register("billete_" + value, () -> new CashPileBlock(NOTE_SHAPE)));
            BUNDLE_BLOCKS.put(value, BLOCKS.register("fajo_" + value, () -> new CashPileBlock(BUNDLE_SHAPE)));
        }
    }

    private ModBlocks() {
    }
}
