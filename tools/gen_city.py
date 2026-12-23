"""Genera TODO el contenido de ciudad de La Pobla: texturas, modelos, blockstates, tablas de botin,
nombres y el catalogo `data/lapobla/city/blocks.json` que lee el mod para registrar los bloques.
Uso: python3 -I tools/gen_city.py
Para agregar un bloque basta con sumarlo a las listas de abajo y volver a correr el script."""
import json, os, random
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "lapobla")
TEX = os.path.join(ASSETS, "textures", "block")
MOD = os.path.join(ASSETS, "models")
STATES = os.path.join(ASSETS, "blockstates")
LOOT = os.path.join(ROOT, "data", "lapobla", "loot_tables", "blocks")
CITY = os.path.join(ROOT, "data", "lapobla", "city")
for d in (TEX, MOD + "/block", MOD + "/item", STATES, LOOT, CITY, os.path.join(ASSETS, "lang"),
          os.path.join(ROOT, "data", "minecraft", "tags", "blocks", "mineable")):
    os.makedirs(d, exist_ok=True)


def wj(path, obj):
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


# ------------------------------------------------------------------------------ colores
ASF = (70, 72, 78)
YEL = (236, 192, 40)
WHT = (236, 236, 230)
RED = (200, 36, 36)
BLU = (24, 80, 170)
GRN = (22, 120, 70)
CONC = (176, 176, 170)
FLUO = (200, 226, 40)        # amarillo verdoso fluorescente de las señales de advertencia chilenas
BLK = (24, 24, 28)


def jitter(c, rnd, v):
    d = rnd.randint(-v, v)
    return tuple(max(0, min(255, x + d)) for x in c)


def noise_img(base, v=8, seed=1, size=16):
    rnd = random.Random(seed)
    im = Image.new("RGBA", (size, size), base + (255,))
    px = im.load()
    for y in range(size):
        for x in range(size):
            px[x, y] = jitter(base, rnd, v) + (255,)
    return im


def crack(im, seed, color=(30, 30, 34), n=2, length=14):
    rnd = random.Random(seed)
    d = ImageDraw.Draw(im)
    w, h = im.size
    for _ in range(n):
        x, y = rnd.randint(2, w - 3), rnd.randint(0, 3)
        for _ in range(length):
            d.point((x, y), fill=color + (255,))
            x = max(0, min(w - 1, x + rnd.choice((-1, 0, 0, 1))))
            y += 1
            if y >= h:
                break


def save(name, im):
    im.save(os.path.join(TEX, name + ".png"))


# ------------------------------------------------------------------------- texturas suelo
def asfalto(seed=1):
    return noise_img(ASF, 7, seed)


def mk_ground():
    save("asfalto", asfalto(1))
    im = asfalto(2); crack(im, 11, n=2); crack(im, 12, n=1, length=9); save("asfalto_grieta", im)
    im = noise_img((92, 94, 100), 10, 3)
    d = ImageDraw.Draw(im)
    for _ in range(14):
        x, y = random.Random(_).randint(0, 13), random.Random(_ + 40).randint(0, 13)
        d.rectangle([x, y, x + 2, y + 1], fill=(78, 80, 86, 255))
    save("asfalto_gastado", im)
    im = asfalto(4); d = ImageDraw.Draw(im)
    d.rectangle([3, 4, 12, 11], fill=(52, 54, 58, 255), outline=(40, 40, 44, 255)); save("asfalto_parche", im)

    def lines(name, fn, seed):
        im = asfalto(seed); fn(ImageDraw.Draw(im)); save(name, im)
    lines("linea_amarilla_doble", lambda d: (d.rectangle([6, 0, 6, 15], fill=YEL + (255,)), d.rectangle([9, 0, 9, 15], fill=YEL + (255,))), 5)
    lines("linea_amarilla_simple", lambda d: d.rectangle([7, 0, 8, 15], fill=YEL + (255,)), 6)
    lines("linea_blanca_borde", lambda d: d.rectangle([13, 0, 14, 15], fill=WHT + (255,)), 7)
    lines("linea_blanca_discontinua", lambda d: (d.rectangle([7, 1, 8, 6], fill=WHT + (255,)), d.rectangle([7, 9, 8, 14], fill=WHT + (255,))), 8)

    def cebra(d):
        for x0 in (0, 4, 8, 12):
            d.rectangle([x0, 0, x0 + 2, 15], fill=WHT + (255,))
    lines("paso_cebra", cebra, 9)
    lines("linea_pare", lambda d: d.rectangle([0, 6, 15, 9], fill=WHT + (255,)), 10)

    def flecha(d):
        d.rectangle([7, 7, 8, 15], fill=WHT + (255,))
        d.polygon([(7.5, 1), (3, 8), (12, 8)], fill=WHT + (255,))
    lines("flecha_recta", flecha, 13)
    # resalto (lomo de toro)
    im = Image.new("RGBA", (16, 16), YEL + (255,)); d = ImageDraw.Draw(im)
    for k in range(-16, 16, 8):
        d.polygon([(k, 0), (k + 4, 0), (k + 20, 16), (k + 16, 16)], fill=BLK + (255,))
    save("lomo_toro", im)
    # tapas
    im = asfalto(14); d = ImageDraw.Draw(im)
    d.ellipse([1, 1, 14, 14], fill=(52, 52, 56, 255), outline=(30, 30, 34, 255))
    d.ellipse([3, 3, 12, 12], outline=(92, 92, 98, 255))
    d.line([3, 8, 12, 8], fill=(92, 92, 98, 255)); d.line([8, 3, 8, 12], fill=(92, 92, 98, 255))
    save("tapa_alcantarilla", im)
    im = asfalto(15); d = ImageDraw.Draw(im)
    d.rectangle([2, 3, 13, 12], fill=(30, 30, 34, 255), outline=(80, 80, 86, 255))
    for x in range(4, 13, 2):
        d.line([x, 4, x, 11], fill=(96, 96, 102, 255))
    save("sumidero", im)
    # pisos de los huecos
    im = noise_img((34, 30, 28), 6, 16); crack(im, 17, color=(18, 16, 16), n=2, length=8); save("hoyo", im)
    im = noise_img((56, 74, 92), 8, 18); ImageDraw.Draw(im).rectangle([3, 3, 7, 4], fill=(110, 140, 168, 255)); save("agua_bache", im)
    im = noise_img((98, 74, 50), 12, 19); d = ImageDraw.Draw(im)
    for i in range(10):
        r = random.Random(i + 70); x, y = r.randint(0, 14), r.randint(0, 14)
        d.rectangle([x, y, x + 1, y + 1], fill=(120, 120, 116, 255))
    save("tierra", im)
    im = noise_img((128, 126, 120), 22, 20); save("escombro", im)


