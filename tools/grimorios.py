"""Grimorios 16x16: un libro de tapa distinta por escuela, con su emblema. Uso: python3 tools/grimorios.py [hoja.png]"""
import json
import sys
from PIL import Image

ASSETS = 'src/main/resources/assets/heavenhell/'

# tapa (sombra, cuerpo, luz), herraje, emblema (cuerpo, brillo)
TAPAS = {
    'arcane': ('0e3a40', '1d7680', '48c0c0', 'c8d8dc', 'bff6ee', 'ffffff'),
    'fire': ('4a0c04', '8c1e08', 'c8420e', 'e8b040', 'ffa020', 'fff27a'),
    'ice': ('16305c', '2c5c98', '5c98d0', 'd8ecf8', 'a8e8ff', 'ffffff'),
    'wind': ('103c2c', '1f6c50', '48a880', 'd0e8c8', '98f0c0', 'ffffff'),
    'water': ('081848', '12308c', '2660c8', '9ccce0', '60c0ff', 'e8fcff'),
    'lightning': ('14143c', '26266c', '40409c', 'f0d850', 'fff27a', 'ffffff'),
    'shadow': ('100818', '26143a', '422658', '8c8498', 'b060c8', 'f0c0ff'),
    'blood': ('240408', '54080f', '84101a', 'a89090', 'e02838', 'ffb0a8'),
    'soul': ('06201e', '0e3c38', '1a6258', '90b8a8', '40e0a8', 'e8fff4'),
    'holy': ('8c7a58', 'd0c098', 'f0e8cc', 'd89c20', 'ffc830', 'fff6b8'),
    'barrier': ('1c1440', '342a70', '524aa0', 'c0c0e0', 'a898ff', 'f4f0ff'),
    'steel': ('20262e', '3a4450', '5c6a78', 'b8c4cc', 'd8e8f0', 'ffffff'),
    'aura': ('3c1c08', '6c3812', 'a0601e', 'e8c078', 'ffd9a0', 'fffaf0'),
}

#  o contorno · S lomo · B tapa · L canto de luz · P hojas · Q sombra de hojas · M herraje · C campo del emblema
LIBRO = """
................
...oooooooooo...
..oSLLLLLLLLMo..
..oSLBBBBBBBBo..
..oSBCCCCCCBBo..
..oSBCCCCCCBBo..
..oMBCCCCCCBMMo.
..oSBCCCCCCBMMo.
..oSBCCCCCCBBo..
..oSBCCCCCCBBo..
..oSBBBBBBBBBo..
..oSMBBBBBBBMo..
..oSoooooooooo..
..oSPPPPPPPPQo..
...oooooooooo...
................
"""

# emblemas de 6x6 sobre el campo (columnas 5..10, filas 4..9)
EMBLEMAS = {
    'arcane': ['..ee..', '.e..e.', 'e.ff.e', 'e.ff.e', '.e..e.', '..ee..'],
    'fire': ['...e..', '..ee..', '..efe.', '.eefee', '.effe.', '..ee..'],
    'ice': ['..f...', 'e.e.e.', '.efe..', 'fefef.', '.efe..', 'e.e.e.'],
    'wind': ['.eeee.', '.....f', '..ff.f', '.f..f.', '.f....', '..eeee'],
    'water': ['..f...', '..e...', '.eee..', 'eefee.', 'efeee.', '.eee..'],
    'lightning': ['...ee.', '..ee..', '.effe.', '..ee..', '.ee...', '.e....'],
    'shadow': ['..eee.', '.ee...', 'ee..f.', 'ee....', '.ee...', '..eee.'],
    'blood': ['..e...', '..ee..', '.eeee.', 'efeeee', 'effeee', '.eeee.'],
    'soul': ['..ee..', '.efef.', '.eeee.', '.eeee.', 'e.ee..', '..e.e.'],
    'holy': ['..ff..', '..ee..', 'feeeef', '..ee..', '..ee..', '..ee..'],
    'barrier': ['.eeee.', 'e....e', 'e.ff.e', 'e.ff.e', '.e..e.', '..ee..'],
    'steel': ['.....f', '....fe', '...fe.', 'e.fe..', '.ee...', 'ee.e..'],
    'aura': ['..e...', '.eee..', 'eefee.', '.efe..', 'eeeee.', 'e.e.e.'],
}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def libro(school):
    s, b, l, m, e, f = (rgb(c) for c in TAPAS[school])
    campo = tuple((s[i] + b[i]) // 2 for i in range(3)) + (255,)
    colores = {'o': rgb('0a0608'), 'S': s, 'B': b, 'L': l, 'M': m, 'C': campo,
               'P': rgb('e8dcc0'), 'Q': rgb('a89878')}
    img = Image.new('RGBA', (16, 16))
    for y, fila in enumerate(LIBRO.strip('\n').split('\n')):
        for x, c in enumerate(fila):
            if c != '.':
                img.putpixel((x, y), colores[c])
    for y, fila in enumerate(EMBLEMAS[school]):
        for x, c in enumerate(fila):
            if c != '.':
                img.putpixel((5 + x, 4 + y), e if c == 'e' else f)
    return img


def guardar(path, data):
    with open(path, 'w') as out:
        json.dump(data, out, indent=2)
        out.write('\n')


if __name__ == '__main__':
    hoja = Image.new('RGBA', (7 * 86, 2 * 86), (90, 90, 90, 255))
    overrides = []
    for i, school in enumerate(TAPAS):
        img = libro(school)
        img.save(ASSETS + 'textures/item/grimoire_%s.png' % school)
        hoja.alpha_composite(img.resize((80, 80), Image.NEAREST), ((i % 7) * 86 + 3, (i // 7) * 86 + 3))
        guardar(ASSETS + 'models/item/grimoire_%s.json' % school,
                {'parent': 'item/generated', 'textures': {'layer0': 'heavenhell:item/grimoire_%s' % school}})
        overrides.append({'predicate': {'heavenhell:school': i}, 'model': 'heavenhell:item/grimoire_%s' % school})
    guardar(ASSETS + 'models/item/skill_grimoire.json',
            {'parent': 'item/generated', 'textures': {'layer0': 'heavenhell:item/grimoire_arcane'}, 'overrides': overrides})
    if len(sys.argv) > 1:
        hoja.save(sys.argv[1])
