"""Skins 64x64 de los seis habitantes de los asentamientos. Correr antes de visitor_models.py."""
from PIL import Image
from skin_visitors import Skin, view, c, OUT, SCR


def brunilda():  # herrera: piel tostada, pelo cobrizo, delantal de cuero, antiparras de vidrio verde
    s = Skin({'S': 'c98a66', 's': 'ab6e50', 'H': 'c8562a', 'h': '9a3a1c', 'i': '6a2412', 'E': '4a8a5a', 'W': 'f4ece0', 'M': '8a3c34',
              'L': '7a4e2e', 'l': '5a3820', 'd': '3c2416', 'T': 'f0e6d2', 't': 'cabfa8', 'G': 'e6bd5c', 'g': 'a57c32', 'v': '5ad0a0', 'P': '56606e', 'p': '3c4450'})
    s.head(['hHHHHHHh', 'HHhHHhHH', 'HhHHHHhH', 'HHHhhHHH', 'HhHHHHhH', 'HHhHHhHH', 'hHHHHHHh', 'ihhHHhhi'],
           ['HhHHHHhH', 'HHSSSSHH', 'gGgSSgGg', 'GvGggGvG', 'SWESSEWS', 'SsSssSsS', 'hSSMMSSh', 'hsSSSSsh'],
           ['HHHHHHHh', 'hHHhHHhS', 'gggggggg', 'ihhHgGSS', 'ihHhhsSS', 'iihhisSS', '.iiisssS', '..iissss'],
           ['hHHHHHHh', 'HHhHHhHH', 'gggggggg', 'HhHHHHhH', 'hHhHHhHh', 'ihHhhHhi', 'ihhiihhi', 'iii..iii'], 's')
    s.hat(['........', '..HHHH..', '.HhHHhH.', '.HHhhHH.', '.HhHHhH.', '..HHHH..', '........', '........'],
          ['.HHHHHH.', 'HH....HH'] + ['........'] * 6, ['.HHHHHHH', 'hh......'] + ['........'] * 6, ['.HHHHHH.', 'hHHHHHHh'] + ['........'] * 6)
    s.torso(['TTlSSlTT', 'TTlssITT'.replace('I', 'l'), 'tLLLLLLt', 'TLllllLT', 'sLLddLLs', 'sLLddLLs', 'dLLLLLLd', 'ggGGGGgg', 'PLLlLLLP', 'PLLlLLLP', 'pLlllLLp', 'pllddllp'],
            ['TTTTTTTT', 'TlTTTTlT', 'tTlTTlTt', 'TTTllTTT', 'TTTllTTT', 'tTlTTlTt', 'tlTTTTlt', 'gggggggg', 'PPPPPPPP', 'PPPPPPPP', 'pPPppPPp', 'ppppppPp'],
            ['TTTt', 'TTTt', 'tTTt', 'TTTt', 'tTTt', 'tTTt', 'tttt', 'gggg', 'PPPp', 'PPPp', 'pPPp', 'pppp'], 'T')
    s.jacket(['l......l'] + ['........'] * 6 + ['.gG..Gg.', 'LdL..LdL', 'LdL..LdL'] + ['........'] * 2, ['l......l', '.l....l.'] + ['........'] * 10, ['....'] * 12)
    s.arms(['TTTt', 'TTTt', 'tTTt', 'ttTt', 'SSSs', 'SSSs', 'SsSs', 'dLLd', 'LLLd', 'LlLd', 'dLLd', 'ssss'], 'T', 'l')
    s.sleeves(['....'] * 7 + ['lLLl'] + ['....'] * 4, '.')
    s.legs(['PPPp', 'PPPp', 'pPPp', 'PPPp', 'PPPp', 'pPPp', 'gggg', 'lLLl', 'LLLl', 'lLLl', 'llld', 'dddd'], 'P', 'd')
    s.skirt(['LL..', 'Ll..', 'Ll..', 'll..', 'dd..'] + ['....'] * 7, ['....'] * 12, ['....'] * 12)
    return s


