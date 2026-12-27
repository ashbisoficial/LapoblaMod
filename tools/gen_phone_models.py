"""Genera los modelos 3D de mano de cada telefono (modelo x carcasa) y las reglas de telefono.json."""
import json, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "lapobla")
MI = os.path.join(ROOT, "models", "item")
BASES = ["clasica", "rosa", "azul", "verde", "roja", "dorada", "morada", "blanca"]
CASES = [b + suf for suf in ("", "_orejas", "_brillos") for b in BASES]
BODY = {"clasica": (0x1c, 0x1c, 0x22), "rosa": (0xe8, 0x6a, 0xa0), "azul": (0x2b, 0x6f, 0xd6), "verde": (0x2f, 0x9e, 0x5b), "roja": (0xc9, 0x30, 0x2c), "dorada": (0xc9, 0xa2, 0x27), "morada": (0x7a, 0x3f, 0xc4), "blanca": (0xe8, 0xe8, 0xee)}
MODELS = ["lite", "air", "mini", "pro", "max", "duo", "fold", "flip"]

# textura de lente
lens = Image.new("RGBA", (8, 8), (10, 12, 18, 255))
for x in range(2, 6):
    for y in range(2, 6): lens.putpixel((x, y), (28, 36, 64, 255))
lens.putpixel((3, 3), (140, 170, 255, 255)); lens.putpixel((4, 3), (90, 120, 200, 255))
lens.save(os.path.join(ROOT, "textures", "item", "phone_lens.png"))

ROWS = [(0, .35, 1.15), (.35, .7, .7), (.7, 1.05, .4), (1.05, 1.4, .2), (1.4, 1.8, .08)]

def slab(x0, x1, y0, y1, z0, z1, rounded=True):
    w, h = x1 - x0, y1 - y0
    els = []
    def strip(ya, yb, inset):
        xa, xb = x0 + inset, x1 - inset
        u0, u1 = (xa - x0) / w * 16, (xb - x0) / w * 16
        v0, v1 = (y1 - yb) / h * 16, (y1 - ya) / h * 16
        return {"from": [xa, ya, z0], "to": [xb, yb, z1], "faces": {
            "south": {"uv": [u0, v0, u1, v1], "texture": "#face"},
            "north": {"uv": [16 - u0, v0, 16 - u1, v1], "texture": "#back"},
            "east": {"uv": [0, 0, 2, 2], "texture": "#edge"}, "west": {"uv": [0, 0, 2, 2], "texture": "#edge"}}}
    if rounded:
        for a, b, i in ROWS:
            e = strip(y1 - b, y1 - a, i); e["faces"]["up"] = {"uv": [0, 0, 4, 2], "texture": "#edge"}; els.append(e)
            e = strip(y0 + a, y0 + b, i); e["faces"]["down"] = {"uv": [0, 0, 4, 2], "texture": "#edge"}; els.append(e)
        els.append(strip(y0 + 1.8, y1 - 1.8, 0))
    else:
        e = strip(y0, y1, 0); e["faces"]["up"] = e["faces"]["down"] = {"uv": [0, 0, 4, 2], "texture": "#edge"}; els.append(e)
    return els

def box(x0, y0, z0, x1, y1, z1, tex):
    f = {k: {"uv": [0, 0, 8, 8], "texture": tex} for k in ("north", "south", "east", "west", "up", "down")}
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": f}

def cams(x1, y1, z0, n):
    """Modulo de camara trasero, arriba a la izquierda vista desde atras (lado +x)."""
    els = []
    if n == 1:
        els.append(box(x1 - 1.9, y1 - 1.9, z0 - 0.3, x1 - 0.4, y1 - 0.4, z0, "#edge"))
        els.append(box(x1 - 1.6, y1 - 1.6, z0 - 0.45, x1 - 0.7, y1 - 0.7, z0 - 0.3, "#lens"))
    else:
        els.append(box(x1 - 2.9, y1 - 2.9, z0 - 0.35, x1 - 0.4, y1 - 0.4, z0, "#edge"))
        for (dx, dy) in ((0.9, 0.9), (1.9, 0.9), (1.4, 1.9)):
            lx, ly = x1 - 2.9 + dx, y1 - 2.9 + dy
            els.append(box(lx - 0.45, ly - 0.45, z0 - 0.5, lx + 0.45, ly + 0.45, z0 - 0.35, "#lens"))
    return els