def mk_sidewalk():
    # vereda: baldosas de 8x8 con juntas
    im = noise_img(CONC, 5, 30); d = ImageDraw.Draw(im)
    d.line([0, 7, 15, 7], fill=(128, 128, 124, 255)); d.line([7, 0, 7, 15], fill=(128, 128, 124, 255))
    d.line([0, 15, 15, 15], fill=(128, 128, 124, 255)); d.line([15, 0, 15, 15], fill=(128, 128, 124, 255))
    save("vereda", im)
    save("vereda_lado", noise_img((158, 158, 152), 6, 31))
    im = noise_img(CONC, 5, 32); d = ImageDraw.Draw(im)
    d.line([0, 7, 15, 7], fill=(128, 128, 124, 255)); d.line([7, 0, 7, 15], fill=(128, 128, 124, 255))
    crack(im, 33, n=2, length=12); d.polygon([(9, 9), (13, 9), (13, 13), (10, 14)], fill=(104, 84, 62, 255))
    save("vereda_rota", im)
    im = noise_img(YEL, 8, 34); d = ImageDraw.Draw(im)
    for yy in range(2, 16, 4):
        for xx in range(2, 16, 4):
            d.rectangle([xx, yy, xx + 1, yy + 1], fill=(190, 150, 20, 255))
    save("podotactil", im)
    im = noise_img((190, 190, 184), 5, 35)
    ImageDraw.Draw(im).line([0, 0, 15, 0], fill=(150, 150, 146, 255))
    save("solera", im)
    save("solera_lado", noise_img((170, 170, 164), 5, 36))


# ----------------------------------------------------------------------------- tipografia
FONT = {
    "A": (".#.", "#.#", "###", "#.#", "#.#"), "B": ("##.", "#.#", "##.", "#.#", "##."),
    "C": (".##", "#..", "#..", "#..", ".##"), "D": ("##.", "#.#", "#.#", "#.#", "##."),
    "E": ("###", "#..", "##.", "#..", "###"), "F": ("###", "#..", "##.", "#..", "#.."),
    "G": (".##", "#..", "#.#", "#.#", ".##"), "H": ("#.#", "#.#", "###", "#.#", "#.#"),
    "I": ("###", ".#.", ".#.", ".#.", "###"), "J": ("..#", "..#", "..#", "#.#", ".#."),
    "K": ("#.#", "#.#", "##.", "#.#", "#.#"), "L": ("#..", "#..", "#..", "#..", "###"),
    "M": ("#.#", "###", "###", "#.#", "#.#"), "N": ("##.", "#.#", "#.#", "#.#", "#.#"),
    "O": (".#.", "#.#", "#.#", "#.#", ".#."), "P": ("##.", "#.#", "##.", "#..", "#.."),
    "Q": (".#.", "#.#", "#.#", "###", "..#"), "R": ("##.", "#.#", "##.", "#.#", "#.#"),
    "S": (".##", "#..", ".#.", "..#", "##."), "T": ("###", ".#.", ".#.", ".#.", ".#."),
    "U": ("#.#", "#.#", "#.#", "#.#", "###"), "V": ("#.#", "#.#", "#.#", "#.#", ".#."),
    "W": ("#.#", "#.#", "###", "###", "#.#"), "X": ("#.#", "#.#", ".#.", "#.#", "#.#"),
    "Y": ("#.#", "#.#", ".#.", ".#.", ".#."), "Z": ("###", "..#", ".#.", "#..", "###"),
    "0": ("###", "#.#", "#.#", "#.#", "###"), "1": (".#.", "##.", ".#.", ".#.", "###"),
    "2": ("###", "..#", "###", "#..", "###"), "3": ("###", "..#", "###", "..#", "###"),
    "4": ("#.#", "#.#", "###", "..#", "..#"), "5": ("###", "#..", "###", "..#", "###"),
    "6": ("###", "#..", "###", "#.#", "###"), "7": ("###", "..#", "..#", "..#", "..#"),
    "8": ("###", "#.#", "###", "#.#", "###"), "9": ("###", "#.#", "###", "..#", "###"),
    "-": ("...", "...", "###", "...", "..."), " ": ("...", "...", "...", "...", "..."),
}


