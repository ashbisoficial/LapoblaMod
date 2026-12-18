package com.voranix.lapobla;

import com.voranix.lapobla.wallet.WalletItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LaPobla.MODID);

    public static final RegistryObject<Item> ATM = ITEMS.register("atm",
            () -> new BlockItem(ModBlocks.ATM.get(), new Item.Properties()));
    public static final RegistryObject<Item> WALLET = ITEMS.register("billetera",
            () -> new WalletItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }
}
