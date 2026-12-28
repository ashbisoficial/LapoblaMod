package com.voranix.lapobla.addiction.client;

import com.voranix.lapobla.LaPobla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Barra de dependencia sobre la barra de vida: cuanto mas llena, mas necesidad. Naranja con ansias, roja y parpadeando con abstinencia. */
@Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AddictionHud {
    private static float level;
    private static int state;

    private AddictionHud() {
    }

    public static float level() { return level; }

    public static int state() { return state; }

    public static void set(float l, int s) {
        level = l;
        state = s;
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerAbove(VanillaGuiOverlay.PLAYER_HEALTH.id(), "dependencia", AddictionHud::render);
    }

    private static void render(ForgeGui gui, GuiGraphics g, float partial, int w, int h) {
        Minecraft mc = gui.getMinecraft();
        if (mc.options.hideGui || mc.player == null || mc.player.isSpectator() || level < 1.0F) return;
        int x = w / 2 - 91, y = h - 61, bw = 81, bh = 5;
        int fill = Math.max(1, Math.round(bw * Math.min(100F, level) / 100F));
        boolean blink = (System.currentTimeMillis() / 350) % 2 == 0;
        int col = state == 2 ? (blink ? 0xFFE02424 : 0xFF8A1010) : state == 1 ? 0xFFE8962A : 0xFF4BA8D8;
        String label = state == 2 ? "Abstinencia" : state == 1 ? "Ansias" : "Dependencia";
        g.fill(x - 1, y - 1, x + bw + 1, y + bh + 1, 0xFF101014);
        g.fill(x, y, x + bw, y + bh, 0xFF34343C);
        g.fill(x, y, x + fill, y + bh, col);
        g.fill(x, y, x + fill, y + 1, 0x55FFFFFF);
        for (int i = 1; i < 4; i++) g.fill(x + bw * i / 4, y, x + bw * i / 4 + 1, y + bh, 0x66000000);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y - 8, 0);
        pose.scale(0.75F, 0.75F, 1F);
        g.drawString(mc.font, label + " " + Math.round(level) + "%", 0, 0, state == 0 ? 0xFFB8D8EC : col, true);
        pose.popPose();
    }
}
