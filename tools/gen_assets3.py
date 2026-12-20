#!/usr/bin/env python3
"""Generates the CasinoCraft 2.2 assets: cash, the velvet rope, racing terminals, boss and
strip NPC skins, plus their models, item definitions, blockstates and names.

Run from the repository root: python3 tools/gen_assets3.py
"""
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import gen_textures as g  # noqa: E402
from gen_assets2 import art, canvas, outline, write_json, item_model, ASSETS  # noqa: E402

hexc, shade, out = g.hexc, g.shade, g.out
LANG = {}


# ---------------------------------------------------------------- cash

def bill(main, accent, digits):
    """A single banknote seen at an angle, with its value stripe."""
    img = canvas()
    px = img.load()
    m, a = hexc(main), hexc(accent)
    for y in range(4, 12):
        for x in range(1, 15):
            c = shade(m, 1.0 + 0.04 * ((x + y) % 3) - 0.02 * (y - 4))
            if y in (4, 11) or x in (1, 14):
                c = shade(m, 0.7)
            px[x, y] = c
    # portrait oval and corner values
    for y in range(6, 10):
        for x in range(6, 10):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 < 4.5:
                px[x, y] = shade(m, 0.6)
    for x, y in ((2, 5), (3, 5), (12, 10), (13, 10)):
        px[x, y] = a
    for i in range(digits):
        px[11 + (i % 3), 5 + i // 3] = a
        px[2 + (i % 3), 10 - i // 3] = a
    return outline(img, '1e2a18')


def bundle(main, band, layers):
    """A stack of bills with a paper band."""
    img = canvas()
    px = img.load()
    m, b = hexc(main), hexc(band)
    for layer in range(layers):
        oy = 9 - layer * 2
        ox = 1 + layer % 2
        for y in range(oy, oy + 5):
            for x in range(ox, ox + 13):
                c = shade(m, 0.95 + 0.03 * ((x + y) % 2))
                if y == oy:
                    c = shade(m, 1.15)
                if y == oy + 4 or x in (ox, ox + 12):
                    c = shade(m, 0.65)
                px[x, y] = c
        for y in range(oy, oy + 5):
            for x in range(ox + 5, ox + 8):
                px[x, y] = shade(b, 1.1 if y == oy else 0.9)
    return outline(img, '18220f')


CASH = {
    1: ('7aa86a', 'e8e8d0', 1),
    5: ('6a9a7a', 'c8a0d8', 1),
    10: ('8aa860', 'f0c050', 2),
    20: ('5a9a6a', 'f08040', 2),
    50: ('6a8aa0', 'f0d040', 2),
    100: ('4a8a5a', '60c8f0', 3),
}


def cash_assets():
    for v, (m, a, d) in CASH.items():
        out(f'item/cash_{v}.png', bill(m, a, d))
        item_model(f'cash_{v}')
        LANG[f'item.casinocraft.cash_{v}'] = f'${v} Bill'
    out('item/cash_1000.png', bundle('4a8a5a', 'e8d070', 2))
    item_model('cash_1000')
    LANG['item.casinocraft.cash_1000'] = '$1,000 Bundle'
    out('item/cash_10000.png', bundle('3a7a4a', 'c84040', 4))
    item_model('cash_10000')
    LANG['item.casinocraft.cash_10000'] = '$10,000 Stack'


# ---------------------------------------------------------------- velvet rope

def velvet_rope():
    tex = canvas()
    px = tex.load()
    gold, red = hexc('e8b730'), hexc('a01828')
    for y in range(16):
        for x in range(8):
            px[x, y] = shade(gold, 0.8 + 0.06 * (x % 3))
        for x in range(8, 16):
            px[x, y] = shade(red, 0.85 + 0.1 * ((x + y) % 3 == 0))
    out('block/velvet_rope.png', tex)

    def cube(f, t, uv):
        return {'from': f, 'to': t, 'faces': {d: {'texture': '#t', 'uv': uv} for d in ('north', 'south', 'east', 'west', 'up', 'down')}}

    post = [0, 0, 8, 16]
    rope = [8, 0, 16, 16]
    elements = [
        cube([0, 0, 6], [3, 15, 9], post), cube([-0.5, 15, 5.5], [3.5, 16, 9.5], post),
        cube([13, 0, 6], [16, 15, 9], post), cube([12.5, 15, 5.5], [16.5, 16, 9.5], post),
        cube([-1, 0, 4], [4, 1, 11], post), cube([12, 0, 4], [17, 1, 11], post),
        cube([3, 11, 7], [6, 12.5, 8.5], rope), cube([5, 10, 7], [8, 11.5, 8.5], rope),
        cube([8, 10, 7], [11, 11.5, 8.5], rope), cube([10, 11, 7], [13, 12.5, 8.5], rope),
    ]
    model = {'parent': 'minecraft:block/block', 'textures': {'particle': 'casinocraft:block/velvet_rope', 't': 'casinocraft:block/velvet_rope'},
             'elements': elements}
    write_json(os.path.join(ASSETS, 'models', 'block', 'velvet_rope.json'), model)
    # FACING points into the room; the rope runs across it.
    variants = {}
    for facing, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        v = {'model': 'casinocraft:block/velvet_rope'}
        if rot:
            v['y'] = rot
        variants[f'facing={facing}'] = v
    write_json(os.path.join(ASSETS, 'blockstates', 'velvet_rope.json'), {'variants': variants})
    write_json(os.path.join(ASSETS, 'items', 'velvet_rope.json'), {'model': {'type': 'minecraft:model', 'model': 'casinocraft:block/velvet_rope'}})
    LANG['block.casinocraft.velvet_rope'] = 'High Limit Velvet Rope'


# ---------------------------------------------------------------- racing terminals

def race_front(track, runner_colors, frame):
    img = Image.new('RGBA', (16, 16), hexc(frame))
    px = img.load()
    for y in range(2, 11):
        for x in range(2, 14):
            px[x, y] = shade(hexc(track), 0.95 + 0.05 * ((x + y) % 2))
    for y in (2, 10):
        for x in range(2, 14):
            px[x, y] = hexc('f0f0f0')
    for i, c in enumerate(runner_colors):
        x = 3 + (i * 3) % 9
        px[x, 3 + i] = hexc(c)
        px[x + 1, 3 + i] = hexc(c)
    for x in range(12, 14):
        for y in range(3, 10):
            px[x, y] = hexc('f0f0f0') if (x + y) % 2 else hexc('202020')
    # buttons
    for x in range(3, 13, 3):
        px[x, 13] = hexc('e8b730')
        px[x + 1, 13] = hexc('e8b730')
    return img


def race_side(base, stripe):
    img = Image.new('RGBA', (16, 16), hexc(base))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = shade(hexc(base), 0.9 + 0.05 * ((x * 7 + y * 3) % 3))
        px[7, y] = hexc(stripe)
        px[8, y] = hexc(stripe)
    return img


RUNNERS = ['e03030', '3060e0', 'f0f0f0', 'f0d040', '30a040', '202020', 'e070c0']


def racing_terminals():
    keno = json.load(open(os.path.join(ASSETS, 'models', 'block', 'keno.json')))
    blockstate = json.load(open(os.path.join(ASSETS, 'blockstates', 'keno.json')))
    for name, label, track, frame, side, stripe in (
            ('horse_racing', 'Horse Racing Terminal', '6a9a3a', '5a3418', '6a4020', 'e8b730'),
            ('car_racing', 'Race Car Terminal', '505058', '202024', '303038', 'e02828')):
        out(f'block/{name}_front.png', race_front(track, RUNNERS, frame))
        out(f'block/{name}_side.png', race_side(side, stripe))
        model = json.loads(json.dumps(keno))
        model['textures'] = {'particle': f'casinocraft:block/{name}_side', 'front': f'casinocraft:block/{name}_front',
                             'side': f'casinocraft:block/{name}_side', 'top': 'casinocraft:block/machine_top'}
        write_json(os.path.join(ASSETS, 'models', 'block', name + '.json'), model)
        bs = json.loads(json.dumps(blockstate).replace('casinocraft:block/keno', f'casinocraft:block/{name}'))
        write_json(os.path.join(ASSETS, 'blockstates', name + '.json'), bs)
        write_json(os.path.join(ASSETS, 'items', name + '.json'), {'model': {'type': 'minecraft:model', 'model': f'casinocraft:block/{name}'}})
        LANG[f'block.casinocraft.{name}'] = label
    out('gui/horse_racing.png', g.gui_panel('2e4a22', 'e8b730'))
    out('gui/car_racing.png', g.gui_panel('26262c', 'e02828'))


# ---------------------------------------------------------------- 2.2 skins, chips

from gen_assets2 import SKINS2, chip, CHIP_COLORS  # noqa: E402

BOSS_SKINS = {
    # Jose's skin (128x64, with his belly) comes from gen_assets4.py
    'goon_0': dict(skin='e0b48c', hair='1a1410', shirt='1a1a1a', jacket='26262c', pants='26262c', tie='101010', glasses='050505'),
    'goon_1': dict(skin='7a4a30', hair='0a0a0a', shirt='e8e8e8', jacket='1a1a1e', pants='1a1a1e', tie='8a1010', glasses='050505'),
    'goon_2': dict(skin='c89070', hair='2a1a10', beard=True, shirt='303030', vest='141414', pants='1a1a1a', glasses='050505', hat=('cap', '141414')),
}

STRIP_SKINS = {
    'beggar': dict(skin='c89878', hair='6a6058', beard=True, shirt='6a5a40', jacket='4a4030', pants='4a4a3a', shoes='3a3028'),
    'busker': dict(skin='d8a880', hair='8a5020', long_hair=True, shirt='c04020', short_sleeves=True, pants='2a3a6a', shoes='5a3a1a', hat=('cap', '303030')),
    'mime': dict(skin='f4f4f4', hair='101010', eyes='101010', shirt='f4f4f4', stripe='101010', pants='101010', shoes='101010', gloves='ffffff', lips='c01020', hat=('cap', '101010')),
    'juggler': dict(skin='e8c0a0', hair='d06020', shirt='e0c020', stripe='d02020', pants='3040c0', shoes='d02020', hat=('top', '3040c0')),
    'henchman': dict(skin='a87050', hair='0a0a0a', shirt='101010', jacket='1a1a1e', pants='1a1a1e', tie='e8c040', glasses='050505'),
    'maid': dict(skin='f0d0b0', hair='3a2414', long_hair=True, dress='202028', dress_len=6, shirt='ffffff', stockings='f0f0f0', shoes='101010'),
    'guest_robe': dict(skin='e8c0a0', hair='5a3a1a', shirt='f4f4f4', jacket='f4f4f4', pants='f4f4f4', shoes='f0f0f0', belt='e0e0e0'),
    'guest_hoodie': dict(skin='8a5a3a', hair='0a0a0a', shirt='5a5a64', jacket='3a3a44', pants='2a3a5a', shoes='f0f0f0', hat=('cap', '5a5a64')),
    'guest_tanktop': dict(skin='e0b090', hair='8a6a3a', shirt='f4f4f4', bare_arms=True, pants='3a5a8a', shoes='6a4a2a', hat=('cap', '204080')),
}

BIG_CHIPS = {1000: ('e8c0d8', '7a2060'), 5000: ('8a2020', 'e8b730'), 25000: ('e8c030', '1a1a1a')}


def skins_and_chips():
    for name, spec in BOSS_SKINS.items():
        out(f'entity/boss/{name}.png', g.make_skin(spec))
    for name, spec in STRIP_SKINS.items():
        out(f'entity/npc/{name}.png', g.make_skin(spec))
    for name in ('lounge_dancer_red', 'lounge_dancer_black', 'lounge_dancer_silver'):
        out(f'entity/npc/{name}.png', g.make_skin(SKINS2[name]))
    LANG['entity.casinocraft.jose'] = 'Jose'
    LANG['entity.casinocraft.goon'] = 'Goon'
    for v, colors in BIG_CHIPS.items():
        CHIP_COLORS[v] = colors
        out(f'item/chip_{v}.png', chip(v))
        item_model(f'chip_{v}')
        LANG[f'item.casinocraft.chip_{v}'] = f'${v:,} Casino Chip'


EXTRA_STEPS = [skins_and_chips]


# ---------------------------------------------------------------- elevator, store sign

def elevator_and_sign():
    tex = canvas()
    px = tex.load()
    steel, dark, gold = hexc('a8acb4'), hexc('5a5e66'), hexc('e8b730')
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            px[x, y] = dark if edge else shade(steel, 0.9 + 0.1 * ((x + y) % 2))
    for i in range(4):  # up and down arrows
        for x in range(7 - i, 9 + i):
            px[x, 3 + i] = gold
            px[x, 12 - i] = gold
    out('block/elevator.png', tex)
    side = canvas()
    sp = side.load()
    for y in range(16):
        for x in range(16):
            sp[x, y] = dark if x in (0, 15) or y in (0, 15) else shade(steel, 0.8 + 0.05 * (y % 3))
    out('block/elevator_side.png', side)
    write_json(os.path.join(ASSETS, 'models', 'block', 'elevator.json'), {
        'parent': 'minecraft:block/cube_bottom_top',
        'textures': {'top': 'casinocraft:block/elevator', 'bottom': 'casinocraft:block/elevator_side', 'side': 'casinocraft:block/elevator_side'}})
    write_json(os.path.join(ASSETS, 'blockstates', 'elevator.json'), {'variants': {'': {'model': 'casinocraft:block/elevator'}}})
    write_json(os.path.join(ASSETS, 'items', 'elevator.json'), {'model': {'type': 'minecraft:model', 'model': 'casinocraft:block/elevator'}})
    LANG['block.casinocraft.elevator'] = 'Elevator'

    board = canvas()
    bp = board.load()
    for y in range(16):
        for x in range(16):
            bp[x, y] = shade(hexc('16141c'), 0.95 + 0.05 * ((x * 3 + y) % 2))
    for x in range(16):
        bp[x, 0] = gold
        bp[x, 15] = gold
    out('block/store_sign.png', board)
    rim = canvas()
    rp = rim.load()
    for y in range(16):
        for x in range(16):
            rp[x, y] = shade(gold, 0.8 + 0.1 * (y % 2))
    out('block/store_sign_rim.png', rim)
    # board against the north side of the block, text faces south (FACING=south is the unrotated model)
    faces = {d: {'texture': '#rim'} for d in ('north', 'east', 'west', 'up', 'down')}
    faces['south'] = {'texture': '#board'}
    write_json(os.path.join(ASSETS, 'models', 'block', 'store_sign.json'), {
        'parent': 'minecraft:block/block',
        'textures': {'particle': 'casinocraft:block/store_sign', 'board': 'casinocraft:block/store_sign', 'rim': 'casinocraft:block/store_sign_rim'},
        'elements': [{'from': [0, 0, 0], 'to': [16, 16, 3], 'faces': faces}]})
    variants = {}
    for facing, rot in (('south', 0), ('west', 90), ('north', 180), ('east', 270)):
        v = {'model': 'casinocraft:block/store_sign'}
        if rot:
            v['y'] = rot
        variants[f'facing={facing}'] = v
    write_json(os.path.join(ASSETS, 'blockstates', 'store_sign.json'), {'variants': variants})
    write_json(os.path.join(ASSETS, 'items', 'store_sign.json'), {'model': {'type': 'minecraft:model', 'model': 'casinocraft:block/store_sign'}})
    LANG['block.casinocraft.store_sign'] = 'Store Sign'


EXTRA_STEPS.append(elevator_and_sign)


def main():
    cash_assets()
    velvet_rope()
    racing_terminals()
    extra = globals().get('EXTRA_STEPS', [])
    for f in extra:
        f()
    lang_path = os.path.join(ASSETS, 'lang', 'en_us.json')
    lang = json.load(open(lang_path))
    lang.update(LANG)
    write_json(lang_path, lang)
    print('wrote', len(LANG), 'names')


if __name__ == '__main__':
    main()
