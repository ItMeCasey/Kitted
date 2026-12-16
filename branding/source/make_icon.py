"""Draws the Kitted icon as 32x32 pixel art (a shirt and a gold ring) and writes it at several sizes.

Run from the repository root: python branding/source/make_icon.py
"""
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent.parent / "icon"
PAL = {"k": (16, 14, 28), "b": (122, 168, 255), "B": (182, 208, 255), "d": (74, 111, 190),
       "g": (242, 179, 61), "G": (255, 226, 140), "o": (178, 116, 32), "r": (232, 86, 106), "R": (255, 168, 178)}
SHIRT = [
    ".....kkkk....kkkk.....",
    "...kkBBBBk..kBBBBkk...",
    "..kBBBBBBBkkBBBBBBBk..",
    ".kBBbbbbbbbbbbbbbbBBk.",
    "kBbbbbbbbbbbbbbbbbbbbk",
    "kbbbbbbbbbbbbbbbbbbbbk",
    "kdddkbbbbbbbbbbbbkdddk",
    ".kkkkbbbbbbbbbbbbkkkk.",
    "....kbbbbbbbbbbbbk....",
    "....kbbbbbbbbbbbbk....",
    "....kbbbbbbbbbbbbk....",
    "....kbbbbbbbbbbbbk....",
    "....kbbbbbbbbbbbbk....",
    "....kbbbbbbbbbbbbk....",
    "....kbbbbbbbbbbbbk....",
    "....kddddddddddddk....",
    "....kkkkkkkkkkkkkk....",
]
RING = [
    "....kkk....",
    "...kRRrk...",
    "...kRrrk...",
    "..kkkrkkk..",
    ".kGGGkGggk.",
    "kGGkkkkkggk",
    "kGk.....kgk",
    "kgk.....kok",
    "kggkkkkkook",
    ".kggggoook.",
    "..kkkkkkk..",
]
img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
d = ImageDraw.Draw(img)
d.rectangle([1, 0, 30, 31], fill=(46, 42, 70))
d.rectangle([0, 1, 31, 30], fill=(46, 42, 70))
d.rectangle([1, 1, 30, 30], fill=(26, 24, 48))
d.rectangle([2, 2, 29, 29], fill=(15, 14, 26))
for art, (ox, oy) in ((SHIRT, (3, 4)), (RING, (18, 18))):
    for y, row in enumerate(art):
        for x, c in enumerate(row):
            if c in PAL:
                img.putpixel((ox + x, oy + y), PAL[c] + (255,))

OUT.mkdir(parents=True, exist_ok=True)
for size in (32, 64, 128, 256, 512, 1024):
    img.resize((size, size), Image.NEAREST).save(OUT / f"icon_{size}.png")
img.resize((512, 512), Image.NEAREST).save(OUT / "kitted_logo.png")
px = img.load()
rects = [f'<rect x="{x}" y="{y}" width="1" height="1" fill="#{px[x, y][0]:02x}{px[x, y][1]:02x}{px[x, y][2]:02x}"/>'
         for y in range(32) for x in range(32) if px[x, y][3]]
(OUT / "icon.svg").write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32" shape-rendering="crispEdges">' + "".join(rects) + "</svg>\n")
print("icon written")
