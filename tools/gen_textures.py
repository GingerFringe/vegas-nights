#!/usr/bin/env python3
"""Generates every CasinoCraft texture procedurally (original pixel art).

Run from the repository root: python3 tools/gen_textures.py
"""
import math
import os
import random
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'casinocraft', 'textures')
R = random.Random(1216)


def out(rel, img):
    p = os.path.join(ROOT, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def hexc(h, a=255):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3] if len(c) > 3 else 255,)


def noise_fill(img, base, amt=0.06, box=None):
    w, h = img.size
    x0, y0, x1, y1 = box or (0, 0, w, h)
    px = img.load()
    for y in range(y0, y1):
        for x in range(x0, x1):
            px[x, y] = shade(base, 1 + R.uniform(-amt, amt))


def felt(base, size=16):
    img = Image.new('RGBA', (size, size))
    noise_fill(img, hexc(base), 0.05)
    return img


# ---------------------------------------------------------------- block textures
GOLD = hexc('e8b730')
GOLD_D = hexc('a87a12')
WHITE = hexc('f4f1e8')
RED = hexc('c8282c')
BLACK = hexc('1d1d21')


def wood(base='5a3a22', size=16, grain=True):
    img = Image.new('RGBA', (size, size))
    px = img.load()
    b = hexc(base)
    for y in range(size):
        row = 1 + R.uniform(-0.05, 0.05)
        for x in range(size):
            f = row + (0.06 * math.sin((x + y * 0.3) * 1.3) if grain else 0) + R.uniform(-0.03, 0.03)
            px[x, y] = shade(b, f)
    return img


def table_rim():
    img = wood('6b4426')
    d = ImageDraw.Draw(img)
    d.line([(0, 0), (15, 0)], fill=GOLD)
    d.line([(0, 3), (15, 3)], fill=GOLD_D)
    for x in range(0, 16, 4):
        img.putpixel((x + 1, 1), shade(GOLD, 1.1))
    return img


def table_top(kind):
    if kind == 'blackjack':
        img = felt('1f7a3a')
        d = ImageDraw.Draw(img)
        d.rectangle([4, 0, 11, 2], fill=hexc('2a2a2a'))  # chip tray
        for x in range(5, 11):
            img.putpixel((x, 1), [RED, WHITE, hexc('2255cc'), GOLD, hexc('22aa44'), BLACK][x - 5])
        d.arc([-2, -6, 17, 15], 20, 160, fill=GOLD)
        for (x, y) in [(2, 9), (5, 11), (8, 12), (11, 11), (13, 9)]:
            d.ellipse([x - 1, y - 1, x + 1, y + 1], outline=WHITE)
        d.point([(7, 5), (8, 5)], fill=hexc('e8e0c0'))
        return img
    if kind == 'roulette':
        img = felt('1d6b34')
        d = ImageDraw.Draw(img)
        # half wheel at the top
        cx, cy = 8, 0
        for a in range(0, 180, 12):
            col = RED if (a // 12) % 2 == 0 else BLACK
            for r in range(3, 7):
                x = int(cx + r * math.cos(math.radians(a + 6)))
                y = int(cy + r * math.sin(math.radians(a + 6)))
                if 0 <= x < 16 and 0 <= y < 16:
                    img.putpixel((x, y), col)
        d.ellipse([6, -2, 10, 2], fill=hexc('8a5a2a'))
        img.putpixel((8, 0), GOLD)
        # number grid
        for gy in range(9, 15):
            for gx in range(2, 14):
                c = RED if (gx + gy) % 2 == 0 else BLACK
                img.putpixel((gx, gy), c)
        d.rectangle([1, 8, 14, 15], outline=WHITE)
        d.point([(1, 9), (1, 10), (1, 11)], fill=hexc('22aa44'))
        return img
    if kind == 'baccarat':
        img = felt('6b1f2a')
        d = ImageDraw.Draw(img)
        d.arc([-4, -10, 19, 13], 20, 160, fill=GOLD)
        d.arc([-6, -10, 21, 17], 25, 155, fill=GOLD_D)
        d.rectangle([2, 4, 6, 6], outline=hexc('3c7be0'))
        d.rectangle([9, 4, 13, 6], outline=RED)
        d.rectangle([6, 9, 9, 11], outline=hexc('3ccf6a'))
        return img
    if kind == 'three_card_poker':
        img = felt('2c3f8f')
        d = ImageDraw.Draw(img)
        d.arc([-2, -6, 17, 15], 20, 160, fill=WHITE)
        for (x, y) in [(3, 9), (8, 12), (13, 9)]:
            d.ellipse([x - 2, y - 2, x + 2, y + 2], outline=GOLD)
            img.putpixel((x, y), RED)
        d.rectangle([5, 1, 10, 3], fill=hexc('202020'))
        return img
    if kind in ('craps', 'crapless_craps'):
        img = felt('1f6f3a' if kind == 'craps' else '1c4f86')
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, 15, 15], outline=hexc('5a3a22'))
        d.line([(1, 13), (14, 13)], fill=WHITE)
        d.line([(1, 14), (14, 14)], fill=WHITE)
        for i, x in enumerate(range(2, 14, 2)):
            d.rectangle([x, 3, x + 1, 5], outline=WHITE)
        d.rectangle([3, 8, 12, 10], outline=GOLD)
        img.putpixel((7, 9), RED)
        img.putpixel((8, 9), RED)
        if kind == 'crapless_craps':
            d.point([(1, 6), (14, 6)], fill=GOLD)
        return img
    raise ValueError(kind)


