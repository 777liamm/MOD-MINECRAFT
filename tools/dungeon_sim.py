"""Simula la forma de la mazmorra (espejo de DungeonBuilder) para comprobar que se puede recorrer y dibujar su plano.
Uso: python3 tools/dungeon_sim.py [salida.png]"""
import math, sys
from collections import deque
from PIL import Image, ImageDraw, ImageFont

ABYSS = -26
air, solid = set(), set()
R = lambda v: math.floor(v + 0.5)

def open_(x, y, z): air.add((x, y, z))

def dome(cx, floor, cz, radius, height):
    for x in range(-radius - 1, radius + 2):
        for z in range(-radius - 1, radius + 2):
            d = math.hypot(x, z) / (radius + math.sin(math.atan2(z, x) * 8) * 0.45)
            if d > 1: continue
            for y in range(R(height * (0.55 + 0.45 * math.sqrt(1 - d * d)))): open_(cx + x, floor + y, cz + z)

def box(x0, x1, floor, height, z0, z1):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(height): open_(x, floor + y, z)

def cavern(cx, cz, rx, rz, bottom, top):
    for x in range(-rx - 2, rx + 3):
        for z in range(-rz, rz + 1):
            for y in range(bottom, top + 1):
                rough = math.sin(x * .7 + y * .45) * .07 + math.cos(z * .6 - y * .3) * .07
                cap = ((y - (top - 4)) / 6) ** 2 if y > top - 4 else 0
                if x * x / rx ** 2 + z * z / rz ** 2 + rough + cap <= 1: open_(cx + x, y, cz + z)

def passage(radius, height, pts):
    for a, b in zip(pts, pts[1:]):
        steps = max(1, math.ceil(max(abs(b[0] - a[0]), abs(b[2] - a[2])) * 2))
        for s in range(steps + 1):
            t = s / steps
            px, pz = a[0] + (b[0] - a[0]) * t, a[2] + (b[2] - a[2]) * t
            floor = math.floor(a[1] + (b[1] - a[1]) * t)
            r = math.ceil(radius)
            for x in range(-r, r + 1):
                for z in range(-r, r + 1):
                    d = math.hypot(x, z) / radius
                    if d > 1: continue
                    for y in range(height - 1 if d > .75 else height): open_(R(px) + x, floor + y, R(pz) + z)

# ---- igual que DungeonBuilder.carve()
dome(0, 0, 0, 7, 7)
passage(3.0, 6, [(0, 0, 6), (0, 0, 10), (7, -3, 17), (8, -4, 22), (0, -6, 30)])
cavern(0, 45, 14, 16, ABYSS, 6)
passage(3.0, 6, [(0, -6, 59), (0, -6, 67)])
dome(0, -6, 80, 16, 13)
passage(2.6, 5, [(-14, -6, 80), (-24, -6, 79), (-30, -6, 89), (-36, -6, 90)])
box(-54, -34, -6, 8, 86, 94); box(-48, -40, -6, 10, 80, 100); dome(-44, -6, 90, 7, 11)
passage(2.6, 5, [(14, -6, 80), (24, -6, 80), (24, -6, 68), (40, -6, 68), (40, -6, 80), (43, -6, 85)])
dome(44, -6, 89, 9, 9)
passage(4.5, 8, [(0, -6, 93), (0, -6, 98), (0, 0, 114)])
dome(0, 0, 133, 20, 18)

# ---- suelo y muros
for c in air:
    for d in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
        n = (c[0]+d[0], c[1]+d[1], c[2]+d[2])
        if n not in air and n[1] > ABYSS: solid.add(n)

# ---- detalles que estorban o sostienen
def put(x, y, z): solid.add((x, y, z))
points = [(0,28),(0,32),(-6,39),(5,49),(0,57),(0,61)]
for a, b in zip(points, points[1:]):
    steps = max(abs(b[0]-a[0]), abs(b[1]-a[1])) * 3
    for s in range(steps + 1):
        px, pz = a[0]+(b[0]-a[0])*s/steps, a[1]+(b[1]-a[1])*s/steps
        for x in (-1,0,1): put(R(px)+x, -7, R(pz))
        put(R(px), -7, R(pz)+1)
for cx, cz in ((-6,39),(5,49)):
    for x in range(-3,4):
        for z in range(-3,4):
            if x*x+z*z <= 11: put(cx+x, -7, cz+z)