def teodoro():  # mercader: flaco, barba gris azulada, casaca verde agua con forro rosado
    s = Skin({'S': 'e0ac88', 's': 'c48c6c', 'H': 'aeb8c8', 'h': '828ea4', 'i': '5c6880', 'E': '6a3c8c', 'W': 'fbf6ee', 'M': '9a5450',
              'A': '3aa89a', 'a': '277a76', 'n': '1a5258', 'R': 'e8849c', 'r': 'b8566e', 'G': 'ecc766', 'g': 'a9823a', 'L': '6e4a30', 'l': '48301f', 'C': 'efe4c8', 'c': 'ccbc94'})
    s.head(['hhHHHHhh', 'hHHhhHHh', 'HHhSShHH', 'HhSSSShH', 'HHSSSSHH', 'hHhSShHh', 'hHHHHHHh', 'ihhhhhhi'],
           ['hHSSSSHh', 'hSSSSSSh', 'HhhSShhH', 'SgGggGgS', 'SGEGGEGS', 'sgggsggg', 'HHhMMhHH', 'hHHHHHHh'],
           ['HHhHSSSS', 'hHHhhSSS', 'hhHHhhhS', 'iihsSggg', 'iihsssSg', 'iihhssHH', '.iihhHHH', '..iihhHH'],
           ['hHHHHHHh', 'HHhHHhHH', 'hHHHHHHh', 'ihHhhHhi', 'ihhhhhhi', 'iihhhhii', 'siiiiiis', 'ssssssss'], 's')
    s.hat(['........'] * 8, ['........'] * 5 + ['........', '.HH..HH.', 'hHHhhHHh'], ['........'] * 6 + ['......HH', '.....hHH'], ['........'] * 8)
    s.torso(['aRCCCCRa', 'aRRCCRRa', 'AaRGGRaA', 'AaRCCRaA', 'AARGGRAA', 'AARCCRAA', 'aaRGGRaa', 'llLGGLll', 'AAaCCaAA', 'AAaCCaAA', 'aAnCCnAa', 'nanCCnan'],
            ['aAAAAAAa', 'AAAGGAAA', 'AAGAAGAA', 'AAAGGAAA', 'aAAGGAAa', 'AAAAAAAA', 'aAAAAAAa', 'llllllll', 'AAAnnAAA', 'aAAnnAAa', 'aAAnnAAa', 'gGGggGGg'],
            ['aAAa', 'AAAA', 'AAAA', 'aAAa', 'aAAa', 'AAAA', 'aaaa', 'llll', 'AAAA', 'aAAa', 'aAAa', 'gGGg'], 'a')
    s.jacket(['r......r', 'r......r'] + ['........'] * 10, ['........'] * 12, ['....'] * 12)
    s.arms(['aAAa', 'AAAA', 'AAAA', 'aAAa', 'AAAA', 'aAAa', 'rRRr', 'RRRR', 'CCCC', 'sSSs', 'GSSs', 'sssS'], 'A', 's')
    s.sleeves(['....'] * 6 + ['rRRr', 'rRRr', 'gGGg'] + ['....'] * 3, '.')
    s.legs(['lLLl'] * 6 + ['gGGg', 'CCCc', 'CCCc', 'lLLl', 'llll', 'llll'], 'L', 'l')
    s.skirt(['Aa..', 'Aa..', 'Aa..', 'an..', 'an..', 'gG..'] + ['....'] * 6, ['aAAa'] * 4 + ['aAAn', 'gGGg'] + ['....'] * 6, ['aAAa'] * 4 + ['nAAn', 'gGGg'] + ['....'] * 6)
    return s


