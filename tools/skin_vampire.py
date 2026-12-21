"""Skin 64x64 (formato de jugador) de la vampira noble de los Visitantes, pintada pixel a pixel.

Diseño propio: pelo corto color ceniza con una trenza larga por la espalda, ojos dorados, colmillos, levita bordó de
cuello alto con ribetes de oro viejo, broche de reloj de arena y botas negras.
"""
from PIL import Image

OUT = 'src/main/resources/assets/heavenhell/textures/entity/visitor/vespera.png'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/'
im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))


def c(h):
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


PAL = {
    'S': c('ecdcd6'), 's': c('d2bcb8'), 'd': c('ac9296'),            # piel pálida
    'A': c('cfc9c2'), 'a': c('a9a19d'), 'b': c('7f7678'),            # pelo ceniza
    'R': c('8c2636'), 'r': c('6a1a2c'), 'q': c('461021'),            # bordó
    'G': c('e0b85c'), 'g': c('a07a34'),                              # oro viejo
    'W': c('f4f0e8'), 'w': c('c8c2bc'),                              # blanco hueso
    'K': c('241c24'), 'k': c('151016'), 'j': c('362a36'),            # negro
    'E': c('ffcc3d'), 'e': c('b07a14'), 'M': c('7a2430'), 'L': c('b86a70'), 'B': c('6e5a58'),
}


def paint(x, y, rows):
    """Pinta un mapa de caracteres; '.' deja transparente."""
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch != '.':
                im.putpixel((x + dx, y + dy), PAL[ch])


def box(ox, oy, w, h, d, top, bottom, right, front, left, back):
    for (x, y, rows, fw, fh) in ((ox + d, oy, top, w, d), (ox + d + w, oy, bottom, w, d), (ox, oy + d, right, d, h),
                                 (ox + d, oy + d, front, w, h), (ox + d + w, oy + d, left, d, h),
                                 (ox + 2 * d + w, oy + d, back, w, h)):
        assert len(rows) == fh and all(len(r) == fw for r in rows), (ox, oy, fw, fh, rows)
        paint(x, y, rows)


def mirror(rows):
    return [r[::-1] for r in rows]


# ------------------------------------------------------------ cabeza
head_top = ['baaaaaab', 'aAAAaaAa', 'aAAaaAAa', 'aAaaAAAa', 'aAaaAAaa', 'aaAaAAaa', 'aaAAaAaa', 'baaAaaab']
head_bot = ['dddddddd'] * 8
face = [
    'aAAaAAAa',
    'AAaAAaaA',
    'AasSSaaa',
    'abBSSBsa',
    'sEeSSeEs',
    'sSSssSSs',
    'sMWMMWMs',
    'dsWLLWsd',
]
side_r = ['baaaAAAa', 'baaAAaAa', 'bbaaaASa', 'bbaaaSSs', 'bbaaSSSS', 'bbbadsSS', '.bbadsSS', '..bbddss']
back = ['baaAAaab', 'baAAaAab', 'bAAaaAab', 'bAaaaaAb', 'baaaaaab', 'bbaaaabb', 'bbbAAbbb', '.ddAadd.']
box(0, 0, 8, 8, 8, head_top, head_bot, side_r, face, mirror(side_r), back)

# capa exterior de la cabeza: flequillo ladeado y mechones que salen, más las puntas de las orejas
hat_top = ['........', '.aAAAa..', '.AAaaAA.', '.aAaAAa.', '.aaAAaa.', '..AAaa..', '...aA...', '........']
hat_front = ['aAAAaAAa', 'AAaaAaAA', 'Aa....aA', 'a......a', 'a.......', 'b.......', '........', '........']
hat_side = ['aaaAAAAa', 'baAAaaAA', 'baaa..aA', 'bba.....', 'bb...Ss.', 'b.....s.', '........', '........']
hat_back = ['........', '.aAAAaa.', 'aAaaaAAa', 'aaaaaaaa', '.baaaab.', '..bbbb..', '...Aa...', '...aA...']
box(32, 0, 8, 8, 8, hat_top, ['........'] * 8, hat_side, hat_front, mirror(hat_side), hat_back)

# ------------------------------------------------------------ torso: levita bordó
chest = [
    'qRGWWGRq',
    'qRRGGRRq',
    'rRRGGRRr',
    'rRRgGRRr',
    'rRRGgRRr',
    'rRrqqrRr',
    'rRrgqrRr',
    'qrrqqrrq',
    'KKKKGKKK',
    'qrGqqGrq',
    'qrrqqrrq',
    'qrrqqrrq',
]
tback = ['qrRRRRrq', 'qRRqqRRq', 'rRRqqRRr', 'rRRqqRRr', 'rRRqqRRr', 'rRrqqrRr', 'rrrqqrrr', 'qrrqqrrq',
         'KKKKKKKK', 'qrgqqgrq', 'qrrqqrrq', 'qrrqqrrq']
