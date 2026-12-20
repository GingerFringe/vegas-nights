#!/usr/bin/env python3
"""Generates the CasinoCraft 2.3 assets: Jose's new look, the heist gear, the loan shark and
security skins, and the scratch-off ticket, plus their models, item definitions and names.

Run from the repository root: python3 tools/gen_assets4.py
"""
import json
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import gen_textures as g  # noqa: E402
from gen_assets2 import canvas, outline, write_json, item_model, ASSETS  # noqa: E402

hexc, shade, out = g.hexc, g.shade, g.out
LANG = {}
R = random.Random(2300)
CLEAR = (0, 0, 0, 0)


def faces_at(u, v, w, h, d):
    return {
        'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d),
        'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
        'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h),
    }


def paint_box(img, box, fn):
    for face, (fx, fy, fw, fh) in faces_at(*box).items():
        for y in range(fh):
            for x in range(fw):
                c = fn(face, x, y, fw, fh)
                if c is not None:
                    img.putpixel((fx + x, fy + y), c)


# ---------------------------------------------------------------- Jose

def jose_skin():
    """A scruffy, wild-eyed Jose: messy hair, stubble, a crooked grin, a stained T-shirt that
    rides up over his beer belly, ripped jeans. 128x64: the usual player skin on the left half,
    the belly on the right."""
    skin, hair, eyes = hexc('b07850'), hexc('1a120c'), hexc('3a2414')
    shirt, stain = hexc('e2dac6'), hexc('b8a070')
    jeans, belt, shoes = hexc('3d5f8f'), hexc('4a2a14'), hexc('3a3a3a')
    base = g.make_skin(dict(skin='b07850', hair='1a120c', eyes='3a2414', shirt='e2dac6', short_sleeves=True,
                            pants='3d5f8f', shoes='3a3a3a', necklace='e8c040'))
    img = Image.new('RGBA', (128, 64), CLEAR)
    img.paste(base, (0, 0))

    def sk(f=1.0, amt=0.02):
        return shade(skin, f + R.uniform(-amt, amt))

    def hr(f=1.0):
        return shade(hair, f + R.uniform(-0.08, 0.08))

    def tee():
        return shade(stain, 1 + R.uniform(-0.05, 0.05)) if R.random() < 0.07 else shade(shirt, 1 + R.uniform(-0.04, 0.04))

    def stubble(f=1.0):
        return hr(1.3) if R.random() < 0.55 else sk(f * 0.9)

    # Head: wild eyes (one brow cocked), bags under them, stubble and a gap-toothed grin
    def head(f, x, y, w, h):
        if f == 'top':
            return hr()
        if f == 'bottom':
            return stubble()
        if f == 'back':
            return hr() if y < 6 else sk(0.95)
        if f in ('left', 'right'):
            if y < 3:
                return hr()
            front_edge = x >= 5 if f == 'left' else x <= 2
            if y >= 5 and front_edge:
                return stubble()
            return sk()
        if y == 0:
            return hr()
        if y == 1:
            return hr() if R.random() < 0.7 or x in (5, 6) else sk()
        if y == 2:
            return hr(0.8) if x in (1, 2) else sk()
        if y == 3:
            return {1: hexc('f4e8e0'), 2: eyes, 5: hexc('f0d4cc'), 6: eyes}.get(x, sk(0.92) if x in (3, 4) else sk())
        if y == 4:
            return sk(0.85) if x in (1, 2, 5, 6, 3, 4) else sk()
        if y == 6:
            if x in (1, 6):
                return shade(skin, 0.55)
            if 2 <= x <= 5:
                return shade(skin, 0.4) if x == 4 else hexc('efe6d0')
        if y >= 5:
            return stubble()
        return sk()
    g.paint(img, 'head', head)

    # Hair overlay: tufts sticking out every which way
    def mop(f, x, y, w, h):
        if f == 'top':
            return hr() if R.random() < 0.85 else CLEAR
        if f == 'bottom':
            return CLEAR
        if f == 'front':
            if y == 0:
                return hr()
            if y == 1:
                return hr() if R.random() < 0.6 else CLEAR
            if y == 2 and x in (0, 3, 7):
                return hr()
            return CLEAR
        if f == 'back':
            if y < 5:
                return hr()
            return hr() if y < 7 and R.random() < 0.5 else CLEAR
        if y < 2:
            return hr()
        return hr() if y < 5 and R.random() < 0.45 else CLEAR
    g.paint(img, 'hat', mop)

    # T-shirt that stops short; the belly piece covers most of the front
    def torso(f, x, y, w, h):
        if y >= 11:
            return shade(jeans, 1 + R.uniform(-0.05, 0.05))
        if y == 10:
            return belt if not (f == 'front' and 3 <= x <= 4) else hexc('c8c8c8')
        if y == 9:
            return sk()
        if f == 'front' and (x, y) in ((5, 3), (6, 3), (5, 4), (2, 6)):
            return stain
        if f == 'front' and y == 1 and 2 <= x <= 5:
            return hexc('e8c040') if x in (2, 5) or y == 1 else tee()
        return tee()
    g.paint(img, 'body', torso)
    g.paint(img, 'jacket', lambda *a: CLEAR)

    def arm(f, x, y, w, h):
        if y < 4 and f != 'bottom':
            return tee()
        if y >= 11 or f == 'bottom':
            return sk(0.95)
        return shade(skin, 0.85) if R.random() < 0.03 else sk()
    for part in ('rarm', 'larm'):
        g.paint(img, part, arm)
    for part in ('rsleeve', 'lsleeve'):
        g.paint(img, part, lambda *a: CLEAR)

    def leg(f, x, y, w, h):
        if y >= 10 or f == 'bottom':
            return shade(shoes, 1 + R.uniform(-0.05, 0.05)) if y < 11 or f == 'bottom' else hexc('e8e8e8')
        if f == 'top':
            return shade(jeans, 0.9)
        if f == 'front' and y == 6 and x in (1, 2):
            return sk()  # a rip at the knee
        if f == 'front' and y in (5, 7) and x in (1, 2):
            return hexc('d8e0e8')  # frayed threads
        if f == 'front' and 4 <= y <= 7:
            return shade(jeans, 1.18 + R.uniform(-0.04, 0.04))  # worn knees
        return shade(jeans, 1 + R.uniform(-0.05, 0.05))
    g.paint(img, 'rleg', leg)
    g.paint(img, 'lleg', leg)
    for part in ('rpants', 'lpants'):
        g.paint(img, part, lambda *a: CLEAR)

    # The gut: shirt stretched over the top, a ragged hem, bare belly below with a navel
    hem = [1, 1, 0, 1, 0, 0, 1, 1]

    def gut(f, x, y, w, h):
        if f == 'top':
            return tee()
        if f == 'bottom':
            return sk(0.75)
        if f == 'back':
            return sk(0.8)
        if y <= 2:
            return shade(shirt, 1.06 - 0.03 * y + R.uniform(-0.03, 0.03)) if f == 'front' and R.random() > 0.08 else tee()
        if y == 3:
            return tee() if hem[x % len(hem)] else sk()
        if f == 'front' and y == 4 and x == 4:
            return shade(skin, 0.6)
        if f == 'front' and y == 5 and x in (3, 4):
            return hr(1.3)
        return sk(0.95 if y == 5 else 1.0)
    paint_box(img, (64, 0, 8, 6, 3), gut)

    def bulge(f, x, y, w, h):
        if f == 'top':
            return tee()
        if f == 'bottom':
            return sk(0.75)
        if y <= 1:
            return tee()
        if y == 2:
            return tee() if hem[(x + 1) % len(hem)] else sk()
        if f == 'front' and x == 3:
            return shade(skin, 0.6)
        return sk()
    paint_box(img, (64, 16, 6, 4, 1), bulge)
    out('entity/boss/jose.png', img)



