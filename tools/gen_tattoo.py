"""Tatuajes: capas de piel 64x64 (transparentes), plantillas (item), maquina de tatuar (modelo) y textos."""
import json, os, math
from PIL import Image
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
A = os.path.join(ROOT, "assets", "lapobla"); D = os.path.join(ROOT, "data", "lapobla")
for p in ("textures/tattoo", "textures/item", "models/item", "models/block", "blockstates", "lang"): os.makedirs(os.path.join(A, p), exist_ok=True)
os.makedirs(os.path.join(D, "loot_tables/blocks"), exist_ok=True)
def wj(p, o): json.dump(o, open(p, "w", encoding="utf-8"), indent=1, ensure_ascii=False)
INK = (22, 22, 30, 238); BLUE = (30, 46, 100, 238); RED = (178, 30, 44, 240); GRN = (36, 112, 64, 238); WHT = (232, 232, 236, 240); YEL = (226, 190, 50, 240); GRY = (96, 96, 108, 235)
class T:
    def __init__(s): s.im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    def p(s, x, y, c):
        if 0 <= x < 64 and 0 <= y < 64: s.im.putpixel((int(x), int(y)), c)
    def r(s, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1): s.p(x, y, c)
# designs: (id, nombre, precio, dibujo)
def dragon(t):
    for fx in (44, 40, 52, 48):  # frente, exterior, espalda, interior del brazo derecho
        for y in range(20, 32):
            x = fx + 1 + round(1.1 * math.sin(y * 0.95 + (fx % 5)))
            t.p(x, y, GRN); t.p(x + 1, y, INK) if y % 3 == 0 else None
    t.p(46, 21, RED); t.p(47, 21, YEL); t.p(45, 21, INK)
def rosa(t):
    t.r(37, 58, 38, 59, RED); t.p(36, 58, RED); t.p(39, 58, RED); t.p(37, 58, (120, 14, 30, 240)); t.p(38, 59, (120, 14, 30, 240)); t.p(36, 57, RED); t.p(37, 57, RED)
    for y in range(60, 64): t.p(37, y, GRN)
    t.p(38, 61, GRN); t.p(39, 62, GRN); t.p(36, 62, GRN)
def calavera(t):
    t.r(21, 20, 26, 24, WHT); t.p(21, 20, INK); t.p(26, 20, INK); t.r(22, 25, 25, 26, WHT)
    for x, y in ((22, 22), (23, 22), (24, 22), (25, 22)): t.p(x, y, INK)
    t.p(23, 23, INK); t.p(24, 23, INK); t.p(22, 21, INK); t.p(25, 21, INK)
    for x in (22, 24): t.p(x, 26, INK)
    for x in range(21, 27): t.p(x, 24 if x in (21, 26) else 25, INK) if x in (21, 26) else None
    t.p(23, 25, INK); t.p(24, 25, INK) if False else None
def tribal(t):
    for x in range(40, 56):
        y = 20 if x % 4 < 2 else 22
        t.r(x, y, x, y + 1, INK)
        if x % 4 == 1: t.p(x, 24, INK)