tside = ['qRrq', 'qRrq', 'qRrq', 'qRrq', 'qRrq', 'qRrq', 'qrrq', 'qrrq', 'KKKK', 'qrrq', 'qrrq', 'qrrq']
box(16, 16, 8, 12, 4, ['qRRssRRq'] * 4, ['qqqqqqqq'] * 4, tside, chest, mirror(tside), tback)
# capa exterior: cuello alto y trenza por la espalda
jfront = ['RG....GR', 'R......R'] + ['........'] * 8 + ['........'] * 2
jback = [
    'RRGaAGRR',
    'R..Aa..R',
    '...aA...',
    '...Aa...',
    '...bA...',
    '...Ab...',
    '...bA...',
    '...Ab...',
    '...GG...',
    '...aA...',
    '...ab...',
    '........',
]
jside = ['RrrR', 'R..R'] + ['....'] * 10
box(16, 32, 8, 12, 4, ['........'] * 4, ['........'] * 4, jside, jfront, mirror(jside), jback)

# ------------------------------------------------------------ brazos (4 px): manga bordó, puño de oro, mano pálida
arm = ['rRRr', 'rRRr', 'rRRr', 'rRRr', 'qRRq', 'rRRr', 'rRRr', 'qrrq', 'GGGg', 'WwWw', 'SSSs', 'sSsd']
arm_back = ['rrrr', 'rRRr', 'rRRr', 'rrrr', 'qrrq', 'rrrr', 'rrrr', 'qrrq', 'gggg', 'wwww', 'sSSs', 'dssd']
for ox, oy in ((40, 16), (32, 48)):
    box(ox, oy, 4, 12, 4, ['rRRr'] * 4, ['ssss'] * 4, arm, arm, arm, arm_back)
puff = ['qRRq', 'RRRR', 'qRRq'] + ['....'] * 4 + ['gGGg'] + ['....'] * 4
for ox, oy in ((40, 32), (48, 48)):
    box(ox, oy, 4, 12, 4, ['qRRq'] * 4, ['....'] * 4, puff, puff, puff, puff)

# ------------------------------------------------------------ piernas: pantalón negro, botas altas
leg = ['jKKk', 'jKKk', 'jKKk', 'jKKk', 'KKKk', 'gGGg', 'kjKk', 'kjKk', 'kjKk', 'kjKk', 'kKKk', 'kkkk']
for ox, oy in ((0, 16), (16, 48)):
    box(ox, oy, 4, 12, 4, ['KKKK'] * 4, ['kkkk'] * 4, leg, leg, leg, leg)
# capa exterior de las piernas: faldones de la levita
tail_f = ['qR..', 'qR..', 'qr..', 'qr..', 'qG..', 'g...'] + ['....'] * 6
tail_o = ['qRrq', 'qRrq', 'qRrq', 'qrrq', 'qrrq', 'gGGg'] + ['....'] * 6
tail_b = ['rRRq', 'rRRq', 'rRrq', 'qRrq', 'qrrq', 'qrrq', 'qrrq', 'gGGg'] + ['....'] * 4
box(0, 32, 4, 12, 4, ['....'] * 4, ['....'] * 4, tail_o, tail_f, ['....'] * 12, tail_b)
box(0, 48, 4, 12, 4, ['....'] * 4, ['....'] * 4, ['....'] * 12, mirror(tail_f), mirror(tail_o), mirror(tail_b))

im.save(OUT)


def preview(path):
    """Vista de frente y de espalda del muñeco armado, con las capas exteriores."""
    out = Image.new('RGBA', (48, 36), c('3a4a34'))

    def part(u, v, w, h, x, y):
        out.alpha_composite(im.crop((u, v, u + w, v + h)), (x, y))
    for bx, front in ((2, True), (28, False)):
        heads = ((8, 8), (40, 8)) if front else ((24, 8), (56, 8))
        for u, v in heads:
            part(u, v, 8, 8, bx + 4, 2)
        for u, v in (((20, 20), (20, 36)) if front else ((32, 20), (32, 36))):
            part(u, v, 8, 12, bx + 4, 10)
        la = ((44, 20), (44, 36)) if front else ((44 + 8, 20), (52, 36))
        ra = ((36, 52), (52, 52)) if front else ((44, 52), (60, 52))
        for u, v in la:
            part(u, v, 4, 12, bx + (0 if front else 12), 10)
        for u, v in ra:
            part(u, v, 4, 12, bx + (12 if front else 0), 10)
        ll = ((4, 20), (4, 36)) if front else ((12, 20), (12, 36))
        rl = ((20, 52), (4, 52)) if front else ((28, 52), (12, 52))
        for u, v in ll:
            part(u, v, 4, 12, bx + (4 if front else 8), 22)
        for u, v in rl:
            part(u, v, 4, 12, bx + (8 if front else 4), 22)
    out.resize((48 * 12, 36 * 12), Image.NEAREST).save(path)


preview(SCR + 'vampire_preview.png')
print('ok')
