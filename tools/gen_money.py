"""Billetes y fajos de La Pobla (estilo Minecraft, inspirados en los billetes chilenos).
Billete: textura 64x32. Uso: python3 -I tools/gen_money.py [carpeta_salida]
Sin argumento solo genera la vista previa en /home/claude/prev."""
import math, os, sys
from PIL import Image, ImageDraw

# valor: base, claro (banda central), oscuro (numero/retrato), medio (rosetón), retrato(rasgos)
NOTES = {
    1000:  dict(base=(158,188,84),  light=(204,222,150), dark=(58,70,30),   mid=(228,176,92),  look="bigote"),
    2000:  dict(base=(160,116,206), light=(206,184,236), dark=(88,40,104),  mid=(212,120,190), look="patillas"),
    5000:  dict(base=(206,76,96),   light=(236,164,172), dark=(104,20,48),  mid=(240,120,120), look="moño"),
    10000: dict(base=(84,136,204),  light=(176,204,238), dark=(28,66,140),  mid=(120,170,220), look="barba"),
    20000: dict(base=(222,120,72),  light=(244,206,178), dark=(122,62,34),  mid=(238,168,100), look="bello"),
}
DIG = {"0": ["111","101","101","101","111"], "1": ["010","110","010","010","111"],
       "2": ["111","001","111","100","111"], "5": ["111","100","111","001","111"]}

def digits(d, txt, x, y, col, scale=1, outline=None):
    for ch in txt:
        for c, offs in ((outline, [(-1,0),(1,0),(0,-1),(0,1)]), (col, [(0,0)])):
            if not c:
                continue
            for ox, oy in offs:
                for yy, row in enumerate(DIG[ch]):
                    for xx, v in enumerate(row):
                        if v == "1":
                            d.rectangle([x+xx*scale+ox, y+yy*scale+oy, x+xx*scale+scale-1+ox, y+yy*scale+scale-1+oy], fill=c)
        x += 3 * scale + 1
    return x

def rosette(d, cx, cy, col, dark):
    # rosetón geométrico detrás del retrato: círculo, pétalos y arco de puntos
    d.ellipse([cx-8, cy-8, cx+8, cy+8], outline=col)
    d.ellipse([cx-5, cy-5, cx+5, cy+5], outline=col)
    for k in range(6):
        a = k * math.pi / 3
        d.line([cx, cy, cx + round(math.cos(a)*5), cy + round(math.sin(a)*5)], fill=col)
    d.ellipse([cx-2, cy-2, cx+2, cy+2], fill=col, outline=dark)
    for k in range(10):
        a = math.pi * 0.55 + k * math.pi * 0.14
        d.point((cx + round(math.cos(a)*10), cy + round(math.sin(a)*10)), fill=dark)

def antu(d, x, y, col, dark):
    # estrella-sol mapuche (antú) con 8 brazos
    cx, cy = x + 4, y + 4
    for dx, dy in ((0,-3),(0,3),(-3,0),(3,0),(-2,-2),(2,-2),(-2,2),(2,2)):
        d.line([cx, cy, cx+dx, cy+dy], fill=col)
    d.ellipse([cx-1, cy-1, cx+1, cy+1], fill=dark)