def pillar(x, f, z, h):
    for y in range(h): put(x, f+y, z)
    for dx, dz in ((1,0),(-1,0),(0,1),(0,-1)): put(x+dx, f, z+dz)
def brazier(x, f, z):
    for y in range(3): put(x, f+y, z)
for x, z in ((-4,-3),(4,-3),(-4,3),(4,3)): brazier(x, 0, z)
for i in range(8):
    a = math.pi/8 + i*math.pi/4
    pillar(R(math.cos(a)*11), -6, 80+R(math.sin(a)*11), 3 if i%3==0 else 12)
for x in range(-49, -38, 5):
    for z in (83, 96):
        for i in (-1,0,1): put(x, -6, z+i); put(x-1, -6, z+i)
for i in range(6):
    a = i*math.pi/3
    pillar(44+R(math.cos(a)*6), -6, 89+R(math.sin(a)*6), 9)
for i in range(10):
    a = i*math.pi/5 + math.pi/10
    x, z = R(math.cos(a)*15.5), 133+R(math.sin(a)*15.5)
    pillar(x, 0, z, 16 if i%2==0 else 4)
    if i%2: brazier(x, 4, z)
for x, y, z in ((-51,-5,90),(44,-5,94)):
    for dy in (-1,0): put(x, y+dy, z)

def stand(x, y, z):
    return (x,y-1,z) in solid and (x,y,z) not in solid and (x,y+1,z) not in solid

seen, q = {(0,0,-2)}, deque([(0,0,-2)])
while q:
    x, y, z = q.popleft()
    for dx, dz in ((1,0),(-1,0),(0,1),(0,-1)):
        for dy in (0, 1, -1, -2, -3):
            n = (x+dx, y+dy, z+dz)
            if n in seen or not stand(*n): continue
            if dy == 1 and (x, y+2, z) in solid: continue
            seen.add(n); q.append(n)
            break

def floor_at(x, z, lo=-12, hi=8):
    ys = [y for y in range(lo, hi) if (x,y,z) in seen]
    return min(ys) if ys else None

def check():
    goals = {'tras el puente': (0,61), 'rotonda': (0,74), 'sello oeste': (-50,90), 'sello este': (44,92),
             'cofre': (49,89), 'procesion': (0,105), 'jefe': (0,133)}
    for name, (x, z) in goals.items():
        print(f'{name:14s}', 'OK' if floor_at(x, z) is not None else 'NO LLEGA', floor_at(x, z))

if __name__ == '__main__':
    check()
    print('suelo en trampas:', {(x,z): floor_at(x,z) for x, z in ((20,80),(24,76),(24,72),(28,68),(32,67),(32,69),(36,68),(40,72),(40,76),(-2,97),(2,97),(0,102),(-2,106),(2,106))})
    # plano desde arriba
    S, X0, X1, Z0, Z1 = 6, -58, 58, -10, 156
    img = Image.new('RGB', ((Z1-Z0)*S, (X1-X0)*S + 24), (14, 10, 20))
    d = ImageDraw.Draw(img)
    top = {}
    for x, y, z in seen: top[(x,z)] = max(y, top.get((x,z), -99))
    for (x, z), y in top.items():
        v = max(0, min(1, (y + 8) / 10))
        d.rectangle([(z-Z0)*S, (x-X0)*S+24, (z-Z0)*S+S-1, (x-X0)*S+24+S-1], fill=(int(70+120*v), int(50+100*v), int(110+110*v)))
    font = ImageFont.load_default()
    for label, x, z in (('Entrada',-11,-4),('Escalera',-9,14),('Puente sobre el abismo',-18,34),('Rotonda',-20,74),
                        ('Cripta (sello)',-25,84),('Galeria de trampas',20,58),('Capilla (sello)',32,82),('Procesion',8,98),('Jefe',-24,128)):
        d.text(((z-Z0)*S, (x-X0)*S+24), label, fill=(255, 235, 170), font=font)
    d.text((6, 6), 'Plano de la mazmorra (avanza hacia la derecha; mas claro = mas alto). Puede salir espejada.', fill=(230,230,240), font=font)
    img.save(sys.argv[1] if len(sys.argv) > 1 else 'dungeon_plan.png')
