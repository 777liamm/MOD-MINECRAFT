"""Kit de estructuras: se dibujan bloque por bloque, se exportan al formato de estructura de Minecraft (.nbt)
y se previsualizan en isométrico sin abrir el juego. y=0 es el piso; los cimientos los agrega el juego."""
import gzip, math, struct
from PIL import Image, ImageDraw

DATA_VERSION = 3465  # 1.20.1


class S:
    def __init__(self, name):
        self.name = name
        self.blocks = {}      # (x,y,z) -> (id, props, nbt)
        self.residents = []   # (x,y,z,kind)

    # --- dibujo ---
    def set(self, x, y, z, block, nbt=None, **props):
        if block is None:
            self.blocks.pop((x, y, z), None)
            return
        if '[' in block:
            block, rest = block[:-1].split('[')
            props = dict(dict(p.split('=') for p in rest.split(',')), **props)
        self.blocks[(x, y, z)] = (block, {k: str(v).lower() for k, v in props.items()}, nbt)

    def fill(self, x0, y0, z0, x1, y1, z1, block, **props):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    b = block(x, y, z) if callable(block) else block
                    self.set(x, y, z, b, **props) if b else self.set(x, y, z, None)

    def clear(self, x0, y0, z0, x1, y1, z1):
        self.fill(x0, y0, z0, x1, y1, z1, None)

    def disc(self, cx, y, cz, r, block):
        for x in range(int(cx - r - 1), int(cx + r + 2)):
            for z in range(int(cz - r - 1), int(cz + r + 2)):
                if math.hypot(x - cx, z - cz) <= r + 0.35:
                    b = block(x, y, z) if callable(block) else block
                    if b:
                        self.set(x, y, z, b)

    def ring(self, cx, y, cz, r, block, width=1.0):
        for x in range(int(cx - r - 2), int(cx + r + 3)):
            for z in range(int(cz - r - 2), int(cz + r + 3)):
                if r - width + 0.5 < math.hypot(x - cx, z - cz) <= r + 0.5:
                    b = block(x, y, z) if callable(block) else block
                    if b:
                        self.set(x, y, z, b)

    def column(self, x, z, y0, y1, block, **props):
        self.fill(x, y0, z, x, y1, z, block, **props)

    def chest(self, x, y, z, facing, table):
        self.set(x, y, z, 'chest', nbt={'id': 'minecraft:chest', 'LootTable': 'heavenhell:chests/' + table}, facing=facing)

    def resident(self, x, y, z, kind):
        self.residents.append((x, y, z, kind))

    # --- exportar ---
    def bounds(self):
        xs, ys, zs = zip(*self.blocks)
        return (min(xs), min(ys), min(zs)), (max(xs), max(ys), max(zs))

    def export(self, path):
        lo, hi = self.bounds()
        size = [hi[i] - lo[i] + 1 for i in range(3)]
        assert lo[1] >= 0, (self.name, lo)
        palette, index, blocks = [], {}, []
        for pos, (b, props, nbt) in sorted(self.blocks.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
            full = b if ':' in b else 'minecraft:' + b
            key = (full, tuple(sorted(props.items())))
            if key not in index:
                index[key] = len(palette)
                entry = {'Name': full}
                if props:
                    entry['Properties'] = dict(props)
                palette.append(entry)
            item = {'pos': IntList([pos[0] - lo[0], pos[1], pos[2] - lo[2]]), 'state': index[key]}
            if nbt:
                item['nbt'] = nbt
            blocks.append(item)
        entities = []
        for x, y, z, kind in self.residents:
            rx, rz = x - lo[0], z - lo[2]
            entities.append({'pos': DoubleList([rx + 0.5, float(y), rz + 0.5]), 'blockPos': IntList([rx, y, rz]),
                             'nbt': {'id': 'heavenhell:visitor', 'VisitorKind': kind}})
        root = {'DataVersion': DATA_VERSION, 'size': IntList(size), 'palette': palette,
                'blocks': blocks, 'entities': entities}
        with open(path, 'wb') as f:
            f.write(gzip.compress(b'\x0a\x00\x00' + payload(root), mtime=0))
        return size


class IntList(list):
    pass


class DoubleList(list):
    pass


def tag_id(v):
    if isinstance(v, bool) or isinstance(v, int): return 3
    if isinstance(v, float): return 6
    if isinstance(v, str): return 8
    if isinstance(v, list): return 9
    return 10


def payload(v):
    t = tag_id(v)
    if t == 3: return struct.pack('>i', v)
    if t == 6: return struct.pack('>d', v)
    if t == 8:
        b = v.encode(); return struct.pack('>H', len(b)) + b
    if t == 9:
        et = 3 if isinstance(v, IntList) else 6 if isinstance(v, DoubleList) else (tag_id(v[0]) if v else 0)
        return bytes([et]) + struct.pack('>i', len(v)) + b''.join(payload(e) for e in v)
    out = b''
    for k, e in v.items():
        kb = k.encode()
        out += bytes([tag_id(e)]) + struct.pack('>H', len(kb)) + kb + payload(e)
    return out + b'\x00'


# ---------------- vista previa isométrica ----------------
COLORS = [  # (fragmento del nombre, color) — el primero que coincide gana
    ('oxidized', (82, 162, 132)), ('weathered', (108, 152, 110)), ('copper', (190, 108, 80)), ('cherry_leaves', (232, 160, 190)),
    ('cherry', (222, 164, 160)), ('azalea', (110, 150, 60)), ('leaves', (60, 120, 50)), ('pearlescent', (240, 228, 236)),
    ('verdant_froglight', (210, 244, 200)), ('ochre_froglight', (250, 226, 150)), ('glass_pane', (170, 120, 220)),
    ('magenta_stained', (190, 90, 200)), ('purple_stained', (130, 70, 190)), ('cyan_stained', (60, 170, 180)),
    ('pink_stained', (232, 140, 176)), ('light_blue_stained', (130, 190, 230)), ('white_stained', (236, 240, 244)),
    ('gold', (244, 205, 70)), ('quartz', (236, 232, 224)), ('calcite', (222, 224, 220)), ('diorite', (196, 196, 198)),
    ('smooth_stone', (160, 160, 162)), ('amethyst', (150, 110, 210)), ('end_rod', (250, 246, 230)),
    ('crying_obsidian', (90, 30, 150)), ('obsidian', (28, 18, 42)), ('gilded', (90, 66, 30)), ('blackstone', (44, 38, 46)),
    ('deepslate', (68, 68, 76)), ('basalt', (82, 82, 88)), ('warped', (30, 130, 122)), ('crimson', (130, 40, 66)),
    ('bone', (222, 214, 184)), ('dripstone', (134, 106, 90)), ('mud_brick', (138, 106, 80)), ('mud', (60, 56, 60)),
    ('nether_brick', (50, 24, 30)), ('soul_fire', (80, 220, 230)), ('soul_campfire', (80, 220, 230)),
    ('soul_lantern', (100, 224, 232)), ('soul', (80, 66, 56)), ('campfire', (240, 140, 40)), ('lava', (244, 110, 20)),
    ('water', (64, 110, 220)), ('lantern', (250, 200, 110)), ('candle', (250, 220, 140)), ('chain', (60, 62, 72)),
    ('iron_bars', (110, 112, 118)), ('anvil', (66, 66, 70)), ('dark_oak', (66, 44, 26)), ('spruce', (106, 78, 46)),
    ('bookshelf', (150, 110, 60)), ('barrel', (132, 96, 54)), ('chest', (168, 118, 42)), ('system_forge', (60, 220, 240)),
    ('purple_wool', (110, 44, 150)), ('black_wool', (26, 24, 30)), ('green_wool', (70, 96, 34)), ('cyan_wool', (24, 126, 138)),
    ('gray_wool', (70, 74, 80)), ('white_wool', (232, 234, 236)), ('pink_wool', (236, 140, 172)), ('red_wool', (150, 40, 36)),
    ('white_terracotta', (212, 180, 164)), ('terracotta', (150, 92, 68)), ('hay', (196, 164, 40)), ('target', (220, 190, 180)),
    ('cauldron', (58, 58, 62)), ('brewing', (170, 140, 70)), ('flower', (230, 120, 150)), ('tulip', (240, 150, 170)),
    ('allium', (180, 120, 220)), ('moss', (90, 120, 44)), ('grass', (100, 150, 60)), ('andesite', (134, 136, 134)), ('dark_prismarine', (52, 100, 84)), ('purpur', (170, 126, 170)), ('pumpkin', (200, 130, 30)), ('skull', (210, 205, 190)), ('coarse_dirt', (110, 80, 56)), ('grindstone', (140, 130, 120)), ('table', (130, 104, 70)), ('lectern', (160, 120, 70)), ('ladder', (150, 116, 70)), ('bell', (230, 190, 60)), ('brick', (152, 90, 76)), ('stone', (128, 128, 128)),
]


def color(name):
    for k, c in COLORS:
        if k in name:
            return c
    return (255, 0, 255)


def boxes(name, props):
    """Cajas (x0,y0,z0,x1,y1,z1) en unidades de bloque, para dar la forma aproximada."""
    if name.endswith('_slab'):
        t = props.get('type', 'bottom')
        return [(0, .5, 0, 1, 1, 1)] if t == 'top' else [(0, 0, 0, 1, 1, 1)] if t == 'double' else [(0, 0, 0, 1, .5, 1)]
    if name.endswith('_stairs'):
        top = props.get('half') == 'top'
        base = (0, .5, 0, 1, 1, 1) if top else (0, 0, 0, 1, .5, 1)
        y0, y1 = (0, .5) if top else (.5, 1)
        f = props.get('facing', 'north')
        hx = {'east': (.5, 1), 'west': (0, .5)}.get(f, (0, 1))
        hz = {'south': (.5, 1), 'north': (0, .5)}.get(f, (0, 1))
        return [base, (hx[0], y0, hz[0], hx[1], y1, hz[1])]
    if any(k in name for k in ('fence', 'bars', 'chain', 'end_rod', 'dripstone', 'lightning', 'candle')):
        return [(.35, 0, .35, .65, 1, .65)]
    if name.endswith('_wall'):
        return [(.22, 0, .22, .78, 1, .78)]
    if 'lantern' in name and 'sea' not in name:
        return [(.3, 0, .3, .7, .55, .7)]
    if 'pane' in name:
        return [(.4, 0, .4, .6, 1, .6)]
    if 'campfire' in name:
        return [(0, 0, 0, 1, .45, 1)]
    if 'carpet' in name:
        return [(0, 0, 0, 1, .1, 1)]
    if any(k in name for k in ('tulip', 'allium', 'flower')):
        return [(.35, 0, .35, .65, .6, .65)]
    return [(0, 0, 0, 1, 1, 1)]


def render(s, scale=9, turn=0, cut=None):
    lo, hi = s.bounds()
    def rot(x, z, w=1, d=1):
        for _ in range(turn % 4):
            x, z, w, d = -z - d, x, d, w
        return x, z, w, d
    faces = []
    for (x, y, z), (name, props, _) in s.blocks.items():
        if cut is not None and y > cut:
            continue
        for bx0, by0, bz0, bx1, by1, bz1 in boxes(name, props):
            x0, z0, w, d = rot(x + bx0, z + bz0, bx1 - bx0, bz1 - bz0)
            faces.append((x0, y + by0, z0, w, by1 - by0, d, color(name)))
    for x, y, z, kind in s.residents:
        x0, z0, w, d = rot(x + .2, z + .2, .6, .6)
        faces.append((x0, y, z0, w, 1.9, d, (255, 40, 40)))
    faces.sort(key=lambda f: (math.floor(f[0] + .001) + math.floor(f[2] + .001) + math.floor(f[1] + .001), f[1], f[0] + f[2]))
    def pr(x, y, z):
        return ((x - z) * scale, (x + z) * scale * .5 - y * scale)
    pts = [pr(x + a * w, y + b * h, z + c * d) for x, y, z, w, h, d, _ in faces for a in (0, 1) for b in (0, 1) for c in (0, 1)]
    mx, my = min(p[0] for p in pts) - 8, min(p[1] for p in pts) - 8
    img = Image.new('RGB', (int(max(p[0] for p in pts) - mx + 8), int(max(p[1] for p in pts) - my + 8)), (150, 186, 220))
    g = ImageDraw.Draw(img)
    def poly(ps, c):
        g.polygon([(p[0] - mx, p[1] - my) for p in ps], fill=c, outline=tuple(int(v * .85) for v in c))
    for x, y, z, w, h, d, c in faces:
        x1, y1, z1 = x + w, y + h, z + d
        poly([pr(x, y1, z), pr(x1, y1, z), pr(x1, y1, z1), pr(x, y1, z1)], c)
        poly([pr(x, y1, z1), pr(x1, y1, z1), pr(x1, y, z1), pr(x, y, z1)], tuple(int(v * .72) for v in c))
        poly([pr(x1, y1, z), pr(x1, y1, z1), pr(x1, y, z1), pr(x1, y, z)], tuple(int(v * .55) for v in c))
    return img