def text_w(txt, s):
    return len(txt) * 4 * s - s


def draw_text(d, cx, cy, txt, s, col):
    """Texto centrado en (cx, cy)."""
    x = cx - text_w(txt, s) // 2
    y = cy - (5 * s) // 2
    for ch in txt:
        g = FONT.get(ch, FONT[" "])
        for r, row in enumerate(g):
            for c, v in enumerate(row):
                if v == "#":
                    d.rectangle([x + c * s, y + r * s, x + c * s + s - 1, y + r * s + s - 1], fill=col + (255,))
        x += 4 * s


def fit_text(d, cx, cy, txt, maxw, col, smax=3):
    s = smax
    while s > 1 and text_w(txt, s) > maxw:
        s -= 1
    draw_text(d, cx, cy, txt, s, col)


# ------------------------------------------------------------------------- señales (64x64)
def canvas():
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    return im, ImageDraw.Draw(im)


def octagon(d, cx, cy, r, fill, outline=None):
    k = r * 0.4142
    pts = [(cx - k, cy - r), (cx + k, cy - r), (cx + r, cy - k), (cx + r, cy + k),
           (cx + k, cy + r), (cx - k, cy + r), (cx - r, cy + k), (cx - r, cy - k)]
    d.polygon(pts, fill=fill + (255,), outline=(outline + (255,)) if outline else None)


def sign_pare():
    im, d = canvas(); octagon(d, 32, 32, 31, WHT); octagon(d, 32, 32, 28, RED)
    fit_text(d, 32, 33, "PARE", 44, WHT, 3); return im


def sign_ceda():
    im, d = canvas()
    d.polygon([(2, 6), (61, 6), (32, 60)], fill=RED + (255,))
    d.polygon([(10, 12), (53, 12), (32, 50)], fill=WHT + (255,))
    fit_text(d, 32, 21, "CEDA", 26, BLK, 2)
    return im


def sign_vel(n):
    im, d = canvas(); d.ellipse([1, 1, 62, 62], fill=RED + (255,)); d.ellipse([9, 9, 54, 54], fill=WHT + (255,))
    fit_text(d, 32, 32, str(n), 36, BLK, 3); return im


def sign_no_estacionar():
    im, d = canvas(); d.ellipse([1, 1, 62, 62], fill=RED + (255,)); d.ellipse([9, 9, 54, 54], fill=BLU + (255,))
    fit_text(d, 32, 32, "E", 20, WHT, 4)
    d.line([14, 50, 50, 14], fill=RED + (255,), width=6); return im


def sign_no_entrar():
    im, d = canvas(); d.ellipse([1, 1, 62, 62], fill=RED + (255,)); d.rectangle([12, 26, 51, 37], fill=WHT + (255,)); return im


def sign_no_u():
    im, d = canvas(); d.ellipse([1, 1, 62, 62], fill=RED + (255,)); d.ellipse([9, 9, 54, 54], fill=WHT + (255,))
    d.rectangle([22, 22, 26, 44], fill=BLK + (255,)); d.rectangle([38, 22, 42, 44], fill=BLK + (255,))
    d.rectangle([22, 40, 42, 44], fill=BLK + (255,)); d.polygon([(18, 22), (30, 22), (24, 14)], fill=BLK + (255,))
    d.line([14, 50, 50, 14], fill=RED + (255,), width=6); return im


def square(col, border=WHT):
    im, d = canvas(); d.rectangle([1, 1, 62, 62], fill=border + (255,)); d.rectangle([4, 4, 59, 59], fill=col + (255,)); return im, d


def sign_estacionamiento():
    im, d = square(BLU); fit_text(d, 32, 32, "E", 40, WHT, 7); return im


def sign_paradero():
    im, d = square(BLU)
    d.rectangle([14, 16, 49, 38], fill=WHT + (255,)); d.rectangle([17, 19, 46, 27], fill=BLU + (255,))
    d.ellipse([18, 36, 26, 44], fill=WHT + (255,)); d.ellipse([38, 36, 46, 44], fill=WHT + (255,))
    fit_text(d, 32, 51, "PARADA", 48, WHT, 2); return im


def sign_hospital():
    im, d = square(BLU); fit_text(d, 32, 32, "H", 40, WHT, 7); return im


def sign_sin_salida():
    im, d = square(BLU)
    d.rectangle([16, 16, 47, 25], fill=WHT + (255,)); d.rectangle([28, 16, 35, 48], fill=WHT + (255,))
    fit_text(d, 32, 54, "SIN SALIDA", 54, WHT, 1); return im