# ---------------------------------------------------------------- guards, enforcers, the loan shark

GUARD_SKINS = {
    # Bank security: navy uniforms with a gold badge (the necklace slot), caps.
    'goon_3': dict(skin='d8a880', hair='2a1a10', shirt='1e2a4a', pants='1e2a4a', belt='101010', tie='101010',
                   necklace='e8c040', shoes='101010', hat=('cap', '1e2a4a')),
    'goon_4': dict(skin='6a4028', hair='0a0a0a', shirt='1e2a4a', pants='1e2a4a', belt='101010', tie='101010',
                   necklace='e8c040', shoes='101010', glasses='050505', hat=('cap', '1e2a4a')),
    # The loan shark's enforcers: tracksuits and leather.
    'goon_5': dict(skin='c89070', hair='1a1410', beard=True, shirt='202020', jacket='3a2414', pants='26262c', shoes='f0f0f0'),
    'goon_6': dict(skin='8a5a3a', hair='0a0a0a', shirt='e8e8e8', jacket='8a1414', stripe='f0f0f0', pants='8a1414', shoes='f0f0f0',
                   necklace='e8c040'),
    # The head of security: black suit, shades, an earpiece look.
    'goon_7': dict(skin='e0b48c', hair='3a3a3a', shirt='f0f0f0', jacket='101014', pants='101014', tie='101010',
                   glasses='050505', shoes='101010'),
}

