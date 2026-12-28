"""Maquina expendedora, cafetera y caja registradora: texturas de paleta, modelos 3D, blockstates, lang y loot."""
import json, os, random
from PIL import Image
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
A = os.path.join(ROOT, "assets", "lapobla"); D = os.path.join(ROOT, "data", "lapobla")
for p in ("textures/block", "textures/item", "models/block", "models/item", "blockstates", "lang"): os.makedirs(os.path.join(A, p), exist_ok=True)
os.makedirs(os.path.join(D, "loot_tables/blocks"), exist_ok=True)
def wj(p, o): json.dump(o, open(p, "w", encoding="utf-8"), indent=1, ensure_ascii=False)

PAL = ["red", "dark", "glass", "white", "silver", "yellow", "green", "orange", "blue", "black", "brown", "cream", "pink", "silver2", "tan", "coffee"]
COL = {"red": (196, 38, 44), "dark": (36, 38, 44), "glass": (60, 86, 104), "white": (240, 240, 236), "silver": (178, 184, 192), "yellow": (244, 204, 56), "green": (64, 164, 78),
       "orange": (240, 140, 34), "blue": (52, 110, 200), "black": (18, 18, 22), "brown": (110, 70, 42), "cream": (226, 214, 186), "pink": (240, 120, 160), "lgray": (150, 154, 160),
       "tan": (196, 156, 100), "steel": (112, 118, 126), "coffee": (60, 36, 24), "silver2": (150, 154, 160)}