def portrait(d, x0, y0, look, dark, light, mid):
    """Busto estilizado (no representa a nadie): cara, pelo, ropa oscura y cuello alto."""
    skin = tuple(min(255, int(c + (255 - c) * 0.45)) for c in light)
    # hombros y cuello alto
    d.polygon([(x0-1, y0+30), (x0+23, y0+30), (x0+21, y0+19), (x0+1, y0+19)], fill=dark)
    d.rectangle([x0+8, y0+14, x0+14, y0+20], fill=skin)
    d.polygon([(x0+6, y0+19), (x0+11, y0+23), (x0+16, y0+19), (x0+16, y0+22), (x0+6, y0+22)], fill=light)  # cuello camisa
    # cara
    d.ellipse([x0+5, y0+3, x0+17, y0+17], fill=skin)
    if look == "calvo":
        d.rectangle([x0+4, y0+6, x0+6, y0+12], fill=dark); d.rectangle([x0+16, y0+6, x0+18, y0+12], fill=dark)
        d.rectangle([x0+8, y0+3, x0+14, y0+3], fill=dark)
    elif look == "moño":
        d.pieslice([x0+4, y0+1, x0+18, y0+11], 180, 360, fill=dark)
        d.rectangle([x0+3, y0+6, x0+5, y0+17], fill=dark); d.rectangle([x0+17, y0+6, x0+19, y0+17], fill=dark)
    else:
        d.pieslice([x0+4, y0+1, x0+18, y0+11], 180, 360, fill=dark)      # pelo
    d.rectangle([x0+8, y0+9, x0+9, y0+9], fill=dark); d.rectangle([x0+13, y0+9, x0+14, y0+9], fill=dark)  # ojos
    d.rectangle([x0+11, y0+10, x0+11, y0+12], fill=mid)                                                  # nariz
    if look == "bigote":
        d.rectangle([x0+8, y0+13, x0+14, y0+13], fill=dark)
    elif look == "barba":
        d.polygon([(x0+5, y0+12), (x0+17, y0+12), (x0+15, y0+18), (x0+7, y0+18)], fill=dark)
        d.rectangle([x0+9, y0+13, x0+13, y0+13], fill=skin)
    elif look == "patillas":
        d.rectangle([x0+5, y0+8, x0+6, y0+13], fill=dark); d.rectangle([x0+16, y0+8, x0+17, y0+13], fill=dark)
        d.rectangle([x0+9, y0+14, x0+13, y0+14], fill=mid)
    else:
        d.rectangle([x0+9, y0+14, x0+13, y0+14], fill=mid)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

# orientacion y forma de cada cara (segun las fotos): giro hacia la izquierda del espectador (0 = de frente)
# giro, ancho de mandibula, y del mentón, largo de cara
LOOKS = {
    "bigote":   dict(t=3, jw=9,  cw=4, chin=41),   # $1.000: 3/4 a la izquierda, mandibula angulosa
    "patillas": dict(t=4, jw=8,  cw=3, chin=41),   # $2.000: 3/4 marcado, cara ovalada
    "moño":     dict(t=0, jw=10, cw=5, chin=41),   # $5.000: de frente, cara redonda
    "barba":    dict(t=3, jw=10, cw=6, chin=43),   # $10.000: 3/4, mandibula cuadrada con barba
    "bello":    dict(t=1, jw=8,  cw=3, chin=45),   # $20.000: casi de frente, cara larga
}

