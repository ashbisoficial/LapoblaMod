"""Pack de recursos MTR 'Metro de Chile': trenes con los colores de cada linea (L1..L6), usando el modelo M-Train de MTR como base.
Uso: python3 tools/gen_metro_chile.py <MTR.jar>  -> addons/metro-chile/Metro de Chile (MTR)/ y .zip"""
import json, os, sys, zipfile, copy, colorsys, io
import numpy as np
from PIL import Image
jar = sys.argv[1]
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "addons", "metro-chile", "Metro de Chile (MTR)")
os.makedirs(os.path.join(OUT, "assets/mtr/textures/vehicle"), exist_ok=True)
z = zipfile.ZipFile(jar)
base = json.loads(z.read("assets/mtr/mtr_custom_resources.json"))
tex = Image.open(io.BytesIO(z.read("assets/mtr/textures/vehicle/m_train.png"))).convert("RGBA")
LINES = {"l1": ("Línea 1", "E4002B"), "l2": ("Línea 2", "FFC20E"), "l3": ("Línea 3", "7B4A2A"), "l4": ("Línea 4", "1F4E9C"),
         "l4a": ("Línea 4A", "4AA8E0"), "l5": ("Línea 5", "00A650"), "l6": ("Línea 6", "8E3B97")}
def recolor(img, hexcol):
    a = np.array(img).astype(np.float32) / 255.0
    r, g, b, al = a[..., 0], a[..., 1], a[..., 2], a[..., 3]
    mx = a[..., :3].max(-1); mn = a[..., :3].min(-1); s = np.where(mx > 0, (mx - mn) / np.maximum(mx, 1e-6), 0)
    red = (r > g * 1.7) & (r > b * 1.7) & (s > 0.45) & (mx > 0.3) & (al > 0.5)
    tr, tg, tb = (int(hexcol[i:i + 2], 16) / 255.0 for i in (0, 2, 4))
    th, ts, tv = colorsys.rgb_to_hsv(tr, tg, tb)
    out = a.copy()
    v = mx / max(mx[red].max() if red.any() else 1, 1e-6)
    for i, (rr, gg, bb) in enumerate(zip(*[(np.clip(v, 0, 1) * c) for c in (tr, tg, tb)])):
        pass
    k = np.clip(v, 0, 1.2)
    for ch, c in enumerate((tr, tg, tb)): out[..., ch] = np.where(red, np.clip(c * k, 0, 1), a[..., ch])
    return Image.fromarray((out * 255).astype(np.uint8), "RGBA")
fam = [v for v in base["vehicles"] if "family:m_train" in v["tags"] and "small" not in v["id"] and "mini" not in v["id"]]
vehicles = []
for key, (name, col) in LINES.items():
    recolor(tex, col).save(os.path.join(OUT, f"assets/mtr/textures/vehicle/metrochile_{key}.png"))
    for v in fam:
        n = copy.deepcopy(v)
        suffix = v["id"].replace("m_train_", "")
        n["id"] = f"metrochile_{key}_{suffix}"
        n["name"] = f"Metro de Chile {name} ({suffix.replace('_', ' ')})"
        n["color"] = col
        n["tags"] = [t for t in n["tags"] if not t.startswith(("family:", "iso_3166:"))] + [f"family:metrochile_{key}", "iso_3166:CL"]
        for m in n["models"]:
            if m["textureResource"].endswith("m_train.png"): m["textureResource"] = f"mtr:textures/vehicle/metrochile_{key}.png"
        n.pop("wikipediaArticle", None)
        vehicles.append(n)
json.dump({"vehicles": vehicles, "signs": [], "rails": [], "objects": [], "lifts": []}, open(os.path.join(OUT, "assets/mtr/mtr_custom_resources.json"), "w"), indent=1)
json.dump({"pack": {"description": "Metro de Chile para MTR (La Pobla)", "pack_format": 15}}, open(os.path.join(OUT, "pack.mcmeta"), "w"), indent=1)
Image.new("RGBA", (128, 128), (228, 0, 43, 255)).save(os.path.join(OUT, "pack.png"))
open(os.path.join(OUT, "LEEME.txt"), "w", encoding="utf-8").write("""METRO DE CHILE para Minecraft Transit Railway (MTR 4, Minecraft 1.20.1)

Instalación: copia esta carpeta (o el .zip) en resourcepacks y actívala. Al crear un tren en el depósito aparecen
los vehículos "Metro de Chile Línea X" (cabina, vagón, doble cabina) con la franja de cada línea.

Colores de línea para las rutas (pégalos en el color de la ruta en el panel de MTR):
  Línea 1  rojo      E4002B     Línea 4   azul          1F4E9C
  Línea 2  amarillo  FFC20E     Línea 4A  celeste       4AA8E0
  Línea 3  café      7B4A2A     Línea 5   verde         00A650
                                Línea 6   morado        8E3B97

Nota: usa el modelo M-Train de MTR como base (no es una réplica exacta del NS-74); solo cambia los colores.
Un modelo NS-74 propio requiere modelarlo en Blockbench.
""")
zp = os.path.join(os.path.dirname(OUT), "Metro de Chile MTR.zip")
with zipfile.ZipFile(zp, "w", zipfile.ZIP_DEFLATED) as zf:
    for root, _, files in os.walk(OUT):
        for f in files:
            full = os.path.join(root, f); zf.write(full, os.path.relpath(full, OUT))
print(len(vehicles), "vehiculos", os.path.getsize(zp) // 1024, "KB")
