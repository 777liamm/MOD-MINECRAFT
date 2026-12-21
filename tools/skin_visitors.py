"""Skins 64x64 de los otros Visitantes: Aurelio (caballero mensajero), Ilse (oráculo ciega) y Malakar (mercader demonio)."""
from PIL import Image

OUT = 'src/main/resources/assets/heavenhell/textures/entity/visitor/'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/'


def c(h):
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def mirror(rows):
    return [r[::-1] for r in rows]


class Skin:
    def __init__(self, pal):
        self.pal = {k: c(v) for k, v in pal.items()}
        self.im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))

    def paint(self, x, y, rows, w, h):
        assert len(rows) == h and all(len(r) == w for r in rows), (x, y, w, h, rows)
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                if ch != '.':
                    self.im.putpixel((x + dx, y + dy), self.pal[ch])

    def box(self, ox, oy, w, h, d, top, bottom, right, front, left, back):
        self.paint(ox + d, oy, top, w, d)
        self.paint(ox + d + w, oy, bottom, w, d)
        self.paint(ox, oy + d, right, d, h)
        self.paint(ox + d, oy + d, front, w, h)
        self.paint(ox + d + w, oy + d, left, d, h)
        self.paint(ox + 2 * d + w, oy + d, back, w, h)

    def head(self, top, face, side, back, chin):
        self.box(0, 0, 8, 8, 8, top, [chin * 8] * 8, side, face, mirror(side), back)

    def hat(self, top, front, side, back):
        self.box(32, 0, 8, 8, 8, top, ['........'] * 8, side, front, mirror(side), back)

    def torso(self, front, back, side, top):
        self.box(16, 16, 8, 12, 4, [top * 8] * 4, [top * 8] * 4, side, front, mirror(side), back)

    def jacket(self, front, back, side):
        self.box(16, 32, 8, 12, 4, ['........'] * 4, ['........'] * 4, side, front, mirror(side), back)

    def arms(self, rows, cap, hand):
        for ox, oy in ((40, 16), (32, 48)):
            self.box(ox, oy, 4, 12, 4, [cap * 4] * 4, [hand * 4] * 4, rows, rows, rows, rows)

    def sleeves(self, rows, cap):
        for ox, oy in ((40, 32), (48, 48)):
            self.box(ox, oy, 4, 12, 4, [cap * 4] * 4, ['....'] * 4, rows, rows, rows, rows)

    def legs(self, rows, top, sole):
        for ox, oy in ((0, 16), (16, 48)):
            self.box(ox, oy, 4, 12, 4, [top * 4] * 4, [sole * 4] * 4, rows, rows, rows, rows)

    def skirt(self, front, side, back):
        """Capa exterior de las piernas: faldones o túnica."""
        empty = ['....'] * 12
        self.box(0, 32, 4, 12, 4, ['....'] * 4, ['....'] * 4, side, front, empty, back)
        self.box(0, 48, 4, 12, 4, ['....'] * 4, ['....'] * 4, empty, mirror(front), mirror(side), mirror(back))


