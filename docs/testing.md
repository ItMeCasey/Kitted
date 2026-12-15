# Testing

State on 2026-12-15, NeoForge 26.2.0.93 and Forge 26.2 (65.1.6), Barely Core 2026.12.4. Every row below was run on both loaders unless it names a viewer or ModJS; JEI, REI and BEI client runs are NeoForge only.

## Automated

| What | Covers |
|---|---|
| Unit tests (`build`) | slot definitions and merging, JSON parsing, visual mode mask and choice, script bridges without ModJS or KubeJS |
| Server self test | slot loading through a real reload, plugins (including broken ones), storage, save and login, death and respawn with and without keepInventory, the popover slots in the vanilla menu (shift click, double click, Curse of Binding, no free place), equip events, modifiers, codecs, script API |
| Server self test with ModJS 2026.12.12 | the same, plus a real server script and `/modjs reload` |
| Client test | the vanilla screen untouched, the glyph and the popover, shift click equipping through the real hooks, the eye and global buttons, a click on the popover background not dropping the held item, scrolling, the recipe book moving the popover, world rendering of the visual modes and the elytra, creative left alone |
| Client test with JEI, REI, BEI | the same with that viewer loaded |
| Play session (`client_tour.py --playtest`) | a scripted session in a survival world: plain clicks and drags between the inventory and the popover, shift click, the looks in the world, dying with and without keepInventory (drops, respawn, pickup), quitting to the title and reopening the world (equipment, looks and bonus health kept), a datapack reload with the popover open, the Nether and back, creative and back |

## Not checked

- Forge with JEI, REI or BEI loaded; Forge has no configuration screen.
- Two players: what one player sees of another's clothing and accessories.
- A dedicated server with a client joining it (the client test uses the integrated server).
- Dragging items by mouse between the vanilla slots and the popover (shift click and plain clicks are covered).
- The popover on very small windows, where it falls back to sitting under or above the panel, on the right, or over the edge of the panel. On the right an item list mod can cover it.
- KubeJS: no 26.2 build was found.
- Gravestone mods, and other mods that change the inventory screen.
- The play session is one player in a world it created; it has not been played by a person.
- After a death, the dead player's surroundings do not answer entity queries for a moment (seen as a vanishing of the dropped items from a level-wide query one to two seconds later; they are still picked up afterwards). The cause is not established, and the session checks the drops at the instant of death.
