package com.voranix.lapobla;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Punto de entrada unico de La Pobla. Cada sistema del servidor vive en su propio paquete
 * (economy, atm, wallet y, mas adelante, jobs, police, gm, npc). Los comandos y eventos se
 * enganchan solos con {@code @Mod.EventBusSubscriber}; los bloques e items se registran en
 * {@link ModBlocks} y {@link ModItems}.
 */
@Mod(LaPobla.MODID)
public class LaPobla {
    public static final String MODID = "lapobla";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LaPobla() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        com.voranix.lapobla.shop.ShopRegistry.BES.register(modBus);
        com.voranix.lapobla.smartphone.PhoneNet.init();
        com.voranix.lapobla.tattoo.TattooNet.init();
        com.voranix.lapobla.addiction.AddictionNet.init();
        com.voranix.lapobla.shop.ShopNet.init();
        com.voranix.lapobla.dispatch.DispatchNet.init();
        LOGGER.info("La Pobla cargado");
    }
}