def aurelio():
    s = Skin({'S': 'd9a883', 's': 'bd8a68', 'H': 'c99a4a', 'h': '96692c', 'i': '6b4720', 'E': '3f7fd0', 'W': 'f2efe8', 'M': '8a4a40',
              'P': 'dfe4ea', 'p': 'a9b2c0', 'o': '6c768a', 'G': 'e6bd5c', 'g': 'a57c32', 'B': '2e56a8', 'b': '1f3b7c', 'n': '152956',
              'L': '6a4630', 'l': '48301f'})
    s.head(['hHHHHHHh', 'HHhHHHHH', 'HhHHHhHH', 'HHHHhHHH', 'HHhHHHHH', 'hHHHHHhH', 'HHHhHHHH', 'hhHHHHhh'],
           ['HHHHhHHH', 'HhHHHhHH', 'hSSHHSSh', 'SiiSSiiS', 'SWESSEWS', 'SSSssSSS', 'sSSMMSSs', 'ssSSSSss'],
           ['hHHHHHHH', 'hhHHhHHH', 'ihhHHhSS', 'ihhhSSSS', 'iihsSSSS', '.iissSSS', '..sssSSS', '...sssss'],
           ['hHHHHHHh', 'HHhHHhHH', 'hHHHHHHh', 'hhHhhHhh', 'ihhhhhhi', 'iihhhhii', 'ssiiiiss', 'ssssssss'], 's')
    s.hat(['........', '..HHH...', '.HHhHH..', '.HhHHHH.', '..HHhHH.', '...HH...', '........', '........'],
          ['.HHHHHH.', 'HHh..hHH', 'h......h'] + ['........'] * 5,
          ['.HHHHHHH', 'hHhh..hH', 'hh......'] + ['........'] * 5,
          ['..HHHH..', '.HhHHhH.', 'hHHhhHHh', '.hh..hh.'] + ['........'] * 4)
    s.torso(['pGPPPPGp', 'PPGGGGPP', 'oPBBBBPo', 'pBBGGBBp', 'pBGWWGBp', 'pBGWWGBp', 'pBBGGBBp', 'oBBBBBBo', 'LLLGGLLL', 'pBbBBbBp', 'oBbBBbBo', 'obbBBbbo'],
            ['pPPPPPPp', 'PPPPPPPP', 'oPPPPPPo', 'pPPooPPp', 'pPPPPPPp', 'pPPPPPPp', 'ooPPPPoo', 'oooooooo', 'LLLLLLLL', 'pppppppp', 'oppppppo', 'oooooooo'],
            ['pPPp', 'PPPP', 'oPPo', 'pPPp', 'pPPp', 'pPPp', 'oPPo', 'oooo', 'LLLL', 'pppp', 'oppo', 'oooo'], 'p')
    cape = ['GBBBBBBG', 'BBBBBBBB', 'bBBBBBBb', 'bBBbBBBb', 'bBBbBBBb', 'bBbbBBbb', 'bBbBBBbb', 'bBbBBbbb', 'nBbBBbbn', 'nbbBbbbn', 'nbbbbbbn', 'gGGGGGGg']
    s.jacket(['G......G'] + ['........'] * 11, cape, ['G...', 'b...'] + ['....'] * 10)
    s.arms(['pPPp', 'PPPP', 'oPPo', 'GGGg', 'bBBb', 'bBBb', 'oPPo', 'pPPp', 'GGGg', 'pPPp', 'oppo', 'oooo'], 'P', 'o')
    s.sleeves(['GPPG', 'PPPP', 'pPPp', 'gGGg'] + ['....'] * 8, 'P')
    s.legs(['bBBb', 'bBBb', 'bBBb', 'bBBb', 'GGGg', 'pPPp', 'pPPp', 'oPPo', 'pPPp', 'pPPp', 'oppo', 'oooo'], 'b', 'o')
    s.skirt(['BB..', 'Bb..', 'Bb..', 'bb..', 'Gg..'] + ['....'] * 7, ['pPPp', 'oPPo', 'oooo'] + ['....'] * 9,
            ['bBBb', 'bBBb', 'bBbb', 'nbbn', 'nbbn', 'nbbn', 'nbbn', 'gGGg'] + ['....'] * 4)
    return s