def oriel():  # capitana: piel oscura, pelo blanco corto, coraza marfil con coral
    s = Skin({'S': '8c5a40', 's': '704430', 'H': 'f2ece4', 'h': 'c8c0bc', 'i': '8e8890', 'E': 'ffd86a', 'W': 'f8f4ee', 'M': '6a3430',
              'P': 'f0e8d8', 'p': 'c8bca8', 'o': '8c8272', 'G': 'e6bd5c', 'g': 'a57c32', 'R': 'e06a58', 'r': 'a83c3c', 'n': '6c2432', 'K': '3a3440', 'k': '26222c'})
    s.head(['hHHHHHHh', 'HHHHhHHH', 'HhHHHHhH', 'HHHhHHHH', 'HHhHHhHH', 'hHHHHHHh', 'HhHHhHHH', 'hhHHHHhh'],
           ['HHHHHHhH', 'HhHHhHHS', 'hSSSSHSS', 'SiiSSiiS', 'SWESSEWS', 'SSSssSSS', 'sRSMMSSs', 'ssSSSSss'],
           ['hHHHHHHH', 'hhHHhHHH', 'ihhHHhSS', 'ihhsSSSS', 'iihsSGSS', '.issssSS', '..sssSSS', '...sssss'],
           ['hHHHHHHh', 'HHhHHhHH', 'hHHHHHHh', 'ihHhhHhi', 'iihhhhii', 'siiiiiis', 'ssssssss', 'ssssssss'], 's')
    s.hat(['........', '..HHH...', '.HHHHH..', '.HhHHHH.', '..HHhHH.', '...HHH..', '........', '........'],
          ['.HHHHHH.', 'h...HHHH', '.......H'] + ['........'] * 5, ['.HHHHHHH', 'h.......'] + ['........'] * 6, ['..HHHH..'] + ['........'] * 7)
    s.torso(['pGPPPPGp', 'PPPGGPPP', 'oPPRRPPo', 'pPGRRGPp', 'pPPGGPPp', 'oPPPPPPo', 'poPPPPop', 'rRRGGRRr', 'KPRRRRPK', 'kPRrrRPk', 'kpRrrRpk', 'knrnnrnk'],
            ['pPPPPPPp', 'PPPPPPPP', 'oPPPPPPo', 'pPPooPPp', 'pPPPPPPp', 'oPPPPPPo', 'ooPPPPoo', 'rrrrrrrr', 'KKKKKKKK', 'kKKKKKKk', 'kKKKKKKk', 'kkkkkkkk'],
            ['pPPp', 'PPPP', 'oPPo', 'pPPp', 'pPPp', 'oPPo', 'oooo', 'rrrr', 'KKKK', 'kKKk', 'kKKk', 'kkkk'], 'p')
    s.jacket(['G......G'] + ['........'] * 11, ['rRRRRRRr'] * 2 + ['rRRGGRRr'] + ['rRRRRRRr'] * 6 + ['nrrrrrrn', 'gGGGGGGg', '........'], ['....'] * 12)
    s.arms(['GPPG', 'PPPP', 'oPPo', 'rRRr', 'KKKk', 'kKKk', 'GGGg', 'pPPp', 'pPPp', 'oPPo', 'kKKk', 'kkkk'], 'P', 'k')
    s.sleeves(['PPPP', 'GPPG', 'oppo'] + ['....'] * 3 + ['gGGg', 'pPPp', 'gGGg'] + ['....'] * 3, 'P')
    s.legs(['KKKk', 'KKKk', 'kKKk', 'KKKk', 'GGGg', 'pPPp', 'pPPp', 'oPPo', 'pPPp', 'pPPp', 'oppo', 'oooo'], 'K', 'o')
    s.skirt(['RR..', 'Rr..', 'Rr..', 'rn..', 'Gg..'] + ['....'] * 7, ['pPPp', 'oPPo', 'gGGg'] + ['....'] * 9, ['....'] * 12)
    return s


def grom():  # herrero: piel gris azulada, colmillos, cresta negra, delantal quemado, brazo marcado por brasas
    s = Skin({'S': '6c7c8c', 's': '526072', 'd': '3a4456', 'K': '1c1620', 'k': '100c14', 'E': 'ff7a2a', 'W': 'f0e8d0', 'w': 'b8ac90',
              'L': '5c3424', 'l': '3e2218', 'n': '24140e', 'F': 'ffb040', 'f': 'd8501c', 'I': '8c8a92', 'i': '56545e', 'P': '3c3440', 'p': '28222e'})
    s.head(['sSSKKSSs', 'SSSKKSSS', 'SSkKKkSS', 'SSSKKSSS', 'SsSKKSsS', 'SSSKKSSS', 'sSSKKSSs', 'dsSKKSsd'],
           ['sSSKKSSs', 'SSSSSSSS', 'sdddsddd', 'SdEsSEdS', 'SSSssSSS', 'sWSddSWs', 'dWkkkkWd', 'ddSSSSdd'],
           ['SSSSSSSS', 'sSSSSSSS', 'dsSSSSSS', 'dsSSsdSS', 'dsSSssSS', '.dssSSSW', '..dssSSS', '...ddsss'],
           ['SSSKKSSS', 'SSSKKSSS', 'sSSKKSSs', 'sSSkkSSs', 'dsSSSSsd', 'dssSSssd', 'ddssssdd', 'dddddddd'], 'd')
    s.torso(['SSlSSlSS', 'sSlssISs'.replace('I', 'l'), 'dLLLLLLd', 'sLnLLnLs', 'sLLIILLs', 'dLLiiLLd', 'dLnLLnLd', 'iiIIIIii', 'PLLlLLLP', 'pLnlLnLp', 'pLlllllp', 'pnnllnnp'],
            ['sSSSSSSs', 'SlSSSSlS', 'sSlSSlSs', 'SSSllSSS', 'sSSllSSs', 'sSlSSlSs', 'slSSSSls', 'iiiiiiii', 'PPPPPPPP', 'PPPPPPPP', 'pPPppPPp', 'pppppppp'],
            ['sSSs', 'SSSS', 'sSSs', 'sSSs', 'dSSd', 'dSSd', 'dssd', 'iiii', 'PPPp', 'PPPp', 'pPPp', 'pppp'], 's')
    s.jacket(['........'] * 7 + ['.iI..Ii.', 'n......n'] + ['........'] * 3, ['........'] * 12, ['....'] * 12)
    s.arms(['SSSs', 'SSSs', 'sSfs', 'SfFs', 'sSfs', 'iIIi', 'SSSs', 'sSSs', 'lLLl', 'LLLl', 'lLLl', 'nnnn'], 'S', 'n')
    s.sleeves(['....'] * 8 + ['lLLl', '....', '....', '....'], '.')
    s.legs(['PPPp', 'PPPp', 'pPPp', 'PPPp', 'pPPp', 'iIIi', 'lLLl', 'LLLl', 'lLLl', 'iIIi', 'llln', 'nnnn'], 'P', 'n')
    s.skirt(['LL..', 'Ln..', 'Ll..', 'ln..', 'nn..'] + ['....'] * 7, ['....'] * 12, ['....'] * 12)
    return s