def alas(t):
    for i in range(6):
        for dx in range(4 - i // 2):
            t.p(35 - dx, 21 + i, INK if dx % 2 == 0 else GRY); t.p(36 + dx, 21 + i, INK if dx % 2 == 0 else GRY)
    for i in range(3): t.p(32 + i, 27 + i, INK); t.p(39 - i, 27 + i, INK)
    t.r(35, 21, 36, 30, GRY)
def lagrima(t):
    t.p(10, 14, BLUE); t.p(10, 15, BLUE); t.p(9, 15, (30, 46, 100, 120)) if False else None
def pobla(t):
    for y in range(28, 32): t.p(21, y, INK)
    t.r(21, 31, 23, 31, INK)
    t.r(25, 28, 27, 28, INK); t.p(25, 29, INK); t.p(27, 29, INK); t.r(25, 30, 27, 30, INK); t.p(25, 31, INK)
    t.r(21, 27, 27, 27, RED) if False else None
def ancla(t):
    t.r(37, 52, 37, 57, INK); t.r(36, 53, 38, 53, INK); t.p(36, 52, INK) if False else None; t.p(36, 57, INK); t.p(38, 57, INK); t.p(36, 56, INK); t.p(38, 56, INK); t.p(37, 52, BLUE)
def serpiente(t):
    for fx in (4, 0, 12, 8):
        for y in range(20, 32):
            x = fx + 1 + round(1.4 * math.sin(y * 0.7 + fx))
            t.p(x, y, GRN); t.p(x + 1, y, (60, 150, 80, 238)) if y % 2 else None
    t.p(5, 20, YEL); t.p(6, 20, YEL); t.p(5, 21, RED)
DESIGNS = [("dragon", "Dragón", 60000, dragon, GRN), ("rosa", "Rosa", 35000, rosa, RED), ("calavera", "Calavera", 45000, calavera, WHT), ("tribal", "Tribal en el brazo", 30000, tribal, INK),
           ("alas", "Alas en la espalda", 70000, alas, INK), ("lagrima", "Lágrima", 15000, lagrima, BLUE), ("pobla", "LP (La Pobla)", 25000, pobla, INK),
           ("ancla", "Ancla", 30000, ancla, BLUE), ("serpiente", "Serpiente en la pierna", 50000, serpiente, GRN)]
LANG = {}
for id_, name, price, fn, col in DESIGNS:
    t = T(); fn(t); t.im.save(os.path.join(A, "textures/tattoo", id_ + ".png"))
    ic = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(2, 14):
        for x in range(3, 13): ic.putpixel((x, y), (244, 240, 228, 255) if (x, y) not in ((3, 2), (12, 2)) else (0, 0, 0, 0))
    for x in range(3, 13): ic.putpixel((x, 13), (208, 202, 186, 255))
    for (x, y) in ((6, 5), (7, 5), (8, 5), (9, 5), (5, 6), (10, 6), (5, 7), (10, 7), (6, 8), (9, 8), (7, 9), (8, 9), (7, 10), (8, 10)): ic.putpixel((x, y), col[:3] + (255,))
    for x in range(4, 12, 2): ic.putpixel((x, 12), (150, 144, 130, 255))
    ic.save(os.path.join(A, "textures/item", f"plantilla_{id_}.png"))
    wj(os.path.join(A, "models/item", f"plantilla_{id_}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"lapobla:item/plantilla_{id_}"}})
    LANG[f"item.lapobla.plantilla_{id_}"] = f"Plantilla: {name}"; LANG[f"lapobla.tattoo.name.{id_}"] = name
json.dump([{"id": d[0], "price": d[2]} for d in DESIGNS], open(os.path.join(D, "tattoos.json"), "w"), indent=1)
# maquina de tatuar (usa la paleta de shops_pal)
PAL = ["red", "dark", "glass", "white", "silver", "yellow", "green", "orange", "blue", "black", "brown", "cream", "pink", "silver2", "tan", "coffee"]
def uv(n): i = PAL.index(n); sx, sy = (i % 4) * 4, (i // 4) * 4; return [sx + .5, sy + .5, sx + 3.5, sy + 3.5]
def box(f, t, m, rot=None):
    e = {"from": list(f), "to": list(t), "faces": {k: {"uv": uv(m), "texture": "#p"} for k in ("north", "south", "east", "west", "up", "down")}}
    if rot: ax, ang, o = rot; e["rotation"] = {"origin": list(o), "axis": ax, "angle": ang}
    return e
els = [box((2, 0, 2), (14, 5, 14), "dark"), box((1, 5, 1), (15, 6.5, 15), "silver"), box((1.5, 6.5, 1.5), (14.5, 6.8, 14.5), "glass"),
       box((4.5, 6.8, 4), (11.5, 8, 6.5), "black"), box((10.5, 6.8, 4.6), (13.5, 7.4, 5.4), "silver"), box((12.8, 6.8, 4.8), (14.6, 7.0, 5.2), "silver2"),
       box((2.5, 6.8, 9.5), (8, 11.5, 13.5), "black"), box((3, 9, 9.3), (4.2, 10.2, 9.5), "green"), box((5, 9, 9.3), (7.4, 10.4, 9.5), "glass"),
       box((9.5, 6.8, 10), (11, 8.8, 11.5), "red"), box((11.4, 6.8, 10), (12.9, 8.8, 11.5), "blue"), box((9.5, 6.8, 12), (11, 8.8, 13.5), "black"),
       box((9.7, 8.8, 10.2), (10.8, 9.4, 11.3), "white"), box((5, 6.8, 7.5), (9, 7.2, 9), "white")]
M = {"textures": {"p": "lapobla:block/shops_pal", "particle": "lapobla:block/shops_pal"}, "elements": els}
wj(os.path.join(A, "models/block/maquina_tatuar.json"), M)
wj(os.path.join(A, "models/item/maquina_tatuar.json"), dict(M, display={"gui": {"rotation": [30, 225, 0], "scale": [1.1, 1.1, 1.1], "translation": [0, -3, 0]}, "ground": {"scale": [0.5, 0.5, 0.5]}, "fixed": {"rotation": [0, 180, 0]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "scale": [0.4, 0.4, 0.4]}, "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.5, 0.5, 0.5]}}))
wj(os.path.join(A, "blockstates/maquina_tatuar.json"), {"variants": {"": {"model": "lapobla:block/maquina_tatuar"}}})
wj(os.path.join(D, "loot_tables/blocks/maquina_tatuar.json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "lapobla:maquina_tatuar"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
p = os.path.join(ROOT, "data/minecraft/tags/blocks/mineable/pickaxe.json"); tg = json.load(open(p))
if "lapobla:maquina_tatuar" not in tg["values"]: tg["values"].append("lapobla:maquina_tatuar")
json.dump(tg, open(p, "w"), indent=2)
LANG.update({"block.lapobla.maquina_tatuar": "Máquina de tatuar", "lapobla.tattoo.need_stencil": "Sostén una plantilla de tatuaje para elegir el diseño.",
             "lapobla.tattoo.done": "Te hicieron el tatuaje «%s» (%s).", "lapobla.tattoo.have": "Ya tienes ese tatuaje.", "lapobla.tattoo.max": "No cabe ningún tatuaje más (máximo %s).",
             "lapobla.tattoo.nopay": "No te alcanza: el tatuaje cuesta %s.", "lapobla.tattoo.list": "Tus tatuajes: %s", "lapobla.tattoo.none": "No tienes tatuajes.",
             "lapobla.tattoo.removed": "Quitaste el tatuaje «%s» (láser, %s).", "lapobla.tattoo.remove_all": "Quitaste todos tus tatuajes (láser, %s).", "lapobla.tattoo.unknown": "No tienes ese tatuaje.",
             "lapobla.tattoo.tooltip": "Clic derecho en una máquina de tatuar. Precio: %s", "lapobla.tattoo.cleared": "Tatuajes de %s borrados."})
for n in ("es_cl", "es_es", "en_us"):
    p = os.path.join(A, "lang", n + ".json"); d = json.load(open(p, encoding="utf-8")); d.update(LANG)
    json.dump(d, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
print(len(DESIGNS), "diseños")
