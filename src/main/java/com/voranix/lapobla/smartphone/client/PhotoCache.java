package com.voranix.lapobla.smartphone.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.voranix.lapobla.LaPobla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Texturas de fotos compartidas (se piden al servidor la primera vez), vista previa local y cuadro de la videollamada. */
public final class PhotoCache {
    private record Tex(ResourceLocation rl, int w, int h) {}

    private static final Map<String, Tex> TEX = new HashMap<>();
    private static final Set<String> ASKED = new HashSet<>();
    private static Tex preview, frame;
    private static int n;

    private PhotoCache() {
    }

    private static Tex make(byte[] data, String name) {
        try {
            NativeImage img = NativeImage.read(new ByteArrayInputStream(data));
            ResourceLocation rl = new ResourceLocation(LaPobla.MODID, name);
            Minecraft.getInstance().getTextureManager().register(rl, new DynamicTexture(img));
            return new Tex(rl, img.getWidth(), img.getHeight());
        } catch (Throwable t) {
            return null;
        }
    }

    public static void put(String id, byte[] data) {
        if (TEX.containsKey(id)) return;
        Tex t = make(data, "photo/" + id);
        if (t != null) TEX.put(id, t);
    }

    private static Tex get(String id) {
        Tex t = TEX.get(id);
        if (t == null && ASKED.add(id)) {
            CompoundTag a = new CompoundTag();
            a.putString("id", id);
            ClientPhone.send("photo_get", a);
        }
        return t;
    }

    /** Alto para mostrar la foto con ancho w (16:9 mientras llega). */
    public static int heightFor(String id, int w) {
        Tex t = TEX.get(id);
        if (t == null) { get(id); return w * 9 / 16; }
        return Math.max(8, Math.min(w * 4 / 3, w * t.h / t.w));
    }

    public static void draw(GuiGraphics g, String id, int x, int y, int w, int h) {
        Tex t = get(id);
        if (t == null) { g.fill(x, y, x + w, y + h, 0xFF11141b); return; }
        g.blit(t.rl, x, y, w, h, 0f, 0f, t.w, t.h, t.w, t.h);
    }

    // ---- vista previa de la foto que se va a enviar ----
    public static void setPreview(byte[] data) {
        if (preview != null) Minecraft.getInstance().getTextureManager().release(preview.rl);
        preview = data == null ? null : make(data, "photo_preview" + (n++));
    }

    public static boolean drawPreview(GuiGraphics g, int x, int y, int w, int h) {
        if (preview == null) return false;
        float s = Math.min((float) w / preview.w, (float) h / preview.h);
        int dw = (int) (preview.w * s), dh = (int) (preview.h * s);
        g.fill(x, y, x + w, y + h, 0xFF05060a);
        g.blit(preview.rl, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, 0f, 0f, preview.w, preview.h, preview.w, preview.h);
        return true;
    }

    // ---- cuadro de la videollamada ----
    public static void setFrame(byte[] data) {
        Tex t = make(data, "call_frame" + (n++));
        if (t == null) return;
        if (frame != null) Minecraft.getInstance().getTextureManager().release(frame.rl);
        frame = t;
    }

    public static void clearFrame() {
        if (frame != null) Minecraft.getInstance().getTextureManager().release(frame.rl);
        frame = null;
    }

    public static boolean hasFrame() {
        return frame != null;
    }

    public static void drawFrame(GuiGraphics g, int x, int y, int w, int h) {
        if (frame == null) return;
        float s = Math.max((float) w / frame.w, (float) h / frame.h);
        int sw = Math.round(w / s), sh = Math.round(h / s);
        int u = (frame.w - sw) / 2, v = (frame.h - sh) / 2;
        g.blit(frame.rl, x, y, w, h, (float) u, (float) v, sw, sh, frame.w, frame.h);
    }
}
