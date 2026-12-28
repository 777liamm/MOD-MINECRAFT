"""La Luz: piedra blanca, cobre oxidado, madera de cerezo y vidrio violeta. Todo simétrico y elevado."""
import math, random
from kit import S

R = random.Random(7)


def white(*_):
    n = R.random()
    return 'calcite' if n < .55 else 'quartz_bricks' if n < .8 else 'diorite' if n < .9 else 'polished_diorite'


def floor(*_):
    return 'smooth_stone' if R.random() < .7 else 'polished_diorite'


def gable(s, x0, x1, z0, z1, y, stair, full, ridge=None):
    """Techo a dos aguas con cumbrera en el eje z (pendiente hacia x)."""
    half = (x1 - x0) // 2
    for i in range(half + 1):
        a, b, h = x0 + i, x1 - i, y + i
        for z in range(z0, z1 + 1):
            if a < b:
                s.set(a, h, z, stair, facing='east')
                s.set(b, h, z, stair, facing='west')
                if i:
                    s.set(a, h - 1, z, stair, facing='west', half='top')
                    s.set(b, h - 1, z, stair, facing='east', half='top')
            else:
                s.set(a, h, z, full)
                if ridge and z % 3 == 0:
                    s.set(a, h + 1, z, ridge)
        for x in range(a + 1, b):
            for z in (z0 + 1, z1 - 1):
                s.set(x, h, z, white())


def lamp(s, x, z, y=1):
    s.column(x, z, y, y + 2, 'diorite_wall')
    s.set(x, y + 3, z, 'quartz_slab', type='bottom')
    s.set(x, y + 3, z, 'pearlescent_froglight')
    s.set(x, y + 4, z, 'oxidized_cut_copper_slab')


def cherry_tree(s, x, z):
    s.disc(x, 0, z, 1.4, 'moss_block')
    s.column(x, z, 1, 3, 'cherry_log')
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            for dy in range(0, 3):
                if math.hypot(dx, dz) + dy * 1.1 <= 3.2 and R.random() > .12:
                    if (x + dx, 3 + dy, z + dz) not in s.blocks:
                        s.set(x + dx, 3 + dy, z + dz, 'cherry_leaves', persistent='true')


