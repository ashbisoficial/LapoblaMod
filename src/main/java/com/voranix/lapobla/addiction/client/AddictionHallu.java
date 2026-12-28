package com.voranix.lapobla.addiction.client;

import com.voranix.lapobla.LaPobla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Alucinaciones con dependencia alta (desde 40%): susurros y pasos a tu espalda, frases en pantalla, viñeta oscura que
 * late, sombras que aparecen en el borde de la vista y un leve balanceo de la camara. Mas fuerte con ansias/abstinencia.
 * Todo ocurre solo en tu cliente (nadie mas lo ve ni lo oye).
 */
public final class AddictionHallu {
    private static final RandomSource R = RandomSource.create();
    private static int soundCd = 400, textCd = 900, shadowLeft, shadowLife, steps;
    private static float shadowX, shadowH;
    private static final SoundEvent[] VOICES = {SoundEvents.VILLAGER_AMBIENT, SoundEvents.ZOMBIE_AMBIENT, SoundEvents.AMBIENT_CAVE.value(),
            SoundEvents.PHANTOM_AMBIENT, SoundEvents.ENDERMAN_AMBIENT, SoundEvents.WITCH_AMBIENT};
    private static final String[] WHISPERS = {"...te están mirando...", "...necesitas más...", "¿lo escuchaste?", "...detrás de ti...", "...no estás solo...",
            "...una más y se pasa...", "...vuelve...", "...ya vienen..."};

    private AddictionHallu() {
    }

    /** Intensidad 0..1 segun nivel y estado. */
    public static float intensity() {
        float l = AddictionHud.level();
        if (l < 40F) return 0F;
        float i = 0.1F + (l - 40F) / 60F * 0.7F;
        int st = AddictionHud.state();
        i += st == 2 ? 0.25F : st == 1 ? 0.1F : 0F;
        return Math.min(1F, i);
    }

    @Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            float i = intensity();
            if (mc.player == null || mc.level == null || mc.isPaused() || i <= 0F) return;
            if (--soundCd <= 0) {
                soundCd = (int) (260 - 190 * i) + R.nextInt(160);
                Vec3 look = mc.player.getLookAngle().multiply(1, 0, 1).normalize();
                double a = R.nextBoolean() ? 3.1416 : (R.nextDouble() * 6.28);
                Vec3 dir = look.yRot((float) a).scale(3 + R.nextInt(4));
                double x = mc.player.getX() + dir.x, y = mc.player.getY() + 1, z = mc.player.getZ() + dir.z;
                SoundEvent s = VOICES[R.nextInt(VOICES.length)];
                mc.level.playLocalSound(x, y, z, s, SoundSource.AMBIENT, 0.5F + 0.4F * i, 0.45F + R.nextFloat() * 0.25F, false);
                if (i > 0.45F && R.nextInt(3) == 0) steps = 6;
            }
            if (steps > 0 && mc.level.getGameTime() % 7 == 0) {
                steps--;
                Vec3 back = mc.player.getLookAngle().multiply(1, 0, 1).normalize().scale(-2.5 + steps * 0.2);
                mc.level.playLocalSound(mc.player.getX() + back.x, mc.player.getY(), mc.player.getZ() + back.z, SoundEvents.STONE_STEP, SoundSource.AMBIENT, 0.7F, 0.8F, false);
            }
            if (--textCd <= 0) {
                textCd = (int) (1100 - 700 * i) + R.nextInt(500);
                mc.gui.setOverlayMessage(Component.literal(WHISPERS[R.nextInt(WHISPERS.length)]).withStyle(net.minecraft.ChatFormatting.DARK_PURPLE, net.minecraft.ChatFormatting.ITALIC), false);
            }
            if (shadowLeft > 0) shadowLeft--;
            else if (i > 0.2F && R.nextInt((int) (900 - 650 * i)) == 0) {
                shadowLife = shadowLeft = 50 + R.nextInt(50);
                shadowX = R.nextBoolean() ? 0.1F + R.nextFloat() * 0.1F : 0.8F + R.nextFloat() * 0.1F;
                shadowH = 0.35F + R.nextFloat() * 0.2F;
            }
        }

        @SubscribeEvent
        public static void roll(ViewportEvent.ComputeCameraAngles e) {
            float i = intensity();
            if (i < 0.5F) return;
            float t = (System.currentTimeMillis() % 100000) / 1000F;
            e.setRoll(e.getRoll() + Mth.sin(t * 0.9F) * (i - 0.4F) * 2.2F);
        }
    }

    @Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Overlay {
        private Overlay() {
        }

        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("alucinacion", Overlay::render);
        }

        private static void render(ForgeGui gui, GuiGraphics g, float partial, int w, int h) {
            Minecraft mc = gui.getMinecraft();
            float i = intensity();
            if (mc.player == null || mc.options.hideGui || i <= 0F) return;
            float t = (System.currentTimeMillis() % 100000) / 1000F;
            // viñeta oscura que late
            float pulse = 0.6F + 0.4F * Mth.sin(t * (1.2F + i));
            int a = (int) (170 * i * pulse);
            int edge = a << 24, none = 0;
            int bw = (int) (w * 0.22F), bh = (int) (h * 0.22F);
            g.fillGradient(0, 0, bw, h, edge, none);
            g.fillGradient(0, 0, bw, h, edge, none);
            g.fillGradient(w - bw, 0, w, h, none, edge);
            g.fillGradient(0, 0, w, bh, edge, none);
            g.fillGradient(0, h - bh, w, h, none, edge);
            // sombra humanoide en el borde de la vista
            if (shadowLeft > 0 && shadowLife > 0) {
                float f = Mth.sin((float) Math.PI * (1F - (float) shadowLeft / shadowLife));
                int al = (int) (215 * f * Math.min(1F, i + 0.3F));
                int col = al << 24;
                int fh = (int) (h * shadowH), fw = (int) (fh * 0.34F);
                int cx = (int) (w * shadowX), y0 = (int) (h * 0.92F) - fh;
                int hd = (int) (fh * 0.17F);
                g.fill(cx - hd / 2, y0, cx + hd / 2, y0 + hd, col);
                g.fill(cx - fw / 2, y0 + hd + 2, cx + fw / 2, y0 + (int) (fh * 0.58F), col);
                g.fill(cx - fw / 2 - fw / 5, y0 + hd + 2, cx - fw / 2, y0 + (int) (fh * 0.55F), col);
                g.fill(cx + fw / 2, y0 + hd + 2, cx + fw / 2 + fw / 5, y0 + (int) (fh * 0.55F), col);
                g.fill(cx - fw / 2, y0 + (int) (fh * 0.58F), cx - 1, y0 + fh, col);
                g.fill(cx + 1, y0 + (int) (fh * 0.58F), cx + fw / 2, y0 + fh, col);
                int eye = ((int) (255 * f) << 24) | 0xE02020;
                g.fill(cx - hd / 3, y0 + hd / 3, cx - hd / 8, y0 + hd / 3 + 2, eye);
                g.fill(cx + hd / 8, y0 + hd / 3, cx + hd / 3, y0 + hd / 3 + 2, eye);
            }
        }
    }
}
