#!/usr/bin/env python3
"""Texturas pixeladas propias para MRPhone: iconos, marcos y telefonos 3D.

Uso: python3 -I tools/gen_phone_pixel.py <carpeta del codigo fuente de MRPhone 0.9.4>
Del mod solo se leen las coordenadas UV de los modelos; todos los dibujos y colores son de aqui.
"""
import json, random, sys
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
PACK = ROOT / "src/main/resources/phone_pack"
TEX = PACK / "assets/newphone/textures"
MODELS = Path(sys.argv[1]) / "src/main/resources/assets/newphone/models"
W, DARK = (255, 255, 255, 255), (40, 40, 52, 255)


def save(im, rel):
    path = TEX / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


# ---------------------------------------------------------------- iconos 16x16
def icon(color, draw):
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.rectangle((2, 1, 13, 14), fill=color)
    d.rectangle((1, 2, 14, 13), fill=color)
    d.line((2, 1, 13, 1), fill=tuple(min(255, c + 40) for c in color))
    d.line((2, 14, 13, 14), fill=tuple(int(c * .7) for c in color))
    draw(d)
    return im.resize((64, 64), Image.NEAREST)


def r(d, *box, c=W):
    d.rectangle(box, fill=c)


def bank(d):
    d.polygon([(3, 6), (7, 3), (8, 3), (12, 6)], fill=W)
    for x in (4, 7, 10):
        r(d, x, 7, x + 1, 10)
    r(d, 3, 11, 12, 12)


def calculator(d):
    r(d, 4, 3, 11, 12); r(d, 5, 4, 10, 5, c=DARK)
    for x in (5, 7, 9):
        for y in (7, 9, 11):
            d.point((x, y), fill=DARK); d.point((x + 1, y), fill=DARK)


def calendar(d):
    r(d, 3, 4, 12, 12); r(d, 3, 4, 12, 5, c=(200, 50, 60, 255))
    for x in (5, 8, 10):
        for y in (8, 10):
            d.point((x, y), fill=DARK)


def camera(d):
    r(d, 3, 6, 12, 11); r(d, 6, 4, 9, 5); r(d, 6, 7, 9, 10, c=DARK); d.point((7, 8), fill=W)


def clock(d):
    d.ellipse((3, 3, 12, 12), fill=W); d.line((8, 5, 8, 8), fill=DARK); d.line((8, 8, 10, 8), fill=DARK)


def contacts(d):
    r(d, 6, 3, 9, 6); r(d, 4, 8, 11, 12)


def gallery(d):
    d.rectangle((3, 3, 12, 12), outline=W); d.polygon([(4, 11), (7, 7), (11, 11)], fill=W); r(d, 9, 5, 10, 6)


def gps(d):
    r(d, 5, 3, 10, 8); r(d, 6, 9, 9, 10); r(d, 7, 11, 8, 12); r(d, 7, 5, 8, 6, c=DARK)


def lumi(d):
    r(d, 7, 2, 8, 13); r(d, 2, 7, 13, 8); r(d, 5, 5, 10, 10)


def marketplace(d):
    r(d, 4, 6, 11, 12); d.line((6, 6, 6, 4), fill=W); d.line((9, 6, 9, 4), fill=W); d.line((6, 3, 9, 3), fill=W)


def messages(d):
    r(d, 3, 4, 12, 10); r(d, 4, 11, 5, 12)


def minestore(d):
    r(d, 3, 6, 12, 10); r(d, 4, 8, 6, 8, c=DARK); r(d, 5, 7, 5, 9, c=DARK)
    d.point((9, 8), fill=DARK); d.point((11, 8), fill=DARK)


def music(d):
    r(d, 9, 3, 10, 11); r(d, 11, 4, 12, 5); r(d, 5, 9, 8, 12)


def notes(d):
    r(d, 4, 3, 11, 12)
    for y in (5, 7, 9):
        r(d, 5, y, 10, y, c=DARK)


def phone(d):
    r(d, 4, 3, 6, 6); d.line((5, 6, 10, 11), fill=W, width=2); r(d, 9, 10, 12, 12)


def settings(d):
    r(d, 7, 2, 8, 13); r(d, 2, 7, 13, 8); r(d, 4, 4, 11, 11); r(d, 6, 6, 9, 9, c=DARK)


def tinder(d):
    r(d, 4, 5, 6, 8); r(d, 9, 5, 11, 8); r(d, 5, 6, 10, 10); r(d, 7, 11, 8, 12)


