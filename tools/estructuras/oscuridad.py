"""La Oscuridad: pizarra negra, madera retorcida, verde azulado, violeta y hueso. Asimétrico y afilado."""
import math, random
from kit import S

R = random.Random(11)


def black(*_):
    n = R.random()
    return 'polished_blackstone_bricks' if n < .5 else 'blackstone' if n < .72 else \
        'cracked_polished_blackstone_bricks' if n < .88 else 'deepslate_bricks'


def floor(*_):
    n = R.random()
    return 'deepslate_tiles' if n < .55 else 'blackstone' if n < .75 else 'cracked_deepslate_tiles' if n < .9 else 'soul_soil'


def spike(s, x, z, y, h):
    """Aguja de piedra con punta de goteo."""
    for i in range(h):
        s.set(x, y + i, z, 'blackstone_wall' if i >= h - 2 else 'blackstone')
    s.set(x, y + h, z, 'pointed_dripstone', vertical_direction='up', thickness='tip')


def brazier(s, x, z, y=1):
    s.column(x, z, y, y + 1, 'polished_blackstone_wall')
    s.set(x, y + 2, z, 'soul_campfire', lit='true')


def shard(s, x, y, z, h, block='crying_obsidian'):
    """Esquirla flotante."""
    for i in range(h):
        s.set(x, y + i, z, block if i == h // 2 else 'obsidian')


def keep(s):
    """Torre del homenaje torcida: cada tramo se corre un poco."""
    levels = [(0, -14, 7, 9), (1, -15, 6, 8), (2, -15, 5, 7), (2, -16, 4, 7), (3, -16, 3, 6)]
    y = 1
    for i, (cx, cz, r, h) in enumerate(levels):
        for yy in range(y, y + h):
            for x in range(cx - r, cx + r + 1):
                for z in range(cz - r, cz + r + 1):
                    cut = (abs(x - cx) + abs(z - cz)) > r * 1.6
                    if cut:
                        continue
                    edge = abs(x - cx) == r or abs(z - cz) == r or (abs(x - cx) + abs(z - cz)) >= int(r * 1.6)
                    if edge:
                        s.set(x, yy, z, black())
            for dx, dz in ((r, 0), (-r, 0), (0, r), (0, -r)):
                if y + 2 <= yy <= y + h - 3:
                    s.set(cx + dx, yy, cz + dz, 'purple_stained_glass_pane' if i % 2 == 0 else 'cyan_stained_glass_pane')
        top = y + h
        s.disc(cx, top - 1, cz, r, lambda *_: 'deepslate_tiles')
        # alero verde azulado y cuernos en las esquinas
        for x in range(cx - r - 1, cx + r + 2):
            for z, f in ((cz - r - 1, 'south'), (cz + r + 1, 'north')):
                if abs(x - cx) <= r - 1:
                    s.set(x, top - 1, z, 'dark_prismarine_stairs', facing=f)
        for z in range(cz - r, cz + r + 1):
            for x, f in ((cx - r - 1, 'east'), (cx + r + 1, 'west')):
                if abs(z - cz) <= r - 1:
                    s.set(x, top - 1, z, 'dark_prismarine_stairs', facing=f)
        for sx in (-1, 1):
            for sz in (-1, 1):
                k = r - 1
                spike(s, cx + sx * k, cz + sz * k, top, 2 + (i % 2) + (sx > 0))
        y = top
    # corona de cuernos y ojo de fuego
    cx, cz = 3, -16
    for i, (dx, dz) in enumerate(((2, 0), (-2, 0), (0, 2), (0, -2))):
        for k in range(6 + (i % 2) * 2):
            out = 2 + (1 if k > 2 else 0) - (1 if k > 5 else 0)
            s.set(cx + (dx // 2) * out, y + k, cz + (dz // 2) * out, 'bone_block' if k > 3 else 'blackstone')
    s.set(cx, y, cz, 'crying_obsidian')
    for k in (4, 5, 6):
        s.set(cx, y + k, cz, 'crying_obsidian' if k == 5 else 'obsidian')
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        s.set(cx + dx, y + 5, cz + dz, 'purple_stained_glass')
    # puerta y sala
    for x in range(-2, 3):
        top = 6 - abs(x)
        s.clear(x, 1, -8, x, top - 1, -6)
        s.set(x, top, -7, 'gilded_blackstone')
    for x in (-3, 3):
        brazier(s, x, -5)
    s.fill(-1, 0, -19, 1, 0, -7, 'purpur_block')
    s.fill(-4, 1, -19, 4, 1, -16, 'polished_blackstone')
    s.set(0, 2, -18, 'polished_blackstone_stairs', facing='north')
    s.column(0, -19, 2, 5, 'bone_block')
    for x in (-1, 1):
        s.column(x, -19, 2, 3, 'polished_blackstone_wall')
        s.set(x, 4, -19, 'soul_lantern')
    s.chest(-3, 2, -17, 'south', 'settlement_dark')
    for x in (-5, 5):
        for z in (-17, -11):
            s.column(x, z, 1, 6, 'basalt')
            s.set(x, 7, z, 'soul_lantern')


def forge(s):
    """Fragua semienterrada con fuego azul."""
    x0, x1, z0, z1 = -21, -11, -4, 6
    s.fill(x0, 0, z0, x1, 0, z1, 'polished_blackstone')
    s.fill(x0, 1, z0, x0, 4, z1, black)
    s.fill(x0, 1, z0, x1 - 3, 4, z0, black)
    for x in (x0, x1):
        for z in (z0, z1):
            s.column(x, z, 1, 6, 'polished_basalt')
            spike(s, x, z, 7, 2)
    s.column(x1, 1, 1, 6, 'polished_basalt')
    # techo de una sola agua, caído hacia la entrada
    for x in range(x0, x1 + 2):
        y = 8 - (x - x0) // 3
        for z in range(z0 - 1, z1 + 2):
            s.set(x, y, z, 'dark_oak_slab' if (x - x0) % 3 == 2 else 'dark_oak_planks')
    for x in (x0 + 1, x0 + 2):
        for z in (z0 + 1, z0 + 2):
            s.set(x, 1, z, 'soul_campfire', lit='true')
    s.fill(x0 + 1, 1, z0 + 3, x0 + 2, 1, z0 + 3, 'polished_blackstone_wall')
    s.fill(x0, 1, z0 + 1, x0, 11, z0 + 2, 'deepslate_bricks')
    s.set(x0, 12, z0 + 1, 'soul_campfire', lit='true')
    s.set(x0 + 4, 1, z0 + 3, 'anvil', facing='north')
    s.set(x0 + 4, 1, 1, 'heavenhell:system_forge')
    s.set(x0 + 1, 1, z1 - 1, 'lava_cauldron')
    s.set(x0 + 1, 1, z1 - 3, 'grindstone', face='floor')
    s.set(x0 + 3, 1, z1 - 1, 'barrel', facing='up')
    s.chest(x0 + 5, 1, z1 - 1, 'north', 'settlement_dark')
    for z in (z0 + 3, z1 - 2):
        for y in (4, 5, 6):
            s.set(x0 + 6, y, z, 'chain')
        s.set(x0 + 6, 3, z, 'soul_lantern', hanging='true')
    s.resident(x0 + 6, 1, 1, 'DARK_SMITH')


def tent(s, cx, cz, a, b, r=3, h=5):
    """Carpa de tela a rayas sobre postes."""
    for i in range(h):
        k = r - round(i * r / (h - 1))
        for x in range(cx - k, cx + k + 1):
            for z in range(cz - k, cz + k + 1):
                if max(abs(x - cx), abs(z - cz)) == k:
                    wool = a if (x - cx + z - cz) % 2 == 0 else b
                    if i == 0:
                        continue
                    s.set(x, 2 + i, z, wool)
    for sx in (-1, 1):
        for sz in (-1, 1):
            s.column(cx + sx * r, cz + sz * r, 1, 2, 'dark_oak_fence')
    s.set(cx, 2 + h, cz, 'end_rod')
    s.set(cx, h, cz, 'chain')
    s.set(cx, h - 1, cz, 'soul_lantern', hanging='true')


def market(s):
    s.disc(15, 0, 0, 7, lambda *_: 'mud_bricks' if R.random() < .6 else 'packed_mud')
    tent(s, 15, -1, 'purple_wool', 'black_wool', 4, 6)
    tent(s, 20, 5, 'cyan_wool', 'gray_wool', 2, 4)
    for x in range(13, 18):
        s.set(x, 1, 2, 'dark_oak_slab', type='top')
    for z in (-3, -1, 0):
        s.set(18, 1, z, 'barrel', facing='west')
    s.set(18, 2, -3, 'barrel', facing='up')
    s.set(12, 1, -3, 'water_cauldron', level=2)
    s.set(13, 1, -4, 'brewing_stand')
    s.set(16, 2, 2, 'skeleton_skull', rotation=8)
    s.set(14, 2, 2, 'candle', candles=4, lit='true')
    s.chest(15, 1, -4, 'south', 'settlement_dark')
    s.resident(15, 1, 0, 'DARK_MERCHANT')


def arena(s):
    """Foso de entrenamiento del capitán."""
    cx, cz = 10, 13
    s.disc(cx, 0, cz, 7, lambda *_: R.choice(['soul_sand', 'soul_soil', 'soul_soil', 'coarse_dirt']))
    s.ring(cx, 0, cz, 7, 'gilded_blackstone')
    for i in range(44):
        a = i * math.tau / 44
        x, z = round(cx + math.cos(a) * 7), round(cz + math.sin(a) * 7)
        if not (x < cx - 4 and abs(z - cz) <= 2):
            s.column(x, z, 1, 2, 'iron_bars')
    for i in range(8):
        a = i * math.tau / 8 + .3
        x, z = round(cx + math.cos(a) * 7), round(cz + math.sin(a) * 7)
        s.column(x, z, 1, 4, 'polished_basalt')
        s.set(x, 5, z, 'soul_lantern')
    for dx, dz in ((3, 3), (4, -3)):
        s.column(cx + dx, cz + dz, 1, 1, 'bone_block')
        s.set(cx + dx, 2, cz + dz, 'carved_pumpkin', facing='west')
    s.chest(cx + 5, 1, cz, 'west', 'settlement_dark')
    s.set(cx - 7, 1, cz - 4, 'fletching_table')
    s.resident(cx - 1, 1, cz, 'DARK_CAPTAIN')


def well(s):
    """Pozo ritual hundido con un anillo de esquirlas flotando."""
    cx, cz = -13, 15
    s.ring(cx, 0, cz, 6, 'gilded_blackstone')
    s.disc(cx, 0, cz, 4, 'crying_obsidian')
    s.disc(cx, 0, cz, 2, 'soul_soil')
    s.set(cx, 1, cz, 'soul_fire')
    for x, z in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        s.set(cx + x, 1, cz + z, 'soul_fire')
    s.ring(cx, 1, cz, 4, 'blackstone_slab')
    for i in range(7):
        a = i * math.tau / 7
        x, z = round(cx + math.cos(a) * 4), round(cz + math.sin(a) * 4)
        shard(s, x, 5 + (i * 3) % 4, z, 2 + i % 2)
    shard(s, cx, 8, cz, 5)
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        s.set(cx + dx, 10, cz + dz, 'purple_stained_glass')


def ribs(s, x, z, h, lean):
    """Costilla gigante de hueso que se curva hacia adentro."""
    for y in range(1, h):
        t = max(0, y - h * .55) / (h * .45)
        s.set(x + round(lean * t * t * 3), y, z, 'bone_block')


def walls(s):
    pts = [(0, 28), (21, 21), (27, 1), (20, -20), (2, -27), (-22, -19), (-26, 3), (-20, 22)]
    for i, (ax, az) in enumerate(pts):
        bx, bz = pts[(i + 1) % len(pts)]
        n = int(max(abs(bx - ax), abs(bz - az)))
        for k in range(n + 1):
            x, z = round(ax + (bx - ax) * k / n), round(az + (bz - az) * k / n)
            if z > 18 and abs(x) <= 4:
                continue
            h = 4 + (1 if k % 4 < 2 else 0)
            for y in range(0, h):
                s.set(x, y, z, black())
            if k % 4 == 1:
                spike(s, x, z, h, 1 + (k % 8 == 1))
        # torreón en cada vértice que no sea el portón
        if i:
            tall = 8 + (i * 3) % 5
            s.disc(ax, 0, az, 2.4, black)
            for y in range(1, tall):
                s.ring(ax, y, az, 2.4, black)
            s.ring(ax, tall, az, 3.2, 'dark_prismarine_slab', 1.4)
            spike(s, ax, az, tall, 5)
            for dx, dz in ((2, 2), (-2, -2), (2, -2), (-2, 2)):
                spike(s, ax + round(dx * .8), az + round(dz * .8), tall, 1 + (dx > 0))
            s.set(ax, tall - 3, az + 2, 'purple_stained_glass_pane')
    # portón de fauces
    for side in (-1, 1):
        x = side * 6
        s.fill(x - 1, 0, 24, x + 1, 9, 28, black)
        spike(s, x, 26, 10, 4)
        for k, (dx, y) in enumerate(((0, 10), (1, 11), (2, 11), (3, 10), (4, 9))):
            s.set(x - side * dx, y, 27, 'bone_block')
        brazier(s, side * 6, 30)
    for x in range(-4, 5):
        s.fill(x, 9, 25, x, 10, 26, black)
        s.set(x, 8, 26, 'pointed_dripstone', vertical_direction='down', thickness='tip') if x % 2 == 0 else None
    s.set(0, 11, 26, 'crying_obsidian')
    spike(s, 0, 25, 11, 3)


def capital():
    s = S('bastion_oscuro')
    s.disc(0, 0, 0, 23, floor)
    s.fill(-19, 0, -18, 19, 0, 19, floor)
    s.fill(-2, 0, -6, 2, 0, 30, 'polished_blackstone')
    s.fill(0, 0, -6, 0, 0, 30, 'crying_obsidian')
    s.fill(-11, 0, 1, 9, 0, 2, 'polished_blackstone')
    walls(s)
    keep(s)
    forge(s)
    market(s)
    arena(s)
    well(s)
    for side, lean in ((-4, 1), (4, -1)):
        for z in (6, 12, 18):
            ribs(s, side + (-1 if side < 0 else 1), z, 8, lean)
    for x, z in ((-5, -2), (5, -2), (-10, -16), (12, -15), (-9, 9)):
        brazier(s, x, z)
    for x, z, y in ((-17, -13, 6), (17, -13, 9), (21, -6, 7)):
        shard(s, x, y, z, 4)
    return s


def camp():
    """Campamento de cazadores: carpas, tótem de hueso y fogata azul."""
    s = S('campamento_oscuro')
    s.disc(0, 0, 0, 11, lambda *_: R.choice(['soul_soil', 'coarse_dirt', 'coarse_dirt', 'blackstone']))
    tent(s, -6, -3, 'purple_wool', 'black_wool', 3, 5)
    tent(s, 6, -4, 'cyan_wool', 'gray_wool', 3, 5)
    tent(s, 2, 7, 'green_wool', 'black_wool', 2, 4)
    s.set(0, 1, 0, 'soul_campfire', lit='true')
    for x, z, f in ((-2, 0, 'east'), (2, 0, 'west'), (0, -2, 'south')):
        s.set(x, 1, z, 'dark_oak_stairs', facing={'east': 'west', 'west': 'east', 'south': 'north'}[f])
    s.column(-6, 6, 1, 6, 'bone_block')
    for y in (3, 5):
        s.set(-7, y, 6, 'end_rod', facing='west')
        s.set(-5, y, 6, 'end_rod', facing='east')
    s.set(-6, 7, 6, 'skeleton_skull', rotation=0)
    s.set(-6, 1, -3, 'barrel', facing='up')
    s.chest(6, 1, -5, 'south', 'settlement_dark')
    s.set(8, 1, 3, 'fletching_table')
    s.set(8, 1, 4, 'hay_block')
    s.set(8, 2, 4, 'target')
    for x, z in ((-9, -8), (9, -8), (-9, 8), (9, 8)):
        spike(s, x, z, 1, 3)
    return s


def altar():
    """Caja torácica de un coloso alrededor de un altar."""
    s = S('altar_oscuro')
    s.disc(0, 0, 0, 9, lambda *_: R.choice(['blackstone', 'soul_soil', 'deepslate_tiles']))
    s.disc(0, 0, 0, 3, 'crying_obsidian')
    for z in (-6, -2, 2, 6):
        ribs(s, -6, z, 10 - abs(z) // 3, 1)
        ribs(s, 6, z, 10 - abs(z) // 3, -1)
    s.fill(0, 9, -6, 0, 9, 6, 'bone_block')
    for z in (-4, 0, 4):
        s.set(0, 8, z, 'chain')
        s.set(0, 7, z, 'soul_lantern', hanging='true')
    s.fill(-1, 1, -1, 1, 1, 1, 'polished_blackstone_slab')
    s.set(0, 1, 0, 'gilded_blackstone')
    shard(s, 0, 3, 0, 3)
    s.set(0, 1, -8, 'bone_block')
    s.set(0, 2, -8, 'wither_skeleton_skull', rotation=0)
    s.chest(0, 1, 4, 'north', 'settlement_dark')
    for x in (-4, 4):
        brazier(s, x, 0)
    return s