def portrait_hd(im, d, x0, y0, look, dark, light, mid):
    """Busto estilizado a 128x64 (caja de 48x60). Cada cara tiene su giro, mandibula y rasgos propios."""
    cfg = LOOKS[look]
    t, jw, cw, chin = cfg["t"], cfg["jw"], cfg["cw"], cfg["chin"]
    skin = mix(light, (255, 255, 255), 0.35)
    shade = mix(skin, dark, 0.38)
    deep = mix(skin, dark, 0.65)
    gray = mix(dark, light, 0.55)
    X = lambda v: int(round(x0 + v))
    Y = lambda v: int(round(y0 + v))
    cx = 24 - t * 0.5            # centro de la cabeza (se corre al girar)
    fx = 24 - t * 1.3            # centro de los rasgos (giran mas que el craneo)
    bx = 24 + t * 0.8            # el cuerpo gira al lado contrario
    # --- ropa: abrigo oscuro, camisa y solapas
    d.polygon([(X(bx-24), Y(60)), (X(bx+23), Y(60)), (X(bx+20), Y(42)), (X(bx+12), Y(37)), (X(bx-12), Y(37)), (X(bx-21), Y(42))], fill=dark)
    d.polygon([(X(bx-9), Y(37)), (X(bx+8), Y(37)), (X(bx+5), Y(52)), (X(bx), Y(58)), (X(bx-5), Y(52))], fill=light)
    d.line([X(bx), Y(45), X(bx), Y(58)], fill=shade)
    d.polygon([(X(bx-14), Y(36)), (X(bx-7), Y(36)), (X(bx-2), Y(50)), (X(bx-10), Y(46))], fill=dark)
    d.polygon([(X(bx+13), Y(36)), (X(bx+6), Y(36)), (X(bx+1), Y(50)), (X(bx+9), Y(46))], fill=dark)
    if look in ("bigote", "bello"):                      # botones / cuello alto
        for yy in (47, 53):
            d.rectangle([X(bx-9), Y(yy), X(bx-8), Y(yy)], fill=light); d.rectangle([X(bx+8), Y(yy), X(bx+9), Y(yy)], fill=light)
    # cuello
    d.rectangle([X(cx-6), Y(30), X(cx+6), Y(40)], fill=shade)
    # --- cabeza: craneo + mandibula, dibujada en una mascara para poder sombrear
    L = lambda w: w * (1 - 0.07 * t)                     # lado lejano (izquierda) mas angosto
    mask = Image.new("L", (48, 60), 0)
    md = ImageDraw.Draw(mask)
    md.ellipse([cx - L(12), 4, cx + 12, 28], fill=255)
    md.polygon([(cx - L(12), 16), (cx + 12, 16), (cx + jw + 2, 27), (cx + jw, 34), (cx + cw, chin), (cx - cw, chin), (cx - L(jw), 34), (cx - L(jw + 2), 27)], fill=255)
    md.rectangle([cx + 11, 18, cx + 14, 28], fill=255)  # oreja cercana
    if t < 3:
        md.rectangle([cx - L(14), 19, cx - L(11), 27], fill=255)   # oreja lejana (solo si gira poco)
    skin_layer = Image.new("RGBA", (48, 60), skin + (255,))
    im.paste(skin_layer, (x0, y0), mask)
    shade_mask = mask.copy()
    ImageDraw.Draw(shade_mask).rectangle([0, 0, int(fx + 9), 60], fill=0)       # sombra a la derecha
    im.paste(Image.new("RGBA", (48, 60), shade + (255,)), (x0, y0), shade_mask)
    px = shade_mask.load()
    for yy in range(60):                                                          # rayado de grabado
        for xx in range(48):
            if px[xx, yy] and (xx + yy) % 4 == 0 and yy > 14 and xx > fx + 10:
                d.point((x0 + xx, y0 + yy), fill=deep)
    # --- pelo
    if look == "bigote":          # abundante, peinado hacia atras
        d.pieslice([X(cx-14), Y(-1), X(cx+14), Y(24)], 180, 360, fill=dark)
        d.rectangle([X(cx-14), Y(10), X(cx-10), Y(21)], fill=dark); d.rectangle([X(cx+10), Y(10), X(cx+14), Y(21)], fill=dark)
        d.polygon([(X(cx-8), Y(9)), (X(cx+10), Y(9)), (X(cx+7), Y(14)), (X(cx-5), Y(14))], fill=skin)
    elif look == "patillas":      # pelo alborotado hacia arriba y patillas largas
        d.pieslice([X(cx-14), Y(-1), X(cx+14), Y(24)], 180, 360, fill=dark)
        for k in range(6):
            d.polygon([(X(cx-13 + k * 5), Y(8)), (X(cx-11 + k * 5 - 1), Y(-2)), (X(cx-9 + k * 5), Y(8))], fill=dark)
        d.rectangle([X(cx-13), Y(11), X(cx-9), Y(31)], fill=dark); d.rectangle([X(cx+9), Y(11), X(cx+13), Y(31)], fill=dark)
    elif look == "moño":          # canoso, raya al medio, recogido
        d.pieslice([X(cx-15), Y(-1), X(cx+15), Y(26)], 180, 360, fill=gray)
        d.rectangle([X(cx-15), Y(10), X(cx-9), Y(30)], fill=gray); d.rectangle([X(cx+9), Y(10), X(cx+15), Y(30)], fill=gray)
        d.line([X(cx), Y(1), X(cx), Y(12)], fill=shade)
        d.polygon([(X(cx-10), Y(8)), (X(cx-1), Y(13)), (X(cx-1), Y(8))], fill=skin); d.polygon([(X(cx+10), Y(8)), (X(cx+1), Y(13)), (X(cx+1), Y(8))], fill=skin)
        d.rectangle([X(fx-9), Y(25), X(fx-6), Y(25)], fill=shade); d.rectangle([X(fx+6), Y(25), X(fx+9), Y(25)], fill=shade)
    elif look == "barba":         # entradas profundas
        d.pieslice([X(cx-12), Y(2), X(cx+12), Y(20)], 180, 360, fill=dark)
        d.polygon([(X(cx-9), Y(12)), (X(cx+9), Y(12)), (X(cx+6), Y(7)), (X(cx-6), Y(7))], fill=skin)
        d.rectangle([X(cx-12), Y(10), X(cx-9), Y(21)], fill=dark); d.rectangle([X(cx+9), Y(10), X(cx+12), Y(21)], fill=dark)
    else:                         # "bello": frente alta, canas a los lados
        d.pieslice([X(cx-12), Y(3), X(cx+12), Y(17)], 190, 350, fill=gray)
        d.rectangle([X(cx-14), Y(11), X(cx-10), Y(25)], fill=gray); d.rectangle([X(cx+10), Y(11), X(cx+14), Y(25)], fill=gray)
    # --- cejas, ojos (el lejano algo mas angosto), nariz, boca
    white = mix(skin, (255, 255, 255), 0.65)
    def eye(ex, ey, w, outer):
        """Ojo almendrado: parpado oscuro, blanco, iris mirando al frente y sombra de la cuenca."""
        h = w // 2
        d.rectangle([X(ex - h), Y(ey - 1), X(ex + h), Y(ey - 1)], fill=shade)                 # cuenca bajo la ceja
        d.rectangle([X(ex - h), Y(ey), X(ex + h), Y(ey)], fill=dark)                           # parpado superior
        d.point((X(ex + outer * (h + 1)), Y(ey + 1)), fill=dark)                              # esquina externa
        d.rectangle([X(ex - h + 1), Y(ey + 1), X(ex + h - 1), Y(ey + 2)], fill=white)         # blanco
        ix = ex - (1 if t >= 3 else 0)                                                         # el iris sigue el giro de la cabeza
        d.rectangle([X(ix - 1), Y(ey + 1), X(ix), Y(ey + 2)], fill=dark)                       # iris/pupila
        d.rectangle([X(ex - h + 1), Y(ey + 3), X(ex + h - 1), Y(ey + 3)], fill=shade)         # parpado inferior
    gap = 5 if t < 3 else 4
    eye(fx - gap - 1, 21, 6 if t < 3 else 5, -1)          # ojo lejano (izquierda)
    eye(fx + gap + 1, 21, 6, 1)                            # ojo cercano (derecha)
    # cejas: gruesas, con el extremo interno mas bajo
    for ex, sgn, w in ((fx - gap - 1, -1, 7 if t < 3 else 6), (fx + gap + 1, 1, 7)):
        for k in range(w):
            xx = ex + sgn * (k - w // 2 + 1) * -1 if False else ex - w // 2 + k
            inner = (k >= w // 2) if sgn == -1 else (k < w // 2)
            d.rectangle([X(xx), Y(17 if inner is False else 18), X(xx), Y(18 if inner is False else 19)], fill=dark)
    tipx = fx - t * 0.5
    d.line([X(fx), Y(21), X(tipx), Y(30)], fill=shade)                              # caballete
    d.rectangle([X(tipx-2), Y(30), X(tipx+3), Y(31)], fill=deep)                    # punta y fosas
    d.point((X(tipx+3), Y(29)), fill=deep)
    my = 37 if look != "bello" else 40
    mc = fx - t * 0.3
    d.rectangle([X(mc-4), Y(my), X(mc+4), Y(my)], fill=deep)
    d.rectangle([X(mc-2), Y(my+1), X(mc+2), Y(my+1)], fill=shade)
    # --- vello facial
    if look == "bigote":
        d.polygon([(X(mc-8), Y(35)), (X(mc+8), Y(35)), (X(mc+10), Y(38)), (X(mc+5), Y(37)), (X(mc), Y(36)), (X(mc-5), Y(37)), (X(mc-10), Y(38))], fill=dark)
    elif look == "barba":
        d.polygon([(X(cx-12), Y(27)), (X(cx-8), Y(31)), (X(cx+9), Y(31)), (X(cx+12), Y(27)), (X(cx+jw), Y(38)), (X(cx+cw), Y(chin+6)), (X(cx-cw), Y(chin+6)), (X(cx-L(jw)), Y(38))], fill=dark)
        d.polygon([(X(mc-8), Y(33)), (X(mc+8), Y(33)), (X(mc+10), Y(36)), (X(mc), Y(35)), (X(mc-10), Y(36))], fill=mix(dark, (0, 0, 0), 0.25))
        d.rectangle([X(mc-3), Y(my), X(mc+3), Y(my+1)], fill=deep)
        for k in range(-10, 11, 3):
            d.line([X(cx+k), Y(40), X(cx+k-1), Y(chin+3)], fill=mix(dark, skin, 0.22))
    elif look == "patillas":
        d.rectangle([X(cx-12), Y(26), X(cx-9), Y(36)], fill=dark); d.rectangle([X(cx+9), Y(26), X(cx+12), Y(36)], fill=dark)
    elif look == "bello":
        d.line([X(fx-8), Y(26), X(fx-5), Y(32)], fill=shade); d.line([X(fx+8), Y(26), X(fx+5), Y(32)], fill=shade)
        d.line([X(mc-6), Y(my-1), X(mc-8), Y(my+3)], fill=shade); d.line([X(mc+6), Y(my-1), X(mc+8), Y(my+3)], fill=shade)
    d.rectangle([X(fx-5), Y(11), X(fx+3), Y(12)], fill=mix(skin, (255, 255, 255), 0.4))   # luz en la frente

def small_text(d, x, y, w, col):
    # "MIL / PESOS" como marcas de texto en miniatura
    for row in range(2):
        xx = x
        for k in range(w // 2):
            if (k + row) % 5 != 4:
                d.rectangle([xx, y + row * 4, xx, y + row * 4 + 2], fill=col)
            xx += 2

def note(value):
    p = NOTES[value]
    base, light, dark, mid = p["base"], p["light"], p["dark"], p["mid"]
    im = Image.new("RGBA", (64, 32), dark + (255,))
    d = ImageDraw.Draw(im)
    d.rectangle([1, 1, 62, 30], fill=base)
    # franjas diagonales arriba y abajo, banda central clara
    for y in range(1, 31):
        for x in range(1, 63):
            if y <= 6 or y >= 24:
                if (x + y) % 4 == 0:
                    d.point((x, y), fill=tuple(max(0, c - 22) for c in base))
    d.rectangle([1, 8, 62, 22], fill=light)
    for x in range(2, 62, 3):
        d.point((x, 7), fill=tuple(max(0, c - 22) for c in base))
    # rosetón detrás del retrato, a la izquierda del centro
    rosette(d, 17, 19, mid, dark)
    # numero grande arriba a la izquierda
    digits(d, str(value), 2, 3, dark, 2)
    # texto pequeño "MIL PESOS" arriba a la derecha
    small_text(d, 52, 3, 10, dark)
    # antú (solo billetes de polímero/menores) y firmas (garabatos) a la izquierda
    if value <= 5000:
        antu(d, 3, 22, mid if value != 1000 else (64, 120, 70), dark)
    d.line([4, 14, 8, 12], fill=dark); d.line([8, 12, 11, 15], fill=dark); d.line([5, 17, 10, 18], fill=dark)
    # "BANCO CENTRAL DE CHILE" como linea de texto en miniatura abajo
    for x in range(3, 30, 2):
        d.rectangle([x, 29, x, 29], fill=dark)
    # --- capa de detalle a 128x64: retrato, ventana y numero inferior
    im = im.resize((128, 64), Image.NEAREST)
    d = ImageDraw.Draw(im)
    portrait_hd(im, d, 68, 4, p["look"], dark, light, mid)
    d.rectangle([112, 20, 123, 41], fill=(244, 244, 240, 255), outline=light)           # ventana
    d.ellipse([115, 24, 120, 30], fill=light); d.rectangle([114, 32, 121, 39], fill=light)
    s = str(value)
    w = len(s) * 7
    digits(d, s, 123 - w, 49, dark, 2, light)
    return im

def icon(value):
    p = NOTES[value]
    base, light, dark, mid = p["base"], p["light"], p["dark"], p["mid"]
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle([0, 3, 15, 12], fill=dark + (255,))
    d.rectangle([1, 4, 14, 11], fill=base + (255,))
    d.rectangle([1, 6, 14, 9], fill=light + (255,))
    digits(d, str(value // 1000), 2, 5, dark, 1)
    d.ellipse([9, 4, 13, 10], fill=tuple(min(255, c + 70) for c in mid) + (255,), outline=dark + (255,))
    d.rectangle([10, 8, 12, 10], fill=dark + (255,))
    return im

def bundle(value):
    """Icono 16x16: pila de billetes en perspectiva con su banda de papel."""
    p = NOTES[value]
    base, light, dark, mid = p["base"], p["light"], p["dark"], p["mid"]
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # cara superior (el billete de arriba) en paralelogramo
    for r in range(5):
        d.line([3 + (4 - r), 3 + r, 14 - r, 3 + r], fill=(base if r % 2 == 0 else light) + (255,))
    d.line([7, 3, 14, 3], fill=dark + (255,))
    # canto frontal: hojas apiladas
    for i in range(5):
        y = 8 + i
        col = (236, 236, 226) if i % 2 == 0 else tuple(int(c * 0.55 + 120) for c in base)
        d.line([2, y, 11, y], fill=col + (255,))
        d.point((1, y), fill=dark + (255,))
        d.point((12, y), fill=dark + (255,))
    d.line([1, 13, 12, 13], fill=dark + (255,))
    # canto lateral
    for i in range(5):
        d.line([12 + (1 if i < 4 else 0), 8 + i - 4 if i > 0 else 8, 13, 8 + i - 1], fill=tuple(int(c * 0.6) for c in base) + (255,))
    # banda de papel
    d.rectangle([6, 4, 8, 13], fill=(236, 220, 176, 255), outline=(150, 128, 80, 255))
    return im

def coin_world():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse([4, 4, 11, 11], fill=(214, 170, 60, 255), outline=(120, 86, 20, 255))
    d.rectangle([6, 6, 8, 7], fill=(250, 226, 130, 255))
    return im

if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else None
    values = list(NOTES)
    S = 5
    cw, ch = 64 * S + 20, 32 * S + 16
    sheet = Image.new("RGBA", (2 * cw + 20, 3 * ch + 20 + 120), (58, 60, 66, 255))
    for i, v in enumerate(values):
        x, y = 20 + (i % 2) * cw, 16 + (i // 2) * ch
        sheet.paste(note(v).resize((64 * S, 32 * S), Image.NEAREST), (x, y))
    y0 = 3 * ch + 30
    for i, v in enumerate(values):
        x = 20 + i * 130
        sheet.paste(icon(v).resize((48, 48), Image.NEAREST), (x, y0))
        sheet.paste(bundle(v).resize((48, 48), Image.NEAREST), (x + 56, y0))
    sheet.save("/home/claude/prev/billetes_preview_v3.png")
    if out:
        os.makedirs(out, exist_ok=True)
        for v in values:
            note(v).save(f"{out}/note_{v}.png"); icon(v).save(f"{out}/item_note_{v}.png"); bundle(v).save(f"{out}/bundle_{v}.png")
        coin_world().save(f"{out}/coin_world.png")
    print("ok")


# ---------------------------------------------------------------------------------------------
# Salida al mod: texturas, modelos, estados de bloque, tabla de botin y nombres
# Uso: python3 -I tools/gen_money.py --mod
import json

def _wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)

def bundle_top(value):
    """Cara superior: el billete de arriba, reducido (64x32)."""
    return note(value).convert("RGBA").resize((64, 32), Image.LANCZOS)

def bundle_side(value):
    """Canto de una pila de billetes: hojas finas de papel con el tinte del billete."""
    p = NOTES[value]
    base, dark = p["base"], p["dark"]
    im = Image.new("RGBA", (16, 16), dark + (255,))
    d = ImageDraw.Draw(im)
    for y in range(16):
        k = y % 4
        if k == 0: col = (238, 238, 228)
        elif k == 1: col = tuple(int(c * 0.45 + 130) for c in base)
        elif k == 2: col = (226, 226, 214)
        else: col = tuple(int(c * 0.8) for c in base)
        d.line([0, y, 15, y], fill=col + (255,))
    return im

def bundle_band(value):
    p = NOTES[value]
    im = Image.new("RGBA", (16, 16), (236, 220, 176, 255))
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, 15, 15], outline=(150, 128, 80, 255))
    d.line([0, 4, 15, 4], fill=(205, 184, 130, 255)); d.line([0, 11, 15, 11], fill=(205, 184, 130, 255))
    digits(d, str(value // 1000), 5, 5, p["dark"], 1)
    return im

def bundle_model(f):
    def face(tex, uv): return {"uv": uv, "texture": tex}
    return {
        "textures": {"top": f"lapobla:block/{f}_top", "side": f"lapobla:block/{f}_side", "band": f"lapobla:block/{f}_band", "particle": f"lapobla:block/{f}_side"},
        "elements": [
            {"from": [2, 0, 4], "to": [14, 5, 10], "faces": {
                "up": face("#top", [0, 0, 16, 8]), "down": face("#side", [0, 0, 16, 8]),
                "north": face("#side", [0, 0, 16, 5]), "south": face("#side", [0, 0, 16, 5]),
                "east": face("#side", [0, 0, 8, 5]), "west": face("#side", [0, 0, 8, 5])}},
            {"from": [6.5, 0, 3.8], "to": [9.5, 5.2, 10.2], "faces": {
                "up": face("#band", [0, 0, 16, 16]), "down": face("#band", [0, 0, 16, 16]),
                "north": face("#band", [0, 0, 16, 16]), "south": face("#band", [0, 0, 16, 16])}}]}

def write_mod(root):
    tex = os.path.join(root, "assets", "lapobla", "textures")
    mod = os.path.join(root, "assets", "lapobla", "models")
    os.makedirs(tex + "/block", exist_ok=True); os.makedirs(tex + "/item", exist_ok=True)
    es, en = {}, {}
    for v in NOTES:
        n = f"billete_{v}"; f = f"fajo_{v}"
        # billete suelto: textura cuadrada de 128x128 con el billete (128x64) en la mitad de arriba
        sheet = Image.new("RGBA", (128, 128), (0, 0, 0, 0)); sheet.paste(note(v), (0, 0))
        sheet.save(f"{tex}/block/{n}.png")
        icon(v).save(f"{tex}/item/{n}.png")
        bundle(v).save(f"{tex}/item/{f}.png")
        bundle_top(v).save(f"{tex}/block/{f}_top.png"); bundle_side(v).save(f"{tex}/block/{f}_side.png"); bundle_band(v).save(f"{tex}/block/{f}_band.png")
        # modelos de bloque
        _wj(f"{mod}/block/{n}.json", {
            "textures": {"note": f"lapobla:block/{n}", "particle": f"lapobla:block/{n}"},
            "elements": [{"from": [2, 0, 5], "to": [14, 0.5, 11], "faces": {
                "up": {"uv": [0, 0, 16, 8], "texture": "#note"},
                "north": {"uv": [0, 0, 16, 1], "texture": "#note"}, "south": {"uv": [0, 0, 16, 1], "texture": "#note"},
                "east": {"uv": [0, 0, 8, 1], "texture": "#note"}, "west": {"uv": [0, 0, 8, 1], "texture": "#note"}}}]})
        _wj(f"{mod}/block/{f}.json", bundle_model(f))
        _wj(f"{mod}/item/{n}.json", {
            "textures": {"note": f"lapobla:block/{n}", "particle": f"lapobla:block/{n}"},
            "elements": [{"from": [0, 4, 7.5], "to": [16, 12, 8.5], "faces": {
                "north": {"uv": [0, 0, 16, 8], "texture": "#note"}, "south": {"uv": [16, 0, 0, 8], "texture": "#note"}}}],
            "display": {
                "gui": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
                "ground": {"rotation": [90, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
                "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]},
                "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
                "firstperson_righthand": {"rotation": [0, -90, 0], "translation": [1, 2, 0], "scale": [0.8, 0.8, 0.8]}}})
        _wj(f"{mod}/item/{f}.json", {"parent": f"lapobla:block/{f}", "display": {
            "gui": {"rotation": [30, 225, 0], "scale": [1.4, 1.4, 1.4]},
            "ground": {"scale": [0.5, 0.5, 0.5]}, "fixed": {"scale": [1.2, 1.2, 1.2]},
            "thirdperson_righthand": {"scale": [0.5, 0.5, 0.5]}, "firstperson_righthand": {"scale": [0.6, 0.6, 0.6]}}})
        for nm in (n, f):
            variants = {f"facing={fc}": ({"model": f"lapobla:block/{nm}", "y": y} if y else {"model": f"lapobla:block/{nm}"})
                        for fc, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}
            _wj(f"{root}/assets/lapobla/blockstates/{nm}.json", {"variants": variants})
            _wj(f"{root}/data/lapobla/loot_tables/blocks/{nm}.json", {"type": "minecraft:block", "pools": [{
                "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"lapobla:{nm}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        pesos = f"{v:,}".replace(",", ".")
        es[f"block.lapobla.{n}"] = es[f"item.lapobla.{n}"] = f"Billete de {pesos} pesos"
        es[f"block.lapobla.{f}"] = es[f"item.lapobla.{f}"] = f"Fajo de 10 billetes de {pesos} pesos"
        en[f"block.lapobla.{n}"] = en[f"item.lapobla.{n}"] = f"{pesos} peso banknote"
        en[f"block.lapobla.{f}"] = en[f"item.lapobla.{f}"] = f"Bundle of 10 {pesos} peso banknotes"
    # unir con los nombres que ya existen
    for lang, extra in (("es_cl", es), ("es_es", es), ("en_us", en)):
        path = f"{root}/assets/lapobla/lang/{lang}.json"
        cur = json.load(open(path, encoding="utf-8")) if os.path.exists(path) else {}
        cur.update(extra)
        _wj(path, cur)

if "--mod" in sys.argv:
    write_mod(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources"))
    print("recursos escritos")
