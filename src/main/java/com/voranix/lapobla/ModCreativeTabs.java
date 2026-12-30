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
                output.accept(ModItems.VENDING.get());
                output.accept(ModItems.COFFEE_MAKER.get());
                output.accept(ModItems.CASH_REGISTER.get());
                output.accept(ModItems.REPISA.get());
                output.accept(ModItems.CAJON_EXH.get());
                output.accept(ModItems.ESTANTE.get());
                output.accept(ModItems.ESTANTE_GRANDE.get());
                output.accept(ModItems.CARTEL_PIZARRA.get());
                output.accept(ModItems.CARTEL_ETIQUETA.get());
                output.accept(ModItems.SOS_POST.get());
                output.accept(ModItems.RADIO.get());
                output.accept(ModItems.DESPACHO_POLICIA.get());
                output.accept(ModItems.DESPACHO_EMS.get());
                output.accept(ModItems.DESPACHO_BOMBEROS.get());
                output.accept(ModItems.BOOTH.get());
                output.accept(ModItems.COFFEE_BEANS.get());
                output.accept(ModItems.PILL_CALM.get());
                output.accept(ModItems.DRUG_TEST.get());
                output.accept(ModItems.PILL_RECOVERY.get());
                output.accept(ModItems.PILL_SUBSTITUTE.get());
                output.accept(ModItems.TATTOO_MACHINE.get());
                ModItems.STENCILS.values().forEach(i -> output.accept(i.get()));
                output.accept(ModItems.WALLET.get());
                output.accept(ModItems.CARD.get());
                for (com.voranix.lapobla.smartphone.PhoneCase c : com.voranix.lapobla.smartphone.PhoneCase.values()) {
                    output.accept(com.voranix.lapobla.smartphone.CaseItem.of(c));
                }
                for (com.voranix.lapobla.smartphone.PhoneModel pm : com.voranix.lapobla.smartphone.PhoneModel.values()) {
                                        ItemStack ph = new ItemStack(ModItems.PHONE.get());
                    com.voranix.lapobla.smartphone.PhoneModel.apply(ph, pm);
                    if (pm != com.voranix.lapobla.smartphone.PhoneModel.LITE) com.voranix.lapobla.smartphone.PhoneItem.setFull(ph);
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
