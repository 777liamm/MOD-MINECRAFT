"""Armas en 32x32, dibujadas a mano fila por fila. Cada linea es "x pixeles" y su numero de linea es la fila."""
from dibujos16 import IRON, ARMAS16  # noqa: F401  (mismos nombres de arma)

ARMAS32 = {}


def arma(name, palette, art):
    lines = art.strip('\n').split('\n')
    assert len(lines) == 32, (name, len(lines))
    grid = [['.'] * 32 for _ in range(32)]
    for y, line in enumerate(lines):
        # Cada linea puede tener varios tramos separados por " | ".
        for part in line.split('|'):
            part = part.strip()
            if part in ('', '-'):
                continue
            x, chars = part.split(' ', 1)
            for i, c in enumerate(chars.strip()):
                if c != '.':
                    assert 0 <= int(x) + i < 32 and c in palette, (name, y, int(x) + i, c)
                    grid[y][int(x) + i] = c
    ARMAS32[name] = (palette, [''.join(r) for r in grid])


arma('dark_sword', {'o': ('110a15', 1), 'L': ('cdc0dc', 1), 'l': ('8e7ca4', 1), 'm': ('564468', 1), 'd': ('33263f', 1),
                    'r': ('ff3a4a', 1), 'q': ('99102a', 1), 'h': ('6e677c', 2.2), 'H': ('b4adc0', 2.2), 'i': ('3b3447', 2.2),
                    'R': ('e81c34', 3), 'P': ('ffc0b0', 3), 'g': ('4a0c18', 1.8), 'w': ('a8202e', 1.8), 'c': ('7a0e20', 0.6),
                    'C': ('c4243a', 0.6)}, """
26 oooooo
25 oLLLlmo
24 oLllmmdo
23 oLllmqmdo
22 oLlmmrmdo
21 oLlmqrmddo
20 oLlmrqmmdo
19 oLlmmrmddo
18 ooLmqrmmdo
19 oLmrmmddo
18 oLlmrqmdoo
16 oLlmqrmmdo
15 oLlmmrmmddo
14 oLlmrqmmdo
6 oo | 13 oLlmqrmdoo
6 oHo | 12 oLlmmrmmdo
7 oHHoo | 12 ooLmqrmddo
7 oiHhhooLlmrmmdo
8 oiihhHHlmrmddoo
9 ooiihhHHhmdoo
11 oiihRRHhoo
10 oghRPRRhhoooo
9 ogwoiRRihHhhhoo
8 ogwgooiiiihHHHhoo
7 owggo.oooooiihhHo
6 ogwgo | 17 oooihho
5 owggo | 20 oihho
4 ogwgo | 21 oiho
2 oohhiio | 22 ooho
1 ohHRhiooc | 23 oo
1 ohRRiicCco
2 oiiio.ocCo
""")

arma('divine_sword', {'o': ('2b2544', 1), 'W': ('ffffff', 1), 's': ('dce4f2', 1), 't': ('b4c0da', 1), 'd': ('7884a8', 1),
                      'b': ('58bef4', 1), 'B': ('aeeaff', 1), 'u': ('2a7cc4', 1), 'w': ('f6f0e4', 1.6), 'v': ('cfc6d0', 1.6),
                      'x': ('948ca8', 1.6), 'y': ('d8982a', 2.2), 'Y': ('ffdc68', 2.2), 'z': ('8c5618', 2.2),
                      'G': ('dff8ff', 3.2), 'g': ('3ca6ec', 3.2), 'e': ('1c64a8', 3.2)}, """
27 ooooo
26 oWWWso
25 oWWstdo
24 oWWBtdo
23 oWsBbtdo
22 oWsBbtdo
21 oWsBbtdo
20 oWsBbtdo
19 oWsBbtdo
18 oWsBbtdo
17 oWsBbtdo
16 oWsBbtdo
15 oWsButdo
3 oo | 14 oWsBbtdo
2 owwo | 13 oWsBbtdo
2 owwvo | 12 oWsBbtdo
3 owwvoo | 11 oWsBbtdo
3 owwwvvooWsBbtdo
4 ovwwwvvooBbtdooo
4 ooxvwwvyYYbtdoYYYyoo
6 ooxvvyYGGYyozzyyyYYyo
8 ooyzyYggeYyvvvvzzoo
9 ozzoyYeeyyxwwwwvvoo
9 ogzooyyzzooxxvwwwwvo
8 oYgzo.ooo | 19 ooxxvvwwo
7 oYgzo | 21 oooxxvwo
6 oYgzo | 24 oooxo
5 oYgzo | 27 oo
3 ooyzzo
2 oyYGgzo
2 oyGgezo
3 ozzzo
""")

