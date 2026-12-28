"""Ícono de los huevos de los habitantes: su cara sobre un medallón del color del bando. Correr tras skin_residents.py."""
import json
from PIL import Image

A = 'src/main/resources/assets/heavenhell/'
RING = {'light': ((58, 30, 16), (245, 200, 78), (210, 147, 42)), 'dark': ((10, 6, 14), (124, 104, 150), (70, 52, 92))}
for name in ('light_smith', 'light_merchant', 'light_captain', 'dark_smith', 'dark_merchant', 'dark_captain'):
    skin = Image.open(A + 'textures/entity/visitor/%s.png' % name).convert('RGBA')
    face = skin.crop((8, 8, 16, 16))
    face.alpha_composite(skin.crop((40, 8, 48, 16)))
    face = face.resize((12, 12), Image.NEAREST)
    edge, hi, mid = RING[name.split('_')[0]]
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            corner = min(x, 15 - x) + min(y, 15 - y)
            d = min(x, 15 - x, y, 15 - y)
            if corner < 2:
                continue
            if d == 0 or corner == 2:
                img.putpixel((x, y), edge + (255,))
            elif d == 1:
                img.putpixel((x, y), (hi if x + y < 15 else mid) + (255,))
    img.paste(face, (2, 2))
    img.save(A + 'textures/item/visitor_egg_%s.png' % name)
    json.dump({'parent': 'item/generated', 'textures': {'layer0': 'heavenhell:item/visitor_egg_' + name}},
              open(A + 'models/item/visitor_egg_%s.json' % name, 'w'), indent=2)
