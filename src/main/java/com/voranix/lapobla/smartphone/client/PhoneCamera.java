package com.voranix.lapobla.smartphone.client;

import com.voranix.lapobla.LaPobla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Toma la foto de la app Camara: cierra el telefono, oculta la interfaz y captura el mundo. */
@Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PhoneCamera {
    private static int wait = -1;
    private static boolean hadGui;
    private static int flash = 0;

    private PhoneCamera() {
    }

    public static void shoot() {
        Minecraft mc = Minecraft.getInstance();
        hadGui = mc.options.hideGui;
        mc.setScreen(null);
        mc.options.hideGui = true;
        wait = 3;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (flash > 0) flash--;
        if (wait < 0) return;
        if (--wait == 0) {
            wait = -1;
            try {
                Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> mc.execute(() -> {
                    if (mc.player != null) mc.player.displayClientMessage(msg, false);
                }));
                if (mc.player != null) {
                    mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.get(), 0.8F, 1.6F);
                    mc.player.displayClientMessage(Component.literal("Foto guardada en la carpeta screenshots. Mírala en la Galería del teléfono."), true);
                }
                flash = 6;
            } catch (Throwable t) {
                if (mc.player != null) mc.player.displayClientMessage(Component.literal("No se pudo tomar la foto: " + t.getMessage()), false);
            }
            mc.options.hideGui = hadGui;
        }
    }

    @SubscribeEvent
    public static void overlay(RenderGuiOverlayEvent.Post e) {
        if (flash <= 0 || e.getOverlay().id().getPath().equals("crosshair") == false) return;
        int a = Math.min(255, flash * 40);
        e.getGuiGraphics().fill(0, 0, e.getWindow().getGuiScaledWidth(), e.getWindow().getGuiScaledHeight(), (a << 24) | 0xFFFFFF);
    }
}
