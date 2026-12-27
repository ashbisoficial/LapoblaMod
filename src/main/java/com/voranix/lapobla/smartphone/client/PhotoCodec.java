package com.voranix.lapobla.smartphone.client;

import com.mojang.blaze3d.platform.NativeImage;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

/** Reduce una imagen y la comprime a JPEG para mandarla por red. */
public final class PhotoCodec {
    private PhotoCodec() {
    }

    /** Devuelve bytes JPEG (o PNG si JPEG no existe) que caben en maxBytes; null si no se pudo. */
    public static byte[] encode(NativeImage src, int maxSide, int maxBytes) {
        int side = maxSide;
        for (int round = 0; round < 5; round++) {
            float sc = Math.min(1f, Math.min((float) side / src.getWidth(), (float) side / src.getHeight()));
            int tw = Math.max(8, Math.round(src.getWidth() * sc)), th = Math.max(8, Math.round(src.getHeight() * sc));
            BufferedImage bi = scale(src, tw, th);
            for (float q : new float[]{0.72f, 0.55f, 0.4f, 0.3f}) {
                byte[] b = jpeg(bi, q);
                if (b == null) return png(src, tw, th, maxBytes);
                if (b.length <= maxBytes) return b;
            }
            side = (int) (side * 0.75f);
        }
        return null;
    }

    private static BufferedImage scale(NativeImage src, int tw, int th) {
        BufferedImage bi = new BufferedImage(tw, th, BufferedImage.TYPE_INT_RGB);
        int sw = src.getWidth(), sh = src.getHeight();
        for (int y = 0; y < th; y++) {
            int y0 = y * sh / th, y1 = Math.max(y0 + 1, Math.min(sh, (y + 1) * sh / th));
            for (int x = 0; x < tw; x++) {
                int x0 = x * sw / tw, x1 = Math.max(x0 + 1, Math.min(sw, (x + 1) * sw / tw));
                int r = 0, g = 0, b = 0, n = 0;
                for (int yy = y0; yy < y1; yy += Math.max(1, (y1 - y0) / 2)) {
                    for (int xx = x0; xx < x1; xx += Math.max(1, (x1 - x0) / 2)) {
                        int c = src.getPixelRGBA(xx, yy);
                        r += c & 255; g += (c >> 8) & 255; b += (c >> 16) & 255; n++;
                    }
                }
                bi.setRGB(x, y, ((r / n) << 16) | ((g / n) << 8) | (b / n));
            }
        }
        return bi;
    }

    private static byte[] jpeg(BufferedImage bi, float q) {
        try {
            var it = ImageIO.getImageWritersByFormatName("jpeg");
            if (!it.hasNext()) return null;
            ImageWriter w = it.next();
            ImageWriteParam p = w.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality(q);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            try (ImageOutputStream ios = ImageIO.createImageOutputStream(bo)) {
                w.setOutput(ios);
                w.write(null, new IIOImage(bi, null, null), p);
            }
            w.dispose();
            return bo.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    private static byte[] png(NativeImage src, int tw, int th, int maxBytes) {
        try (NativeImage small = new NativeImage(tw, th, false)) {
            BufferedImage bi = scale(src, tw, th);
            for (int y = 0; y < th; y++) for (int x = 0; x < tw; x++) {
                int rgb = bi.getRGB(x, y);
                small.setPixelRGBA(x, y, 0xFF000000 | ((rgb & 255) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 255));
            }
            byte[] b = small.asByteArray();
            return b.length <= maxBytes ? b : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
