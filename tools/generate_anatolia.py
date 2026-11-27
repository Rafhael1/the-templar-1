"""Reproduce the Anatolian crossing: ochre highlands, cisterns and a dusty caravan."""
from pathlib import Path
import random
from PIL import Image, ImageDraw
from level_map import write_map

DEST = Path(__file__).resolve().parents[1] / 'assets/levels/anatolia'
RNG = random.Random(109708)


def save(im, name):
    path = DEST / name
    path.parent.mkdir(parents=True, exist_ok=True)
    im.resize((im.width * 2, im.height * 2), Image.Resampling.NEAREST).save(path)


def landscape(region):
    im = Image.new('RGB', (480,270)); d = ImageDraw.Draw(im)
    top, bottom = ((114,139,143),(245,210,153)) if region < 3 else ((142,123,99),(216,175,117))
    for y in range(270):
        t=min(1,y/235)
        d.line((0,y,479,y),fill=tuple(int(a+(b-a)*t) for a,b in zip(top,bottom)))
    d.ellipse((338,43,370,75),fill='#f9e4a9')
    for offset, color in ((0,'#b9a58b'),(40,'#a78c6c'),(76,'#876f53')):
        pts=[(-40,185+offset),(34,102+offset),(86,137+offset),(165,71+offset),
             (218,142+offset),(298,96+offset),(354,145+offset),(436,91+offset),(500,151+offset),(500,270),(-40,270)]
        d.polygon(pts,fill=color)
        d.line(pts[:9],fill='#d3b58b',width=2)
    d.polygon([(0,232),(90,214),(178,233),(280,210),(386,228),(479,212),(479,269),(0,269)],fill='#b29a6d')
    for _ in range(230):
        x,y=RNG.randrange(480),RNG.randrange(232,270)
        d.line((x,y,x+RNG.randrange(2,7),y),fill=RNG.choice(('#d0b683','#8b7754','#c2a36f')))
    if region == 0:
        for x,y in ((36,220),(228,231),(394,221)):
            d.polygon([(x,y),(x+7,y-25),(x+15,y-13),(x+22,y-32),(x+31,y)],fill='#746c4c')
            d.line((x+14,y,x+14,y-21),fill='#b3a476')
    if region == 1:
        for x,y in ((25,221),(172,215),(360,218)):
            d.rectangle((x,y-40,x+42,y),fill='#8b7256')
            d.polygon([(x-3,y-40),(x+22,y-60),(x+47,y-40)],fill='#ab8c68')
            d.rectangle((x+16,y-22,x+27,y),fill='#4a5249')
            d.line((x,y-37,x+42,y-37),fill='#d6ba8b',width=2)
    if region == 2:
        for x,y in ((30,224),(204,218),(370,227)):
            d.polygon([(x,y),(x+27,y-34),(x+62,y)],fill='#dbc99d')
            d.polygon([(x+27,y-34),(x+35,y-1),(x+62,y)],fill='#a89571')
            d.polygon([(x+22,y),(x+28,y-19),(x+35,y)],fill='#484b40')
    return im