NPC_SKINS = {
    'loan_shark': dict(skin='d8a880', hair='3a3a3a', beard=True, shirt='e8e0c8', jacket='4a2a5a', stripe='8a6a9a',
                       pants='4a2a5a', tie='e8c040', necklace='e8c040', shoes='2a1a10', hat=('top', '2a1a2a')),
}


def guard_skins():
    for name, spec in GUARD_SKINS.items():
        out(f'entity/boss/{name}.png', g.make_skin(spec))
    for name, spec in NPC_SKINS.items():
        out(f'entity/npc/{name}.png', g.make_skin(spec))
    LANG['entity.casinocraft.security_guard'] = 'Security Guard'


# ---------------------------------------------------------------- items

def items():
    # Scratch-off ticket: a gold card with a silver scratch area and a red 7.
    t = canvas()
    gold, gold_d, silver, red = hexc('e8c040'), hexc('9a7010'), hexc('c0c4cc'), hexc('d02020')
    for y in range(3, 14):
        for x in range(2, 14):
            t.putpixel((x, y), gold if y > 3 else shade(gold, 1.15))
    for y in range(8, 12):
        for x in range(3, 13):
            t.putpixel((x, y), shade(silver, 1 + ((x + y) % 3) * 0.05))
    for x, y in [(4, 5), (5, 5), (6, 5), (6, 6), (5, 7)]:
        t.putpixel((x, y), red)
    for x in range(8, 12):
        t.putpixel((x, 5), gold_d)
        t.putpixel((x, 6), gold_d) if x < 10 else None
    t.putpixel((9, 10), hexc('5a5e66'))
    t.putpixel((10, 9), hexc('5a5e66'))
    out('item/scratch_ticket.png', outline(t))
    item_model('scratch_ticket')
    LANG['item.casinocraft.scratch_ticket'] = 'Scratch-Off Ticket'

    # Vault keycard: a black card with a gold chip and a red stripe.
    k = canvas()
    for y in range(4, 12):
        for x in range(1, 15):
            k.putpixel((x, y), hexc('22242a') if y != 6 else hexc('b01818'))
    for y in range(8, 11):
        for x in range(3, 6):
            k.putpixel((x, y), gold if (x + y) % 2 else gold_d)
    for x in range(8, 13):
        k.putpixel((x, 9), hexc('8a8e96'))
    out('item/vault_keycard.png', outline(k))
    item_model('vault_keycard')
    LANG['item.casinocraft.vault_keycard'] = 'Vault Keycard'

    # Thermal drill: an orange body, steel bit, glowing tip.
    d = canvas()
    body, body_d, steel = hexc('e07020'), hexc('8a3a10'), hexc('a8acb4')
    for y in range(5, 10):
        for x in range(2, 9):
            d.putpixel((x, y), body if y < 9 else body_d)
    for y in range(9, 14):
        for x in range(4, 7):
            d.putpixel((x, y), hexc('2a2a2a'))
    for x in range(9, 14):
        d.putpixel((x, 7), steel)
        d.putpixel((x, 6 + (x % 2) * 2), shade(steel, 0.7))
    d.putpixel((14, 7), hexc('ffd040'))
    d.putpixel((15, 7), hexc('ff6020'))
    for x in range(3, 8):
        d.putpixel((x, 6), shade(body, 1.2))
    out('item/thermal_drill.png', outline(d))
    item_model('thermal_drill')
    LANG['item.casinocraft.thermal_drill'] = 'Thermal Drill'


# ---------------------------------------------------------------- screens

