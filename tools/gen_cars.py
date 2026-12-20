"""Textures, item models and names for CasinoCraft's drivable cars.

The car model (CarModel.java) gives each part its own patch of a 256x128 texture; this paints
those patches. Run from the repository root or the tools folder: python3 tools/gen_cars.py
"""
import json
import os
import random

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'casinocraft')

COLORS = {
    'red': ('Red', (196, 30, 40)),
    'blue': ('Blue', (30, 80, 190)),
    'black': ('Black', (34, 34, 40)),
    'white': ('White', (226, 228, 232)),
    'yellow': ('Taxi Yellow', (242, 190, 20)),
    'pink': ('Pink', (236, 104, 170)),
}


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


def fill(img, x0, y0, w, h, color, noise=0.0, rnd=None):
    px = img.load()
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            f = 1.0 + (rnd.uniform(-noise, noise) if rnd and noise else 0)
            px[x, y] = shade(color, f) + (255,)


def box_faces(u, v, w, h, d):
    """The six face rectangles of a model box's UV layout: (name, x, y, width, height)."""
    return [('bottom', u + d, v, w, d), ('top', u + d + w, v, w, d),
            ('west', u, v + d, d, h), ('front', u + d, v + d, w, h),
            ('east', u + d + w, v + d, d, h), ('back', u + 2 * d + w, v + d, w, h)]


def car_texture(base, rnd):
    img = Image.new('RGBA', (256, 128), (0, 0, 0, 0))
    dark, trim = shade(base, 0.72), shade(base, 0.55)
    chrome, glass, tire = (200, 204, 210), (44, 64, 84), (24, 24, 26)
    # Chassis 28x8x60 at (0, 0)
    for name, x, y, w, h in box_faces(0, 0, 28, 8, 60):
        fill(img, x, y, w, h, base, 0.04, rnd)
        d = ImageDraw.Draw(img)
        if name in ('west', 'east'):
            d.line([(x, y + h - 1), (x + w - 1, y + h - 1)], fill=trim)  # rocker panel
            d.line([(x, y + 2), (x + w - 1, y + 2)], fill=shade(base, 1.15))  # shoulder line highlight
            for dx in (w // 2 - 6, w // 2 + 8):
                d.line([(x + dx, y + 1), (x + dx, y + h - 2)], fill=dark)  # door seams
            hx = x + w // 2 + 3
            d.line([(hx, y + 4), (hx + 2, y + 4)], fill=chrome)  # door handle
        if name == 'front':
            d.rectangle([x + 8, y + 2, x + w - 9, y + 6], fill=(30, 30, 32))  # grille
            for gx in range(x + 9, x + w - 9, 2):
                d.line([(gx, y + 3), (gx, y + 5)], fill=(70, 70, 74))
        if name == 'back':
            d.rectangle([x + 10, y + 3, x + w - 11, y + 5], fill=(236, 236, 220))  # plate
            d.line([(x + 11, y + 4), (x + w - 12, y + 4)], fill=(60, 60, 120))
        if name in ('top', 'bottom'):
            d.line([(x + 4, y), (x + 4, y + h - 1)], fill=dark)
            d.line([(x + w - 5, y), (x + w - 5, y + h - 1)], fill=dark)
    # Roof 26x1x23 at (0, 70) and spoiler 26x1x3 at (0, 100)
    for name, x, y, w, h in box_faces(0, 70, 26, 1, 23):
        fill(img, x, y, w, h, base, 0.03, rnd)
    for name, x, y, w, h in box_faces(0, 100, 26, 1, 3):
        fill(img, x, y, w, h, trim, 0.03, rnd)
    # Glass cabin 24x12x26 at (104, 70): tinted glass in a painted frame, a pillar between the windows
    # The windows are left empty (cut out) so the driver can see the road and others can see who's inside.
    for name, x, y, w, h in box_faces(104, 70, 24, 12, 26):
        d = ImageDraw.Draw(img)
        if name in ('west', 'east', 'front', 'back'):
            d.rectangle([x, y, x + w - 1, y + h - 1], outline=base)
            d.line([(x, y + h - 1), (x + w - 1, y + h - 1)], fill=trim)
            if name in ('west', 'east'):
                d.line([(x + w // 2, y), (x + w // 2, y + h - 1)], fill=base)
        else:
            fill(img, x, y, w, h, glass)
    # Chrome bumpers, headlights, taillights
    for v in (0, 6):
        for name, x, y, w, h in box_faces(180, v, 28, 3, 1):
            fill(img, x, y, w, h, chrome, 0.05, rnd)
    for name, x, y, w, h in box_faces(180, 12, 5, 3, 1):
        fill(img, x, y, w, h, (255, 246, 196))
    for name, x, y, w, h in box_faces(200, 12, 5, 2, 1):
        fill(img, x, y, w, h, (210, 20, 20))
    # Wheels 4x10x10 at (180, 30): tire tread, and hubcaps on the sides
    for name, x, y, w, h in box_faces(180, 30, 4, 10, 10):
        fill(img, x, y, w, h, tire, 0.06, rnd)
        d = ImageDraw.Draw(img)
        if name in ('west', 'east'):
            d.ellipse([x + 2, y + 2, x + 7, y + 7], fill=(150, 152, 158))
            d.point((x + 4, y + 4), fill=(80, 80, 84))
            d.line([(x + 2, y + 4), (x + 7, y + 5)], fill=(110, 110, 116))
        else:
            for k in range(0, h, 2):
                d.line([(x, y + k), (x + w - 1, y + k)], fill=(44, 44, 46))
    return img


def item_texture(base):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    outline, glass = (26, 20, 16), (70, 100, 130)
    d.rectangle([4, 5, 11, 8], fill=glass, outline=outline)       # cabin
    d.line([(8, 5), (8, 8)], fill=base)
    d.rectangle([1, 8, 14, 11], fill=base, outline=outline)       # body
    d.line([(2, 9), (13, 9)], fill=shade(base, 1.2))
    d.point((14, 9), fill=(255, 240, 180))                         # headlight
    d.point((1, 9), fill=(220, 30, 30))                            # taillight
    for cx in (4, 11):                                             # wheels
        d.ellipse([cx - 2, 10, cx + 1, 13], fill=(24, 24, 26))
        d.point((cx - 1, 11), fill=(160, 160, 166))
    return img


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def main():
    rnd = random.Random(7)
    os.makedirs(os.path.join(ASSETS, 'textures', 'entity', 'car'), exist_ok=True)
    lang_path = os.path.join(ASSETS, 'lang', 'en_us.json')
    lang = json.load(open(lang_path))
    lang['entity.casinocraft.car'] = 'Car'
    for cid, (label, rgb) in COLORS.items():
        car_texture(rgb, rnd).save(os.path.join(ASSETS, 'textures', 'entity', 'car', cid + '.png'))
        item_texture(rgb).save(os.path.join(ASSETS, 'textures', 'item', 'car_' + cid + '.png'))
        write_json(os.path.join(ASSETS, 'models', 'item', 'car_' + cid + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'casinocraft:item/car_{cid}'}})
        write_json(os.path.join(ASSETS, 'items', 'car_' + cid + '.json'),
                   {'model': {'type': 'minecraft:model', 'model': f'casinocraft:item/car_{cid}'}})
        lang['item.casinocraft.car_' + cid] = label + ' Car'
    write_json(lang_path, lang)


if __name__ == '__main__':
    main()