def diamond(col):
    im, d = canvas()
    d.polygon([(32, 0), (63, 31), (32, 63), (0, 31)], fill=BLK + (255,))
    d.polygon([(32, 4), (59, 31), (32, 59), (4, 31)], fill=col + (255,))
    return im, d


def person(d, x, y, s=1, col=BLK):
    d.ellipse([x - 3 * s, y - 14 * s, x + 3 * s, y - 8 * s], fill=col + (255,))
    d.rectangle([x - 2 * s, y - 7 * s, x + 2 * s, y + 3 * s], fill=col + (255,))
    d.line([x - 2 * s, y + 3 * s, x - 5 * s, y + 13 * s], fill=col + (255,), width=3 * s)
    d.line([x + 2 * s, y + 3 * s, x + 5 * s, y + 13 * s], fill=col + (255,), width=3 * s)


def sign_cruce_peatonal():
    im, d = diamond(FLUO); person(d, 32, 30, 1); return im


def sign_zona_escolar():
    im, d = diamond(FLUO); person(d, 24, 34, 1); person(d, 40, 38, 1); return im


def sign_lomo_toro():
    im, d = diamond(YEL)
    d.pieslice([14, 30, 50, 66], 180, 360, fill=BLK + (255,)); d.rectangle([12, 47, 52, 49], fill=BLK + (255,)); return im


def sign_curva():
    im, d = diamond(YEL)
    d.line([30, 50, 30, 34], fill=BLK + (255,), width=5); d.line([30, 34, 40, 22], fill=BLK + (255,), width=5)
    d.polygon([(44, 14), (46, 28), (34, 24)], fill=BLK + (255,)); return im


def arrow_circle(direction):
    im, d = canvas(); d.ellipse([1, 1, 62, 62], fill=BLU + (255,))
    if direction == "recto":
        d.rectangle([29, 26, 35, 52], fill=WHT + (255,)); d.polygon([(32, 10), (20, 28), (44, 28)], fill=WHT + (255,))
    elif direction == "derecha":
        d.rectangle([12, 29, 38, 35], fill=WHT + (255,)); d.polygon([(54, 32), (36, 20), (36, 44)], fill=WHT + (255,))
    else:
        d.rectangle([25, 29, 51, 35], fill=WHT + (255,)); d.polygon([(9, 32), (27, 20), (27, 44)], fill=WHT + (255,))
    return im


def sign_sentido():
    im, d = canvas(); d.rectangle([1, 12, 62, 51], fill=WHT + (255,), outline=BLK + (255,))
    d.rectangle([8, 28, 40, 35], fill=BLK + (255,)); d.polygon([(56, 32), (38, 18), (38, 46)], fill=BLK + (255,)); return im


def sign_calle():
    im, d = canvas(); d.rectangle([1, 12, 62, 51], fill=BLU + (255,), outline=WHT + (255,))
    fit_text(d, 32, 25, "CALLE", 52, WHT, 3); fit_text(d, 32, 42, "SIN NOMBRE", 56, WHT, 1); return im


def sign_ciclovia():
    im, d = square(BLU)
    d.ellipse([10, 30, 26, 46], outline=WHT + (255,), width=3); d.ellipse([38, 30, 54, 46], outline=WHT + (255,), width=3)
    d.line([18, 38, 30, 22], fill=WHT + (255,), width=3); d.line([30, 22, 46, 38], fill=WHT + (255,), width=3)
    d.line([30, 22, 38, 22], fill=WHT + (255,), width=3); return im


def sign_carabineros():
    im, d = canvas(); d.rectangle([1, 12, 62, 51], fill=GRN + (255,), outline=WHT + (255,))
    fit_text(d, 32, 32, "CARABINEROS", 58, WHT, 1)
    d.line([6, 20, 57, 20], fill=WHT + (255,)); d.line([6, 44, 57, 44], fill=WHT + (255,)); return im


SIGNS = [  # id, nombre, funcion
    ("senal_pare", "Señal PARE", sign_pare),
    ("senal_ceda_el_paso", "Señal Ceda el Paso", sign_ceda),
    ("senal_vel_30", "Señal Velocidad Máxima 30", lambda: sign_vel(30)),
    ("senal_vel_40", "Señal Velocidad Máxima 40", lambda: sign_vel(40)),
    ("senal_vel_50", "Señal Velocidad Máxima 50", lambda: sign_vel(50)),
    ("senal_vel_60", "Señal Velocidad Máxima 60", lambda: sign_vel(60)),
    ("senal_vel_80", "Señal Velocidad Máxima 80", lambda: sign_vel(80)),
    ("senal_vel_100", "Señal Velocidad Máxima 100", lambda: sign_vel(100)),
    ("senal_no_estacionar", "Señal Prohibido Estacionar", sign_no_estacionar),
    ("senal_no_entrar", "Señal Prohibido el Ingreso", sign_no_entrar),
    ("senal_no_virar_u", "Señal Prohibido Virar en U", sign_no_u),
    ("senal_estacionamiento", "Señal Estacionamiento", sign_estacionamiento),
    ("senal_paradero", "Señal Paradero", sign_paradero),
    ("senal_hospital", "Señal Hospital", sign_hospital),
    ("senal_sin_salida", "Señal Calle Sin Salida", sign_sin_salida),
    ("senal_cruce_peatonal", "Señal Cruce Peatonal", sign_cruce_peatonal),
    ("senal_zona_escolar", "Señal Zona Escolar", sign_zona_escolar),
    ("senal_lomo_de_toro", "Señal Lomo de Toro", sign_lomo_toro),
    ("senal_curva", "Señal Curva", sign_curva),
    ("senal_flecha_recto", "Señal Siga Recto", lambda: arrow_circle("recto")),
    ("senal_flecha_derecha", "Señal Gire a la Derecha", lambda: arrow_circle("derecha")),
    ("senal_flecha_izquierda", "Señal Gire a la Izquierda", lambda: arrow_circle("izquierda")),
    ("senal_sentido_transito", "Señal Sentido del Tránsito", sign_sentido),
    ("senal_calle", "Placa de Calle", sign_calle),
    ("senal_ciclovia", "Señal Ciclovía", sign_ciclovia),
    ("senal_carabineros", "Letrero Carabineros", sign_carabineros),
]