def blockpost(d):
    r(d, 3, 4, 12, 11)
    for y in (6, 8):
        r(d, 5, y, 10, y, c=DARK)


ICONS = {
    bank: (20, 145, 110), blockpost: (28, 32, 44), calculator: (72, 82, 104), calendar: (46, 137, 216),
    camera: (70, 115, 200), clock: (23, 110, 208), contacts: (47, 128, 255), gallery: (75, 160, 235),
    gps: (45, 135, 215), lumi: (160, 45, 195), marketplace: (60, 170, 70), messages: (50, 190, 90),
    minestore: (21, 120, 212), music: (215, 70, 100), notes: (185, 120, 53), phone: (45, 180, 95),
    settings: (115, 90, 205), tinder: (240, 80, 100),
}
for fn, color in ICONS.items():
    save(icon(color + (255,), fn), f"gui/phone/apps/{fn.__name__}.png")


# ---------------------------------------------------------------- marcos 900x1600
def stepped(d, x0, y0, x1, y1, fill, s):
    d.rectangle((x0 + 2 * s, y0, x1 - 2 * s, y1), fill=fill)
    d.rectangle((x0 + s, y0 + s, x1 - s, y1 - s), fill=fill)
    d.rectangle((x0, y0 + 2 * s, x1, y1 - 2 * s), fill=fill)


def frame(edge, outer):
    im = Image.new("RGBA", (900, 1600))
    d = ImageDraw.Draw(im)
    stepped(d, *outer, edge + (255,), 16)
    stepped(d, 80, 56, 820, 1540, (8, 10, 16, 255), 16)
    stepped(d, 96, 78, 804, 1517, (0, 0, 0, 0), 8)  # hueco de la pantalla
    d.rectangle((442, 58, 458, 74), fill=(30, 40, 60, 255))
    return im


# nombre: (color del borde, color trasero)
FINISH = {
    "classic": ((84, 92, 108), (52, 58, 70)), "model_01": ((190, 150, 87), (40, 62, 92)),
    "model_02": ((137, 182, 159), (150, 190, 170)), "model_03": ((206, 212, 216), (222, 224, 226)),
    "model_04": ((217, 133, 86), (232, 140, 76)), "model_05": ((143, 156, 112), (48, 92, 66)),
}
save(frame(FINISH["classic"][0], (70, 32, 831, 1569)), "gui/phone/zphone_classic_frame.png")
for name in list(FINISH)[1:]:
    save(frame(FINISH[name][0], (64, 8, 835, 1571)), f"phone/{name}/frame.png")


