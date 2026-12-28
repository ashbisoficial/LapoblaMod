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


WOOD, PLANK, LABEL = "tan", "cream", "white"
def P(x): return x
def level_planks(bottoms, thick=1.6, z0=3, z1=14):
    return [box((0.8, b, z0), (15.2, b + thick, z1), PLANK) for b in bottoms]
# --- repisa: pegada a la pared del fondo (sur)
rep = [box((0, 3, 14), (16, 10, 16), "brown"), box((0, 6, 3), (16, 7.6, 14), PLANK), box((0, 7.6, 2.6), (16, 8.2, 3), "brown"),
       box((1.5, 3, 6), (3.5, 6, 14), "brown"), box((12.5, 3, 6), (14.5, 6, 14), "brown")]
model("repisa", rep)
# --- cajon exhibidor (caja abierta con etiquetas al frente)
caj = [box((1, 0, 1), (15, 1.5, 15), WOOD), box((1, 1.5, 1), (15, 8, 2), WOOD), box((1, 1.5, 14), (15, 8, 15), WOOD), box((1, 1.5, 2), (2, 8, 14), WOOD), box((14, 1.5, 2), (15, 8, 14), WOOD),
       box((0.6, 0, 0.6), (2.4, 8.6, 2.4), "brown"), box((13.6, 0, 0.6), (15.4, 8.6, 2.4), "brown"), box((0.6, 0, 13.6), (2.4, 8.6, 15.4), "brown"), box((13.6, 0, 13.6), (15.4, 8.6, 15.4), "brown"),
       box((2.6, 2.4, 0.6), (6.4, 5.6, 1), LABEL), box((9.6, 2.4, 0.6), (13.4, 5.6, 1), LABEL)]
model("cajon_exhibidor", caj)
# --- estante de 3 niveles
est = [box((0, 0, 3), (1.2, 16, 15), "brown"), box((14.8, 0, 3), (16, 16, 15), "brown"), box((1, 0, 14), (15, 16, 15), WOOD)] + level_planks((0, 5.2, 10.4))
model("estante", est)
# --- estante grande (2 bloques): 5 niveles
def grande(half):
    off = 0 if half == "lower" else 16
    bottoms = [b - off for b in (0, 6.4, 12.8, 19.2, 25.6) if -1.6 < b - off < 16]
    e = [box((0, 0, 3), (1.2, 16, 15), "brown"), box((14.8, 0, 3), (16, 16, 15), "brown"), box((1, 0, 14), (15, 16, 15), WOOD)] + level_planks(bottoms)
    if half == "upper": e.append(box((0, 14.4, 3), (16, 16, 15), "brown"))
    return e
model("estante_grande_lower", grande("lower")); model("estante_grande_upper", grande("upper"))
# --- pizarra de precios (de pie) y etiqueta de mesa
piz = [box((1, 4, 6.5), (15, 16, 8.5), WOOD), box((1.8, 4.8, 6.2), (14.2, 15.2, 6.5), "dark"),
       box((2, 0, 9), (3.4, 4.2, 10.2), WOOD), box((12.6, 0, 9), (14, 4.2, 10.2), WOOD), box((7.4, 0, 11), (8.6, 10, 12.2), "brown"),
       box((3, 2.4, 6.4), (13, 3.4, 7.4), WOOD)]
model("cartel_pizarra", piz)
eti = [box((4, 0, 6), (12, 1, 10), "dark"), box((3, 1, 7.5), (13, 8, 8.5), "white"), box((3, 8, 7.5), (13, 9, 8.5), "red"), box((7, 1, 7), (9, 4, 7.5), "silver2")]
model("cartel_etiqueta", eti)

# ---- blockstates
YS = {"north": 0, "east": 90, "south": 180, "west": 270}
def bs(name, models=None):
    v = {}
    for f, y in YS.items():
        for half in ((("lower", models["lower"]), ("upper", models["upper"])) if models else (("", "lapobla:block/" + name),)):
            key = f"facing={f}" + (f",half={half[0]}" if half[0] else "")
            m = half[1] if models else half[1]
            v[key] = {"model": m, **({"y": y} if y else {})}
    wj(os.path.join(A, "blockstates", name + ".json"), {"variants": v})
