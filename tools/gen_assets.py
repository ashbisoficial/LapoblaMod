"""Genera texturas, modelos y blockstate del cajero y la billetera. Uso: python3 -I tools/gen_assets.py
Todo sale de aqui para poder cambiar colores o medidas y regenerar."""
import json, os, random
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
TEX = os.path.join(ROOT, "assets", "lapobla", "textures")
MOD = os.path.join(ROOT, "assets", "lapobla", "models")
for d in (TEX + "/block", TEX + "/item", MOD + "/block", MOD + "/item", ROOT + "/assets/lapobla/blockstates",
          ROOT + "/assets/lapobla/lang", ROOT + "/data/lapobla/loot_tables/blocks",
          ROOT + "/data/minecraft/tags/blocks/mineable", ROOT + "/data/minecraft/tags/blocks"):
    os.makedirs(d, exist_ok=True)

def wj(path, obj):
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)

random.seed(7)
STEEL = [(122, 128, 136), (112, 118, 126), (132, 138, 146)]
DARK = (38, 40, 46)
EDGE = (84, 90, 98)

def steel(w=16, h=16):
    im = Image.new("RGBA", (w, h))
    px = im.load()
    for y in range(h):
        for x in range(w):
            px[x, y] = random.choice(STEEL) + (255,)
    return im

def border(im, col=EDGE):
    d = ImageDraw.Draw(im)
    w, h = im.size
    d.rectangle([0, 0, w - 1, h - 1], outline=col)
    return im

def save(im, rel):
    im.save(os.path.join(TEX, rel))

# ---------------------------------------------------------------- texturas del bloque
body = border(steel())
save(body, "block/atm_body.png")

# frente de abajo: panel liso con tornillos (el teclado y la bandeja son piezas aparte)
fl = border(steel())
d = ImageDraw.Draw(fl)
for p in ((1, 1), (14, 1), (1, 14), (14, 14)):
    d.point(p, fill=(60, 64, 70, 255))
d.rectangle([2, 7, 13, 8], fill=(70, 76, 84, 255))  # junta
save(fl, "block/atm_front_lower.png")

# teclado 3x4 + lector de tarjeta (pieza 10x3 px: se dibuja a 16x16 con uv recortado)
kp = Image.new("RGBA", (16, 16), DARK + (255,))
d = ImageDraw.Draw(kp)
d.rectangle([0, 0, 15, 15], outline=(20, 22, 26, 255))
for r in range(3):
    for c in range(4):
        x, y = 1 + c * 3 + (1 if c > 1 else 0) * 0, 2 + r * 4
        d.rectangle([x + 1, y, x + 2, y + 2], fill=(200, 204, 210, 255))
d.rectangle([13, 2, 14, 5], fill=(60, 180, 90, 255))     # verde confirmar
d.rectangle([13, 7, 14, 10], fill=(210, 70, 60, 255))    # rojo cancelar
save(kp, "block/atm_keypad.png")

# bandeja cerrada / abierta
cc = Image.new("RGBA", (16, 16), (70, 74, 82, 255))
d = ImageDraw.Draw(cc)
d.rectangle([0, 0, 15, 15], outline=(30, 32, 36, 255))
d.rectangle([2, 6, 13, 9], fill=(14, 14, 16, 255))
d.rectangle([2, 5, 13, 5], fill=(150, 156, 164, 255))
save(cc, "block/atm_cash_closed.png")
co = Image.new("RGBA", (16, 16), (24, 24, 28, 255))
d = ImageDraw.Draw(co)
d.rectangle([0, 0, 15, 15], outline=(60, 64, 70, 255))
d.rectangle([2, 3, 13, 12], fill=(8, 8, 10, 255))
save(co, "block/atm_cash_open.png")

# billetes que sobresalen
bills = Image.new("RGBA", (16, 16), (96, 176, 104, 255))
d = ImageDraw.Draw(bills)
d.rectangle([0, 0, 15, 15], outline=(40, 110, 56, 255))
d.rectangle([2, 4, 13, 11], outline=(200, 236, 190, 255))
d.ellipse([6, 5, 9, 10], fill=(200, 236, 190, 255))
for y in (3, 12):
    d.line([1, y, 14, y], fill=(70, 140, 80, 255))
save(bills, "block/atm_bills.png")

# frente de arriba: marco oscuro (la pantalla es una pieza aparte con textura animada)
fu = border(steel())
d = ImageDraw.Draw(fu)
d.rectangle([1, 1, 14, 14], fill=(54, 58, 66, 255))
d.rectangle([1, 1, 14, 14], outline=(30, 32, 36, 255))
save(fu, "block/atm_front_upper.png")