# ---------------------------------------------------------------- telefonos 3D
def atlas(obj, edge, back, seed):
    """Pinta cada cara en su zona UV, a 128 px y ampliada sin suavizado."""
    random.seed(seed)
    size = 128
    im = Image.new("RGBA", (size, size), edge + (255,))
    d = ImageDraw.Draw(im)
    verts, uvs, group, material = [], [], "", ""
    for line in obj.read_text().splitlines():
        p = line.split()
        if not p:
            continue
        if p[0] == "v":
            verts.append(tuple(map(float, p[1:4])))
        elif p[0] == "vt":
            uvs.append((float(p[1]), float(p[2])))
        elif p[0] in ("g", "o"):
            group = p[1]
        elif p[0] == "usemtl":
            material = p[1]
        elif p[0] == "f" and material == "atlas":
            corners = [t.split("/") for t in p[1:]]
            v = [verts[int(c[0]) - 1] for c in corners]
            a = [v[1][i] - v[0][i] for i in range(3)]
            b = [v[2][i] - v[0][i] for i in range(3)]
            n = (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
            flat = abs(n[2]) > max(abs(n[0]), abs(n[1]))
            if "Lens_Core" in group:
                color = (40, 80, 130)
            elif "Lens" in group or "Sensor" in group or "Camera_Plate" in group or "Front" in group:
                color = (18, 20, 28)
            elif group == "Flash":
                color = (250, 240, 190)
            elif group == "Phone_Body" and flat:
                color = back
            elif group == "Camera_Bump":
                color = tuple(int(c * .75) for c in back)
            else:
                color = edge
            poly = [(uvs[int(c[1]) - 1][0] * (size - 1), (1 - uvs[int(c[1]) - 1][1]) * (size - 1)) for c in corners]
            d.polygon(poly, fill=color + (255,), outline=color + (255,))
    px = im.load()
    for x in range(0, size, 2):
        for y in range(0, size, 2):
            k = random.choice((-10, -4, 0, 0, 4, 10))
            for i in range(2):
                for j in range(2):
                    c = px[x + i, y + j]
                    px[x + i, y + j] = tuple(max(0, min(255, v + k)) for v in c[:3]) + (255,)
    return im.resize((512, 512), Image.NEAREST)


for seed, (name, (edge, back)) in enumerate(FINISH.items()):
    if name == "classic":
        save(atlas(MODELS / "item/mikasrevs_phone_2.obj", edge, back, seed), "item/mikasrevs_phone_2_atlas.png")
    else:
        save(atlas(MODELS / f"phone/{name}/phone.obj", edge, back, seed), f"phone/{name}/atlas.png")

# ---------------------------------------------------------------- carcasas espumosas
# Reemplazan las 5 del mod, asi se ponen y se sacan igual que siempre.
CASES = {  # id: (nombre, color, con orejas)
    "bunny_blush": ("Conejito Rosa", (244, 160, 190), True),
    "bunny_block": ("Conejito Celeste", (150, 205, 245), True),
    "carbon_guard": ("Espumosa Lila", (190, 160, 240), False),
    "forest_leather": ("Espumosa Menta", (140, 224, 190), False),
    "midnight_cyber": ("Espumosa Amarilla", (250, 214, 100), False),
}


def shade(c, k):
    return tuple(max(0, min(255, v + k)) for v in c) + (255,)


def foam(color, seed):
    """16x16: burbujas claras y sombras, como espuma."""
    rnd = random.Random(seed)
    im = Image.new("RGBA", (16, 16), color + (255,))
    d = ImageDraw.Draw(im)
    for x in range(0, 16, 4):
        for y in range(0, 16, 4):
            ox, oy = x + rnd.randint(0, 1), y + rnd.randint(0, 1)
            d.rectangle((ox, oy, ox + 1, oy + 1), fill=shade(color, 28))
            d.point((ox + 2, oy + 2), fill=shade(color, -30))
    return im


def overlay(color, ears, seed):
    """Carcasa vista sobre la pantalla (900x1760, el telefono empieza en y=160)."""
    u = 16
    im = Image.new("RGBA", (900 // u + 1, 1760 // u))
    d = ImageDraw.Draw(im)
    if ears:
        for x in (10, 36):
            stepped(d, x, 1, x + 10, 16, shade(color, -25), 2)
            stepped(d, x + 3, 3, x + 7, 13, (255, 232, 238, 255), 1)
    stepped(d, 2, 11, 53, 108, shade(color, 0), 3)
    rnd = random.Random(seed)
    for y in range(14, 106, 5):  # bultos de espuma en los costados
        for x in (2, 51):
            d.rectangle((x, y, x + 2, y + 3), fill=shade(color, -18))
            d.point((x + rnd.randint(0, 1), y), fill=shade(color, 40))
    for x in range(8, 48, 5):
        for y in (11, 106):
            d.rectangle((x, y, x + 2, y + 1), fill=shade(color, 30))
    im = im.resize((im.width * u, im.height * u), Image.NEAREST).crop((0, 0, 900, 1760))
    ImageDraw.Draw(im).rectangle((96, 238, 804, 1677), fill=(0, 0, 0, 0))  # pantalla libre
    return im


names = {}
for seed, (style, (label, color, ears)) in enumerate(CASES.items()):
    save(foam(color, seed), f"item/z_phone_case_{style}.png")
    save(foam(shade(color, -45)[:3], seed + 10), f"item/z_phone_case_{style}_accent.png")
    save(foam(shade(color, 60)[:3], seed + 20), f"item/z_phone_case_{style}_logo.png")
    for model in FINISH:
        save(overlay(color, ears, seed), f"gui/phone/cases/{model}/{style}.png")
    names[f"phone_case.newphone.{style}"] = label
    names[f"item.newphone.{style}_phone_case"] = "Carcasa " + label
lang = PACK / "assets/newphone/lang"
lang.mkdir(parents=True, exist_ok=True)
for code in ("es_es", "es_cl", "es_mx", "es_ar"):
    (lang / f"{code}.json").write_text(json.dumps(names, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

(PACK / "pack.mcmeta").write_text(json.dumps(
    {"pack": {"pack_format": 15, "description": "La Pobla: telefono pixelado"}}, indent=2) + "\n")
print("listo:", sum(1 for _ in TEX.rglob("*.png")), "texturas")
