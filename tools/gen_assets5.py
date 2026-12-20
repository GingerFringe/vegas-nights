#!/usr/bin/env python3
"""Generates the CasinoCraft 2.4 assets: police and hospital skins, eight new faces for the crowd,
the go-go dancers' swimsuits, the squad car, and the hospital's medicine and food, plus their
models, item definitions and names.

Run from the repository root: python3 tools/gen_assets5.py
"""
import json
import os
import random
import sys

sys.path.insert(0, os.path.dirname(__file__))
import gen_textures as g  # noqa: E402
import gen_cars as cars  # noqa: E402
from gen_assets2 import art, outline, write_json, item_model, ASSETS  # noqa: E402

hexc, shade, out = g.hexc, g.shade, g.out
LANG = {}
R = random.Random(2400)


# ---------------------------------------------------------------- people

POLICE_SKINS = {
    # Navy uniform, black vest with a gold badge (necklace slot), cap.
    'goon_8': dict(skin='d8a880', hair='2a1a10', shirt='1a2238', pants='1a2238', vest='202022', belt='101010',
                   necklace='e8c040', shoes='101010', hat=('cap', '1a2238')),
    'goon_9': dict(skin='8a5a3a', hair='0a0a0a', long_hair=True, shirt='1a2238', pants='1a2238', vest='202022', belt='101010',
                   necklace='e8c040', shoes='101010', lips='8a4040', hat=('cap', '1a2238')),
}

NPC_SKINS = {
    # The hospital
    'doctor': dict(skin='e0b48c', hair='4a4a4a', shirt='a8c8e8', jacket='f4f4f4', tie='2a4a8a', pants='5a5a64',
                   necklace='3a3a3a', glasses='2a2a2a', shoes='2a1a10'),
    'nurse': dict(skin='c08a60', hair='2a1a10', long_hair=True, shirt='5ab8b0', short_sleeves=True, pants='5ab8b0',
                  lips='a05050', shoes='f4f4f4'),
    'pharmacist': dict(skin='f0d0b8', hair='8a5a2a', long_hair=True, shirt='6a3a8a', jacket='f4f4f4', pants='2a2a30',
                       glasses='2a2a2a', lips='b04060', shoes='2a2a2a'),
    'patient': dict(skin='e8c0a0', hair='6a4a2a', dress='b8d0e8', dress_len=5, short_sleeves=True, stockings='e8c0a0',
                    shoes='d8d8e0'),
    # Four women and four men for the crowd
    'guest_sundress': dict(skin='e8c0a0', hair='e0c070', long_hair=True, dress='f0d040', dress_len=3, bare_arms=True,
                           lips='d04060', shoes='c8a070', hat=('sunhat', 'f0e8c8')),
    'guest_jumpsuit': dict(skin='6a4028', hair='8a2a10', long_hair=True, shirt='1a1a22', pants='1a1a22', bare_arms=True,
                           belt='e8c040', necklace='e8c040', lips='a02040', shoes='1a1a22'),
    'guest_denim': dict(skin='f0d0b8', hair='f0e0a0', long_hair=True, shirt='f4f4f4', jacket='4a6a9a', pants='2a3a6a',
                        lips='c05060', shoes='f4f4f4'),
    'guest_purple_dress': dict(skin='c08a60', hair='1a1010', long_hair=True, dress='6a2a8a', dress_len=4, sequins=True,
                               bare_arms=True, stockings='c08a60', lips='d02060', necklace='d8d8e0', shoes='6a2a8a'),
    'guest_polo': dict(skin='e0b48c', hair='6a4a2a', shirt='2a7a4a', short_sleeves=True, pants='c8b088', belt='5a3a1a',
                       shoes='8a5a3a', glasses='1a1a1a'),
    'guest_blazer': dict(skin='8a5a3a', hair='0a0a0a', beard=True, shirt='f4f4f4', jacket='1e2a4a', pants='2a3a5a',
                         shoes='5a3a1a'),
    'guest_jersey': dict(skin='d8a880', hair='3a2414', shirt='c02030', stripe='f4f4f4', short_sleeves=True, pants='1a1a1a',
                         shorts=True, shoes='f4f4f4', hat=('cap', 'c02030')),
    'guest_flannel': dict(skin='e8c0a0', hair='8a4a1a', beard=True, shirt='a02020', stripe='1a1a1a', pants='3a4a6a',
                          shoes='6a4a2a'),
    # Go-go dancers in the same swimsuit style as the lounge dancers
    'go_go_dancer': dict(skin='c08a60', hair='f0f0f0', long_hair=True, swimsuit='20e0e0', bare_arms=True, lips='d02060',
                         shoes='20e0e0', necklace='f0f0f0'),
}


