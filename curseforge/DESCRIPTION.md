**Clothing and accessory slots for your inventory, and you choose what your character shows.**

Kitted leaves the inventory screen as it is. A small glyph on the player view opens a popover beside it with a clothing
slot for each armor slot, a button per body part that switches it between showing armor, clothing or nothing, and your
accessory slots. Armor keeps working as it always has.

## Features

- **Clothing:** hat, shirt, pants and shoes, drawn instead of your armor when you choose.
- **Visual switching:** per body part, or all at once with one button.
- **Accessories:** ring, neck, back, belt, wrist, charm and cape slots, plus any that mods and datapacks add.
- **Elytra:** wings stay visible when the chest shows clothing or nothing.
- **Gravestones:** worn items are in the death drops, so gravestone mods collect them with the rest.

## For pack and mod makers

Slots are datapack files and item tags, with no code needed. A Java API adds behavior, attribute bonuses and 3D models.
ModJS scripts can read, change and react to everything equipped.

Which items count as clothing or accessories is decided by mods and packs through item tags.

## Settings

- Empty clothing slot shows armor (on).

## Compatibility

Requires Barely Core. Works with ModJS, JEI, REI and BEI.

## FAQ

**Why do I see no accessory slots?** A slot appears once a mod or datapack provides an item for it.

**Does clothing protect me?** No. Only armor does.

**Does it change the inventory screen?** No. It adds a glyph to it and a popover beside it.