def build(model):
    if model == "lite":
        return slab(5.3, 10.7, 2.2, 13.8, 7.7, 8.3)
    if model == "air":   # delgado y alargado (tipo Motorola)
        return slab(5.5, 10.5, 1.6, 14.4, 7.8, 8.2) + cams(10.5, 14.4, 7.8, 1)
    if model == "mini":
        return slab(5.7, 10.3, 3.1, 12.9, 7.7, 8.3) + cams(10.3, 12.9, 7.7, 1)
    if model == "pro":
        return slab(5.3, 10.7, 2.2, 13.8, 7.7, 8.3) + cams(10.7, 13.8, 7.7, 3)
    if model == "max":
        return slab(4.8, 11.2, 1.4, 14.6, 7.65, 8.35) + cams(11.2, 14.6, 7.65, 3)
    if model == "duo":
        els = slab(2.3, 7.7, 3.2, 12.8, 7.7, 8.3) + slab(8.3, 13.7, 3.2, 12.8, 7.7, 8.3)
        els.append(box(7.7, 3.2, 7.65, 8.3, 12.8, 8.35, "#lens"))
        return els + cams(7.7, 12.8, 7.7, 1)
    if model == "fold":  # plegable abierto: pantalla ancha con pliegue central
        els = slab(2.5, 7.9, 2.6, 13.4, 7.7, 8.3) + slab(8.1, 13.5, 2.6, 13.4, 7.7, 8.3)
        els.append(box(7.9, 2.6, 7.68, 8.1, 13.4, 8.32, "#lens"))
        return els + cams(7.9, 13.4, 7.7, 3)
    if model == "flip":  # tapa abierta: dos mitades con bisagra horizontal
        els = slab(5.6, 10.4, 8.15, 14.0, 7.7, 8.3, False) + slab(5.6, 10.4, 2.0, 7.85, 7.7, 8.3, False)
        els.append(box(5.6, 7.85, 7.65, 10.4, 8.15, 8.35, "#lens"))
        return els + cams(10.4, 14.0, 7.7, 1)
    raise ValueError(model)

# ---- accesorios de carcasa: orejitas estilo peluche + colgante ----
STYLE = {  # color base: (orejas, colgante, color del colgante)
    "clasica": ("gato", "luna", (220, 220, 230)),
    "rosa": ("gato", "corazon", (255, 70, 120)), "azul": ("oso", "estrella", (255, 215, 70)),
    "verde": ("conejo", "pompon", (250, 250, 250)), "roja": ("gato", "cereza", (225, 30, 50)),
    "dorada": ("oso", "moneda", (255, 214, 80)), "morada": ("conejo", "luna", (245, 235, 150)),
    "blanca": ("oso", "pompon", (255, 175, 200))}
EAR_IN = {"clasica": (125, 125, 150), "rosa": (255, 170, 195), "azul": (150, 195, 255), "verde": (255, 190, 210), "roja": (255, 170, 160),
          "dorada": (255, 240, 170), "morada": (225, 190, 255), "blanca": (255, 175, 195)}
PEND = {
 "corazon": [".X.X.", "XXXXX", "XXXXX", ".XXX.", "..X.."],
 "estrella": ["..X..", ".XXX.", "XXXXX", ".XXX.", ".X.X."],
 "pompon": [".XXX.", "XXXXX", "XXXXX", "XXXXX", ".XXX."],
 "cereza": ["..X..", ".X.X.", "XX.XX", "XX.XX", "....."],
 "moneda": [".XXX.", "XXXXX", "XXXXX", "XXXXX", ".XXX."],
 "luna": [".XX..", "XX...", "X....", "XX...", ".XX.."]}
EARS = {  # lista de (ancho, alto) apilados de abajo hacia arriba
 "gato": [(2.4, .7), (1.6, .7), (.8, .6)], "oso": [(2.0, .9), (1.4, .6)],
 "conejo": [(1.3, 1.2), (1.3, 1.2), (.9, 1.0)]}

import random
for _c in BASES:
    _e = EAR_IN.get(_c, (255, 255, 255)); _ch = STYLE.get(_c, (0, 0, (255, 255, 255)))[2]
    for _n, _col in (("ear", _e), ("charm", _ch), ("ebody", BODY[_c])):
        _im = Image.new("RGBA", (8, 8), _col + (255,))
        for _i in range(8):
            for _j in range(8):
                if _i in (0, 7) or _j in (0, 7): _im.putpixel((_i, _j), tuple(max(0, v - 45) for v in _col) + (255,))
        _im.putpixel((2, 2), tuple(min(255, v + 40) for v in _col) + (255,))
        _im.save(os.path.join(ROOT, "textures", "item", f"phone_{_n}_{_c}.png"))
    # espalda con brillos: destellos blancos/dorados sobre la espalda normal
    _bk = Image.open(os.path.join(ROOT, "textures", "item", f"phone_back_{_c}.png")).convert("RGBA")
    _rnd = random.Random(hash(_c) & 0xffff)
    for _k in range(70):
        _x, _y = _rnd.randrange(1, _bk.width - 1), _rnd.randrange(1, _bk.height - 1)
        _c1 = (255, 255, 255, 255) if _k % 3 else (255, 232, 140, 255)
        _bk.putpixel((_x, _y), _c1)
        if _k % 5 == 0:
            for _dx, _dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                _bk.putpixel((_x + _dx, _y + _dy), (255, 255, 255, 220))
    _bk.save(os.path.join(ROOT, "textures", "item", f"phone_back_{_c}_brillos.png"))