def nyssa():  # mercadera: piel lila pálido, ojos sin pupila turquesa, pelo azul noche, túnica ciruela con monedas
    s = Skin({'S': 'c4aad6', 's': 'a288bc', 'd': '7c649a', 'H': '1c2450', 'h': '121838', 'i': '0a0e24', 'E': '4cf0d8', 'e': 'c8fff4', 'M': '6a2c6c',
              'P': '6c2458', 'p': '4e1842', 'q': '320c2c', 'T': '24847c', 't': '165450', 'G': 'e0b450', 'g': '9a7428'})
    s.head(['hHHHHHHh', 'HHhHHhHH', 'HhHHHHhH', 'HHHiiHHH', 'HHHiiHHH', 'HhHHHHhH', 'HHhHHhHH', 'hHHHHHHh'],
           ['HHHGGHHH', 'HHHSSHHH', 'HHSSSSHH', 'hSddSddh', 'hSeESEeh', 'hSSSsSSh', 'hsSMMSsh', 'hdsSSsdh'],
           ['HHHHHHHH', 'hHHHHHHh', 'hhHHHHSS', 'ihhHHsSS', 'ihhHsGSS', 'iihhhsGS', 'iihhhssS', 'iihhh.ss'],
           ['HHHHHHHH', 'HhHHHHhH', 'HHhHHhHH', 'hHHhhHHh', 'hHhHHhHh', 'ihHhhHhi', 'ihhHHhhi', 'iihhhhii'], 'd')
    s.hat(['........'] * 8, ['........'] * 3 + ['H......H', 'H......H', 'H......H', 'h......h', 'h......h'], ['........'] * 8,
          ['........'] * 3 + ['.HHHHHH.', 'HHhHHhHH', 'HhHHHHhH', 'hHHhhHHh', 'hhhhhhhh'])
    s.torso(['pPSssSPp', 'PPGSSGPP', 'PPPGGPPP', 'pPPTTPPp', 'pPGTTGPp', 'pPPTTPPp', 'qPPTTPPq', 'gGgGGgGg', 'GpPTTPpG', 'pPPTTPPp', 'pPpTTpPp', 'qppttppq'],
            ['qPPPPPPq', 'pPPPPPPp', 'pPPGGPPp', 'pPGPPGPp', 'pPPGGPPp', 'pPPPPPPp', 'qPPPPPPq', 'gggggggg', 'pPPPPPPp', 'pPPqqPPp', 'pPpqqpPp', 'qppqqppq'],
            ['pPPp'] * 7 + ['gGGg', 'pPPp', 'pPPp', 'pPPp', 'qppq'], 's')
    s.jacket(['G......G', 'tT....Tt', 'tT....Tt'] + ['........'] * 9, ['TTTTTTTT', 'tTTTTTTt', '.tTTTTt.', '..tGGt..'] + ['........'] * 8, ['TTTT', 'tttt'] + ['....'] * 10)
    s.arms(['pPPp', 'pPPp', 'qPPq', 'pPPp', 'pPPp', 'gGGg', 'sSSs', 'sSSs', 'GgGg', 'sSSs', 'dSSd', 'dEEd'], 'P', 'd')
    s.sleeves(['....'] * 4 + ['pPPp', 'pPPp', 'pPPp', 'pPPp', 'TTTt', 'GGGg'] + ['....'] * 2, '.')
    s.legs(['pPPp'] * 9 + ['qppq', 'gGGg', 'qqqq'], 'q', 'g')
    s.skirt(['Pp..', 'Pp..', 'Pp..', 'Pp..', 'Pq..', 'pq..', 'pq..', 'pq..', 'pq..', 'TT..', 'GG..', '....'],
            ['pPPp'] * 9 + ['tTTt', 'gGGg', '....'], ['pPPp'] * 9 + ['tTTt', 'gGGg', '....'])
    return s