def machine_side(base):
    img = Image.new('RGBA', (16, 16))
    noise_fill(img, hexc(base), 0.05)
    d = ImageDraw.Draw(img)
    d.line([(0, 8), (15, 8)], fill=shade(hexc(base), 0.6))
    d.line([(0, 0), (15, 0)], fill=GOLD)
    d.line([(0, 15), (15, 15)], fill=shade(hexc(base), 0.5))
    for y in range(2, 7, 2):
        img.putpixel((1, y), hexc('ffe066'))
        img.putpixel((14, y), hexc('ffe066'))
    return img


def slots_front():
    img = Image.new('RGBA', (16, 16))
    noise_fill(img, hexc('b0182a'), 0.05)
    d = ImageDraw.Draw(img)
    d.rectangle([2, 0, 13, 1], fill=GOLD)
    for x in range(3, 13, 2):
        img.putpixel((x, 0), hexc('fff3a0'))
    d.rectangle([2, 2, 13, 7], fill=hexc('101010'))
    for i, (x, col) in enumerate([(3, RED), (7, hexc('3070ff')), (11, GOLD)]):
        d.rectangle([x, 3, x + 1, 6], fill=WHITE)
        img.putpixel((x, 4), col)
        img.putpixel((x + 1, 5), col)
    d.line([(2, 5), (13, 5)], fill=hexc('ff4040', 160))
    d.rectangle([2, 9, 13, 10], fill=hexc('303030'))
    d.point([(4, 9), (7, 9), (10, 9)], fill=hexc('ffcc00'))
    d.rectangle([4, 12, 11, 13], fill=hexc('1a1a1a'))
    d.line([(15, 2), (15, 7)], fill=hexc('c0c0c0'))
    img.putpixel((15, 1), RED)
    return img


def video_poker_front():
    img = Image.new('RGBA', (16, 16))
    noise_fill(img, hexc('20304a'), 0.05)
    d = ImageDraw.Draw(img)
    d.rectangle([1, 0, 14, 1], fill=hexc('ffcc33'))
    d.rectangle([1, 2, 14, 7], fill=hexc('0a1a70'))
    for i in range(5):
        x = 2 + i * 2 + (1 if i > 2 else 0)
        d.rectangle([x, 4, x + 1, 6], fill=WHITE)
        img.putpixel((x, 4), RED if i % 2 == 0 else BLACK)
    d.line([(2, 3), (8, 3)], fill=hexc('ffff60'))
    for i in range(5):
        img.putpixel((2 + i * 3, 10), hexc('e0e0e0'))
    d.rectangle([2, 12, 13, 13], fill=hexc('ff3030'))
    return img


def keno_front():
    img = Image.new('RGBA', (16, 16))
    noise_fill(img, hexc('3a1f5a'), 0.05)
    d = ImageDraw.Draw(img)
    d.rectangle([1, 1, 14, 9], fill=hexc('101828'))
    for gy in range(2, 9):
        for gx in range(2, 14):
            if R.random() < 0.25:
                img.putpixel((gx, gy), hexc('ffd040'))
            elif (gx + gy) % 2 == 0:
                img.putpixel((gx, gy), hexc('304060'))
    d.rectangle([3, 11, 12, 13], fill=hexc('e0e0e0'))
    d.line([(4, 12), (11, 12)], fill=hexc('2050c0'))
    d.line([(0, 0), (15, 0)], fill=GOLD)
    return img