R = random.Random(5); im = Image.new("RGBA", (16, 16))
IDX = {n: i for i, n in enumerate(PAL)}
for n, i in IDX.items():
    sx, sy = (i % 4) * 4, (i // 4) * 4
    for y in range(4):
        for x in range(4):
            k = 1 + R.uniform(-.06, .06); im.putpixel((sx + x, sy + y), tuple(max(0, min(255, int(v * k))) for v in COL[n]) + (255,))
im.save(os.path.join(A, "textures/block/shops_pal.png"))
ALIAS = {"led": "green", "cash": "green", "paper": "white", "lgray": "silver2", "steel": "silver2"}
def uv(n): n = ALIAS.get(n, n); i = IDX[n]; sx, sy = (i % 4) * 4, (i // 4) * 4; return [sx + .5, sy + .5, sx + 3.5, sy + 3.5]
def box(f, t, m, rot=None, dy=0):
    e = {"from": [f[0], f[1] + dy, f[2]], "to": [t[0], t[1] + dy, t[2]], "faces": {k: {"uv": uv(m), "texture": "#p"} for k in ("north", "south", "east", "west", "up", "down")}}
    if rot: ax, ang, o = rot; e["rotation"] = {"origin": [o[0], o[1] + dy, o[2]], "axis": ax, "angle": ang}
    return e
T = {"p": "lapobla:block/shops_pal", "particle": "lapobla:block/shops_pal"}
def model(name, els, folder="block", extra=None):
    d = {"textures": T, "elements": els}
    if extra: d.update(extra)
    wj(os.path.join(A, "models", folder, name + ".json"), d)

# ---------------- expendedora (frente hacia el norte, z pequeño) ----------------
PROD = ["red", "orange", "blue", "yellow", "green", "brown", "pink", "white"]
XS = (3.2, 6.6, 10.0)      # centros (px) de las 3 columnas de productos
def tags(y, z=1.15):
    return [box((XS[c] - 1.4, y, z), (XS[c] + 1.4, y + 0.8, z + 0.4), "white") for c in range(3)] + [box((XS[c] - 1.2, y + 0.15, z - 0.05), (XS[c] + 1.2, y + 0.65, z + 0.05), "yellow") for c in range(3)]
def prods(y, h, seed):
    out = []
    for c in range(3):
        for d in range(2):
            col = PROD[(seed + c * 3 + d) % 8]; z0 = 1.9 + d * 2.8
            out.append(box((XS[c] - 1.3, y, z0), (XS[c] + 1.3, y + h, z0 + 2.4), col))
            out.append(box((XS[c] - 1.0, y + h * 0.55, z0 - 0.05), (XS[c] + 1.0, y + h * 0.85, z0 + 0.0), "white"))
    return out
def vend_lower():
    e = [box((1, 0, 1), (15, 9, 15), "red"), box((0.8, 0, 0.8), (15.2, 1.5, 15.2), "dark"),
         box((1, 9, 8), (15, 16, 15), "red"), box((1, 9, 1), (1.8, 16, 8), "red"), box((12.2, 9, 1), (15, 16, 8), "red"),
         box((1.8, 9, 7.5), (12.2, 16, 8), "dark"), box((1.8, 9.5, 1.6), (12.2, 10.5, 7.5), "silver")]
    e += tags(9.6) + prods(10.5, 4.6, 0) + [box((1.8, 9.5, 0.8), (12.2, 16, 1.0), "glass")]
    e += [box((3, 2.6, 0.4), (11, 7.6, 1), "black"), box((3.4, 3, 0.2), (10.6, 7.2, 0.4), "dark"), box((3.4, 7.2, 0.2), (10.6, 7.6, 0.4), "silver")]      # bandeja de salida
    e += [box((12.4, 3, 0.4), (14.6, 8.2, 1), "dark"), box((12.7, 6.3, 0.2), (14.3, 7.9, 0.4), "led"), box((12.7, 4.6, 0.2), (14.3, 5.8, 0.4), "silver"), box((12.9, 3.4, 0.2), (14.1, 3.9, 0.4), "black")]   # lector de tarjeta y ranura
    return e
def vend_upper(sel=-1):
    e = [box((1, 0, 8), (15, 14, 15), "red"), box((1, 0, 1), (1.8, 14, 8), "red"), box((12.2, 0, 1), (15, 14, 8), "red"), box((1, 13.2, 1), (15, 14, 8), "red"),
         box((1.8, 0, 7.5), (12.2, 13.2, 8), "dark"), box((0.8, 14, 0.8), (15.2, 16, 15.2), "white"),
         box((1.8, 1.2, 1.6), (12.2, 2.2, 7.5), "silver"), box((1.8, 8.9, 1.6), (12.2, 9.9, 7.5), "silver")]
    e += tags(1.3) + tags(9.0) + prods(2.2, 5.6, 3) + prods(9.9, 3.2, 5) + [box((1.8, 1.2, 0.8), (12.2, 13.2, 1.0), "glass")]
    e.append(box((2, 14.3, 0.4), (14, 15.7, 0.8), "dark"))                                    # pantalla LED (el texto lo dibuja el cliente)
    e += [box((12.6, 9.6, 0.4), (14.6, 12.8, 1), "dark"), box((12.9, 10, 0.2), (14.3, 12.4, 0.4), "led")]
    for i in range(9): e.append(box((12.9 + (i % 3) * 0.7, 4.0 + (i // 3) * 1.3, 0.2), (13.4 + (i % 3) * 0.7, 4.9 + (i // 3) * 1.3, 0.4), "silver"))   # teclado
    e += [box((12.8, 8.2, 0.3), (14.4, 8.8, 0.5), "yellow"), box((1.2, 2.2, 0.3), (1.8, 12, 0.6), "silver")]
    return e
model("vending_lower", vend_lower()); model("vending_upper", vend_upper())
items_el = vend_lower() + [dict(e, **{"from": [e["from"][0], e["from"][1] + 16, e["from"][2]], "to": [e["to"][0], e["to"][1] + 16, e["to"][2]]}) for e in vend_upper()]
model("vending_item", items_el, "item", {"display": {"gui": {"rotation": [30, 225, 0], "scale": [0.34, 0.34, 0.34], "translation": [0, -2.5, 0]},
        "ground": {"scale": [0.16, 0.16, 0.16], "translation": [0, 2, 0]}, "fixed": {"rotation": [0, 180, 0], "scale": [0.3, 0.3, 0.3], "translation": [0, -2, 0]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "scale": [0.18, 0.18, 0.18], "translation": [0, 2, 0]}, "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.24, 0.24, 0.24], "translation": [0, -2, 0]}}})
rot = {"north": 0, "east": 90, "south": 180, "west": 270}
v = {}
for f, y in rot.items():
    for half in ("lower", "upper"):
        for s in range(8):
            d = {"model": f"lapobla:block/vending_{half}"}
            if y: d["y"] = y
            v[f"facing={f},half={half},sel={s}"] = d
wj(os.path.join(A, "blockstates/maquina_expendedora.json"), {"variants": v})

# ---------------- cafetera ----------------
def coffee(brewing):
    e = [box((3, 0, 4), (13, 1.5, 12), "black"), box((3.5, 1.5, 9), (12.5, 12, 11.8), "steel"), box((3, 8, 4.5), (13, 12.5, 11.8), "dark"),
         box((3.5, 12.5, 5.5), (12.5, 13.3, 11.3), "steel"), box((6.6, 6.6, 6.2), (9.4, 8, 7.6), "silver"),
         box((4.2, 10, 3.9), (5.6, 11.4, 4.5), "led" if brewing else "red"), box((6.5, 10, 3.9), (7.9, 11.4, 4.5), "silver"), box((8.8, 10, 3.9), (10.2, 11.4, 4.5), "silver"),
         box((3.5, 1.5, 4.5), (12.5, 2, 9), "lgray"), box((4, 1.5, 4.7), (12, 1.8, 8.8), "dark")]
    e += [box((6, 2, 5.5), (10, 3, 8.5), "white"), box((6.3, 3, 5.8), (9.7, 6.8, 8.2), "glass")]
    e.append(box((6.4, 3, 5.9), (9.6, 5.6 if brewing else 3.8, 8.1), "coffee"))
    e.append(box((9.7, 3.6, 6.8), (10.5, 5.6, 7.2), "black"))
    if brewing: e.append(box((7.8, 6.3, 6.8), (8.2, 7.3, 7.2), "coffee"))
    return e
model("cafetera", coffee(False)); model("cafetera_brewing", coffee(True))
model("cafetera_item", coffee(False), "item", {"display": {"gui": {"rotation": [30, 225, 0], "scale": [1.1, 1.1, 1.1], "translation": [0, -1, 0]}, "ground": {"scale": [0.5, 0.5, 0.5]}, "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "scale": [0.4, 0.4, 0.4]}, "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.5, 0.5, 0.5]}}})
v = {}
for f, y in rot.items():
    for b in ("true", "false"):
        d = {"model": "lapobla:block/cafetera_brewing" if b == "true" else "lapobla:block/cafetera"}
        if y: d["y"] = y
        v[f"brewing={b},facing={f}"] = d
wj(os.path.join(A, "blockstates/cafetera.json"), {"variants": v})

# ---------------- caja registradora ----------------
def register(opened):
    e = [box((2, 0, 3), (14, 4.5, 13), "cream"), box((2.2, 0.2, 2.8), (13.8, 4.3, 3), "tan"), box((2.4, 4.5, 4), (13.6, 6.4, 12), "cream")]
    e.append(box((3, 6.4, 4.6), (13, 7.2, 11.4), "dark"))                                        # teclado
    for r in range(3):
        for c in range(5): e.append(box((3.6 + c * 1.8, 7.2, 5.2 + r * 1.9), (4.8 + c * 1.8, 7.5, 6.4 + r * 1.9), "white" if (r + c) % 4 else "green"))
    e.append(box((4, 6.4, 9.6), (12, 7.2, 11.4), "steel", None))
    e.append(box((3, 7.0, 10.6), (13, 12.5, 11.6), "dark", ("x", -22.5, (8, 7, 11))))               # pantalla inclinada
    e.append(box((3.5, 7.8, 10.3), (12.5, 11.9, 10.7), "led" if opened else "glass", ("x", -22.5, (8, 7, 11))))
    e.append(box((5, 6.4, 11.8), (11, 8.8, 12.6), "paper")) if False else None
    e.append(box((5.5, 4.5, 11.8), (10.5, 5.8, 12.8), "black"))                                  # impresora de boleta
    e.append(box((6, 4.5, 12.8), (10, 5.6, 13.0), "paper")) if not opened else e.append(box((6.2, 3.0, 12.8), (9.8, 5.6, 13.1), "paper"))
    d = 0 if not opened else -3.5                                                                  # cajon
    e.append(box((3, 0.6, 1.0 + d), (13, 3.4, 3.0 + d if opened else 3.0), "tan"))
    e.append(box((6.5, 1.6, 0.8 + d), (9.5, 2.4, 1.0 + d), "silver"))
    if opened:
        e.append(box((3.4, 3.4, 0.2), (12.6, 3.7, 3.2), "cash")); e.append(box((4, 3.7, 0.6), (8, 3.95, 3.0), "orange"))
    return [x for x in e if x]
model("caja_registradora", register(False)); model("caja_registradora_open", register(True))
model("caja_registradora_item", register(False), "item", {"display": {"gui": {"rotation": [30, 225, 0], "scale": [1.25, 1.25, 1.25], "translation": [0, -2, 0]}, "ground": {"scale": [0.5, 0.5, 0.5]}, "fixed": {"rotation": [0, 180, 0], "scale": [1.1, 1.1, 1.1]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "scale": [0.4, 0.4, 0.4]}, "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.5, 0.5, 0.5]}}})
v = {}
for f, y in rot.items():
    for b in ("true", "false"):
        d = {"model": "lapobla:block/caja_registradora_open" if b == "true" else "lapobla:block/caja_registradora"}
        if y: d["y"] = y
        v[f"facing={f},open={b}"] = d
wj(os.path.join(A, "blockstates/caja_registradora.json"), {"variants": v})
# boleta (papel con recibo)
b = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
for y in range(1, 15):
    for x in range(4, 12): b.putpixel((x, y), (250, 248, 240, 255) if (x in (4, 11) or y in (1,)) is False else (214, 212, 204, 255))
for y in range(3, 13, 2):
    for x in range(5, 11 - (y % 4 == 3) * 2): b.putpixel((x, y), (90, 90, 96, 255))
for x in range(4, 12): b.putpixel((x, 14), (214, 212, 204, 255)) if x % 2 else None
b.save(os.path.join(A, "textures/item/boleta.png"))
wj(os.path.join(A, "models/item/boleta.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "lapobla:item/boleta"}})

# loot
def loot(name, extra=None):
    cond = [{"condition": "minecraft:survives_explosion"}]
    if extra: cond.insert(0, extra)
    wj(os.path.join(D, f"loot_tables/blocks/{name}.json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"lapobla:{name}"}], "conditions": cond}]})
loot("maquina_expendedora", {"condition": "minecraft:block_state_property", "block": "lapobla:maquina_expendedora", "properties": {"half": "lower"}})
loot("cafetera"); loot("caja_registradora")
p = os.path.join(ROOT, "data/minecraft/tags/blocks/mineable/pickaxe.json"); t = json.load(open(p))
for n in ("maquina_expendedora", "cafetera", "caja_registradora"):
    if f"lapobla:{n}" not in t["values"]: t["values"].append(f"lapobla:{n}")
json.dump(t, open(p, "w"), indent=2)
LANG = {"block.lapobla.maquina_expendedora": "Máquina expendedora", "block.lapobla.cafetera": "Cafetera", "block.lapobla.caja_registradora": "Caja registradora", "item.lapobla.boleta": "Boleta",
        "lapobla.shop.no_money": "No te alcanza: cuesta %s.", "lapobla.shop.bought": "Compraste %s por %s (%s).", "lapobla.shop.select": "%s — %s  (agachado + clic: cambiar producto)",
        "lapobla.shop.unavailable": "Producto no disponible.", "lapobla.shop.pay_card": "tarjeta", "lapobla.shop.pay_cash": "efectivo",
        "lapobla.coffee.loaded": "Cargaste granos de café.", "lapobla.coffee.empty": "No tiene granos de café. Carga granos de cacao/café.", "lapobla.coffee.ready": "Café listo.",
        "lapobla.coffee.brewing": "Preparando café...", "lapobla.coffee.unavailable": "Falta el mod de cocteleria para el café.", "lapobla.coffee.full": "Ya está lleno.",
        "lapobla.reg.noowner": "Esta caja no tiene dueño.", "lapobla.reg.nocharge": "La caja no tiene un cobro pendiente.", "lapobla.reg.charge_set": "Cobro fijado: %s. El cliente hace clic derecho con tarjeta o efectivo.",
        "lapobla.reg.paid": "Pagaste %s en %s (%s). Toma tu boleta.", "lapobla.reg.sold": "%s pagó %s.", "lapobla.reg.summary": "Caja de %s: %s ventas, total %s. Pendiente: %s.",
        "lapobla.reg.closed": "Caja cerrada: %s ventas por %s. Contadores en cero.", "lapobla.reg.notlooking": "Mira una caja registradora tuya (a menos de 6 bloques).", "lapobla.reg.notowner": "Esa caja no es tuya.",
        "lapobla.boleta.shop": "Comercio: %s", "lapobla.boleta.total": "Total: %s", "lapobla.boleta.method": "Pago con %s", "lapobla.boleta.folio": "Folio N° %s"}
for n in ("es_cl", "es_es", "en_us"):
    p = os.path.join(A, "lang", n + ".json"); d = json.load(open(p, encoding="utf-8")) if os.path.exists(p) else {}
    d.update(LANG); json.dump(d, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
print("ok")