# letrero ATM (pieza 10x2 px)
sg = Image.new("RGBA", (16, 16), (24, 70, 150, 255))
d = ImageDraw.Draw(sg)
d.rectangle([0, 0, 15, 15], outline=(240, 240, 250, 255))
# letras A T M, 3x5 px cada una
A = ["010", "101", "111", "101", "101"]
T = ["111", "010", "010", "010", "010"]
M = ["10001", "11011", "10101", "10001", "10001"]
def glyph(g, ox, oy):
    for yy, row in enumerate(g):
        for xx, ch in enumerate(row):
            if ch == "1":
                d.point((ox + xx, oy + yy), fill=(250, 250, 255, 255))
glyph(A, 1, 5); glyph(T, 5, 5); glyph(M, 9, 5)
save(sg, "block/atm_sign.png")

# pantallas animadas: 16x12 utiles por cuadro, 4 cuadros en tira de 16x64
def screen_strip(frames):
    strip = Image.new("RGBA", (16, 64))
    for i, f in enumerate(frames):
        strip.paste(f, (0, 16 * i))
    return strip

def frame_idle(i):
    im = Image.new("RGBA", (16, 16), (8, 22, 40, 255))
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, 15, 11], fill=(10, 36, 66, 255))
    d.rectangle([1, 1, 14, 3], fill=(24, 90, 160, 255))        # barra superior
    d.rectangle([5, 5, 10, 9], fill=(230, 230, 240, 255))       # tarjeta
    d.rectangle([5, 6, 10, 6], fill=(60, 60, 70, 255))
    arrow = [(7, 4), (8, 4)] if i % 2 == 0 else []             # flecha parpadea
    for p in arrow:
        d.point(p, fill=(250, 220, 60, 255))
    if i >= 2:
        d.rectangle([2, 10, 13, 10], fill=(90, 190, 255, 255))  # cursor
    return im

def frame_active(i):
    im = Image.new("RGBA", (16, 16), (8, 22, 40, 255))
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, 15, 11], fill=(8, 60, 36, 255))
    d.rectangle([1, 1, 14, 3], fill=(40, 170, 90, 255))
    for k in range(3):                                          # billetes que salen
        off = (i + k) % 4
        d.rectangle([3 + k * 3, 4 + off, 5 + k * 3, 6 + off], fill=(200, 240, 200, 255))
    d.rectangle([2, 10, 13, 10], fill=(250, 220, 60, 255) if i % 2 == 0 else (40, 120, 70, 255))
    return im

save(screen_strip([frame_idle(i) for i in range(4)]), "block/atm_screen_idle.png")
save(screen_strip([frame_active(i) for i in range(4)]), "block/atm_screen_active.png")
for n in ("idle", "active"):
    wj(os.path.join(TEX, "block", f"atm_screen_{n}.png.mcmeta"), {"animation": {"frametime": 8, "interpolate": False}})

# ---------------------------------------------------------------- iconos de item
def icon_wallet():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle([2, 4, 13, 12], fill=(122, 74, 40, 255), outline=(70, 40, 20, 255))
    d.rectangle([3, 5, 12, 6], fill=(150, 96, 56, 255))
    d.rectangle([2, 8, 13, 8], fill=(70, 40, 20, 255))
    d.rectangle([10, 7, 13, 10], fill=(160, 110, 66, 255), outline=(70, 40, 20, 255))
    d.point((11, 8), fill=(240, 200, 60, 255))
    d.rectangle([4, 3, 8, 3], fill=(96, 176, 104, 255))         # billete asomando
    return im
save(icon_wallet(), "item/billetera.png")

def icon_atm():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle([4, 0, 11, 15], fill=(122, 128, 136, 255), outline=(60, 64, 70, 255))
    d.rectangle([5, 2, 10, 6], fill=(24, 120, 210, 255), outline=(20, 30, 50, 255))
    d.rectangle([5, 8, 10, 10], fill=(38, 40, 46, 255))
    d.rectangle([6, 13, 9, 13], fill=(8, 8, 10, 255))
    return im
save(icon_atm(), "item/atm.png")

# ---------------------------------------------------------------- modelos
def box(f, t, tex, faces=None, uvfaces=None):
    """Caja de f a t. tex: dict cara->textura (o una sola). Las caras sin textura no se dibujan."""
    x1, y1, z1 = f; x2, y2, z2 = t
    uv = {
        "north": [x1, 16 - y2, x2, 16 - y1], "south": [x1, 16 - y2, x2, 16 - y1],
        "east": [z1, 16 - y2, z2, 16 - y1], "west": [z1, 16 - y2, z2, 16 - y1],
        "up": [x1, z1, x2, z2], "down": [x1, z1, x2, z2],
    }
    # coordenadas uv dentro de 0..16
    for k, v in uv.items():
        uv[k] = [max(0, min(16, c)) for c in v]
    if uvfaces:
        uv.update(uvfaces)
    out = {}
    for face in ("north", "south", "east", "west", "up", "down"):
        name = tex.get(face) if isinstance(tex, dict) else tex
        if name:
            out[face] = {"uv": uv[face], "texture": "#" + name}
    return {"from": list(f), "to": list(t), "faces": out}

