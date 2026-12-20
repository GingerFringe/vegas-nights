#!/usr/bin/env python3
"""Generates the CasinoCraft 2 assets: item, block, effect, equipment, GUI and NPC textures
(original pixel art), plus item models, item definitions, blockstates, block models and
loot tables for the new content.

Run from the repository root: python3 tools/gen_assets2.py
"""
import json
import os
import random
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
import gen_textures as g  # noqa: E402

RES = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'casinocraft')
DATA = os.path.join(RES, 'data', 'casinocraft')
R = random.Random(2024)
hexc, shade, out = g.hexc, g.shade, g.out


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


# ---------------------------------------------------------------- pixel helpers

def canvas(size=16):
    return Image.new('RGBA', (size, size), (0, 0, 0, 0))


def art(rows, pal):
    """Builds an image from text rows; each character maps through pal ('.' = clear)."""
    h, w = len(rows), max(len(r) for r in rows)
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal and pal[ch] is not None:
                c = pal[ch]
                px[x, y] = hexc(c) if isinstance(c, str) else c
    return img


def outline(img, color='1a1410'):
    """Adds a dark one-pixel outline around opaque pixels."""
    w, h = img.size
    src = img.load()
    res = img.copy()
    px = res.load()
    oc = hexc(color)
    for y in range(h):
        for x in range(w):
            if src[x, y][3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and src[nx, ny][3] > 0 and src[nx, ny][:3] != oc[:3]:
                    px[x, y] = oc
                    break
    return res


def ramp(c, n):
    """Light-to-dark shades of a color."""
    base = hexc(c)
    return [shade(base, 1.35 - 0.7 * i / max(1, n - 1)) for i in range(n)]


# ---------------------------------------------------------------- drinks

def bottle(body, label=None, cap='c8a040', neck=4, wide=4, clear=False, foil=None):
    img = canvas()
    px = img.load()
    b = hexc(body)
    a = 150 if clear else 255
    top = 1
    cx = 8
    # cap
    for x in range(cx - 1, cx + 1):
        px[x, top] = hexc(cap)
    for y in range(top + 1, top + 1 + neck):
        for x in range(cx - 1, cx + 1):
            px[x, y] = shade(b, 1.1 if x == cx - 1 else 0.9)[:3] + (a,)
    if foil:
        for y in range(top, top + neck - 1):
            for x in range(cx - 1, cx + 1):
                px[x, y] = shade(hexc(foil), 1.1 if x == cx - 1 else 0.85)
    sy = top + 1 + neck
    half = wide // 2 + 1
    for y in range(sy, 15):
        hw = half if y > sy else half - 1
        for x in range(cx - hw, cx + hw):
            edge = x == cx - hw or x == cx + hw - 1
            light = x == cx - hw + 1
            c = shade(b, 0.7 if edge else (1.35 if light else 1.0))
            px[x, y] = c[:3] + (a if not edge else 230,)
    if clear:
        # the liquid line
        for x in range(cx - half + 1, cx + half - 1):
            for y in range(sy + 3, 15):
                if px[x, y][3]:
                    px[x, y] = shade(b, 0.95)[:3] + (200,)
    if label:
        for y in range(sy + 3, sy + 7):
            for x in range(cx - half + 1, cx + half - 1):
                px[x, y] = shade(hexc(label), 1.15 if y == sy + 3 else 1.0)
    return outline(img)


def can(body, stripe):
    img = canvas()
    px = img.load()
    b, s = hexc(body), hexc(stripe)
    for y in range(3, 15):
        for x in range(5, 11):
            c = s if 7 <= y <= 9 else b
            px[x, y] = shade(c, 1.3 if x == 6 else (0.75 if x == 10 else 1.0))
    for x in range(5, 11):
        px[x, 2] = hexc('c0c0c8')
        px[x, 14] = hexc('909098')
    px[7, 8] = hexc('ffffff')
    px[8, 8] = hexc('ffffff')
    return outline(img)


def stem_glass(liquid, shape='v', garnish=None):
    img = canvas()
    px = img.load()
    glass = (230, 240, 250, 140)
    liq = hexc(liquid)
    if shape == 'v':  # martini
        for i, y in enumerate(range(3, 9)):
            x1, x2 = 2 + i, 14 - i
            for x in range(x1, x2):
                edge = x in (x1, x2 - 1) or y == 3
                px[x, y] = glass if edge else (shade(liq, 1.1) if y > 3 else glass)
    else:  # margarita / coupe
        for y in range(3, 8):
            w = 6 if y < 6 else (4 if y == 6 else 2)
            for x in range(8 - w, 8 + w):
                edge = x in (8 - w, 8 + w - 1) or y == 7
                px[x, y] = glass if edge else shade(liq, 1.05 if y > 3 else 1.3)
        for x in range(2, 14):
            if px[x, 3][3]:
                px[x, 3] = hexc('f4f4f4')  # salt rim
    for y in range(9, 14):
        px[7, y] = glass
        px[8, y] = glass
    for x in range(5, 11):
        px[x, 14] = glass
    if garnish == 'olive':
        px[10, 4] = hexc('6a8a2a')
        px[11, 3] = hexc('6a8a2a')
        px[10, 3] = hexc('c03020')
        for i in range(3):
            px[12 + i if 12 + i < 16 else 15, 2 - i if 2 - i >= 0 else 0] = hexc('8a6a3a')
    if garnish == 'lime':
        for (x, y) in ((12, 2), (13, 2), (13, 3), (12, 3), (11, 3)):
            px[x, y] = hexc('7ad040')
        px[12, 3] = hexc('d8f0a0')
    if garnish == 'cherry':
        px[11, 2] = hexc('d01020')
        px[12, 1] = hexc('3a6a1a')
    return img


def tumbler(liquid):
    img = canvas()
    px = img.load()
    glass = (230, 240, 250, 150)
    for y in range(6, 15):
        for x in range(4, 12):
            edge = x in (4, 11) or y == 14
            px[x, y] = glass if edge else (shade(hexc(liquid), 1.0) if y >= 9 else (220, 235, 245, 70))
    for (x, y) in ((6, 9), (7, 10), (9, 9)):
        px[x, y] = (230, 245, 255, 220)  # ice
    return img


# ---------------------------------------------------------------- food

def food_items():
    items = {}
    items['hot_dog'] = outline(art([
        '................',
        '................',
        '................',
        '................',
        '................',
        '..........mmm...',
        '........mmrrrm..',
        '......mmrryrrm..',
        '....mmrryrrmmb..',
        '..mmrryrrmmbbb..',
        '.mbrryrrmmbbbb..',
        '.bbrrrmmbbbbb...',
        '.bbbmmbbbbbb....',
        '..bbbbbbbb......',
        '................',
        '................',
    ], {'m': 'c97a3a', 'r': 'b04028', 'y': 'f0d030', 'b': 'e0b060'}))
    items['pizza_slice'] = outline(art([
        '................',
        '..cccccccccccc..',
        '..cCCCCCCCCCCc..',
        '...yyyyyyyyyy...',
        '...yryyyyyryy...',
        '....yyyrryyy....',
        '....yyyrryy.....',
        '.....yyyyyy.....',
        '.....yryyy......',
        '......yyyy......',
        '......yyy.......',
        '.......yy.......',
        '.......y........',
        '................',
        '................',
        '................',
    ], {'c': 'b07030', 'C': 'd8a050', 'y': 'f0c840', 'r': 'c02818'}))
    items['burger'] = outline(art([
        '................',
        '................',
        '................',
        '....bbbbbbbb....',
        '...bBBsBBsBBb...',
        '..bBsBBBBBsBBb..',
        '..bbbbbbbbbbbb..',
        '..llllllllllll..',
        '..yyyyyyyyyyyy..',
        '..mmmmmmmmmmmm..',
        '..mMmmMmmmMmmm..',
        '..rrrrrrrrrrrr..',
        '...bbbbbbbbbb...',
        '................',
        '................',
        '................',
    ], {'b': 'c8883a', 'B': 'e0a850', 's': 'f8f0d0', 'l': '5ab030', 'y': 'f0c030', 'm': '6a3418', 'M': '8a4a28', 'r': 'd03020'}))
    items['shrimp_cocktail'] = art([
        '................',
        '...s.....s......',
        '..sS....sSs.....',
        '..sSs..sS.......',
        '.gggggggggggg...',
        '.gRRRRRRRRRRg...',
        '..gRRRRRRRRg....',
        '...gRRRRRRg.....',
        '....gggggg......',
        '.......gg.......',
        '.......gg.......',
        '.......gg.......',
        '.....gggggg.....',
        '................',
        '................',
        '................',
    ], {'s': 'f08060', 'S': 'ffb090', 'g': (220, 235, 245, 160), 'R': 'c02828'})
    items['taco'] = outline(art([
        '................',
        '................',
        '................',
        '.....tttttt.....',
        '...ttllrrlltt...',
        '..tlrrllcrrllt..',
        '.tlmmrcmmlmmrlt.',
        '.tmmmmmmmmmmmmt.',
        '.tTmmmmmmmmmmTt.',
        '..tTTmmmmmmTTt..',
        '...ttTTTTTTtt...',
        '.....tttttt.....',
        '................',
        '................',
        '................',
        '................',
    ], {'t': 'd8a040', 'T': 'f0c060', 'l': '5ab030', 'r': 'd03020', 'c': 'f0e080', 'm': '7a3a18'}))
    items['sushi'] = outline(art([
        '................',
        '................',
        '................',
        '................',
        '...nnnnn........',
        '..nwwwwwn.......',
        '..nwoOowwn......',
        '..nwOooOwn......',
        '..nwwoowwn..ss..',
        '...nwwwwwn.sSSs.',
        '....nnnnn.sSSSSs',
        '..........wwwwww',
        '...........wwww.',
        '................',
        '................',
        '................',
    ], {'n': '1a2a1a', 'w': 'f4f4ec', 'o': 'f08040', 'O': 'ffa860', 's': 'f07050', 'S': 'ff9878'}))
    items['donut'] = outline(art([
        '................',
        '................',
        '................',
        '.....dddddd.....',
        '...ddppppppdd...',
        '..dppyppbppppd..',
        '..dpppp..pgppd..',
        '.dpbpp....pppd..',
        '.dppp......ppd..',
        '.dppgp....pypd..',
        '..dpppp..ppppd..',
        '..dDppppbppDd...',
        '...ddDDDDDdd....',
        '.....dddddd.....',
        '................',
        '................',
    ], {'d': 'c08040', 'D': 'a06028', 'p': 'f080b0', 'y': 'f0e040', 'b': '40a0f0', 'g': '60e060'}))
    items['coffee'] = outline(art([
        '................',
        '......s..s......',
        '.....s..s.......',
        '......s..s......',
        '....wwwwwwww....',
        '....wccccccw....',
        '....wwwwwwww....',
        '....bbbbbbbb....',
        '....bBBBBBBb....',
        '....bBwwwwBb....',
        '....bBwwwwBb....',
        '....bBBBBBBb....',
        '....bbbbbbbb....',
        '.....bbbbbb.....',
        '................',
        '................',
    ], {'w': 'f4f0e8', 'c': '5a3418', 's': (230, 230, 230, 140), 'b': 'c08850', 'B': 'a87040'}))
    return items


# ---------------------------------------------------------------- weed and smoking

def bud(main, hair, dark):
    img = canvas()
    px = img.load()
    m = hexc(main)
    pts = [(8, 3), (6, 5), (10, 5), (5, 8), (8, 7), (11, 8), (7, 10), (10, 10), (8, 12)]
    for cx, cy in pts:
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if dx * dx + dy * dy <= 4:
                    x, y = cx + dx, cy + dy
                    if 0 <= x < 16 and 0 <= y < 16:
                        px[x, y] = shade(m, 1.15 - 0.08 * dy + R.uniform(-0.08, 0.08))
    for _ in range(14):
        x, y = R.randint(4, 12), R.randint(2, 13)
        if px[x, y][3]:
            px[x, y] = hexc(hair)
    for _ in range(10):
        x, y = R.randint(4, 12), R.randint(2, 13)
        if px[x, y][3]:
            px[x, y] = hexc(dark)
    for _ in range(8):
        x, y = R.randint(4, 12), R.randint(2, 13)
        if px[x, y][3]:
            px[x, y] = (240, 250, 240, 255)  # trichomes
    px[8, 14] = hexc('5a7a2a')
    px[8, 15] = hexc('5a7a2a')
    return outline(img, '1a2a10')


def smoke_items():
    items = {}
    items['weed'] = bud('6a9a42', 'd88030', '4a6a7a')
    items['cannabis_seeds'] = art([
        '................',
        '................',
        '................',
        '.....bb.........',
        '....bBBb...bb...',
        '....bBbb..bBBb..',
        '.....bb...bBbb..',
        '...........bb...',
        '.......bb.......',
        '......bBBb......',
        '......bBbb..bb..',
        '.......bb..bBBb.',
        '...bb......bBbb.',
        '..bBBb......bb..',
        '..bBbb..........',
        '...bb...........',
    ], {'b': '6a5030', 'B': 'a08858'})
    items['rolling_papers'] = outline(art([
        '................',
        '................',
        '................',
        '...gggggggggg...',
        '...gwwwwwwwwg...',
        '...gwwwwwwwwg...',
        '...ggggggggggg..',
        '...gGGGGGGGGGg..',
        '...gGgGGGGgGGg..',
        '...gGGgGGgGGGg..',
        '...gGGGggGGGGg..',
        '...gGGGGGGGGGg..',
        '...gGGGGGGGGGg..',
        '...ggggggggggg..',
        '................',
        '................',
    ], {'g': '2a7a3a', 'G': '3a9a4a', 'w': 'f4f0e8'}))
    items['joint'] = outline(art([
        '................',
        '................',
        '................',
        '...........ss...',
        '..........s.....',
        '.........Ow.....',
        '........wWw.....',
        '.......wWw......',
        '......wWw.......',
        '.....wWw........',
        '....wWw.........',
        '...wWw..........',
        '...tt...........',
        '................',
        '................',
        '................',
    ], {'w': 'e8e4da', 'W': 'fcfaf4', 'O': 'f06020', 's': (200, 200, 200, 150), 't': 'c8b890'}))
    items['blunt'] = outline(art([
        '................',
        '................',
        '............ss..',
        '...........s....',
        '..........Ob....',
        '.........bBb....',
        '........bBb.....',
        '.......bBb......',
        '......bBb.......',
        '.....bBb........',
        '....bBb.........',
        '...bBb..........',
        '...bb...........',
        '................',
        '................',
        '................',
    ], {'b': '6a4020', 'B': '8a5a30', 'O': 'f06020', 's': (200, 200, 200, 150)}))
    items['bong'] = art([
        '................',
        '......gGg.......',
        '......g.g.......',
        '......g.g.......',
        '......g.g.......',
        '......g.g.......',
        '......g.g.......',
        '......g.g..m....',
        '......g.g.m.....',
        '.....g...gm.....',
        '....g.....g.....',
        '....gwwwwwg.....',
        '....gwwwwwg.....',
        '....gwwwwwg.....',
        '.....ggggg......',
        '................',
    ], {'g': (120, 200, 220, 220), 'G': (170, 230, 240, 230), 'w': (90, 150, 200, 160), 'm': 'b0b0b8'})
    items['thc_vape_pen'] = outline(art([
        '................',
        '................',
        '................',
        '............gg..',
        '...........gGg..',
        '..........kgg...',
        '.........kKk....',
        '........kKk.....',
        '.......kKk......',
        '......kKk.......',
        '.....kKk........',
        '....kKk.........',
        '...lKk..........',
        '...ll...........',
        '................',
        '................',
    ], {'k': '202024', 'K': '404048', 'g': 'c0a040', 'G': 'f0d070', 'l': '40e070'}))
    items['weed_gummies'] = outline(art([
        '................',
        '................',
        '...g.g..........',
        '...ggg....r.r...',
        '..gGggg...rrr...',
        '..ggggg..rRrrr..',
        '...ggg...rrrrr..',
        '..gg.gg...rrr...',
        '.........rr.rr..',
        '.....y.y........',
        '.....yyy........',
        '....yYyyy.......',
        '....yyyyy.......',
        '.....yyy........',
        '....yy.yy.......',
        '................',
    ], {'g': '50c040', 'G': 'a0f090', 'r': 'e03050', 'R': 'ff90a0', 'y': 'f0b020', 'Y': 'ffe080'}))
    items['weed_brownie'] = outline(art([
        '................',
        '................',
        '................',
        '................',
        '....llllllll....',
        '...lgLlLLlgLl...',
        '...bbbbbbbbbb...',
        '...bBbbbbBbbb...',
        '...bbbbBbbbbb...',
        '...bbBbbbbbBb...',
        '...bbbbbbbbbb...',
        '................',
        '................',
        '................',
        '................',
        '................',
    ], {'l': '7a4a28', 'L': '8a5a30', 'g': '60b040', 'b': '4a2a14', 'B': '6a4020'}))

    def vape(c1, c2):
        return outline(art([
            '................',
            '.......kk.......',
            '......kKKk......',
            '......cCCc......',
            '......cCcc......',
            '......cCcc......',
            '......cCcc......',
            '......cCcc......',
            '......cddc......',
            '......cddc......',
            '......cCcc......',
            '......cCcc......',
            '......cCcc......',
            '......cccc......',
            '................',
            '................',
        ], {'k': '202020', 'K': '404040', 'c': c1, 'C': c2, 'd': 'f0f0f0'}))
    items['vape'] = vape('3050e0', '80a8ff')
    items['cigar'] = outline(art([
        '................',
        '................',
        '................',
        '............ss..',
        '...........s....',
        '..........Ob....',
        '.........bBb....',
        '........bBb.....',
        '.......rBb......',
        '......rrb.......',
        '.....bBb........',
        '....bBb.........',
        '...bBb..........',
        '...bb...........',
        '................',
        '................',
    ], {'b': '5a3418', 'B': '7a4a24', 'O': 'f06020', 's': (200, 200, 200, 150), 'r': 'c02828'}))
    items['lighter'] = outline(art([
        '................',
        '................',
        '.......f........',
        '......fFf.......',
        '......fFf.......',
        '.......m........',
        '.....mmmmm......',
        '.....rRRRr......',
        '.....rRrrr......',
        '.....rRrrr......',
        '.....rRrrr......',
        '.....rRrrr......',
        '.....rRrrr......',
        '.....rrrrr......',
        '................',
        '................',
    ], {'f': 'f08020', 'F': 'fff060', 'm': 'a0a0a8', 'r': 'c01818', 'R': 'f05050'}))
    return items


# ---------------------------------------------------------------- weapons

GUN = {'k': '18181c', 'G': '4a4a52', 'g': '33333a', 'D': '5a3a20', 'd': '3e2814', 'h': '7a7a84', 'o': 'a07a3a', 's': '6a6a74'}


def weapons():
    items = {}
    items['pistol'] = art([
        '................',
        '................',
        '................',
        '................',
        '...kkkkkkkkkkk..',
        '...kGGGGGGGGGhk.',
        '...kgggggggggk..',
        '...kgDDkkkkkk...',
        '...kDDk.k.......',
        '..kDDdkkk.......',
        '..kDDdk.........',
        '..kDDdk.........',
        '..kkkkk.........',
        '................',
        '................',
        '................',
    ], GUN)
    items['revolver'] = art([
        '................',
        '................',
        '................',
        '................',
        '....kkkk........',
        '...kGGGGkkkkkkkk',
        '...kgsssGGGGGGhk',
        '...kgsssgkkkkkk.',
        '...kgDDkkk......',
        '..kDDdk.k.......',
        '..kDDdkk........',
        '..kDDdk.........',
        '..kkkkk.........',
        '................',
        '................',
        '................',
    ], GUN)
    items['smg'] = art([
        '................',
        '................',
        '................',
        '...kkk..........',
        '..kGGGkkkkkkkkk.',
        '..kgGGGGGGGGGGhk',
        '..kggggggggggkk.',
        '..kkkgDkkgk.....',
        '....kDDk.kgk....',
        '...kDDdk.kgk....',
        '...kDDk..kgk....',
        '...kkkk..kgk....',
        '.........kkk....',
        '................',
        '................',
        '................',
    ], GUN)
    items['assault_rifle'] = art([
        '................',
        '................',
        '................',
        '.......kk.......',
        'kkkk..kGGk......',
        'kDDkkkkGGkkkkkk.',
        'kDDGGGGGGGGGGGhk',
        'kDDggggggggggkk.',
        'kkkkkgDkgkk.....',
        '.....kDkkgk.....',
        '....kDDk.kgk....',
        '....kDdk.kgk....',
        '....kkkk..kk....',
        '................',
        '................',
        '................',
    ], GUN)
    items['shotgun'] = art([
        '................',
        '................',
        '................',
        '................',
        '................',
        'kkk.............',
        'kDDkkkkkkkkkkkkk',
        'kDDDGGGGGGGGGGhk',
        'kDDdgggooooggkkk',
        'kDDkkkkooookk...',
        'kkk.kDk.........',
        '....kkk.........',
        '................',
        '................',
        '................',
        '................',
    ], GUN)
    items['sniper_rifle'] = art([
        '................',
        '................',
        '.....kkkkkk.....',
        '.....kGssGk.....',
        '.....kkkkkk.....',
        'kkk....kk.......',
        'kDDkkkkkkkkkkkkk',
        'kDDDGGGGGGGGGGGh',
        'kDDdggggggggkkkk',
        'kkkkkDkkk.......',
        '....kDDk........',
        '....kkkk........',
        '................',
        '................',
        '................',
        '................',
    ], GUN)
    items['combat_knife'] = outline(art([
        '................',
        '................',
        '.............s..',
        '............sh..',
        '...........shs..',
        '..........shs...',
        '.........shs....',
        '........shs.....',
        '.......shs......',
        '......kss.......',
        '.....kkk........',
        '....kDk.........',
        '...kDk..........',
        '..kDk...........',
        '..kk............',
        '................',
    ], {'s': 'a8a8b4', 'h': 'e8e8f0', 'k': '202020', 'D': '3a3a3a'}))
    items['brass_knuckles'] = outline(art([
        '................',
        '................',
        '................',
        '................',
        '..bbb.bbb.bbb...',
        '.b...b...b...b..',
        '.b...b...b...b..',
        '..bbBbbbBbbbBb..',
        '...bBBBBBBBBb...',
        '....bbBBBBbb....',
        '......bBBb......',
        '.......bb.......',
        '................',
        '................',
        '................',
        '................',
    ], {'b': 'b08a30', 'B': 'e0c060'}))
    items['baseball_bat'] = outline(art([
        '................',
        '.............ww.',
        '............wWww',
        '...........wWww.',
        '..........wWww..',
        '.........wWww...',
        '........wWw.....',
        '.......wWw......',
        '......wWw.......',
        '.....wWw........',
        '....wWw.........',
        '...gg...........',
        '..gg............',
        '.kg.............',
        '.k..............',
        '................',
    ], {'w': 'c8985a', 'W': 'e8c080', 'g': '202020', 'k': '101010'}))
    items['pistol_ammo'] = outline(art([
        '................',
        '................',
        '................',
        '....o..o..o.....',
        '...oOooOooOo....',
        '...bBbbBbbBb....',
        '...bBbbBbbBb....',
        '..cccccccccccc..',
        '..cCCCCCCCCCCc..',
        '..cCkkCCCCCCCc..',
        '..cCkkCCCCCCCc..',
        '..cCCCCCCCCCCc..',
        '..cccccccccccc..',
        '................',
        '................',
        '................',
    ], {'o': 'b06030', 'O': 'd08a50', 'b': 'c09030', 'B': 'f0d070', 'c': '4a5a3a', 'C': '6a7a4a', 'k': 'e0d060'}))
    items['rifle_ammo'] = outline(art([
        '................',
        '...o..o..o..o...',
        '..oOooOooOooOo..',
        '..bBbbBbbBbbBb..',
        '..bBbbBbbBbbBb..',
        '..bBbbBbbBbbBb..',
        '..bBbbBbbBbbBb..',
        '..bBbbBbbBbbBb..',
        '..bBbbBbbBbbBb..',
        '..cccccccccccc..',
        '..cCCCCCCCCCCc..',
        '..cCkkkkCCCCCc..',
        '..cCCCCCCCCCCc..',
        '..cccccccccccc..',
        '................',
        '................',
    ], {'o': 'b06030', 'O': 'd08a50', 'b': 'c09030', 'B': 'f0d070', 'c': '3a3a30', 'C': '5a5a48', 'k': 'e0d060'}))
    items['shotgun_shells'] = outline(art([
        '................',
        '................',
        '................',
        '...rrr.rrr......',
        '...rRr.rRr.rrr..',
        '...rRr.rRr.rRr..',
        '...rRr.rRr.rRr..',
        '...rRr.rRr.rRr..',
        '...rRr.rRr.rRr..',
        '...bbb.bbb.rRr..',
        '...bBb.bBb.rRr..',
        '...........bbb..',
        '...........bBb..',
        '................',
        '................',
        '................',
    ], {'r': 'b01818', 'R': 'e04040', 'b': 'b08a30', 'B': 'e8c060'}))
    items['kevlar_vest'] = outline(art([
        '................',
        '................',
        '...kkk....kkk...',
        '..kVVk....kVVk..',
        '..kVVVkkkkVVVk..',
        '..kVVVVVVVVVVk..',
        '..kVvVVVVVVvVk..',
        '..kVVVVVVVVVVk..',
        '..ksssssssssssk.',
        '..kVVVVVVVVVVk..',
        '..kVVVwwwwVVVk..',
        '..kVVVVVVVVVVk..',
        '..ksssssssssssk.',
        '..kVVVVVVVVVVk..',
        '..kkkkkkkkkkkk..',
        '................',
    ], {'k': '141414', 'V': '3a4030', 'v': '4a5040', 's': '202418', 'w': 'e0e0e0'}))
    return items


# ---------------------------------------------------------------- casino extras

CHIP_COLORS = {5: ('c81e28', 'f4f4f4'), 10: ('2048c0', 'f4f4f4'), 25: ('1e8a3a', 'f4f4f4'), 50: ('e07818', 'f4f4f4'), 100: ('1a1a1a', 'e8b730')}


def chip(value):
    main, edge = CHIP_COLORS[value]
    img = canvas()
    px = img.load()
    m, e = hexc(main), hexc(edge)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = (dx * dx + dy * dy) ** 0.5
            if d > 7:
                continue
            ang = (int((__import__('math').atan2(dy, dx) + 3.1416) / 6.2832 * 8)) % 2
            if d > 5.2:
                px[x, y] = e if ang == 0 else shade(m, 1.1)
            elif d > 4.4:
                px[x, y] = shade(m, 0.8)
            else:
                px[x, y] = shade(m, 1.05 - 0.05 * dy / 4)
    px[7, 7] = e
    px[8, 8] = e
    px[7, 8] = e
    px[8, 7] = e
    return outline(img, '101010')


def extras():
    items = {}
    for v in CHIP_COLORS:
        items[f'chip_{v}'] = chip(v)
    items['casino_handbook'] = outline(art([
        '................',
        '..rrrrrrrrrrr...',
        '..rRRRRRRRRRrw..',
        '..rRRRggggRRrw..',
        '..rRRgRRRRRRrw..',
        '..rRRRgggRRRrw..',
        '..rRRRRRRgRRrw..',
        '..rRRggggRRRrw..',
        '..rRRRRgRRRRrw..',
        '..rRRRRRRRRRrw..',
        '..rRRRRRRRRRrw..',
        '..rgggggggggrw..',
        '..rRRRRRRRRRrw..',
        '..rrrrrrrrrrrw..',
        '...wwwwwwwwwww..',
        '................',
    ], {'r': '5a1018', 'R': '8a1c28', 'g': 'e8b730', 'w': 'f0e8d0'}))
    items['lucky_dice'] = outline(art([
        '................',
        '................',
        '................',
        '..wwwww.........',
        '..wrwww.........',
        '..wwwww..wwwww..',
        '..wwwrw..wrwrw..',
        '..wwwww..wwwww..',
        '.........wrwrw..',
        '.........wwwww..',
        '................',
        '................',
        '................',
        '................',
        '................',
        '................',
    ], {'w': 'f4f1e8', 'r': 'c8282c'}))
    items['wedding_ring'] = art([
        '................',
        '................',
        '.......dd.......',
        '......dDDd......',
        '.......dd.......',
        '.....gggggg.....',
        '....gG....gg....',
        '...gG......gg...',
        '...gG......gg...',
        '...gG......gg...',
        '....gG....gg....',
        '.....gggggg.....',
        '................',
        '................',
        '................',
        '................',
    ], {'d': 'a8e8ff', 'D': 'ffffff', 'g': 'c89a20', 'G': 'f8e070'})
    return items


# ---------------------------------------------------------------- blocks

NEON_RGB = {'pink': 'ff4fc8', 'red': 'ff3a3a', 'orange': 'ff9a2a', 'yellow': 'ffe83a', 'green': '4aff5a',
            'cyan': '3affef', 'blue': '4a7aff', 'purple': 'b04aff', 'white': 'f4f4ff'}


def neon_block(color):
    """Two-frame animated neon: a bright glowing face with a white-hot tube through the middle."""
    c = hexc(NEON_RGB[color])
    white = (255, 255, 255, 255)
    sheet = Image.new('RGBA', (16, 32))
    for f in range(2):
        img = Image.new('RGBA', (16, 16))
        px = img.load()
        for y in range(16):
            for x in range(16):
                d = min(x, y, 15 - x, 15 - y)
                v = 0.78 if d == 0 else 1.0 + 0.04 * ((x * 5 + y * 3) % 3 - 1)
                col = shade(c, v * (1.0 if f == 0 else 0.93))
                if 6 <= y <= 9 and d > 0:
                    k = 0.55 if y in (7, 8) else 0.25
                    col = tuple(int(col[i] * (1 - k) + white[i] * k) for i in range(3)) + (255,)
                px[x, y] = col
        sheet.paste(img, (0, 16 * f))
    return sheet


def dance_floor():
    cols = ['ff3ab0', '3ad8ff', 'ffe83a', '7aff4a', 'b04aff', 'ff8a2a']
    sheet = Image.new('RGBA', (16, 16 * 4))
    for f in range(4):
        img = Image.new('RGBA', (16, 16))
        px = img.load()
        for ty in range(2):
            for tx in range(2):
                c = hexc(cols[(tx + ty * 2 + f) % len(cols)])
                for y in range(8):
                    for x in range(8):
                        edge = x == 0 or y == 0
                        v = 0.35 if edge else (1.15 - 0.03 * (x + y))
                        px[tx * 8 + x, ty * 8 + y] = shade(c, v)
        sheet.paste(img, (0, 16 * f))
    return sheet


def gilded():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    base = hexc('c8a040')
    for y in range(16):
        for x in range(16):
            v = 1.0 + R.uniform(-0.05, 0.05)
            if x in (0, 15) or y in (0, 15):
                v = 0.7
            elif x in (1, 14) or y in (1, 14):
                v = 1.25
            elif (x + y) % 6 == 0 or (x - y) % 6 == 0:
                v = 0.85  # brushed diamond pattern, unlike a gold block
            px[x, y] = shade(base, v)
    return img


def crop_stage(stage):
    img = canvas()
    px = img.load()
    stem = hexc('4a8a2a')
    leaf = hexc('3a9a30')
    h = [4, 8, 12, 15][stage]
    for y in range(16 - h, 16):
        px[8, y] = stem
    import math

    def leaflet(cx, cy, length, ang):
        for i in range(length):
            x = int(round(cx + math.cos(ang) * i))
            y = int(round(cy - math.sin(ang) * i))
            if 0 <= x < 16 and 0 <= y < 16:
                px[x, y] = shade(leaf, 1.15 - 0.04 * i)
    levels = range(16 - h + 1, 15, 3)
    for j, y in enumerate(levels):
        n = 2 + min(2, stage)
        for k in range(n):
            ang = [0.3, 2.84, 0.9, 2.24][k]
            leaflet(8, y, 2 + stage, ang)
    if stage == 3:
        for (x, y) in ((8, 1), (7, 2), (9, 2), (8, 3), (7, 5), (9, 5), (6, 8), (10, 8)):
            px[x, y] = hexc('8ab84a')
        for (x, y) in ((8, 2), (7, 3), (9, 6)):
            px[x, y] = hexc('d88030')
    return img


# ---------------------------------------------------------------- effects, equipment, GUI

def effect_icons():
    icons = {}
    icons['drunk'] = art([
        '..................',
        '..................',
        '...wwwwwwwww......',
        '..wWWWWWWWWWw.....',
        '..wyyyyyyyyyw.....',
        '..wyYyyyyyyyw.....',
        '..wyyyyyyyyywww...',
        '..wyyyyyyyyyw..w..',
        '..wyYyyyyyyyw..w..',
        '..wyyyyyyyyyw..w..',
        '..wyyyyyyyyyw..w..',
        '..wyyyyyyyyywww...',
        '..wyyyyyYyyyw.....',
        '..wyyyyyyyyyw.....',
        '..wwwwwwwwwww.....',
        '..................',
        '..................',
        '..................',
    ], {'w': (220, 230, 240, 220), 'W': 'fafaf0', 'y': 'e8a020', 'Y': 'ffd060'})
    icons['high'] = art([
        '..................',
        '........g.........',
        '........g.........',
        '.......ggg........',
        '.......ggg........',
        '..g....ggg....g...',
        '...gg..ggg..gg....',
        '....ggggggggg.....',
        '.....ggggggg......',
        '.ggg..ggggg..ggg..',
        '...ggggggggggg....',
        '......ggggg.......',
        '....gg..g..gg.....',
        '........g.........',
        '........g.........',
        '..................',
        '..................',
        '..................',
    ], {'g': '4ab838'})
    icons['buzzed'] = art([
        '..................',
        '..........yy......',
        '.........yy.......',
        '........yy........',
        '.......yy.........',
        '......yyyyyy......',
        '..........yy......',
        '.........yy.......',
        '........yy........',
        '.......yy.........',
        '......yy..........',
        '.....y............',
        '..................',
        '..ssss....ssss....',
        '.ssssss..ssssss...',
        '..ssss....ssss....',
        '..................',
        '..................',
    ], {'y': 'f0e040', 's': (200, 210, 220, 200)})
    return icons


def kevlar_layer():
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    body = hexc('3a4030')
    strap = hexc('202418')
    # body box at (16, 16), 8 x 12 x 4
    u, v, w, h, d = 16, 16, 8, 12, 4
    for fx, fy, fw, fh in ((u + d, v + d, w, h), (u + d + w + d, v + d, w, h), (u, v + d, d, h), (u + d + w, v + d, d, h),
                           (u + d, v, w, d)):
        for y in range(fy, fy + fh):
            for x in range(fx, fx + fw):
                yy = y - fy
                c = strap if yy in (4, 8) else shade(body, 1 + R.uniform(-0.06, 0.06))
                if yy > 10:
                    continue
                img.putpixel((x, y), c)
    # a white patch on the chest
    for x in range(u + d + 2, u + d + 6):
        img.putpixel((x, v + d + 6), hexc('e0e0e0'))
    # shoulder pads on the arms (40, 16)
    u, v = 40, 16
    for y in range(v + 4, v + 7):
        for x in range(u, u + 16):
            img.putpixel((x, y), shade(body, 0.9))
    return img


def parchment_panel(w=320, h=220):
    img = Image.new('RGBA', (w, h))
    px = img.load()
    base = hexc('e8d8b0')
    for y in range(h):
        for x in range(w):
            dx, dy = (x - w / 2) / (w / 2), (y - h / 2) / (h / 2)
            v = 1.04 - 0.12 * (dx * dx + dy * dy)
            px[x, y] = shade(base, v + R.uniform(-0.03, 0.03))
    d = ImageDraw.Draw(img)
    leather = hexc('5a2a14')
    d.rectangle([0, 0, w - 1, 19], fill=leather)
    for x in range(0, w, 2):
        d.point((x, 19), fill=hexc('e8b730'))
    d.rectangle([0, 0, w - 1, h - 1], outline=leather, width=3)
    d.line([(96, 24), (96, h - 8)], fill=hexc('b8a070'), width=1)
    return img


# ---------------------------------------------------------------- NPC skins

SKINS2 = {
    'clubber_neon': dict(skin='e8b898', hair='1a1a1a', shirt='3af060', short_sleeves=True, pants='1a1a1a', shoes='f0f0f0', glasses='ff40c0'),
    'clubber_glitter': dict(skin='f0caa8', hair='f0d070', long_hair=True, dress='c040e0', dress_len=5, sequins=True, bare_arms=True, lips='d02060', shoes='e0e0e0'),
    'clubber_leather': dict(skin='c08a60', hair='7a20a0', shirt='1a1a1a', jacket='101010', pants='101010', shoes='303030'),
    'clubber_sequin': dict(skin='8a5a3a', hair='0a0a0a', long_hair=True, dress='c8c8d8', dress_len=5, sequins=True, bare_arms=True, lips='a02040'),
    'guest_hawaiian': dict(skin='f0c8a0', hair='8a5a2a', shirt='e04060', stripe='f0e040', short_sleeves=True, pants='e8d8a8', shorts=True, shoes='8a5a2a', glasses='202020'),
    'guest_swimsuit': dict(skin='d8a07a', hair='3a2010', long_hair=True, dress='20a0d0', dress_len=1, bare_arms=True, shoes='f0e0a0', hat=('sunhat', 'f0e0a0'), glasses='3a2010'),
    'guest_trunks': dict(skin='c89070', hair='3a2a1a', shirt='f4f4f4', bare_arms=True, pants='2060c0', shorts=True, shoes='f0f0f0', glasses='101010'),
    'bride': dict(skin='f0d0b8', hair='6a3a1a', long_hair=True, dress='fafafa', dress_len=11, bare_arms=True, gloves='ffffff', necklace='f0f0ff', lips='c03050', shoes='fafafa'),
    'groom': dict(skin='c08860', hair='1a1010', shirt='ffffff', jacket='141418', pants='141418', bowtie='141418'),
    'guest_bachelorette': dict(skin='e8c0a0', hair='a02a40', long_hair=True, dress='f070b0', dress_len=6, bare_arms=True, necklace='ffffff', lips='d02060', hat=('feathers', 'ffffff')),
    'guest_stoner': dict(skin='e0b090', hair='6a4a2a', long_hair=True, beard=True, shirt='3a8a3a', short_sleeves=True, pants='6a5a3a', shoes='5a3a1a', hat=('cap', '2a5a2a')),
    'guest_biker': dict(skin='d0a080', hair='4a3a2a', beard=True, shirt='303030', vest='141414', pants='2a2a40', shoes='1a1a1a', glasses='050505'),
    'budtender': dict(skin='7a4a30', hair='1a1010', long_hair=True, shirt='2a7a3a', vest='1a3a1a', pants='202020', glasses='3a2a1a'),
    'smoke_clerk': dict(skin='e8c0a0', hair='2a1a3a', shirt='5a2a8a', short_sleeves=True, pants='202020', glasses='202020'),
    'black_market_dealer': dict(skin='b08060', hair='141414', beard=True, shirt='1a1a1a', jacket='2a2a2a', pants='1a1a1a', glasses='050505', hat=('cap', '101010')),
    'chef': dict(skin='f0c8a8', hair='3a2a1a', shirt='ffffff', pants='3a3a3a', shoes='202020', hat=('cap', 'ffffff')),
    'concierge': dict(skin='a06a48', hair='1a1010', shirt='ffffff', jacket='7a1a2a', pants='141414', tie='e0b030'),
    'bellhop': dict(skin='f0c8a0', hair='8a4a1a', shirt='ffffff', jacket='c01828', pants='141414', belt='e0b030', hat=('cap', 'c01828')),
    'officiant': dict(skin='e8c0a0', hair='c0c0c0', shirt='ffffff', jacket='202020', pants='202020', tie='ffffff', glasses='a08040'),
    'gift_clerk': dict(skin='f0d0b0', hair='c07030', long_hair=True, shirt='f0a0c0', vest='ffffff', pants='3a3a5a'),
    'bouncer': dict(skin='5a3a28', hair='0a0a0a', shirt='0a0a0a', short_sleeves=True, pants='0a0a0a', glasses='050505'),
    'dj': dict(skin='c08a60', hair='1a1010', shirt='20a0e0', jacket='202020', pants='202020', shoes='f0f0f0', glasses='ff40c0', hat=('cap', 'f0f0f0')),
    'mixologist': dict(skin='e0b48c', hair='1a1a1a', beard=True, shirt='101010', vest='5a1a7a', bowtie='e0e0e0', pants='101010'),
    'valet': dict(skin='9a6a48', hair='141010', shirt='ffffff', vest='1a2a6a', pants='141414', hat=('cap', '1a2a6a')),
    'lifeguard': dict(skin='d8a07a', hair='e0c070', shirt='e02020', short_sleeves=True, pants='e02020', shorts=True, shoes='f0e0a0', hat=('visor', 'f0f0f0')),
    'lounge_dancer_red': dict(skin='e8b890', hair='3a1a0a', long_hair=True, swimsuit='c01020', bare_arms=True, lips='c01030', shoes='c01020', necklace='f0e0a0'),
    'lounge_dancer_black': dict(skin='8a5a3a', hair='0a0a0a', long_hair=True, swimsuit='141414', bare_arms=True, lips='a02040', shoes='141414'),
    'lounge_dancer_silver': dict(skin='f0d0b8', hair='f0e0a0', long_hair=True, swimsuit='c8c8d8', bare_arms=True, lips='d02060', shoes='c8c8d8'),
    'rock_crooner': dict(skin='e8c0a0', hair='0a0a0a', shirt='ffffff', pants='ffffff', belt='e0b030', sequins=True, glasses='e0b030', shoes='ffffff'),
    'statue_performer': dict(skin='b8b8c0', hair='b0b0b8', eyes='808088', shirt='b0b0b8', pants='b0b0b8', shoes='a0a0a8', brows=False),
    'go_go_dancer': dict(skin='c08a60', hair='f0f0f0', long_hair=True, dress='20e0e0', dress_len=4, sequins=True, bare_arms=True, stockings='c08a60', lips='d02060', shoes='f0f0f0'),
    'waiter': dict(skin='e8c0a0', hair='2a1a10', shirt='ffffff', vest='141414', bowtie='141414', pants='141414', shoes='0a0a0a'),
    'barista': dict(skin='c89070', hair='5a2a10', long_hair=True, shirt='3a6a3a', vest='2a1a10', pants='2a2a3a', hat=('cap', '2a1a10')),
    'bank_teller': dict(skin='f0d0b0', hair='3a2a1a', shirt='e8e8f0', jacket='1a3a2a', tie='c0a030', pants='1a1a1a', glasses='303030'),
    'pawnbroker': dict(skin='d8a880', hair='a0a0a0', beard=True, shirt='6a4a2a', vest='3a2a1a', pants='3a3a3a', glasses='c0a030', necklace='e0c040'),
    'gas_clerk': dict(skin='a06a48', hair='141010', shirt='d02020', short_sleeves=True, pants='2a3a6a', hat=('cap', 'd02020')),
    'car_salesman': dict(skin='f0c8a0', hair='c08040', shirt='ffffff', jacket='4a6ad0', tie='e03030', pants='2a2a4a', shoes='3a2010'),
    'sushi_chef': dict(skin='e8c098', hair='0a0a0a', shirt='f4f4f4', belt='1a2a6a', pants='1a1a1a', hat=('cap', 'f4f4f4')),
    'pizza_chef': dict(skin='e0b48c', hair='1a1010', beard=True, shirt='ffffff', belt='d02020', pants='3a3a3a', hat=('cap', 'ffffff')),
    'taco_vendor': dict(skin='a87048', hair='0a0a0a', shirt='f08020', short_sleeves=True, stripe='40c040', pants='2a2a4a', hat=('visor', 'f0f0f0')),
    'mechanic': dict(skin='c08a60', hair='3a2a1a', shirt='3a5a8a', pants='3a5a8a', gloves='2a2a2a', shoes='1a1a1a', hat=('cap', '3a5a8a')),
}


# ---------------------------------------------------------------- models and definitions

GUNS = ['pistol', 'revolver', 'smg', 'assault_rifle', 'shotgun', 'sniper_rifle']
HANDHELD = ['combat_knife', 'baseball_bat', 'joint', 'blunt', 'cigar', 'thc_vape_pen']


def item_model(name, parent='minecraft:item/generated'):
    write_json(os.path.join(ASSETS, 'models', 'item', name + '.json'), {'parent': parent, 'textures': {'layer0': f'casinocraft:item/{name}'}})
    write_json(os.path.join(ASSETS, 'items', name + '.json'), {'model': {'type': 'minecraft:model', 'model': f'casinocraft:item/{name}'}})


def gun_parent():
    # Holds the gun level with the barrel (the texture's right side) pointing away from the player.
    write_json(os.path.join(ASSETS, 'models', 'item', 'gun.json'), {
        'parent': 'minecraft:item/generated',
        'gui_light': 'front',
        'display': {
            'thirdperson_righthand': {'rotation': [90, 90, 0], 'translation': [0, 3, 3], 'scale': [1.0, 1.0, 1.0]},
            'thirdperson_lefthand': {'rotation': [90, -90, 0], 'translation': [0, 3, 3], 'scale': [1.0, 1.0, 1.0]},
            'firstperson_righthand': {'rotation': [0, 85, -5], 'translation': [1.5, 4.5, 0], 'scale': [0.9, 0.9, 0.9]},
            'firstperson_lefthand': {'rotation': [0, -95, 5], 'translation': [1.5, 4.5, 0], 'scale': [0.9, 0.9, 0.9]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
            'fixed': {'rotation': [0, 180, 0], 'scale': [1, 1, 1]},
        },
    })


def block_cube(name, texture=None):
    tex = texture or f'casinocraft:block/{name}'
    write_json(os.path.join(ASSETS, 'models', 'block', name + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex}})
    write_json(os.path.join(ASSETS, 'blockstates', name + '.json'), {'variants': {'': {'model': f'casinocraft:block/{name}'}}})
    write_json(os.path.join(ASSETS, 'items', name + '.json'), {'model': {'type': 'minecraft:model', 'model': f'casinocraft:block/{name}'}})
    loot_self(name)


def loot_self(name):
    write_json(os.path.join(DATA, 'loot_table', 'blocks', name + '.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'casinocraft:{name}'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
        'random_sequence': f'casinocraft:blocks/{name}',
    })


def crop_assets():
    stages = {0: 0, 1: 0, 2: 1, 3: 1, 4: 2, 5: 2, 6: 2, 7: 3}
    for s in range(4):
        write_json(os.path.join(ASSETS, 'models', 'block', f'cannabis_crop_stage{s}.json'),
                   {'parent': 'minecraft:block/crop', 'textures': {'crop': f'casinocraft:block/cannabis_crop_stage{s}'}})
    write_json(os.path.join(ASSETS, 'blockstates', 'cannabis_crop.json'),
               {'variants': {f'age={a}': {'model': f'casinocraft:block/cannabis_crop_stage{st}'} for a, st in stages.items()}})
    ripe = {'condition': 'minecraft:block_state_property', 'block': 'casinocraft:cannabis_crop', 'properties': {'age': '7'}}
    write_json(os.path.join(DATA, 'loot_table', 'blocks', 'cannabis_crop.json'), {
        'type': 'minecraft:block',
        'pools': [
            {'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [
                {'type': 'minecraft:item', 'name': 'casinocraft:weed', 'conditions': [ripe],
                 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 3}}]},
                {'type': 'minecraft:item', 'name': 'casinocraft:cannabis_seeds'}]}]},
            {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'casinocraft:cannabis_seeds',
                                      'functions': [{'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune',
                                                     'formula': 'minecraft:binomial_with_bonus_count', 'parameters': {'extra': 2, 'probability': 0.5714286}}]}],
             'conditions': [ripe]},
        ],
        'functions': [{'function': 'minecraft:explosion_decay'}],
        'random_sequence': 'casinocraft:blocks/cannabis_crop',
    })


