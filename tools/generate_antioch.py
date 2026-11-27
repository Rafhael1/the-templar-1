"""Build Antioch's TMX map, walls, camp and tower in the campaign's 2× pixel grid."""
from pathlib import Path
import random

from PIL import Image, ImageDraw
from generate_constantinople import arch, banner, bricks, envoy_image
from generate_nicaea import tent
from level_map import write_map

DEST = Path(__file__).resolve().parents[1] / 'assets/levels/antioch'
RNG = random.Random(1097098)
LIMESTONE = ('#6f6a71', '#aaa297', '#8e8b88', '#9b958b', '#b4a694')
SHADOW_STONE = ('#3b3849', '#54505d', '#625862', '#6d6067')


def save(image, name):
    path = DEST / name
    path.parent.mkdir(parents=True, exist_ok=True)
    image.resize((image.width * 2, image.height * 2), Image.Resampling.NEAREST).save(path)


def battlements(d, x, y, w, bottom, palette, step=13):
    bricks(d, (x, y, x + w, bottom), palette, 13, 6)
    for tooth in range(x, x + w, step):
        d.rectangle((tooth, y - 7, min(tooth + step - 5, x + w), y), fill=palette[2])
        d.line((tooth, y - 7, min(tooth + step - 5, x + w), y - 7), fill=palette[-1])


def scenery(region):
    palettes = (
        ((78, 105, 117), (219, 183, 144), '#82908b', '#69716d', '#807e69'),
        ((65, 90, 109), (196, 168, 135), '#777e83', '#61656f', '#75746c'),
        ((57, 76, 102), (179, 141, 135), '#696f82', '#555e70', '#6f6968'),
        ((40, 52, 78), (138, 124, 140), '#5c5d76', '#494d62', '#67606d'),
    )
    top, horizon, hill, ridge, soil = palettes[region]
    image = Image.new('RGB', (480, 270))
    d = ImageDraw.Draw(image)
    for y in range(270):
        t = min(1, y / 220)
        d.line((0, y, 479, y), fill=tuple(round(a + (b - a) * t) for a, b in zip(top, horizon)))
    if region in (0, 3):
        d.ellipse((334, 56, 357, 79), fill='#ecce9a' if region == 0 else '#c1c8ca')
    d.polygon([(0, 150), (53, 118), (106, 134), (164, 91), (245, 156),
               (303, 126), (380, 153), (438, 122), (479, 154), (479, 269), (0, 269)], fill=hill)
    d.polygon([(0, 177), (66, 153), (123, 179), (193, 149), (277, 175),
               (334, 142), (422, 173), (479, 160), (479, 269), (0, 269)], fill=ridge)
    wall_y = (183, 171, 155, 126)[region]
    wall = ('#645e67', '#79717b', '#8b8088', '#a19091')
    battlements(d, 0, wall_y, 479, 222, wall)
    for x, rise in ((32, 22), (143, 28), (270, 21), (407, 35)):
        y = wall_y - rise - region * 3
        battlements(d, x, y, 37 + region * 5, 221, wall)
        arch(d, x + 15, y + 7, 5, 18, '#4b4b60')
        d.line((x + 32 + region * 5, y, x + 32 + region * 5, 220), fill='#666072', width=3)
    d.polygon([(0, 228), (99, 216), (178, 230), (284, 208),
               (397, 227), (479, 212), (479, 269), (0, 269)], fill=soil)
    if region == 0:
        for x, y, width in ((7, 233, 63), (111, 223, 42), (212, 234, 76), (372, 229, 63)):
            tent(d, x, y, width, '#ad9278')
    elif region in (1, 2):
        for x in (16, 182, 336):
            d.polygon([(x - 40, 240), (x, 224), (x + 81, 231), (x + 113, 244)], fill='#635956')
            for stake in range(x, x + 91, 16):
                d.line((stake, 236, stake - 7, 219), fill='#68524d', width=3)
    for _ in range(220):
        x, y = RNG.randrange(480), RNG.randrange(239, 270)
        d.line((x, y, x + RNG.randrange(2, 7), y), fill=RNG.choice(('#908375', '#76696b', '#a39682')))
    return image