def ilse():
    s = Skin({'S': 'e8c4aa', 's': 'cfa18a', 'M': 'a85e5c', 'W': 'f6f4ee', 'w': 'd8d6d4', 'v': 'aeb0bc', 'u': '7f8498',
              'B': '9fd0ee', 'b': '5f98c8', 'G': 'ecc766', 'g': 'a9823a', 'H': 'e9e4d8', 'h': 'bdb5a6'})
    s.head(['WWWWWWWW'] * 8,
           ['wWWWWWWw', 'WHHHHHHW', 'HHSSSSHH', 'GGGGGGGG', 'gSggggSg', 'hSSssSSh', 'hSSMMSSh', 'hsSSSSsh'],
           ['wWWWWWWW', 'wWWWWWHH', 'vwWWWHHS', 'vwWWGGGG', 'vwwWwhSS', 'uvwwwhSS', 'uvvwwhsS', 'uuvvwhss'],
           ['wWWWWWWw', 'wWWWWWWw', 'wWWwwWWw', 'vWWwwWWv', 'vwWwwWwv', 'vwwwwwwv', 'uvwwwwvu', 'uvvvvvvu'], 's')
    s.hat(['.wwwwww.', 'wWWWWWWw', 'wWWWWWWw', 'wWWwwWWw', 'wWWwwWWw', 'wWWWWWWw', 'wWWWWWWw', 'BBBBBBBB'],
          ['bBBBBBBb', 'W......W', 'W......W', 'W......W', 'w......w', 'w......w', 'v......v', 'G......G'],
          ['BWWWWWWW', 'bWWWWWWW', '.wWWWWWW', '.wWWWWWw', '..wWWWWw', '..wWWWwv', '..vwWwwv', '..GGGGGg'],
          ['wWWWWWWw', 'wWWWWWWw', 'wWWwwWWw', 'wWWwwWWw', 'vWwwwwWv', 'vWwwwwWv', 'vwwwwwwv', 'gGGGGGGg'])
    s.torso(['wWBssBWw', 'wWWBBWWw', 'WWBGGBWW', 'WWWBBWWW', 'vWWBBWWv', 'vWWBBWWv', 'GGGggGGG', 'vWWGGWWv', 'vWWBgWWv', 'vWwBBwWv', 'vWwBBwWv', 'vWwBBwWv'],
            ['wWWWWWWw', 'WWWWWWWW', 'WWWWWWWW', 'vWWwwWWv', 'vWWwwWWv', 'vWWwwWWv', 'GGGGGGGG', 'vWWwwWWv', 'vWwwwwWv', 'vWwwwwWv', 'vWwwwwWv', 'vWwwwwWv'],
            ['wWWw', 'WWWW', 'WWWW', 'vWWv', 'vWWv', 'vWWv', 'GGGG', 'vWWv', 'vWWv', 'vWWv', 'vWWv', 'vWWv'], 'w')
    s.jacket(['bB....Bb', '.bB..Bb.', '..bBBb..'] + ['........'] * 9,
             ['BBBBBBBB', 'bBBBBBBb', '.bBBBBb.', '..bGGb..'] + ['........'] * 8, ['BBBB', 'bbbb'] + ['....'] * 10)
    s.arms(['WWWW', 'WWWW', 'wWWw', 'wWWw', 'vWWv', 'vWWv', 'vWWv', 'vWWv', 'BBBb', 'sSSs', 'sSSs', 'sSSs'], 'W', 's')
    s.sleeves(['....'] * 4 + ['vWWv', 'vWWv', 'vWWv', 'uWWu', 'GGGg'] + ['....'] * 3, '.')
    s.legs(['vWWv'] * 9 + ['uvvu', 'GggG', 'gggg'], 'w', 'g')
    s.skirt(['WW..', 'WW..', 'Ww..', 'Ww..', 'Wv..', 'Wv..', 'Wv..', 'wv..', 'wv..', 'vu..', 'GG..', '....'],
            ['wWWw'] * 6 + ['vWWv'] * 3 + ['uvvu', 'GGGg', '....'],
            ['wWWw'] * 6 + ['vWWv'] * 3 + ['uvvu', 'GGGg', '....'])
    return s