def people():
    for name, spec in POLICE_SKINS.items():
        out(f'entity/boss/{name}.png', g.make_skin(spec))
    for name, spec in NPC_SKINS.items():
        out(f'entity/npc/{name}.png', g.make_skin(spec))
    LANG['entity.casinocraft.goon'] = 'Gangster'


# ---------------------------------------------------------------- squad car

def police_car():
    rnd = random.Random(9)
    img = cars.car_texture((236, 236, 240), rnd)
    px = img.load()
    black = (22, 22, 26)
    # Black hood, trunk and lower doors: the classic two-tone.
    for name, x, y, w, h in cars.box_faces(0, 0, 28, 8, 60):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                if px[xx, yy][3] == 0:
                    continue
                if name in ('west', 'east'):
                    edge = xx - x < 14 or xx - x >= w - 14  # front and back quarters
                    if edge or yy - y >= h - 4:
                        px[xx, yy] = black
                    if not edge and yy - y == 3 and (xx - x) % 6 < 4:
                        px[xx, yy] = (30, 60, 150)  # a blue stripe along the doors
                elif name in ('front', 'back'):
                    if yy - y >= 5:
                        px[xx, yy] = black
                else:
                    along = yy - y
                    if along < 16 or along >= h - 12:
                        px[xx, yy] = black
    # Light bar across the roof: red on one side, blue on the other.
    for name, x, y, w, h in cars.box_faces(0, 70, 26, 1, 23):
        if name != 'top':
            continue
        for yy in range(y + 9, y + 13):
            for xx in range(x + 2, x + w - 2):
                px[xx, yy] = (230, 30, 30) if xx < x + w // 2 else (40, 70, 240)
    out('entity/car/police.png', img)
    LANG['item.casinocraft.car_police'] = 'Police Car'


# ---------------------------------------------------------------- hospital items

