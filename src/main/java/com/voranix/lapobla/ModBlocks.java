package com.voranix.lapobla;

import com.voranix.lapobla.atm.AtmBlock;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, LaPobla.MODID);

    public static final RegistryObject<Block> ATM = BLOCKS.register("atm", AtmBlock::new);

    private ModBlocks() {
    }
}
