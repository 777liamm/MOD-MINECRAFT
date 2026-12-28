"""Exporta todas las estructuras a data/heavenhell/structures y, si se pide, arma una hoja de vista previa."""
import os, sys
import kit, luz, oscuridad
from PIL import Image

ALL = [luz.capital, luz.watchtower, luz.shrine, oscuridad.capital, oscuridad.camp, oscuridad.altar]
OUT = os.path.join(os.path.dirname(__file__), '../../src/main/resources/data/heavenhell/structures')

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    imgs = []
    for f in ALL:
        s = f()
        lo, hi = s.bounds()
        size = s.export(os.path.join(OUT, s.name + '.nbt'))
        # el origen (0,0) de dibujo, para que el juego sepa dónde queda el centro
        print(f'{s.name}: size={size} offset=({lo[0]},{lo[2]}) bloques={len(s.blocks)} vecinos={len(s.residents)}')
        if len(sys.argv) > 1 and 'capital' not in f.__name__:
            imgs.append(kit.render(s, 9))
    if imgs:
        sheet = Image.new('RGB', (sum(i.width for i in imgs[:2]), imgs[0].height and sum(max(i.height for i in imgs[k:k + 2]) for k in (0, 2))), (150, 186, 220))
        y = 0
        for k in (0, 2):
            x = 0
            for i in imgs[k:k + 2]:
                sheet.paste(i, (x, y)); x += i.width
            y += max(i.height for i in imgs[k:k + 2])
        sheet.save(sys.argv[1])
