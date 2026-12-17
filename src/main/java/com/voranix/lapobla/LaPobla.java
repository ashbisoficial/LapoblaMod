package com.voranix.lapobla;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Punto de entrada unico de La Pobla. Cada sistema del servidor vive en su propio paquete
 * (economy, y mas adelante jobs, police, gm, npc) y se engancha solo con
 * {@code @Mod.EventBusSubscriber}, asi que agregar un sistema no obliga a tocar esta clase.
 */
@Mod(LaPobla.MODID)
public class LaPobla {
    public static final String MODID = "lapobla";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LaPobla() {
        LOGGER.info("La Pobla cargado");
    }
}