def props():
    sheet=Image.new('RGBA',(128*2,96))
    # Long awning; its shadow matches the safe-zone width.
    im=Image.new('RGBA',(128,96));d=ImageDraw.Draw(im)
    for x in (10,117):
        d.rectangle((x,26,x+3,95),fill='#63513a')
        d.line((x,28,x+3,94),fill='#bda277')
    d.polygon([(0,40),(20,13),(109,13),(127,40),(120,48),(9,48)],fill='#596c5b',outline='#d5c39b')
    for x in range(12,123,16):d.line((x,43,x-6,18),fill='#8f9b79',width=3)
    d.line((17,14,111,14),fill='#e3d0a1',width=2)
    for x in range(11,125,12):d.polygon([(x,46),(x+8,46),(x+4,52)],fill='#7a8769')
    d.rectangle((21,87,43,94),fill='#796443',outline='#bba077')
    d.rectangle((89,85,106,94),fill='#aa9570',outline='#e0cba4')
    sheet.paste(im,(0,0))
    # Open cistern, blue water and stonework.
    im=Image.new('RGBA',(128,96));d=ImageDraw.Draw(im)
    d.ellipse((13,75,116,94),fill='#544e3e')
    d.rectangle((21,62,109,87),fill='#a99572',outline='#e2cda4',width=2)
    for y in (69,79):
        d.line((22,y,108,y),fill='#74674e')
        for x in range(25+(y%3)*8,108,22):d.line((x,y,x,y+8),fill='#74674e')
    d.ellipse((20,54,110,73),fill='#dfc99b',outline='#6d6953',width=2)
    d.ellipse((27,58,104,69),fill='#2e8190')
    for x in (37,58,84):d.line((x,61,x+13,61),fill='#a6dbce',width=2)
    d.rectangle((57,32,63,55),fill='#756342')
    d.line((60,34,83,34,83,47),fill='#c9ae7c',width=3)
    d.line((83,47,83,60),fill='#91d2d3',width=2)
    d.ellipse((9,70,24,91),fill='#8c6f43',outline='#d8b67d')
    # Landmarks keep their own scale. Animals use the same two-pixel grid as the characters.
    atlas = Image.new('RGBA', (64 * 7, 96 + 40 * 4))
    atlas.paste(sheet, (0, 0))
    for variant in range(4):
        for pose in range(7):
            atlas.paste(mule(variant, pose), (pose * 64, 96 + variant * 40))
    save(atlas, 'caravan.png')