def cathedral(s):
    x0, x1, z0, z1 = -7, 7, -21, -3
    s.fill(x0 - 1, 0, z0 - 1, x1 + 1, 0, z1 + 1, 'quartz_bricks')
    s.fill(x0, 1, z0, x1, 9, z0, white)
    s.fill(x0, 1, z1, x1, 9, z1, white)
    s.fill(x0, 1, z0, x0, 9, z1, white)
    s.fill(x1, 1, z0, x1, 9, z1, white)
    # contrafuertes y ventanales
    for z in range(z0, z1 + 1, 4):
        for x, side, f in ((x0 - 1, -1, 'east'), (x1 + 1, 1, 'west')):
            s.column(x, z, 1, 6, 'quartz_pillar')
            s.set(x + side, 1, z, 'diorite_stairs', facing=f)
            s.set(x, 7, z, 'quartz_stairs', facing=f)
            s.set(x, 8, z, None)
    for z in range(z0 + 2, z1 - 1, 4):
        for x in (x0, x1):
            for dz, top in ((-1, 6), (0, 7), (1, 6)):
                if z + dz < z1:
                    for y in range(3, top + 1):
                        s.set(x, y, z + dz, 'purple_stained_glass_pane' if y < 5 else 'pink_stained_glass_pane')
    gable(s, x0 - 1, x1 + 1, z0, z1, 10, 'oxidized_cut_copper_stairs', 'oxidized_cut_copper', 'end_rod')
    # puerta en arco
    for x in range(-2, 3):
        top = 6 - abs(x) + (1 if x == 0 else 0)
        s.clear(x, 1, z1, x, top - 1, z1)
        s.set(x, top, z1, 'chiseled_quartz_block')
    for x in (-3, 3):
        s.column(x, z1 + 1, 1, 5, 'quartz_pillar')
        s.set(x, 6, z1 + 1, 'pearlescent_froglight')
        s.set(x, 7, z1 + 1, 'oxidized_cut_copper_slab')
    # rosetón
    for dx in range(-3, 4):
        for dy in range(-3, 4):
            d = math.hypot(dx, dy)
            if d <= 3.3:
                b = 'gold_block' if d > 2.5 else 'ochre_froglight' if d < .5 else \
                    'magenta_stained_glass' if (dx == 0 or dy == 0 or abs(dx) == abs(dy)) else 'purple_stained_glass'
                s.set(dx, 12 + dy, z1 - 1, b)
                s.set(dx, 12 + dy, z1, None)
                if d <= 2.5:
                    s.set(dx, 12 + dy, z1, b)
    # adentro: alfombra, bancos, columnas y altar
    s.fill(-1, 0, z0 + 2, 1, 0, z1, 'chiseled_quartz_block')
    s.fill(0, 1, z0 + 6, 0, 1, z1 - 1, 'pink_carpet')
    for z in range(z1 - 3, z0 + 6, -2):
        for x in (-5, -4, -3, 3, 4, 5):
            s.set(x, 1, z, 'cherry_stairs', facing='south')
    for z in (z0 + 5, z0 + 10, z0 + 15):
        for x in (-6, 6):
            s.column(x, z, 1, 8, 'quartz_pillar')
            s.set(x, 9, z, 'pearlescent_froglight')
    s.fill(-4, 1, z0 + 1, 4, 1, z0 + 4, 'quartz_block')
    s.fill(-3, 1, z0 + 5, 3, 1, z0 + 5, 'quartz_stairs', facing='north')
    s.set(0, 2, z0 + 2, 'chiseled_quartz_block')
    s.set(0, 3, z0 + 2, 'gold_block')
    s.set(0, 5, z0 + 2, 'amethyst_block')
    s.set(0, 6, z0 + 2, 'end_rod')
    for x in (-3, 3):
        s.set(x, 2, z0 + 2, 'candle', candles=4, lit='true')
    s.set(-2, 2, z0 + 4, 'lectern', facing='south')
    s.chest(3, 2, z0 + 4, 'south', 'settlement_light')
    # campanario
    cz = z0 - 2
    for y in range(1, 27):
        for dx in range(-3, 4):
            for dz in range(-3, 2):
                edge = abs(dx) == 3 or dz in (-3, 1)
                if not edge or cz + dz > z0:
                    continue
                if 19 <= y <= 23 and abs(dx) < 3 and dz in (-3, 1):
                    continue
                if 19 <= y <= 23 and abs(dx) == 3 and -3 < dz < 1:
                    continue
                s.set(dx, y, cz + dz, 'quartz_pillar' if abs(dx) == 3 and dz in (-3, 1) else white())
    for y in (18, 24):
        s.fill(-4, y, cz - 4, 4, y, cz + 2, lambda x, _, z: 'quartz_slab' if abs(x) == 4 or z in (cz - 4, cz + 2) else None)
    s.set(0, 23, cz - 1, 'chain')
    s.set(0, 22, cz - 1, 'bell', attachment='ceiling')
    for i, rad in enumerate((3, 3, 2, 2, 1, 1, 0, 0)):
        y = 25 + i
        for dx in range(-rad, rad + 1):
            for dz in range(-rad, rad + 1):
                if max(abs(dx), abs(dz)) == rad or i % 2 == 0:
                    s.set(dx, y, cz - 1 + dz, 'oxidized_cut_copper')
    s.set(0, 33, cz - 1, 'gold_block')
    s.set(0, 34, cz - 1, 'end_rod')
    # corona de cristales flotando sobre el campanario
    for i in range(8):
        a = i * math.pi / 4
        x, z = round(math.cos(a) * 6), round(cz - 1 + math.sin(a) * 6)
        h = 29 + (i % 2) * 2
        s.set(x, h, z, 'amethyst_block')
        s.set(x, h + 1, z, 'end_rod')
        s.set(x, h - 1, z, 'end_rod', facing='down')