def big_six_front():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    cx, cy = 7.5, 7.5
    cols = [hexc('f0e8d0'), hexc('3a9a50'), hexc('2a5ad0'), hexc('d03a3a'), hexc('e0b020'), hexc('8a3ad0')]
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            if r <= 7.6:
                if r > 6.6:
                    img.putpixel((x, y), GOLD if (x + y) % 3 else hexc('fff6c0'))
                elif r < 1.6:
                    img.putpixel((x, y), GOLD_D)
                else:
                    a = (math.degrees(math.atan2(dy, dx)) + 360) % 360
                    seg = int(a // 20)
                    c = cols[seg % len(cols)]
                    if int(a) % 20 == 0:
                        c = hexc('404040')
                    img.putpixel((x, y), c)
    img.putpixel((7, 0), RED)
    img.putpixel((8, 0), RED)
    return img


def cashier_front():
    img = wood('4a2e1a')
    d = ImageDraw.Draw(img)
    d.rectangle([1, 1, 14, 9], fill=hexc('202a20'))
    for x in range(2, 14, 3):
        d.line([(x, 1), (x, 9)], fill=hexc('b0b0b0'))
    d.rectangle([0, 10, 15, 11], fill=GOLD)
    d.rectangle([5, 12, 10, 14], fill=hexc('2c7a3a'))
    d.point([(7, 13), (8, 13)], fill=GOLD)
    return img


def cashier_top():
    img = Image.new('RGBA', (16, 16))
    noise_fill(img, hexc('2a2a2e'), 0.05)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=GOLD_D)
    d.rectangle([3, 4, 6, 7], fill=hexc('3a9a4a'))
    d.rectangle([9, 9, 12, 12], fill=GOLD)
    return img


def blocks():
    out('block/table_rim.png', table_rim())
    out('block/table_leg.png', wood('3a2414'))
    out('block/table_bottom.png', wood('2e1c10'))
    for k in ['blackjack', 'roulette', 'baccarat', 'three_card_poker', 'craps', 'crapless_craps']:
        out(f'block/{k}_top.png', table_top(k))
    out('block/slots_front.png', slots_front())
    out('block/slots_side.png', machine_side('8a1422'))
    out('block/video_poker_front.png', video_poker_front())
    out('block/video_poker_side.png', machine_side('1a2a40'))
    out('block/keno_front.png', keno_front())
    out('block/keno_side.png', machine_side('2e1848'))
    top = Image.new('RGBA', (16, 16))
    noise_fill(top, hexc('2a2a2a'), 0.05)
    ImageDraw.Draw(top).rectangle([0, 0, 15, 15], outline=GOLD_D)
    out('block/machine_top.png', top)
    out('block/big_six_front.png', big_six_front())
    out('block/big_six_side.png', wood('5a3a22'))
    out('block/cashier_front.png', cashier_front())
    out('block/cashier_side.png', wood('4a2e1a'))
    out('block/cashier_top.png', cashier_top())


# ---------------------------------------------------------------- GUI textures
def gui_panel(base, accent, w=320, h=220):
    img = Image.new('RGBA', (w, h))
    px = img.load()
    b = hexc(base)
    for y in range(h):
        for x in range(w):
            # soft vignette felt
            dx, dy = (x - w / 2) / (w / 2), (y - h / 2) / (h / 2)
            v = 1.08 - 0.25 * (dx * dx + dy * dy)
            px[x, y] = shade(b, v + R.uniform(-0.035, 0.035))
    d = ImageDraw.Draw(img)
    rim = hexc('4a2c16')
    d.rectangle([0, 0, w - 1, h - 1], outline=rim, width=4)
    d.rectangle([4, 4, w - 5, h - 5], outline=hexc(accent), width=1)
    d.rectangle([1, 1, w - 2, h - 2], outline=shade(rim, 1.4), width=1)
    for x in range(10, w - 10, 12):
        d.point([(x, 2), (x, h - 3)], fill=hexc(accent))
    return img