def model(path, textures, elements):
    wj(os.path.join(MOD, "block", path + ".json"),
       {"textures": textures, "elements": elements})

B = lambda n: "lapobla:block/" + n
base_tex = {"body": B("atm_body"), "particle": B("atm_body")}

def lower(dispensing):
    el = []
    el.append(box((1, 0, 1), (15, 16, 15), {"north": "front", "south": "body", "east": "body", "west": "body", "up": "body", "down": "body"}))
    # teclado: losa que sobresale 1 px, uv completo para ver el dibujo
    el.append(box((3, 9, 0), (13, 12, 1), {"north": "kp", "up": "body", "east": "body", "west": "body", "down": "body"},
                  uvfaces={"north": [0, 0, 16, 16]}))
    if not dispensing:
        el.append(box((4, 3, 0.5), (12, 6, 1), {"north": "cash"}, uvfaces={"north": [0, 0, 16, 16]}))
    else:
        # bandeja abierta hacia afuera y billetes asomando
        el.append(box((4, 3, 0), (12, 6, 1), {"north": "open", "up": "body", "down": "body", "east": "body", "west": "body"},
                      uvfaces={"north": [0, 0, 16, 16]}))
        el.append(box((5, 4, -2), (11, 5, 1), {"north": "bills", "up": "bills", "down": "bills", "east": "bills", "west": "bills"},
                      uvfaces={"north": [0, 0, 16, 16], "up": [0, 0, 16, 16], "down": [0, 0, 16, 16], "east": [0, 0, 16, 16], "west": [0, 0, 16, 16]}))
    return el

t_lower = dict(base_tex, front=B("atm_front_lower"), kp=B("atm_keypad"), cash=B("atm_cash_closed"),
               open=B("atm_cash_open"), bills=B("atm_bills"))
model("atm_lower", t_lower, lower(False))
model("atm_lower_dispensing", t_lower, lower(True))

def upper(screen):
    el = []
    el.append(box((1, 0, 1), (15, 14, 15), {"north": "front", "south": "body", "east": "body", "west": "body", "down": "body"}))
    el.append(box((0, 14, 0), (16, 16, 16), {"north": "body", "south": "body", "east": "body", "west": "body", "up": "body", "down": "body"}))
    el.append(box((3, 14, -0.01), (13, 16, 0), {"north": "sign"}, uvfaces={"north": [0, 0, 16, 16]}))
    # pantalla 12x9 px con la textura animada (se usan 16x12 de los 16x16 de cada cuadro)
    el.append(box((2, 3, 0.4), (14, 12, 1), {"north": "screen", "up": "body", "east": "body", "west": "body", "down": "body"},
                  uvfaces={"north": [0, 0, 16, 12]}))
    return el

t_upper = dict(base_tex, front=B("atm_front_upper"), sign=B("atm_sign"))
model("atm_upper", dict(t_upper, screen=B("atm_screen_idle")), upper(False))
model("atm_upper_active", dict(t_upper, screen=B("atm_screen_active")), upper(True))

# item models
wj(os.path.join(MOD, "item", "billetera.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "lapobla:item/billetera"}})
wj(os.path.join(MOD, "item", "atm.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "lapobla:item/atm"}})

# blockstate
rot = {"north": 0, "east": 90, "south": 180, "west": 270}
variants = {}
for disp in ("false", "true"):
    for facing, y in rot.items():
        for half in ("lower", "upper"):
            name = ("atm_lower_dispensing" if disp == "true" else "atm_lower") if half == "lower" \
                else ("atm_upper_active" if disp == "true" else "atm_upper")
            v = {"model": "lapobla:block/" + name}
            if y:
                v["y"] = y
            variants[f"dispensing={disp},facing={facing},half={half}"] = v
wj(ROOT + "/assets/lapobla/blockstates/atm.json", {"variants": variants})

# lang
es = {"block.lapobla.atm": "Cajero automático", "item.lapobla.billetera": "Billetera", "itemGroup.lapobla": "La Pobla"}
en = {"block.lapobla.atm": "ATM", "item.lapobla.billetera": "Wallet", "itemGroup.lapobla": "La Pobla"}
wj(ROOT + "/assets/lapobla/lang/es_cl.json", es)
wj(ROOT + "/assets/lapobla/lang/es_es.json", es)
wj(ROOT + "/assets/lapobla/lang/en_us.json", en)

# loot table: solo la mitad de abajo suelta el cajero
wj(ROOT + "/data/lapobla/loot_tables/blocks/atm.json", {
    "type": "minecraft:block",
    "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "lapobla:atm"}],
               "conditions": [{"condition": "minecraft:block_state_property", "block": "lapobla:atm", "properties": {"half": "lower"}},
                              {"condition": "minecraft:survives_explosion"}]}]})
wj(ROOT + "/data/minecraft/tags/blocks/mineable/pickaxe.json", {"replace": False, "values": ["lapobla:atm"]})
print("ok")
