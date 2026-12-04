# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Hassan Khallaf
# Draws the app's original dark (AMOLED) Makkah backgrounds. Run: python backgrounds.py
import math, random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageChops

W, H = 1920, 1080
OUT = Path(__file__).parent / "app/src/main/assets/backgrounds"
GOLD = (214, 170, 80)

def canvas():
    return Image.new("RGB", (W, H), (0, 0, 0))

def glow(im, box, color, blur):
    layer = canvas()
    ImageDraw.Draw(layer).ellipse(box, fill=color)
    return ImageChops.screen(im, layer.filter(ImageFilter.GaussianBlur(blur)))

def stars(d, count, bottom, seed):
    r = random.Random(seed)
    for _ in range(count):
        x, y, v = r.randrange(W), r.randrange(bottom), r.randrange(45, 170)
        s = r.choice((1, 1, 1, 2))
        d.ellipse((x, y, x + s, y + s), fill=(v, v, v))

def minaret(d, x, base, h, w, color, light):
    d.rectangle((x - w, base - h * .62, x + w, base), fill=color)
    d.rectangle((x - w * .7, base - h * .86, x + w * .7, base - h * .62), fill=color)
    d.polygon([(x - w * .7, base - h * .86), (x, base - h), (x + w * .7, base - h * .86)], fill=color)
    for level in (.38, .62, .86):
        y = base - h * level
        d.rectangle((x - w * 1.6, y - 4, x + w * 1.6, y + 3), fill=color)
        d.line((x - w * 1.5, y + 4, x + w * 1.5, y + 4), fill=light, width=2)
    d.line((x, base - h - 22, x, base - h), fill=light, width=2)

def arcade(d, y, color, light):
    d.rectangle((0, y, W, H), fill=color)
    for x in range(10, W, 64):
        d.pieslice((x, y + 16, x + 44, y + 60), 180, 360, fill=light)
        d.rectangle((x, y + 38, x + 44, y + 74), fill=light)
    d.line((0, y, W, y), fill=light, width=3)

def kaaba(d, cx, base, s):
    front = [(cx - 190 * s, base - 300 * s), (cx + 60 * s, base - 322 * s), (cx + 60 * s, base), (cx - 190 * s, base - 30 * s)]
    side = [(cx + 60 * s, base - 322 * s), (cx + 215 * s, base - 292 * s), (cx + 215 * s, base - 34 * s), (cx + 60 * s, base)]
    d.polygon(front, fill=(17, 16, 15))
    d.polygon(side, fill=(9, 9, 9))
    band = lambda a, b, c, e, color: d.polygon([a, b, c, e], fill=color)
    band((cx - 190 * s, base - 238 * s), (cx + 60 * s, base - 254 * s), (cx + 60 * s, base - 218 * s), (cx - 190 * s, base - 205 * s), GOLD)
    band((cx + 60 * s, base - 254 * s), (cx + 215 * s, base - 230 * s), (cx + 215 * s, base - 198 * s), (cx + 60 * s, base - 218 * s), (138, 105, 45))
    d.rectangle((cx - 40 * s, base - 150 * s, cx + 12 * s, base - 36 * s), fill=(122, 94, 40))
    d.rectangle((cx - 32 * s, base - 140 * s, cx + 4 * s, base - 40 * s), outline=GOLD, width=3)
    d.line(front + [front[0]], fill=(70, 56, 28), width=2)
    d.line(side + [side[0]], fill=(52, 42, 22), width=2)

def save(im, name):
    im.save(OUT / f"{name}.webp", quality=88)

# 1: the Kaaba at night
im = glow(canvas(), (560, 760, 1360, 1160), (95, 68, 22), 120)
d = ImageDraw.Draw(im); stars(d, 260, 560, 1)
for x, h in ((170, 520), (420, 400), (1500, 400), (1750, 520)):
    minaret(d, x, 990, h, 16, (14, 13, 12), (150, 116, 52))
arcade(d, 940, (10, 9, 8), (52, 38, 14))
kaaba(d, 960, 1040, 1.15)
save(im, "1")

# 2: Makkah skyline with the clock tower
im = glow(canvas(), (900, 640, 1900, 1100), (18, 48, 44), 140)
d = ImageDraw.Draw(im); stars(d, 320, 600, 2)
r = random.Random(7)
for x in range(0, W, 90):
    top = r.randrange(780, 900)
    d.rectangle((x, top, x + 80, H), fill=(9, 11, 12))
    for _ in range(9):
        wx, wy = x + r.randrange(8, 70), top + r.randrange(10, 110)
        d.rectangle((wx, wy, wx + 3, wy + 5), fill=(120, 96, 48))
d.rectangle((1400, 470, 1540, H), fill=(13, 15, 16))
d.rectangle((1380, 410, 1560, 560), fill=(16, 18, 19))
d.ellipse((1418, 428, 1522, 532), fill=(200, 225, 195))
d.line((1470, 480, 1470, 442), fill=(20, 30, 22), width=5); d.line((1470, 480, 1498, 494), fill=(20, 30, 22), width=5)
d.polygon([(1420, 410), (1470, 260), (1520, 410)], fill=(16, 18, 19))
d.arc((1444, 196, 1496, 250), 20, 300, fill=GOLD, width=7)
for x, h in ((220, 430), (520, 340), (1130, 380), (1760, 330)):
    minaret(d, x, 1000, h, 13, (15, 17, 18), (140, 110, 55))
arcade(d, 960, (8, 9, 10), (48, 36, 14))
save(im, "2")

# 3: crescent over the minarets
im = glow(canvas(), (1390, 110, 1630, 350), (50, 44, 30), 70)
d = ImageDraw.Draw(im); stars(d, 380, 900, 3)
d.ellipse((1450, 160, 1570, 280), fill=(224, 206, 160))
d.ellipse((1484, 142, 1604, 262), fill=(0, 0, 0))
for x, h in ((150, 640), (360, 470), (1740, 560)):
    minaret(d, x, H, h, 18, (13, 12, 12), (130, 102, 48))
for cx, rad in ((620, 120), (900, 90), (1180, 130)):
    d.pieslice((cx - rad, 1000 - rad, cx + rad, 1000 + rad), 180, 360, fill=(11, 11, 11))
    d.arc((cx - rad, 1000 - rad, cx + rad, 1000 + rad), 180, 360, fill=(110, 86, 38), width=2)
arcade(d, 1000, (9, 9, 9), (44, 33, 12))
save(im, "3")

# 4: tawaf seen from above, rings of light around the Kaaba
im = glow(canvas(), (610, 700, 1310, 1200), (60, 44, 16), 110)
rings = canvas(); d = ImageDraw.Draw(rings); r = random.Random(4)
for _ in range(1500):
    rad = r.uniform(230, 760); a = r.uniform(0, 360); v = int(200 - rad * .2)
    d.arc((960 - rad, 960 - rad * .34, 960 + rad, 960 + rad * .34), a, a + r.uniform(4, 22), fill=(v, int(v * .82), int(v * .5)), width=2)
im = ImageChops.screen(im, ImageChops.add(rings, rings.filter(ImageFilter.GaussianBlur(6))))
d = ImageDraw.Draw(im); stars(d, 160, 450, 5)
kaaba(d, 960, 1000, .7)
save(im, "4")
