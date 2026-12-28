package com.voranix.lapobla.shop;

/** Los cuatro tipos de estante. Coordenadas en bloques, con el frente hacia el norte (se rota segun FACING). */
public enum ShelfType {
    REPISA(false, 0.30F, 0.29F,
            row(0.475F, 0.425F, 0.53F, 0.18F, 0.20F, 0.50F, 0.80F)),
    CAJON(false, 0.50F, 0.42F,
            row(0.094F, 0.20F, 0.50F, 0.034F, 0.28F, 0.72F)),
    ESTANTE(false, 0.28F, 0.29F,
            row(0.10F, 0.05F, 0.53F, 0.18F, 0.22F, 0.50F, 0.78F),
            row(0.425F, 0.375F, 0.53F, 0.18F, 0.22F, 0.50F, 0.78F),
            row(0.75F, 0.70F, 0.53F, 0.18F, 0.22F, 0.50F, 0.78F)),
    GRANDE(true, 0.30F, 0.29F,
            row(0.10F, 0.05F, 0.53F, 0.18F, 0.20F, 0.50F, 0.80F),
            row(0.50F, 0.45F, 0.53F, 0.18F, 0.20F, 0.50F, 0.80F),
            row(0.90F, 0.85F, 0.53F, 0.18F, 0.20F, 0.50F, 0.80F),
            row(1.30F, 1.25F, 0.53F, 0.18F, 0.20F, 0.50F, 0.80F),
            row(1.70F, 1.65F, 0.53F, 0.18F, 0.20F, 0.50F, 0.80F));

    public final boolean tall;
    public final float scale;
    public final float textMaxW;
    /** Cada slot: {x, y de la superficie, z del item, y del texto, z del texto}. */
    public final float[][] slots;

    ShelfType(boolean tall, float scale, float textMaxW, float[]... rows) {
        this.tall = tall;
        this.scale = scale;
        this.textMaxW = textMaxW;
        int n = 0;
        for (float[] r : rows) n += r.length - 4;
        slots = new float[n][];
        int k = 0;
        for (float[] r : rows) {
            for (int i = 4; i < r.length; i++) slots[k++] = new float[]{r[i], r[0], r[2], r[1], r[3]};
        }
    }

    /** row(ySuperficie, yTexto, zItem, zTexto, x...) */
    private static float[] row(float surface, float textY, float z, float textZ, float... xs) {
        float[] r = new float[4 + xs.length];
        r[0] = surface;
        r[1] = textY;
        r[2] = z;
        r[3] = textZ;
        System.arraycopy(xs, 0, r, 4, xs.length);
        return r;
    }

    public int count() {
        return slots.length;
    }

    public float itemX(int i) {
        return slots[i][0];
    }

    public float itemY(int i) {
        return slots[i][1] + scale / 2F;
    }

    public float itemZ(int i) {
        return slots[i][2];
    }

    public float textY(int i) {
        return slots[i][3];
    }

    public float textZ(int i) {
        return slots[i][4];
    }
}