def tower():
    exterior = Image.new('RGBA', (480, 224))
    d = ImageDraw.Draw(exterior)
    battlements(d, 48, 83, 385, 223, LIMESTONE)
    for center, top, width in ((56, 25, 90), (211, 46, 66), (424, 36, 78)):
        x = center - width // 2
        battlements(d, x, top, width, 223, LIMESTONE, 15)
        d.rectangle((x + width - 10, top + 1, x + width, 223), fill='#756f78')
        arch(d, center - 6, top + 24, 12, 41, '#49485c')
        d.line((x + 4, top + 5, x + 4, 223), fill='#b8ab9e', width=2)
    for center in (56, 424):
        arch(d, center - 20, 88, 40, 135, '#685d65')
        arch(d, center - 15, 94, 30, 129, '#343547')
    for x in (110, 250, 347):
        banner(d, x, 112, '#735772')
    save(exterior, 'tower/exterior.png')

    interior = Image.new('RGB', (480, 270))
    d = ImageDraw.Draw(interior)
    bricks(d, (0, 0, 479, 237), SHADOW_STONE, 21, 10)
    for x in (32, 180, 328):
        arch(d, x, 51, 120, 186, '#786b70')
        arch(d, x + 7, 59, 106, 178, '#454557')
        bricks(d, (x + 9, 162, x + 111, 235), SHADOW_STONE, 15, 8)
        for sx in (x + 32, x + 76):
            arch(d, sx, 96, 8, 59, '#a7a5ad')
            d.rectangle((sx + 2, 113, sx + 4, 152), fill='#cbc1b0')
        d.line((x + 7, 162, x + 112, 162), fill='#7e7780', width=2)
    for x in (16, 157, 306, 452):
        bricks(d, (x, 28, x + 13, 237), SHADOW_STONE, 12, 11)
        d.line((x, 28, x, 234), fill='#8a7980', width=2)
    for x in (101, 251, 399):
        banner(d, x - 11, 177, '#735772')
    bricks(d, (0, 237, 479, 269), ('#40394a', '#544953', '#63535c', '#725d5f'), 24, 8)
    d.line((0, 237, 479, 237), fill='#9b8981', width=2)
    save(interior, 'tower/interior.png')

    foreground = Image.new('RGBA', (480, 270))
    d = ImageDraw.Draw(foreground)
    d.rectangle((0, 257, 479, 269), fill='#2e2c3d')
    d.line((0, 257, 479, 257), fill='#887982', width=2)
    for x in range(0, 480, 27):
        d.line((x, 260, x + 6, 269), fill='#493e50')
    save(foreground, 'tower/foreground.png')

    door = Image.new('RGBA', (32, 128))
    d = ImageDraw.Draw(door)
    arch(d, 0, 0, 31, 127, '#4b3d4a')
    for x in (4, 10, 16, 22, 28):
        d.line((x, 13, x, 127), fill='#806368', width=2)
    for y in (24, 54, 88, 113):
        d.rectangle((1, y, 30, y + 4), fill='#383747')
        for x in (4, 12, 19, 27):
            d.point((x, y + 2), fill='#afa0a0')
    save(door, 'tower/door.png')

    frame = Image.new('RGBA', (48, 144))
    d = ImageDraw.Draw(frame)
    arch(d, 0, 0, 47, 143, '#5b515d')
    arch(d, 3, 3, 41, 140, '#97878a')
    arch(d, 8, 8, 31, 143, (0, 0, 0, 0))
    for y in range(23, 144, 12):
        d.line((1, y, 7, y), fill='#554c5c')
        d.line((40, y, 46, y), fill='#554c5c')
    save(frame, 'tower/door-frame.png')