def malakar():
    s = Skin({'S': '8a3f44', 's': '6c2d36', 'd': '4a1c28', 'K': '1a1218', 'k': '0e0a0e', 'N': 'e8dcc0', 'n': 'b6a586', 'm': '7a6a56',
              'E': 'ffd23a', 'W': 'f2ead8', 'G': 'e0b450', 'g': '9a7428', 'P': '4c2a62', 'p': '361b48', 'q': '230f30', 'L': '6e4a30', 'l': '4a301f'})
    s.head(['KKKKKKKK', 'KkKKKKkK', 'KKKkkKKK', 'KKkKKkKK', 'KKKKKKKK', 'kKKKKKKk', 'KKKKKKKK', 'dKKKKKKd'],
           ['KKkKKkKK', 'KsSSSSsK', 'sSSSSSSs', 'sddSSdds', 'SEkSSkES', 'SSSssSSS', 'sWWGWWWs', 'ddKKKKdd'],
           ['KKKKKKKK', 'KKKKKKsS', 'kKKKKsSS', 'kKKSsSSS', 'kkKsdSSS', '.kksssSS', '..dsssKK', '...ddKKK'],
           ['KKKKKKKK', 'KkKKKKkK', 'KKKKKKKK', 'kKKkkKKk', 'kkKKKKkk', 'kkkKKkkk', 'ddkkkkdd', 'dddddddd'], 'd')
    s.hat(['N......N', 'Nn....nN', '.n....n.', '.m....m.', '........', '........', '........', '........'],
          ['N......N', 'nN....Nn', '.m....m.'] + ['........'] * 5,
          ['.....NN.', '...nnNn.', '..mnn...', '..mm....', '......S.', '........', '......G.', '........'],
          ['N......N', 'n......n', 'm......m'] + ['........'] * 5)
    s.torso(['qPGssGPq', 'pPPGGPPp', 'pPPKKPPp', 'pPGKKGPp', 'pPPKKPPp', 'pPGKKGPp', 'qPPKKPPq', 'LLlGGlLL', 'lLlLLlLl', 'pPPqqPPp', 'pPpqqpPp', 'qppqqppq'],
            ['qPPPPPPq', 'pPPPPPPp', 'pPPqqPPp', 'pPqPPqPp', 'pPPqqPPp', 'pPPPPPPp', 'qPPPPPPq', 'qppppppq', 'LLLLLLLL', 'pPPqqPPp', 'pPpqqpPp', 'qppqqppq'],
            ['pPPp'] * 7 + ['LLLL', 'LllL', 'pPPp', 'pPPp', 'qppq'], 's')
    s.jacket(['G......G', 'g......g'] + ['........'] * 5 + ['.......L', '.....LLL', '.....LGL', '.....LLl', '........'],
             ['GppppppG', 'gpPPPPpg', '.gggggg.'] + ['........'] * 9, ['GppG', 'g..g'] + ['....'] * 10)
    s.arms(['pPPp', 'pPPp', 'pPPp', 'qPPq', 'pPPp', 'pPPp', 'qPPq', 'GGGg', 'sSSs', 'sSSs', 'GsGs', 'dssd'], 'P', 'd')
    s.sleeves(['....'] * 5 + ['pPPp', 'pPPp', 'gGGg'] + ['....'] * 4, '.')
    s.legs(['kKKk'] * 6 + ['lLLl', 'GGGg', 'lLLl', 'lLLl', 'llll', 'kkkk'], 'K', 'k')
    s.skirt(['Pp..', 'Pp..', 'Pp..', 'Pq..', 'pq..', 'pq..', 'Gg..'] + ['....'] * 5,
            ['pPPp', 'pPPp', 'pPPp', 'qPPq', 'qppq', 'qppq', 'gGGg'] + ['....'] * 5,
            ['pPPp', 'pPPp', 'pPPp', 'qPPq', 'qPpq', 'qppq', 'qppq', 'qppq', 'gGGg'] + ['....'] * 3)
    return s


def view(im, front):
    out = Image.new('RGBA', (20, 36), c('3a4a34'))

    def part(u, v, w, h, x, y):
        out.alpha_composite(im.crop((u, v, u + w, v + h)), (x, y))
    for u, v in (((8, 8), (40, 8)) if front else ((24, 8), (56, 8))):
        part(u, v, 8, 8, 6, 2)
    for u, v in (((20, 20), (20, 36)) if front else ((32, 20), (32, 36))):
        part(u, v, 8, 12, 6, 10)
    for u, v in (((44, 20), (44, 36)) if front else ((52, 20), (52, 36))):
        part(u, v, 4, 12, 2 if front else 14, 10)
    for u, v in (((36, 52), (52, 52)) if front else ((44, 52), (60, 52))):
        part(u, v, 4, 12, 14 if front else 2, 10)
    for u, v in (((4, 20), (4, 36)) if front else ((12, 20), (12, 36))):
        part(u, v, 4, 12, 6 if front else 10, 22)
    for u, v in (((20, 52), (4, 52)) if front else ((28, 52), (12, 52))):
        part(u, v, 4, 12, 10 if front else 6, 22)
    return out


if __name__ == '__main__':
    sheet = Image.new('RGBA', (20 * 6 + 14, 36), c('22282a'))
    x = 0
    for name, fn in (('aurelio', aurelio), ('ilse', ilse), ('malakar', malakar)):
        im = fn().im
        im.save(OUT + name + '.png')
        for front in (True, False):
            sheet.alpha_composite(view(im, front), (x, 0))
            x += 20 if front else 27
    sheet.resize((sheet.width * 9, sheet.height * 9), Image.NEAREST).save(SCR + 'visitors_preview.png')
    print('ok')