def forge(s):
    x0, x1, z0, z1 = -20, -11, -7, 3
    s.fill(x0, 0, z0, x1, 0, z1, 'polished_andesite')
    s.fill(x0, 1, z0, x0, 4, z1, white)
    s.fill(x0, 1, z0, x1 - 2, 4, z0, white)
    s.fill(x0, 1, z1, x1 - 2, 4, z1, white)
    for x in (x0, x1):
        for z in (z0, z1):
            s.column(x, z, 1, 5, 'stripped_cherry_log')
    s.column(x1, -2, 1, 5, 'stripped_cherry_log')
    gable(s, x0 - 1, x1 + 1, z0 - 1, z1 + 1, 5, 'cherry_stairs', 'cherry_planks')
    # fragua y chimenea
    s.fill(x0 + 1, 1, z0 + 1, x0 + 3, 1, z0 + 3, 'stone_bricks')
    s.set(x0 + 2, 1, z0 + 2, 'lava')
    s.fill(x0, 1, z0 + 1, x0, 12, z0 + 3, 'bricks')
    s.set(x0, 13, z0 + 2, 'campfire')
    s.set(x0 + 1, 1, z0 + 5, 'blast_furnace', facing='east')
    s.set(x0 + 1, 2, z0 + 5, 'stone_brick_slab')
    s.set(x0 + 4, 1, z0 + 5, 'anvil', facing='north')
    s.set(x0 + 4, 1, -1, 'heavenhell:system_forge')
    s.set(x0 + 6, 1, z0 + 1, 'water_cauldron', level=3)
    s.set(x0 + 7, 1, z0 + 1, 'grindstone', face='floor')
    s.set(x0 + 1, 1, z1 - 1, 'barrel', facing='up')
    s.set(x0 + 1, 2, z1 - 1, 'barrel', facing='up')
    s.chest(x0 + 3, 1, z1 - 1, 'north', 'settlement_light')
    for z in (z0 + 2, z1 - 2):
        s.set(x0 + 5, 4, z, 'chain')
        s.set(x0 + 5, 3, z, 'lantern', hanging='true')
    s.resident(x0 + 6, 1, -1, 'LIGHT_SMITH')


def market(s):
    """Pabellón octogonal abierto del mercader."""
    cx, cz = 15, -2
    s.disc(cx, 0, cz, 6, 'quartz_bricks')
    s.ring(cx, 0, cz, 4, 'chiseled_quartz_block')
    posts = [(5, 2), (2, 5), (-2, 5), (-5, 2), (-5, -2), (-2, -5), (2, -5), (5, -2)]
    for dx, dz in posts:
        s.column(cx + dx, cz + dz, 1, 4, 'stripped_cherry_log')
        s.set(cx + dx, 4, cz + dz, 'pearlescent_froglight')
    for i, r in enumerate((6.4, 5, 3.6, 2.2)):
        s.ring(cx, 5 + i, cz, r, 'pink_wool' if i % 2 == 0 else 'white_wool', 1.6)
    s.disc(cx, 9, cz, 1, 'oxidized_cut_copper')
    s.set(cx, 10, cz, 'end_rod')
    for x in range(cx - 3, cx + 2):
        s.set(x, 1, cz + 3, 'cherry_slab', type='top')
    for dz in range(-2, 3):
        s.set(cx + 4, 1, cz + dz, 'barrel', facing='west')
    s.set(cx + 4, 2, cz - 2, 'barrel', facing='up')
    s.set(cx + 4, 2, cz + 1, 'flowering_azalea')
    s.set(cx - 3, 2, cz + 3, 'candle', candles=3, lit='true')
    s.set(cx - 2, 1, cz - 4, 'brewing_stand')
    s.chest(cx + 1, 1, cz - 4, 'south', 'settlement_light')
    s.set(cx, 8, cz, 'chain')
    s.set(cx, 7, cz, 'lantern', hanging='true')
    s.resident(cx, 1, cz + 1, 'LIGHT_MERCHANT')


def barracks(s):
    x0, x1, z0, z1 = 9, 18, 8, 15
    s.fill(x0, 0, z0, x1, 0, z1, 'polished_diorite')
    for y in range(1, 5):
        s.fill(x1, y, z0, x1, y, z1, white)
        s.fill(x0 + 3, y, z0, x1, y, z0, white)
        s.fill(x0 + 3, y, z1, x1, y, z1, white)
    for x in (x0, x1):
        for z in (z0, z1):
            s.column(x, z, 1, 5, 'quartz_pillar')
    s.fill(x0, 5, z0, x1, 5, z1, 'smooth_quartz')
    # techo a cuatro aguas
    for i in range(5):
        a, b, c, d, y = x0 - 1 + i, x1 + 1 - i, z0 - 1 + i, z1 + 1 - i, 6 + i
        if c > d:
            break
        for x in range(a, b + 1):
            s.set(x, y, c, 'oxidized_cut_copper_stairs', facing='south')
            s.set(x, y, d, 'oxidized_cut_copper_stairs', facing='north')
        for z in range(c + 1, d):
            s.set(a, y, z, 'oxidized_cut_copper_stairs', facing='east')
            s.set(b, y, z, 'oxidized_cut_copper_stairs', facing='west')
    for x in (x0 + 5, x0 + 7):
        s.set(x, 3, z0, 'light_blue_stained_glass_pane')
        s.set(x, 3, z1, 'light_blue_stained_glass_pane')
    s.set(x1 - 1, 1, z0 + 1, 'cartography_table')
    s.set(x1 - 1, 1, z0 + 2, 'lectern', facing='west')
    s.chest(x1 - 1, 1, z1 - 1, 'west', 'settlement_light')
    s.set(x1 - 3, 4, z0 + 4, 'lantern', hanging='true')
    for z in (z0 + 1, z1 - 1):
        s.set(x0 + 1, 1, z, 'hay_block')
        s.set(x0 + 1, 2, z, 'target')
    s.resident(x0 + 4, 1, z0 + 4, 'LIGHT_CAPTAIN')


