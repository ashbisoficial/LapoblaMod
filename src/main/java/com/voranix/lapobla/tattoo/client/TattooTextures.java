package com.voranix.lapobla.tattoo.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.tattoo.TattooPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Textura de un tatuaje en la zona elegida: si no es la original, se recoloca la imagen sobre la nueva zona. */
public final class TattooTextures {
    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();

    private TattooTextures() {
    }

    public static ResourceLocation get(String entry) {
        String design = TattooPart.designOf(entry);
        TattooPart part = TattooPart.partOf(entry);
        ResourceLocation base = new ResourceLocation(LaPobla.MODID, "textures/tattoo/" + design + ".png");
        TattooPart nat = TattooPart.nativeOf(design);
        if (part == nat) return base;
        String key = design + "@" + part.id;
        ResourceLocation cached = CACHE.get(key);
        if (cached != null) return cached;
        ResourceLocation out = base;
        try (var in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(base).open(); NativeImage src = NativeImage.read(in)) {
            NativeImage dst = new NativeImage(64, 64, true);
            switch (nat.zone) {
                case "limb" -> copy(src, dst, nat.u, nat.v, part.u, part.v, 16, 16, false);
                case "torso" -> copy(src, dst, nat.u, nat.v, part.u, part.v, 8, 12, false);
                default -> {                                   // mejilla: se espeja dentro de la cara
                    for (int y = 8; y < 16; y++) for (int x = 8; x < 16; x++) dst.setPixelRGBA(23 - x, y, src.getPixelRGBA(x, y));
                }
            }
            if (nat.zone.equals("torso")) {                  // la region frontal del torso empieza en (u+0, v+0) = (20,20) / (32,20)
                // ya copiado arriba: 8x12
            }
            DynamicTexture tex = new DynamicTexture(dst);
            out = new ResourceLocation(LaPobla.MODID, "tattoo_dyn/" + key.replace('@', '_'));
            Minecraft.getInstance().getTextureManager().register(out, tex);
        } catch (Exception e) {
            out = base;
        }
        CACHE.put(key, out);
        return out;
    }

    private static void copy(NativeImage src, NativeImage dst, int su, int sv, int du, int dv, int w, int h, boolean mirror) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (su + x < 64 && sv + y < 64 && du + x < 64 && dv + y < 64) dst.setPixelRGBA(du + x, dv + y, src.getPixelRGBA(su + x, sv + y));
            }
        }
    }
}
