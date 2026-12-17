"""Sello de sangre del Vampiro, dibujado como tinta: trazos de ancho irregular, gotas, salpicaduras y marcas angulosas
que no repiten. Nada de anillos perfectos ni runas de fuente."""
import math, random, sys
from PIL import Image, ImageDraw, ImageFilter

N = 1024
C = N // 2
rnd = random.Random(7)
DARK = (46, 4, 10)
BLOOD = (142, 14, 28)
WET = (206, 46, 58)

layers = {k: Image.new('RGBA', (N, N), (0, 0, 0, 0)) for k in ('dark', 'blood', 'wet')}
draw = {k: ImageDraw.Draw(v) for k, v in layers.items()}


def blob(x, y, r, kinds=('dark', 'blood')):
    for k in kinds:
        d = draw[k]
        rr = r * (1.0 if k == 'dark' else 0.78 if k == 'blood' else 0.4)
        off = 0 if k != 'wet' else -r * 0.18
        d.ellipse((x - rr + off, y - rr + off, x + rr + off, y + rr + off), fill={'dark': DARK, 'blood': BLOOD, 'wet': WET}[k] + (255,))


def stroke(points, width, wob=0.18, kinds=('dark', 'blood', 'wet')):
    """Trazo de pincel: círculos de radio variable a lo largo de la poligonal."""
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        L = max(1.0, math.hypot(x1 - x0, y1 - y0))
        steps = int(L / 2) + 1
        for s in range(steps):
            t = s / steps
            x = x0 + (x1 - x0) * t
            y = y0 + (y1 - y0) * t
            r = width * (1.0 + rnd.uniform(-wob, wob))
            blob(x, y, r, kinds if 'wet' in kinds and rnd.random() < 0.5 else ('dark', 'blood'))


def arc(cx, cy, r, a0, a1, width, wob_r=0.012, step=0.02):
    pts = []
    a = a0
    drift = rnd.uniform(0, 6.28)
    while a <= a1:
        rr = r * (1.0 + wob_r * math.sin(a * 5 + drift) + 0.5 * wob_r * math.sin(a * 11 + drift * 2))
        pts.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr))
        a += step
    stroke(pts, width)


def drop(x, y, ang, length, w):
    """Gota alargada que apunta a `ang`: cuerpo redondo y cola fina."""
    for i in range(20):
        t = i / 19.0
        r = w * (1.0 - t) ** 0.8 + 1.5
        blob(x + math.cos(ang) * length * t, y + math.sin(ang) * length * t, r)
    blob(x, y, w * 1.05)


# --- aro exterior: tres tramos con huecos desparejos, como arrancado a mano
gaps = [(0.35, 0.50), (2.30, 2.46), (4.20, 4.52)]
start = 0.0
for g0, g1 in gaps + [(6.283, 6.283)]:
    if g0 - start > 0.05:
        arc(C, C, 468, start + 0.02, g0, 15)
    start = g1
arc(C, C, 446, 0.5, 2.3, 5)
arc(C, C, 446, 2.5, 4.2, 5)
arc(C, C, 446, 4.55, 6.2, 5)

# --- gotas hacia el centro entre los huecos
for k in range(9):
    a = k * 6.283 / 9 + rnd.uniform(-0.08, 0.08)
    drop(C + math.cos(a) * 418, C + math.sin(a) * 418, a + math.pi, rnd.uniform(46, 70), rnd.uniform(9, 14))

# --- marcas angulosas (una escritura inventada: trazos rectos con remates)
for ring_r, count, size in ((352, 22, 26), (318, 17, 20)):
    for k in range(count):
        a = k * 6.283 / count + rnd.uniform(-0.07, 0.07)
        x, y = C + math.cos(a) * ring_r, C + math.sin(a) * ring_r
        ca, sa = math.cos(a), math.sin(a)
        pts = []
        cur = (x, y)
        for seg in range(rnd.choice((2, 3, 3, 4))):
            ang = a + rnd.choice((-1.57, 1.57, 0.0, 0.8, -0.8)) + rnd.uniform(-0.2, 0.2)
            ln = rnd.uniform(0.6, 1.3) * size
            pts.append(cur)
            cur = (cur[0] + math.cos(ang) * ln, cur[1] + math.sin(ang) * ln)
        pts.append(cur)
        stroke(pts, 4.4, wob=0.3)

# --- aro intermedio fino con una interrupción
arc(C, C, 288, 0.4, 5.6, 6)
arc(C, C, 276, 0.9, 5.2, 3.2)

# --- vórtice central: tres cuchillas curvas que giran alrededor de una gota
for k in range(3):
    a0 = k * 2.0944
    pts = []
    for i in range(46):
        t = i / 45.0
        ang = a0 + t * 1.9
        r = 36 + t * 190
        pts.append((C + math.cos(ang) * r, C + math.sin(ang) * r))
    # cada cuchilla se afina hacia la punta
    for i in range(len(pts) - 1):
        t = i / 45.0
        w = 17 * (1.0 - t) ** 0.75 + 2.5
        stroke([pts[i], pts[i + 1]], w, wob=0.2)
    # contra-curva interior
    pts2 = []
    for i in range(30):
        t = i / 29.0
        ang = a0 + 0.35 + t * 1.45
        r = 52 + t * 120
        pts2.append((C + math.cos(ang) * r, C + math.sin(ang) * r))
    stroke(pts2, 3.4, wob=0.3, kinds=('dark', 'blood'))
drop(C, C - 6, math.pi / 2, 0, 34)
blob(C - 8, C - 16, 9, ('wet',))

# --- salpicaduras alrededor, más densas hacia el borde
for _ in range(140):
    a = rnd.uniform(0, 6.283)
    r = rnd.uniform(240, 500) if rnd.random() < 0.6 else rnd.uniform(120, 240)
    s = rnd.choice((2, 2, 3, 3, 4, 6, 9)) * (0.7 if r < 240 else 1.0)
    blob(C + math.cos(a) * r, C + math.sin(a) * r, s, ('dark', 'blood'))

# --- sangre vieja: oscurecer parches
out = Image.new('RGBA', (N, N), (0, 0, 0, 0))
for k in ('dark', 'blood', 'wet'):
    out.alpha_composite(layers[k])
# borde irregular: un poco de desenfoque y umbral recupera la forma de tinta
a = out.split()[3].filter(ImageFilter.GaussianBlur(2.2)).point(lambda v: 255 if v > 120 else int(v * 2.1))
out.putalpha(a)
glow = Image.new('RGBA', (N, N), (0, 0, 0, 0))
mask = out.split()[3].filter(ImageFilter.GaussianBlur(14)).point(lambda v: int(v * 0.22))
glow.paste((220, 30, 44, 255), (0, 0), mask)
final = Image.new('RGBA', (N, N), (0, 0, 0, 0))
final.alpha_composite(glow)
final.alpha_composite(out)
final = final.resize((256, 256), Image.LANCZOS)
final.save(sys.argv[1] if len(sys.argv) > 1 else 'glyph_blood.png')
bg = Image.new('RGBA', final.size, (58, 60, 52, 255))
bg.alpha_composite(final)
bg.save(sys.argv[2] if len(sys.argv) > 2 else 'glyph_preview.png')
