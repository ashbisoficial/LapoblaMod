package com.voranix.lapobla.phone.client;

import com.voranix.lapobla.LaPobla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Boton en la esquina mientras se ve el inicio del telefono; abre las apps de La Pobla. */
@Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT)
public final class AppsButton {
    private static final String HOME = "com.mikasrevs.newphone.client.zphone.gui.ZPhoneHomeScreen";
    private static final int X = 6, Y = 6, W = 90, H = 20;

    private AppsButton() {
    }

    private static boolean onHome(Screen screen) {
        return screen.getClass().getName().equals(HOME);
    }

    private static boolean inside(double x, double y) {
        return x >= X && x < X + W && y >= Y && y < Y + H;
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        if (!onHome(event.getScreen())) {
            return;
        }
        var g = event.getGuiGraphics();
        g.fill(X, Y, X + W, Y + H, inside(event.getMouseX(), event.getMouseY()) ? 0xFF39C98B : 0xFF168C69);
        g.drawCenteredString(Minecraft.getInstance().font, "Apps La Pobla", X + W / 2, Y + 6, 0xFFFFFF);
    }

    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (onHome(event.getScreen()) && event.getButton() == 0 && inside(event.getMouseX(), event.getMouseY())) {
            Minecraft.getInstance().setScreen(new AppsScreen(event.getScreen()));
            event.setCanceled(true);
        }
    }
}
