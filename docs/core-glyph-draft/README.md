# Glyphs for Barely Core (draft)

Eleven glyphs Kitted needs and Core does not have: `eye_off`, `shirt`, `helmet`, `ring`, `necklace`, `backpack`, `belt`,
`bracelet`, `charm`, `cape` and `accessory` (a cut gem, for a slot with no icon of its own). `eye` already exists in Core 2.

- `preview.png`: each glyph at 64, 12 and 8 pixels (8 is the size drawn in game).
- `kitted_glyphs.py`: the drawing functions, in the style of `scripts/make_glyphs.py`. Run it to redraw the preview.
- `core-glyphs.patch`: the same, as a patch to `scripts/make_glyphs.py` of Core 2 (branch `codex/core-v2-neoforge-26.3`).
  The new names are appended to `ICONS`, never reordered. Apply it there, run `python scripts/make_glyphs.py`, and it writes
  the atlas, the `Glyph.java` constants and `docs/GLYPHS.md`.

Nothing here has been applied to Core: that worktree belongs to another session and is unpublished. Kitted then needs a
Core release with these, and would use `Glyph.EYE`, `Glyph.EYE_OFF`, `Glyph.SHIRT`, `Glyph.HELMET` for the buttons and the
rest for empty accessory places.