def cards():
    # 2 card faces (normal + held glow) + back + suits
    img = Image.new('RGBA', (128, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # face 0..23 x 0..31
    d.rounded_rectangle([0, 0, 23, 31], radius=3, fill=hexc('fbfaf4'), outline=hexc('9a9a90'))
    # back 24..47
    d.rounded_rectangle([24, 0, 47, 31], radius=3, fill=hexc('8a1622'), outline=hexc('f0e0c0'))
    for y in range(3, 29, 2):
        for x in range(27, 45, 2):
            if (x + y) % 4 == 0:
                img.putpixel((x, y), hexc('d84050'))
    d.rectangle([29, 10, 42, 21], outline=GOLD)
    d.line([(35, 12), (35, 19)], fill=GOLD)
    d.line([(31, 16), (40, 16)], fill=GOLD)
    # suits as 7x7 pixel glyphs at y=40, x = 0,8,16,24 (clubs, diamonds, hearts, spades)
    glyphs = {
        'c': ["..###..", "..###..", "#.###.#", "#######", "#.###.#", "...#...", "..###.."],
        'd': ["...#...", "..###..", ".#####.", "#######", ".#####.", "..###..", "...#..."],
        'h': [".##.##.", "#######", "#######", ".#####.", "..###..", "...#...", "......."],
        's': ["...#...", "..###..", ".#####.", "#######", "#######", "..#.#..", ".#####."],
    }
    for i, s in enumerate('cdhs'):
        col = hexc('d01c28') if s in 'dh' else hexc('141414')
        for y, row in enumerate(glyphs[s]):
            for x, ch in enumerate(row):
                if ch == '#':
                    img.putpixel((i * 8 + x, 40 + y), col)
    # big suit (scaled 2x) at y=48
    for i, s in enumerate('cdhs'):
        col = hexc('d01c28') if s in 'dh' else hexc('141414')
        for y, row in enumerate(glyphs[s]):
            for x, ch in enumerate(row):
                if ch == '#':
                    for a in range(2):
                        for b in range(2):
                            img.putpixel((64 + i * 15 + x * 2 + a, 48 + y * 2 - 8 + b), col)
    return img


def chips():
    cols = ['e8e8e8', 'd02020', '2060d0', '20a040', '202020', '8030c0', 'e0a020', 'e070a0']
    img = Image.new('RGBA', (128, 16), (0, 0, 0, 0))
    for i, c in enumerate(cols):
        base = hexc(c)
        ox = i * 16
        for y in range(16):
            for x in range(16):
                r = math.hypot(x - 7.5, y - 7.5)
                if r <= 7.5:
                    a = math.degrees(math.atan2(y - 7.5, x - 7.5)) % 360
                    if r > 5.5:
                        col = WHITE if int(a // 30) % 2 == 0 else base
                    elif r > 4.5:
                        col = shade(base, 0.7)
                    else:
                        col = shade(base, 1.08)
                    if r > 7.0:
                        col = shade(col, 0.7)
                    img.putpixel((ox + x, y), col)
    return img


def dice():
    img = Image.new('RGBA', (96, 16), (0, 0, 0, 0))
    pips = {1: [(7, 7)], 2: [(4, 4), (10, 10)], 3: [(4, 4), (7, 7), (10, 10)], 4: [(4, 4), (10, 4), (4, 10), (10, 10)],
            5: [(4, 4), (10, 4), (7, 7), (4, 10), (10, 10)], 6: [(4, 3), (10, 3), (4, 7), (10, 7), (4, 11), (10, 11)]}
    d = ImageDraw.Draw(img)
    for n in range(1, 7):
        ox = (n - 1) * 16
        d.rounded_rectangle([ox, 0, ox + 15, 15], radius=3, fill=hexc('d6202a'), outline=hexc('7a0c12'))
        for (x, y) in pips[n]:
            d.rectangle([ox + x, y, ox + x + 1, y + 1], fill=WHITE)
    return img


def slot_symbols():
    S = 32
    img = Image.new('RGBA', (S * 8, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def bar(ox, n, col):
        h = 7
        top = (S - (n * h + (n - 1) * 2)) // 2
        for i in range(n):
            y = top + i * (h + 2)
            d.rounded_rectangle([ox + 3, y, ox + 28, y + h - 1], radius=2, fill=col, outline=BLACK)
            d.line([(ox + 6, y + 3), (ox + 25, y + 3)], fill=WHITE)

    # 0 blank: subtle
    d.ellipse([12, 14, 19, 17], fill=hexc('dddddd'))
    # 1 cherry
    ox = 32
    d.line([(ox + 16, 4), (ox + 10, 18)], fill=hexc('2a7a2a'), width=2)
    d.line([(ox + 16, 4), (ox + 22, 18)], fill=hexc('2a7a2a'), width=2)
    d.polygon([(ox + 16, 4), (ox + 24, 2), (ox + 20, 8)], fill=hexc('3aa040'))
    for cx in (10, 22):
        d.ellipse([ox + cx - 6, 16, ox + cx + 6, 28], fill=hexc('d4141e'), outline=hexc('6a0008'))
        d.point([(ox + cx - 3, 19), (ox + cx - 2, 19), (ox + cx - 3, 20)], fill=WHITE)
    bar(64, 1, hexc('2a2a2a'))
    bar(96, 2, hexc('2050c0'))
    bar(128, 3, hexc('c02020'))
    # 5 bell
    ox = 160
    d.polygon([(ox + 16, 3), (ox + 24, 10), (ox + 26, 24), (ox + 6, 24), (ox + 8, 10)], fill=GOLD, outline=GOLD_D)
    d.rectangle([ox + 4, 23, ox + 28, 26], fill=GOLD_D)
    d.ellipse([ox + 13, 25, ox + 19, 30], fill=hexc('8a6010'))
    d.line([(ox + 11, 10), (ox + 10, 21)], fill=hexc('fff0a0'))
    # 6 seven
    ox = 192
    d.polygon([(ox + 6, 4), (ox + 27, 4), (ox + 27, 9), (ox + 17, 28), (ox + 10, 28), (ox + 20, 10), (ox + 6, 10)],
              fill=hexc('e01818'), outline=hexc('6a0008'))
    d.line([(ox + 8, 6), (ox + 24, 6)], fill=hexc('ff9090'))
    # 7 diamond gem
    ox = 224
    d.polygon([(ox + 8, 6), (ox + 24, 6), (ox + 30, 13), (ox + 16, 29), (ox + 2, 13)], fill=hexc('5ae8f0'), outline=hexc('107a8a'))
    d.line([(ox + 2, 13), (ox + 30, 13)], fill=hexc('2ab0c0'))
    d.line([(ox + 10, 13), (ox + 16, 29)], fill=hexc('2ab0c0'))
    d.line([(ox + 22, 13), (ox + 16, 29)], fill=hexc('2ab0c0'))
    d.line([(ox + 12, 7), (ox + 9, 12)], fill=WHITE)
    return img


def gui():
    panels = {
        'slots': ('5a1018', 'e8b730'), 'blackjack': ('1a6a34', 'e8b730'), 'roulette': ('17602e', 'f0f0f0'),
        'baccarat': ('5e1a26', 'e8b730'), 'three_card_poker': ('263a86', 'e8e8e8'), 'craps': ('1a6432', 'f0f0f0'),
        'crapless_craps': ('1a4a7e', 'e8b730'), 'video_poker': ('101c4a', 'ffcc33'), 'big_six': ('3a1f10', 'e8b730'),
        'keno': ('2e1848', 'ffd040'), 'cashier': ('2a2420', 'e8b730'), 'settings': ('22262e', '9ab0d0'),
    }
    for k, (b, a) in panels.items():
        out(f'gui/{k}.png', gui_panel(b, a))
    out('gui/cards.png', cards())
    out('gui/chips.png', chips())
    out('gui/dice.png', dice())
    out('gui/slot_symbols.png', slot_symbols())


# ---------------------------------------------------------------- NPC skins (64x64 player layout)
# Each part: (u, v, w, h, d). Faces laid out as usual for Minecraft boxes.
PARTS = {
    'head': (0, 0, 8, 8, 8), 'hat': (32, 0, 8, 8, 8),
    'body': (16, 16, 8, 12, 4), 'jacket': (16, 32, 8, 12, 4),
    'rarm': (40, 16, 4, 12, 4), 'rsleeve': (40, 32, 4, 12, 4),
    'larm': (32, 48, 4, 12, 4), 'lsleeve': (48, 48, 4, 12, 4),
    'rleg': (0, 16, 4, 12, 4), 'rpants': (0, 32, 4, 12, 4),
    'lleg': (16, 48, 4, 12, 4), 'lpants': (0, 48, 4, 12, 4),
}


def faces(part):
    u, v, w, h, d = PARTS[part]
    return {
        'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d),
        'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
        'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h),
    }


def paint(img, part, fn, which=None):
    """fn(face, x, y, w, h) -> color or None, in face-local coords (y down from the top of the part)."""
    for face, (fx, fy, fw, fh) in faces(part).items():
        if which and face not in which:
            continue
        for y in range(fh):
            for x in range(fw):
                c = fn(face, x, y, fw, fh)
                if c is not None:
                    img.putpixel((fx + x, fy + y), c)


def solid(c, amt=0.04):
    return lambda f, x, y, w, h: shade(c, 1 + R.uniform(-amt, amt))


def make_skin(spec):
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    skin = hexc(spec.get('skin', 'e0b48c'))
    hair = hexc(spec.get('hair', '3a2414'))
    eyes = hexc(spec.get('eyes', '2a4a8a'))
    shirt = hexc(spec.get('shirt', 'f0f0f0'))
    jacket = spec.get('jacket')
    jacket = hexc(jacket) if jacket else None
    pants = hexc(spec.get('pants', '2a2a30'))
    shoes = hexc(spec.get('shoes', '1a1a1a'))
    dress = spec.get('dress')
    dress = hexc(dress) if dress else None
    long_hair = spec.get('long_hair', False)

    # head
    def head(f, x, y, w, h):
        if f == 'top':
            return shade(hair, 1 + R.uniform(-0.06, 0.06))
        if f == 'bottom':
            return skin
        if f == 'back':
            return shade(hair, 1 + R.uniform(-0.06, 0.06)) if y < (7 if long_hair else 5) else skin
        if f in ('left', 'right'):
            if y < 2 or (long_hair and (x < 3 if f == 'left' else x > 4) and y < 8):
                return shade(hair, 1 + R.uniform(-0.05, 0.05))
            return shade(skin, 1 + R.uniform(-0.02, 0.02))
        # front
        if y < 2:
            return shade(hair, 1 + R.uniform(-0.05, 0.05))
        if long_hair and (x == 0 or x == 7) and y < 7:
            return hair
        if y == 3 and x in (1, 2, 5, 6):
            return WHITE if x in (1, 6) else eyes
        if y == 3 and x in (3, 4):
            return shade(skin, 0.92)
        if y == 2 and x in (1, 2, 5, 6) and spec.get('brows', True):
            return shade(hair, 0.8)
        if y == 4 and x in (3, 4):
            return shade(skin, 0.85)
        if y == 6 and 2 <= x <= 5:
            return hexc(spec.get('lips', 'a05050')) if spec.get('lips') else shade(skin, 0.7)
        if spec.get('beard') and y >= 5:
            return shade(hair, 1 + R.uniform(-0.05, 0.05)) if not (y == 6 and 3 <= x <= 4) else shade(skin, 0.7)
        return shade(skin, 1 + R.uniform(-0.02, 0.02))
    paint(img, 'head', head)

    # torso
    swim = spec.get('swimsuit')
    swim = hexc(swim) if swim else None

    def torso(f, x, y, w, h):
        if swim:
            # two-piece: a top across the chest, bottoms at the hips, bare midriff
            if 2 <= y <= 4 and not (f == 'front' and y == 4 and 3 <= x <= 4):
                return shade(swim, 1 + R.uniform(-0.05, 0.05))
            if y >= 9:
                return shade(swim, 1 + R.uniform(-0.05, 0.05))
            if f == 'front' and y == 1 and x in (2, 5):
                return swim
            return shade(skin, 1 + R.uniform(-0.02, 0.02))
        if dress and y >= 5:
            return shade(dress, 1 + R.uniform(-0.05, 0.05))
        base = shirt
        if jacket:
            if f == 'front':
                # open jacket showing shirt and tie
                if 3 <= x <= 4:
                    if spec.get('tie') and y >= 1 and y < 9:
                        return hexc(spec['tie'])
                    if spec.get('bowtie') and y == 1:
                        return hexc(spec['bowtie'])
                    return shirt
                if x in (2, 5) and y < 4:
                    return shirt
                base = jacket
            else:
                base = jacket
        elif f == 'front':
            if spec.get('bowtie') and y == 1 and 2 <= x <= 5:
                return hexc(spec['bowtie'])
            if spec.get('tie') and 3 <= x <= 4 and 1 <= y < 9:
                return hexc(spec['tie'])
            if spec.get('stripe') and y in (4, 5):
                return hexc(spec['stripe'])
        if spec.get('belt') and y == 10:
            return hexc(spec['belt']) if not (f == 'front' and 3 <= x <= 4) else GOLD
        if dress and y == 4:
            return shade(dress, 0.85)
        if spec.get('sequins') and R.random() < 0.15:
            return shade(base, 1.5)
        return shade(base, 1 + R.uniform(-0.04, 0.04))
    paint(img, 'body', torso)

    def arm(f, x, y, w, h):
        sleeve = jacket if jacket else shirt
        if spec.get('bare_arms'):
            sleeve = None
        if spec.get('short_sleeves') and sleeve is not None:
            if y < 4:
                return shade(sleeve, 1 + R.uniform(-0.04, 0.04))
            sleeve = None
        if y >= 11 or f == 'bottom':
            return shade(skin, 0.95)
        if sleeve is None:
            if spec.get('gloves') and y >= 8:
                return hexc(spec['gloves'])
            return shade(skin, 1 + R.uniform(-0.02, 0.02))
        if jacket and y == 10 and f != 'top':
            return shirt
        return shade(sleeve, 1 + R.uniform(-0.04, 0.04))
    paint(img, 'rarm', arm)
    paint(img, 'larm', arm)

    def leg(f, x, y, w, h):
        if swim:
            if y < 1:
                return shade(swim, 1 + R.uniform(-0.05, 0.05))
            if y >= 10 or f == 'bottom':
                return shoes
            return shade(skin, 1 + R.uniform(-0.02, 0.02))
        if dress:
            if y < spec.get('dress_len', 9):
                return shade(dress, 1 + R.uniform(-0.05, 0.05))
            if y >= 10:
                return shoes
            return shade(skin, 0.95) if not spec.get('stockings') else hexc(spec['stockings'])
        if y >= 10 or f == 'bottom':
            return shade(shoes, 1 + R.uniform(-0.05, 0.05))
        if spec.get('shorts') and y >= 5:
            return shade(skin, 0.95)
        if spec.get('chaps') and f in ('front', 'right', 'left') and y >= 2:
            return shade(hexc(spec['chaps']), 1 + R.uniform(-0.05, 0.05))
        return shade(pants, 1 + R.uniform(-0.04, 0.04))
    paint(img, 'rleg', leg)
    paint(img, 'lleg', leg)

    # hats on the overlay layer
    hat = spec.get('hat')
    if hat:
        kind, col = hat[0], hat[1]
        col = hexc(col)

        def hatf(f, x, y, w, h):
            if kind == 'cowboy':
                if f == 'top':
                    return shade(col, 1.05)
                if f == 'bottom':
                    return None
                if y <= 1:
                    return shade(col, 1 + R.uniform(-0.05, 0.05))
                if y == 2:
                    return hexc(hat[2]) if len(hat) > 2 else shade(col, 0.6)
                return None
            if kind == 'top':
                if f in ('top',):
                    return shade(col, 1.1)
                if f == 'bottom':
                    return None
                if y <= 1:
                    return shade(col, 1 + R.uniform(-0.03, 0.03))
                if y == 2:
                    return RED
                return None
            if kind == 'cap':
                if f == 'top':
                    return col
                if f == 'front' and y <= 1:
                    return col
                if f in ('left', 'right', 'back') and y <= 1:
                    return col
                return None
            if kind == 'sunhat':
                if f == 'top':
                    return col
                if f != 'bottom' and y <= 1:
                    return hexc('d05080') if y == 1 else col
                return None
            if kind == 'feathers':
                if f == 'top':
                    return col if (x + y) % 2 == 0 else None
                if f == 'front' and y == 0:
                    return GOLD
                if f in ('front', 'back') and y == 0 and x % 2 == 0:
                    return col
                return None
            if kind == 'visor':
                if f == 'front' and y == 1:
                    return col
                if f in ('left', 'right') and y == 1:
                    return col
                return None
            if kind == 'sombrero':
                if f == 'top':
                    return shade(col, 1 + R.uniform(-0.05, 0.05))
                if f != 'bottom' and y <= 2:
                    return GOLD if y == 2 else shade(col, 1 + R.uniform(-0.05, 0.05))
                return None
            return None
        paint(img, 'hat', hatf)

    if spec.get('vest'):
        vest = hexc(spec['vest'])

        def vestf(f, x, y, w, h):
            if y > 9:
                return None
            if f == 'front':
                if 3 <= x <= 4 and y < 6:
                    return None
                if y in (5, 7) and x in (2, 5):
                    return GOLD
                return shade(vest, 1 + R.uniform(-0.04, 0.04))
            if f in ('back', 'left', 'right'):
                return shade(vest, 1 + R.uniform(-0.04, 0.04))
            return None
        paint(img, 'jacket', vestf)

    if spec.get('necklace'):
        c = hexc(spec['necklace'])
        fx, fy, fw, fh = faces('body')['front']
        for x in range(1, 7):
            img.putpixel((fx + x, fy + (1 if x in (1, 6) else 2)), c)

    if spec.get('glasses'):
        fx, fy, fw, fh = faces('hat')['front']
        for x in (1, 2, 5, 6):
            img.putpixel((fx + x, fy + 3), hexc(spec['glasses']))
        img.putpixel((fx + 3, fy + 3), hexc('202020'))
        img.putpixel((fx + 4, fy + 3), hexc('202020'))
    return img


SKINS = {
    # guests
    'guest_suit_navy': dict(skin='e8c09a', hair='2a1a10', shirt='f4f4f4', jacket='1f2d5a', pants='1f2d5a', tie='a01c28'),
    'guest_suit_grey': dict(skin='8a5a3a', hair='141010', shirt='e8e8ff', jacket='5a5e66', pants='4a4e56', tie='2a4a9a', beard=True),
    'guest_red_dress': dict(skin='f0caa8', hair='c8a040', long_hair=True, dress='c8182a', bare_arms=True, lips='c02040', necklace='f0e8a0', eyes='3a7a3a'),
    'guest_blue_dress': dict(skin='6a4028', hair='1a1010', long_hair=True, dress='2a4ac8', bare_arms=True, lips='a03050', necklace='e0e0e0'),
    'guest_tourist': dict(skin='f4c8a8', hair='a06a3a', shirt='3ac0c0', stripe='f0e040', short_sleeves=True, pants='e0d0a0', shorts=True, shoes='f0f0f0', hat=('cap', 'e03030'), glasses='202020'),
    'guest_tracksuit': dict(skin='c08860', hair='2a2020', shirt='6a20a0', stripe='f0f0f0', pants='6a20a0', shoes='f0f0f0'),
    'guest_gold_dress': dict(skin='d8a880', hair='5a2a10', long_hair=True, dress='e0b030', sequins=True, bare_arms=True, lips='b03040', gloves='f0f0f0'),
    'guest_tuxedo': dict(skin='f0d0b0', hair='6a6a6a', shirt='ffffff', jacket='141418', pants='141418', bowtie='141418', brows=True),
    'guest_high_roller': dict(skin='e0b090', hair='2a1a0a', shirt='202020', jacket='c8c8d0', pants='c8c8d0', tie='e0b030', glasses='101010', hat=('cowboy', 'f0f0f0', '202020')),
    'guest_casual': dict(skin='a06a40', hair='1a1410', shirt='4a8a3a', short_sleeves=True, pants='3a5a8a', shoes='6a3a1a'),
    'guest_grandma': dict(skin='f0d0b8', hair='e0e0e8', long_hair=False, dress='8a4a9a', dress_len=10, shirt='8a4a9a', necklace='ffffff', glasses='a08040'),
    'guest_sunhat': dict(skin='f8d8c0', hair='e0b070', long_hair=True, dress='f0f0e0', bare_arms=True, hat=('sunhat', 'f0e0a0'), glasses='3a2010'),
    'guest_rancher': dict(skin='c88a60', hair='4a2a14', shirt='a03a2a', pants='2a3a6a', shoes='5a3a1a', belt='4a2a10', hat=('cowboy', '8a5a2a')),
    'guest_prospector': dict(skin='d8a07a', hair='9a9a9a', beard=True, shirt='a08a5a', pants='5a4a3a', shoes='3a2a1a', hat=('cowboy', '5a4a3a')),
    'guest_green_gown': dict(skin='7a4a30', hair='0a0a0a', long_hair=True, dress='1a7a4a', bare_arms=True, lips='902040', necklace='f0d040'),
    'guest_leather': dict(skin='e8b898', hair='101010', shirt='202020', jacket='3a2a1a', pants='202a3a', glasses='101010'),
    # dealers and staff
    'dealer_vest': dict(skin='e0b48c', hair='2a1a10', shirt='ffffff', vest='141414', bowtie='a01020', pants='141414'),
    'dealer_red_vest': dict(skin='9a6a48', hair='141010', shirt='ffffff', vest='901828', bowtie='141414', pants='141414'),
    'dealer_western': dict(skin='e0a880', hair='5a3010', shirt='f0e8d8', vest='3a2a1a', bowtie='141414', pants='3a3030', hat=('visor', '2a8a3a')),
    'dealer_neon': dict(skin='c89070', hair='1a0a2a', shirt='202020', vest='c020a0', bowtie='20e0e0', pants='141414'),
    'bartender': dict(skin='e8c0a0', hair='8a3010', shirt='ffffff', vest='2a2a3a', tie='141414', pants='141414', beard=True),
    'cashier': dict(skin='f0caa8', hair='3a2010', long_hair=True, shirt='e8f0ff', vest='1a3a2a', pants='1a1a1a', glasses='a08040'),
    'security': dict(skin='5a3a28', hair='0a0a0a', shirt='1a1a1a', jacket='101014', pants='101014', glasses='050505'),
    # performers
    'singer': dict(skin='f0caa8', hair='a01818', long_hair=True, dress='e01860', sequins=True, bare_arms=True, lips='d02050', gloves='f0f0f0', necklace='f0f0f0'),
    'showgirl': dict(skin='e8b890', hair='f0c060', long_hair=True, dress='f0d040', dress_len=3, sequins=True, bare_arms=True, stockings='d8a880', lips='d02050', hat=('feathers', 'f070c0')),
    'pianist': dict(skin='c08a60', hair='202020', shirt='ffffff', jacket='0a0a10', pants='0a0a10', bowtie='0a0a10', beard=True),
    'magician': dict(skin='f0d0b0', hair='1a1a1a', shirt='ffffff', jacket='3a0a5a', pants='141414', bowtie='e0b030', hat=('top', '101010'), gloves='ffffff'),
    'fiddler': dict(skin='e0a880', hair='c87a30', beard=True, shirt='f0e0c0', vest='6a3a1a', pants='4a3a2a', hat=('cowboy', 'a07040')),
    'dancer': dict(skin='a06a48', hair='1a0a0a', long_hair=True, dress='20c0c0', dress_len=4, sequins=True, bare_arms=True, stockings='805038', lips='b03050'),
    'saxophonist': dict(skin='6a4430', hair='141010', shirt='e0b030', jacket='202020', pants='202020', glasses='101010', hat=('top', '202020')),
    'mariachi': dict(skin='c88a60', hair='1a1010', shirt='ffffff', jacket='141414', pants='141414', bowtie='c01828', belt='e0b030', hat=('sombrero', 'e0c080')),
}


def skins():
    for name, spec in SKINS.items():
        out(f'entity/npc/{name}.png', make_skin(spec))


def icon():
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([4, 4, 123, 123], fill=hexc('1a6a34'), outline=hexc('e8b730'), width=6)
    chip = chips().crop((16, 0, 32, 16)).resize((64, 64), Image.NEAREST)
    img.alpha_composite(chip, (14, 34))
    card = cards().crop((0, 0, 24, 32)).resize((48, 64), Image.NEAREST)
    d2 = ImageDraw.Draw(card)
    img.alpha_composite(card, (62, 28))
    sev = slot_symbols().crop((192, 0, 224, 32)).resize((40, 40), Image.NEAREST)
    img.alpha_composite(sev, (66, 40))
    out('../icon.png', img)


if __name__ == '__main__':
    blocks()
    gui()
    skins()
    icon()
    print('textures written to', os.path.abspath(ROOT))
