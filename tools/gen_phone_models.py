"""Genera los modelos 3D de mano de cada telefono (modelo x carcasa) y las reglas de telefono.json."""
import json, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "lapobla")
MI = os.path.join(ROOT, "models", "item")
CASES = ["clasica", "rosa", "azul", "verde", "roja", "dorada", "morada", "blanca"]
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
    for mi, m in enumerate(MODELS):
        name = f"telefono_{c}" if m == "lite" else f"telefono_{m}_{c}"
        model = {"gui_light": "front",
                 "textures": {"face": f"lapobla:item/phone_face_{c}", "back": f"lapobla:item/phone_back_{c}",
                              "edge": f"lapobla:item/phone_edge_{c}", "lens": "lapobla:item/phone_lens",
                              "particle": f"lapobla:item/phone_edge_{c}"},
                 "elements": build(m), "display": display_for(m)}
        json.dump(model, open(os.path.join(MI, name + ".json"), "w"), indent=1)
        overrides.append({"predicate": {"lapobla:case": ci, "lapobla:model": mi}, "model": f"lapobla:item/{name}"})

base = json.load(open(os.path.join(MI, "telefono_clasica.json")))
base["overrides"] = overrides
json.dump(base, open(os.path.join(MI, "telefono.json"), "w"), indent=1)
print("modelos generados", len(overrides))
