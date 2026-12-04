# SPDX-License-Identifier: GPL-3.0-or-later
"""Builds assets/istiadha.png from two mushaf pages.

Needs: pip install pillow numpy scipy
First render https://www.mp3quran.net/api/quran_pages_svg/278.svg and 604.svg to 278.png and 604.png,
1380 pixels wide on white, in the current folder. Writes istiadha.png there.
"""
from PIL import Image
import numpy as np
from scipy import ndimage
def words(page, x0, x1, y0, y1, baseline):
    a = 255 - np.array(Image.open(page).convert("L"), dtype=np.uint8)
    lab, _ = ndimage.label(a > 40, structure=np.ones((3, 3)))
    keep = np.zeros(a.shape, bool)
    for i, (ys, xs) in enumerate(ndimage.find_objects(lab), 1):
        if x0 <= (xs.start + xs.stop) / 2 <= x1 and y0 <= (ys.start + ys.stop) / 2 <= y1:
            keep |= lab == i
    alpha = np.where(ndimage.binary_dilation(keep, iterations=2), a, 0).astype(np.uint8)
    ys, xs = np.nonzero(alpha)
    return alpha[ys.min():ys.max()+1, xs.min():xs.max()+1], baseline - ys.min()
first, b1 = words("604.png", 1125, 1252, 905, 1040, 983)
rest, b2 = words("278.png", 100, 678, 1200, 1325, 1272)
gap, up = 16, max(b1, b2)
down = max(first.shape[0] - b1, rest.shape[0] - b2)
w = first.shape[1] + gap + rest.shape[1]
out = np.zeros((up + down, w), np.uint8)
out[up-b2:up-b2+rest.shape[0], :rest.shape[1]] = rest
out[up-b1:up-b1+first.shape[0], w-first.shape[1]:] = first
rgba = np.zeros(out.shape + (4,), np.uint8); rgba[..., :3] = (34, 30, 31); rgba[..., 3] = out
Image.fromarray(rgba).save("istiadha.png", optimize=True)
