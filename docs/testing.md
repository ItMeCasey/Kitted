# Testing

State on 2026-12-14, NeoForge 26.2.0.93, Barely Core 2026.12.1.

## Automated

| What | Covers |
|---|---|
| Unit tests (`build`) | slot definitions and merging, JSON parsing, visual mode mask and choice, script bridges without ModJS or KubeJS |
| Server self test | slot loading through a real reload, plugins (including broken ones), storage, save and login, death and respawn with and without keepInventory, menu rules and crafting, equip events, modifiers, codecs, script API |
| Server self test with ModJS 2026.12.12 | the same, plus a real server script and `/modjs reload` |
| Client test | replacing the inventory, clothing, the eye and global buttons, turning the preview, accessories with a renderer, crafting, recipe book, world rendering of the visual modes and the elytra, turning replacement off, the creative button |
| Client test with JEI, REI, BEI | the same with that viewer loaded |

## Not checked

- Two players: what one player sees of another's clothing and accessories.
- A dedicated server with a client joining it (the client test uses the integrated server).
- The "+" button in JEI, REI and BEI: it compiles and the plugins load, but no test presses it.
- KubeJS: no 26.2 build was found.
- Gravestone mods, and other mods that change the inventory screen.
- The death and respawn checks use stand-in players, not a real death on a client.