def mule(variant, pose):
    im = Image.new('RGBA', (64, 40))
    d = ImageDraw.Draw(im)
    ink = '#17252d'
    grey = variant in (0, 3)
    dark, coat, light = (('#263840', '#47565b', '#72817f') if grey
                         else ('#463933', '#6e503e', '#9d7958'))
    gold, canvas = '#bc9153', '#d8be8d'
    stride = (0, -4, -2, 1, 4, 2, -1)[pose]
    lift = (0, 0, 3, 2, 0, 0, 0)[pose]
    far_lift = (0, 0, 0, 0, 1, 3, 2)[pose]
    bob = (0, 0, -1, -1, 0, -1, -1)[pose]

    def poly(points, fill, outline=ink):
        d.polygon(points, fill=fill, outline=outline)

    def leg(x, y, step, raised, near, front):
        knee = (x + step // 2 + (1 if front else -2), 31)
        foot = (x + step, 36 - raised)
        points = [(x, y + bob), knee, foot]
        d.line(points, fill=ink, width=5 if near else 4)
        d.line(points, fill=coat if near else dark, width=3 if near else 2)
        fx, fy = foot
        d.rectangle((fx - 1, fy, fx + 3, fy + 2), fill=ink)
        if near:
            d.line((fx, fy + 1, fx + 3, fy + 1), fill=light)

    # Broad planes of light and shade match the horse at Dorileia.
    poly([(16, 20), (10, 21), (6, 27), (3, 29), (7, 31), (11, 28), (17, 25)], dark)
    leg(22, 25, -stride + 2, far_lift, False, False)
    leg(44, 24, stride + 2, lift, False, True)
    poly([(13, 21+bob), (19, 17+bob), (31, 17+bob), (39, 18+bob),
          (45, 14+bob), (49, 20+bob), (47, 26+bob), (40, 29+bob),
          (24, 29+bob), (16, 26+bob)], coat)
    d.polygon([(16, 23+bob), (25, 25+bob), (39, 25+bob), (46, 23+bob),
               (43, 27+bob), (38, 28+bob), (22, 28+bob), (17, 26+bob)], fill=dark)
    d.line((17, 21+bob, 22, 18+bob, 32, 18+bob, 40, 20+bob), fill=light, width=2)
    leg(17, 26, stride, lift, True, False)
    leg(42, 25, -stride, far_lift, True, True)

    # A short, angular head and tall stepped ears keep the mule distinct.
    poly([(38, 21+bob), (43, 11+bob), (48, 8+bob), (51, 13+bob),
          (46, 23+bob), (43, 27+bob), (38, 25+bob)], coat)
    d.line((44, 20+bob, 48, 12+bob), fill=light, width=2)
    poly([(42, 16+bob), (44, 10+bob), (48, 7+bob), (49, 11+bob),
          (45, 12+bob), (45, 15+bob)], dark)
    poly([(48, 11+bob), (46, 5+bob), (46, 2+bob), (49, 3+bob), (51, 10+bob)], dark)
    poly([(51, 10+bob), (52, 2+bob), (54, 2+bob), (55, 4+bob), (54, 11+bob)], coat)
    d.line((53, 4+bob, 52, 8+bob), fill=light)
    poly([(47, 11+bob), (51, 8+bob), (55, 10+bob), (57, 14+bob),
          (61, 16+bob), (61, 20+bob), (57, 21+bob), (51, 18+bob), (47, 16+bob)], coat)
    poly([(55, 15+bob), (60, 16+bob), (60, 19+bob), (57, 20+bob), (54, 18+bob)],
         '#a7a79a', coat)
    d.point((53, 12+bob), fill='#ffe3a0')
    d.point((59, 17+bob), fill=ink)
    d.line((50, 11+bob, 50, 16+bob, 55, 18+bob, 60, 18+bob), fill=gold)
    d.line((55, 18+bob, 45, 22+bob, 35, 19+bob), fill=canvas)

    poly([(20, 17+bob), (35, 17+bob), (38, 23+bob), (35, 29+bob),
          (29, 32+bob), (21, 29+bob), (19, 23+bob)], '#18535e' if grey else '#743844')
    d.line((21, 26+bob, 28, 30+bob, 35, 27+bob), fill=gold)

    if variant == 3:
        # Two straps suspend the litter from the pack saddle.
        d.line((18, 24+bob, 23, 16+bob, 34, 16+bob, 39, 24+bob), fill=canvas)
        poly([(14, 23+bob), (42, 23+bob), (38, 27+bob), (18, 27+bob)], '#765139')
        poly([(21, 22+bob), (24, 17+bob), (30, 17+bob), (38, 20+bob),
              (40, 23+bob), (21, 23+bob)], '#557779')
        d.rectangle((16, 18+bob, 20, 22+bob), fill='#b78b64', outline=ink)
        d.line((16, 18+bob, 20, 18+bob), fill='#e6dbc0')
        d.line((14, 24+bob, 41, 24+bob), fill=gold)
    else:
        d.rectangle((21, 13+bob, 36, 18+bob), fill='#977156', outline=ink)
        d.line((22, 14+bob, 35, 14+bob), fill=canvas)
        if variant == 2:
            poly([(20, 18+bob), (34, 17+bob), (38, 20+bob),
                  (37, 27+bob), (25, 29+bob), (20, 26+bob)], '#765139')
            d.line((21, 20+bob, 26, 22+bob, 37, 20+bob), fill=gold)
            d.line((24, 15+bob, 25, 27+bob), fill=canvas)
            d.line((33, 15+bob, 34, 26+bob), fill=canvas)
        else:
            for x, leather in ((21, '#91623e'), (30, '#78563c')):
                poly([(x, 18+bob), (x+7, 18+bob), (x+8, 24+bob),
                      (x+6, 27+bob), (x, 26+bob)], leather)
                d.line((x+1, 19+bob, x+6, 19+bob), fill=gold)
                d.point((x+3, 22+bob), fill=canvas)
    return im


def shelter():
    im=landscape(1);d=ImageDraw.Draw(im)
    d.polygon([(0,270),(0,137),(43,103),(67,147),(92,130),(120,160),(120,270)],fill='#706e58')
    d.polygon([(480,270),(480,98),(439,124),(415,91),(394,156),(357,177),(357,270)],fill='#706e58')
    d.rectangle((0,238,479,269),fill='#a7966c')
    d.ellipse((167,244,321,264),fill='#3a8590',outline='#dcc597',width=3)
    d.line((194,250,251,250),fill='#b5d6be',width=2)
    for x in (130,341):
        d.rectangle((x,174,x+4,243),fill='#6a6043')
        for dx,dy in ((-33,14),(-21,-4),(0,-15),(25,-7),(40,13)):
            d.line((x+2,180,x+dx,180+dy),fill='#607754',width=7)
    save(im,'shelter/interior.png')
    front=Image.new('RGBA',(480,270));d=ImageDraw.Draw(front)
    for x in (5,430):d.polygon([(x,269),(x+12,245),(x+40,239),(x+49,269)],fill='#60634d',outline='#a9a07b')
    save(front,'shelter/foreground.png')
    ext=Image.new('RGBA',(480,224));d=ImageDraw.Draw(ext)
    for x in (0,418):
        d.polygon([(x,223),(x,79),(x+23,44),(x+61,73),(x+61,223)],fill='#8b7e61',outline='#d5bb8e')
        for y in range(98,215,18):d.line((x+6,y,x+53,y-5),fill='#ac9973',width=2)
    save(ext,'shelter/exterior.png')
    save(Image.new('RGBA',(32,128)),'shelter/door.png')
    save(Image.new('RGBA',(48,144)),'shelter/door-frame.png')


def map_file():
    tile=Image.new('RGB',(32,16),'#8c7856');d=ImageDraw.Draw(tile)
    d.rectangle((0,0,15,2),fill='#d9ba85')
    for _ in range(65):d.point((RNG.randrange(32),RNG.randrange(3,16)),fill=RNG.choice(('#b99a67','#a08b62','#77684c')))
    save(tile,'maps/paving.png')
    solids=[(0,0,11648,64),(768,64,96,32),(864,64,192,64),(1056,64,96,32),
            (1280,160,2240,32),(2080,192,96,32),(2528,192,160,32),(3104,192,96,32),
            (3648,64,96,32),(3744,64,224,64),(3968,64,96,32),
            (4896,64,96,32),(4992,64,256,64),(5248,64,96,32),(5088,192,192,32),
            (6656,64,96,32),(6752,64,256,64),(7008,64,96,32),
            (8480,64,96,32),(8576,64,128,64),(8704,64,96,32),
            (9376,64,96,32),(9472,64,128,64),(9600,64,96,32)]
    points=[('spawn',112,64),('checkpoint',7808,64),('decision',1728,64),('decision',4352,64),('decision',6208,64),
            ('archer',960,128),('sentinel',1330,64),
            ('archer',2608,224),('spearman',2848,64),
            ('archer',3840,128),('sentinel',4696,64),('spearman',5200,224),('sentinel',5840,64),
            ('archer',6848,128),('spearman',7280,64),('archer',8624,128),('sentinel',9512,128)]
    areas=[('bandage',x,64,24,28) for x in (1424,3300,4144,5488,6190,7424,8992,9776)]
    areas += [('arena',10112,64,832,256),('gate',10944,64,32,256),('exit',11264,64,128,110),('storm',8064,64,2048,400)]
    areas += [('shade',x,y,w,100) for x,y,w in ((320,64,224),(2256,192,224),(3136,64,224),(4464,64,224),(5088,224,192),(5696,64,224),(7616,64,384),(8928,64,224),(9888,64,224),(10112,64,832))]
    areas += [('water',x,y,104,64) for x,y in ((5120,224),(7776,64))]
    path=DEST/'maps/anatolia.tmx'
    write_map(path,364,solids,points,areas)
    text=path.read_text().replace('  <tileset', '  <properties><property name="objective" value="crossing"/></properties>\n  <tileset', 1)
    path.write_text(text)


if __name__=='__main__':
    for i,name in enumerate(('trail','plateau','caravan','storm')):save(landscape(i),'scenery/'+name+'.png')
    props();shelter();map_file()
