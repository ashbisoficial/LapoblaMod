"""Iconos y modelos del item 'carcasa' (una por color) + lang."""
import json, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "lapobla")
CASES = [("clasica", 0x1c1c22, 0x3a3a44, "Clásica negra", "Classic black"), ("rosa", 0xe86aa0, 0xffa6c9, "Rosa", "Pink"),
         ("azul", 0x2b6fd6, 0x7fb0ff, "Azul", "Blue"), ("verde", 0x2f9e5b, 0x8be0aa, "Verde", "Green"),
         ("roja", 0xc9302c, 0xff8a80, "Roja", "Red"), ("dorada", 0xc9a227, 0xffe27a, "Dorada", "Gold"),
         ("morada", 0x7a3fc4, 0xc59bff, "Morada", "Purple"), ("blanca", 0xe8e8ee, 0xffffff, "Blanca", "White")]

def rgb(v): return ((v >> 16) & 255, (v >> 8) & 255, v & 255, 255)

BASE = list(CASES)
CASES = []
for suf, fin in (("", 0), ("_orejas", 1), ("_brillos", 2)):
    for (cid, body, acc, es, en) in BASE:
        CASES.append((cid + suf, body, acc, es + ("", " con orejitas", " con brillos")[fin], en, fin))

models = os.path.join(ROOT, "models", "item")
tex = os.path.join(ROOT, "textures", "item")
overrides = []
for i, (cid, body, acc, es, en, fin) in enumerate(CASES):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    b, a = rgb(body), rgb(acc)
    dark = tuple(max(0, c - 40) for c in b[:3]) + (255,)
    # funda: cuerpo redondeado con borde, hueco de camara y brillo
    for y in range(1, 15):
        for x in range(4, 12):
            corner = (x in (4, 11)) and (y in (1, 14))
            if corner: continue
            edge = x in (4, 11) or y in (1, 14)
            im.putpixel((x, y), dark if edge else b)
    for y in range(3, 12): im.putpixel((5, y), a)
    for (x, y) in ((6, 3), (7, 3), (6, 4), (7, 4)): im.putpixel((x, y), (20, 22, 30, 255))
    im.putpixel((6, 3), (110, 140, 220, 255))
    for x in range(6, 10): im.putpixel((x, 13), a)
    if fin == 1:   # orejitas arriba + colgante abajo
        inner = tuple(min(255, c + 70) for c in b[:3]) + (255,)
        for (x, y) in ((4, 0), (5, 0), (4, 1), (10, 0), (11, 0), (11, 1)): im.putpixel((x, y), dark)
        for (x, y) in ((5, 1), (10, 1)): im.putpixel((x, y), inner)
        im.putpixel((11, 15), (255, 255, 255, 255)); im.putpixel((12, 14), a)
    if fin == 2:   # destellos
        for (x, y) in ((6, 6), (9, 4), (7, 10), (10, 9), (5, 12)): im.putpixel((x, y), (255, 255, 255, 255))
        for (x, y) in ((6, 5), (6, 7), (5, 6), (7, 6), (9, 3), (9, 5)): im.putpixel((x, y), (255, 244, 190, 255))
    im.save(os.path.join(tex, f"phone_case_{cid}.png"))
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"lapobla:item/phone_case_{cid}"}},
              open(os.path.join(models, f"carcasa_{cid}.json"), "w"), indent=1)
    overrides.append({"predicate": {"lapobla:case": i}, "model": f"lapobla:item/carcasa_{cid}"})
json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "lapobla:item/phone_case_clasica"}, "overrides": overrides},
          open(os.path.join(models, "carcasa.json"), "w"), indent=1)
for lang, n in (("es_cl", 0), ("es_es", 0), ("en_us", 1)):
    path = os.path.join(ROOT, "lang", lang + ".json")
    if not os.path.exists(path): continue
    d = json.load(open(path, encoding="utf-8"))
    d["item.lapobla.carcasa"] = "Carcasa" if n == 0 else "Phone Case"
    json.dump(d, open(path, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
print("carcasas listas")