arma('battle_axe', {'o': ('1b1220', 1), 'W': ('ffffff', 0.7), 'S': ('e6ecf6', 1.2), 's': ('bec6da', 1.2), 't': ('949ec0', 1.2),
                    'd': ('646c92', 1.2), 'y': ('d8982a', 2.2), 'Y': ('ffdc68', 2.2), 'z': ('8c5618', 2.2),
                    'G': ('dff8ff', 3.2), 'g': ('45aef0', 3.2), 'e': ('1c64a8', 3.2), 'k': ('9a683a', 1.4),
                    'K': ('6e4422', 1.4), 'j': ('46280f', 1.4), 'c': ('3490d0', 1.9), 'C': ('78c8f0', 1.9), 'n': ('1f5c96', 1.9),
                    'f': ('3490d0', 0.6), 'F': ('78c8f0', 0.6)}, """
13 ooo
12 oWSo
11 oWSso | 24 ooo
10 oWSsso | 23 oStdo
9 oWSsstdo | 21 oSstdo
8 oWSssttdo | 19 ooSstdo
7 oWSssstttdoooyYYzdo
7 oWSsssstttyyYYGyzo
7 oWSssssttyYzzGgyo
7 oWSsssstyYzsyegyo
8 oWSsssyYzssyyyYSsso
8 oWSsssyzssdoKyyStsso
9 oWSsstyzdoKkKoyyStsSo
10 oWStddooKkKoodoStsWo
11 ooooo.oKkKo..oodoSso
16 ooKkKo | 25 oodoo
14 ooKkKo | 27 oo
13 ooooKkjo
12 ooooKjo
11 oCcco
10 oCcno
9 oCcno
8 okKjo
7 okKjo
6 okKjo
5 oCcno
4 oCcno
3 okKjo
2 oyYjo
1 oyYGzo
1 oyYyzo
2 oooo
""")

arma('scythe', {'o': ('0d0910', 1), 'L': ('eae6f4', 0.8), 'l': ('a8a2bc', 0.9), 'm': ('726c86', 1), 'd': ('423c52', 1.2),
                'w': ('efe9d2', 2.8), 'v': ('beb498', 2.8), 'x': ('7c705c', 2.8), 'e': ('46f4b0', 3), 'E': ('d4ffe8', 3),
                'k': ('8a5a30', 1.4), 'K': ('61391c', 1.4), 'j': ('3c200e', 1.4), 'c': ('7a2a2a', 1.9), 'C': ('a84436', 1.9)}, """
11 ooooooooooo
8 oooLLLLLLLLLLoo
6 ooLLlllllllllllLoo
5 oLllmmmmmmmmmmlllooo
4 oLlmmdddddddddmmmovwwo
3 oLlmdoooooooooooovwwwwo
2 oLlmoo | 19 oovwwwwwvo
2 oLmo | 18 ovwwoowoovo
1 oLmo | 18 ovweEoeEovo
1 oLdo | 18 oxvweowevxo
0 oLdo | 19 oxvwwwvxoo
0 oLo | 19 ooxowowxo
0 odo | 18 okKooooooo
0 oo | 17 okKjo
0 o | 16 ockjo
15 oCcjo
14 oCcjo
13 okKjo
12 okKjo
11 okKjo
10 okKjo
9 ockKo
8 oCcjo
7 oCcjo
6 okKjo
5 okKjo
4 okKjo
3 ockjo
2 oCcjo
1 odmdo
1 olddo
2 ooo
""")

