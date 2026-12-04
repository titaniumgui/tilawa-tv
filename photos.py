# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Hassan Khallaf
# Shrinks ../reciter-photos into app assets, named by MP3Quran moshaf id.
from pathlib import Path
from PIL import Image
here = Path(__file__).parent
ids = {"abdul-baset-abdul-samad": [53, 51], "abdul-mohsin-al-qasim": [67], "abdul-rahman-al-sudais": [54],
 "abdullah-awad-al-juhani": [62], "abdullah-basfar": [60], "ahmed-al-masrawi": [290], "ahmed-al-tarabulsi": [201],
 "al-dokali-mohammed-al-alam": [208], "ali-al-huthaify-hafs": [74], "ali-al-huthaify-qalun": [75],
 "ali-al-huthaify-shuba": [305], "ali-jaber": [76], "ibrahim-al-akhdar": [1], "khaled-al-mahna": [159],
 "maher-al-muaiqly": [133], "mahmoud-al-hussary": [118], "mahmoud-ali-al-banna": [122], "mohammed-ayoub": [109],
 "mohammed-jibril": [111], "noreen-mohammed-siddiq": [138], "saud-al-shuraim": [31], "yasser-al-dosari": [92]}
out = here / "app/src/main/assets/photos"
for name, keys in ids.items():
    im = Image.open(here.parent / "reciter-photos" / f"{name}.png").convert("RGBA")
    im.thumbnail((560, 560))
    for k in keys:
        im.save(out / f"{k}.webp", quality=82)

# Replacement portraits from ../reciter-new, named by MP3Quran reciter id.
new = {"Ahmed_Al-Huzzafi": 205, "Ahmed_Neinaa": 9, "Mashari_Al-Affasi": 123, "Muhammad_Sedek_Al-Minshawi": 112, "Refaat": 241}
for name, key in new.items():
    im = Image.open(here.parent / "reciter-new" / f"{name}.png").convert("RGBA")
    im = im.crop(im.getchannel("A").point(lambda a: 255 if a > 20 else 0).getbbox())
    im.thumbnail((560, 560))
    im.save(out / f"r{key}.webp", quality=85)