def bounds(els):
    return (min(e["from"][0] for e in els), max(e["to"][0] for e in els), min(e["from"][1] for e in els),
            max(e["to"][1] for e in els), els[0]["from"][2], els[0]["to"][2])

def all6(tex, uv=(0, 0, 8, 8)):
    return {k: {"uv": list(uv), "texture": tex} for k in ("north", "south", "east", "west", "up", "down")}

def accessories(cid, b):
    base_id, _, fin = cid.partition("_")
    if fin == "brillos":
        x0, x1, y0, y1, z0, z1 = b
        gems = []
        for (gx, gy) in ((x0 + 0.5, y1 - 0.9), (x1 - 0.5, y1 - 0.9), (x0 + 0.5, y0 + 0.9), (x1 - 0.5, y0 + 0.9), ((x0 + x1) / 2, y1 - 0.4)):
            gems.append({"from": [gx - .3, gy - .3, z0 - .25], "to": [gx + .3, gy + .3, z0 + .05], "faces": all6("#charm")})
        return gems
    if fin != "orejas": return []
    case = base_id
    ear, pend, _ = STYLE[case]
    x0, x1, y0, y1, z0, z1 = b
    zc = (z0 + z1) / 2
    els = []
    for cx in (x0 + 1.7, x1 - 1.7):
        y = y1 - 0.6
        for (w, h) in EARS[ear]:
            els.append({"from": [cx - w / 2, y, zc - .4], "to": [cx + w / 2, y + h, zc + .4], "faces": all6("#ebody")})
            if w > 1.0:
                iw = w * .55
                f = {"north": {"uv": [0, 0, 8, 8], "texture": "#ear"}, "south": {"uv": [0, 0, 8, 8], "texture": "#ear"}}
                els.append({"from": [cx - iw / 2, y + .1, zc - .45], "to": [cx + iw / 2, y + h - .05, zc + .45], "faces": f})
            y += h - 0.05
    # colgante: cordon + figura (pixel art) en la esquina inferior
    ax, ay = x1 - 1.4, y0 + 0.3
    px = 0.55
    els.append({"from": [ax - .1, ay - 1.4, zc - .1], "to": [ax + .1, ay, zc + .1], "faces": all6("#edge")})
    els.append({"from": [ax - .3, ay - 1.7, zc - .3], "to": [ax + .3, ay - 1.4, zc + .3], "faces": all6("#edge")})
    rows = PEND[pend]
    top = ay - 1.7
    for ri, row in enumerate(rows):
        ci = 0
        while ci < len(row):
            if row[ci] == "X":
                cj = ci
                while cj < len(row) and row[cj] == "X": cj += 1
                xa = ax + (ci - len(row) / 2) * px; xb = ax + (cj - len(row) / 2) * px
                els.append({"from": [xa, top - (ri + 1) * px, zc - .3], "to": [xb, top - ri * px, zc + .3], "faces": all6("#charm")})
                ci = cj
            else: ci += 1
    return els

tpl = json.load(open(os.path.join(MI, "telefono_clasica.json")))
disp = tpl["display"]

def display_for(model):
    d = json.loads(json.dumps(disp))
    if model == "duo":
        for k, v in d.items():
            v["scale"] = [round(x * (0.78 if k != "gui" else 0.8), 3) for x in v["scale"]]
    return d

overrides = []
for ci, c in enumerate(CASES):
    bc = c.split("_")[0]
    for mi, m in enumerate(MODELS):
        name = f"telefono_{c}" if m == "lite" else f"telefono_{m}_{c}"
        model = {"gui_light": "front",
                 "textures": {"face": f"lapobla:item/phone_face_{bc}", "back": f"lapobla:item/phone_back_{bc}" + ("_brillos" if c.endswith("_brillos") else ""),
                              "edge": f"lapobla:item/phone_edge_{bc}", "lens": "lapobla:item/phone_lens",
                              "particle": f"lapobla:item/phone_edge_{bc}",
                              "ear": f"lapobla:item/phone_ear_{bc}", "charm": f"lapobla:item/phone_charm_{bc}", "ebody": f"lapobla:item/phone_ebody_{bc}"},
                 "elements": build(m) + accessories(c, bounds(build(m))), "display": display_for(m)}
        json.dump(model, open(os.path.join(MI, name + ".json"), "w"), indent=1)
        overrides.append({"predicate": {"lapobla:case": ci, "lapobla:model": mi}, "model": f"lapobla:item/{name}"})

base = json.load(open(os.path.join(MI, "telefono_clasica.json")))
base["overrides"] = overrides
json.dump(base, open(os.path.join(MI, "telefono.json"), "w"), indent=1)
print("modelos generados", len(overrides))