arma('blood_lance', {'o': ('200308', 1), 'P': ('ffd2c4', 1), 'H': ('ff7a70', 1), 'R': ('e82636', 1.2), 'r': ('ac1026', 1.2),
                     'd': ('6a0818', 1.2), 'i': ('423a4a', 2.2), 'I': ('7e768c', 2.2), 'J': ('b4acc0', 2.2),
                     'G': ('ff4a44', 3.2), 'g': ('a80c1c', 3.2), 'k': ('52283a', 1.4), 'K': ('35151f', 1.4),
                     'c': ('a01428', 1.9), 'f': ('d0202c', 0.7)}, """
28 oooo
26 ooPHRo
24 ooPHHRdo
23 oPHRRrdo
22 oPHRRrrdo
21 oPHRRrrrdo
20 oPHRRdrrdo
19 oPHRRdrrdo
18 oPHRRdrrdo
17 oPHRRdrrdo
13 oo | 17 oHRdrrdo
12 orRo | 17 oRrrdoo
12 orro | 18 oRrdooooo
13 odrooorRrddrrRRoo
13 oodrrrrrddooorrRRo
13 ooddrrddo..ooorrro
15 oiIJGiio.....oddo
15 oiIGGgIio | 26 oo
16 oiIggiio
14 ooKoiiio
13 ocKko.oo
12 okKko
11 okKko
10 ocKko
9 okKko
8 okKko
7 ocKko
6 okKko
4 ooikKko
3 oiJIiio
3 oiIio
4 ooo
""")

arma('shadow_dagger', {'o': ('0c0716', 1), 'P': ('f0dcff', 1), 'V': ('be86f8', 1), 'v': ('8a46d4', 1), 'p': ('582698', 1),
                       'd': ('2c144e', 1), 'h': ('6e677c', 2.2), 'H': ('b4adc0', 2.2), 'i': ('3b3447', 2.2),
                       'G': ('d8a8ff', 3.2), 'g': ('7a2ac8', 3.2), 'k': ('35174e', 1.8), 'w': ('8a50c4', 1.8)}, """
-
-
26 ooooo
25 oPPVo
23 ooPVvpo
22 oPVvvdo
21 oPVvpdo
20 oPVvpdo
20 oPvpvdo
19 oPVvdvo
18 oPVvpdo
17 oPVvpdo
16 oPVvpdoo
15 oPVvpddo
7 oo | 15 oPvpvdo
7 oHoo..ooPVvdoo
8 oHHooPVvpdo
9 oiHhoPvpdo
10 oihhHVpdo
11 oihGGhoo
11 ooGGgihhoo
10 owkoggihHhhoo
9 owkko.ooiihHHo
8 owkko | 17 ooihHo
7 owkko | 20 oiho
6 owkko | 21 oho
5 oiiio | 22 oo
3 ooHhiio
2 oHo.oio
2 oho.ohio
2 oiHhhio
3 ooooo
""")

arma('dark_staff', {'o': ('100a14', 1), 'H': ('a48ec0', 2.4), 'h': ('5e4a72', 2.4), 'i': ('33263f', 2.4),
                    'P': ('ffe0d4', 3.4), 'R': ('ff525a', 3.4), 'r': ('c41a34', 3.4), 'q': ('720a20', 3.4),
                    'k': ('8a5a30', 1.5), 'K': ('5c361c', 1.5), 'j': ('39200f', 1.5), 'c': ('a81c30', 2), 'C': ('6a0c1e', 2),
                    'e': ('ff525a', 0.6)}, """
17 ooooo
15 ooHHHhhoooooo
14 oHHhiiihhHHhhhoo
13 oHhioooooiiihhhHHo
12 oHio.oooooo.oooihhHo
12 oho.oqrrRRro | 25 oihho
12 oo.oqrRRPPRro | 26 ohio
14 oqrRRPPPRRro | 27 oho
14 oqrRRPPRRrro | 27 oio
14 oqrrRRRRrrqo | 27 oo
15 oqrrrrrrqqohHo
15 ooqqrrrqqohhio
14 ohoooqqqoohhio
13 ohhhhooooohhio
13 oiiihhhhhhhiio
14 ooiiiiiiiioo
14 okKjhhooo
13 ockCjo | 20 oho
12 ocCcjo 
11 ocCjo
10 okKjo
9 okKjo
8 okKjo
7 ocCko
6 okKjo
5 okKjo
4 okKjo
3 okKjo
2 okKjo
1 ohHio
1 ohiio
2 ooo
""")