# ----------------------------------------------------------------- letreros de pared (64x64 sheet, 64x32 arriba)
def plaque_sheet(draw_fn):
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    top = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(top))
    im.paste(top, (0, 0)); return im


def board(bg, fg, lines, border=None, small=False):
    def fn(d):
        d.rectangle([0, 0, 63, 31], fill=(border or bg) + (255,))
        d.rectangle([2, 2, 61, 29], fill=bg + (255,))
        if len(lines) == 1:
            fit_text(d, 32, 16, lines[0], 56, fg, 3)
        else:
            fit_text(d, 32, 10, lines[0], 56, fg, 3)
            fit_text(d, 32, 23, lines[1], 56, fg, 2)
    return fn


def farmacia(d):
    d.rectangle([0, 0, 63, 31], fill=WHT + (255,), outline=GRN + (255,))
    d.rectangle([6, 10, 18, 14], fill=GRN + (255,)); d.rectangle([10, 6, 14, 18], fill=GRN + (255,))
    fit_text(d, 42, 12, "FARMACIA", 36, GRN, 1)
    d.rectangle([24, 22, 60, 24], fill=GRN + (255,))


def grafiti(seed, cols):
    def fn(d):
        rnd = random.Random(seed)
        for _ in range(9):
            c = rnd.choice(cols)
            pts = [(rnd.randint(2, 60), rnd.randint(3, 28)) for _ in range(rnd.randint(3, 5))]
            d.line(pts, fill=c + (255,), width=rnd.randint(2, 3))
        d.line([(4, 28), (58, 4)], fill=BLK + (255,), width=1)
    return fn


def afiche(seed, bg, fg):
    def fn(d):
        rnd = random.Random(seed)
        d.rectangle([14, 0, 49, 31], fill=bg + (255,), outline=BLK + (255,))
        fit_text(d, 32, 8, "CONCIERTO" if seed % 2 else "FIESTA", 32, fg, 1)
        d.ellipse([24, 12, 40, 28], fill=fg + (255,))
        for _ in range(6):
            x = rnd.randint(16, 46); d.line([x, 12, x + rnd.randint(-3, 3), 28], fill=bg + (255,))
    return fn


PLAQUES = [
    ("letrero_se_arrienda", "Letrero Se Arrienda", board(WHT, RED, ["SE", "ARRIENDA"], RED)),
    ("letrero_se_vende", "Letrero Se Vende", board(WHT, RED, ["SE", "VENDE"], RED)),
    ("letrero_abierto", "Letrero Abierto", board(GRN, WHT, ["ABIERTO"], WHT)),
    ("letrero_cerrado", "Letrero Cerrado", board(RED, WHT, ["CERRADO"], WHT)),
    ("letrero_farmacia", "Letrero Farmacia", farmacia),
    ("letrero_almacen", "Letrero Almacén", board((196, 96, 36), WHT, ["ALMACEN"], WHT)),
    ("letrero_minimarket", "Letrero Minimarket", board(BLU, YEL, ["MINIMARKET"], WHT)),
    ("letrero_botilleria", "Letrero Botillería", board((90, 24, 40), YEL, ["BOTILLERIA"], YEL)),
    ("letrero_panaderia", "Letrero Panadería", board((222, 170, 80), (110, 56, 20), ["PANADERIA"], (110, 56, 20))),
    ("letrero_carniceria", "Letrero Carnicería", board(RED, WHT, ["CARNICERIA"], WHT)),
    ("letrero_ferreteria", "Letrero Ferretería", board((60, 60, 66), YEL, ["FERRETERIA"], YEL)),
    ("letrero_peluqueria", "Letrero Peluquería", board((120, 60, 150), WHT, ["PELUQUERIA"], WHT)),
    ("letrero_verduleria", "Letrero Verdulería", board((70, 150, 50), WHT, ["VERDULERIA"], WHT)),
    ("letrero_cocineria", "Letrero Cocinería", board((230, 200, 90), (120, 30, 20), ["COCINERIA"], (120, 30, 20))),
    ("letrero_bomberos", "Letrero Bomberos", board(RED, WHT, ["BOMBEROS"], WHT)),
    ("letrero_no_pasar", "Letrero No Pasar", board(YEL, BLK, ["NO PASAR"], BLK)),
    ("grafiti_1", "Grafiti 1", grafiti(1, [(230, 60, 60), (250, 220, 40), (40, 40, 44)])),
    ("grafiti_2", "Grafiti 2", grafiti(2, [(60, 190, 230), (240, 240, 240), (230, 60, 140)])),
    ("grafiti_3", "Grafiti 3", grafiti(3, [(100, 220, 90), (40, 40, 44), (250, 140, 40)])),
    ("afiche_concierto", "Afiche de Concierto", afiche(1, (240, 220, 90), (200, 40, 80))),
    ("afiche_fiesta", "Afiche de Fiesta", afiche(2, (60, 70, 150), (250, 230, 120))),
]