for n in ("repisa", "cajon_exhibidor", "estante", "cartel_pizarra", "cartel_etiqueta"): bs(n)
bs("estante_grande", {"lower": "lapobla:block/estante_grande_lower", "upper": "lapobla:block/estante_grande_upper"})
# ---- items
wj(os.path.join(A, "models/item/repisa.json"), {"parent": "lapobla:block/repisa"})
wj(os.path.join(A, "models/item/cajon_exhibidor.json"), {"parent": "lapobla:block/cajon_exhibidor"})
wj(os.path.join(A, "models/item/estante.json"), {"parent": "lapobla:block/estante"})
wj(os.path.join(A, "models/item/estante_grande.json"), {"parent": "lapobla:block/estante_grande_lower"})
wj(os.path.join(A, "models/item/cartel_pizarra.json"), {"parent": "lapobla:block/cartel_pizarra"})
wj(os.path.join(A, "models/item/cartel_etiqueta.json"), {"parent": "lapobla:block/cartel_etiqueta"})
# ---- loot
def loot2(name, cond=None):
    c = [cond] if cond else []
    wj(os.path.join(D, f"loot_tables/blocks/{name}.json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"lapobla:{name}"}], "conditions": c}]})
for n in ("repisa", "cajon_exhibidor", "estante", "cartel_pizarra", "cartel_etiqueta"): loot2(n)
loot2("estante_grande", {"condition": "minecraft:block_state_property", "block": "lapobla:estante_grande", "properties": {"half": "lower"}})
# ---- lang
NEW = {"block.lapobla.repisa": "Repisa de tienda", "block.lapobla.cajon_exhibidor": "Cajón exhibidor", "block.lapobla.estante": "Estante de tienda",
       "block.lapobla.estante_grande": "Estante grande (góndola)", "block.lapobla.cartel_pizarra": "Cartel pizarra de precios", "block.lapobla.cartel_etiqueta": "Etiqueta de precio",
       "lapobla.shelf.full": "El estante está lleno.", "lapobla.shelf.placed": "Puesto en exhibición. Mira el ítem y usa /estante precio <monto>.",
       "lapobla.shelf.hint": "Agáchate con un ítem en la mano para exhibirlo.", "lapobla.shelf.empty": "Aquí no hay nada.",
       "lapobla.shelf.noprice_owner": "Sin precio. Mira el ítem y usa /estante precio <monto>.", "lapobla.shelf.notforsale": "Este producto no está a la venta.",
       "lapobla.shelf.yours": "%1$s x%2$s a %3$s (agáchate con la mano vacía para retirarlo)", "lapobla.shelf.bought": "Compraste %1$s por %2$s (%3$s)",
       "lapobla.shelf.notowner": "Este estante no es tuyo.", "lapobla.shelf.pointempty": "Apunta a un ítem del estante.", "lapobla.shelf.notlooking": "Mira un estante (a menos de 6 bloques).",
       "lapobla.shelf.price_set": "Precio de %1$s: %2$s", "lapobla.shelf.price_off": "%1$s ya no está a la venta.",
       "lapobla.sign.set": "Cartel actualizado.", "lapobla.sign.notlooking": "Mira un cartel tuyo (a menos de 6 bloques). Uso: /cartel texto linea1|linea2|linea3"}
for n in ("es_cl", "es_es", "en_us"):
    p = os.path.join(A, "lang", n + ".json"); d = json.load(open(p, encoding="utf-8")) if os.path.exists(p) else {}
    d.update(NEW); wj(p, d)
p = os.path.join(ROOT, "data/minecraft/tags/blocks/mineable/axe.json")
os.makedirs(os.path.dirname(p), exist_ok=True)
t = json.load(open(p)) if os.path.exists(p) else {"replace": False, "values": []}
for n in ("repisa", "cajon_exhibidor", "estante", "estante_grande", "cartel_pizarra"):
    if f"lapobla:{n}" not in t["values"]: t["values"].append(f"lapobla:{n}")
wj(p, t)
print("estantes ok")