def fountain(s):
    """Espejo de agua con un aro dorado suspendido: el paso por donde llegaron."""
    cx, cz = -13, 12
    s.ring(cx, 1, cz, 6, 'quartz_slab')
    s.disc(cx, 0, cz, 5, 'water')
    s.ring(cx, 0, cz, 6, 'quartz_bricks')
    s.column(cx, cz, 0, 1, 'chiseled_quartz_block')
    s.set(cx, 2, cz, 'pearlescent_froglight')
    for i in range(28):
        a = i * math.tau / 28
        x, y = round(cx + math.cos(a) * 4.6), round(8 + math.sin(a) * 4.6)
        s.set(x, y, cz, 'gold_block' if i % 7 else 'ochre_froglight')
    for y in (6, 8, 10):
        s.set(cx, y, cz, 'white_stained_glass')
    s.set(cx, 7, cz, 'end_rod')
    s.set(cx, 9, cz, 'end_rod')


def walls(s):
    def inside(x, z):
        return math.hypot(x, z) <= 26.4
    for x in range(-28, 29):
        for z in range(-28, 29):
            d = math.hypot(x, z)
            if 25.2 < d <= 26.6:
                if z > 0 and abs(x) <= 4:
                    continue
                for y in range(1, 5):
                    s.set(x, y, z, white())
                s.set(x, 0, z, 'quartz_bricks')
                if int((math.atan2(z, x) + math.pi) * 26 / 2) % 2 == 0:
                    s.set(x, 5, z, 'quartz_slab')
    # torres
    for a in (30, 150, 210, 330):
        x, z = round(math.cos(math.radians(a)) * 26), round(math.sin(math.radians(a)) * 26)
        s.disc(x, 0, z, 3, 'quartz_bricks')
        for y in range(1, 10):
            s.ring(x, y, z, 3, white)
        for y in (4, 8):
            for dx, dz in ((3, 0), (-3, 0), (0, 3), (0, -3)):
                s.set(x + dx, y, z + dz, 'purple_stained_glass_pane')
        s.ring(x, 10, z, 4, 'quartz_slab', 1.5)
        for i, r in enumerate((3.4, 2.6, 2, 1.3, .6)):
            s.disc(x, 10 + i * 1 + (1 if i else 0), z, r, 'oxidized_cut_copper')
            s.disc(x, 10 + i, z, r, 'oxidized_cut_copper')
        s.set(x, 16, z, 'end_rod')
    # portón
    for x in (-6, -5, 5, 6):
        s.fill(x, 1, 24, x, 9, 26, white)
        s.fill(x, 10, 24, x, 10, 26, 'quartz_slab')
    for x in range(-4, 5):
        y = 9 - round((x / 4) ** 2 * 3)
        s.fill(x, y, 25, x, 10, 25, white)
        s.set(x, y - 1, 25, 'quartz_stairs', half='top', facing='east' if x < 0 else 'west') if x else None
        s.set(x, 11, 25, 'oxidized_cut_copper_slab')
    s.set(0, 12, 25, 'gold_block')
    s.set(0, 13, 25, 'end_rod')
    s.set(0, 7, 25, 'chain')
    s.set(0, 6, 25, 'lantern', hanging='true')
    for x in (-5, 5):
        s.set(x, 11, 25, 'pearlescent_froglight')


