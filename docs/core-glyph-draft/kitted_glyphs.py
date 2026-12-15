"""Draft glyphs for Barely Core, drawn with the Pen of scripts/make_glyphs.py in the same style: white, anti-aliased,
filling a 16 by 16 design grid. Append the functions to that script, append NEW_ICONS to its ICONS list (never reorder),
and run it: it writes the atlas, the Glyph.java constants and docs/GLYPHS.md.

Run this file on its own to write preview.png without touching Core.
"""

# ---- paste from here into scripts/make_glyphs.py, below the existing icon functions ----


def eye_off(p):
    """The eye with a slash through it; the slash has a gap cut out on both sides."""
    eye(p)
    p.line((2.6, 15), (13.4, 1), width=3.8, fill=0)
    p.line((2.8, 14.4), (13.2, 1.6), width=1.8)


def shirt(p):
    """A T-shirt: sleeves, a body and a neck."""
    p.line((5.6, 2), (1.2, 5.2), (3.4, 8.2), (5.2, 6.9), (5.2, 14), (10.8, 14), (10.8, 6.9), (12.6, 8.2),
           (14.8, 5.2), (10.4, 2), width=1.8)
    p.line((5.6, 2), (8, 4.2), (10.4, 2), width=1.8)


def helmet(p):
    """A knight's helmet from the front: a dome, a visor slit and a nose guard."""
    p.arc(180, 360, radius=6, width=1.8, center=(8, 8.6))
    p.line((2, 8.6), (2, 14), (14, 14), (14, 8.6), width=1.8)
    p.line((4.4, 9.4), (11.6, 9.4), width=1.8)
    p.line((8, 9.4), (8, 14), width=1.8)


def ring(p):
    """A band with a stone on top."""
    p.arc(0, 360, radius=4.6, width=1.9, center=(8, 10.2))
    p.poly((8, 0.8), (10.8, 3.6), (8, 6.4), (5.2, 3.6))


def necklace(p):
    """A chain with a pendant."""
    p.arc(22, 158, radius=7.4, width=1.8, center=(8, 2.6))
    p.poly((8, 10.6), (10.4, 12.8), (8, 15.2), (5.6, 12.8))


def backpack(p):
    """A pack with a handle and a pocket."""
    p.rect(3, 3.4, 13, 15.2, 3)
    p.rect(4.9, 5.3, 11.1, 13.3, 1.4, fill=0)
    p.arc(180, 360, radius=2.4, width=1.8, center=(8, 3.4))
    p.line((5.8, 10.6), (10.2, 10.6), width=1.8)


def belt(p):
    """A strap with a buckle."""
    p.rect(0.4, 5.4, 15.6, 10.6, 1)
    p.rect(2.2, 7.2, 13.8, 8.8, 0.5, fill=0)
    p.rect(5.2, 3.6, 10.8, 12.4, 1.6)
    p.rect(6.9, 5.3, 9.1, 10.7, 0.5, fill=0)


def bracelet(p):
    """A thick band with a bead."""
    p.arc(0, 360, radius=5.2, width=2.6, center=(8, 8))
    p.dot(8, 2.8, 1.9)


def charm(p):
    """A four leaf clover."""
    for x, y in ((8, 4.2), (8, 11.8), (4.2, 8), (11.8, 8)):
        p.dot(x, y, 3.1)
    p.dot(8, 8, 2.4)


def cape(p):
    """A cloak from the shoulders, with a wavy hem and a clasp."""
    p.line((4.2, 2), (11.8, 2), (14.2, 14), (11.5, 12.6), (8.8, 14), (6, 12.6), (3.4, 14), (1.8, 14), (4.2, 2), width=1.8)
    p.dot(8, 3.8, 1.3)


def accessory(p):
    """A cut gem, for a slot with no icon of its own."""
    p.line((8, 1.4), (14.4, 6), (8, 14.6), (1.6, 6), (8, 1.4), width=1.8)
    p.line((1.6, 6), (14.4, 6), width=1.8)


NEW_ICONS = [
    ("eye_off", eye_off), ("shirt", shirt), ("helmet", helmet), ("ring", ring), ("necklace", necklace),
    ("backpack", backpack), ("belt", belt), ("bracelet", bracelet), ("charm", charm), ("cape", cape),
    ("accessory", accessory),
]

# ---- to here ----

if __name__ == "__main__":
    import importlib.util
    import sys
    from pathlib import Path

    from PIL import Image, ImageDraw

    core = Path(sys.argv[1] if len(sys.argv) > 1 else
                "H:/Minecraft Projects/BarelyCore-worktrees/core-v2-neoforge-26.3/scripts/make_glyphs.py")
    spec = importlib.util.spec_from_file_location("make_glyphs", core)
    core_module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(core_module)
    taken = {name for name, _ in core_module.ICONS}
    clash = [name for name, _ in NEW_ICONS if name in taken]
    assert not clash, f"names already in Core: {clash}"
    for fn in (eye_off, shirt, helmet, ring, necklace, backpack, belt, bracelet, charm, cape, accessory):
        fn.__globals__["eye"] = core_module.eye
    Pen = core_module.Pen
    cells = []
    for name, icon in [("eye", core_module.eye)] + NEW_ICONS:
        pen = Pen()
        icon(pen)
        cells.append((name, pen.image.resize((32, 32), Image.BOX)))
    sheet = Image.new("RGB", (len(cells) * 80, 200), (38, 38, 48))
    d = ImageDraw.Draw(sheet)
    for i, (name, cell) in enumerate(cells):
        mask = cell.copy()
        big = Image.new("RGB", (64, 64), (255, 255, 255))
        sheet.paste(big, (i * 80 + 8, 8), mask.resize((64, 64), Image.BICUBIC))
        small = mask.resize((12, 12), Image.BOX)
        sheet.paste(Image.new("RGB", (12, 12), (255, 255, 255)), (i * 80 + 8, 84), small)
        tiny = mask.resize((8, 8), Image.BOX)
        sheet.paste(Image.new("RGB", (8, 8), (255, 255, 255)), (i * 80 + 30, 86), tiny)
        d.text((i * 80 + 8, 110), name, fill=(230, 230, 230))
    zoom = sheet.resize((sheet.width * 2, sheet.height * 2), Image.NEAREST)
    zoom.save(Path(__file__).with_name("preview.png"))
    print(f"{len(NEW_ICONS)} new icons")