# --------------------------------------------------------------------------- modelo helpers
def solid(name, col):
    Image.new("RGBA", (16, 16), col + (255,)).save(os.path.join(TEX, name + ".png"))


def mk_solids():
    solid("s_naranja", (240, 110, 30)); solid("s_blanco", (240, 240, 236)); solid("s_negro", (30, 30, 34))
    solid("s_rojo", (196, 38, 38)); solid("s_verde", (40, 140, 70)); solid("s_verde_oscuro", (26, 84, 52))
    solid("s_gris", (120, 124, 130)); solid("s_cafe", (110, 76, 46))
    save("metal", noise_img((122, 126, 132), 6, 50))
    im = Image.new("RGBA", (16, 16), RED + (255,)); d = ImageDraw.Draw(im)
    for k in range(-16, 16, 8):
        d.polygon([(k, 0), (k + 4, 0), (k + 20, 16), (k + 16, 16)], fill=WHT + (255,))
    save("franja_roja_blanca", im)


def E(box, tex=None, **faces):
    """Elemento de modelo. `tex` aplica a todas las caras; se puede afinar por cara (up=, north=, ...)."""
    names = ("down", "up", "north", "south", "west", "east")
    f = {n: faces.get(n, tex) for n in names}
    return {"box": list(box), "faces": {n: t for n, t in f.items() if t}}


def write_model(mid, textures, elements, cutout=False, uv=None):
    els = []
    for e in elements:
        b = e["box"]
        faces = {}
        for n, t in e["faces"].items():
            fd = {"texture": "#" + t}
            if uv and n in uv.get(t, {}):
                fd["uv"] = uv[t][n]
            faces[n] = fd
        els.append({"from": b[:3], "to": b[3:], "faces": faces})
    obj = {"parent": "minecraft:block/block", "textures": textures, "elements": els}
    if cutout:
        obj["render_type"] = "minecraft:cutout"
    wj(f"{MOD}/block/{mid}.json", obj)


def holes(mask_rows, floor):
    """Mascara 8x8 ('.' = hueco, '#' = borde) -> cajas: piso + borde. Devuelve (cajas_ring, caja_piso)."""
    ring = []
    for r, row in enumerate(mask_rows):
        c = 0
        while c < 8:
            if row[c] == "#":
                c0 = c
                while c < 8 and row[c] == "#":
                    c += 1
                ring.append([c0 * 2, floor, r * 2, c * 2, 16, r * 2 + 2])
            else:
                c += 1
    return ring, [0, 0, 0, 16, floor, 16]


MASKS = {
    "a": ("########", "########", "###..###", "##....##", "##....##", "###..###", "########", "########"),
    "b": ("########", "##...###", "#.....##", "#......#", "##.....#", "##....##", "###..###", "########"),
    "c": ("########", "#......#", "#......#", "#......#", "#......#", "#......#", "#......#", "########"),
    "d": ("########", "###.####", "##....##", "#.....##", "##....##", "###...##", "####.###", "########"),
    "o": ("########", "###..###", "##....##", "##....##", "##....##", "##....##", "###..###", "########"),
}


# --------------------------------------------------------------------------------- catalogo
CATALOG = []   # entradas para blocks.json


def cat(id_, name, boxes, kind, hard=1.5, sound="stone", light=0, wall=False, full=False):
    CATALOG.append({"id": id_, "name": name, "boxes": boxes, "kind": kind, "hard": hard,
                    "sound": sound, "light": light, "wall": wall, "full": full})


FULL = [[0, 0, 0, 16, 16, 16]]


def state_rot(bid):
    wj(f"{STATES}/{bid}.json", {"variants": {
        "facing=north": {"model": f"lapobla:block/{bid}"},
        "facing=east": {"model": f"lapobla:block/{bid}", "y": 90},
        "facing=south": {"model": f"lapobla:block/{bid}", "y": 180},
        "facing=west": {"model": f"lapobla:block/{bid}", "y": 270}}})


def item_block(bid):
    wj(f"{MOD}/item/{bid}.json", {"parent": f"lapobla:block/{bid}"})


def add_cube(bid, name, top, side, bottom=None, hard=1.5):
    wj(f"{MOD}/block/{bid}.json", {"parent": "minecraft:block/cube_bottom_top",
       "textures": {"top": f"lapobla:block/{top}", "side": f"lapobla:block/{side}",
                    "bottom": f"lapobla:block/{bottom or side}"}})
    state_rot(bid); item_block(bid); cat(bid, name, FULL, "terrain", hard, "stone", full=True)


