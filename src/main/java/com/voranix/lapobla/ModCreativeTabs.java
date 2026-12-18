package com.voranix.lapobla;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LaPobla.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("lapobla", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.lapobla"))
            .icon(() -> new ItemStack(ModItems.ATM.get()))
            .displayItems((parameters, output) -> {
                output.accept(ModItems.ATM.get());
                output.accept(ModItems.WALLET.get());
            })
            .build());

    private ModCreativeTabs() {
    }
}