def vorak():  # capitán: máscara de hueso, piel verde oliva oscura, cuero negro con verde y bronce
    s = Skin({'S': '5c6c44', 's': '465434', 'd': '303a24', 'K': '1a1a1c', 'k': '0e0e10', 'N': 'eae2c8', 'n': 'bcb092', 'm': '807458',
              'E': 'ff3c3c', 'V': '3c8a4c', 'v': '265c34', 'B': 'b0783c', 'b': '7a4e24', 'L': '3a2c28', 'l': '261c1a'})
    s.head(['kKKKKKKk', 'KKkKKkKK', 'KKKKKKKK', 'KkKKKKkK', 'KKKkkKKK', 'KKKKKKKK', 'kKKKKKKk', 'kkKKKKkk'],
           ['kKKNNKKk', 'NNNNNNNN', 'NnNNNNnN', 'NkkNNkkN', 'nkEnnEkn', 'NNnkknNN', 'mNkNkNkm', 'dmnmnmmd'],
           ['KKKKKKKK', 'KKKKKKNN', 'kKKKKKnN', 'kKKsSSnn', 'kKsdSSsn', 'kkssSSnm', '.kdsssSm', '..dddssd'],
           ['kKKKKKKk', 'KKkKKkKK', 'KKKKKKKK', 'kKKKKKKk', 'kkKKKKkk', 'BBBBBBBB', 'ddssssdd', 'dddddddd'], 'd')
    s.torso(['lLVssVLl', 'LLBVVBLL', 'LvVVVVvL', 'lVBvvBVl', 'lVVBBVVl', 'lvVVVVvl', 'lLvVVvLl', 'bBBNNBBb', 'LLvVVvLL', 'LlvVVvlL', 'lkvvvvkl', 'kkkvvkkk'],
            ['lLLLLLLl', 'LBLLLLBL', 'LLBLLBLL', 'LLLBBLLL', 'LLLBBLLL', 'LLBLLBLL', 'lBLLLLBl', 'bbbbbbbb', 'LLLLLLLL', 'lLLkkLLl', 'lLlkklLl', 'kllkkllk'],
            ['lLLl'] * 7 + ['bbbb', 'LLLl', 'LlLl', 'lLLl', 'kllk'], 'l')
    s.jacket(['B......B'] + ['........'] * 6 + ['...NN...', '...nn...'] + ['........'] * 3, ['vVVVVVVv'] * 3 + ['vVVBBVVv'] + ['vVVVVVVv'] * 6 + ['v.vv.vv.', '........'], ['....'] * 12)
    s.arms(['lLLl', 'lLLl', 'BBBb', 'sSSs', 'sSSs', 'dSSd', 'bBBb', 'lLLl', 'bBBb', 'lLLl', 'sSSs', 'dddd'], 'L', 'd')
    s.sleeves(['BBBb', 'lLLl'] + ['....'] * 4 + ['bBBb', 'lLLl', 'bBBb'] + ['....'] * 3, 'B')
    s.legs(['KKKk'] * 4 + ['bBBb', 'lLLl', 'lLLl', 'BBBb', 'lLLl', 'lLLl', 'llll', 'kkkk'], 'K', 'k')
    s.skirt(['Vv..', 'Vv..', 'vv..', 'vk..', 'Bb..'] + ['....'] * 7, ['lLLl', 'lLLl', 'bBBb'] + ['....'] * 9, ['lLLl', 'lLLl', 'bBBb'] + ['....'] * 9)
    return s


PEOPLE = {'light_smith': brunilda, 'light_merchant': teodoro, 'light_captain': oriel,
          'dark_smith': grom, 'dark_merchant': nyssa, 'dark_captain': vorak}

if __name__ == '__main__':
    for name, fn in PEOPLE.items():
        fn().im.save(OUT + name + '.png')
    print('ok')
