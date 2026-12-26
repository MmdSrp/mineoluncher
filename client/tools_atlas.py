"""Builds the smooth UI atlas (font, round corners, icons). Usage: python3 tools_atlas.py Inter.ttf"""
import sys, math
from PIL import Image, ImageDraw, ImageFont

OUT = 'src/main/resources/assets/mineo/ui/'
S, CELL, BASE = 1024, 56, 40          # atlas size, line cell, font pixel size
atlas = Image.new('RGBA', (S, S), (255, 255, 255, 0))
d = ImageDraw.Draw(atlas)
meta, x, y = [], 0, 0
for bold, weight in ((0, 500), (1, 700)):
    font = ImageFont.truetype(sys.argv[1], BASE)
    font.set_variation_by_axes([weight])
    for code in list(range(32, 127)) + [0xB7]:
        ch = chr(code)
        adv = int(round(font.getlength(ch)))
        if x + adv + 6 > S: x, y = 0, y + CELL
        d.text((x + 2, y + 2), ch, font=font, fill=(255, 255, 255, 255))
        meta.append(f'g {bold} {code} {x} {y} {adv}')
        x += adv + 6
y += CELL + 4

def smooth(size, paint):
    big = Image.new('L', (size * 4, size * 4), 0)
    paint(ImageDraw.Draw(big), size * 4)
    tile = Image.new('RGBA', (size, size), (255, 255, 255, 0))
    tile.putalpha(big.resize((size, size), Image.LANCZOS))
    return tile

atlas.paste(smooth(128, lambda g, n: g.ellipse((0, 0, n - 1, n - 1), fill=255)), (0, y))
meta.append(f'r 0 {y} 128')
y += 132

def icon(name):
    def paint(g, n):
        u = n / 24
        def line(*p): g.line([(a * u, b * u) for a, b in p], fill=255, width=int(2 * u), joint='curve')
        def ring(cx, cy, r): g.ellipse(((cx - r) * u, (cy - r) * u, (cx + r) * u, (cy + r) * u), outline=255, width=int(2 * u))
        def box(a, b, c, e): g.rounded_rectangle((a * u, b * u, c * u, e * u), radius=2 * u, outline=255, width=int(2 * u))
        if name == 'search': ring(10, 10, 6); line((14.5, 14.5), (20, 20))
        elif name == 'gear':
            ring(12, 12, 6); ring(12, 12, 2)
            for i in range(8):
                a = i * math.pi / 4; line((12 + 6 * math.cos(a), 12 + 6 * math.sin(a)), (12 + 9.5 * math.cos(a), 12 + 9.5 * math.sin(a)))
        elif name == 'sliders':
            for yy, k in ((6, 15), (12, 8), (18, 13)): line((3, yy), (21, yy)); g.ellipse(((k - 2.6) * u, (yy - 2.6) * u, (k + 2.6) * u, (yy + 2.6) * u), fill=255)
        elif name == 'grid':
            for a in (4, 14):
                for b in (4, 14): box(a, b, a + 6, b + 6)
        elif name == 'hud': box(3, 4, 21, 20); line((3, 10), (21, 10)); line((9, 10), (9, 20))
        elif name == 'eye': line((3, 12), (7, 7), (12, 5.5), (17, 7), (21, 12), (17, 17), (12, 18.5), (7, 17), (3, 12)); ring(12, 12, 3)
        elif name == 'run': line((5, 6), (11, 12), (5, 18)); line((13, 6), (19, 12), (13, 18))
        elif name == 'bolt': line((13, 3), (6, 13), (12, 13), (11, 21), (18, 11), (12, 11), (13, 3))
        elif name == 'user': ring(12, 8, 4); line((4, 21), (6, 16), (12, 14), (18, 16), (20, 21))
        elif name == 'image': box(3, 4, 21, 20); ring(9, 9, 1.5); line((4, 18), (10, 13), (13, 16), (17, 11), (21, 15))
        elif name == 'clock': ring(12, 12, 9); line((12, 7), (12, 12), (16, 14))
    return smooth(64, paint)

for i, name in enumerate(['search', 'gear', 'sliders', 'grid', 'hud', 'eye', 'run', 'bolt', 'user', 'image', 'clock']):
    atlas.paste(icon(name), (i * 68, y))
    meta.append(f'i {name} {i * 68} {y} 64')
assert y + 64 <= S
atlas.save(OUT + 'atlas.png')
open(OUT + 'atlas.txt', 'w').write('\n'.join(meta) + '\n')
