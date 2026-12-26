package com.voranix.lapobla.smartphone.client;

import com.voranix.lapobla.LaPobla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Toma la foto de la app Camara: cierra la pantalla y captura unos ticks despues. */
@Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PhoneCamera {
    private static int wait = -1;

    private PhoneCamera() {
    }

    public static void shoot() {
        Minecraft.getInstance().setScreen(null);
        wait = 4;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || wait < 0) return;
        if (--wait == 0) {
            wait = -1;
            Minecraft mc = Minecraft.getInstance();
            Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> mc.execute(() -> {
                if (mc.player != null) mc.player.displayClientMessage(msg, false);
            }));
        }
    }
}