def add_elements(bid, name, textures, elements, kind, hard=1.5, sound="stone", light=0, wall=False, cutout=False,
                 uv=None, item_texture=None):
    write_model(bid, {k: f"lapobla:block/{v}" for k, v in textures.items()}, elements, cutout, uv)
    state_rot(bid)
    if item_texture:
        wj(f"{MOD}/item/{bid}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"lapobla:block/{item_texture}"}})
    else:
        item_block(bid)
    cat(bid, name, [e["box"] for e in elements], kind, hard, sound, light, wall)


def build_all():
    mk_ground(); mk_sidewalk(); mk_solids()

    # --- calzada
    add_cube("asfalto", "Asfalto", "asfalto", "asfalto")
    add_cube("asfalto_grieta", "Asfalto Agrietado", "asfalto_grieta", "asfalto", "asfalto")
    add_cube("asfalto_gastado", "Asfalto Gastado", "asfalto_gastado", "asfalto", "asfalto")
    add_cube("asfalto_parche", "Asfalto con Parche", "asfalto_parche", "asfalto", "asfalto")
    for bid, name in (("linea_amarilla_doble", "Asfalto Línea Amarilla Doble"), ("linea_amarilla_simple", "Asfalto Línea Amarilla"),
                      ("linea_blanca_borde", "Asfalto Línea Blanca de Borde"), ("linea_blanca_discontinua", "Asfalto Línea Blanca Discontinua"),
                      ("paso_cebra", "Paso de Cebra"), ("linea_pare", "Línea de Detención"), ("flecha_recta", "Asfalto Flecha Recta")):
        add_cube(bid, name, bid, "asfalto", "asfalto")
    add_cube("tapa_alcantarilla", "Tapa de Alcantarilla", "tapa_alcantarilla", "asfalto", "asfalto", 2.0)
    add_cube("sumidero", "Sumidero", "sumidero", "asfalto", "asfalto", 2.0)

    # --- vereda
    add_cube("vereda", "Vereda", "vereda", "vereda_lado")
    add_cube("vereda_rota", "Vereda Rota", "vereda_rota", "vereda_lado")
    add_cube("vereda_podotactil", "Baldosa Podotáctil", "podotactil", "vereda_lado")
    add_cube("solera", "Solera", "solera", "solera_lado")
    box = [0, 0, 0, 16, 12, 16]
    add_elements("vereda_hundida", "Vereda Hundida", {"top": "vereda_rota", "side": "vereda_lado"},
                 [E(box, "side", up="top")], "terrain")
    box = [0, 0, 0, 16, 8, 16]
    add_elements("vereda_losa", "Losa de Vereda (media)", {"top": "vereda", "side": "vereda_lado"},
                 [E(box, "side", up="top")], "terrain")
    els = [E([0, 0, 0, 16, 10, 16], "tierra", north="tierra", south="tierra"),
           E([2, 10, 3, 6, 12, 7], "escombro"), E([9, 10, 8, 14, 13, 13], "escombro"), E([4, 10, 10, 7, 11, 13], "escombro")]
    add_elements("vereda_faltante", "Vereda Sin Baldosas", {"tierra": "tierra", "escombro": "escombro"}, els, "terrain")
    # lomo de toro
    add_elements("lomo_de_toro", "Lomo de Toro", {"top": "lomo_toro", "side": "asfalto"},
                 [E([0, 0, 0, 16, 5, 16], "side", up="top")], "terrain")

    # --- huecos
    for bid, name, mask, floor, ftex in (
            ("bache", "Bache", "a", 13, "hoyo"), ("bache_irregular", "Bache Irregular", "d", 13, "hoyo"),
            ("bache_con_agua", "Bache con Agua", "a", 13, "agua_bache"),
            ("socavon", "Socavón", "b", 4, "hoyo"), ("socavon_grande", "Socavón Grande", "c", 2, "hoyo"),
            ("alcantarilla_abierta", "Alcantarilla Abierta", "o", 3, "hoyo")):
        ring, fl = holes(MASKS[mask], floor)
        els = [E(fl, "side", up="floor")] + [E(b, "side", up="top") for b in ring]
        add_elements(bid, name, {"top": "asfalto_grieta", "side": "asfalto", "floor": ftex}, els, "terrain")
    ring, fl = holes(MASKS["a"], 13)
    els = [E(fl, "side", up="floor")] + [E(b, "side", up="top") for b in ring]
    add_elements("bache_en_vereda", "Bache en Vereda", {"top": "vereda_rota", "side": "vereda_lado", "floor": "tierra"}, els, "terrain")
    ring, fl = holes(MASKS["b"], 4)
    els = [E(fl, "side", up="floor")] + [E(b, "side", up="top") for b in ring]
    add_elements("socavon_en_vereda", "Socavón en Vereda", {"top": "vereda_rota", "side": "vereda_lado", "floor": "hoyo"}, els, "terrain")

    # --- señales de tránsito sobre poste
    for sid, name, fn in SIGNS:
        save(sid, fn())
        els = [E([7, 0, 7.4, 9, 14, 9.4], "metal"),
               E([2, 4, 6.4, 14, 16, 7.4], "metal", north="sign")]
        add_elements(sid, name, {"sign": f"lapobla:block/{sid}".split("/")[-1], "metal": "metal"}, els, "post", 1.0, "metal",
                     cutout=True, item_texture=sid, uv={"sign": {"north": [0, 0, 16, 16]}})
    # el modelo anterior usa el nombre de textura relativo: se corrige al escribirlo (ver fix_signs)

    # --- letreros de pared / grafitis
    for pid, name, fn in PLAQUES:
        plaque_sheet(fn).save(os.path.join(TEX, pid + ".png"))
        els = [E([1, 4, 15.4, 15, 11, 16], "metal", south="plaque")]   # frente hacia el norte? ver nota abajo
        # El panel mira hacia el norte (cara 'north'); la pared esta al sur.
        els = [E([1, 4, 15.4, 15, 11, 16], "metal", north="plaque")]
        add_elements(pid, name, {"plaque": pid, "metal": "metal"}, els, "plaque", 0.5, "wool", wall=True, cutout=True,
                     uv={"plaque": {"north": [0, 0, 16, 8]}})

    # --- mobiliario urbano
    t = {"naranja": "s_naranja", "blanco": "s_blanco", "negro": "s_negro", "rojo": "s_rojo", "verde": "s_verde",
         "verdeo": "s_verde_oscuro", "gris": "s_gris", "cafe": "s_cafe", "metal": "metal", "franja": "franja_roja_blanca"}
    add_elements("cono_transito", "Cono de Tránsito", t,
                 [E([3, 0, 3, 13, 1, 13], "negro"), E([4, 1, 4, 12, 5, 12], "naranja"), E([5, 5, 5, 11, 8, 11], "blanco"),
                  E([6, 8, 6, 10, 12, 10], "naranja"), E([7, 12, 7, 9, 14, 9], "blanco")], "prop", 0.3, "wool")
    add_elements("valla_de_obra", "Valla de Obra", t,
                 [E([1, 0, 7, 3, 9, 9], "metal"), E([13, 0, 7, 15, 9, 9], "metal"),
                  E([0, 5, 7.5, 16, 9, 8.5], "franja"), E([0, 10, 7.5, 16, 14, 8.5], "franja")], "prop", 0.5, "metal")
    add_elements("basurero", "Basurero", t,
                 [E([4, 0, 4, 12, 12, 12], "verdeo"), E([3, 12, 3, 13, 14, 13], "verde")], "prop", 0.5, "metal")
    add_elements("hidrante", "Grifo de Incendio", t,
                 [E([5, 0, 5, 11, 10, 11], "rojo"), E([4, 10, 4, 12, 13, 12], "rojo"), E([3, 6, 7, 13, 8, 9], "rojo"),
                  E([6, 13, 6, 10, 15, 10], "negro")], "prop", 1.5, "metal")
    add_elements("poste", "Poste", t, [E([7, 0, 7, 9, 16, 9], "metal")], "prop", 1.0, "metal")
    add_elements("luminaria", "Luminaria", t,
                 [E([7, 0, 7, 9, 12, 9], "metal"), E([7, 12, 7, 9, 14, 16], "metal"), E([6, 10, 12, 10, 12, 16], "blanco")],
                 "prop", 1.0, "metal", light=13)
    add_elements("banca", "Banca de Plaza", t,
                 [E([1, 7, 4, 15, 9, 12], "cafe"), E([1, 9, 11, 15, 15, 12], "cafe"), E([2, 0, 5, 4, 7, 11], "metal"),
                  E([12, 0, 5, 14, 7, 11], "metal")], "prop", 1.0, "wool")


# ---------------------------------------------------------------------------------- salida
def lang_all():
    names = {}
    for e in CATALOG:
        names[f"block.lapobla.{e['id']}"] = e["name"]
    for lang in ("es_cl", "es_es", "en_us"):
        path = f"{ASSETS}/lang/{lang}.json"
        cur = json.load(open(path, encoding="utf-8")) if os.path.exists(path) else {}
        cur.update(names)
        cur["itemGroup.lapobla_ciudad"] = "La Pobla - Ciudad"
        wj(path, cur)


def main():
    build_all()
    # corrige texturas de señales (clave 'sign' apunta al archivo con el mismo nombre del bloque)
    for sid, _, _ in SIGNS:
        p = f"{MOD}/block/{sid}.json"
        m = json.load(open(p))
        m["textures"]["sign"] = f"lapobla:block/{sid}"
        wj(p, m)
    for e in CATALOG:
        wj(f"{LOOT}/{e['id']}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": f"lapobla:{e['id']}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    wj(f"{CITY}/blocks.json", {"blocks": CATALOG})
    # herramienta: todos los bloques de ciudad se rompen con pico (junto con el cajero)
    p = f"{ROOT}/data/minecraft/tags/blocks/mineable/pickaxe.json"
    cur = json.load(open(p)) if os.path.exists(p) else {"replace": False, "values": []}
    keep = [v for v in cur["values"] if v == "lapobla:atm"]
    wj(p, {"replace": False, "values": keep + [f"lapobla:{e['id']}" for e in CATALOG]})
    lang_all()
    print(len(CATALOG), "bloques")


if __name__ == "__main__":
    main()