arma('divine_staff', {'o': ('231b34', 1), 'y': ('d8982a', 2.2), 'Y': ('ffe070', 2.2), 'W': ('fff6c8', 2.2),
                      'z': ('8c5618', 2.2), 'B': ('e8fcff', 3.4), 'b': ('72ccfa', 3.4), 'g': ('3698e0', 3.4),
                      'u': ('1c5ea0', 3.4), 'w': ('f6f0e4', 1.6), 'v': ('cfc6d0', 1.6), 'x': ('928aa6', 1.6),
                      'c': ('3490d0', 2), 'C': ('1f5c96', 2), 'e': ('bff0ff', 0.6)}, """
18 oooooo
15 oooWWWYYooo
13 ooWWYyyyyyYYyoo
12 oWYyzoooooozyyyYo
11 oWYzo | 17 oooooo | 24 ozyyo
10 oWyzo | 18 oBBo | 25 ozyyo
10 oYzo | 17 oBBbgo | 26 ozyo
9 oYyo | 17 oBBbbguo | 27 oyzo
9 oYzo | 17 oBbbgguo | 27 oyzo
9 oyzo | 17 obbgguuo | 27 ozzo
9 oyzo | 18 obguuo | 27 ozo
10 oo | 19 oguo | 27 oo
20 oo | 25 oyo
19 oYyo..oyYzo
18 oYyzoooYyzo
17 ooYyyYYYyzo
16 owvoyyyyzzo
15 ocCco.oooo
14 ocCco
13 owvxo
12 owvxo
11 owvxo
10 owvxo
9 ocCco
8 ocCco
7 owvxo
6 owvxo
5 owvxo
3 ooyYzo
2 oyWYyzo
2 oyYyzo
3 oooo
""")

arma('saint_staff', {'o': ('1d1216', 1), 'y': ('c8881e', 2.2), 'Y': ('ffd450', 2.2), 'W': ('fff0b0', 2.2), 'z': ('76461a', 2.2),
                     'f': ('ffe27a', 3), 'F': ('fffdea', 3), 'a': ('f4a628', 3), 'k': ('8a5a30', 1.5), 'K': ('5c361c', 1.5),
                     'j': ('39200f', 1.5), 'w': ('f0e8d8', 1.9), 'v': ('bcae96', 1.9), 'x': ('857660', 1.9),
                     't': ('f0e8d8', 0.7)}, """
17 oooooooo
15 ooWWYYYYyyoo
14 oWWYyyzzzzyyyoo
13 oWYyzoooooooozyyo
13 oYyzo | 19 o | 25 ozyyo
13 oyzo | 19 oyo | 26 ozyo
13 ooo | 18 oyYzo | 27 oyzo
17 oyWYyzo | 27 oyzo
17 oyFFfzo | 27 oyzo
17 oyFffao | 26 oYzo
17 oyffaao | 25 oYyzo
17 ozffazo | 24 oYyzo
18 ozzzzo.oYYyzo
19 ooooooYYyzoo
18 okKoyyyzzoo
17 owvxoooooo
16 owvxo
15 owvxto
14 okKjott
13 okKjo
12 okKjo
11 okKjo
10 okKjo
9 okKjo
8 okKjo
7 okKjo
6 okKjo
5 owvxo
3 ooyYzo
2 oyYWzo
2 oyyzzo
3 oooo
""")