def capital():
    s = S('santuario_luz')
    s.disc(0, 0, 0, 27, floor)
    s.ring(0, 0, 0, 24, 'calcite', 2)
    s.ring(0, 0, 5, 7, 'quartz_bricks')
    s.fill(-2, 0, -2, 2, 0, 27, 'quartz_bricks')
    s.fill(0, 0, -2, 0, 0, 27, 'chiseled_quartz_block')
    s.fill(-13, 0, -2, 11, 0, -1, 'quartz_bricks')
    walls(s)
    cathedral(s)
    forge(s)
    market(s)
    barracks(s)
    fountain(s)
    for x, z in ((-4, 2), (4, 2), (-4, 10), (4, 10), (-4, 18), (4, 18), (-10, -12), (10, -12)):
        lamp(s, x, z)
    for x, z in ((-15, -15), (15, -15), (-6, 20), (19, 2)):
        cherry_tree(s, x, z)
    for x, z in ((-8, 3), (8, 4), (-7, 18), (7, 19), (12, -14), (-12, -13)):
        s.set(x, 0, z, 'moss_block')
        s.set(x, 1, z, R.choice(['pink_tulip', 'allium', 'white_tulip']))
    return s


def watchtower():
    s = S('atalaya_luz')
    s.disc(0, 0, 0, 7, floor)
    s.ring(0, 0, 0, 7, 'quartz_bricks')
    for y in range(1, 15):
        s.ring(0, y, 0, 3, white)
    s.clear(-1, 1, 3, 1, 3, 3)
    for y in range(1, 15):
        s.set(0, y, -2, 'ladder', facing='south')
        s.set(0, y, -3, 'quartz_bricks')
    s.disc(0, 15, 0, 5, 'smooth_quartz')
    s.set(0, 15, -2, 'ladder', facing='south')
    s.ring(0, 16, 0, 5, 'diorite_wall')
    for dx, dz in ((4, 0), (-4, 0), (0, 4), (0, -4)):
        s.column(dx, dz, 16, 19, 'quartz_pillar')
    for i, r in enumerate((5.4, 4, 2.8, 1.6, .5)):
        s.disc(0, 20 + i, 0, r, 'oxidized_cut_copper')
    s.set(0, 25, 0, 'end_rod')
    s.set(0, 19, 0, 'ochre_froglight')
    s.chest(2, 16, 1, 'west', 'settlement_light')
    for y in (6, 11):
        for dx, dz in ((3, 0), (-3, 0), (0, 3)):
            s.set(dx, y, dz, 'purple_stained_glass_pane')
    for x in (-3, 3):
        lamp(s, x, 6)
    s.set(-5, 1, -1, 'barrel', facing='up')
    s.set(-5, 1, 0, 'target')
    cherry_tree(s, 6, -5)
    return s


def shrine():
    """Claro con arcos rotos alrededor de un cristal suspendido."""
    s = S('santuario_menor')
    s.disc(0, 0, 0, 9, lambda *_: R.choice(['moss_block', 'moss_block', 'calcite', 'smooth_stone']))
    s.disc(0, 0, 0, 3, 'quartz_bricks')
    s.ring(0, 0, 0, 5, 'chiseled_quartz_block')
    for i in range(6):
        a = i * math.pi / 3
        x, z = round(math.cos(a) * 7), round(math.sin(a) * 7)
        h = (8, 6, 8, 3, 8, 5)[i]
        s.column(x, z, 1, h, 'quartz_pillar')
        if h == 8:
            s.set(x, 9, z, 'pearlescent_froglight')
            s.set(x, 10, z, 'oxidized_cut_copper_slab')
        s.set(round(x * 1.2), 1, round(z * 1.2), 'calcite')
    s.fill(-1, 1, -1, 1, 1, 1, 'quartz_slab')
    s.set(0, 1, 0, 'chiseled_quartz_block')
    for y, r in ((4, 0), (5, 1), (6, 1), (7, 1), (8, 0)):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if abs(dx) + abs(dz) <= r:
                    s.set(dx, y, dz, 'amethyst_block' if (dx or dz) else 'ochre_froglight')
    s.set(0, 9, 0, 'end_rod')
    s.set(0, 3, 0, 'end_rod', facing='down')
    for i in range(16):
        a = i * math.tau / 16
        s.set(round(math.cos(a) * 3.4), 6, round(math.sin(a) * 3.4), 'gold_block' if i % 2 == 0 else 'white_stained_glass')
    s.chest(0, 1, -3, 'south', 'settlement_light')
    return s