def props():
    defender = envoy_image('#5c667c', '#ad8b6e')
    d = ImageDraw.Draw(defender)
    d.polygon([(6, 5), (9, 2), (15, 2), (18, 6), (16, 9), (13, 6), (7, 8)], fill='#88848d')
    d.line((9, 3, 14, 3), fill='#c0b5a9')
    d.rectangle((9, 18, 13, 24), fill='#362f43')
    d.point((11, 21), fill='#e1b97e')
    save(defender, 'props/defender.png')

    image = Image.new('RGBA', (42, 34))
    d = ImageDraw.Draw(image)
    d.ellipse((1, 28, 41, 33), fill='#29233480')
    for x, y, w, h in ((5, 12, 22, 19), (21, 19, 17, 12)):
        d.rectangle((x, y, x + w, y + h), fill='#493a47')
        d.rectangle((x + 1, y + 1, x + w - 1, y + h - 1), fill='#a47c54')
        d.line((x + 2, y + 2, x + w - 2, y + 2), fill='#e0b77a', width=2)
        d.line((x + 3, y + h - 4, x + w - 3, y + h - 4), fill='#775b4d')
        d.rectangle((x + w - 5, y + 3, x + w - 2, y + h - 2), fill='#7e6253')
        d.polygon([(x + 7, y + 6), (x + 10, y + 3), (x + 13, y + 6),
                   (x + 10, y + 9)], fill='#f1d08e')
    d.polygon([(7, 12), (9, 7), (14, 5), (14, 2), (19, 2), (19, 5),
               (24, 8), (25, 12)], fill='#c7ad89')
    d.line((14, 5, 19, 5), fill='#725a57')
    save(image, 'props/depot.png')


def map_file():
    paving = Image.new('RGB', (32, 16))
    d = ImageDraw.Draw(paving)
    palette = ('#64616c', '#776d70', '#857873', '#8c8080', '#746976')
    bricks(d, (0, 0, 15, 15), palette, 7, 4)
    bricks(d, (16, 0, 31, 15), palette, 7, 4)
    d.line((0, 0, 15, 0), fill='#c1ac97', width=2)
    save(paving, 'maps/paving.png')

    solids = [
        (0, 0, 10752, 64),
        (672, 64, 96, 32), (768, 64, 192, 64), (960, 64, 96, 32),
        (2912, 64, 160, 32), (3072, 64, 224, 64), (3296, 64, 160, 32),
        (3904, 160, 192, 32),
        (5248, 64, 96, 32), (5344, 64, 192, 64), (5536, 64, 96, 32),
        (7232, 64, 96, 32), (7328, 64, 128, 64), (7456, 64, 96, 32),
        (8576, 64, 128, 32), (8704, 64, 96, 32),
    ]
    points = [
        ('spawn', 112, 64), ('checkpoint', 6384, 64), ('defender', 9240, 64),
        ('archer', 826, 128), ('sentinel', 1200, 64),
        ('spearman', 1960, 64), ('archer', 2384, 64),
        ('sentinel', 3160, 128), ('archer', 3970, 192),
        ('sentinel', 4624, 64), ('spearman', 4976, 64),
        ('archer', 5440, 128), ('sentinel', 5792, 64),
        ('spearman', 6976, 64), ('archer', 7352, 128),
        ('spearman', 7856, 64), ('sentinel', 8160, 64),
        ('archer', 8610, 96),
        ('shield_bearer', 9712, 64), ('archer', 10016, 64),
    ]
    areas = [('bandage', x, 64, 24, 28) for x in (1384, 2632, 3616, 4096, 5120, 6072, 7592, 8392, 9104)]
    areas += [('depot', x, 64, width, 32) for x, width in ((1808, 1184), (4448, 1152), (7664, 1120))]
    areas += [('sortie', 6976, 64, 464, 152), ('arena', 9408, 64, 768, 256), ('gate', 10176, 64, 32, 256),
              ('exit', 10416, 64, 112, 110)]
    path = DEST / 'maps/antioch.tmx'
    write_map(path, 336, solids, points, areas)
    path.write_text(path.read_text().replace('  <tileset',
        '  <properties><property name="objective" value="siege"/></properties>\n  <tileset', 1))


if __name__ == '__main__':
    for index, name in enumerate(('camp', 'convoy', 'trenches', 'wall')):
        save(scenery(index), f'scenery/{name}.png')
    tower()
    props()
    map_file()