ITEMS = {
    'bandage': ('Bandage', [
        '................',
        '................',
        '.....wwwwww.....',
        '....wWWWWWWw....',
        '...wWWWWWWWWw...',
        '...wWWWrrWWWw...',
        '...wWWrrrrWWw...',
        '...wWWWrrWWWw...',
        '...wWWWWWWWWw...',
        '....wWWWWWWwwww.',
        '.....wwwwwwWWWw.',
        '..........wWWWw.',
        '...........www..',
        '................',
        '................',
        '................'], {'w': 'b8b0a0', 'W': 'f0ece0', 'r': 'd02020'}),
    'first_aid_kit': ('First Aid Kit', [
        '................',
        '......kkkk......',
        '.....k....k.....',
        '..RRRRRRRRRRRR..',
        '..RrrrrrrrrrrR..',
        '..RrrrrWWrrrrR..',
        '..RrrrrWWrrrrR..',
        '..RrrWWWWWWrrR..',
        '..RrrWWWWWWrrR..',
        '..RrrrrWWrrrrR..',
        '..RrrrrWWrrrrR..',
        '..RrrrrrrrrrrR..',
        '..RRRRRRRRRRRR..',
        '................',
        '................',
        '................'], {'k': '3a3a3a', 'R': '8a1010', 'r': 'd02a2a', 'W': 'f4f4f4'}),
    'iv_drip': ('IV Drip', [
        '......kkkk......',
        '.....k....k.....',
        '....cCCCCCCc....',
        '....cBBBBBBc....',
        '....cBbBBBBc....',
        '....cBbBBBBc....',
        '....cBBBBBBc....',
        '....cBBBBBBc....',
        '.....cBBBBc.....',
        '......cccc......',
        '.......tt.......',
        '.......t........',
        '........t.......',
        '........t.......',
        '.......t........',
        '................'], {'k': '8a8e96', 'c': 'a8b0b8', 'C': 'e8f0f4', 'B': 'f0d040', 'b': 'fff0a0', 't': 'c8d0d8'}),
    'painkillers': ('Painkillers', [
        '................',
        '.....kkkkkk.....',
        '.....KKKKKK.....',
        '....oOOOOOOo....',
        '....oOOOOOOo....',
        '....oWWWWWWo....',
        '....oWrWWrWo....',
        '....oWWWWWWo....',
        '....oWrWWrWo....',
        '....oWWWWWWo....',
        '....oOOOOOOo....',
        '....oOOOOOOo....',
        '.....oooooo.....',
        '................',
        '..........pp....',
        '..........pp....'], {'k': 'f4f4f4', 'K': 'd0d0d0', 'o': 'a05010', 'O': 'e08a30', 'W': 'f4f4f4', 'r': 'd02020',
                               'p': 'f4f4f4'}),
    'adrenaline_shot': ('Adrenaline Shot', [
        '................',
        '..............k.',
        '.............k..',
        '............s...',
        '...........s....',
        '..........cc....',
        '.........cRRc...',
        '........cRRc....',
        '.......cRRc.....',
        '......cRRc......',
        '.....cRRc.......',
        '....cccc........',
        '...kk...........',
        '..kk............',
        '.kk.............',
        '................'], {'k': '6a6e76', 's': 'c8d0d8', 'c': 'a8b0b8', 'R': 'e03030'}),
    'antidote': ('Antidote', [
        '................',
        '.......kk.......',
        '.......cc.......',
        '......cGGc......',
        '.....cGGGGc.....',
        '....cGGGGGGc....',
        '....cGgGGGGc....',
        '....cGgGGGGc....',
        '....cWWWWWWc....',
        '....cWrrrrWc....',
        '....cWWWWWWc....',
        '....cGGGGGGc....',
        '.....cccccc.....',
        '................',
        '................',
        '................'], {'k': '6a4a2a', 'c': '8aa0a8', 'G': '40c060', 'g': '90f0a0', 'W': 'f4f4f4', 'r': '2a2a2a'}),
    'eye_drops': ('Eye Drops', [
        '................',
        '.......k........',
        '.......k........',
        '......kkk.......',
        '......WWW.......',
        '.....WBBBW......',
        '.....WBBBW......',
        '.....WbBBW......',
        '.....WBBBW......',
        '.....WBBBW......',
        '.....WWWWW......',
        '................',
        '.........b......',
        '.........B......',
        '................',
        '................'], {'k': 'f4f4f4', 'W': 'd8dce4', 'B': '4a8ae0', 'b': 'a0c8ff'}),
    'burn_gel': ('Burn Gel', [
        '................',
        '................',
        '..........kk....',
        '.........kOOk...',
        '........kOOOOk..',
        '.......kOOOOk...',
        '......kWWWWk....',
        '.....kWrrWk.....',
        '....kWWrrk......',
        '...kOOOOk.......',
        '..kOOOOk........',
        '...kkkk.........',
        '................',
        '................',
        '................',
        '................'], {'k': '3a3a3a', 'O': 'e88a20', 'W': 'f4f4f4', 'r': 'd02020'}),
    'jello_cup': ('Jello Cup', [
        '................',
        '................',
        '................',
        '................',
        '.....rrrrrr.....',
        '....rRRRRRRr....',
        '...rRRRRRRRRr...',
        '...cRRRRRRRRc...',
        '...cRRpRRRRRc...',
        '....cRRRRRRc....',
        '....cRRRRRRc....',
        '.....cccccc.....',
        '................',
        '................',
        '................',
        '................'], {'r': 'f04040', 'R': 'd01828', 'p': 'ff9090', 'c': 'e0e4ec'}),
    'chicken_soup': ('Chicken Soup', [
        '................',
        '.....s...s......',
        '......s...s.....',
        '.....s...s......',
        '................',
        '..wwwwwwwwwwww..',
        '..wYYYYYYYYYYw..',
        '..wYcYYoYYcYYw..',
        '..wYYYgYYYYoYw..',
        '...wYYYYcYYYw...',
        '...WwwwwwwwwW...',
        '....WWWWWWWW....',
        '.....WWWWWW.....',
        '................',
        '................',
        '................'], {'s': 'd8d8e0', 'w': 'c8c0b0', 'W': 'f0ece0', 'Y': 'e8c050', 'c': 'f4e8c0', 'o': 'e07020',
                               'g': '40a040'}),
}


def hospital_items():
    for name, (label, rows, pal) in ITEMS.items():
        img = art(rows, {k: hexc(v) for k, v in pal.items()})
        out(f'item/{name}.png', outline(img))
        item_model(name)
        LANG[f'item.casinocraft.{name}'] = label


STEPS = [people, police_car, hospital_items]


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