def scratch_symbols():
    """cherry, bell, bar, star, seven, diamond, crown: slot art plus a star and a crown."""
    slots = g.slot_symbols()
    img = Image.new('RGBA', (32 * 7, 32), CLEAR)
    for i, src in enumerate([1, 5, 4, None, 6, 7, None]):
        if src is not None:
            img.paste(slots.crop((src * 32, 0, src * 32 + 32, 32)), (i * 32, 0))
    from PIL import ImageDraw
    import math
    dr = ImageDraw.Draw(img)
    ox = 3 * 32
    pts = []
    for i in range(10):
        r = 14 if i % 2 == 0 else 6
        a = -math.pi / 2 + i * math.pi / 5
        pts.append((ox + 16 + r * math.cos(a), 17 + r * math.sin(a)))
    dr.polygon(pts, fill=hexc('ffd030'), outline=hexc('9a7010'))
    dr.line([(ox + 13, 10), (ox + 11, 16)], fill=hexc('fff4b0'))
    ox = 6 * 32
    dr.polygon([(ox + 4, 24), (ox + 4, 10), (ox + 10, 16), (ox + 16, 6), (ox + 22, 16), (ox + 28, 10), (ox + 28, 24)],
               fill=hexc('e8b730'), outline=hexc('8a6010'))
    dr.rectangle([ox + 4, 24, ox + 28, 27], fill=hexc('c08a18'), outline=hexc('8a6010'))
    for cx, col in [(10, 'd02020'), (16, '2060e0'), (22, 'd02020')]:
        dr.ellipse([ox + cx - 2, 19, ox + cx + 2, 23], fill=hexc(col))
    for cx in (4, 16, 28):
        dr.ellipse([ox + cx - 2, (6 if cx == 16 else 10) - 2, ox + cx + 2, (6 if cx == 16 else 10) + 2], fill=hexc('fff0a0'))
    return img


def screens():
    out('gui/scratch.png', g.gui_panel('6a1830', 'e8c040'))
    out('gui/scratch_symbols.png', scratch_symbols())
    out('gui/loan_shark.png', g.gui_panel('1e1a2a', '8a6a9a'))
    out('gui/vault.png', g.gui_panel('22262e', 'b01818'))


# ---------------------------------------------------------------- vault door block

def vault_door():
    steel, dark, light = hexc('7a7e88'), hexc('3a3e46'), hexc('b8bcc4')
    for half in ('bottom', 'top'):
        t = canvas()
        for y in range(16):
            for x in range(16):
                c = shade(steel, 1 + R.uniform(-0.04, 0.04))
                if x in (0, 15) or (half == 'top' and y == 0) or (half == 'bottom' and y == 15):
                    c = dark
                elif x in (1, 14) or (half == 'top' and y == 1) or (half == 'bottom' and y == 14):
                    c = light
                t.putpixel((x, y), c)
        if half == 'bottom':
            # The wheel's lower half and the bolts.
            for y in range(0, 6):
                for x in range(4, 12):
                    if (x - 7.5) ** 2 + (y + 0.5) ** 2 <= 20:
                        t.putpixel((x, y), dark if (x - 7.5) ** 2 + (y + 0.5) ** 2 > 12 else hexc('c8a030'))
            for x in (3, 12):
                t.putpixel((x, 11), light)
                t.putpixel((x, 12), dark)
        else:
            for y in range(10, 16):
                for x in range(4, 12):
                    if (x - 7.5) ** 2 + (y - 15.5) ** 2 <= 20:
                        t.putpixel((x, y), dark if (x - 7.5) ** 2 + (y - 15.5) ** 2 > 12 else hexc('c8a030'))
            for x in (3, 12):
                t.putpixel((x, 3), light)
                t.putpixel((x, 4), dark)
            for x in range(6, 10):
                t.putpixel((x, 6), hexc('d02020'))
        out(f'block/vault_door_{half}.png', t)
    side = canvas()
    for y in range(16):
        for x in range(16):
            side.putpixel((x, y), shade(dark, 1 + R.uniform(-0.05, 0.05)))
    out('block/vault_door_side.png', side)
    for half in ('bottom', 'top'):
        write_json(os.path.join(ASSETS, 'models', 'block', f'vault_door_{half}.json'), {
            'parent': 'minecraft:block/orientable',
            'textures': {'front': f'casinocraft:block/vault_door_{half}', 'side': 'casinocraft:block/vault_door_side',
                         'top': 'casinocraft:block/vault_door_side'}})
    variants = {}
    for facing, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for half in ('lower', 'upper'):
            v = {'model': f'casinocraft:block/vault_door_{"bottom" if half == "lower" else "top"}'}
            if rot:
                v['y'] = rot
            variants[f'facing={facing},half={half}'] = v
    write_json(os.path.join(ASSETS, 'blockstates', 'vault_door.json'), {'variants': variants})
    write_json(os.path.join(ASSETS, 'items', 'vault_door.json'),
               {'model': {'type': 'minecraft:model', 'model': 'casinocraft:block/vault_door_bottom'}})
    LANG['block.casinocraft.vault_door'] = 'Bank Vault Door'


STEPS = [jose_skin, guard_skins, items, screens, vault_door]


def main():
    for f in STEPS:
        f()
    lang_path = os.path.join(ASSETS, 'lang', 'en_us.json')
    lang = json.load(open(lang_path))
    lang.update(LANG)
    write_json(lang_path, lang)
    print('wrote', len(LANG), 'names')


if __name__ == '__main__':
    main()
