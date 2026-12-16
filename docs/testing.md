# Testing

State on 2026-12-16, Barely Core 2026.12.6. The server self test (53 checks), the client test and the play session pass on all
14 builds: NeoForge 1.21.1, 26.1.2, 26.2, 26.3; Forge and Fabric 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3.

Run with other mods:

| Mod | Builds it was run on |
|---|---|
| ModJS 2026.12.12 (server self test, 56 checks) | all Forge and NeoForge builds |
| KubeJS 2101.7.2 (a server script adding a slot) | NeoForge 1.21.1 |
| JEI (client test) | Fabric 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3; Forge 1.20.1 |
| EMI (client test) | Fabric 1.20.1, 1.21.1; Forge 1.20.1; NeoForge 1.21.1 |
| REI (client test) | NeoForge 26.2 |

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

- Viewer and KubeJS combinations not in the table above (they compile), and BEI on these builds.
- NeoForge 1.20.1 with the Forge 1.20.1 jar.
- Two players: what one player sees of another's clothing and accessories.
- A dedicated server with a client joining it (the client test uses the integrated server).
- Dragging items by mouse between the vanilla slots and the popover (shift click and plain clicks are covered).
- The popover on very small windows, where it falls back to sitting under or above the panel, on the right, or over the edge of the panel. On the right an item list mod can cover it.
- Gravestone mods, and other mods that change the inventory screen.
- The play session is one player in a world it created; it has not been played by a person.
- After a death, the dead player's surroundings do not answer entity queries for a moment (seen as a vanishing of the dropped items from a level-wide query one to two seconds later; they are still picked up afterwards). The cause is not established, and the session checks the drops at the instant of death.
