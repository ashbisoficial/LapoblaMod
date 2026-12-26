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
                for (com.voranix.lapobla.smartphone.PhoneCase c : com.voranix.lapobla.smartphone.PhoneCase.values()) {
                    ItemStack ph = new ItemStack(ModItems.PHONE.get());
                    com.voranix.lapobla.smartphone.PhoneCase.apply(ph, c);
                    output.accept(ph);
                }
                for (com.voranix.lapobla.smartphone.PhoneModel pm : com.voranix.lapobla.smartphone.PhoneModel.values()) {
                    if (pm == com.voranix.lapobla.smartphone.PhoneModel.LITE) continue;
                    ItemStack ph = new ItemStack(ModItems.PHONE.get());
                    com.voranix.lapobla.smartphone.PhoneModel.apply(ph, pm);
                    com.voranix.lapobla.smartphone.PhoneItem.setFull(ph);
                    output.accept(ph);
                }
                ModItems.NOTES.values().forEach(item -> output.accept(item.get()));
                ModItems.BUNDLES.values().forEach(item -> output.accept(item.get()));
                com.voranix.lapobla.phone.PhoneItems.all().forEach(output::accept);
            })
            .build());

    public static final RegistryObject<CreativeModeTab> CITY = TABS.register("lapobla_ciudad", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.lapobla_ciudad"))
            .icon(() -> new ItemStack(ModItems.CITY.containsKey("senal_pare")
                    ? ModItems.CITY.get("senal_pare").get() : ModItems.ATM.get()))
            .displayItems((parameters, output) -> ModItems.CITY.values().forEach(item -> output.accept(item.get())))
            .build());

    private ModCreativeTabs() {
    }
}
