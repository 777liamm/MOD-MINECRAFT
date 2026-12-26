"""Accesorios y materiales en 16x16, dibujados a mano (cada letra es un pixel). Uso: python3 tools/items/objetos.py [--write] [carpeta]"""
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pixelkit import ASSETS, hx  # noqa: E402

ART = {}


def art(name, palette, grid):
    rows = [r for r in grid.strip('\n').split('\n')]
    assert len(rows) == 16, (name, len(rows))
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (name, y, row, len(row))
        for x, ch in enumerate(row):
            if ch != '.':
                img.putpixel((x, y), hx(palette[ch]) + (255,))
    ART[name] = img


GOLD = {'k': '3a1e10', 'd': '8a5216', 'm': 'd2932a', 'l': 'f5c84e', 'h': 'fff3b0'}

art('abyss_feather', {'k': '08050f', 'd': '1c1430', 'm': '33244f', 'l': '53397e', 'h': '8a63c2', 'q': 'd9c4ff', 'w': '8d8594'}, '''
.............kk.
..........kkkhk.
........kkhhqlk.
......kkhhqllmk.
.....khhqllmmdk.
....khlqlmkmddk.
...khlqlmmmdkk..
...klqlmkmddk...
..klqlmmmddkmk..
..klqmmmddmmdk..
..kmqmmkkmddk...
..kqmmddddkk....
..kwkkddkk......
.kwk..kk........
kwk.............
.k..............
''')

art('abaddon_heart', {'k': '10040a', 'd': '3d0a18', 'm': '6e1024', 'l': 'a81c30', 'h': 'e84050', 'f': 'ffb040', 'F': 'fff0a0', 'i': '57525f', 'I': '2a2630'}, '''
................
...kk....kkk....
..kIik..kmlkk...
..kikkkklhhlk...
.kkiklmkhhlmmk..
kmlikhllmlmfmdk.
kmhIiIllmmfFmdk.
kmhlmiIimfFfmdk.
kmllmmfiIiImddk.
.kmlmfFfmmiIidk.
.kdmmmfmmmdmiIk.
..kdmmmmmddmkik.
...kddmmdddk.k..
....kkdddkk.....
......kdk.......
.......k........
''')

art('rift_shard', {'k': '12082a', 'd': '3b1670', 'm': '7034c4', 'l': 'a96cf0', 'h': 'e3c6ff', 'w': 'ffffff', 'c': '5ff0e0'}, '''
..........kk....
.........khwk...
........khhlk...
.......khwlmk...
......khlwlmk.c.
.....khllwmdk...
....khlllhwdk...
...kwlmlhmmdk...
..khlmmhwmddk...
..klmmhhmmdk....
.kklmhwmmdk.kk..
khlklwmddk.khlk.
kmddkmmdk..kmdk.
.kkkkdkk....kk..
.c...kk.........
................
''')

art('abaddon_seal', {'k': '0c0610', 's': '2b2430', 'S': '4a404e', 'l': '6e6272', 'r': '8c1020', 'R': 'e0303c', 'f': 'ffb040', 'w': '3a0810'}, '''
.....kkkkkk.....
...kklllllSkk...
..klSSSSSSSSsk..
.klSkkkkkkkkSsk.
.kSkwrwwwwrwkSk.
klSkwwRwwRwwkSsk
klSkrrrRRrrrkSsk
klSkwrRffRrwkSsk
klSkwwRffRwwkSsk
klSkwwrRRrwwkSsk
.kSkwRwrrwRwkSk.
.kSskrwwwwrkSsk.
..kSskkkkkkSsk..
...kssSSSSssk...
....kkssskkk....
......kkk.......
''')

art('herald_seal_light', dict(GOLD, W='fffdf4', w='dedad8', g='bcb6c2', c='6fd0f7', C='1b5c99', r='c01830', R='7a0a1c'), '''
......kkkk......
....kkhllmkk....
...khlWWWWmmk...
..khWWwccwwwdk..
..klWwcCCcgwdk..
.khWggwccwggmdk.
.klWWggwwggwwdk.
.kmWwwWwwWwwgdk.
..kmgwggggwgdk..
..kdmggwwggmdk..
...kddmmmmddk...
....kkddddkk....
...krRkkkkrRk...
..krRk....krRk..
..kRk......kRk..
..kk........kk..
''')

art('herald_seal_dark', {'k': '0a0610', 'd': '2a1830', 'm': '48264c', 'l': '6e3a6a', 'h': 'a0608c', 'W': '453752', 'w': '2b2236', 'g': '15101c', 'c': 'ff3d46', 'C': '7a0a1c', 'r': '6a5878', 'R': '37333f'}, '''
..k..........k..
..kk..kkkk..kk..
..khkkhllmkkhk..
...khlWWWWmmk...
..khWWwccwwwdk..
..klWwcCCcgwdk..
.khWgcwccwcgmdk.
.klWWgcwwcgwwdk.
.kmWwwWccWwwgdk.
..kmgwgcCgwgdk..
..kdmggwwggmdk..
...kddmmmmddk...
....kkddddkk....
...krRkkkkrRk...
..krRk....krRk..
..kk........kk..
''')

KEY = '''
.....kkkk.......
...kkhllmk......
..khlkkkkmk.....
..klk.ab.kmk....
.khk.abcb.kdk...
.klk.bccb.kdk...
.kmk..bb.kmdk...
..kmk...kmdk....
..kkmmkmmdk.....
...kkddkhlk.....
.......kmhlk....
........kmhlk...
.........kmhlkk.
..........kmhlmk
.........kmkmhlk
..........k..kk.
'''

# La gema de la llave late: 8 cuadros que recorren el azul (luz) hacia el violeta y el rojo (oscuridad).
CYCLE = ['6fd0f7', '8ab4ff', 'a48cff', 'c46ce8', 'ff3d70', 'c46ce8', 'a48cff', '8ab4ff']


def key_frames():
    sheet = Image.new('RGBA', (16, 128), (0, 0, 0, 0))
    for i, col in enumerate(CYCLE):
        base = hx(col)
        pal = dict(GOLD)
        pal['a'] = 'ffffff'
        pal['b'] = col
        pal['c'] = '%02x%02x%02x' % tuple(int(v * 0.55) for v in base)
        art('_frame', pal, KEY)
        sheet.paste(ART.pop('_frame'), (0, i * 16))
    return sheet


if __name__ == '__main__':
    key = key_frames()
    if '--write' in sys.argv:
        for name, img in ART.items():
            img.save(ASSETS + 'textures/item/%s.png' % name)
            json.dump({"parent": "item/generated", "textures": {"layer0": "heavenhell:item/" + name}},
                      open(ASSETS + 'models/item/%s.json' % name, 'w'), indent=2)
        key.save(ASSETS + 'textures/item/awakening_key.png')
    if sys.argv[-1] != '--write' and len(sys.argv) > 1:
        imgs = list(ART.values()) + [key.crop((0, 0, 16, 16))]
        sheet = Image.new('RGBA', (6 * 160, 2 * 160), (139, 139, 139, 255))
        for i, im in enumerate(imgs):
            sheet.alpha_composite(im.resize((144, 144), Image.NEAREST), ((i % 6) * 160 + 8, (i // 6) * 160 + 8))
        sheet.save(os.path.join(sys.argv[-1], 'objetos.png'))
