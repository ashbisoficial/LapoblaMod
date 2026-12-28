package com.voranix.lapobla.shop;

import com.voranix.lapobla.ModBlocks;
import com.voranix.lapobla.LaPobla;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ShopRegistry {
    public static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, LaPobla.MODID);
    public static final RegistryObject<BlockEntityType<CashRegisterBE>> REGISTER_BE = BES.register("caja_registradora",
            () -> BlockEntityType.Builder.of(CashRegisterBE::new, ModBlocks.CASH_REGISTER.get()).build(null));

    public static final RegistryObject<BlockEntityType<ShelfBE>> SHELF_BE = BES.register("estante",
            () -> BlockEntityType.Builder.of(ShelfBE::new, ModBlocks.REPISA.get(), ModBlocks.CAJON_EXH.get(), ModBlocks.ESTANTE.get(), ModBlocks.ESTANTE_GRANDE.get()).build(null));
    public static final RegistryObject<BlockEntityType<SignBE>> SIGN_BE = BES.register("cartel",
            () -> BlockEntityType.Builder.of(SignBE::new, ModBlocks.CARTEL_PIZARRA.get(), ModBlocks.CARTEL_ETIQUETA.get()).build(null));

    private ShopRegistry() {
    }
}