def main():
    textures = {}
    textures.update({k: v for k, v in food_items().items()})
    textures.update(smoke_items())
    textures.update(weapons())
    textures.update(extras())
    drinks = {
        'beer': bottle('7a4a18', label='f0e0b0'),
        'wine': bottle('4a0a1a', label='f0e8d8', cap='6a0a1a', neck=5, wide=4, foil='6a0a1a'),
        'champagne': bottle('1a4a2a', label='f0e8d0', neck=5, wide=4, foil='e8c040'),
        'whiskey': bottle('b06a18', label='202020', cap='202020', neck=3, wide=6, clear=True),
        'vodka': bottle('e8f0f8', label='2a4ac0', cap='c0c0c8', neck=4, wide=4, clear=True),
        'tequila': bottle('f0d880', label='3a8a3a', cap='6a3a1a', neck=3, wide=6, clear=True),
        'rum': bottle('5a2a10', label='e8c040', cap='202020', neck=3, wide=6),
        'martini': stem_glass('d8e0d0', 'v', 'olive'),
        'margarita': stem_glass('b0e070', 'u', 'lime'),
        'lucky_seven': stem_glass('e02040', 'u', 'cherry'),
        'energy_drink': can('1a1a2a', '50f040'),
    }
    textures.update(drinks)
    for name, img in textures.items():
        out(f'item/{name}.png', img)
        if name in GUNS:
            item_model(name, 'casinocraft:item/gun')
        elif name in HANDHELD:
            item_model(name, 'minecraft:item/handheld')
        else:
            item_model(name)
    gun_parent()
    # blocks
    out('block/gilded_block.png', gilded())
    block_cube('gilded_block')
    for c in NEON_RGB:
        out(f'block/neon_{c}.png', neon_block(c))
        with open(os.path.join(g.ROOT, 'block', f'neon_{c}.png.mcmeta'), 'w') as f:
            json.dump({'animation': {'frametime': 30, 'interpolate': True}}, f)
        block_cube(f'neon_{c}')
    out('block/dance_floor.png', dance_floor())
    with open(os.path.join(g.ROOT, 'block', 'dance_floor.png.mcmeta'), 'w') as f:
        json.dump({'animation': {'frametime': 10}}, f)
    block_cube('dance_floor')
    for s in range(4):
        out(f'block/cannabis_crop_stage{s}.png', crop_stage(s))
    crop_assets()
    # effects, equipment and GUI
    for k, img in effect_icons().items():
        out(f'mob_effect/{k}.png', img)
    out('entity/equipment/humanoid/kevlar.png', kevlar_layer())
    write_json(os.path.join(ASSETS, 'equipment', 'kevlar.json'), {'layers': {'humanoid': [{'texture': 'casinocraft:kevlar'}]}})
    out('gui/shop.png', g.gui_panel('2a2420', 'e8b730'))
    out('gui/handbook.png', parchment_panel())
    for name, spec in SKINS2.items():
        out(f'entity/npc/{name}.png', g.make_skin(spec))
    print('wrote', len(textures), 'item textures and', len(SKINS2), 'skins')


if __name__ == '__main__':
    main()
