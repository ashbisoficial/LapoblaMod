package com.voranix.lapobla.smartphone.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.voranix.lapobla.LaPobla;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Modo camara: el visor es el mundo en vivo (apuntas con el mouse, rueda = zoom, clic izquierdo = foto, clic derecho = salir).
 * Tambien captura "lo que se ve" para las videollamadas.
 */
@Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PhoneCamera {
    public static boolean active;
    public static double zoom = 1.0;
    /** Hay una videollamada con video en curso: se mandan cuadros de lo que ves. */
    public static boolean callLive;

    /** true = camara delantera (selfie), false = trasera. */
    public static boolean front;
    /** true = foto vertical, false = horizontal. */
    public static boolean portrait;
    private static CameraType prevCam = CameraType.FIRST_PERSON;

    private static boolean shotPending;
    private static int flash;
    private static long lastFrame;
    private static String lastName = "";

    private PhoneCamera() {
    }

    public static void enter() {
        Minecraft mc = Minecraft.getInstance();
        active = true;
        zoom = 1.0;
        front = false;
        prevCam = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setScreen(null);
    }

    public static void exit() {
        if (active) Minecraft.getInstance().options.setCameraType(prevCam);
        active = false;
        zoom = 1.0;
        front = false;
    }

    /** Se mantiene por compatibilidad con atajos antiguos. */
    public static void shoot() {
        enter();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (flash > 0) flash--;
        Minecraft mc = Minecraft.getInstance();
        if (active && (mc.player == null || mc.level == null || !mc.player.isAlive())) exit();
        keys(mc);
    }

    /** Teclas propias (se cambian en Opciones > Controles > La Pobla). Por defecto [ y ], que nadie usa. */
    public static final net.minecraft.client.KeyMapping KEY_SWITCH = new net.minecraft.client.KeyMapping("key.lapobla.camera_switch",
            com.mojang.blaze3d.platform.InputConstants.KEY_LBRACKET, "key.categories.lapobla");
    public static final net.minecraft.client.KeyMapping KEY_ROTATE = new net.minecraft.client.KeyMapping("key.lapobla.camera_rotate",
            com.mojang.blaze3d.platform.InputConstants.KEY_RBRACKET, "key.categories.lapobla");

    @Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent
        public static void register(net.minecraftforge.client.event.RegisterKeyMappingsEvent e) {
            e.register(KEY_SWITCH);
            e.register(KEY_ROTATE);
        }
    }

    private static void keys(Minecraft mc) {
        while (KEY_SWITCH.consumeClick()) {
            if (!active) continue;
            front = !front;
            mc.options.setCameraType(front ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
        }
        while (KEY_ROTATE.consumeClick()) {
            if (active) portrait = !portrait;
        }
    }

    /** Marco de la foto en coordenadas de pantalla: {x1, y1, x2, y2}. */
    private static int[] frameRect(int w, int h) {
        int m = Math.max(10, Math.min(w, h) / 12);
        if (!portrait) return new int[]{m, m, w - m, h - m};
        int fh = h - 2 * m, fw = Math.min(w - 2 * m, fh * 9 / 16);
        return new int[]{(w - fw) / 2, m, (w + fw) / 2, m + fh};
    }

    private static NativeImage crop(NativeImage src, int sw, int sh) {
        int[] r = frameRect(sw, sh);
        int cw = r[2] - r[0], ch = r[3] - r[1];
        NativeImage out = new NativeImage(cw, ch, false);
        for (int y = 0; y < ch; y++) for (int x = 0; x < cw; x++) out.setPixelRGBA(x, y, src.getPixelRGBA(r[0] + x, r[1] + y));
        return out;
    }

    @SubscribeEvent
    public static void screenOpen(ScreenEvent.Opening e) {
        if (active && e.getNewScreen() != null) exit();
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        if (active && zoom > 1.0) e.setFOV(e.getFOV() / zoom);
    }

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent e) {
        if (!active || Minecraft.getInstance().screen != null) return;
        double d = e.getScrollDelta();
        zoom = Math.max(1.0, Math.min(5.0, zoom * (d > 0 ? 1.15 : 1 / 1.15)));
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void click(InputEvent.InteractionKeyMappingTriggered e) {
        if (!active) return;
        if (e.isAttack()) shotPending = true;
        else if (e.isUseItem()) exit();
        e.setCanceled(true);
        e.setSwingHand(false);
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        if (active) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void hideHud(RenderGuiOverlayEvent.Pre e) {
        if (active && e.getOverlay() != VanillaGuiOverlay.CHAT_PANEL.type()) e.setCanceled(true);
    }

    /** Captura el mundo limpio (sin interfaz ni mano) justo al terminar de dibujarlo. */
    @SubscribeEvent
    public static void stage(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        long now = System.currentTimeMillis();
        boolean wantFrame = callLive && now - lastFrame > 1400;
        if (!shotPending && !wantFrame) return;
        boolean photo = shotPending;
        shotPending = false;
        NativeImage img;
        try {
            img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        } catch (Throwable t) {
            return;
        }
        if (wantFrame) lastFrame = now;
        final NativeImage fimg = img;
        Util.ioPool().execute(() -> {
            try {
                if (photo) {
                    File dir = new File(mc.gameDirectory, "screenshots");
                    dir.mkdirs();
                    String name = "lapobla_" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date()) + ".png";
                    NativeImage out = fimg;
                    if (portrait || true) {
                        double k = (double) fimg.getWidth() / mc.getWindow().getGuiScaledWidth();
                        int gw = mc.getWindow().getGuiScaledWidth(), gh = mc.getWindow().getGuiScaledHeight();
                        int[] r = frameRect(gw, gh);
                        int x1 = (int) (r[0] * k), y1 = (int) (r[1] * k);
                        int cw = Math.min(fimg.getWidth() - x1, (int) ((r[2] - r[0]) * k)), ch = Math.min(fimg.getHeight() - y1, (int) ((r[3] - r[1]) * k));
                        if (cw > 8 && ch > 8) {
                            out = new NativeImage(cw, ch, false);
                            for (int yy = 0; yy < ch; yy++) for (int xx = 0; xx < cw; xx++) out.setPixelRGBA(xx, yy, fimg.getPixelRGBA(x1 + xx, y1 + yy));
                        }
                    }
                    out.writeToFile(new File(dir, name));
                    if (out != fimg) out.close();
                    mc.execute(() -> {
                        lastName = name;
                        if (mc.player != null) {
                            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.get(), 0.9F, 1.7F);
                            mc.player.displayClientMessage(Component.literal("Foto guardada en la Galería."), true);
                        }
                    });
                }
                if (wantFrame) {
                    byte[] b = PhotoCodec.encode(fimg, 160, 11_000);
                    if (b != null) mc.execute(() -> {
                        CompoundTag a = new CompoundTag();
                        a.putByteArray("img", b);
                        ClientPhone.send("call_frame", a);
                    });
                }
            } catch (Throwable ignored) {
            } finally {
                fimg.close();
            }
        });
        if (photo) flash = 8;
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth(), h = e.getWindow().getGuiScaledHeight();
        if (callLive && PhotoCache.hasFrame() && (mc.screen == null || active)) {
            int fw = 96, fh = 54, x = w - fw - 8, y = 8;
            g.fill(x - 2, y - 2, x + fw + 2, y + fh + 2, 0xFFE14646);
            PhotoCache.drawFrame(g, x, y, fw, fh);
            g.drawString(mc.font, "Videollamada", x, y + fh + 4, 0xFFFFFFFF, true);
        }
        if (active) drawViewfinder(g, mc, w, h);
        if (flash > 0) g.fill(0, 0, w, h, (Math.min(255, flash * 28) << 24) | 0xFFFFFF);
    }

    private static void drawViewfinder(GuiGraphics g, Minecraft mc, int w, int h) {
        int L = 14, c = 0xFFFFFFFF;
        int[] fr = frameRect(w, h);
        int x1 = fr[0], y1 = fr[1], x2 = fr[2], y2 = fr[3];
        if (portrait) {
            g.fill(0, 0, x1, h, 0xAA000000);
            g.fill(x2, 0, w, h, 0xAA000000);
        }
        for (int[] k : new int[][]{{x1, y1, 1, 1}, {x2, y1, -1, 1}, {x1, y2, 1, -1}, {x2, y2, -1, -1}}) {
            g.fill(Math.min(k[0], k[0] + k[2] * L), k[1] - (k[3] < 0 ? 1 : 0), Math.max(k[0], k[0] + k[2] * L), k[1] + (k[3] > 0 ? 1 : 0), c);
            g.fill(k[0] - (k[2] < 0 ? 1 : 0), Math.min(k[1], k[1] + k[3] * L), k[0] + (k[2] > 0 ? 1 : 0), Math.max(k[1], k[1] + k[3] * L), c);
        }
        int gl = 0x33FFFFFF;
        g.fill(x1 + (x2 - x1) / 3, y1, x1 + (x2 - x1) / 3 + 1, y2, gl);
        g.fill(x1 + 2 * (x2 - x1) / 3, y1, x1 + 2 * (x2 - x1) / 3 + 1, y2, gl);
        g.fill(x1, y1 + (y2 - y1) / 3, x2, y1 + (y2 - y1) / 3 + 1, gl);
        g.fill(x1, y1 + 2 * (y2 - y1) / 3, x2, y1 + 2 * (y2 - y1) / 3 + 1, gl);
        int cx = w / 2, cy = h / 2;
        g.fill(cx - 5, cy, cx + 6, cy + 1, 0xCCFFFFFF);
        g.fill(cx, cy - 5, cx + 1, cy + 6, 0xCCFFFFFF);
        String z = String.format("x%.1f", zoom);
        g.fill(cx - 18, y1 + 4, cx + 18, y1 + 17, 0x99000000);
        g.drawCenteredString(mc.font, z, cx, y1 + 6, 0xFFFFFFFF);
        // barra de zoom
        int bx = x2 - 8, bh = (y2 - y1) / 3, by = cy - bh / 2;
        g.fill(bx, by, bx + 2, by + bh, 0x66FFFFFF);
        int ky = by + bh - (int) ((zoom - 1.0) / 4.0 * bh);
        g.fill(bx - 3, ky - 1, bx + 5, ky + 2, 0xFFFFFFFF);
        String[] btn = {"[" + KEY_SWITCH.getTranslatedKeyMessage().getString() + "] Cámara " + (front ? "delantera" : "trasera"),
                "[" + KEY_ROTATE.getTranslatedKeyMessage().getString() + "] Girar: " + (portrait ? "vertical" : "horizontal")};
        for (int i = 0; i < 2; i++) {
            int bw = mc.font.width(btn[i]) + 10, bty = y1 + 24 + i * 18;
            g.fill(x1 + 6, bty, x1 + 6 + bw, bty + 14, 0xAA000000);
            g.fill(x1 + 6, bty, x1 + 8, bty + 14, 0xFF2b7de0);
            g.drawString(mc.font, btn[i], x1 + 12, bty + 3, 0xFFFFFFFF, false);
        }
        String hint = "Rueda: zoom   Clic izq.: foto   Clic der.: salir";
        g.fill(cx - mc.font.width(hint) / 2 - 4, y2 - 16, cx + mc.font.width(hint) / 2 + 4, y2 - 3, 0x99000000);
        g.drawCenteredString(mc.font, hint, cx, y2 - 13, 0xFFE8ECF5);
        if ((System.currentTimeMillis() / 600) % 2 == 0) g.fill(x1 + 6, y1 + 6, x1 + 12, y1 + 12, 0xFFE14646);
    }
}
